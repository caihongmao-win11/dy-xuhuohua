package com.rainbowcat.dyxuhuohua;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 设置页：关于软件、使用说明、官网、作者信息、QQ 交流群、赞赏支持与 GitHub 更新检查。
 */
public class SettingsPage {

    public interface Listener {
        void onUpdateStateChanged(boolean hasUpdate, String latestTag);
        void onLogoutRequested();
        void onGlassNavChanged();
        void onThemeModeChanged();
    }

    private static int C_BG = 0xFFF5F6F8;
    private static int C_CARD = 0xFFFFFFFF;
    private static int C_TEXT = 0xFF111111;
    private static int C_SUB = 0xFF7A808A;
    private static int C_HINT = 0xFFA8ADB6;
    private static int C_LINE = 0xFFF0F1F4;
    private static int C_INPUT = 0xFFF5F7FA;
    private static int C_PRIMARY = 0xFF3482FF;
    private static int C_PRIMARY_PRESS = 0xFF2B6FE0;
    private static int C_PRIMARY_TINT = 0xFFEAF2FF;
    private static int C_PRIMARY_TINT_PRESS = 0xFFDCE9FF;
    private static int C_GREEN = 0xFF1DB56C;
    private static int C_WARN = 0xFFD97706;
    private static int C_SWITCH_OFF = 0xFFD8DBE0;
    private static int C_UPDATE_START = 0xFFEAF3FF;
    private static int C_UPDATE_END = 0xFFFFFFFF;
    private static int C_UPDATE_BORDER = 0xFFDCE8FF;
    private static int C_PILL_BG = 0xFFF0F2F5;
    private static int C_CHANGELOG_BG = 0xFFF7F9FC;
    private static int C_LOG_TEXT = 0xFF4B5563;
    private static int C_LOGOUT_BG = 0xFFFFF1F0;
    private static int C_LOGOUT_PRESS = 0xFFFFE1DF;
    private static int C_DANGER = 0xFFD94B4B;
    private static int C_QQ_BG = 0xFFF0F7FF;
    private static int C_QQ_TINT = 0xFFE8F4FF;
    private static int C_QQ_BLUE = 0xFF1688F0;
    private static int C_HEART_BG = 0xFFFFEFEC;
    private static int C_HEART_ICON = 0xFFFF6B57;
    private static int C_STATUS_GREEN_BG = 0xFFE7F8EF;
    private static int C_STATUS_WARN_BG = 0xFFFFF4E5;
    private static int C_STATUS_ERR_BG = 0xFFFDECEC;
    private static int C_STATUS_ERR_TEXT = 0xFFD64545;
    private static int C_LOG_BG = 0xFFFFFFFF;

    private final Activity activity;
    private final SharedPreferences sp;
    private final Runnable onClose;
    private final Handler ui = new Handler(Looper.getMainLooper());

    private ScrollView scrollView;
    private TextView versionTv;
    private TextView statusPillTv;
    private TextView latestVersionTv;
    private TextView latestMetaTv;
    private TextView changelogTv;
    private TextView lastCheckTv;
    private TextView checkBtnLabel;
    private LinearLayout checkBtn;
    private LinearLayout downloadBtn;
    private TextView downloadBtnLabel;
    private LinearLayout downloadStatusBox;
    private ProgressBar downloadProgressBar;
    private TextView downloadStatusTv;
    private TextView accountStatusTv;
    private Switch autoCheckSw;

    private final UpdateDownloader downloader = new UpdateDownloader();
    private boolean downloading = false;
    private int downloadPercent = 0;
    private long downloadBytes = 0L;
    private long downloadTotal = 0L;
    private String downloadError = "";
    private File downloadedApk = null;
    private String downloadedTag = "";
    private boolean pendingInstall = false;

    private Listener listener;
    private String currentVersion = "1.5";
    private String latestTag = "";
    private String latestName = "";
    private String latestBody = "";
    private String latestUrl = "";
    private String latestPublished = "";
    private String latestApkUrl = "";
    private String latestApkName = "";
    private long latestApkSize = 0L;
    private String lastError = "";
    private long lastCheckTime = 0L;
    private boolean checking = false;
    private boolean autoCheckStarted = false;

    public SettingsPage(Activity activity, SharedPreferences sp, Runnable onClose) {
        this.activity = activity;
        this.sp = sp;
        this.onClose = onClose;
        bindThemeColors();
        this.currentVersion = UpdateChecker.currentVersionName(activity);
        loadCache();
        syncDownloadedApk();
        buildView();
    }

    public ScrollView getView() {
        return scrollView;
    }

    private void bindThemeColors() {
        UiTheme.Palette p = UiTheme.palette(activity);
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
        C_UPDATE_START = p.updateStart;
        C_UPDATE_END = p.updateEnd;
        C_UPDATE_BORDER = p.updateBorder;
        C_PILL_BG = p.pillBg;
        C_CHANGELOG_BG = p.changelogBg;
        C_LOG_TEXT = p.logText;
        C_LOGOUT_BG = p.logoutBg;
        C_LOGOUT_PRESS = p.logoutBgPress;
        C_DANGER = p.danger;
        C_QQ_BG = p.qqBg;
        C_QQ_TINT = p.qqTint;
        C_QQ_BLUE = p.qqBlue;
        C_HEART_BG = p.heartBg;
        C_HEART_ICON = p.danger;
        C_STATUS_GREEN_BG = p.statusGreenBg;
        C_STATUS_WARN_BG = p.statusWarnBg;
        C_STATUS_ERR_BG = p.statusErrBg;
        C_STATUS_ERR_TEXT = p.statusErrText;
        C_LOG_BG = p.logBg;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
        notifyListener();
    }

    public boolean hasUpdateAvailable() {
        return latestTag != null && latestTag.length() > 0
                && UpdateChecker.isNewer(latestTag, currentVersion);
    }

    public String getLatestTag() {
        return latestTag == null ? "" : latestTag;
    }

    /** 每次打开 App 时调用一次：根据设置自动检查 GitHub 最新 Release。 */
    public void autoCheckIfNeeded() {
        if (autoCheckStarted) return;
        autoCheckStarted = true;
        if (sp.getBoolean(UpdateChecker.KEY_AUTO_CHECK, true)) {
            ui.postDelayed(new Runnable() {
                @Override public void run() { checkForUpdates(false); }
            }, 450L);
        }
    }

    public void onShown() {
        syncDownloadedApk();
        updateAccountState();
        refreshUi();
    }

    /** MainActivity.onResume 时调用：从「允许安装未知应用」设置页返回后继续安装。 */
    public void onActivityResume() {
        if (downloading) refreshUi();
        if (pendingInstall && downloadedApk != null && downloadedApk.exists()
                && UpdateInstaller.canInstall(activity)) {
            pendingInstall = false;
            installDownloadedApk();
        }
    }

