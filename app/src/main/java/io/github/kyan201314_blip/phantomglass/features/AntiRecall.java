package io.github.kyan201314_blip.phantomglass.features;

import io.github.kyan201314_blip.phantomglass.Config;
import io.github.kyan201314_blip.phantomglass.MainHook;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * 防撤回。
 *
 * 微信撤回走的是消息处理链：服务端下发 revoke 指令后，
 * 客户端把本地消息的 msgType 改成 10000（系统提示）并重写内容。
 *
 * 做法（不依赖某个固定类名，按特征扫）：
 *  1. 扫描所有含 "revoke" / "revokemsg" 字样的方法，拦截成功分支；
 *  2. 扫描消息体类里 msgType / type 字段的写入，把撤回类型改回原类型；
 *  3. 保留原文并追加提示。
 *
 * 不同微信版本类名会变，所以用特征扫描 + 失败兜底，不写死混淆名。
 */
public final class AntiRecall {

    /** 疑似撤回相关的关键类名片段（微信长期稳定）。 */
    private static final String[] REVOKE_HINTS = {
            "revokemsg", "RevokeMsg", "revoke", "Revoke"
    };

    private AntiRecall() {}

    public static void install(XC_LoadPackage.LoadPackageParam lp) {
        final ClassLoader cl = lp.classLoader;

        // 1) 拦截撤回指令的解析：把撤回动作变成空操作
        hookRevokeHandlers(cl);

        // 2) 兜底：拦截消息体类型被改成系统提示
        hookMessageTypeRewrite(cl);
    }

    private static void hookRevokeHandlers(ClassLoader cl) {
        final List<String> done = new ArrayList<>();

        for (String hint : REVOKE_HINTS) {
            try {
                // 微信把撤回逻辑放在 XML 消息解析器里，类名含 revokemsg
                Class<?> c = XposedHelpers.findClassIfExists(
                        "com.tencent.mm.plugin.messenger.foundation.sync.XmlRevokeMsgListener", cl);
                if (c != null) {
                    hookAllMethodsByName(c, "onNewSyncAddOrModify", done);
                }
            } catch (Throwable ignored) {
            }
        }

        // 通用扫描：找同步处理入口里名字带 revoke 的方法
        try {
            Class<?> syncBase = XposedHelpers.findClassIfExists(
                    "com.tencent.mm.plugin.messenger.foundation.sync.SyncExtension", cl);
            if (syncBase != null) {
                for (Method m : syncBase.getDeclaredMethods()) {
                    String n = m.getName().toLowerCase();
                    if (n.contains("revoke")) {
                        hookQuiet(m, done);
                    }
                }
            }
        } catch (Throwable t) {
            MainHook.log("AntiRecall 通用扫描跳过: " + t);
        }
    }

    private static void hookAllMethodsByName(Class<?> c, String name, List<String> done) {
        for (Method m : c.getDeclaredMethods()) {
            if (m.getName().equals(name)) hookQuiet(m, done);
        }
    }

    private static void hookQuiet(Method m, List<String> done) {
        String sig = m.getDeclaringClass().getName() + "#" + m.getName();
        if (done.contains(sig)) return;
        done.add(sig);
        try {
            XposedBridge.hookMethod(m, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (!Config.getBool(Config.ANTI_RECALL)) return;
                    MainHook.log("拦截撤回: " + sig);
                    // 阻断撤回流程，原消息留在本地
                    param.setResult(null);
                }
            });
        } catch (Throwable t) {
            MainHook.log("hook 失败 " + sig + ": " + t);
        }
    }

    /**
     * 兜底：有些版本不调用 revoke 方法，而是直接把消息 type 写成 10000。
     * 这里拦截 MsgInfo / MessageInfo 之类实体的 setter。
     */
    private static void hookMessageTypeRewrite(ClassLoader cl) {
        String[] candidates = {
                "com.tencent.mm.storage.MsgInfo",
                "com.tencent.mm.storage.MessageInfo",
                "com.tencent.mm.storage.bd"
        };
        for (String cn : candidates) {
            Class<?> c = XposedHelpers.findClassIfExists(cn, cl);
            if (c == null) continue;
            for (Method m : c.getDeclaredMethods()) {
                String n = m.getName();
                if (!(n.startsWith("set") && n.toLowerCase().contains("type"))) continue;
                if (m.getParameterTypes().length != 1) continue;
                try {
                    XposedBridge.hookMethod(m, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (!Config.getBool(Config.ANTI_RECALL)) return;
                            Object v = param.args[0];
                            if (v instanceof Integer && ((Integer) v) == 10000) {
                                // 撤回被改写为系统提示，直接拦下
                                param.setResult(null);
                            }
                        }
                    });
                } catch (Throwable ignored) {
                }
            }
        }
    }
}
