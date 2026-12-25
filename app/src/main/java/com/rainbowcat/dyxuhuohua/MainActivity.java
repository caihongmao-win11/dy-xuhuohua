package com.rainbowcat.dyxuhuohua;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.method.PasswordTransformationMethod;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 主界面（v1.7 起仿 SukiSU 风格重做，默认跟随系统深浅色）：
 * 第 1 页「续火花」——绿色主状态卡 + 数据小卡 + 自动任务 / 识别与文案 / 运行权限 / 运行日志；
 * 第 2 页「好友」——上一轮识别到的火花好友列表（头像首字、火花天数、已发送 / 失败 / 未发送状态）；
 * 第 3 页「设置」——SettingsPage（版本更新、账号、外观、关于、赞赏等）。
 */
public class MainActivity extends Activity {

    private static int C_BG = 0xFFF4F6F4;
    private static int C_CARD = 0xFFFFFFFF;
    private static int C_TEXT = 0xFF111513;
    private static int C_SUB = 0xFF6B7370;
    private static int C_HINT = 0xFFA0A7A4;
    private static int C_LINE = 0xFFEDEFEE;
    private static int C_INPUT = 0xFFF1F4F2;
    private static int C_PRIMARY = 0xFF17A65A;
    private static int C_ON_PRIMARY = 0xFFFFFFFF;
    private static int C_PRIMARY_PRESS = 0xFF128B4A;
    private static int C_PRIMARY_TINT = 0xFFE5F6EC;
    private static int C_PRIMARY_TINT_PRESS = 0xFFD4EFDF;
    private static int C_GREEN = 0xFF17A65A;
    private static int C_WARN = 0xFFD97706;
    private static int C_SWITCH_OFF = 0xFFD8DEDA;
    private static int C_NAV_PRESS = 0xFFF0F5F1;
    private static int C_LOG_TEXT = 0xFF4B5563;
    private static int C_HERO_START = 0xFF1FA85E;
    private static int C_HERO_END = 0xFF157A44;
    private static int C_HERO_BORDER = 0xFF157A44;
    private static int C_HERO_TEXT = 0xFFFFFFFF;
    private static int C_HERO_SUB = 0xFFD6F5E2;
    private static int C_HERO_ACCENT = 0xFFBDF6D4;
    private static int C_BANNER_START = 0xFFE9F8EF;
    private static int C_BANNER_END = 0xFFF8FCFA;
    private static int C_BANNER_BORDER = 0xFFCFEEDD;
    private static int C_PILL_BG = 0xFFF0F2F1;
    private static int C_STATUS_GREEN_BG = 0xFFE4F7EC;
    private static int C_STATUS_WARN_BG = 0xFFFFF4E5;
    private static int C_STATUS_ERR_BG = 0xFFFDECEC;
    private static int C_STATUS_ERR_TEXT = 0xFFD64545;
    private static int C_DANGER = 0xFFD94B4B;
    private static int C_LOGOUT_BG = 0xFFFFF1F0;
    private static int C_LOGOUT_PRESS = 0xFFFFE1DF;
    private static boolean openSettingsOnCreate = false;

    private SharedPreferences sp;

    private EditText apiKeyEt;
    private EditText apiUrlEt;
    private EditText apiModelEt;
    private EditText msgEt;
    private EditText hourEt;
    private EditText minuteEt;
    private EditText jitterEt;
    private EditText gapEt;
    private TextView detectedTotalTv;
    private Switch enableSw;

    private TextView loginStatusTv;
    private Button loginBtn;
    private TextView nextTimeTv;
    private TextView lastResultTv;
    private TextView overlayStateTv;
    private TextView exactStateTv;
    private TextView batteryStateTv;
    private TextView notificationStateTv;
    private TextView aiSummaryTv;
    private TextView aiArrowTv;
    private TextView keyToggleTv;
    private LinearLayout aiPanel;
    private TextView logTv;

    private static final int TAB_HOME = 0;
    private static final int TAB_FRIENDS = 1;
    private static final int TAB_SETTINGS = 2;
    private static final int TAB_COUNT = 3;
    private int currentTab = TAB_HOME;
    private FrameLayout[] tabContainers = new FrameLayout[TAB_COUNT];
    private ScrollView[] tabScrolls = new ScrollView[TAB_COUNT];
    private LinearLayout[] tabContents = new LinearLayout[TAB_COUNT];
    private FrameLayout homeContainer;
    private ScrollView homeScroll;
    private LinearLayout homeContent;
    private Button homeSaveBtn;
    private FrameLayout navHost;
    private LinearLayout legacyNavContainer;
    private LiquidGlassNavView glassNav;
    private SettingsPage settingsPage;
    private ScrollView settingsScroll;

    // 传统底栏（3 项）与液态玻璃底栏共用：第 2 项为「设置」，更新红点落在这里
    private LinearLayout[] navItems = new LinearLayout[TAB_COUNT];
    private final FrameLayout[] navIconWraps = new FrameLayout[TAB_COUNT];
    private final ImageView[] navIcons = new ImageView[TAB_COUNT];
    private final TextView[] navLabels = new TextView[TAB_COUNT];
    private View navSettingsDot;
    private LinearLayout updateBanner;
    private TextView updateBannerTitle;
    private TextView updateBannerSub;

    // —— v1.7 首页「续火花信息」状态卡与数据小卡 ——
    private GradientDrawable heroBgDrawable;
    private TextView heroBadgeTv;
    private TextView heroTitleTv;
    private TextView heroSubTv;
    private TextView heroCheckTv;
    private TextView statFriendsTv;
    private TextView statSentTv;
    private TextView statDaysTv;

    // —— v1.7 好友列表页 ——
    private LinearLayout friendListBox;
    private LinearLayout friendSummaryRow;
    private TextView friendTimeTv;
    private LinearLayout friendEmptyBox;
    private String lastFriendSignature = "";

