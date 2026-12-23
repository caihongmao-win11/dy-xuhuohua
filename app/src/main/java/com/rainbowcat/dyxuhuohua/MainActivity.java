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
import java.util.Locale;

/**
 * 主界面：HyperOS / MIUIX 风格（浅灰背景 + 大圆角白卡片 + HyperOS 蓝主色）。
 */
public class MainActivity extends Activity {

    private static int C_BG = 0xFFF5F6F8;
    private static int C_CARD = 0xFFFFFFFF;
    private static int C_TEXT = 0xFF111111;
    private static int C_SUB = 0xFF7A808A;
    private static int C_HINT = 0xFFB1B5BD;
    private static int C_LINE = 0xFFF0F1F4;
    private static int C_INPUT = 0xFFF4F5F7;
    private static int C_PRIMARY = 0xFF3482FF;
    private static int C_PRIMARY_PRESS = 0xFF2B6FE0;
    private static int C_PRIMARY_TINT = 0xFFEAF2FF;
    private static int C_PRIMARY_TINT_PRESS = 0xFFDCE9FF;
    private static int C_GREEN = 0xFF1DB56C;
    private static int C_WARN = 0xFFD97706;
    private static int C_SWITCH_OFF = 0xFFD8DBE0;
    private static int C_NAV_PRESS = 0xFFF4F7FC;
    private static int C_LOG_TEXT = 0xFF4B5563;
    private static int C_HERO_START = 0xFFEDF5FF;
    private static int C_HERO_END = 0xFFFFFFFF;
    private static int C_HERO_BORDER = 0xFFDDE9FF;
    private static int C_BANNER_START = 0xFFEAF3FF;
    private static int C_BANNER_END = 0xFFF7FAFF;
    private static int C_BANNER_BORDER = 0xFFD7E6FF;
    private static boolean openSettingsOnCreate = false;

    private SharedPreferences sp;

    private EditText apiKeyEt;
    private EditText apiUrlEt;
    private EditText apiModelEt;
    private EditText msgEt;
    private EditText hourEt;
    private EditText minuteEt;
    private EditText jitterEt;
    private EditText friendCountEt;
    private Switch enableSw;

    private View statusDot;
    private TextView loginStatusTv;
    private TextView loginHintTv;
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
    private static final int TAB_SETTINGS = 1;
    private int currentTab = TAB_HOME;
    private FrameLayout homeContainer;
    private ScrollView homeScroll;
    private LinearLayout homeContent;
    private Button homeSaveBtn;
    private FrameLayout navHost;
    private LinearLayout legacyNavContainer;
    private LiquidGlassNavView glassNav;
    private SettingsPage settingsPage;
    private ScrollView settingsScroll;
    private LinearLayout navHomeItem;
    private LinearLayout navSettingsItem;
    private FrameLayout navHomeIconWrap;
    private FrameLayout navSettingsIconWrap;
    private ImageView navHomeIcon;
    private ImageView navSettingsIcon;
    private TextView navHomeLabel;
    private TextView navSettingsLabel;
    private View navSettingsDot;
    private LinearLayout updateBanner;
    private TextView updateBannerTitle;
    private TextView updateBannerSub;

