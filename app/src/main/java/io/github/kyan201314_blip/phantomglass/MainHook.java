package io.github.kyan201314_blip.phantomglass;

import android.app.Application;
import android.content.Context;

import io.github.kyan201314_blip.phantomglass.features.AntiRecall;
import io.github.kyan201314_blip.phantomglass.features.Extras;
import io.github.kyan201314_blip.phantomglass.features.GlassTheme;
import io.github.kyan201314_blip.phantomglass.features.Privacy;
import io.github.kyan201314_blip.phantomglass.features.ScanUnlock;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.IXposedHookZygoteInit;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * 模块入口。
 *
 * 微信进程：com.tencent.mm
 * 加载时机：Application.attach 之后初始化各功能，
 * 避免在类加载早期拿不到 Context。
 */
public class MainHook implements IXposedHookLoadPackage, IXposedHookZygoteInit {

    public static final String TAG = "WeChatGlass";
    public static final String PKG_WECHAT = "com.tencent.mm";

    private static volatile boolean inited = false;
    private static volatile Context hostContext;

    public static Context host() {
        return hostContext;
    }

    @Override
    public void initZygote(StartupParam startupParam) {
        log("zygote init, modulePath=" + startupParam.modulePath);
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!PKG_WECHAT.equals(lpparam.packageName)) return;

        log("微信进程加载: process=" + lpparam.processName);

        // 只在主进程做一次全局初始化，子进程只挂必要的功能
        XposedHelpers.findAndHookMethod(Application.class, "attach", Context.class, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                Context ctx = (Context) param.args[0];
                if (ctx == null) return;
                try {
                    if (ctx.getPackageName() == null || !PKG_WECHAT.equals(ctx.getPackageName())) return;
                    hostContext = ctx;

                    boolean main = lpparam.processName == null || lpparam.processName.equals(PKG_WECHAT);
                    initAll(lpparam, main);
                } catch (Throwable t) {
                    // 任何异常都不能影响微信本身启动
                    log("初始化异常，已隔离: " + t);
                    XposedBridge.log(t);
                }
            }
        });
    }

    private void initAll(XC_LoadPackage.LoadPackageParam lp, boolean mainProcess) {
        if (inited && mainProcess) return;
        inited = true;

        String ver = safeVersion();
        log("微信版本: " + ver + " | 主进程=" + mainProcess);
        if (!versionOk(ver)) {
            log("警告：微信 " + ver + " 不在已知兼容区间 " + KNOWN_GOOD[0] + " - " + KNOWN_GOOD[1]
                    + "，仍尝试加载，部分功能可能失效");
        }
        log("设备: " + android.os.Build.BRAND + " " + android.os.Build.MODEL
                + " | Android " + android.os.Build.VERSION.RELEASE
                + " (API " + android.os.Build.VERSION.SDK_INT + ")");

        safe("AntiRecall", () -> {
            if (Config.getBool(Config.ANTI_RECALL)) AntiRecall.install(lp);
        });

        safe("ScanUnlock", () -> {
            if (Config.getBool(Config.SCAN_UNLOCK)) ScanUnlock.install(lp);
        });

        safe("GlassTheme", () -> {
            if (Config.getBool(Config.GLASS_UI)) GlassTheme.install(lp);
        });

        safe("Privacy", () -> Privacy.install(lp, mainProcess));

        safe("Extras", () -> Extras.install(lp));

        // 报告实际生效的功能数，便于排查
        log("初始化完成，主进程=" + mainProcess);
    }


    /** 已知可用的微信版本区间。超出范围仍尝试加载，只是记录警告。 */
    private static final String[] KNOWN_GOOD = {"8.0.70", "8.0.85"};

    /**
     * 判断当前微信版本是否在已知兼容区间内。
     * 只用主次版本比较，补丁号不参与，避免小版本升级就判定不兼容。
     */
    private static boolean versionOk(String ver) {
        try {
            if (ver == null || "unknown".equals(ver)) return true;
            String[] cur = ver.split("\\.");
            if (cur.length < 2) return true;
            int cMajor = Integer.parseInt(cur[0]);
            int cMinor = Integer.parseInt(cur[1]);
            int loMajor = 8, loMinor = 0, hiMajor = 8, hiMinor = 99;
            boolean afterLo = cMajor > loMajor || (cMajor == loMajor && cMinor >= loMinor);
            boolean beforeHi = cMajor < hiMajor || (cMajor == hiMajor && cMinor <= hiMinor);
            return afterLo && beforeHi;
        } catch (Throwable t) {
            return true;
        }
    }

    private String safeVersion() {
        try {
            Context c = hostContext;
            if (c == null) return "unknown";
            return c.getPackageManager()
                    .getPackageInfo(PKG_WECHAT, 0).versionName;
        } catch (Throwable t) {
            return "unknown";
        }
    }

    interface Block {
        void run() throws Throwable;
    }

    /** 单个功能失败不影响其它功能。 */
    private void safe(String name, Block b) {
        try {
            b.run();
            log(name + " 已挂载");
        } catch (Throwable t) {
            log(name + " 挂载失败: " + t);
            XposedBridge.log(t);
        }
    }

    public static void log(String msg) {
        XposedBridge.log(TAG + ": " + msg);
    }
}
