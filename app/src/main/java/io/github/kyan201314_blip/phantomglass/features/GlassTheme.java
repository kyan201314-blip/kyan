package io.github.kyan201314_blip.phantomglass.features;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;

import io.github.kyan201314_blip.phantomglass.Config;
import io.github.kyan201314_blip.phantomglass.MainHook;

import java.lang.reflect.Method;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * 动漫液体玻璃主题（全局）。
 *
 * 1.1.0 重做：在原有玻璃基础上加入动漫风格的多段渐变与高光，
 * 并提供四套配色（极光 / 樱花 / 深海 / 墨白）。
 *
 * 覆盖微信所有 Activity：窗口背景 + 内容圆角 + 状态栏透明 + 模糊。
 * 不插控件、不改微信资源，卸载即恢复。
 */
public final class GlassTheme {

    // ── 配色方案 ──────────────────────────────────────────
    // 每套方案：深色三段 / 浅色三段 / 高光色

    private static final int[] AURORA_D = {0xFF1B2A4A, 0xFF142038, 0xFF070B14};
    private static final int[] AURORA_L = {0xFFF2F7FF, 0xFFE6EFFF, 0xFFD9E6FA};
    private static final int   AURORA_H = 0x336EA8FF;

    private static final int[] SAKURA_D = {0xFF3A2030, 0xFF2A1622, 0xFF120810};
    private static final int[] SAKURA_L = {0xFFFFF3F7, 0xFFFDE8EF, 0xFFF8DCE7};
    private static final int   SAKURA_H = 0x33FF8FB1;

    private static final int[] OCEAN_D  = {0xFF0D2C3A, 0xFF0A2029, 0xFF04101A};
    private static final int[] OCEAN_L  = {0xFFEFFBFF, 0xFFE0F5FB, 0xFFCDECF5};
    private static final int   OCEAN_H  = 0x3322D3EE;

    private static final int[] MONO_D   = {0xFF1C1C1E, 0xFF141416, 0xFF0A0A0C};
    private static final int[] MONO_L   = {0xFFF7F7F8, 0xFFEFEFF1, 0xFFE5E5E8};
    private static final int   MONO_H   = 0x33FFFFFF;

    private static final int RADIUS_DP = 20;

    private GlassTheme() {}

    public static void install(XC_LoadPackage.LoadPackageParam lp) {
        ClassLoader cl = lp.classLoader;
        Class<?> activity;
        try {
            activity = XposedHelpers.findClass("android.app.Activity", cl);
        } catch (Throwable t) {
            MainHook.log("GlassTheme: 找不到 Activity");
            return;
        }

        hook(activity, "setContentView", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam p) {
                if (!Config.getBool(Config.GLASS_UI)) return;
                apply((Activity) p.thisObject);
            }
        });

        hook(activity, "onResume", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam p) {
                if (!Config.getBool(Config.GLASS_UI)) return;
                Activity a = (Activity) p.thisObject;
                bars(a);
                blur(a);
            }
        });
    }

    private static void hook(Class<?> c, String name, XC_MethodHook cb) {
        try {
            XposedBridge.hookAllMethods(c, name, cb);
        } catch (Throwable t) {
            MainHook.log("GlassTheme hook " + name + " 失败: " + t);
        }
    }

    private static void apply(Activity a) {
        try {
            Window w = a.getWindow();
            if (w == null) return;

            boolean dark = isDark(a);
            String scheme = Config.getString(Config.GLASS_TINT);
            boolean anime = Config.getBool(Config.GLASS_ANIME);

            int[] colors = pick(scheme, dark);
            int highlight = pickH(scheme);

            // 动漫模式：四段渐变，多一段高光过渡
            GradientDrawable bg;
            if (anime) {
                bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                        new int[]{highlight, colors[0], colors[1], colors[2]});
            } else {
                bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors);
            }
            bg.setCornerRadius(0f);
            w.setBackgroundDrawable(bg);

            ViewGroup content = a.findViewById(android.R.id.content);
            if (content != null) {
                content.setClipToOutline(true);
                GradientDrawable cbg = new GradientDrawable();
                cbg.setShape(GradientDrawable.RECTANGLE);
                cbg.setColor(Color.TRANSPARENT);
                cbg.setCornerRadius(dp(a, RADIUS_DP));
                content.setBackground(cbg);
                content.setOutlineProvider(new android.view.ViewOutlineProvider() {
                    @Override
                    public void getOutline(View v, android.graphics.Outline o) {
                        o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(a, RADIUS_DP));
                    }
                });
            }

            bars(a);
            blur(a);
        } catch (Throwable t) {
            MainHook.log("GlassTheme 应用失败: " + t);
        }
    }

    private static int[] pick(String scheme, boolean dark) {
        switch (scheme == null ? "" : scheme) {
            case "sakura": return dark ? SAKURA_D : SAKURA_L;
            case "ocean":  return dark ? OCEAN_D  : OCEAN_L;
            case "mono":   return dark ? MONO_D   : MONO_L;
            default:       return dark ? AURORA_D : AURORA_L;
        }
    }

    private static int pickH(String scheme) {
        switch (scheme == null ? "" : scheme) {
            case "sakura": return SAKURA_H;
            case "ocean":  return OCEAN_H;
            case "mono":   return MONO_H;
            default:       return AURORA_H;
        }
    }

    private static void bars(Activity a) {
        try {
            Window w = a.getWindow();
            if (w == null) return;
            w.setStatusBarColor(Color.TRANSPARENT);
            w.setNavigationBarColor(Color.TRANSPARENT);

            View decor = w.getDecorView();
            if (decor == null) return;

            int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;

            if (Build.VERSION.SDK_INT >= 26 && !isDark(a)) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= 27) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
            }
            decor.setSystemUiVisibility(flags);
        } catch (Throwable ignored) {
        }
    }

    private static void blur(Activity a) {
        int radius = Config.getInt(Config.GLASS_BLUR, 20);
        if (Build.VERSION.SDK_INT < 31 || radius <= 0) return;
        try {
            View decor = a.getWindow() == null ? null : a.getWindow().getDecorView();
            if (decor == null) return;

            Class<?> re = Class.forName("android.graphics.RenderEffect");
            Class<?> sf = Class.forName("android.graphics.Shader$TileMode");
            Object clamp = sf.getEnumConstants()[0];
            Method create = re.getMethod("createBlurEffect", float.class, float.class, sf);
            Object effect = create.invoke(null, (float) radius, (float) radius, clamp);
            View.class.getMethod("setRenderEffect", re).invoke(decor, effect);
        } catch (Throwable t) {
            MainHook.log("模糊不可用: " + t.getMessage());
        }
    }

    private static boolean isDark(Activity a) {
        try {
            int mode = a.getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK;
            return mode == Configuration.UI_MODE_NIGHT_YES;
        } catch (Throwable t) {
            return true;
        }
    }

    private static float dp(Activity a, float v) {
        return v * a.getResources().getDisplayMetrics().density;
    }
}