    private boolean keyVisible = false;
    private boolean aiExpanded = false;

    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final Runnable uiTick = new Runnable() {
        @Override
        public void run() {
            refreshLog();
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
        C_BANNER_START = p.bannerStart;
        C_BANNER_END = p.bannerEnd;
        C_BANNER_BORDER = p.bannerBorder;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (settingsPage != null) settingsPage.onActivityResume();
        refreshStatus();
        refreshLog();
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
        if (currentTab == TAB_SETTINGS) {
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

    private TextView sectionTitle(String text) {
        TextView t = makeText(text, 13f, C_SUB, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(4);
        lp.topMargin = dp(14);
        lp.bottomMargin = dp(8);
        t.setLayoutParams(lp);
        return t;
    }

    private LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(C_CARD, 22));
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(4);
        card.setLayoutParams(lp);
        return card;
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
        b.setTextColor(primary ? 0xFFFFFFFF : C_PRIMARY);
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
        sw.setTrackTintList(new ColorStateList(states, new int[]{C_PRIMARY, C_SWITCH_OFF}));
        sw.setPadding(0, 0, 0, 0);
    }

    private TextView stateDot(int color) {
        TextView dot = new TextView(this);
        dot.setBackground(rounded(color, 6));
        return dot;
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(C_BG);

        FrameLayout stage = new FrameLayout(this);
        stage.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        homeContainer = new FrameLayout(this);
        homeContainer.setBackgroundColor(C_BG);
        stage.addView(homeContainer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        homeScroll = new ScrollView(this);
        homeScroll.setFillViewport(true);
        homeScroll.setClipToPadding(false);
        homeScroll.setVerticalScrollBarEnabled(false);
        homeScroll.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        homeContent = new LinearLayout(this);
        homeContent.setOrientation(LinearLayout.VERTICAL);
        homeContent.setPadding(dp(16), dp(18), dp(16), dp(154));

        LinearLayout content = homeContent;

        // 标题
        TextView title = makeText("续火花助手", 28f, C_TEXT, true);
        content.addView(title);
        TextView subtitle = makeText("抖音网页版 · 本地自动续火花", 13f, C_SUB, false);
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
        updateBannerSub = makeText("点击查看更新日志与夸克网盘下载", 11.5f, C_SUB, false);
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

        LinearLayout hero = makeCard();
        GradientDrawable heroBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{C_HERO_START, C_HERO_END});
        heroBg.setCornerRadius(dp(24));
        heroBg.setStroke(dp(1), C_HERO_BORDER);
        hero.setBackground(heroBg);
        LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        heroLp.topMargin = dp(14);
        heroLp.bottomMargin = dp(4);
        hero.setLayoutParams(heroLp);

        TextView heroLabel = makeText("抖音网页版", 12f, C_SUB, false);
        hero.addView(heroLabel);

        LinearLayout statusRow = makeRow();
        LinearLayout.LayoutParams statusRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusRowLp.topMargin = dp(5);
        statusRow.setLayoutParams(statusRowLp);

        statusDot = stateDot(C_WARN);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(9), dp(9));
        statusDot.setLayoutParams(dotLp);
        statusRow.addView(statusDot);

        loginStatusTv = makeText("未登录", 22f, C_TEXT, true);
        LinearLayout.LayoutParams loginLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        loginLp.leftMargin = dp(8);
        loginStatusTv.setLayoutParams(loginLp);
        statusRow.addView(loginStatusTv);
        hero.addView(statusRow);

        loginHintTv = makeText("点下方按钮用手机号验证码登录，登录后自动保存 Cookie", 12f, C_SUB, false);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintLp.topMargin = dp(4);
        loginHintTv.setLayoutParams(hintLp);
        hero.addView(loginHintTv);

        addDivider(hero);

        hero.addView(makeText("下次自动发送", 12f, C_SUB, false));
        nextTimeTv = makeText("未开启", 18f, C_SUB, true);
        LinearLayout.LayoutParams nextLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nextLp.topMargin = dp(3);
        nextTimeTv.setLayoutParams(nextLp);
        hero.addView(nextTimeTv);

        lastResultTv = makeText("上次结果：暂无执行记录", 12f, C_SUB, false);
        lastResultTv.setSingleLine(true);
        lastResultTv.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams lastLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lastLp.topMargin = dp(6);
        lastResultTv.setLayoutParams(lastLp);
        hero.addView(lastResultTv);

        LinearLayout actionRow = makeRow();
        LinearLayout.LayoutParams actionLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionLp.topMargin = dp(14);
        actionRow.setLayoutParams(actionLp);

        loginBtn = makeButton("手机号登录抖音", true, 24);
        loginBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, DouyinWebActivity.class));
            }
        });
        LinearLayout.LayoutParams lbLp = new LinearLayout.LayoutParams(0, dp(48), 1.15f);
        actionRow.addView(loginBtn, lbLp);

        Button testBtn = makeButton("立即测试", false, 24);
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
        LinearLayout.LayoutParams tbLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        tbLp.leftMargin = dp(10);
        actionRow.addView(testBtn, tbLp);
        hero.addView(actionRow);
        content.addView(hero);

        // 自动任务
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

        LinearLayout countRow = makeRow();
        LinearLayout.LayoutParams crLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        crLp.topMargin = dp(12);
        countRow.setLayoutParams(crLp);
        LinearLayout countLeft = new LinearLayout(this);
        countLeft.setOrientation(LinearLayout.VERTICAL);
        countLeft.addView(makeText("火花好友总数", 15f, C_TEXT, false));
        TextView countSub = makeText("填实际好友数，识别到这么多位就停止向下翻页；填 0 表示扫到列表底部（最多 100 位；群聊自动跳过，不计数）", 12f, C_SUB, false);
        countSub.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams csl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        csl.topMargin = dp(2);
        countSub.setLayoutParams(csl);
        countLeft.addView(countSub);
        countRow.addView(countLeft, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        friendCountEt = makeInput("0", InputType.TYPE_CLASS_NUMBER);
        friendCountEt.setGravity(Gravity.CENTER);
        friendCountEt.setTextSize(16f);
        friendCountEt.setTypeface(Typeface.DEFAULT_BOLD);
        friendCountEt.setFilters(new InputFilter[]{new InputFilter.LengthFilter(3)});
        LinearLayout.LayoutParams fcLp = new LinearLayout.LayoutParams(dp(54), dp(44));
        fcLp.leftMargin = dp(10);
        countRow.addView(friendCountEt, fcLp);
        TextView countUnit = makeText("位", 13f, C_SUB, false);
        LinearLayout.LayoutParams cuLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cuLp.leftMargin = dp(5);
        countRow.addView(countUnit, cuLp);
        msgCard.addView(countRow);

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

        settingsPage = new SettingsPage(this, sp, new Runnable() {
            @Override public void run() { selectTab(TAB_HOME); }
        });
        settingsScroll = settingsPage.getView();
        settingsScroll.setClipToPadding(false);
        settingsScroll.setPadding(0, 0, 0, dp(88));
        settingsScroll.setVisibility(View.GONE);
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
        stage.addView(settingsScroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 底部导航：液态玻璃胶囊 / 传统 HyperOS·MIUIX 白色底栏，内容延伸到导航栏背后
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
                selectTab(index == 0 ? TAB_HOME : TAB_SETTINGS);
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

    /** 根据设置切换液态玻璃导航栏与旧版 HyperOS / MIUIX 底栏，并同步内容底部避让。 */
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
                glassNav.setSelectedIndex(currentTab == TAB_HOME ? 0 : 1, false);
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
        if (homeContent != null) {
            homeContent.setPadding(dp(16), dp(18), dp(16), dp(glass ? 154 : 143));
        }
        if (settingsScroll != null) {
            settingsScroll.setPadding(0, 0, 0, dp(glass ? 88 : 76));
        }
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

        navHomeItem = makeNavItem(R.drawable.ic_home, "首页", false);
        navHomeItem.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { selectTab(TAB_HOME); }
        });
        bar.addView(navHomeItem, new LinearLayout.LayoutParams(0, dp(54), 1f));

        navSettingsItem = makeNavItem(R.drawable.ic_settings, "设置", true);
        navSettingsItem.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { selectTab(TAB_SETTINGS); }
        });
        bar.addView(navSettingsItem, new LinearLayout.LayoutParams(0, dp(54), 1f));
        return bar;
    }

    private LinearLayout makeNavItem(int iconRes, String label, boolean settings) {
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

        if (settings) {
            navSettingsIconWrap = iconWrap;
            navSettingsIcon = icon;
            navSettingsLabel = labelTv;
        } else {
            navHomeIconWrap = iconWrap;
            navHomeIcon = icon;
            navHomeLabel = labelTv;
        }
        return item;
    }

    private void styleNavItem(boolean selected, FrameLayout iconWrap, ImageView icon, TextView label) {
        if (iconWrap != null) iconWrap.setBackground(selected ? rounded(C_PRIMARY_TINT, 14) : null);
        if (icon != null) icon.setColorFilter(selected ? C_PRIMARY : C_SUB);
        if (label != null) {
            label.setTextColor(selected ? C_PRIMARY : C_SUB);
            label.setTypeface(selected ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        }
    }

    private void selectTab(int tab) {
        currentTab = tab;
        boolean home = tab == TAB_HOME;
        if (homeContainer != null) homeContainer.setVisibility(home ? View.VISIBLE : View.GONE);
        if (settingsScroll != null) settingsScroll.setVisibility(home ? View.GONE : View.VISIBLE);
        styleNavItem(home, navHomeIconWrap, navHomeIcon, navHomeLabel);
        styleNavItem(!home, navSettingsIconWrap, navSettingsIcon, navSettingsLabel);
        if (glassNav != null) {
            glassNav.setSelectedIndex(home ? 0 : 1, true);
            glassNav.post(new Runnable() {
                @Override public void run() { glassNav.refreshBackdrop(); }
            });
        }
        if (!home && settingsPage != null) settingsPage.onShown();
    }

    private void updateUpdateBanner(boolean hasUpdate, String latestTag) {
        if (updateBanner == null) return;
        if (hasUpdate) {
            String tag = UpdateChecker.versionKey(latestTag);
            updateBannerTitle.setText("发现新版本 v" + tag);
            updateBannerSub.setText("点击查看更新日志与夸克网盘下载");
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
        friendCountEt.setText(String.valueOf(sp.getInt(AlarmScheduler.KEY_FRIEND_COUNT, 0)));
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
        int friendCount = 0;
        String friendCountText = friendCountEt.getText().toString().trim();
        if (friendCountText.length() > 0) {
            try {
                friendCount = Integer.parseInt(friendCountText);
            } catch (Throwable t) {
                Toast.makeText(this, "火花好友总数请填数字", Toast.LENGTH_SHORT).show();
                return false;
            }
        }
        if (friendCount < 0 || friendCount > 100) {
            Toast.makeText(this, "火花好友总数请填 0–100；填 0 表示自动扫到列表底部", Toast.LENGTH_LONG).show();
            return false;
        }

        final boolean enabled = enableSw.isChecked();
        sp.edit()
                .putString(AlarmScheduler.KEY_MESSAGES, msgs)
                .putString(AlarmScheduler.KEY_API_KEY, apiKey)
                .putString(AlarmScheduler.KEY_API_URL, apiUrl)
                .putString(AlarmScheduler.KEY_API_MODEL, apiModel)
                .putInt(AlarmScheduler.KEY_HOUR, hour)
                .putInt(AlarmScheduler.KEY_MINUTE, minute)
                .putInt(AlarmScheduler.KEY_JITTER, jitter)
                .putInt(AlarmScheduler.KEY_FRIEND_COUNT, friendCount)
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
        if (loginStatusTv == null) return;
        boolean logged = WebViewSetup.hasLoginCookie();
        loginStatusTv.setText(logged ? "已登录" : "未登录");
        loginHintTv.setText(logged ? "登录状态已保存，可在「设置 → 账号与登录」退出或更换账号"
                : "点下方按钮用手机号和短信验证码登录，不再需要扫码");
        if (loginBtn != null) loginBtn.setText(logged ? "切换账号" : "手机号登录抖音");
        if (statusDot != null) {
            statusDot.setBackground(rounded(logged ? C_GREEN : C_WARN, 6));
        }

        boolean enabled = sp.getBoolean(AlarmScheduler.KEY_ENABLED, false);
        long next = sp.getLong(AlarmScheduler.KEY_NEXT, 0L);
        if (enabled && next > 0) {
            nextTimeTv.setText(fmtTime(next) + " 自动发送");
            nextTimeTv.setTextColor(C_TEXT);
        } else {
            nextTimeTv.setText("未开启");
            nextTimeTv.setTextColor(C_SUB);
        }

        String last = sp.getString(AlarmScheduler.KEY_LAST_RESULT, "");
        if (last != null && last.length() > 0) {
            String time = sp.getString(AlarmScheduler.KEY_LAST_TIME, "");
            if (time == null) time = "";
            lastResultTv.setText("上次结果：" + last + (time.length() > 0 ? " · " + time : ""));
        } else {
            lastResultTv.setText("上次结果：暂无执行记录");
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