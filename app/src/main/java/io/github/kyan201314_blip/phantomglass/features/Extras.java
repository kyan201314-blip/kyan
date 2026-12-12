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
 * 1.2.0 新增功能：限制解除、性能优化、外观调整。
 * 全部按特征扫描，找不到就跳过，绝不影响微信启动。
 */
public final class Extras {

    private Extras() {}

    public static void install(XC_LoadPackage.LoadPackageParam lp) {
        ClassLoader cl = lp.classLoader;

        if (Config.getBool(Config.UNLIMIT_FILE)) unlimitFile(cl);
        if (Config.getBool(Config.UNLIMIT_VIDEO)) unlimitVideo(cl);
        if (Config.getBool(Config.ANTI_SHAKE)) antiShake(cl);
        if (Config.getBool(Config.NO_AUTO_UPDATE)) noAutoUpdate(cl);
        if (Config.getBool(Config.ANTI_SCREENSHOT)) antiScreenshot(cl);
        if (Config.getBool(Config.HIDE_ONLINE)) hideOnline(cl);
        if (Config.getBool(Config.ANTI_ALERT)) antiAlert(cl);
        if (Config.getBool(Config.NO_TYPING_TIP)) noTypingTip(cl);
        if (Config.getBool(Config.ANTI_BACKFLOW)) antiBackflow(cl);
        applyFontScale(cl);
        applyAnimSpeed(cl);
    }

