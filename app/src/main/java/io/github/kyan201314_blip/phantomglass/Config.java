package io.github.kyan201314_blip.phantomglass;

import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.Map;

import de.robv.android.xposed.XSharedPreferences;

/**
 * 功能开关与更新配置。
 * 宿主（微信）进程通过 XSharedPreferences 读取模块配置。
 */
public final class Config {

    public static final String PREFS = "wechat_glass";

    /** 模块信息 */
    public static final String MODULE_NAME = "幻璃";
    public static final String MODULE_NAME_EN = "PhantomGlass";
    public static final String VERSION = "1.3.0";
    public static final int VERSION_CODE = 5;
    public static final String AUTHOR = "baopyi";
    public static final String CONTACT = "QQ 2415163401";
    /** 作者 QQ */
    public static final String AUTHOR_QQ = "2415163401";
    /** 项目仓库 */
    public static final String REPO_URL = "https://github.com/kyan201314-blip/kyan";
    /** 模块发布页 */
    public static final String RELEASE_URL =
            "https://github.com/Xposed-Modules-Repo/io.github.kyan201314_blip.phantomglass";

    /** 更新源：版本清单地址（可改成你自己的） */
    public static final String DEFAULT_UPDATE_URL =
            "https://raw.githubusercontent.com/kyan201314-blip/kyan/main/version.json";

    /** 功能键 */
    public static final String ANTI_RECALL      = "anti_recall";
    public static final String RECALL_TIP       = "recall_tip";
    public static final String ANTI_REVOKE_SELF = "anti_revoke_self";
    public static final String SCAN_UNLOCK      = "scan_unlock";
    public static final String GLASS_UI         = "glass_ui";
    public static final String GLASS_BLUR       = "glass_blur";
    public static final String GLASS_ANIME      = "glass_anime";     // 动漫玻璃
    public static final String GLASS_TINT       = "glass_tint";      // 玻璃色调
    public static final String HIDE_TYPING      = "hide_typing";
    public static final String HIDE_READ        = "hide_read";
    public static final String ANTI_DELETE      = "anti_delete";
    public static final String MSG_TAIL         = "msg_tail";
    public static final String NO_TICK          = "no_tick";
    public static final String FAKE_LOCATION    = "fake_location";
    public static final String LOCATION_VALUE   = "location_value";

    /** 1.2.0 新增功能 */
    public static final String ANTI_REVOKE_GROUP = "anti_revoke_group";  // 群消息防撤回
    public static final String SHOW_REVOKE_TEXT  = "show_revoke_text";   // 显示撤回内容
    public static final String ANTI_ALERT        = "anti_alert";         // 防拍一拍
    public static final String HIDE_ONLINE       = "hide_online";        // 隐藏在线状态
    public static final String ANTI_SHAKE        = "anti_shake";         // 防震动
    public static final String NO_TYPING_TIP     = "no_typing_tip";
    public static final String UNLIMIT_FILE      = "unlimit_file";       // 解除文件大小限制
    public static final String UNLIMIT_VIDEO     = "unlimit_video";      // 解除视频时长限制
    public static final String ANTI_SCREENSHOT   = "anti_screenshot";    // 防截图提示
    public static final String NO_AUTO_UPDATE    = "no_auto_update";     // 屏蔽微信自动更新
    public static final String CLEAN_ENTRY       = "clean_entry";        // 精简菜单
    public static final String ANTI_BACKFLOW     = "anti_backflow";      // 防后台唤醒
    public static final String FONT_SCALE        = "font_scale";         // 字体缩放
    public static final String ANIM_SPEED        = "anim_speed";         // 动画速度

    /** 更新相关 */
    public static final String UPDATE_AUTO      = "update_auto";      // 自动检查
    public static final String UPDATE_URL       = "update_url";       // 自定义更新源
    public static final String SPLASH_ACK       = "splash_ack";       // 启动提示已确认
    public static final String UPDATE_LAST_TS   = "update_last_ts";   // 上次检查时间
    public static final String UPDATE_SKIP_VER  = "update_skip_ver";  // 忽略的版本

    private static final Map<String, Object> DEFAULTS = new HashMap<>();