    private void loadCache() {
        UpdateChecker.Release r = UpdateChecker.loadCachedRelease(activity);
        latestTag = safe(r.tagName);
        latestName = safe(r.name);
        latestBody = safe(r.body);
        latestUrl = safe(r.htmlUrl);
        latestPublished = safe(r.publishedAt);
        latestApkUrl = safe(r.apkUrl);
        latestApkName = safe(r.apkName);
        latestApkSize = r.apkSize;
        lastCheckTime = UpdateChecker.lastCheckTime(activity);
    }

    private boolean hasReadyApk() {
        return downloadedApk != null && downloadedApk.exists() && downloadedApk.length() > 0
                && (latestApkSize <= 0 || downloadedApk.length() == latestApkSize)
                && !downloading && latestTag.length() > 0
                && downloadedTag.equals(latestTag);
    }

    /** 如果更新包已经下载完成且大小匹配，直接复用，避免重复下载。 */
    private void syncDownloadedApk() {
        if (latestTag.length() == 0) {
            downloadedApk = null;
            downloadedTag = "";
            return;
        }
        if (hasReadyApk()) return;
        File f = UpdateInstaller.apkFile(activity, latestTag);
        if (f.exists() && f.isFile() && f.length() > 0
                && (latestApkSize <= 0 || f.length() == latestApkSize)) {
            downloadedApk = f;
            downloadedTag = latestTag;
        } else if (!downloading) {
            downloadedApk = null;
            downloadedTag = "";
        }
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }

    private int dp(float v) {
        return (int) (v * activity.getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable rounded(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private GradientDrawable gradient(int start, int end, float radiusDp, int strokeColor) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{start, end});
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) g.setStroke(dp(1), strokeColor);
        return g;
    }

    private StateListDrawable pillSelector(int normal, int pressed, float radiusDp) {
        StateListDrawable sd = new StateListDrawable();
        sd.addState(new int[]{android.R.attr.state_pressed}, rounded(pressed, radiusDp));
        sd.addState(new int[]{}, rounded(normal, radiusDp));
        return sd;
    }

    private StateListDrawable pressBg(int pressedColor, float radiusDp) {
        StateListDrawable sd = new StateListDrawable();
        sd.addState(new int[]{android.R.attr.state_pressed}, rounded(pressedColor, radiusDp));
        sd.addState(new int[]{}, rounded(0x00000000, radiusDp));
        return sd;
    }

    private TextView makeText(String text, float sizeSp, int color, boolean bold) {
        TextView t = new TextView(activity);
        t.setText(text);
        t.setTextSize(sizeSp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setIncludeFontPadding(false);
        return t;
    }

    private void setMargins(View v, int left, int top, int right, int bottom) {
        ViewGroup.LayoutParams raw = v.getLayoutParams();
        if (!(raw instanceof LinearLayout.LayoutParams)) {
            raw = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) raw;
        lp.leftMargin = dp(left);
        lp.topMargin = dp(top);
        lp.rightMargin = dp(right);
        lp.bottomMargin = dp(bottom);
        v.setLayoutParams(lp);
    }

    private TextView sectionTitle(String text) {
        TextView t = makeText(text, 13f, C_SUB, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(4);
        lp.topMargin = dp(18);
        lp.bottomMargin = dp(8);
        t.setLayoutParams(lp);
        return t;
    }

    private LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(C_CARD, 22));
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setElevation(dp(0.6f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(2);
        card.setLayoutParams(lp);
        return card;
    }

    private void addDivider(LinearLayout parent) {
        View v = new View(activity);
        v.setBackgroundColor(C_LINE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        lp.topMargin = dp(12);
        lp.bottomMargin = dp(12);
        parent.addView(v, lp);
    }

    private LinearLayout makeRow() {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private ImageView makeIcon(int res, int color, int sizeDp) {
        ImageView iv = new ImageView(activity);
        iv.setImageResource(res);
        iv.setColorFilter(color);
        iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return iv;
    }

    private FrameLayout makeIconBadge(int res, int tint, int bgColor, int boxDp) {
        FrameLayout box = new FrameLayout(activity);
        box.setBackground(rounded(bgColor, 13));
        FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(dp(21), dp(21), Gravity.CENTER);
        ImageView iv = new ImageView(activity);
        iv.setImageResource(res);
        iv.setColorFilter(tint);
        iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        box.addView(iv, iconLp);
        box.setLayoutParams(new LinearLayout.LayoutParams(dp(boxDp), dp(boxDp)));
        return box;
    }

    /** 返回 [图标, 文字] 结构的胶囊按钮，第 1 个子项为 TextView。 */
    private LinearLayout makeActionPill(String text, int iconRes, boolean primary, int heightDp) {
        LinearLayout btn = new LinearLayout(activity);
        btn.setOrientation(LinearLayout.HORIZONTAL);
        btn.setGravity(Gravity.CENTER);
        btn.setClickable(true);
        btn.setFocusable(true);
        btn.setBackground(pillSelector(
                primary ? C_PRIMARY : C_PRIMARY_TINT,
                primary ? C_PRIMARY_PRESS : C_PRIMARY_TINT_PRESS, 24));
        btn.setPadding(dp(12), 0, dp(12), 0);
        btn.setElevation(0);
        if (Build.VERSION.SDK_INT >= 21) btn.setStateListAnimator(null);

        ImageView iv = new ImageView(activity);
        iv.setImageResource(iconRes);
        iv.setColorFilter(primary ? 0xFFFFFFFF : C_PRIMARY);
        iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(17), dp(17));
        btn.addView(iv, ilp);

        TextView tv = new TextView(activity);
        tv.setText(text);
        tv.setTextSize(14f);
        tv.setTextColor(primary ? 0xFFFFFFFF : C_PRIMARY);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setIncludeFontPadding(false);
        tv.setSingleLine(true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = dp(6);
        btn.addView(tv, tlp);
        btn.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(heightDp)));
        return btn;
    }

    private void styleSwitch(Switch sw) {
        sw.setShowText(false);
        int[][] states = new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}};
        sw.setThumbTintList(new ColorStateList(states, new int[]{0xFFFFFFFF, 0xFFFFFFFF}));
        sw.setTrackTintList(new ColorStateList(states, new int[]{C_PRIMARY, C_SWITCH_OFF}));
        sw.setPadding(0, 0, 0, 0);
    }

