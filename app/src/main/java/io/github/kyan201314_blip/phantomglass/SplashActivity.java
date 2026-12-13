package io.github.kyan201314_blip.phantomglass;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * 启动提示页。
 *
 * 首次打开（或新版本）时显示「本模块为公益模块」与更新内容，
 * 确认按钮倒计时 5 秒后才可点击。
 */
public class SplashActivity extends Activity {

    private static final int INK      = 0xFF2A3446;
    private static final int INK_SOFT = 0xFF5A677D;
    private static final int ACCENT   = 0xFF3D7EFF;
    private static final int PINK     = 0xFFFF6B9D;

    private static final int COUNTDOWN = 5;

    private TextView confirmBtn;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 26) {
            w.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }

        FrameLayout frame = new FrameLayout(this);
        frame.setBackground(drawable("bg_main"));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(64), dp(24), dp(40));

        // 顶部标签
        TextView tag = new TextView(this);
        tag.setText("PHANTOM GLASS");
        tag.setTextSize(11);
        tag.setTextColor(PINK);
        tag.setLetterSpacing(0.22f);
        tag.setGravity(Gravity.CENTER);
        root.addView(tag, wrapParams(0));

        // 主标题：本模块为公益模块
        TextView title = new TextView(this);
        title.setText("本模块为公益模块");
        title.setTextSize(30);
        title.setTextColor(INK);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setGravity(Gravity.CENTER);
        root.addView(title, wrapParams(16));

        // 副标题
        TextView sub = new TextView(this);
        sub.setText("完全免费 · 无广告 · 无内购 · 无任何收费项目");
        sub.setTextSize(13);
        sub.setTextColor(INK_SOFT);
        sub.setGravity(Gravity.CENTER);
        root.addView(sub, wrapParams(10));

        // 分割线
        View line = new View(this);
        GradientDrawable lg = new GradientDrawable();
        lg.setColor(0x223D7EFF);
        lg.setCornerRadius(dp(1));
        line.setBackground(lg);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(2));
        llp.topMargin = dp(26);
        llp.bottomMargin = dp(26);
        root.addView(line, llp);

        // 更新内容卡片
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(20), dp(20), dp(20));
        card.setBackground(drawable("card_glass"));

        TextView cardTitle = new TextView(this);
        cardTitle.setText("v" + Config.VERSION + " 更新内容");
        cardTitle.setTextSize(16);
        cardTitle.setTextColor(INK);
        cardTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        card.addView(cardTitle);

        TextView body = new TextView(this);
        body.setText(CHANGELOG);
        body.setTextSize(13);
        body.setTextColor(INK_SOFT);
        body.setLineSpacing(dp(6), 1f);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(14);
        card.addView(body, blp);

        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(4);
        root.addView(card, clp);

        // 免责声明
        TextView note = new TextView(this);
        note.setText("本模块仅供学习交流使用，请勿用于商业用途。\n"
                + "使用本模块产生的一切后果由使用者自行承担。");
        note.setTextSize(11);
        note.setTextColor(INK_SOFT);
        note.setLineSpacing(dp(4), 1f);
        note.setGravity(Gravity.CENTER);
        root.addView(note, wrapParams(22));

        // 确认按钮
        confirmBtn = new TextView(this);
        confirmBtn.setTextSize(16);
        confirmBtn.setTextColor(Color.WHITE);
        confirmBtn.setGravity(Gravity.CENTER);
        confirmBtn.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{ACCENT, PINK});
        bg.setCornerRadius(dp(18));
        confirmBtn.setBackground(bg);
        confirmBtn.setPadding(0, dp(16), 0, dp(16));
        confirmBtn.setEnabled(false);
        confirmBtn.setAlpha(0.5f);

        LinearLayout.LayoutParams fplp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fplp.topMargin = dp(8);
        root.addView(confirmBtn, fplp);

        scroll.addView(root);
        frame.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(frame);

        startCountdown();
    }

    private static final String CHANGELOG =
            "· 新增启动提示页，首次打开展示公益声明\n"
          + "· 设置界面重新整理为四大板块，更好找\n"
          + "· 底部导航第四个入口改为「设置」\n"
          + "· 设置中新增作者 QQ 与项目仓库入口\n"
          + "· 扩展微信版本兼容范围，8.0.70 - 8.0.85 均可尝试\n"
          + "· 适配更多机型，去除机型相关硬编码判定\n"
          + "· 修复若干崩溃与功能失效问题\n"
          + "· 优化钩子扫描逻辑，减少启动耗时";

    /** 5 秒倒计时，期间按钮禁用。 */
    private void startCountdown() {
        tick(COUNTDOWN);
    }

    private void tick(final int remain) {
        if (isFinishing()) return;
        if (remain > 0) {
            confirmBtn.setText("请先阅读（" + remain + " 秒）");
            handler.postDelayed(() -> tick(remain - 1), 1000);
        } else {
            confirmBtn.setText("我已了解，进入设置");
            confirmBtn.setEnabled(true);
            confirmBtn.setAlpha(1f);
            confirmBtn.setOnClickListener(v -> {
                confirmBtn.setEnabled(false);
                Config.ui(this).edit().putBoolean(Config.SPLASH_ACK, true).apply();
                startActivity(new Intent(this, SettingsActivity.class));
                finish();
            });
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        // 提示页不允许返回键跳过
        if (confirmBtn != null && confirmBtn.isEnabled()) {
            super.onBackPressed();
        }
    }

    private LinearLayout.LayoutParams wrapParams(int topMargin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topMargin);
        return lp;
    }

    private android.graphics.drawable.Drawable drawable(String name) {
        int id = getResources().getIdentifier(name, "drawable", getPackageName());
        if (id != 0) {
            try {
                return getDrawable(id);
            } catch (Throwable ignored) {
            }
        }
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFFF4F7FF, 0xFFE8EEFF, 0xFFFDF0F6});
        return g;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}