    static {
        DEFAULTS.put(ANTI_RECALL, Boolean.TRUE);
        DEFAULTS.put(RECALL_TIP, Boolean.TRUE);
        DEFAULTS.put(ANTI_REVOKE_SELF, Boolean.FALSE);
        DEFAULTS.put(SCAN_UNLOCK, Boolean.TRUE);
        DEFAULTS.put(GLASS_UI, Boolean.TRUE);
        DEFAULTS.put(GLASS_BLUR, "20");
        DEFAULTS.put(GLASS_ANIME, Boolean.TRUE);
        DEFAULTS.put(GLASS_TINT, "aurora");   // aurora | sakura | ocean | mono
        DEFAULTS.put(HIDE_TYPING, Boolean.FALSE);
        DEFAULTS.put(HIDE_READ, Boolean.FALSE);
        DEFAULTS.put(ANTI_DELETE, Boolean.TRUE);
        DEFAULTS.put(MSG_TAIL, Boolean.FALSE);
        DEFAULTS.put(NO_TICK, Boolean.TRUE);
        DEFAULTS.put(FAKE_LOCATION, Boolean.FALSE);
        DEFAULTS.put(LOCATION_VALUE, "39.9042,116.4074");
        DEFAULTS.put(ANTI_REVOKE_GROUP, Boolean.TRUE);
        DEFAULTS.put(SHOW_REVOKE_TEXT, Boolean.TRUE);
        DEFAULTS.put(ANTI_ALERT, Boolean.FALSE);
        DEFAULTS.put(HIDE_ONLINE, Boolean.FALSE);
        DEFAULTS.put(ANTI_SHAKE, Boolean.FALSE);
        DEFAULTS.put(NO_TYPING_TIP, Boolean.TRUE);
        DEFAULTS.put(UNLIMIT_FILE, Boolean.TRUE);
        DEFAULTS.put(UNLIMIT_VIDEO, Boolean.FALSE);
        DEFAULTS.put(ANTI_SCREENSHOT, Boolean.FALSE);
        DEFAULTS.put(NO_AUTO_UPDATE, Boolean.TRUE);
        DEFAULTS.put(CLEAN_ENTRY, Boolean.FALSE);
        DEFAULTS.put(ANTI_BACKFLOW, Boolean.FALSE);
        DEFAULTS.put(FONT_SCALE, "1.0");
        DEFAULTS.put(ANIM_SPEED, "1.0");
        DEFAULTS.put(UPDATE_AUTO, Boolean.TRUE);
        DEFAULTS.put(UPDATE_URL, DEFAULT_UPDATE_URL);
        DEFAULTS.put(UPDATE_LAST_TS, "0");
        DEFAULTS.put(UPDATE_SKIP_VER, "");
        DEFAULTS.put(SPLASH_ACK, Boolean.FALSE);
    }

    private static volatile XSharedPreferences prefs;

    private Config() {}

    private static XSharedPreferences p() {
        if (prefs == null) {
            synchronized (Config.class) {
                if (prefs == null) {
                    XSharedPreferences x = new XSharedPreferences("io.github.kyan201314_blip.phantomglass", PREFS);
                    x.makeWorldReadable();
                    prefs = x;
                }
            }
        }
        return prefs;
    }

    public static boolean getBool(String key) {
        try {
            XSharedPreferences x = p();
            x.reload();
            return x.getBoolean(key, (Boolean) DEFAULTS.getOrDefault(key, Boolean.FALSE));
        } catch (Throwable t) {
            return (Boolean) DEFAULTS.getOrDefault(key, Boolean.FALSE);
        }
    }

    public static String getString(String key) {
        try {
            XSharedPreferences x = p();
            x.reload();
            return x.getString(key, String.valueOf(DEFAULTS.getOrDefault(key, "")));
        } catch (Throwable t) {
            return String.valueOf(DEFAULTS.getOrDefault(key, ""));
        }
    }

    public static int getInt(String key, int def) {
        try {
            XSharedPreferences x = p();
            x.reload();
            return Integer.parseInt(x.getString(key, String.valueOf(def)).trim());
        } catch (Throwable t) {
            return def;
        }
    }

    public static SharedPreferences ui(android.content.Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE);
        try {
            java.io.File dir = new java.io.File(ctx.getApplicationInfo().dataDir + "/shared_prefs");
            dir.setExecutable(true, false);
            java.io.File f = new java.io.File(dir, PREFS + ".xml");
            if (f.exists()) f.setReadable(true, false);
        } catch (Throwable ignored) {
        }
        return sp;
    }
}