    private void buildView() {
        scrollView = new ScrollView(activity);
        scrollView.setBackgroundColor(C_BG);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);
        scrollView.setVerticalScrollBarEnabled(false);

        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(18), dp(16), dp(30));
        scrollView.addView(content);

        // 顶部标题 + 关闭按钮
        LinearLayout header = makeRow();
        LinearLayout titleCol = new LinearLayout(activity);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = makeText("设置", 28f, C_TEXT, true);
        titleCol.addView(title);
        TextView sub = makeText("关于软件、交流赞赏与版本更新", 13f, C_SUB, false);
        setMargins(sub, 0, 4, 0, 0);
        titleCol.addView(sub);
        header.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout closeBtn = new LinearLayout(activity);
        closeBtn.setOrientation(LinearLayout.HORIZONTAL);
        closeBtn.setGravity(Gravity.CENTER);
        closeBtn.setClickable(true);
        closeBtn.setFocusable(true);
        closeBtn.setBackground(pillSelector(C_CARD, C_INPUT, 20));
        closeBtn.setPadding(dp(12), dp(8), dp(12), dp(8));
        closeBtn.setElevation(dp(1));
        ImageView closeIcon = new ImageView(activity);
        closeIcon.setImageResource(R.drawable.ic_close);
        closeIcon.setColorFilter(C_SUB);
        closeBtn.addView(closeIcon, new LinearLayout.LayoutParams(dp(15), dp(15)));
        TextView closeText = makeText("关闭", 13f, C_TEXT, true);
        LinearLayout.LayoutParams ctlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ctlp.leftMargin = dp(4);
        closeBtn.addView(closeText, ctlp);
        closeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (onClose != null) onClose.run();
            }
        });
        header.addView(closeBtn);
        content.addView(header);

        // 版本与更新卡片
        LinearLayout updateCard = new LinearLayout(activity);
        updateCard.setOrientation(LinearLayout.VERTICAL);
        updateCard.setBackground(gradient(C_UPDATE_START, C_UPDATE_END, 24, C_UPDATE_BORDER));
        updateCard.setPadding(dp(18), dp(17), dp(18), dp(17));
        updateCard.setElevation(dp(0.8f));
        LinearLayout.LayoutParams uclp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        uclp.topMargin = dp(18);
        updateCard.setLayoutParams(uclp);

        LinearLayout topRow = makeRow();
        // 透明火苗：不再带白色方块底，深色模式下也不会突兀。
        FrameLayout appIconBox = new FrameLayout(activity);
        ImageView appIcon = new ImageView(activity);
        appIcon.setImageResource(R.drawable.ic_flame);
        appIcon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        appIconBox.addView(appIcon, new FrameLayout.LayoutParams(dp(58), dp(58), Gravity.CENTER));
        topRow.addView(appIconBox, new LinearLayout.LayoutParams(dp(64), dp(64)));

        LinearLayout appText = new LinearLayout(activity);
        appText.setOrientation(LinearLayout.VERTICAL);
        TextView appName = makeText("续火花助手", 20f, C_TEXT, true);
        appText.addView(appName);
        versionTv = makeText("当前版本 v" + currentVersion, 12f, C_SUB, false);
        setMargins(versionTv, 0, 4, 0, 0);
        appText.addView(versionTv);
        LinearLayout.LayoutParams atlp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        atlp.leftMargin = dp(12);
        topRow.addView(appText, atlp);

        statusPillTv = makeText("尚未检查", 11.5f, C_SUB, true);
        statusPillTv.setPadding(dp(10), dp(5), dp(10), dp(5));
        statusPillTv.setBackground(rounded(C_PILL_BG, 12));
        topRow.addView(statusPillTv);
        updateCard.addView(topRow);

        TextView slogan = makeText("让每一簇火花，都不缺席。", 14f, C_TEXT, true);
        setMargins(slogan, 0, 14, 0, 0);
        updateCard.addView(slogan);
        TextView intro = makeText("在抖音网页版中模拟真人点击、输入和发送，不直接调用发消息接口，保留官方登录与风控链路；支持自动识别火花好友、跳过群聊、每日定时与本机 / AI 双文案。",
                12.5f, C_SUB, false);
        intro.setLineSpacing(dp(3), 1f);
        setMargins(intro, 0, 6, 0, 0);
        updateCard.addView(intro);

        addDivider(updateCard);

        TextView latestLabel = makeText("最新发行版", 12f, C_SUB, false);
        updateCard.addView(latestLabel);
        latestVersionTv = makeText("最新发行版 · 尚未检查", 17f, C_TEXT, true);
        setMargins(latestVersionTv, 0, 5, 0, 0);
        updateCard.addView(latestVersionTv);
        latestMetaTv = makeText("点击「检查更新」获取 GitHub 上的最新版本", 11.5f, C_SUB, false);
        latestMetaTv.setLineSpacing(dp(2), 1f);
        setMargins(latestMetaTv, 0, 4, 0, 0);
        updateCard.addView(latestMetaTv);

        LinearLayout notesHeader = makeRow();
        notesHeader.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams nhlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nhlp.topMargin = dp(14);
        notesHeader.setLayoutParams(nhlp);
        notesHeader.addView(makeText("更新日志", 12f, C_SUB, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        lastCheckTv = makeText("", 10.5f, C_HINT, false);
        notesHeader.addView(lastCheckTv);
        updateCard.addView(notesHeader);

        // 直接完整展示更新日志，不再放进固定高度的内层 ScrollView，避免嵌套滚动导致内容显示不全。
        changelogTv = new TextView(activity);
        changelogTv.setText("暂无更新日志");
        changelogTv.setTextSize(12.5f);
        changelogTv.setTextColor(C_LOG_TEXT);
        changelogTv.setLineSpacing(dp(3), 1f);
        changelogTv.setBackground(rounded(C_CHANGELOG_BG, 16));
        changelogTv.setPadding(dp(12), dp(10), dp(12), dp(10));
        changelogTv.setIncludeFontPadding(false);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(7);
        updateCard.addView(changelogTv, clp);

        LinearLayout btnRow = makeRow();
        LinearLayout.LayoutParams brlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        brlp.topMargin = dp(14);
        btnRow.setLayoutParams(brlp);

        checkBtn = makeActionPill("检查更新", R.drawable.ic_update, true, 46);
        checkBtnLabel = (TextView) checkBtn.getChildAt(1);
        checkBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { checkForUpdates(true); }
        });
        LinearLayout.LayoutParams cblp = new LinearLayout.LayoutParams(0, dp(46), 1f);
        btnRow.addView(checkBtn, cblp);

        downloadBtn = makeActionPill("立即更新", R.drawable.ic_download, false, 46);
        downloadBtnLabel = (TextView) downloadBtn.getChildAt(1);
        downloadBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { handleUpdateButtonClick(); }
        });
        LinearLayout.LayoutParams dblp = new LinearLayout.LayoutParams(0, dp(46), 1f);
        dblp.leftMargin = dp(10);
        btnRow.addView(downloadBtn, dblp);
        updateCard.addView(btnRow);

        downloadStatusBox = new LinearLayout(activity);
        downloadStatusBox.setOrientation(LinearLayout.VERTICAL);
        downloadStatusBox.setVisibility(View.GONE);
        LinearLayout.LayoutParams dsblp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dsblp.topMargin = dp(10);
        downloadStatusBox.setLayoutParams(dsblp);
        downloadProgressBar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        downloadProgressBar.setMax(100);
        downloadProgressBar.setProgressTintList(ColorStateList.valueOf(C_PRIMARY));
        downloadProgressBar.setMinimumHeight(0);
        LinearLayout.LayoutParams pblp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(7));
        downloadStatusBox.addView(downloadProgressBar, pblp);
        downloadStatusTv = makeText("", 11.5f, C_SUB, false);
        setMargins(downloadStatusTv, 0, 6, 0, 0);
        downloadStatusBox.addView(downloadStatusTv);
        updateCard.addView(downloadStatusBox);

        addDivider(updateCard);

        LinearLayout autoRow = makeRow();
        LinearLayout autoLeft = new LinearLayout(activity);
        autoLeft.setOrientation(LinearLayout.VERTICAL);
        autoLeft.addView(makeText("每次打开软件检测更新", 15f, C_TEXT, false));
        TextView autoSub = makeText("启动时自动读取 GitHub 上的最新版本与更新日志", 12f, C_SUB, false);
        autoSub.setLineSpacing(dp(2), 1f);
        setMargins(autoSub, 0, 3, 0, 0);
        autoLeft.addView(autoSub);
        autoRow.addView(autoLeft, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        autoCheckSw = new Switch(activity);
        styleSwitch(autoCheckSw);
        autoCheckSw.setChecked(sp.getBoolean(UpdateChecker.KEY_AUTO_CHECK, true));
        autoCheckSw.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sp.edit().putBoolean(UpdateChecker.KEY_AUTO_CHECK, isChecked).apply();
            Toast.makeText(activity,
                    isChecked ? "已开启：每次打开软件自动检测更新" : "已关闭自动检测更新",
                    Toast.LENGTH_SHORT).show();
            if (isChecked && latestTag.length() == 0 && !checking) checkForUpdates(false);
        });
        LinearLayout.LayoutParams swlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        swlp.leftMargin = dp(10);
        autoRow.addView(autoCheckSw, swlp);
        updateCard.addView(autoRow);

        content.addView(updateCard);

        // 账号与登录（退出登录 / 更换账号）
        content.addView(sectionTitle("账号与登录"));
        LinearLayout accountCard = makeCard();
        LinearLayout accountRow = makeRow();
        accountRow.addView(makeIconBadge(R.drawable.ic_person, C_PRIMARY, C_PRIMARY_TINT, 40));
        LinearLayout accountText = new LinearLayout(activity);
        accountText.setOrientation(LinearLayout.VERTICAL);
        accountText.addView(makeText("抖音账号", 15f, C_TEXT, true));
        accountStatusTv = makeText("正在检查登录状态…", 12f, C_SUB, false);
        setMargins(accountStatusTv, 0, 3, 0, 0);
        accountText.addView(accountStatusTv);
        LinearLayout.LayoutParams accountLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        accountLp.leftMargin = dp(12);
        accountRow.addView(accountText, accountLp);

        LinearLayout logoutBtn = new LinearLayout(activity);
        logoutBtn.setOrientation(LinearLayout.HORIZONTAL);
        logoutBtn.setGravity(Gravity.CENTER);
        logoutBtn.setClickable(true);
        logoutBtn.setFocusable(true);
        logoutBtn.setBackground(pillSelector(C_LOGOUT_BG, C_LOGOUT_PRESS, 20));
        logoutBtn.setPadding(dp(13), 0, dp(13), 0);
        logoutBtn.setElevation(0);
        TextView logoutTv = makeText("退出登录", 13.5f, C_DANGER, true);
        logoutBtn.addView(logoutTv);
        LinearLayout.LayoutParams lblp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        lblp.leftMargin = dp(8);
        accountRow.addView(logoutBtn, lblp);
        logoutBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { confirmLogout(); }
        });
        accountCard.addView(accountRow);
        TextView logoutTip = makeText("退出后会清除本机登录 Cookie 与网页缓存，并打开登录页，方便更换其他抖音账号。",
                11.5f, C_HINT, false);
        logoutTip.setLineSpacing(dp(2), 1f);
        setMargins(logoutTip, 0, 10, 0, 0);
        accountCard.addView(logoutTip);
        content.addView(accountCard);

        // 外观与导航
        content.addView(sectionTitle("外观与导航"));
        LinearLayout appearanceCard = makeCard();

        appearanceCard.addView(makeText("深色模式", 15f, C_TEXT, false));
        TextView themeSub = makeText("跟随系统自动切换，或固定使用浅色 / 深色主题", 12f, C_SUB, false);
        themeSub.setLineSpacing(dp(2), 1f);
        setMargins(themeSub, 0, 3, 0, 0);
        appearanceCard.addView(themeSub);

        final String currentMode = UiTheme.getMode(activity);
        LinearLayout themeOptions = makeRow();
        LinearLayout.LayoutParams toLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        toLp.topMargin = dp(11);
        themeOptions.setLayoutParams(toLp);
        final String[] modes = {UiTheme.MODE_SYSTEM, UiTheme.MODE_LIGHT, UiTheme.MODE_DARK};
        final String[] labels = {"跟随系统", "浅色", "深色"};
        for (int i = 0; i < modes.length; i++) {
            final String mode = modes[i];
            boolean selected = mode.equals(currentMode);
            TextView option = makeText(labels[i], 13.5f,
                    selected ? 0xFFFFFFFF : C_SUB, selected);
            option.setGravity(Gravity.CENTER);
            option.setClickable(true);
            option.setFocusable(true);
            option.setPadding(dp(4), dp(10), dp(4), dp(10));
            option.setBackground(rounded(selected ? C_PRIMARY : C_INPUT, 14));
            option.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (mode.equals(UiTheme.getMode(activity))) return;
                    sp.edit().putString(AlarmScheduler.KEY_THEME_MODE, mode).apply();
                    if (listener != null) listener.onThemeModeChanged();
                }
            });
            LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(0, dp(40), 1f);
            if (i < modes.length - 1) olp.rightMargin = dp(8);
            themeOptions.addView(option, olp);
        }
        appearanceCard.addView(themeOptions);
        addDivider(appearanceCard);

        LinearLayout glassRow = makeRow();
        LinearLayout glassLeft = new LinearLayout(activity);
        glassLeft.setOrientation(LinearLayout.VERTICAL);
        glassLeft.addView(makeText("液态玻璃导航栏", 15f, C_TEXT, false));
        TextView glassSub = makeText("玻璃胶囊、模糊折射与液滴滑动效果（Android 13+ 折射 / 低版本磨砂）；关闭后恢复 HyperOS / MIUIX 底栏", 12f, C_SUB, false);
        glassSub.setLineSpacing(dp(2), 1f);
        setMargins(glassSub, 0, 3, 0, 0);
        glassLeft.addView(glassSub);
        glassRow.addView(glassLeft, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch glassSw = new Switch(activity);
        styleSwitch(glassSw);
        glassSw.setChecked(sp.getBoolean(AlarmScheduler.KEY_GLASS_NAV, true));
        glassSw.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sp.edit().putBoolean(AlarmScheduler.KEY_GLASS_NAV, isChecked).apply();
            Toast.makeText(activity,
                    isChecked ? "已开启液态玻璃导航栏" : "已关闭，恢复 HyperOS / MIUIX 底栏",
                    Toast.LENGTH_SHORT).show();
            if (listener != null) listener.onGlassNavChanged();
        });
        LinearLayout.LayoutParams gswlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gswlp.leftMargin = dp(10);
        glassRow.addView(glassSw, gswlp);
        appearanceCard.addView(glassRow);
        content.addView(appearanceCard);

        // 关于软件
        content.addView(sectionTitle("关于软件"));
        LinearLayout aboutCard = makeCard();
        LinearLayout aboutHead = makeRow();
        aboutHead.addView(makeIconBadge(R.drawable.ic_info, C_PRIMARY, C_PRIMARY_TINT, 38));
        LinearLayout aboutHeadText = new LinearLayout(activity);
        aboutHeadText.setOrientation(LinearLayout.VERTICAL);
        aboutHeadText.addView(makeText("续火花助手", 16f, C_TEXT, true));
        TextView aboutTag = makeText("Android 8.0+ · 本地运行 · GPL-3.0 开源", 12f, C_SUB, false);
        setMargins(aboutTag, 0, 3, 0, 0);
        aboutHeadText.addView(aboutTag);
        LinearLayout.LayoutParams ahtlp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ahtlp.leftMargin = dp(12);
        aboutHead.addView(aboutHeadText, ahtlp);
        aboutCard.addView(aboutHead);

        addDivider(aboutCard);
        TextView aboutDesc = makeText("在 App 内嵌抖音网页版中模拟真人点击、输入和发送，不直接调用发消息接口，保留官方登录与风控链路；自动识别带火花的一对一好友并跳过群聊，按设定时间发送每日问候。支持开机自启动与后台定时执行。登录 Cookie、设置与 API Key 仅保存在本机，不收集、不上传用户数据。",
                12.5f, C_SUB, false);
        aboutDesc.setLineSpacing(dp(3), 1f);
        aboutCard.addView(aboutDesc);
        addDivider(aboutCard);
        aboutCard.addView(makeLinkRow(R.drawable.ic_globe, "官方网站",
                "caihongmao-win11.github.io/dy-xuhuohua", UpdateChecker.SITE_URL));
        addDivider(aboutCard);
        aboutCard.addView(makeLinkRow(R.drawable.ic_book, "使用说明",
                "安装、权限、定时与故障排查完整教程", UpdateChecker.GUIDE_URL));
        addDivider(aboutCard);
        aboutCard.addView(makeLinkRow(R.drawable.ic_code, "GitHub 仓库",
                UpdateChecker.REPO, UpdateChecker.REPO_URL));
        addDivider(aboutCard);
        aboutCard.addView(makeLinkRow(R.drawable.ic_shield, "开源协议",
                "GNU GPL v3.0", UpdateChecker.LICENSE_URL));
        content.addView(aboutCard);

        // 使用说明
        content.addView(sectionTitle("快速使用说明"));
        LinearLayout guideCard = makeCard();
        guideCard.addView(makeStepRow("1", "登录抖音",
                "在首页点「手机号登录抖音」，输入手机号与短信验证码完成登录，Cookie 仅保存在本机。"));
        addDivider(guideCard);
        guideCard.addView(makeStepRow("2", "配置并授权",
                "设置火花好友总数、文案与发送时间；在首页「运行权限」开启后台弹出页面、精确闹钟、电池无限制与通知权限，HyperOS 再允许自启动。"));
        addDivider(guideCard);
        guideCard.addView(makeStepRow("3", "测试并开启定时",
                "先点「立即测试」确认日志显示发送成功，再打开「启用每日自动发送」并点击底部「保存设置」。"));
        addDivider(guideCard);
        guideCard.addView(makeLinkRow(R.drawable.ic_book, "查看完整图文使用说明",
                "打开 GitHub 上的《续火花助手-使用说明》", UpdateChecker.GUIDE_URL));
        content.addView(guideCard);

        // 作者信息
        content.addView(sectionTitle("作者信息"));
        LinearLayout authorCard = makeCard();
        LinearLayout authorRow = makeRow();
        authorRow.addView(makeIconBadge(R.drawable.ic_person, C_PRIMARY, C_PRIMARY_TINT, 42));
        LinearLayout authorText = new LinearLayout(activity);
        authorText.setOrientation(LinearLayout.VERTICAL);
        authorText.addView(makeText(UpdateChecker.AUTHOR_NAME, 16f, C_TEXT, true));
        TextView authorSub = makeText("独立开发者 · 项目作者 · 抖音主页", 12f, C_SUB, false);
        setMargins(authorSub, 0, 3, 0, 0);
        authorText.addView(authorSub);
        LinearLayout.LayoutParams attlp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        attlp.leftMargin = dp(12);
        authorRow.addView(authorText, attlp);
        TextView authorOpen = makeText("主页 ›", 13f, C_PRIMARY, true);
        authorOpen.setPadding(dp(6), dp(8), 0, dp(8));
        authorRow.addView(authorOpen);
        authorRow.setClickable(true);
        authorRow.setBackground(pressBg(C_INPUT, 16));
        authorRow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openUrl(UpdateChecker.DOUYIN_URL); }
        });
        authorCard.addView(authorRow);
        addDivider(authorCard);
        authorCard.addView(makeLinkRow(R.drawable.ic_code, "GitHub 主页",
                "github.com/caihongmao-win11", UpdateChecker.AUTHOR_URL));
        addDivider(authorCard);
        authorCard.addView(makeLinkRow(R.drawable.ic_code, "项目仓库",
                "github.com/caihongmao-win11/dy-xuhuohua", UpdateChecker.REPO_URL));
        content.addView(authorCard);

        // 交流与赞赏
        content.addView(sectionTitle("交流与赞赏"));
        LinearLayout communityCard = makeCard();

        LinearLayout qqRow = makeRow();
        qqRow.setClickable(true);
        qqRow.setFocusable(true);
        qqRow.setBackground(pressBg(C_QQ_BG, 16));
        qqRow.setPadding(dp(4), dp(8), dp(4), dp(8));
        qqRow.addView(makeIconBadge(R.drawable.ic_group, C_QQ_BLUE, C_QQ_TINT, 40));
        LinearLayout qqText = new LinearLayout(activity);
        qqText.setOrientation(LinearLayout.VERTICAL);
        qqText.addView(makeText("QQ 交流群", 15f, C_TEXT, true));
        TextView qqSub = makeText("群号 " + UpdateChecker.QQ_GROUP + " · 点击直接跳转 QQ 加群", 12f, C_SUB, false);
        setMargins(qqSub, 0, 3, 0, 0);
        qqText.addView(qqSub);
        LinearLayout.LayoutParams qqtlp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        qqtlp.leftMargin = dp(11);
        qqRow.addView(qqText, qqtlp);
        TextView qqOpen = makeText("加入 ›", 13f, C_QQ_BLUE, true);
        qqOpen.setPadding(dp(6), dp(8), dp(2), dp(8));
        qqRow.addView(qqOpen);
        qqRow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openQqGroup(); }
        });
        communityCard.addView(qqRow);

        addDivider(communityCard);

        LinearLayout donateHead = makeRow();
        donateHead.addView(makeIconBadge(R.drawable.ic_heart, C_HEART_ICON, C_HEART_BG, 38));
        LinearLayout donateText = new LinearLayout(activity);
        donateText.setOrientation(LinearLayout.VERTICAL);
        donateText.addView(makeText("赞赏支持", 15f, C_TEXT, true));
        TextView donateSub = makeText("如果这个项目帮到了你，欢迎扫码请作者喝杯咖啡", 12f, C_SUB, false);
        donateSub.setLineSpacing(dp(2), 1f);
        setMargins(donateSub, 0, 3, 0, 0);
        donateText.addView(donateSub);
        LinearLayout.LayoutParams dhtlp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        dhtlp.leftMargin = dp(11);
        donateHead.addView(donateText, dhtlp);
        communityCard.addView(donateHead);

        FrameLayout qrFrame = new FrameLayout(activity);
        qrFrame.setBackground(gradient(0xFFFFFFFF, 0xFFFFFFFF, 20, 0xFFE7ECF3));
        qrFrame.setClickable(true);
        qrFrame.setFocusable(true);
        qrFrame.setPadding(dp(10), dp(10), dp(10), dp(10));
        qrFrame.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showDonateDialog(); }
        });
        LinearLayout.LayoutParams qrFrameLp = new LinearLayout.LayoutParams(dp(232), dp(232));
        qrFrameLp.topMargin = dp(14);
        qrFrameLp.gravity = Gravity.CENTER_HORIZONTAL;
        qrFrame.setLayoutParams(qrFrameLp);
        ImageView qrImage = new ImageView(activity);
        qrImage.setImageResource(R.drawable.donate_qr_code);
        qrImage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        qrFrame.addView(qrImage, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        communityCard.addView(qrFrame);

        TextView qrHint = makeText(UpdateChecker.AUTHOR_NAME + " 的赞赏码 · 点击放大", 12f, C_SUB, false);
        qrHint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams qrHintLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        qrHintLp.topMargin = dp(9);
        qrHint.setLayoutParams(qrHintLp);
        communityCard.addView(qrHint);

        TextView donateNote = makeText("赞赏完全自愿，不影响任何功能使用", 11f, C_HINT, false);
        donateNote.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dnlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dnlp.topMargin = dp(4);
        donateNote.setLayoutParams(dnlp);
        communityCard.addView(donateNote);
        content.addView(communityCard);

        TextView disclaimer = makeText("免责声明：本工具为个人学习与开源项目，与抖音、字节跳动及其关联公司无关；自动化操作第三方平台可能带来账号风控等风险，使用前请阅读仓库中的完整说明与免责声明。",
                10.5f, C_HINT, false);
        disclaimer.setLineSpacing(dp(2), 1f);
        disclaimer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = dp(18);
        dlp.leftMargin = dp(8);
        dlp.rightMargin = dp(8);
        disclaimer.setLayoutParams(dlp);
        content.addView(disclaimer);

        TextView footer = makeText("dy-xuhuohua · v" + currentVersion + " · GPL-3.0 License", 11f, C_HINT, false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.topMargin = dp(12);
        footer.setLayoutParams(flp);
        content.addView(footer);

        updateAccountState();
        refreshUi();
    }

    private void updateAccountState() {
        if (accountStatusTv == null) return;
        boolean logged = WebViewSetup.hasLoginCookie();
        accountStatusTv.setText(logged ? "已登录 · 可退出后更换其他账号" : "未登录 · 请登录抖音网页版");
        accountStatusTv.setTextColor(logged ? C_GREEN : C_SUB);
    }

    private void confirmLogout() {
        new AlertDialog.Builder(activity)
                .setTitle("退出登录")
                .setMessage("确定退出当前抖音账号吗？\n\n将清除本机登录 Cookie 与网页缓存，然后打开登录页，方便更换其他账号。")
                .setNegativeButton("取消", null)
                .setPositiveButton("退出登录", (dialog, which) -> performLogout())
                .show();
    }

    private void performLogout() {
        if (accountStatusTv != null) {
            accountStatusTv.setText("正在清除登录状态…");
            accountStatusTv.setTextColor(C_SUB);
        }
        WebViewSetup.clearAllLoginData(new Runnable() {
            @Override public void run() {
                updateAccountState();
                Toast.makeText(activity, "已退出登录，请重新登录", Toast.LENGTH_SHORT).show();
                if (listener != null) listener.onLogoutRequested();
                try {
                    activity.startActivity(new Intent(activity, DouyinWebActivity.class));
                } catch (Throwable t) {
                    Toast.makeText(activity, "无法打开登录页，请返回首页重试", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private LinearLayout makeStepRow(String num, String title, String desc) {
        LinearLayout row = makeRow();
        TextView badge = makeText(num, 12f, 0xFFFFFFFF, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(rounded(C_PRIMARY, 14));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(26), dp(26));
        row.addView(badge, blp);

        LinearLayout textCol = new LinearLayout(activity);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.addView(makeText(title, 14.5f, C_TEXT, true));
        TextView d = makeText(desc, 12f, C_SUB, false);
        d.setLineSpacing(dp(2), 1f);
        setMargins(d, 0, 3, 0, 0);
        textCol.addView(d);
        LinearLayout.LayoutParams tclp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tclp.leftMargin = dp(11);
        row.addView(textCol, tclp);
        return row;
    }

    private LinearLayout makeLinkRow(int iconRes, String title, String subtitle, final String url) {
        LinearLayout row = makeRow();
        row.setClickable(true);
        row.setFocusable(true);
        row.setBackground(pressBg(C_INPUT, 14));
        row.setPadding(0, dp(3), 0, dp(3));
        row.addView(makeIcon(iconRes, C_PRIMARY, 21));
        LinearLayout textCol = new LinearLayout(activity);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.addView(makeText(title, 14.5f, C_TEXT, false));
        TextView sub = makeText(subtitle, 11.5f, C_SUB, false);
        sub.setSingleLine(true);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        setMargins(sub, 0, 3, 0, 0);
        textCol.addView(sub);
        LinearLayout.LayoutParams tclp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tclp.leftMargin = dp(11);
        row.addView(textCol, tclp);
        row.addView(makeIcon(R.drawable.ic_chevron, C_HINT, 19));
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openUrl(url); }
        });
        return row;
    }

    private void openUrl(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Throwable t) {
            Toast.makeText(activity, "无法打开链接，请检查是否安装了浏览器", Toast.LENGTH_SHORT).show();
        }
    }

    /** 通过 QQ 群 universal-share 邀请链接打开群资料 / 加群页；打不开时复制群号并提示手动搜索。 */
    private void openQqGroup() {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(UpdateChecker.QQ_GROUP_URL));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Throwable t) {
            copyText("QQ群号", UpdateChecker.QQ_GROUP);
            new AlertDialog.Builder(activity)
                    .setTitle("无法打开 QQ 群链接")
                    .setMessage("已复制群号 " + UpdateChecker.QQ_GROUP
                            + "，请打开 QQ 搜索该群号加入交流群。")
                    .setPositiveButton("好", null)
                    .show();
        }
    }

    private void copyText(String label, String text) {
        try {
            ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(label, text));
        } catch (Throwable ignored) {}
    }

    /** 点击设置页赞赏码后弹出放大预览，方便用另一台手机扫码。 */
    private void showDonateDialog() {
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(22), dp(18), dp(22), dp(4));
        box.setBackgroundColor(C_LOG_BG);

        ImageView qrImage = new ImageView(activity);
        qrImage.setImageResource(R.drawable.donate_qr_code);
        qrImage.setAdjustViewBounds(true);
        qrImage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        box.addView(qrImage, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView tip = makeText("打开对应 App 扫一扫，赞赏完全自愿", 12f, C_SUB, false);
        tip.setGravity(Gravity.CENTER);
        setMargins(tip, 0, 10, 0, 0);
        box.addView(tip);

        new AlertDialog.Builder(activity)
                .setTitle(UpdateChecker.AUTHOR_NAME + " 的赞赏码")
                .setView(box)
                .setPositiveButton("关闭", null)
                .show();
    }

    private void setStatusPill(String text, int color, int bgColor) {
        if (statusPillTv == null) return;
        statusPillTv.setText(text);
        statusPillTv.setTextColor(color);
        statusPillTv.setBackground(rounded(bgColor, 12));
    }

    private String fmtLastCheck(long ms) {
        if (ms <= 0L) return "";
        return "上次检查 " + new SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(new Date(ms));
    }

    private void applyRelease(UpdateChecker.Release r) {
        String oldTag = latestTag;
        latestTag = safe(r.tagName);
        latestName = safe(r.name);
        latestBody = safe(r.body);
        latestUrl = safe(r.htmlUrl);
        latestPublished = safe(r.publishedAt);
        latestApkUrl = safe(r.apkUrl);
        latestApkName = safe(r.apkName);
        latestApkSize = r.apkSize;
        lastCheckTime = System.currentTimeMillis();
        if (!latestTag.equals(oldTag)) {
            downloadError = "";
            if (!downloadedTag.equals(latestTag)) {
                downloadedApk = null;
                downloadedTag = "";
            }
        }
        syncDownloadedApk();
    }

    private String formatBytes(long bytes) {
        if (bytes <= 0) return "0 B";
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.CHINA, "%.1f KB", bytes / 1024.0);
        return String.format(Locale.CHINA, "%.2f MB", bytes / 1048576.0);
    }

    private void notifyListener() {
        if (listener != null) listener.onUpdateStateChanged(hasUpdateAvailable(), getLatestTag());
    }

    private void refreshUi() {
        if (versionTv == null) return;
        versionTv.setText("当前版本 v" + currentVersion);

        boolean available = hasUpdateAvailable();
        boolean ready = available && hasReadyApk();

        if (checking) {
            if (checkBtnLabel != null) checkBtnLabel.setText("检查中…");
            if (checkBtn != null) {
                checkBtn.setEnabled(false);
                checkBtn.setAlpha(0.68f);
            }
        } else {
            if (checkBtnLabel != null) checkBtnLabel.setText("检查更新");
            if (checkBtn != null) {
                checkBtn.setEnabled(true);
                checkBtn.setAlpha(1f);
            }
        }

        if (downloading) setStatusPill("下载中 " + downloadPercent + "%", C_PRIMARY, C_PRIMARY_TINT);
        else if (ready) setStatusPill("待安装", C_GREEN, C_STATUS_GREEN_BG);
        else if (checking) setStatusPill("检查中…", C_PRIMARY, C_PRIMARY_TINT);
        else if (lastError.length() > 0) setStatusPill("检查失败", C_STATUS_ERR_TEXT, C_STATUS_ERR_BG);
        else if (latestTag.length() == 0) setStatusPill("尚未检查", C_SUB, C_PILL_BG);
        else if (available) setStatusPill("发现新版本", C_WARN, C_STATUS_WARN_BG);
        else setStatusPill("已是最新版本", C_GREEN, C_STATUS_GREEN_BG);

        if (latestTag.length() == 0) {
            latestVersionTv.setText("最新发行版 · 尚未检查");
            latestMetaTv.setText(lastError.length() > 0
                    ? "检查失败：" + lastError
                    : "点击「检查更新」获取 GitHub 上的最新版本与更新日志");
            changelogTv.setText("暂无更新日志");
        } else {
            String tagDisp = "v" + UpdateChecker.versionKey(latestTag);
            latestVersionTv.setText((available ? "发现新版本 " : "最新发行版 ") + tagDisp);
            StringBuilder meta = new StringBuilder();
            if (latestName.length() > 0 && !latestName.equalsIgnoreCase(latestTag)
                    && !latestName.equalsIgnoreCase(tagDisp)) {
                meta.append(latestName).append(" · ");
            }
            String date = UpdateChecker.formatPublished(latestPublished);
            if (date.length() > 0) meta.append(date).append(" 发布");
            else meta.append("来自 GitHub Releases");
            if (lastError.length() > 0) meta.append(" · 最近一次检查失败");
            latestMetaTv.setText(meta.toString());
            String notes = UpdateChecker.cleanReleaseNotes(latestBody);
            if (notes.length() > 0) changelogTv.setText(notes);
            else changelogTv.setText(safe(latestBody).trim().length() > 0
                    ? "本次更新以修复与优化为主" : "暂无更新日志");
        }

        lastCheckTv.setText(fmtLastCheck(lastCheckTime));

        if (downloadBtnLabel != null) {
            if (downloading) downloadBtnLabel.setText("下载中 " + downloadPercent + "%");
            else if (ready) downloadBtnLabel.setText("安装更新");
            else downloadBtnLabel.setText(available ? "立即更新" : "打开发行页");
        }
        if (downloadBtn != null) {
            downloadBtn.setEnabled(!downloading);
            downloadBtn.setAlpha(downloading ? 0.68f : 1f);
        }
        if (downloadStatusBox != null) {
            if (downloading) {
                downloadStatusBox.setVisibility(View.VISIBLE);
                downloadProgressBar.setVisibility(View.VISIBLE);
                boolean unknownTotal = downloadTotal <= 0;
                downloadProgressBar.setIndeterminate(unknownTotal);
                if (!unknownTotal) downloadProgressBar.setProgress(downloadPercent);
                String detail = downloadBytes > 0
                        ? (downloadTotal > 0
                        ? formatBytes(downloadBytes) + " / " + formatBytes(downloadTotal)
                        : formatBytes(downloadBytes))
                        : "";
                downloadStatusTv.setText("正在应用内下载更新包… " + downloadPercent + "%"
                        + (detail.length() > 0 ? "（" + detail + "）" : ""));
                downloadStatusTv.setTextColor(C_SUB);
            } else if (downloadError.length() > 0) {
                downloadStatusBox.setVisibility(View.VISIBLE);
                downloadProgressBar.setVisibility(View.GONE);
                downloadStatusTv.setText("下载失败：" + downloadError);
                downloadStatusTv.setTextColor(C_STATUS_ERR_TEXT);
            } else if (ready) {
                downloadStatusBox.setVisibility(View.VISIBLE);
                downloadProgressBar.setVisibility(View.VISIBLE);
                downloadProgressBar.setIndeterminate(false);
                downloadProgressBar.setProgress(100);
                downloadStatusTv.setText("安装包已下载完成，点击「安装更新」即可安装");
                downloadStatusTv.setTextColor(C_GREEN);
            } else {
                downloadStatusBox.setVisibility(View.GONE);
            }
        }
        notifyListener();
    }

    private void handleUpdateButtonClick() {
        if (downloading) return;
        if (hasReadyApk()) {
            installDownloadedApk();
            return;
        }
        if (hasUpdateAvailable()) {
            startInAppUpdate();
            return;
        }
        openUrl(latestUrl.length() > 0 ? latestUrl : UpdateChecker.RELEASES_URL);
    }

    private void startInAppUpdate() {
        final String tag = latestTag;
        String url = latestApkUrl;
        if (url == null || url.length() == 0) url = UpdateChecker.apkDownloadUrl(tag);
        if (tag.length() == 0 || url == null || url.length() == 0) {
            Toast.makeText(activity, "未获取到安装包下载地址，请重新检查更新", Toast.LENGTH_SHORT).show();
            return;
        }
        final String fUrl = url;
        final String fTag = tag;
        final long fExpectedSize = latestApkSize;
        final File target = UpdateInstaller.apkFile(activity, fTag);

        // 已经下载过且大小一致，直接进入安装。
        if (target.exists() && target.isFile() && target.length() > 0
                && (fExpectedSize <= 0 || target.length() == fExpectedSize)) {
            downloadedApk = target;
            downloadedTag = fTag;
            downloadError = "";
            refreshUi();
            installDownloadedApk();
            return;
        }

        downloading = true;
        downloadPercent = 0;
        downloadBytes = 0L;
        downloadTotal = fExpectedSize;
        downloadError = "";
        downloadedApk = null;
        downloadedTag = "";
        refreshUi();
        TaskNotifier.notifyProgress(activity, "正在下载更新 " + UpdateChecker.normalizedTag(fTag),
                "正在连接 GitHub…", 0, true);

        downloader.start(activity, fUrl, fExpectedSize, target, new UpdateDownloader.Listener() {
            @Override public void onProgress(final int percent, final long downloaded, final long total) {
                ui.post(new Runnable() {
                    @Override public void run() {
                        if (!downloading) return;
                        downloadBytes = downloaded;
                        if (total > 0) downloadTotal = total;
                        if (percent >= 0) downloadPercent = percent;
                        refreshUi();
                        String detail = "已下载 " + formatBytes(downloaded)
                                + (total > 0 ? " / " + formatBytes(total) : "");
                        TaskNotifier.notifyProgress(activity, "正在下载更新 " + UpdateChecker.normalizedTag(fTag),
                                detail, percent >= 0 ? percent : 0, percent < 0);
                    }
                });
            }

            @Override public void onSuccess(final File apk) {
                ui.post(new Runnable() {
                    @Override public void run() {
                        downloading = false;
                        downloadedApk = apk;
                        downloadedTag = fTag;
                        downloadPercent = 100;
                        downloadBytes = apk.length();
                        downloadTotal = apk.length();
                        downloadError = "";
                        refreshUi();
                        Toast.makeText(activity, "更新包下载完成，正在打开安装器…", Toast.LENGTH_SHORT).show();
                        installDownloadedApk();
                    }
                });
            }

            @Override public void onError(final String message) {
                ui.post(new Runnable() {
                    @Override public void run() {
                        downloading = false;
                        downloadError = message == null || message.length() == 0 ? "网络连接失败" : message;
                        refreshUi();
                        TaskNotifier.notifyResult(activity, false, "更新下载失败", downloadError);
                        if (!activity.isFinishing()) {
                            new AlertDialog.Builder(activity)
                                    .setTitle("下载更新失败")
                                    .setMessage("无法在应用内下载更新包：\n\n" + downloadError
                                            + "\n\n请检查网络连接后点击「立即更新」重试。")
                                    .setPositiveButton("好", null)
                                    .show();
                        }
                    }
                });
            }
        });
    }

    private void installDownloadedApk() {
        if (downloadedApk == null || !downloadedApk.exists() || downloadedApk.length() <= 0) {
            Toast.makeText(activity, "安装包尚未下载完成，请稍候", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!UpdateInstaller.canInstall(activity)) {
            pendingInstall = true;
            new AlertDialog.Builder(activity)
                    .setTitle("需要允许安装未知应用")
                    .setMessage("为了在软件内完成更新，请允许「续火花助手」安装未知应用。\n\n授权后返回本应用会自动继续安装。")
                    .setPositiveButton("去设置", (dialog, which) -> {
                        try {
                            UpdateInstaller.openUnknownSourcesSettings(activity);
                        } catch (Throwable t) {
                            Toast.makeText(activity, "无法打开系统设置，请手动在应用信息中授权", Toast.LENGTH_LONG).show();
                            pendingInstall = false;
                        }
                    })
                    .setNegativeButton("取消", (dialog, which) -> pendingInstall = false)
                    .show();
            return;
        }
        pendingInstall = false;
        try {
            activity.startActivity(UpdateInstaller.installIntent(activity, downloadedApk));
        } catch (Throwable t) {
            Toast.makeText(activity, "无法打开系统安装器：" + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void checkForUpdates(final boolean manual) {
        if (checking) {
            if (manual) Toast.makeText(activity, "正在检查更新，请稍候…", Toast.LENGTH_SHORT).show();
            return;
        }
        checking = true;
        lastError = "";
        refreshUi();

        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    final UpdateChecker.Release release = UpdateChecker.fetchLatest(activity);
                    UpdateChecker.cacheRelease(activity, release);
                    ui.post(new Runnable() {
                        @Override public void run() {
                            checking = false;
                            applyRelease(release);
                            refreshUi();
                            boolean available = hasUpdateAvailable();
                            if (manual) {
                                Toast.makeText(activity,
                                        available ? "发现新版本 v" + UpdateChecker.versionKey(latestTag)
                                                : "当前已是最新版本 v" + currentVersion,
                                        Toast.LENGTH_SHORT).show();
                            } else if (available) {
                                Toast.makeText(activity,
                                        "发现新版本 v" + UpdateChecker.versionKey(latestTag) + "，可在设置中查看更新日志",
                                        Toast.LENGTH_LONG).show();
                            }
                        }
                    });
                } catch (final Throwable t) {
                    final String msg = t.getMessage() == null || t.getMessage().length() == 0
                            ? "网络连接失败" : t.getMessage();
                    ui.post(new Runnable() {
                        @Override public void run() {
                            checking = false;
                            lastError = msg;
                            refreshUi();
                            if (manual) {
                                new AlertDialog.Builder(activity)
                                        .setTitle("检查更新失败")
                                        .setMessage("无法获取 GitHub 上的最新版本：\n\n" + msg
                                                + "\n\n请检查网络连接后重试。")
                                        .setPositiveButton("好", null)
                                        .show();
                            }
                        }
                    });
                }
            }
        }, "spark-update-check").start();
    }
}