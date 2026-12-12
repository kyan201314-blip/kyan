package io.github.kyan201314_blip.phantomglass;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 应用内更新检查。
 *
 * 流程：读取远程 version.json → 比对 versionCode → 有新版就回调。
 * version.json 格式：
 * {
 *   "versionCode": 2,
 *   "versionName": "1.1.0",
 *   "changelog": "更新说明",
 *   "apkUrl": "https://.../app.apk",
 *   "force": false
 * }
 */
public final class UpdateChecker {

    public static final class Info {
        public int versionCode;
        public String versionName;
        public String changelog;
        public String apkUrl;
        public boolean force;

        public boolean isNewerThan(int current) {
            return versionCode > current;
        }
    }

    public interface Callback {
        /** 检查完成。info 为 null 表示无更新或检查失败。 */
        void onResult(Info info, String error);
    }

    private static final AtomicBoolean running = new AtomicBoolean(false);

    private UpdateChecker() {}

    /** 是否该检查了（默认 24 小时一次）。 */
    public static boolean shouldCheck(Context ctx) {
        android.content.SharedPreferences sp = Config.ui(ctx);
        if (!sp.getBoolean(Config.UPDATE_AUTO, true)) return false;
        long last = 0;
        try {
            last = Long.parseLong(sp.getString(Config.UPDATE_LAST_TS, "0"));
        } catch (Throwable ignored) {
        }
        return System.currentTimeMillis() - last > 24L * 3600 * 1000;
    }

    /** 异步检查。callback 在主线程回调。 */
    public static void check(Context ctx, Callback cb) {
        if (!running.compareAndSet(false, true)) return;

        final Handler main = new Handler(Looper.getMainLooper());
        final String url = Config.ui(ctx).getString(Config.UPDATE_URL, Config.DEFAULT_UPDATE_URL);

        new Thread(() -> {
            Info info = null;
            String err = null;
            try {
                String json = fetch(url);
                JSONObject o = new JSONObject(json);
                Info i = new Info();
                i.versionCode = o.optInt("versionCode", 0);
                i.versionName = o.optString("versionName", "");
                i.changelog = o.optString("changelog", "");
                i.apkUrl = o.optString("apkUrl", "");
                i.force = o.optBoolean("force", false);

                String skip = Config.ui(ctx).getString(Config.UPDATE_SKIP_VER, "");
                boolean skipped = skip != null && skip.equals(i.versionName);

                if (i.isNewerThan(Config.VERSION_CODE) && !skipped && i.apkUrl != null
                        && !i.apkUrl.isEmpty()) {
                    info = i;
                }

                Config.ui(ctx).edit()
                        .putString(Config.UPDATE_LAST_TS, String.valueOf(System.currentTimeMillis()))
                        .apply();
            } catch (Throwable t) {
                err = t.getClass().getSimpleName() + ": " + t.getMessage();
            } finally {
                running.set(false);
            }

            final Info fi = info;
            final String fe = err;
            main.post(() -> cb.onResult(fi, fe));
        }, "PhantomGlass-Update").start();
    }

    private static String fetch(String urlStr) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        c.setConnectTimeout(12000);
        c.setReadTimeout(12000);
        c.setRequestProperty("User-Agent", "PhantomGlass/" + Config.VERSION);
        c.setInstanceFollowRedirects(true);
        try {
            int code = c.getResponseCode();
            if (code != 200) throw new Exception("HTTP " + code);
            StringBuilder sb = new StringBuilder();
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(c.getInputStream(), "UTF-8"))) {
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
            }
            return sb.toString();
        } finally {
            c.disconnect();
        }
    }

    /** 打开下载链接（交给系统浏览器 / 下载器）。 */
    public static void openDownload(Context ctx, String apkUrl) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Throwable ignored) {
        }
    }
}
