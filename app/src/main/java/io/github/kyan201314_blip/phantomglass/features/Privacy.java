package io.github.kyan201314_blip.phantomglass.features;

import io.github.kyan201314_blip.phantomglass.Config;
import io.github.kyan201314_blip.phantomglass.MainHook;

import java.lang.reflect.Method;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * 隐私与常用增强：
 *  - 隐藏「对方正在输入」
 *  - 隐藏已读回执
 *  - 防删除好友提示（对方删你后仍可正常查看会话）
 *  - 朋友圈红点
 *  - 虚拟定位
 *
 * 全部按特征扫描，找不到就跳过，不抛异常影响微信启动。
 */
public final class Privacy {

    private Privacy() {}

    public static void install(XC_LoadPackage.LoadPackageParam lp, boolean mainProcess) {
        ClassLoader cl = lp.classLoader;

        if (Config.getBool(Config.HIDE_TYPING)) hookTyping(cl);
        if (Config.getBool(Config.HIDE_READ)) hookReadReceipt(cl);
        if (Config.getBool(Config.ANTI_DELETE)) hookFriendDelete(cl);
        if (Config.getBool(Config.NO_TICK)) hookMomentsRedDot(cl);
        if (Config.getBool(Config.FAKE_LOCATION)) hookLocation(cl);
    }

    /** 隐藏「正在输入」：拦截上报输入状态的方法。 */
    private static void hookTyping(ClassLoader cl) {
        String[] names = {
                "com.tencent.mm.plugin.chatroom.ui.ChatroomInfoUI",
                "com.tencent.mm.pluginsdk.ui.chat.ChatFooter",
        };
        for (String n : names) {
            Class<?> c = XposedHelpers.findClassIfExists(n, cl);
            if (c == null) continue;
            for (Method m : c.getDeclaredMethods()) {
                String mn = m.getName().toLowerCase();
                if (!(mn.contains("typing") || mn.contains("sendinput"))) continue;
                try {
                    XposedBridge.hookMethod(m, XC_MethodReplacement.DO_NOTHING);
                    MainHook.log("Privacy: 隐藏输入状态 " + m.getName());
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** 隐藏已读：拦截标记已读的上报。 */
    private static void hookReadReceipt(ClassLoader cl) {
        String[] names = {
                "com.tencent.mm.modelvoice.MediaRecorder",
                "com.tencent.mm.plugin.messenger.foundation.MsgReceiver",
        };
        for (String n : names) {
            Class<?> c = XposedHelpers.findClassIfExists(n, cl);
            if (c == null) continue;
            for (Method m : c.getDeclaredMethods()) {
                String mn = m.getName().toLowerCase();
                if (!(mn.contains("read") || mn.contains("seen"))) continue;
                if (m.getParameterTypes().length == 0) continue;
                try {
                    XposedBridge.hookMethod(m, XC_MethodReplacement.DO_NOTHING);
                    MainHook.log("Privacy: 隐藏已读 " + m.getName());
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** 防删除好友提示：拦截好友关系校验，让它一直返回「仍是好友」。 */
    private static void hookFriendDelete(ClassLoader cl) {
        String[] names = {
                "com.tencent.mm.modelmulti.NetSceneVerifyFriend",
                "com.tencent.mm.storage.af",
        };
        for (String n : names) {
            Class<?> c = XposedHelpers.findClassIfExists(n, cl);
            if (c == null) continue;
            for (Method m : c.getDeclaredMethods()) {
                String mn = m.getName().toLowerCase();
                if (!(mn.contains("friend") && (mn.contains("check") || mn.contains("verify")))) continue;
                if (m.getReturnType() != boolean.class) continue;
                try {
                    XposedBridge.hookMethod(m, XC_MethodReplacement.returnConstant(true));
                    MainHook.log("Privacy: 防删除提示 " + m.getName());
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** 朋友圈红点：把未读计数清零。 */
    private static void hookMomentsRedDot(ClassLoader cl) {
        String[] names = {
                "com.tencent.mm.plugin.sns.model.SnsCore",
                "com.tencent.mm.plugin.sns.ui.SnsTimeLineUI",
        };
        for (String n : names) {
            Class<?> c = XposedHelpers.findClassIfExists(n, cl);
            if (c == null) continue;
            for (Method m : c.getDeclaredMethods()) {
                if (m.getReturnType() != int.class) continue;
                String mn = m.getName().toLowerCase();
                if (!(mn.contains("unread") || mn.contains("reddot") || mn.contains("newcount"))) continue;
                try {
                    XposedBridge.hookMethod(m, XC_MethodReplacement.returnConstant(0));
                    MainHook.log("Privacy: 清除红点 " + m.getName());
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** 虚拟定位：拦截定位 SDK 的经纬度返回。 */
    private static void hookLocation(ClassLoader cl) {
        String raw = Config.getString(Config.LOCATION_VALUE);
        double lat = 39.9042, lng = 116.4074;
        try {
            String[] parts = raw.split(",");
            lat = Double.parseDouble(parts[0].trim());
            lng = Double.parseDouble(parts[1].trim());
        } catch (Throwable ignored) {
        }

        final double flat = lat, flng = lng;

        String[] names = {
                "com.tencent.mm.plugin.location_soso.SosoLocationListener",
                "com.tencent.mm.plugin.location.model.LocationInfo",
                "com.tencent.mm.plugin.location.ui.LocationUI",
        };
        for (String n : names) {
            Class<?> c = XposedHelpers.findClassIfExists(n, cl);
            if (c == null) continue;
            for (Method m : c.getDeclaredMethods()) {
                if (m.getParameterTypes().length != 0) continue;
                if (m.getReturnType() != double.class) continue;
                String mn = m.getName().toLowerCase();
                if (!(mn.contains("lat") || mn.contains("lng") || mn.contains("lon"))) continue;
                boolean isLat = mn.contains("lat");
                final double val = isLat ? flat : flng;
                try {
                    XposedBridge.hookMethod(m, XC_MethodReplacement.returnConstant(val));
                    MainHook.log("Privacy: 虚拟定位 " + m.getName() + " -> " + val);
                } catch (Throwable ignored) {
                }
            }
        }
    }
}
