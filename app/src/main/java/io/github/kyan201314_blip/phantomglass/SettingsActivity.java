package io.github.kyan201314_blip.phantomglass;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.HashMap;
import java.util.Map;

/**
 * 幻璃 设置界面 —— 动漫毛玻璃风格。
 *
 * 布局参照：顶部标题 + 主视觉卡片 + 双列数据卡 + 信息列表 + 底部悬浮导航。
 */
public class SettingsActivity extends Activity {

    // 浅色系文字（背景是浅色动漫渐变）
    private static final int INK       = 0xFF2A3446;
    private static final int INK_SOFT  = 0xFF5A677D;
    private static final int INK_DIM   = 0xFF8A94A6;
    private static final int ACCENT    = 0xFF3D7EFF;
    private static final int PINK      = 0xFFFF6B9D;
    private static final int GREEN     = 0xFF2FBF71;

    private SharedPreferences sp;
    private final Map<String, View> inputs = new HashMap<>();
    private LinearLayout current;
    private TextView updateStatus;
    private FrameLayout rootFrame;
    private TextView statCount;
    /** 四个板块容器，导航切换时只显示其中一个 */
    private final LinearLayout[] pages = new LinearLayout[4];
    private final TextView[] navLabels = new TextView[4];
    private final TextView[] navIcons = new TextView[4];
    private int curPage = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sp = Config.ui(this);

        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 26) {
            w.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }

        rootFrame = new FrameLayout(this);
        rootFrame.setBackground(drawable("bg_main"));

        ScrollView scroll = new ScrollView(this);
        mainScroll = scroll;
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(44), dp(18), dp(110)); // 底部留出导航栏空间

        header(root);
        heroCard(root);

        // 四个板块容器
        for (int i = 0; i < 4; i++) {
            pages[i] = new LinearLayout(this);
            pages[i].setOrientation(LinearLayout.VERTICAL);
            root.addView(pages[i], new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            pages[i].setVisibility(i == 0 ? View.VISIBLE : View.GONE);
        }
        LinearLayout root0 = pages[0], root1 = pages[1], root2 = pages[2], root3 = pages[3];
        statCards(root0);
        infoCard(root0);

        // ═══ 板块一：本小姐的地盘（核心增强）═══
        sectionTitle(root0, "本小姐的地盘", "核心功能，装了就用");
        card(root0, "防撤回", () -> {
            toggle(Config.ANTI_RECALL, "开启防撤回", "对方撤回的消息仍留在本地");
            divider();
            toggle(Config.ANTI_REVOKE_GROUP, "群聊防撤回", "群消息撤回同样拦截");
            divider();
            toggle(Config.SHOW_REVOKE_TEXT, "显示撤回内容", "在会话里标出原文");
            divider();
            toggle(Config.ANTI_REVOKE_SELF, "禁止自己撤回", "你撤回时不再真正删除");
        });

        card(root0, "扫码与登录", () -> {
            toggle(Config.SCAN_UNLOCK, "解除扫码限制", "放开设备校验、登录上限与 root 检测");
            divider();
            toggle(Config.HIDE_ONLINE, "隐藏在线状态", "不让对方看到你在线");
        });

        card(root0, "消息与文件", () -> {
            toggle(Config.UNLIMIT_FILE, "解除文件大小限制", "可发送超过 100MB 的文件");
            divider();
            toggle(Config.UNLIMIT_VIDEO, "解除视频时长限制", "朋友圈视频不限 30 秒");
            divider();
            toggle(Config.NO_TYPING_TIP, "关闭输入提示音", "打字不再有提示");
            divider();
            toggle(Config.ANTI_SHAKE, "关闭震动反馈", "全局去掉震动");
        });

        card(root0, "虚拟定位", () -> {
            toggle(Config.FAKE_LOCATION, "启用虚拟定位", "需要微信已有定位权限");
            divider();
            field(Config.LOCATION_VALUE, "坐标", "纬度,经度  例 39.9042,116.4074");
        });

        // ═══ 板块二：调教设置（外观与体验）═══
        sectionTitle(root1, "调教设置", "外观、性能与隐私");
        card(root1, "液体玻璃 · 动漫", () -> {
            toggle(Config.GLASS_UI, "启用玻璃主题", "全局界面换成液体玻璃");
            divider();
            toggle(Config.GLASS_ANIME, "动漫高光", "四段渐变 + 高光过渡");
            divider();
            choice(Config.GLASS_TINT, "配色方案",
                    new String[]{"极光", "樱花", "深海", "墨白"},
                    new String[]{"aurora", "sakura", "ocean", "mono"});
            divider();
            field(Config.GLASS_BLUR, "模糊强度", "10 - 30，Android 12 以下自动降级");
        });

        card(root1, "隐私增强", () -> {
            toggle(Config.HIDE_TYPING, "隐藏正在输入", "对方看不到你在打字");
            divider();
            toggle(Config.HIDE_READ, "隐藏已读", "不回传已读状态");
            divider();
            toggle(Config.ANTI_DELETE, "防删除好友提示", "对方删你后仍可正常查看会话");
            divider();
            toggle(Config.ANTI_SCREENSHOT, "防截图提示", "聊天页禁止截屏");
            divider();
            toggle(Config.NO_TICK, "清除朋友圈红点", "未读计数归零");
            divider();
            toggle(Config.ANTI_ALERT, "防拍一拍", "对方拍你时不震动");
        });

        card(root1, "性能与外观", () -> {
            toggle(Config.NO_AUTO_UPDATE, "屏蔽自动更新", "不自动下载微信新版本");
            divider();
            toggle(Config.CLEAN_ENTRY, "精简菜单", "去掉长按菜单里的冗余项");
            divider();
            toggle(Config.ANTI_BACKFLOW, "防后台唤醒", "减少后台自启与推送唤醒");
            divider();
            field(Config.FONT_SCALE, "字体缩放", "0.8 - 1.3，默认 1.0");
            divider();
            field(Config.ANIM_SPEED, "动画速度", "0.5 - 2.0，默认 1.0");
        });

        // ═══ 板块三：更多 ═══
        sectionTitle(root2, "更多", "更新与进阶");
        card(root2, "更新", () -> {
            toggle(Config.UPDATE_AUTO, "自动检查更新", "每 24 小时检查一次");
            divider();
            updateRow();
            divider();
            field(Config.UPDATE_URL, "更新源", "version.json 地址");
        });

        developerCard(root3);

        scroll.addView(root);
        rootFrame.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        bottomNav();
        setContentView(rootFrame);

        if (UpdateChecker.shouldCheck(this)) {
            UpdateChecker.check(this, this::showUpdateIfAny);
        }
    }

    // ── 顶部标题 ──────────────────────────────────────────

    private void header(LinearLayout root) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView icon = new TextView(this);
        icon.setText("⌂");
        icon.setTextSize(26);
        icon.setTextColor(INK);
        row.addView(icon);

        row.addView(new View(this), new LinearLayout.LayoutParams(
                0, 1, 1f));

        TextView power = new TextView(this);
        power.setText("⏻");
        power.setTextSize(24);
        power.setTextColor(INK);
        row.addView(power);

        root.addView(row);

        TextView t = new TextView(this);
        t.setText("哼，幻璃才不是给你玩的");
        t.setTextSize(30);
        t.setTextColor(INK);
        t.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        t.setLineSpacing(dp(6), 1f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14);
        root.addView(t, lp);
    }

    // ── 主视觉卡 ──────────────────────────────────────────

    private void heroCard(LinearLayout root) {
        FrameLayout hero = new FrameLayout(this);
        hero.setBackground(drawable("card_glass"));

        // 内部渐变色块，模拟动漫主视觉
        View art = new View(this);
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFFBBD8FF, 0xFFD9E6FF, 0xFFFFE3F0, 0xFFFFF3D6});
        g.setCornerRadius(dp(24));
        art.setBackground(g);
        FrameLayout.LayoutParams alp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(190));
        alp.setMargins(dp(10), dp(10), dp(10), dp(10));
        hero.addView(art, alp);

        // 角标
        TextView badge = new TextView(this);
        badge.setText("LKM");
        badge.setTextSize(10);
        badge.setTextColor(Color.WHITE);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xCC2A3446);
        bg.setCornerRadius(dp(8));
        badge.setBackground(bg);
        badge.setPadding(dp(8), dp(4), dp(8), dp(4));
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.setMargins(dp(24), dp(24), 0, 0);
        hero.addView(badge, blp);

        // 中间装饰文字
        TextView deco = new TextView(this);
        deco.setText("幻 璃");
        deco.setTextSize(38);
        deco.setTextColor(0x662A3446);
        deco.setLetterSpacing(0.3f);
        deco.setGravity(Gravity.CENTER);
        hero.addView(deco, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(22);
        root.addView(hero, lp);
    }

    // ── 双列数据卡 ────────────────────────────────────────

    private void statCards(LinearLayout root) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        row.addView(statCardLive(countEnabled()));
        View gap = new View(this);
        row.addView(gap, new LinearLayout.LayoutParams(dp(12), 1));
        row.addView(statCard(String.valueOf(Config.VERSION), "本小姐的版本"));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        root.addView(row, lp);
    }

    private View statCardLive(int count) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(20), dp(20), dp(20));
        box.setBackground(drawable("card_stat"));

        statCount = new TextView(this);
        statCount.setText(String.valueOf(count));
        statCount.setTextSize(30);
        statCount.setTextColor(INK);
        statCount.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        box.addView(statCount);

        TextView l = new TextView(this);
        l.setText("已开启的功能");
        l.setTextSize(12);
        l.setTextColor(INK_SOFT);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        box.addView(l, lp);

        box.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return box;
    }

    private View statCard(String value, String label) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(20), dp(20), dp(20));
        box.setBackground(drawable("card_stat"));

        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(30);
        v.setTextColor(INK);
        v.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        box.addView(v);

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(12);
        l.setTextColor(INK_SOFT);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        box.addView(l, lp);

        LinearLayout.LayoutParams wrap = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        box.setLayoutParams(wrap);
        return box;
    }

    private void refreshCount() {
        if (statCount == null) return;
        statCount.setText(String.valueOf(countEnabled()));
    }

    private int countEnabled() {
        int n = 0;
        String[] keys = {
                Config.ANTI_RECALL, Config.ANTI_REVOKE_GROUP, Config.SHOW_REVOKE_TEXT,
                Config.ANTI_REVOKE_SELF, Config.SCAN_UNLOCK, Config.HIDE_ONLINE,
                Config.GLASS_UI, Config.GLASS_ANIME, Config.HIDE_TYPING, Config.HIDE_READ,
                Config.ANTI_DELETE, Config.ANTI_SCREENSHOT, Config.NO_TICK, Config.ANTI_ALERT,
                Config.UNLIMIT_FILE, Config.UNLIMIT_VIDEO, Config.NO_TYPING_TIP, Config.ANTI_SHAKE,
                Config.NO_AUTO_UPDATE, Config.CLEAN_ENTRY, Config.ANTI_BACKFLOW,
                Config.FAKE_LOCATION, Config.UPDATE_AUTO
        };
        for (String k : keys) if (sp.getBoolean(k, defaultOn(k))) n++;
        return n;
    }

    // ── 信息卡 ────────────────────────────────────────────

    private void infoCard(LinearLayout root) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), dp(8));
        box.setBackground(drawable("card_glass"));

        infoRow(box, "本小姐的版本", "v" + Config.VERSION, false);
        infoRow(box, "适配的微信", "8.0.80", true);
        infoRow(box, "内核（看不懂吧？）", shortKernel(), true);
        infoRow(box, "你这台破机器", Build.MANUFACTURER + " " + Build.MODEL, true);
        infoRow(box, "系统版本", "Android " + Build.VERSION.RELEASE
                + " (API " + Build.VERSION.SDK_INT + ")", true);
        infoRow(box, "作用域", "com.tencent.mm", true);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        root.addView(box, lp);
    }

    private String shortKernel() {
        String v = System.getProperty("os.version", "unknown");
        return v.length() > 26 ? v.substring(0, 26) + "…" : v;
    }

    private void infoRow(LinearLayout parent, String label, String value, boolean line) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(16), 0, dp(16));

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(14);
        l.setTextColor(INK);
        row.addView(l, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(12);
        v.setTextColor(INK_SOFT);
        v.setGravity(Gravity.END);
        v.setMaxLines(2);
        row.addView(v);

        if (line) {
            LinearLayout wrap = new LinearLayout(this);
            wrap.setOrientation(LinearLayout.VERTICAL);
            wrap.addView(row);
            View d = new View(this);
            d.setBackgroundColor(0x1A2A3446);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
            wrap.addView(d, dlp);
            parent.addView(wrap);
        } else {
            parent.addView(row);
        }
    }

    // ── 底部导航 ──────────────────────────────────────────

    private void bottomNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setBackground(drawable("nav_bar"));
        nav.setPadding(dp(8), dp(10), dp(8), dp(10));

        nav.addView(navItem("⌂", "本小姐的地盘", v -> switchPage(0)));
        nav.addView(navItem("⚙", "调教设置", v -> switchPage(1)));
        nav.addView(navItem("◈", "权限乞丐", v -> showPermissionInfo()));
        nav.addView(navItem("✦", "设置", v -> showSettingsDialog()));

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.BOTTOM;
        lp.setMargins(dp(18), 0, dp(18), dp(22));
        rootFrame.addView(nav, lp);
    }

    /** 切换板块。 */
    private void switchPage(int idx) {
        curPage = idx;
        for (int i = 0; i < 4; i++) {
            if (pages[i] != null) {
                pages[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
            }
        }
        refreshNav();
        scrollToTop();
    }

    /** 刷新导航选中态。 */
    private void refreshNav() {
        for (int i = 0; i < 4; i++) {
            boolean on = (i == curPage);
            if (navIcons[i] != null) navIcons[i].setTextColor(on ? ACCENT : INK_DIM);
            if (navLabels[i] != null) navLabels[i].setTextColor(on ? ACCENT : INK_DIM);
        }
    }

    private int navIndex = 0;

    private View navItem(String icon, String label, View.OnClickListener click) {
        final int myIdx = navIndex++;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(8), dp(6), dp(8), dp(6));

        TextView i = new TextView(this);
        i.setText(icon);
        i.setTextSize(18);
        i.setTextColor(myIdx == 0 ? ACCENT : INK_DIM);
        i.setGravity(Gravity.CENTER);
        box.addView(i);
        if (myIdx < 4) navIcons[myIdx] = i;

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(9);
        l.setTextColor(myIdx == 0 ? ACCENT : INK_DIM);
        l.setGravity(Gravity.CENTER);
        if (myIdx < 4) navLabels[myIdx] = l;
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(3);
        box.addView(l, lp);

        box.setOnClickListener(click);

        LinearLayout.LayoutParams wrap = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        box.setLayoutParams(wrap);
        return box;
    }

    private ScrollView mainScroll;

    /** 板块标题。 */
    private void sectionTitle(LinearLayout root, String title, String desc) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(18);
        lp.bottomMargin = dp(6);
        lp.leftMargin = dp(6);
        root.addView(box, lp);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(17);
        t.setTextColor(INK);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        box.addView(t);

        TextView d = new TextView(this);
        d.setText(desc);
        d.setTextSize(11);
        d.setTextColor(INK_DIM);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = dp(3);
        box.addView(d, dlp);
    }

    private void scrollToTop() {
        if (mainScroll != null) mainScroll.smoothScrollTo(0, 0);
    }

    /** 调教设置：快捷跳到各项设置。 */
    /** 设置：作者信息、仓库入口与模块状态。 */
    private void showSettingsDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(18), dp(22), dp(10));

        // 作者
        box.addView(dialogLabel("创作者"));
        box.addView(dialogValue("幻璃 · PhantomGlass", INK, 16));
        box.addView(dialogRow("作者 QQ", Config.AUTHOR_QQ, v -> copy("QQ", Config.AUTHOR_QQ)));
        box.addView(dialogRow("项目仓库", "kyan201314-blip/kyan",
                v -> openUrl(Config.REPO_URL)));
        box.addView(dialogRow("模块发布", "Xposed-Modules-Repo",
                v -> openUrl(Config.RELEASE_URL)));

        // 模块状态
        box.addView(dialogLabel("模块信息"));
        box.addView(dialogRow("模块名", Config.MODULE_NAME, null));
        box.addView(dialogRow("包名", getPackageName(), v -> copy("包名", getPackageName())));
        box.addView(dialogRow("版本", "v" + Config.VERSION + " (" + Config.VERSION_CODE + ")", null));
        box.addView(dialogRow("目标应用", "com.tencent.mm", null));
        box.addView(dialogRow("适配微信", "8.0.70 - 8.0.85", null));
        box.addView(dialogRow("最低系统", "Android 8.0", null));
        box.addView(dialogRow("模块类型", "LSPosed / Xposed (API 82)", null));

        // 使用说明
        box.addView(dialogLabel("使用说明"));
        TextView tip = new TextView(this);
        tip.setText("在 LSPosed 中启用本模块，作用域只勾选微信，"
                + "然后强行停止微信重新打开即可生效。\n\n"
                + "作用域请勿勾选系统框架，否则可能导致无法开机。");
        tip.setTextSize(12);
        tip.setTextColor(INK_SOFT);
        tip.setLineSpacing(dp(4), 1f);
        box.addView(tip, wrapParams(6));

        ScrollView sv = new ScrollView(this);
        sv.addView(box);

        new AlertDialog.Builder(this)
                .setTitle("设置")
                .setView(sv)
                .setPositiveButton("关闭", null)
                .show();
    }

    private TextView dialogLabel(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(11);
        v.setTextColor(PINK);
        v.setLetterSpacing(0.1f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(16);
        lp.bottomMargin = dp(4);
        v.setLayoutParams(lp);
        return v;
    }

    private TextView dialogValue(String t, int color, int size) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return v;
    }

    private View dialogRow(String label, String value, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(9), 0, dp(9));

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(13);
        l.setTextColor(INK_SOFT);
        row.addView(l);

        row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(13);
        v.setTextColor(click != null ? ACCENT : INK);
        row.addView(v);

        if (click != null) row.setOnClickListener(click);
        return row;
    }

    private void copy(String what, String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(what, text));
            toast("已复制" + what + "：" + text);
        }
    }

    private void openUrl(String url) {
        try {
            startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse(url)));
        } catch (Throwable t) {
            copy("链接", url);
        }
    }

    /** 权限乞丐：显示当前授予的权限状态。 */
    private void showPermissionInfo() {
        StringBuilder sb = new StringBuilder();
        sb.append("LSPosed 作用域：").append(sp.getBoolean("scope_ok", true) ? "已勾选微信" : "未勾选").append("\n");
        sb.append("网络权限：").append(hasPerm("android.permission.INTERNET") ? "已授予" : "未授予").append("\n");
        sb.append("安装权限：").append(canInstall() ? "已允许" : "未允许").append("\n");
        sb.append("通知权限：").append(hasPerm("android.permission.POST_NOTIFICATIONS") ? "已授予" : "未授予").append("\n");
        sb.append("\n这些权限在系统设置里管理，本模块只做读取。");
        new AlertDialog.Builder(this)
                .setTitle("权限乞丐")
                .setMessage(sb.toString())
                .setPositiveButton("去设置", (d, w) -> {
                    try {
                        startActivity(new android.content.Intent(
                                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.parse("package:" + getPackageName())));
                    } catch (Throwable ignored) {
                    }
                })
                .setNegativeButton("关闭", null)
                .show();
    }

    private boolean hasPerm(String p) {
        return checkSelfPermission(p) == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    private boolean canInstall() {
        try {
            return getPackageManager().canRequestPackageInstalls();
        } catch (Throwable t) {
            return true;
        }
    }

    /** 塞模块的地方：显示模块状态与作用域。 */
    private void showModuleInfo() {
        StringBuilder sb = new StringBuilder();
        sb.append("模块名：").append(Config.MODULE_NAME).append("\n");
        sb.append("包名：").append(getPackageName()).append("\n");
        sb.append("版本：v").append(Config.VERSION).append(" (").append(Config.VERSION_CODE).append(")\n");
        sb.append("目标：com.tencent.mm\n");
        sb.append("适配微信：8.0.80\n\n");
        sb.append("在 LSPosed 里启用本模块，作用域只勾选微信，");
        sb.append("然后强制停止微信重新打开即可生效。");
        new AlertDialog.Builder(this)
                .setTitle("塞模块的地方")
                .setMessage(sb.toString())
                .setPositiveButton("确定", null)
                .show();
    }

    // ── 更新 ──────────────────────────────────────────────

    private void updateRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(12), 0, dp(12));

        TextView btn = new TextView(this);
        btn.setText("检查更新");
        btn.setTextSize(14);
        btn.setTextColor(Color.WHITE);
        btn.setGravity(Gravity.CENTER);
        btn.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(ACCENT);
        bg.setCornerRadius(dp(14));
        btn.setBackground(bg);
        btn.setPadding(0, dp(12), 0, dp(12));
        btn.setOnClickListener(v -> {
            updateStatus.setText("正在检查…");
            UpdateChecker.check(this, this::showUpdateIfAny);
        });
        row.addView(btn);

        updateStatus = new TextView(this);
        updateStatus.setText("当前版本 v" + Config.VERSION);
        updateStatus.setTextSize(11);
        updateStatus.setTextColor(INK_DIM);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(9);
        row.addView(updateStatus, lp);

        current.addView(row);
    }

    private void showUpdateIfAny(UpdateChecker.Info info, String error) {
        if (info == null) {
            updateStatus.setText(error == null
                    ? "已是最新版本 v" + Config.VERSION
                    : "检查失败：" + error);
            return;
        }
        updateStatus.setText("发现新版本 v" + info.versionName);
        new AlertDialog.Builder(this)
                .setTitle("发现新版本 v" + info.versionName)
                .setMessage(info.changelog == null || info.changelog.isEmpty()
                        ? "点击下载更新" : info.changelog)
                .setPositiveButton("去下载", (d, w) ->
                        UpdateChecker.openDownload(this, info.apkUrl))
                .setNegativeButton("稍后", null)
                .setNeutralButton("忽略此版本", (d, w) -> sp.edit()
                        .putString(Config.UPDATE_SKIP_VER, info.versionName).apply())
                .show();
    }

    // ── 卡片 ──────────────────────────────────────────────

    interface Body { void build(); }

    private void card(LinearLayout root, String title, Body body) {
        TextView h = new TextView(this);
        h.setText(title);
        h.setTextSize(13);
        h.setTextColor(INK);
        h.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = dp(24);
        hlp.bottomMargin = dp(10);
        hlp.leftMargin = dp(6);
        root.addView(h, hlp);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(6), dp(18), dp(6));
        box.setBackground(drawable("card_glass"));

        LinearLayout prev = current;
        current = box;
        body.build();
        current = prev;

        root.addView(box, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void divider() {
        View v = new View(this);
        v.setBackgroundColor(0x1A2A3446);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        lp.topMargin = dp(2);
        lp.bottomMargin = dp(2);
        current.addView(v, lp);
    }

    private void toggle(String key, String label, String desc) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(13), 0, dp(13));

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(15);
        l.setTextColor(INK);
        left.addView(l);

        TextView d = new TextView(this);
        d.setText(desc);
        d.setTextSize(11);
        d.setTextColor(INK_DIM);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = dp(3);
        left.addView(d, dlp);

        row.addView(left, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        GlassSwitch sw = new GlassSwitch(this);
        sw.setChecked(sp.getBoolean(key, defaultOn(key)));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(dp(50), dp(30));
        slp.leftMargin = dp(14);
        row.addView(sw, slp);

        row.setOnClickListener(v -> sw.performClick());
        sw.setOnChange(checked -> {
            sp.edit().putBoolean(key, checked).apply();
            refreshCount();
        });

        inputs.put(key, sw);
        current.addView(row);
    }

    private void choice(String key, String label, String[] names, String[] values) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(16), 0, dp(16));

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(15);
        l.setTextColor(INK);
        row.addView(l, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView val = new TextView(this);
        val.setTextSize(13);
        val.setTextColor(ACCENT);
        String cur = sp.getString(key, values[0]);
        val.setText(displayName(cur, names, values));
        row.addView(val);

        row.setOnClickListener(v -> {
            int checked = 0;
            String c = sp.getString(key, values[0]);
            for (int i = 0; i < values.length; i++) if (values[i].equals(c)) checked = i;
            new AlertDialog.Builder(this)
                    .setTitle(label)
                    .setSingleChoiceItems(names, checked, (d, which) -> {
                        sp.edit().putString(key, values[which]).apply();
                        val.setText(names[which]);
                        d.dismiss();
                    })
                    .setNegativeButton("取消", null)
                    .show();
        });

        current.addView(row);
    }

    private String displayName(String v, String[] names, String[] values) {
        for (int i = 0; i < values.length; i++) if (values[i].equals(v)) return names[i];
        return names[0];
    }

    private void field(String key, String label, String desc) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(13), 0, dp(13));

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(15);
        l.setTextColor(INK);
        box.addView(l);

        TextView d = new TextView(this);
        d.setText(desc);
        d.setTextSize(11);
        d.setTextColor(INK_DIM);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = dp(3);
        box.addView(d, dlp);

        EditText et = new EditText(this);
        et.setText(sp.getString(key, ""));
        et.setTextSize(13);
        et.setTextColor(INK);
        et.setSingleLine(true);
        et.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0x33FFFFFF);
        bg.setCornerRadius(dp(12));
        bg.setStroke(dp(1), 0x33FFFFFF);
        et.setBackground(bg);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        elp.topMargin = dp(10);
        box.addView(et, elp);

        inputs.put(key, et);
        current.addView(box);
    }

    // ── 开发者 ────────────────────────────────────────────

    private void developerCard(LinearLayout root) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(20), dp(20), dp(20));
        card.setBackground(drawable("card_glass"));

        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(24);
        root.addView(card, clp);

        TextView tag = new TextView(this);
        tag.setText("DEVELOPER");
        tag.setTextSize(10);
        tag.setTextColor(PINK);
        tag.setLetterSpacing(0.18f);
        card.addView(tag);

        TextView author = new TextView(this);
        author.setText(Config.AUTHOR);
        author.setTextSize(24);
        author.setTextColor(INK);
        author.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.topMargin = dp(8);
        card.addView(author, alp);

        TextView contact = new TextView(this);
        contact.setText("QQ " + Config.AUTHOR_QQ);
        contact.setTextSize(14);
        contact.setTextColor(ACCENT);
        contact.setPadding(0, dp(10), 0, 0);
        contact.setOnClickListener(v -> copy("QQ", Config.AUTHOR_QQ));
        card.addView(contact);

        TextView repo = new TextView(this);
        repo.setText("项目仓库 →");
        repo.setTextSize(13);
        repo.setTextColor(PINK);
        repo.setPadding(0, dp(8), 0, 0);
        repo.setOnClickListener(v -> openUrl(Config.REPO_URL));
        card.addView(repo);

        TextView btn = new TextView(this);
        btn.setText("保存并生效");
        btn.setTextSize(15);
        btn.setTextColor(Color.WHITE);
        btn.setGravity(Gravity.CENTER);
        btn.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(ACCENT);
        bg.setCornerRadius(dp(16));
        btn.setBackground(bg);
        btn.setPadding(0, dp(15), 0, dp(15));
        btn.setOnClickListener(v -> {
            persistAll();
            toast("已保存，微信内实时生效");
        });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(18);
        card.addView(btn, blp);
    }

    // ── 逻辑 ──────────────────────────────────────────────

    private void persistAll() {
        SharedPreferences.Editor ed = sp.edit();
        for (Map.Entry<String, View> e : inputs.entrySet()) {
            View v = e.getValue();
            if (v instanceof GlassSwitch) {
                ed.putBoolean(e.getKey(), ((GlassSwitch) v).isChecked());
            } else if (v instanceof EditText) {
                ed.putString(e.getKey(), ((EditText) v).getText().toString().trim());
            }
        }
        ed.apply();
        Config.ui(this);
    }

    private boolean defaultOn(String key) {
        switch (key) {
            case Config.ANTI_RECALL:
            case Config.ANTI_REVOKE_GROUP:
            case Config.SHOW_REVOKE_TEXT:
            case Config.SCAN_UNLOCK:
            case Config.GLASS_UI:
            case Config.GLASS_ANIME:
            case Config.NO_TYPING_TIP:
            case Config.UNLIMIT_FILE:
            case Config.NO_AUTO_UPDATE:
            case Config.ANTI_DELETE:
            case Config.NO_TICK:
            case Config.UPDATE_AUTO:
                return true;
            default:
                return false;
        }
    }


    /** 运行时按名字取 drawable，避免依赖编译期生成的 R 类。 */
    private android.graphics.drawable.Drawable drawable(String name) {
        int id = getResources().getIdentifier(name, "drawable", getPackageName());
        if (id == 0) return null;
        if (Build.VERSION.SDK_INT >= 21) return getDrawable(id);
        return getResources().getDrawable(id);
    }

    private void toast(String m) {
        android.widget.Toast.makeText(this, m, android.widget.Toast.LENGTH_SHORT).show();
    }

    private LinearLayout.LayoutParams wrapParams(int topMargin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topMargin);
        return lp;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
