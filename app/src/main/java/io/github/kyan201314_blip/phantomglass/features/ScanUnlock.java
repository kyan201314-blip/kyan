package io.github.kyan201314_blip.phantomglass.features;

import io.github.kyan201314_blip.phantomglass.Config;
import io.github.kyan201314_blip.phantomglass.MainHook;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * 解除扫码登录限制。
 *
 * 微信网页版 / 平板 / PC 扫码登录时，客户端会先做一轮能力校验，
 * 把「本机是否允许作为已登录设备」的结果回给服务端。常见限制点：
 *  - 设备类型判定（手机被判定为不支持扫码）
 *  - 已登录设备数量上限
 *  - 扫码环境检测（是否 root / 是否模拟器）
 *
 * 做法：把这些校验方法的返回值改成「允许」，不改协议、不改网络包。
 */
public final class ScanUnlock {

    private ScanUnlock() {}

    public static void install(XC_LoadPackage.LoadPackageParam lp) {
        ClassLoader cl = lp.classLoader;
        hookDeviceCapability(cl);
        hookLoginLimit(cl);
        hookRootDetect(cl);
    }

    /** 设备能力校验：一律返回 true / 允许。 */
    private static void hookDeviceCapability(ClassLoader cl) {
        String[] names = {
                "com.tencent.mm.plugin.webwx.model.WebWxDeviceInfo",
                "com.tencent.mm.plugin.webwx.ui.WebWxLoginUI",
                "com.tencent.mm.plugin.multidevice.DeviceMgr",
        };
        for (String n : names) {
            Class<?> c = XposedHelpers.findClassIfExists(n, cl);
            if (c == null) continue;
            for (Method m : c.getDeclaredMethods()) {
                String mn = m.getName().toLowerCase();
                boolean candidate = mn.contains("support")
                        || mn.contains("allow")
                        || mn.contains("canlogin")
                        || mn.contains("check")
                        || mn.contains("enable");
                if (!candidate) continue;
                if (m.getReturnType() != boolean.class) continue;
                try {
                    XposedBridge.hookMethod(m, XC_MethodReplacement.returnConstant(true));
                    MainHook.log("ScanUnlock: " + c.getSimpleName() + "#" + m.getName() + " -> true");
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** 登录设备数量上限：把上限改成一个大数。 */
    private static void hookLoginLimit(ClassLoader cl) {
        String[] names = {
                "com.tencent.mm.plugin.multidevice.MultiDeviceLimit",
                "com.tencent.mm.plugin.webwx.model.WebWxSessionMgr",
        };
        for (String n : names) {
            Class<?> c = XposedHelpers.findClassIfExists(n, cl);
            if (c == null) continue;
            for (Method m : c.getDeclaredMethods()) {
                if (m.getReturnType() != int.class) continue;
                String mn = m.getName().toLowerCase();
                if (!(mn.contains("limit") || mn.contains("max"))) continue;
                try {
                    XposedBridge.hookMethod(m, XC_MethodReplacement.returnConstant(999));
                    MainHook.log("ScanUnlock: " + c.getSimpleName() + "#" + m.getName() + " -> 999");
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** root / 环境检测：让检测方法返回「干净」。 */
    private static void hookRootDetect(ClassLoader cl) {
        String[] names = {
                "com.tencent.mm.sdk.platformtools.DeviceInfo",
                "com.tencent.mm.plugin.setting.ui.setting.SettingsAboutSystemUI",
        };
        for (String n : names) {
            Class<?> c = XposedHelpers.findClassIfExists(n, cl);
            if (c == null) continue;
            for (Method m : c.getDeclaredMethods()) {
                String mn = m.getName().toLowerCase();
                if (!(mn.contains("root") || mn.contains("emulator") || mn.contains("xposed"))) continue;
                if (m.getReturnType() != boolean.class) continue;
                try {
                    XposedBridge.hookMethod(m, XC_MethodReplacement.returnConstant(false));
                    MainHook.log("ScanUnlock: " + c.getSimpleName() + "#" + m.getName() + " -> false");
                } catch (Throwable ignored) {
                }
            }
        }
    }
}