    private boolean keyVisible = false;
    private boolean aiExpanded = false;

    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final Runnable uiTick = new Runnable() {
        @Override
        public void run() {
            refreshLog();
            refreshHeroClock();
            refreshFriendsIfChanged();
            uiHandler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        UiTheme.applyActivityTheme(this);
        super.onCreate(savedInstanceState);
        bindThemeColors();
        applySystemBars();
        TaskLog.attach(getApplicationContext());
        sp = getSharedPreferences(AlarmScheduler.PREFS, MODE_PRIVATE);
        requestNotificationPermissionIfNeeded();
        buildUi();
        loadPrefs();
        refreshStatus();
        refreshLog();
        if (settingsPage != null) settingsPage.autoCheckIfNeeded();
        updateNavStyle();
        if (openSettingsOnCreate) {
            openSettingsOnCreate = false;
            selectTab(TAB_SETTINGS);
        }
    }

    private void bindThemeColors() {
        UiTheme.Palette p = UiTheme.palette(this);
        C_BG = p.bg;
        C_CARD = p.card;
        C_TEXT = p.text;
        C_SUB = p.sub;
        C_HINT = p.hint;
        C_LINE = p.line;
        C_INPUT = p.input;
        C_PRIMARY = p.primary;
        C_ON_PRIMARY = p.onPrimary;
        C_PRIMARY_PRESS = p.primaryPress;
        C_PRIMARY_TINT = p.primaryTint;
        C_PRIMARY_TINT_PRESS = p.primaryTintPress;
        C_GREEN = p.green;
        C_WARN = p.warn;
        C_SWITCH_OFF = p.switchOff;
        C_NAV_PRESS = p.navPress;
        C_LOG_TEXT = p.logText;
        C_HERO_START = p.heroStart;
        C_HERO_END = p.heroEnd;
        C_HERO_BORDER = p.heroBorder;
        C_HERO_TEXT = p.heroText;
        C_HERO_SUB = p.heroSub;
        C_HERO_ACCENT = p.heroAccent;
        C_BANNER_START = p.bannerStart;
        C_BANNER_END = p.bannerEnd;
        C_BANNER_BORDER = p.bannerBorder;
        C_PILL_BG = p.pillBg;
        C_STATUS_GREEN_BG = p.statusGreenBg;
        C_STATUS_WARN_BG = p.statusWarnBg;
        C_STATUS_ERR_BG = p.statusErrBg;
        C_STATUS_ERR_TEXT = p.statusErrText;
        C_DANGER = p.danger;
        C_LOGOUT_BG = p.logoutBg;
        C_LOGOUT_PRESS = p.logoutBgPress;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (settingsPage != null) settingsPage.onActivityResume();
        refreshStatus();
        refreshLog();
        refreshFriends(true);
        uiHandler.removeCallbacks(uiTick);
        uiHandler.post(uiTick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        uiHandler.removeCallbacks(uiTick);
    }

    @Override
    public void onBackPressed() {
        if (currentTab != TAB_HOME) {
            selectTab(TAB_HOME);
            return;
        }
        super.onBackPressed();
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void applySystemBars() {
        try {
            Window w = getWindow();
            boolean dark = UiTheme.isDark(this);
            UiTheme.applySystemBarIcons(this, dark);
            w.setStatusBarColor(C_BG);
            w.setNavigationBarColor(C_CARD);
        } catch (Throwable ignored) {}
    }

    private GradientDrawable rounded(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private StateListDrawable pillSelector(int normal, int pressed, float radiusDp) {
        StateListDrawable sd = new StateListDrawable();
        sd.addState(new int[]{android.R.attr.state_pressed}, rounded(pressed, radiusDp));
        sd.addState(new int[]{}, rounded(normal, radiusDp));
        return sd;
    }

    private TextView makeText(String text, float sizeSp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sizeSp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setIncludeFontPadding(false);
        return t;
    }

    private void addDivider(LinearLayout parent) {
        View v = new View(this);
        v.setBackgroundColor(C_LINE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        lp.topMargin = dp(12);
        lp.bottomMargin = dp(12);
        parent.addView(v, lp);
    }

    private LinearLayout makeRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private EditText makeInput(String hint, int inputType) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(C_HINT);
        e.setTextColor(C_TEXT);
        e.setTextSize(14.5f);
        e.setInputType(inputType);
        e.setBackground(rounded(C_INPUT, 14));
        e.setPadding(dp(12), dp(11), dp(12), dp(11));
        e.setMinHeight(dp(46));
        e.setGravity(Gravity.CENTER_VERTICAL);
        e.setIncludeFontPadding(false);
        return e;
    }

    private EditText makeTimeInput(String hint) {
        EditText e = makeInput(hint, InputType.TYPE_CLASS_NUMBER);
        e.setGravity(Gravity.CENTER);
        e.setTextSize(18f);
        e.setTypeface(Typeface.DEFAULT_BOLD);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2)});
        e.setPadding(dp(4), dp(8), dp(4), dp(8));
        return e;
    }

    private Button makeButton(String text, boolean primary, float radiusDp) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(primary ? 15.5f : 14f);
        b.setTextColor(primary ? C_ON_PRIMARY : C_PRIMARY);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setBackground(pillSelector(
                primary ? C_PRIMARY : C_PRIMARY_TINT,
                primary ? C_PRIMARY_PRESS : C_PRIMARY_TINT_PRESS,
                radiusDp));
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(12), 0, dp(12), 0);
        b.setElevation(0);
        if (Build.VERSION.SDK_INT >= 21) b.setStateListAnimator(null);
        return b;
    }

    private void styleSwitch(Switch sw) {
        sw.setShowText(false);
        int[][] states = new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}};
        sw.setThumbTintList(new ColorStateList(states, new int[]{0xFFFFFFFF, 0xFFFFFFFF}));
        sw.setTrackTintList(new ColorStateList(states, new int[]{C_GREEN, C_SWITCH_OFF}));
        sw.setPadding(0, 0, 0, 0);
    }

    private LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(C_CARD, 20));
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);
        return card;
    }

    /** SukiSU 风格小节标题：小号灰字，左对齐在卡片上方。 */
    private TextView sectionTitle(String text) {
        TextView t = makeText(text, 12.5f, C_SUB, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(4);
        lp.topMargin = dp(10);
        lp.bottomMargin = dp(8);
        t.setLayoutParams(lp);
        return t;
    }

    /** 信息行：左侧标签，右侧值；返回右侧值的 TextView 供刷新。 */
    private TextView addInfoRow(LinearLayout card, String label, boolean dividerAbove) {
        if (dividerAbove) addDivider(card);
        LinearLayout row = makeRow();
        row.addView(makeText(label, 14.5f, C_TEXT, false),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView value = makeText("—", 13.5f, C_SUB, false);
        value.setGravity(Gravity.END);
        value.setSingleLine(true);
        value.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams vLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        vLp.leftMargin = dp(14);
        row.addView(value, vLp);
        card.addView(row);
        return value;
    }

    private LinearLayout makeStatCard(TextView[] outValue, TextView[] outSub, String label) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(C_CARD, 20));
        card.setPadding(dp(16), dp(15), dp(14), dp(14));
        TextView value = makeText("—", 24f, C_TEXT, true);
        card.addView(value);
        TextView sub = makeText(label, 11.5f, C_SUB, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(5);
        sub.setLayoutParams(slp);
        card.addView(sub);
        if (outValue != null && outValue.length > 0) outValue[0] = value;
        if (outSub != null && outSub.length > 0) outSub[0] = sub;
        return card;
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(C_BG);

        FrameLayout stage = new FrameLayout(this);
        stage.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        for (int i = 0; i < TAB_COUNT; i++) {
            FrameLayout c = new FrameLayout(this);
            c.setBackgroundColor(C_BG);
            c.setVisibility(i == TAB_HOME ? View.VISIBLE : View.GONE);
            stage.addView(c, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            tabContainers[i] = c;
        }
        homeContainer = tabContainers[TAB_HOME];

        // ================= 第 1 页：续火花（续火花信息） =================
        homeScroll = new ScrollView(this);
        homeScroll.setFillViewport(true);
        homeScroll.setClipToPadding(false);
        homeScroll.setVerticalScrollBarEnabled(false);
        homeScroll.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        homeContent = new LinearLayout(this);
        homeContent.setOrientation(LinearLayout.VERTICAL);
        homeContent.setPadding(dp(16), dp(14), dp(16), dp(154));
        LinearLayout content = homeContent;

        // 顶栏：品牌胶囊 + 设置快捷入口
        LinearLayout topBar = makeRow();
        LinearLayout brandChip = makeRow();
        brandChip.setBackground(rounded(C_CARD, 18));
        brandChip.setPadding(dp(10), dp(6), dp(12), dp(6));
        brandChip.addView(makeIconView(R.drawable.ic_spark_flame, C_PRIMARY, 16));
        TextView brandTv = makeText("抖音网页版", 12.5f, C_TEXT, true);
        LinearLayout.LayoutParams brandLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        brandLp.leftMargin = dp(5);
        brandChip.addView(brandTv, brandLp);
        topBar.addView(brandChip, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        topBar.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        FrameLayout settingsEntry = new FrameLayout(this);
        settingsEntry.setBackground(rounded(C_CARD, 18));
        settingsEntry.setClickable(true);
        settingsEntry.setFocusable(true);
        settingsEntry.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { selectTab(TAB_SETTINGS); }
        });
        ImageView gearIcon = new ImageView(this);
        gearIcon.setImageResource(R.drawable.ic_settings);
        gearIcon.setColorFilter(C_TEXT);
        gearIcon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        FrameLayout.LayoutParams gearLp = new FrameLayout.LayoutParams(dp(17), dp(17), Gravity.CENTER);
        settingsEntry.addView(gearIcon, gearLp);
        topBar.addView(settingsEntry, new LinearLayout.LayoutParams(dp(36), dp(36)));
        content.addView(topBar);

        // 大标题（仿 SukiSU Nova 左对齐大标题）
        TextView title = makeText("续火花", 30f, C_TEXT, true);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = dp(14);
        title.setLayoutParams(titleLp);
        content.addView(title);
        TextView subtitle = makeText("每日定时 · 自动识别火花好友 · 自动统计人数", 13f, C_SUB, false);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(4);
        subtitle.setLayoutParams(subLp);
        content.addView(subtitle);

        // 发现新版本横幅（默认隐藏，检查到更新后显示）
        updateBanner = new LinearLayout(this);
        updateBanner.setOrientation(LinearLayout.HORIZONTAL);
        updateBanner.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable ubBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{C_BANNER_START, C_BANNER_END});
        ubBg.setCornerRadius(dp(18));
        ubBg.setStroke(dp(1), C_BANNER_BORDER);
        updateBanner.setBackground(ubBg);
        updateBanner.setPadding(dp(13), dp(11), dp(13), dp(11));
        updateBanner.setClickable(true);
        updateBanner.setVisibility(View.GONE);
        updateBanner.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { selectTab(TAB_SETTINGS); }
        });
        LinearLayout.LayoutParams ubLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ubLp.topMargin = dp(14);
        updateBanner.setLayoutParams(ubLp);
        updateBanner.addView(makeIconView(R.drawable.ic_update, C_PRIMARY, 21));
        LinearLayout ubText = new LinearLayout(this);
        ubText.setOrientation(LinearLayout.VERTICAL);
        updateBannerTitle = makeText("发现新版本", 14f, C_TEXT, true);
        ubText.addView(updateBannerTitle);
        updateBannerSub = makeText("点击查看更新日志与官网下载", 11.5f, C_SUB, false);
        LinearLayout.LayoutParams ubsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ubsLp.topMargin = dp(2);
        updateBannerSub.setLayoutParams(ubsLp);
        ubText.addView(updateBannerSub);
        LinearLayout.LayoutParams ubtLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ubtLp.leftMargin = dp(10);
        updateBanner.addView(ubText, ubtLp);
        TextView ubAction = makeText("查看 ›", 13f, C_PRIMARY, true);
        updateBanner.addView(ubAction);
        content.addView(updateBanner);

        // 绿色主状态卡（对应 SukiSU 的「工作中」绿色大卡）
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        heroBgDrawable = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{C_HERO_START, C_HERO_END});
        heroBgDrawable.setCornerRadius(dp(26));
        heroBgDrawable.setStroke(dp(1), C_HERO_BORDER);
        hero.setBackground(heroBgDrawable);
        hero.setPadding(dp(20), dp(18), dp(18), dp(20));
        LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        heroLp.topMargin = dp(16);
        heroLp.bottomMargin = dp(10);
        hero.setLayoutParams(heroLp);

        LinearLayout heroTop = makeRow();
        heroCheckTv = makeText("自动任务 · 未开启", 11.5f, C_HERO_TEXT, true);
        heroCheckTv.setBackground(pillSelector(0x33FFFFFF, 0x33FFFFFF, 10));
        heroCheckTv.setPadding(dp(9), dp(4), dp(9), dp(4));
        heroTop.addView(heroCheckTv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        heroTop.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        // 右上角：绿色对勾圆环（对应 SukiSU 的大对勾）
        FrameLayout ring = new FrameLayout(this);
        GradientDrawable ringBg = new GradientDrawable();
        ringBg.setShape(GradientDrawable.OVAL);
        ringBg.setColor(0x22FFFFFF);
        ringBg.setStroke(dp(6), C_HERO_ACCENT);
        ring.setBackground(ringBg);
        ImageView ringCheck = new ImageView(this);
        ringCheck.setImageResource(R.drawable.ic_check);
        ringCheck.setColorFilter(C_HERO_ACCENT);
        ringCheck.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        ring.addView(ringCheck, new FrameLayout.LayoutParams(dp(40), dp(40), Gravity.CENTER));
        LinearLayout.LayoutParams ringLp = new LinearLayout.LayoutParams(dp(84), dp(84));
        heroTop.addView(ring, ringLp);
        hero.addView(heroTop);

        heroTitleTv = makeText("待开启", 30f, C_HERO_TEXT, true);
        LinearLayout.LayoutParams htLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        htLp.topMargin = dp(6);
        heroTitleTv.setLayoutParams(htLp);
        hero.addView(heroTitleTv);

        heroSubTv = makeText("打开「启用每日自动发送」并保存即可", 12.5f, C_HERO_SUB, false);
        heroSubTv.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams hsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hsLp.topMargin = dp(6);
        hsLp.rightMargin = dp(4);
        heroSubTv.setLayoutParams(hsLp);
        hero.addView(heroSubTv);
        content.addView(hero);

        // 三张数据小卡（对应 SukiSU 的「5 超级用户 / 4 模块」）
        LinearLayout statRow = makeRow();
        statRow.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView[] holder = new TextView[1];
        LinearLayout c1 = makeStatCard(holder, null, "火花好友");
        statFriendsTv = holder[0];
        LinearLayout.LayoutParams c1Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        c1Lp.rightMargin = dp(10);
        statRow.addView(c1, c1Lp);
        LinearLayout c2 = makeStatCard(holder, null, "本轮已续");
        statSentTv = holder[0];
        LinearLayout.LayoutParams c2Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        c2Lp.rightMargin = dp(10);
        statRow.addView(c2, c2Lp);
        LinearLayout c3 = makeStatCard(holder, null, "最高连火");
        statDaysTv = holder[0];
        statRow.addView(c3, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        content.addView(statRow);

        // 快捷操作：立即续火花 / 登录切换账号
        LinearLayout actionCard = makeCard();
        LinearLayout.LayoutParams acLp = (LinearLayout.LayoutParams) actionCard.getLayoutParams();
        acLp.topMargin = dp(10);
        actionCard.setLayoutParams(acLp);
        LinearLayout actionRow = makeRow();

        Button testBtn = makeButton("立即续火花", true, 24);
        testBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!saveSettings(false)) return;
                if (WebTaskActivity.sRunning) {
                    Toast.makeText(MainActivity.this, "任务正在执行，请稍候", Toast.LENGTH_SHORT).show();
                    return;
                }
                Toast.makeText(MainActivity.this, "开始执行网页版续火花，请稍候…", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(MainActivity.this, WebTaskActivity.class));
            }
        });
        LinearLayout.LayoutParams tbLp = new LinearLayout.LayoutParams(0, dp(48), 1.15f);
        actionRow.addView(testBtn, tbLp);

        loginBtn = makeButton("手机号登录抖音", false, 24);
        loginBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, DouyinWebActivity.class));
            }
        });
        LinearLayout.LayoutParams lbLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        lbLp.leftMargin = dp(10);
        actionRow.addView(loginBtn, lbLp);
        actionCard.addView(actionRow);
        content.addView(actionCard);

        // 运行信息（对应 SukiSU 的「管理器版本 / 内核版本 …」信息卡）
        content.addView(sectionTitle("续火花信息"));
        LinearLayout infoCard = makeCard();
        loginStatusTv = addInfoRow(infoCard, "登录状态", false);
        nextTimeTv = addInfoRow(infoCard, "下次自动发送", true);
        lastResultTv = addInfoRow(infoCard, "上次执行结果", true);
        lastResultTv.setSingleLine(false);
        lastResultTv.setMaxLines(2);
        content.addView(infoCard);

        // 自动任务（开关 + 发送时间 + 随机延迟）
        content.addView(sectionTitle("自动任务"));
        LinearLayout taskCard = makeCard();

        LinearLayout enableRow = makeRow();
        LinearLayout enableLeft = new LinearLayout(this);
        enableLeft.setOrientation(LinearLayout.VERTICAL);
        enableLeft.addView(makeText("启用每日自动发送", 15f, C_TEXT, false));
        TextView enableSub = makeText("到点自动发送消息并通知", 12f, C_SUB, false);
        LinearLayout.LayoutParams esLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        esLp.topMargin = dp(2);
        enableSub.setLayoutParams(esLp);
        enableLeft.addView(enableSub);
        enableRow.addView(enableLeft, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        enableSw = new Switch(this);
        styleSwitch(enableSw);
        enableRow.addView(enableSw);
        taskCard.addView(enableRow);

        addDivider(taskCard);

        LinearLayout timeRow = makeRow();
        LinearLayout timeLeft = new LinearLayout(this);
        timeLeft.setOrientation(LinearLayout.VERTICAL);
        timeLeft.addView(makeText("发送时间", 15f, C_TEXT, false));
        TextView timeSub = makeText("24 小时制", 12f, C_SUB, false);
        LinearLayout.LayoutParams tsl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tsl.topMargin = dp(2);
        timeSub.setLayoutParams(tsl);
        timeLeft.addView(timeSub);
        timeRow.addView(timeLeft, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        hourEt = makeTimeInput("08");
        timeRow.addView(hourEt, new LinearLayout.LayoutParams(dp(54), dp(44)));
        TextView colon = makeText(":", 18f, C_TEXT, true);
        LinearLayout.LayoutParams colonLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        colonLp.leftMargin = dp(4);
        colonLp.rightMargin = dp(4);
        timeRow.addView(colon, colonLp);
        minuteEt = makeTimeInput("30");
        timeRow.addView(minuteEt, new LinearLayout.LayoutParams(dp(54), dp(44)));
        taskCard.addView(timeRow);

        addDivider(taskCard);

        LinearLayout delayRow = makeRow();
        LinearLayout delayLeft = new LinearLayout(this);
        delayLeft.setOrientation(LinearLayout.VERTICAL);
        delayLeft.addView(makeText("随机延迟", 15f, C_TEXT, false));
        TextView delaySub = makeText("在设定时间后随机等待 0–N 分钟", 12f, C_SUB, false);
        LinearLayout.LayoutParams dsl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dsl.topMargin = dp(2);
        delaySub.setLayoutParams(dsl);
        delayLeft.addView(delaySub);
        delayRow.addView(delayLeft, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        jitterEt = makeInput("15", InputType.TYPE_CLASS_NUMBER);
        jitterEt.setGravity(Gravity.CENTER);
        jitterEt.setFilters(new InputFilter[]{new InputFilter.LengthFilter(3)});
        delayRow.addView(jitterEt, new LinearLayout.LayoutParams(dp(58), dp(44)));
        TextView minUnit = makeText("分钟", 13f, C_SUB, false);
        LinearLayout.LayoutParams mul = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mul.leftMargin = dp(6);
        delayRow.addView(minUnit, mul);
        taskCard.addView(delayRow);
        content.addView(taskCard);

        // 高级与性能（v1.7）：好友间隔 + 自动统计说明
        content.addView(sectionTitle("高级与性能"));
        LinearLayout perfCard = makeCard();
        LinearLayout gapRow = makeRow();
        LinearLayout gapLeft = new LinearLayout(this);
        gapLeft.setOrientation(LinearLayout.VERTICAL);
        gapLeft.addView(makeText("好友间隔", 15f, C_TEXT, false));
        TextView gapSub = makeText("每位好友之间的停顿，越短越快（0.3–5 秒，推荐 0.9 秒）", 12f, C_SUB, false);
        LinearLayout.LayoutParams gsl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gsl.topMargin = dp(2);
        gapSub.setLayoutParams(gsl);
        gapLeft.addView(gapSub);
        gapRow.addView(gapLeft, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        gapEt = makeInput("0.9", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        gapEt.setGravity(Gravity.CENTER);
        gapEt.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        gapRow.addView(gapEt, new LinearLayout.LayoutParams(dp(64), dp(44)));
        TextView secUnit = makeText("秒", 13f, C_SUB, false);
        LinearLayout.LayoutParams sul = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sul.leftMargin = dp(6);
        gapRow.addView(secUnit, sul);
        perfCard.addView(gapRow);
        addDivider(perfCard);
        LinearLayout autoCountRow = makeRow();
        autoCountRow.addView(makeText("自动统计火花好友", 15f, C_TEXT, false),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        detectedTotalTv = makeText("无需填写数量", 13f, C_SUB, false);
        detectedTotalTv.setGravity(Gravity.END);
        detectedTotalTv.setSingleLine(true);
        autoCountRow.addView(detectedTotalTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        perfCard.addView(autoCountRow);
        content.addView(perfCard);

        // 自动识别与文案
        content.addView(sectionTitle("自动识别与文案"));
        LinearLayout msgCard = makeCard();

        msgCard.addView(makeText("自动识别火花会话", 15f, C_TEXT, false));
        TextView friendSub = makeText("无需填写好友名：自动扫描聊天列表中的火花标识，仅识别一对一好友并发送今日文案，群聊火花自动跳过", 12f, C_SUB, false);
        friendSub.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams fsl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fsl.topMargin = dp(4);
        friendSub.setLayoutParams(fsl);
        msgCard.addView(friendSub);

        TextView autoCountNote = makeText("火花好友数量自动统计：扫描到列表底部后按实际人数发送，无需手动填写（最多 100 位；群聊自动跳过，不计数）", 12f, C_SUB, false);
        LinearLayout.LayoutParams acnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        acnLp.topMargin = dp(8);
        autoCountNote.setLayoutParams(acnLp);
        autoCountNote.setLineSpacing(dp(2), 1f);
        msgCard.addView(autoCountNote);

        addDivider(msgCard);

        msgCard.addView(makeText("本地备用文案", 15f, C_TEXT, false));
        TextView msgSub = makeText("一行一条，每天随机选一条；AI 失败时也会回退到这里", 12f, C_SUB, false);
        LinearLayout.LayoutParams msl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        msl.topMargin = dp(2);
        msgSub.setLayoutParams(msl);
        msgCard.addView(msgSub);

        msgEt = makeInput("一行一条", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        msgEt.setSingleLine(false);
        msgEt.setMinLines(3);
        msgEt.setGravity(Gravity.TOP | Gravity.START);
        msgEt.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams msgLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        msgLp.topMargin = dp(8);
        msgCard.addView(msgEt, msgLp);

        addDivider(msgCard);

        LinearLayout aiToggle = makeRow();
        aiToggle.setClickable(true);
        aiToggle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setAiExpanded(!aiExpanded); }
        });
        LinearLayout aiLeft = new LinearLayout(this);
        aiLeft.setOrientation(LinearLayout.VERTICAL);
        aiLeft.addView(makeText("AI 文案生成（可选）", 15f, C_TEXT, false));
        aiSummaryTv = makeText("未配置，使用本地文案", 12f, C_SUB, false);
        LinearLayout.LayoutParams asl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        asl.topMargin = dp(2);
        aiSummaryTv.setLayoutParams(asl);
        aiLeft.addView(aiSummaryTv);
        aiToggle.addView(aiLeft, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        aiArrowTv = makeText("展开", 13f, C_SUB, false);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        al.leftMargin = dp(10);
        aiToggle.addView(aiArrowTv, al);
        msgCard.addView(aiToggle);

        aiPanel = new LinearLayout(this);
        aiPanel.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams aiPanelLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        aiPanelLp.topMargin = dp(10);
        aiPanel.setLayoutParams(aiPanelLp);

        LinearLayout keyRow = makeRow();
        apiKeyEt = makeInput("API Key，留空则只用本地文案",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        apiKeyEt.setTransformationMethod(PasswordTransformationMethod.getInstance());
        keyRow.addView(apiKeyEt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        keyToggleTv = makeText("显示", 13f, C_PRIMARY, true);
        keyToggleTv.setClickable(true);
        keyToggleTv.setPadding(dp(12), dp(10), dp(4), dp(10));
        keyToggleTv.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleKeyVisible(); }
        });
        keyRow.addView(keyToggleTv);
        aiPanel.addView(keyRow);

        apiUrlEt = makeInput("API 地址（默认 DeepSeek）",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        LinearLayout.LayoutParams urlLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        urlLp.topMargin = dp(8);
        aiPanel.addView(apiUrlEt, urlLp);

        apiModelEt = makeInput("模型名称（默认 deepseek-chat）", InputType.TYPE_CLASS_TEXT);
        LinearLayout.LayoutParams modelLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        modelLp.topMargin = dp(8);
        aiPanel.addView(apiModelEt, modelLp);

        Button testAiBtn = makeButton("测试 AI 生成文案", false, 22);
        testAiBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { testAi(); }
        });
        LinearLayout.LayoutParams aiBtnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(42));
        aiBtnLp.topMargin = dp(10);
        aiPanel.addView(testAiBtn, aiBtnLp);

        TextView aiHint = makeText("接口失败或超时会自动回退本地文案", 11f, C_HINT, false);
        LinearLayout.LayoutParams ahLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ahLp.topMargin = dp(6);
        aiPanel.addView(aiHint, ahLp);
        msgCard.addView(aiPanel);
        content.addView(msgCard);

        // 运行权限
        content.addView(sectionTitle("运行权限"));
        LinearLayout permCard = makeCard();
        overlayStateTv = addPermissionRow(permCard, "后台弹出页面",
                "显示在其他应用上层，定时自动执行必需",
                new Runnable() {
                    @Override public void run() { openOverlaySettings(); }
                });
        addDivider(permCard);
        exactStateTv = addPermissionRow(permCard, "精确闹钟",
                "保证定时任务准点触发",
                new Runnable() {
                    @Override public void run() { openExactAlarmSettings(); }
                });
        addDivider(permCard);
        batteryStateTv = addPermissionRow(permCard, "电池优化",
                "设为无限制，避免后台被系统限制",
                new Runnable() {
                    @Override public void run() { openBatterySettings(); }
                });
        addDivider(permCard);
        notificationStateTv = addPermissionRow(permCard, "任务通知",
                "显示任务开始、进度与完成 / 失败状态",
                new Runnable() {
                    @Override public void run() { openNotificationSettings(); }
                });
        TextView hyperNote = makeText("HyperOS / MIUI 还需在应用信息中允许「自启动」「后台弹出界面」，并将省电策略设为无限制；开启后即使不手动打开 App，到点也会自动续火花。",
                11f, C_SUB, false);
        hyperNote.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams hnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hnLp.topMargin = dp(10);
        permCard.addView(hyperNote, hnLp);
        content.addView(permCard);

        // 运行日志
        content.addView(sectionTitle("运行日志"));
        LinearLayout logCard = makeCard();
        LinearLayout logHeader = makeRow();
        logHeader.addView(makeText("最近一次任务", 15f, C_TEXT, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView copyLogTv = makeText("复制", 13f, C_PRIMARY, true);
        copyLogTv.setClickable(true);
        copyLogTv.setPadding(dp(10), dp(4), 0, dp(4));
        copyLogTv.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { copyLog(); }
        });
        logHeader.addView(copyLogTv);
        logCard.addView(logHeader);

        logTv = new TextView(this);
        logTv.setText("暂无运行日志");
        logTv.setTextSize(11f);
        logTv.setTextColor(C_LOG_TEXT);
        logTv.setTypeface(Typeface.MONOSPACE);
        logTv.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams logLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        logLp.topMargin = dp(10);
        logCard.addView(logTv, logLp);
        content.addView(logCard);

        homeScroll.addView(homeContent);
        tabScrolls[TAB_HOME] = homeScroll;
        tabContents[TAB_HOME] = homeContent;
        homeContainer.addView(homeScroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        homeSaveBtn = makeButton("保存设置", true, 26);
        homeSaveBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { saveSettings(true); }
        });
        FrameLayout.LayoutParams saveLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52), Gravity.BOTTOM);
        saveLp.leftMargin = dp(16);
        saveLp.rightMargin = dp(16);
        saveLp.bottomMargin = dp(84);
        homeSaveBtn.setElevation(dp(3));
        homeContainer.addView(homeSaveBtn, saveLp);

        // ================= 第 2 页：好友（用户列表） =================
        buildFriendsPage();
        tabScrolls[TAB_FRIENDS] = friendsScroll;
        tabContents[TAB_FRIENDS] = friendsContent;

        // ================= 第 3 页：设置 =================
        settingsPage = new SettingsPage(this, sp, new Runnable() {
            @Override public void run() { selectTab(TAB_HOME); }
        });
        settingsScroll = settingsPage.getView();
        settingsScroll.setClipToPadding(false);
        settingsScroll.setPadding(0, 0, 0, dp(88));
        tabContainers[TAB_SETTINGS].addView(settingsScroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        tabScrolls[TAB_SETTINGS] = settingsScroll;
        settingsPage.setListener(new SettingsPage.Listener() {
            @Override public void onUpdateStateChanged(boolean hasUpdate, String latestTag) {
                updateUpdateBanner(hasUpdate, latestTag);
            }
            @Override public void onLogoutRequested() {
                refreshStatus();
            }
            @Override public void onGlassNavChanged() {
                updateNavStyle();
            }
            @Override public void onThemeModeChanged() {
                openSettingsOnCreate = true;
                recreate();
            }
        });

        // 底部导航：液态玻璃胶囊 / 传统底栏（均为 续火花 / 好友 / 设置 三项）
        navHost = new FrameLayout(this);
        navHost.setBackgroundColor(0x00000000);

        legacyNavContainer = new LinearLayout(this);
        legacyNavContainer.setOrientation(LinearLayout.VERTICAL);
        legacyNavContainer.setBackgroundColor(C_CARD);
        View navDivider = new View(this);
        navDivider.setBackgroundColor(C_LINE);
        legacyNavContainer.addView(navDivider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        legacyNavContainer.addView(buildBottomNav(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        FrameLayout.LayoutParams legacyLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(65), Gravity.BOTTOM);
        navHost.addView(legacyNavContainer, legacyLp);

        glassNav = new LiquidGlassNavView(this);
        glassNav.setBackdropSource(stage);
        glassNav.setTabClickListener(new LiquidGlassNavView.OnTabClickListener() {
            @Override public void onTabClick(int index) {
                selectTab(index);
            }
        });
        navHost.addView(glassNav, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(76), Gravity.BOTTOM));

        root.addView(stage, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(navHost, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(76), Gravity.BOTTOM));

        setContentView(root);
        selectTab(TAB_HOME);
        updateNavStyle();
    }

    private ScrollView friendsScroll;
    private LinearLayout friendsContent;

    /** 第 2 页「好友」：上一轮识别到的火花好友列表（仿 SukiSU 的超级用户列表卡片）。 */
    private void buildFriendsPage() {
        friendsScroll = new ScrollView(this);
        friendsScroll.setFillViewport(true);
        friendsScroll.setClipToPadding(false);
        friendsScroll.setVerticalScrollBarEnabled(false);
        friendsScroll.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        friendsContent = new LinearLayout(this);
        friendsContent.setOrientation(LinearLayout.VERTICAL);
        friendsContent.setPadding(dp(16), dp(14), dp(16), dp(154));

        // 顶部小图标行（列表图标）
        LinearLayout topBar = makeRow();
        ImageView listIcon = makeIconView(R.drawable.ic_group, C_TEXT, 22);
        topBar.addView(listIcon);
        topBar.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        FrameLayout refreshEntry = new FrameLayout(this);
        refreshEntry.setBackground(rounded(C_CARD, 18));
        refreshEntry.setClickable(true);
        refreshEntry.setFocusable(true);
        refreshEntry.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { refreshFriends(true); }
        });
        ImageView refreshIcon = new ImageView(this);
        refreshIcon.setImageResource(R.drawable.ic_update);
        refreshIcon.setColorFilter(C_TEXT);
        refreshIcon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        refreshEntry.addView(refreshIcon, new FrameLayout.LayoutParams(dp(17), dp(17), Gravity.CENTER));
        topBar.addView(refreshEntry, new LinearLayout.LayoutParams(dp(36), dp(36)));
        friendsContent.addView(topBar);

        TextView title = makeText("火花好友", 30f, C_TEXT, true);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = dp(14);
        title.setLayoutParams(titleLp);
        friendsContent.addView(title);

        friendTimeTv = makeText("尚未识别到好友 · 在「续火花」页点击立即续火花后自动生成", 13f, C_SUB, false);
        friendTimeTv.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.topMargin = dp(4);
        friendTimeTv.setLayoutParams(stLp);
        friendsContent.addView(friendTimeTv);

        // 汇总三小卡：全部 / 已续 / 失败
        friendSummaryRow = makeRow();
        LinearLayout.LayoutParams fsrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fsrLp.topMargin = dp(16);
        friendSummaryRow.setLayoutParams(fsrLp);
        friendSummaryRow.addView(makeSummaryCard("全部", true), new LinearLayout.LayoutParams(0, dp(64), 1f));
        LinearLayout.LayoutParams s2lp = new LinearLayout.LayoutParams(0, dp(64), 1f);
        s2lp.leftMargin = dp(10);
        friendSummaryRow.addView(makeSummaryCard("已续", false), s2lp);
        LinearLayout.LayoutParams s3lp = new LinearLayout.LayoutParams(0, dp(64), 1f);
        s3lp.leftMargin = dp(10);
        friendSummaryRow.addView(makeSummaryCard("未完成", false), s3lp);
        friendsContent.addView(friendSummaryRow);

        // 列表容器
        friendListBox = new LinearLayout(this);
        friendListBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams flbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flbLp.topMargin = dp(14);
        friendListBox.setLayoutParams(flbLp);
        friendsContent.addView(friendListBox);

        // 空态
        friendEmptyBox = buildFriendEmptyBox();

        friendsScroll.addView(friendsContent);
        tabContainers[TAB_FRIENDS].addView(friendsScroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** 好友页汇总小卡（第 1 张高亮为主色底，对应 SukiSU 的筛选胶囊「全部」）。 */
    private LinearLayout makeSummaryCard(String label, boolean active) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER);
        card.setBackground(rounded(active ? C_PRIMARY : C_CARD, 18));
        TextView tv = makeText(label, 14f, active ? C_ON_PRIMARY : C_TEXT, true);
        card.addView(tv);
        return card;
    }

    private LinearLayout buildFriendEmptyBox() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setBackground(rounded(C_CARD, 20));
        box.setPadding(dp(20), dp(28), dp(20), dp(26));
        box.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout iconWrap = new FrameLayout(this);
        GradientDrawable ibg = new GradientDrawable();
        ibg.setShape(GradientDrawable.OVAL);
        ibg.setColor(C_PRIMARY_TINT);
        iconWrap.setBackground(ibg);
        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_group);
        icon.setColorFilter(C_PRIMARY);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        iconWrap.addView(icon, new FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER));
        box.addView(iconWrap, new LinearLayout.LayoutParams(dp(72), dp(72)));

        TextView t = makeText("还没有好友记录", 16f, C_TEXT, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(14);
        t.setLayoutParams(tlp);
        box.addView(t);

        TextView d = makeText("在「续火花」页点击「立即续火花」执行一次，自动识别到的火花好友与发送结果会保存在这里。", 12.5f, C_SUB, false);
        d.setLineSpacing(dp(3), 1f);
        d.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = dp(8);
        dlp.leftMargin = dp(8);
        dlp.rightMargin = dp(8);
        d.setLayoutParams(dlp);
        box.addView(d);

        Button go = makeButton("去续火花", true, 24);
        go.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { selectTab(TAB_HOME); }
        });
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(150), dp(44));
        glp.topMargin = dp(16);
        go.setLayoutParams(glp);
        box.addView(go);
        return box;
    }

    /** 好友单行卡片：首字头像 + 昵称 + 火花天数说明 + 右侧状态胶囊（仿 SukiSU 用户列表行）。 */
    private LinearLayout buildFriendRow(FriendStore.Friend f) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(rounded(C_CARD, 18));
        row.setPadding(dp(12), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = dp(10);
        row.setLayoutParams(rlp);

        // 首字头像
        FrameLayout avatar = new FrameLayout(this);
        GradientDrawable abg = new GradientDrawable();
        abg.setShape(GradientDrawable.OVAL);
        abg.setColor(C_PRIMARY_TINT);
        avatar.setBackground(abg);
        TextView initial = makeText(f.initial(), 17f, C_PRIMARY, true);
        avatar.addView(initial, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        row.addView(avatar, new LinearLayout.LayoutParams(dp(46), dp(46)));

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        TextView name = makeText(f.label(), 15.5f, C_TEXT, true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        textCol.addView(name);
        String subText;
        if (f.isSent()) subText = "火花 " + f.days + " 天 · 今日已续";
        else if (f.isFailed()) subText = "火花 " + f.days + " 天 · " + (f.reason.length() > 0 ? f.reason : "发送失败");
        else if (f.isSkipped()) subText = "火花 " + f.days + " 天 · 群聊已跳过";
        else if (FriendStore.STATUS_SENDING.equals(f.status)) subText = "火花 " + f.days + " 天 · 正在发送…";
        else subText = "火花 " + f.days + " 天 · 尚未发送";
        if (f.blank) subText = "空白昵称 · " + subText;
        TextView sub = makeText(subText, 11.5f, C_SUB, false);
        sub.setSingleLine(true);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(4);
        sub.setLayoutParams(slp);
        textCol.addView(sub);
        LinearLayout.LayoutParams tclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tclp.leftMargin = dp(12);
        row.addView(textCol, tclp);

        String pillText;
        int pillFg;
        int pillBg;
        if (f.isSent()) { pillText = "已续"; pillFg = C_GREEN; pillBg = C_STATUS_GREEN_BG; }
        else if (f.isFailed()) { pillText = "失败"; pillFg = C_STATUS_ERR_TEXT; pillBg = C_STATUS_ERR_BG; }
        else if (f.isSkipped()) { pillText = "已跳过"; pillFg = C_SUB; pillBg = C_PILL_BG; }
        else if (FriendStore.STATUS_SENDING.equals(f.status)) { pillText = "发送中"; pillFg = C_PRIMARY; pillBg = C_PRIMARY_TINT; }
        else { pillText = "未发送"; pillFg = C_SUB; pillBg = C_PILL_BG; }
        TextView pill = makeText(pillText, 11f, pillFg, true);
        pill.setPadding(dp(9), dp(4), dp(9), dp(4));
        pill.setBackground(rounded(pillBg, 10));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.leftMargin = dp(10);
        row.addView(pill, plp);
        return row;
    }

    private void refreshFriends(boolean force) {
        if (friendListBox == null) return;
        List<FriendStore.Friend> list = FriendStore.load(this);
        long time = FriendStore.updatedAt(this);
        StringBuilder sig = new StringBuilder();
        sig.append(time).append('|').append(list.size());
        for (int i = 0; i < list.size(); i++) {
            FriendStore.Friend f = list.get(i);
            sig.append('|').append(f.label()).append(',').append(f.days).append(',').append(f.status).append(',').append(f.reason);
        }
        String signature = sig.toString();
        if (!force && signature.equals(lastFriendSignature)) return;
        lastFriendSignature = signature;

        int total = list.size();
        int sent = 0, failed = 0, maxDays = 0, pendingOrSending = 0;
        for (int i = 0; i < total; i++) {
            FriendStore.Friend f = list.get(i);
            if (f.isSent()) sent++;
            if (f.isFailed()) failed++;
            if (f.isPending()) pendingOrSending++;
            if (f.days > maxDays) maxDays = f.days;
        }
        // 首页三张数据卡
        if (statFriendsTv != null) statFriendsTv.setText(total > 0 ? String.valueOf(total) : "—");
        if (statSentTv != null) statSentTv.setText(total > 0 ? String.valueOf(sent) : "—");
        if (statDaysTv != null) statDaysTv.setText(total > 0 ? String.valueOf(maxDays) : "—");
        if (detectedTotalTv != null) detectedTotalTv.setText(total > 0 ? ("最近识别 " + total + " 位") : "无需填写数量");

        // 好友页汇总卡片数字
        if (friendSummaryRow != null && friendSummaryRow.getChildCount() >= 3) {
            setSummaryCard((LinearLayout) friendSummaryRow.getChildAt(0), "全部", total, true);
            setSummaryCard((LinearLayout) friendSummaryRow.getChildAt(1), "已续", sent, false);
            setSummaryCard((LinearLayout) friendSummaryRow.getChildAt(2), "未完成", failed + pendingOrSending, false);
        }
        // 时间线
        if (friendTimeTv != null) {
            if (total > 0) {
                String t = time > 0 ? new SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(new Date(time)) : "";
                friendTimeTv.setText("共 " + total + " 位火花好友 · 已续 " + sent + " 位 · 未完成 " + (failed + pendingOrSending) + " 位"
                        + (t.length() > 0 ? " · 更新于 " + t : ""));
            } else {
                friendTimeTv.setText("尚未识别到好友 · 在「续火花」页点击立即续火花后自动生成");
            }
        }
        // 列表
        friendListBox.removeAllViews();
        if (total == 0) {
            if (friendEmptyBox != null && friendEmptyBox.getParent() != null) {
                ((ViewGroup) friendEmptyBox.getParent()).removeView(friendEmptyBox);
            }
            friendListBox.addView(friendEmptyBox);
        } else {
            if (friendEmptyBox != null && friendEmptyBox.getParent() != null) {
                ((ViewGroup) friendEmptyBox.getParent()).removeView(friendEmptyBox);
            }
            for (int i = 0; i < total; i++) {
                friendListBox.addView(buildFriendRow(list.get(i)));
            }
        }
    }

    private void setSummaryCard(LinearLayout card, String label, int count, boolean active) {
        if (card == null) return;
        card.removeAllViews();
        TextView tv = makeText(label + " " + count, 14f, active ? C_ON_PRIMARY : C_TEXT, true);
        card.addView(tv);
    }

    private void refreshFriendsIfChanged() {
        refreshFriends(false);
    }

    /** 每秒轻量刷新倒计时文案（不重复读取 Cookie，避免主线程开销）。 */
    private void refreshHeroClock() {
        if (heroTitleTv == null || heroSubTv == null || sp == null) return;
        if (WebTaskActivity.sRunning) return;
        boolean enabled = sp.getBoolean(AlarmScheduler.KEY_ENABLED, false);
        long next = sp.getLong(AlarmScheduler.KEY_NEXT, 0L);
        String cur = heroSubTv.getText() == null ? "" : heroSubTv.getText().toString();
        if (enabled && next > 0 && cur.startsWith("下次自动发送")) {
            String sub = "下次自动发送 " + fmtTime(next);
            if (!sub.equals(cur)) heroSubTv.setText(sub);
        }
    }

    /** 根据设置切换液态玻璃导航栏与常规底栏，并同步三个页面底部避让。 */
    private void updateNavStyle() {
        if (navHost == null || sp == null) return;
        boolean glass = sp.getBoolean(AlarmScheduler.KEY_GLASS_NAV, true);
        int navH = glass ? 76 : 65;
        ViewGroup.LayoutParams nlp = navHost.getLayoutParams();
        if (nlp != null && nlp.height != dp(navH)) {
            nlp.height = dp(navH);
            navHost.setLayoutParams(nlp);
        }
        if (glassNav != null) {
            glassNav.setVisibility(glass ? View.VISIBLE : View.GONE);
            if (glass) {
                glassNav.setSelectedIndex(currentTab, false);
                glassNav.refreshBackdrop();
            }
        }
        if (legacyNavContainer != null) {
            legacyNavContainer.setVisibility(glass ? View.GONE : View.VISIBLE);
        }
        if (homeSaveBtn != null) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) homeSaveBtn.getLayoutParams();
            lp.bottomMargin = dp(glass ? 84 : 73);
            homeSaveBtn.setLayoutParams(lp);
        }
        syncScrollBottomPadding();
    }

    private void syncScrollBottomPadding() {
        boolean glass = sp != null && sp.getBoolean(AlarmScheduler.KEY_GLASS_NAV, true);
        int bottom = dp(glass ? 154 : 143);
        if (homeContent != null) homeContent.setPadding(dp(16), dp(14), dp(16), bottom);
        if (friendsContent != null) friendsContent.setPadding(dp(16), dp(14), dp(16), bottom);
        if (settingsScroll != null) settingsScroll.setPadding(0, 0, 0, dp(glass ? 88 : 76));
    }

    private ImageView makeIconView(int res, int color, int sizeDp) {
        ImageView iv = new ImageView(this);
        iv.setImageResource(res);
        iv.setColorFilter(color);
        iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return iv;
    }

    private LinearLayout buildBottomNav() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(C_CARD);
        bar.setPadding(dp(14), dp(4), dp(14), dp(6));
        bar.setGravity(Gravity.CENTER_VERTICAL);

        final int[] iconRes = new int[]{R.drawable.ic_home, R.drawable.ic_group, R.drawable.ic_settings};
        final String[] labels = new String[]{"续火花", "好友", "设置"};
        for (int i = 0; i < TAB_COUNT; i++) {
            final int tab = i;
            LinearLayout item = makeNavItem(i, iconRes[i], labels[i], i == TAB_SETTINGS);
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { selectTab(tab); }
            });
            bar.addView(item, new LinearLayout.LayoutParams(0, dp(54), 1f));
            navItems[i] = item;
        }
        return bar;
    }

    private LinearLayout makeNavItem(int index, int iconRes, String label, boolean settings) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setClickable(true);
        item.setFocusable(true);
        item.setBackground(pillSelector(0x00000000, C_NAV_PRESS, 18));

        FrameLayout iconWrap = new FrameLayout(this);
        iconWrap.setLayoutParams(new LinearLayout.LayoutParams(dp(54), dp(29)));
        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setColorFilter(C_SUB);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        iconWrap.addView(icon, new FrameLayout.LayoutParams(dp(21), dp(21), Gravity.CENTER));
        item.addView(iconWrap);

        if (settings) {
            navSettingsDot = new View(this);
            navSettingsDot.setBackground(rounded(0xFFFF5A5F, 5));
            FrameLayout.LayoutParams dotLp = new FrameLayout.LayoutParams(dp(7), dp(7),
                    Gravity.TOP | Gravity.END);
            dotLp.topMargin = dp(1);
            dotLp.rightMargin = dp(9);
            navSettingsDot.setLayoutParams(dotLp);
            navSettingsDot.setVisibility(View.GONE);
            iconWrap.addView(navSettingsDot);
        }

        TextView labelTv = makeText(label, 11f, C_SUB, false);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.topMargin = dp(2);
        item.addView(labelTv, llp);

        navIconWraps[index] = iconWrap;
        navIcons[index] = icon;
        navLabels[index] = labelTv;
        return item;
    }

    private void styleNavItem(int index, boolean selected) {
        FrameLayout iconWrap = index >= 0 && index < TAB_COUNT ? navIconWraps[index] : null;
        ImageView icon = index >= 0 && index < TAB_COUNT ? navIcons[index] : null;
        TextView label = index >= 0 && index < TAB_COUNT ? navLabels[index] : null;
        if (iconWrap != null) iconWrap.setBackground(selected ? rounded(C_PRIMARY_TINT, 14) : null);
        if (icon != null) icon.setColorFilter(selected ? C_PRIMARY : C_SUB);
        if (label != null) {
            label.setTextColor(selected ? C_PRIMARY : C_SUB);
            label.setTypeface(selected ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        }
    }

    private void selectTab(int tab) {
        if (tab < 0 || tab >= TAB_COUNT) tab = TAB_HOME;
        currentTab = tab;
        for (int i = 0; i < TAB_COUNT; i++) {
            if (tabContainers[i] != null) {
                tabContainers[i].setVisibility(i == tab ? View.VISIBLE : View.GONE);
            }
            styleNavItem(i, i == tab);
        }
        if (glassNav != null) {
            glassNav.setSelectedIndex(tab, true);
            glassNav.post(new Runnable() {
                @Override public void run() { glassNav.refreshBackdrop(); }
            });
        }
        if (tab == TAB_FRIENDS) refreshFriends(true);
        if (tab == TAB_SETTINGS && settingsPage != null) settingsPage.onShown();
    }

    private void updateUpdateBanner(boolean hasUpdate, String latestTag) {
        if (updateBanner == null) return;
        if (hasUpdate) {
            String tag = UpdateChecker.versionKey(latestTag);
            updateBannerTitle.setText("发现新版本 v" + tag);
            updateBannerSub.setText("点击查看更新日志与官网下载");
            updateBanner.setVisibility(View.VISIBLE);
        } else {
            updateBanner.setVisibility(View.GONE);
        }
        if (navSettingsDot != null) navSettingsDot.setVisibility(hasUpdate ? View.VISIBLE : View.GONE);
        if (glassNav != null) glassNav.setBadgeVisible(hasUpdate);
    }

    private TextView addPermissionRow(LinearLayout card, String title, String subtitle, final Runnable action) {
        LinearLayout row = makeRow();
        row.setClickable(true);
        row.setPadding(0, dp(2), 0, dp(2));
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); }
        });

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.addView(makeText(title, 15f, C_TEXT, false));
        TextView sub = makeText(subtitle, 12f, C_SUB, false);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sl.topMargin = dp(2);
        sub.setLayoutParams(sl);
        left.addView(sub);
        row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView state = makeText("去开启", 13f, C_PRIMARY, true);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.leftMargin = dp(10);
        row.addView(state, stLp);

        card.addView(row);
        return state;
    }

    private void setPermissionState(TextView tv, boolean granted, String grantedText) {
        tv.setText(granted ? grantedText : "去开启");
        tv.setTextColor(granted ? C_GREEN : C_PRIMARY);
        tv.setTypeface(granted ? Typeface.DEFAULT : Typeface.DEFAULT_BOLD);
    }

    private void setAiExpanded(boolean expanded) {
        aiExpanded = expanded;
        if (aiPanel != null) {
            aiPanel.setVisibility(expanded ? View.VISIBLE : View.GONE);
        }
        if (aiArrowTv != null) {
            aiArrowTv.setText(expanded ? "收起" : "展开");
        }
    }

    private void toggleKeyVisible() {
        keyVisible = !keyVisible;
        if (apiKeyEt != null) {
            apiKeyEt.setTransformationMethod(keyVisible ? null : PasswordTransformationMethod.getInstance());
        }
        if (keyToggleTv != null) {
            keyToggleTv.setText(keyVisible ? "隐藏" : "显示");
        }
    }

    /** v1.7：把毫秒格式化为 0.3–5 秒的紧凑文本（900 → "0.9"，1000 → "1"）。 */
    private static String formatGap(int ms) {
        double sec = ms / 1000d;
        if (Math.abs(sec - Math.rint(sec)) < 0.001) return String.valueOf((int) Math.rint(sec));
        String t = String.format(Locale.US, "%.1f", sec);
        if (t.endsWith("0")) t = t.substring(0, t.length() - 1);
        if (t.endsWith(".")) t = t.substring(0, t.length() - 1);
        return t;
    }

    private void loadPrefs() {
        String key = sp.getString(AlarmScheduler.KEY_API_KEY, "");
        apiKeyEt.setText(key);
        apiUrlEt.setText(sp.getString(AlarmScheduler.KEY_API_URL, AlarmScheduler.DEFAULT_API_URL));
        apiModelEt.setText(sp.getString(AlarmScheduler.KEY_API_MODEL, AlarmScheduler.DEFAULT_API_MODEL));
        msgEt.setText(sp.getString(AlarmScheduler.KEY_MESSAGES, AlarmScheduler.DEFAULT_MESSAGES));
        int h = sp.getInt(AlarmScheduler.KEY_HOUR, 9);
        int m = sp.getInt(AlarmScheduler.KEY_MINUTE, 0);
        hourEt.setText(String.format(Locale.US, "%02d", h));
        minuteEt.setText(String.format(Locale.US, "%02d", m));
        jitterEt.setText(String.valueOf(sp.getInt(AlarmScheduler.KEY_JITTER, 15)));
        gapEt.setText(formatGap(sp.getInt(AlarmScheduler.KEY_SEND_GAP, 900)));
        enableSw.setChecked(sp.getBoolean(AlarmScheduler.KEY_ENABLED, false));
        setAiExpanded(key != null && key.trim().length() > 0);
    }

    private boolean saveSettings(boolean showToast) {
        String msgs = msgEt.getText().toString();
        if (msgs.trim().length() == 0) msgs = AlarmScheduler.DEFAULT_MESSAGES;
        String apiKey = apiKeyEt.getText().toString().trim();
        String apiUrl = apiUrlEt.getText().toString().trim();
        if (apiUrl.length() == 0) apiUrl = AlarmScheduler.DEFAULT_API_URL;
        String apiModel = apiModelEt.getText().toString().trim();
        if (apiModel.length() == 0) apiModel = AlarmScheduler.DEFAULT_API_MODEL;

        if (apiKey.length() > 0) {
            try {
                String normalized = AiMessageGenerator.normalizeEndpoint(apiUrl);
                if (!normalized.matches("https?://[^\\s]+")) {
                    Toast.makeText(this, "API 地址格式不正确，请填写完整 URL", Toast.LENGTH_LONG).show();
                    return false;
                }
            } catch (Throwable t) {
                Toast.makeText(this, "API 地址格式不正确：" + AiMessageGenerator.describeError(t), Toast.LENGTH_LONG).show();
                return false;
            }
        }

        int hour;
        int minute;
        int jitter;
        try {
            hour = Integer.parseInt(hourEt.getText().toString().trim());
            minute = Integer.parseInt(minuteEt.getText().toString().trim());
            jitter = Integer.parseInt(jitterEt.getText().toString().trim());
        } catch (Throwable t) {
            Toast.makeText(this, "小时 / 分钟 / 随机延迟请填数字", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
            Toast.makeText(this, "小时 0–23，分钟 0–59", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (jitter < 0 || jitter > 180) {
            Toast.makeText(this, "随机延迟请填 0–180 分钟", Toast.LENGTH_SHORT).show();
            return false;
        }
        int friendGapMs;
        try {
            double gapSec = Double.parseDouble(gapEt.getText().toString().trim().replace(',', '.'));
            friendGapMs = (int) Math.round(gapSec * 1000d);
        } catch (Throwable t) {
            Toast.makeText(this, "好友间隔请填数字（秒）", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (friendGapMs < 300 || friendGapMs > 5000) {
            Toast.makeText(this, "好友间隔请填 0.3–5 秒（推荐 0.9 秒）", Toast.LENGTH_LONG).show();
            return false;
        }
        String gapText = formatGap(friendGapMs);
        if (!gapText.equals(gapEt.getText().toString().trim())) gapEt.setText(gapText);

        final boolean enabled = enableSw.isChecked();
        sp.edit()
                .putString(AlarmScheduler.KEY_MESSAGES, msgs)
                .putString(AlarmScheduler.KEY_API_KEY, apiKey)
                .putString(AlarmScheduler.KEY_API_URL, apiUrl)
                .putString(AlarmScheduler.KEY_API_MODEL, apiModel)
                .putInt(AlarmScheduler.KEY_HOUR, hour)
                .putInt(AlarmScheduler.KEY_MINUTE, minute)
                .putInt(AlarmScheduler.KEY_JITTER, jitter)
                .putInt(AlarmScheduler.KEY_SEND_GAP, friendGapMs)
                .putBoolean(AlarmScheduler.KEY_ENABLED, enabled)
                .apply();
        if (enabled) AlarmScheduler.schedule(this);
        else AlarmScheduler.cancel(this);
        refreshStatus();

        if (showToast) {
            if (enabled && !canDrawOverlays()) {
                Toast.makeText(this, "已保存并开启定时；请到「运行权限」开启后台弹出页面，否则到点无法执行",
                        Toast.LENGTH_LONG).show();
            } else if (enabled && Build.VERSION.SDK_INT >= 31 && !canExact()) {
                Toast.makeText(this, "已保存；精确闹钟未开启时会回退为非精确闹钟，建议在「运行权限」中开启",
                        Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, enabled ? "已保存并开启每日定时，到点自动执行" : "设置已保存", Toast.LENGTH_SHORT).show();
            }
        }
        return true;
    }

    private void testAi() {
        final String apiKey = apiKeyEt.getText().toString().trim();
        if (apiKey.length() == 0) {
            Toast.makeText(this, "请先填写 API Key", Toast.LENGTH_SHORT).show();
            return;
        }
        String apiUrl = apiUrlEt.getText().toString().trim();
        if (apiUrl.length() == 0) apiUrl = AlarmScheduler.DEFAULT_API_URL;
        String apiModel = apiModelEt.getText().toString().trim();
        if (apiModel.length() == 0) apiModel = AlarmScheduler.DEFAULT_API_MODEL;
        try {
            String normalized = AiMessageGenerator.normalizeEndpoint(apiUrl);
            if (!normalized.matches("https?://[^\\s]+")) {
                Toast.makeText(this, "API 地址格式不正确", Toast.LENGTH_LONG).show();
                return;
            }
        } catch (Throwable t) {
            Toast.makeText(this, "API 地址格式不正确：" + AiMessageGenerator.describeError(t),
                    Toast.LENGTH_LONG).show();
            return;
        }
        final String url = apiUrl;
        final String model = apiModel;
        Toast.makeText(this, "正在测试 AI 生成文案…", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    final String text = AiMessageGenerator.generate("好友", apiKey, url, model);
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            new AlertDialog.Builder(MainActivity.this)
                                    .setTitle("AI 生成结果")
                                    .setMessage(text)
                                    .setPositiveButton("好", null)
                                    .show();
                        }
                    });
                } catch (final Throwable t) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            new AlertDialog.Builder(MainActivity.this)
                                    .setTitle("AI 生成失败")
                                    .setMessage(AiMessageGenerator.describeError(t))
                                    .setPositiveButton("好", null)
                                    .show();
                        }
                    });
                }
            }
        }, "spark-ai-test").start();
    }

    private void copyLog() {
        String log = TaskLog.getLog();
        String text = (log == null || log.length() == 0) ? "暂无运行日志" : log;
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("续火花助手运行日志", text));
                Toast.makeText(this, "已复制运行日志", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable t) {
            Toast.makeText(this, "复制失败：" + t, Toast.LENGTH_SHORT).show();
        }
    }

    private void openOverlaySettings() {
        if (canDrawOverlays()) {
            Toast.makeText(this, "已授权", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Throwable t) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
            } catch (Throwable t2) {
                Toast.makeText(this, "请到系统设置里允许本应用「显示在其他应用上层」", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:" + getPackageName())));
            } catch (Throwable t) {
                Toast.makeText(this, "请到系统设置里允许本应用使用闹钟和提醒", Toast.LENGTH_LONG).show();
            }
        } else {
            Toast.makeText(this, "当前系统无需额外授权", Toast.LENGTH_SHORT).show();
        }
    }

    private void openBatterySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Throwable t) {
            try {
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            } catch (Throwable t2) {
                Toast.makeText(this, "请手动把本应用设为无限制", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void openNotificationSettings() {
        try {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            startActivity(i);
        } catch (Throwable t) {
            try {
                Intent details = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName()));
                startActivity(details);
            } catch (Throwable t2) {
                Toast.makeText(this, "请到系统设置中允许本应用发送通知", Toast.LENGTH_LONG).show();
            }
        }
    }

    private boolean canDrawOverlays() {
        if (Build.VERSION.SDK_INT >= 23) {
            try { return Settings.canDrawOverlays(this); } catch (Throwable t) { return false; }
        }
        return true;
    }

    private boolean canExact() {
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
                return am != null && am.canScheduleExactAlarms();
            } catch (Throwable t) {
                return false;
            }
        }
        return true;
    }

    private boolean isIgnoringBattery() {
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            return pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 100);
                }
            } catch (Throwable ignored) {}
        }
    }

    private String fmtTime(long ms) {
        return new SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(new Date(ms));
    }

    private void refreshStatus() {
        if (loginStatusTv == null || sp == null) return;
        boolean logged = WebViewSetup.hasLoginCookie();
        boolean enabled = sp.getBoolean(AlarmScheduler.KEY_ENABLED, false);
        long next = sp.getLong(AlarmScheduler.KEY_NEXT, 0L);
        boolean running = WebTaskActivity.sRunning;

        // —— 信息卡三元组（左标签 / 右值）
        loginStatusTv.setText(logged ? "已登录" : "未登录");
        loginStatusTv.setTextColor(logged ? C_GREEN : C_WARN);

        if (enabled && next > 0) {
            nextTimeTv.setText(fmtTime(next));
            nextTimeTv.setTextColor(C_TEXT);
        } else {
            nextTimeTv.setText("未开启");
            nextTimeTv.setTextColor(C_SUB);
        }

        String last = sp.getString(AlarmScheduler.KEY_LAST_RESULT, "");
        if (last != null && last.length() > 0) {
            String time = sp.getString(AlarmScheduler.KEY_LAST_TIME, "");
            if (time == null) time = "";
            String cleaned = last.replaceFirst("^(成功|失败) · ", "$1：");
            lastResultTv.setText(cleaned + (time.length() > 0 ? " · " + time : ""));
            lastResultTv.setTextColor(last.startsWith("失败") ? C_STATUS_ERR_TEXT : C_TEXT);
        } else {
            lastResultTv.setText("暂无执行记录");
            lastResultTv.setTextColor(C_SUB);
        }

        if (loginBtn != null) loginBtn.setText(logged ? "切换账号" : "手机号登录抖音");

        // —— 绿色主状态卡
        if (heroCheckTv != null && heroTitleTv != null && heroSubTv != null) {
            if (running) {
                heroCheckTv.setText("任务进行中");
                heroTitleTv.setText("续火花中");
                heroSubTv.setText("正在抖音网页版中逐个发送，完成后自动返回");
            } else if (logged && enabled && next > 0) {
                heroCheckTv.setText("自动任务 · 已开启");
                heroTitleTv.setText("已就绪");
                heroSubTv.setText("下次自动发送 " + fmtTime(next));
            } else if (logged) {
                heroCheckTv.setText("自动任务 · 未开启");
                heroTitleTv.setText("待开启");
                heroSubTv.setText("打开「启用每日自动发送」并保存，到点自动续火花");
            } else {
                heroCheckTv.setText("抖音网页版 · 未登录");
                heroTitleTv.setText("待登录");
                heroSubTv.setText("先用手机号和短信验证码登录，登录状态会保存在本机");
            }
        }
        if (heroBgDrawable != null) {
            boolean good = running || (logged && enabled);
            int top = good ? C_HERO_START : (UiTheme.isDark(this) ? 0xFF2C2C30 : 0xFF4B5563);
            int bottom = good ? C_HERO_END : (UiTheme.isDark(this) ? 0xFF1C1C1E : 0xFF374151);
            heroBgDrawable.setColors(new int[]{top, bottom});
        }

        if (overlayStateTv != null) setPermissionState(overlayStateTv, canDrawOverlays(), "已开启");
        if (exactStateTv != null) setPermissionState(exactStateTv, canExact(), "已开启");
        if (batteryStateTv != null) setPermissionState(batteryStateTv, isIgnoringBattery(), "无限制");
        if (notificationStateTv != null) {
            setPermissionState(notificationStateTv, TaskNotifier.areNotificationsEnabled(this), "已开启");
        }

        String keyValue = sp.getString(AlarmScheduler.KEY_API_KEY, "");
        boolean hasKey = keyValue != null && keyValue.trim().length() > 0;
        if (aiSummaryTv != null) {
            aiSummaryTv.setText(hasKey ? "已配置 API Key · 失败自动回退本地文案" : "未配置，使用本地文案");
        }
        refreshFriends(false);
    }

    private void refreshLog() {
        if (logTv == null) return;
        String log = TaskLog.getLog();
        if (log == null || log.length() == 0) {
            logTv.setText("暂无运行日志");
        } else if (!log.equals(logTv.getText().toString())) {
            logTv.setText(log);
        }
    }
}