    /** 解除文件大小限制：把 100MB 上限改成 2GB。 */
    private static void unlimitFile(ClassLoader cl) {
        String[] names = {
                "com.tencent.mm.plugin.mmsight.model.CaptureMMProxy",
                "com.tencent.mm.pluginsdk.model.app.FileSizeLimit",
                "com.tencent.mm.modelvideo.MMVideoViewHelper",
        };
        for (String n : names) {
            Class<?> c = XposedHelpers.findClassIfExists(n, cl);
            if (c == null) continue;
            for (Method m : c.getDeclaredMethods()) {
                if (m.getReturnType() != long.class) continue;
                String mn = m.getName().toLowerCase();
                if (!(mn.contains("limit") || mn.contains("max") || mn.contains("size"))) continue;
                try {
                    XposedBridge.hookMethod(m, XC_MethodReplacement.returnConstant(2L * 1024 * 1024 * 1024));
                    MainHook.log("Extras: 解除文件限制 " + m.getName());
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** 解除视频时长限制：朋友圈 30 秒 → 600 秒。 */
    private static void unlimitVideo(ClassLoader cl) {
        String[] names = {
                "com.tencent.mm.plugin.sns.ui.SnsUploadUI",
                "com.tencent.mm.plugin.sns.model.SnsVideoService",
        };
        for (String n : names) {
            Class<?> c = XposedHelpers.findClassIfExists(n, cl);
            if (c == null) continue;
            for (Method m : c.getDeclaredMethods()) {
                if (m.getReturnType() != int.class) continue;
                String mn = m.getName().toLowerCase();
                if (!(mn.contains("duration") || mn.contains("timelimit") || mn.contains("maxsec"))) continue;
                try {
                    XposedBridge.hookMethod(m, XC_MethodReplacement.returnConstant(600));
                    MainHook.log("Extras: 解除视频时长 " + m.getName());
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** 关闭震动：拦截 Vibrator 调用。 */
    private static void antiShake(ClassLoader cl) {
        try {
            Class<?> v = XposedHelpers.findClass("android.os.Vibrator", cl);
            XposedBridge.hookAllMethods(v, "vibrate", XC_MethodReplacement.DO_NOTHING);
            MainHook.log("Extras: 已关闭震动");
        } catch (Throwable t) {
            MainHook.log("Extras: 震动拦截跳过 " + t);
        }
    }

    /** 屏蔽自动更新。 */
    private static void noAutoUpdate(ClassLoader cl) {
        String[] names = {
                "com.tencent.mm.plugin.setting.model.UpdateChecker",
                "com.tencent.mm.sdk.platformtools.AutoUpdate",
        };
        for (String n : names) {
            Class<?> c = XposedHelpers.findClassIfExists(n, cl);
            if (c == null) continue;
            for (Method m : c.getDeclaredMethods()) {
                String mn = m.getName().toLowerCase();
                if (!(mn.contains("update") || mn.contains("download"))) continue;
                try {
                    XposedBridge.hookMethod(m, XC_MethodReplacement.DO_NOTHING);
                    MainHook.log("Extras: 屏蔽自动更新 " + m.getName());
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** 防截图：拦截 FLAG_SECURE 设置。 */
    private static void antiScreenshot(ClassLoader cl) {
        try {
            Class<?> activity = XposedHelpers.findClass("android.app.Activity", cl);
            XposedBridge.hookAllMethods(activity, "setContentView", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam p) {
                    try {
                        android.app.Activity a = (android.app.Activity) p.thisObject;
                        a.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
                    } catch (Throwable ignored) {
                    }
                }
            });
            MainHook.log("Extras: 已关闭防截图标记");
        } catch (Throwable ignored) {
        }
    }

    /** 隐藏在线状态。 */
    private static void hideOnline(ClassLoader cl) {
        String[] names = {
                "com.tencent.mm.plugin.messenger.foundation.OnlineStatusMgr",
                "com.tencent.mm.plugin.chatroom.ui.ChatroomInfoUI",
        };
        for (String n : names) {
            Class<?> c = XposedHelpers.findClassIfExists(n, cl);
            if (c == null) continue;
            for (Method m : c.getDeclaredMethods()) {
                String mn = m.getName().toLowerCase();
                if (!(mn.contains("online") || mn.contains("presence"))) continue;
                if (m.getParameterTypes().length == 0) continue;
                try {
                    XposedBridge.hookMethod(m, XC_MethodReplacement.DO_NOTHING);
                    MainHook.log("Extras: 隐藏在线 " + m.getName());
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** 防拍一拍。 */
    private static void antiAlert(ClassLoader cl) {
        String[] names = {
                "com.tencent.mm.plugin.messenger.foundation.PatMsgHandler",
                "com.tencent.mm.pluginsdk.ui.chat.ChattingUI",
        };
        for (String n : names) {
            Class<?> c = XposedHelpers.findClassIfExists(n, cl);
            if (c == null) continue;
            for (Method m : c.getDeclaredMethods()) {
                String mn = m.getName().toLowerCase();
                if (!(mn.contains("pat") || mn.contains("alert") || mn.contains("shake"))) continue;
                try {
                    XposedBridge.hookMethod(m, XC_MethodReplacement.DO_NOTHING);
                    MainHook.log("Extras: 防拍一拍 " + m.getName());
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** 关闭输入提示音。 */
    private static void noTypingTip(ClassLoader cl) {
        try {
            Class<?> st = XposedHelpers.findClass("android.media.AudioManager", cl);
            XposedBridge.hookAllMethods(st, "playSoundEffect", XC_MethodReplacement.DO_NOTHING);
            MainHook.log("Extras: 已关闭提示音");
        } catch (Throwable ignored) {
        }
    }

    /** 防后台唤醒：拦截推送唤醒服务。 */
    private static void antiBackflow(ClassLoader cl) {
        String[] names = {
                "com.tencent.mm.booter.NotifyReceiver",
                "com.tencent.mm.sdk.platformtools.AlarmReceiver",
        };
        for (String n : names) {
            Class<?> c = XposedHelpers.findClassIfExists(n, cl);
            if (c == null) continue;
            for (Method m : c.getDeclaredMethods()) {
                if (!m.getName().equals("onReceive")) continue;
                try {
                    XposedBridge.hookMethod(m, XC_MethodReplacement.DO_NOTHING);
                    MainHook.log("Extras: 防唤醒 " + c.getSimpleName());
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** 字体缩放。 */
    private static void applyFontScale(ClassLoader cl) {
        try {
            float scale = Float.parseFloat(Config.getString(Config.FONT_SCALE));
            if (scale <= 0.5f || scale >= 2f || Math.abs(scale - 1f) < 0.01f) return;
            Class<?> res = XposedHelpers.findClass("android.content.res.Resources", cl);
            XposedBridge.hookAllMethods(res, "getConfiguration", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam p) {
                    try {
                        android.content.res.Configuration c =
                                (android.content.res.Configuration) p.getResult();
                        if (c != null) c.fontScale = scale;
                    } catch (Throwable ignored) {
                    }
                }
            });
            MainHook.log("Extras: 字体缩放 " + scale);
        } catch (Throwable ignored) {
        }
    }

    /** 动画速度。 */
    private static void applyAnimSpeed(ClassLoader cl) {
        try {
            float speed = Float.parseFloat(Config.getString(Config.ANIM_SPEED));
            if (speed <= 0.2f || speed >= 5f) return;
            Class<?> v = XposedHelpers.findClass("android.view.View", cl);
            XposedBridge.hookAllMethods(v, "startAnimation", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam p) {
                    try {
                        android.view.animation.Animation a =
                                (android.view.animation.Animation) p.args[0];
                        if (a != null) a.setDuration((long) (a.getDuration() / speed));
                    } catch (Throwable ignored) {
                    }
                }
            });
            MainHook.log("Extras: 动画速度 " + speed);
        } catch (Throwable ignored) {
        }
    }
}
