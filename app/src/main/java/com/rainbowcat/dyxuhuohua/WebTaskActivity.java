package com.rainbowcat.dyxuhuohua;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

/**
 * 自动续火花任务页：显示在锁屏之上，加载抖音网页版聊天页并注入本地自动化脚本。
 */
public class WebTaskActivity extends Activity {

    private static final String TAG = "DyXuhuohuaTask";
    public static volatile boolean sRunning = false;

    private static int COLOR_BG = 0xFFF5F6F8;
    private static int COLOR_CARD = 0xFFFFFFFF;
    private static int COLOR_TEXT = 0xFF111111;
    private static int COLOR_SUB = 0xFF7A808A;
    private static int COLOR_BLUE = 0xFF3482FF;
    private static int COLOR_BLUE_BG = 0xFFEAF2FF;
    private static int COLOR_GREEN = 0xFF16A34A;
    private static int COLOR_GREEN_BG = 0xFFE8F7EE;
    private static int COLOR_RED = 0xFFDC2626;
    private static int COLOR_RED_BG = 0xFFFDECEC;
    private static int COLOR_CONTROL_BG = 0xFFF2F3F5;

    private static final long TASK_TIMEOUT_MS = 900000L;
    private static final long PAGE_SETTLE_MS = 2500L; // v1.7：页面加载后等待渲染的时间减半，脚本内部仍有 waitFor 就绪检测

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ArrayList<String> uiLogs = new ArrayList<String>();
    private WebView webView;
    private FrameLayout webCard;
    private LinearLayout loadingOverlay;
    private ProgressBar loadingSpinner;
    private TextView loadingText;
    private TextView statusPill;
    private TextView statusTitle;
    private TextView logTv;
    private ScrollView logScroll;

    private SharedPreferences sp;
    private String message = "";
    private String apiKey = "";
    private String apiUrl = "";
    private String apiModel = "";
    private String sparkJs = "";
    private int friendGapMs = 900;

    private volatile boolean finished = false;
    private boolean pageLoaded = false;
    private boolean messageReady = false;
    private boolean scriptInjected = false;
    private long startElapsed = 0L;
    private int lastProgressPercent = -1;
    private String lastProgressText = "";

    private final Runnable timeoutRunnable = new Runnable() {
        @Override public void run() {
            if (finished) return;
            finishTask(false, "任务超时：页面可能未加载完成或界面已更新，请查看运行日志");
        }
    };

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable rounded(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        UiTheme.applyActivityTheme(this);
        super.onCreate(savedInstanceState);
        bindThemeColors();
        sRunning = true;
        startElapsed = SystemClock.uptimeMillis();
        TaskLog.attach(getApplicationContext());
        applyLockScreenFlags();

        sp = getSharedPreferences(AlarmScheduler.PREFS, MODE_PRIVATE);
        apiKey = sp.getString(AlarmScheduler.KEY_API_KEY, "").trim();
        apiUrl = sp.getString(AlarmScheduler.KEY_API_URL, AlarmScheduler.DEFAULT_API_URL);
        apiModel = sp.getString(AlarmScheduler.KEY_API_MODEL, AlarmScheduler.DEFAULT_API_MODEL);
        friendGapMs = sp.getInt(AlarmScheduler.KEY_SEND_GAP, 900);
        if (friendGapMs < 300) friendGapMs = 300;
        if (friendGapMs > 5000) friendGapMs = 5000;

        try {
            sparkJs = readAsset("spark_web.js");
        } catch (Throwable t) {
            Log.e(TAG, "read spark_web.js", t);
        }

        buildUi();
        handler.postDelayed(timeoutRunnable, TASK_TIMEOUT_MS);

        if (!WebViewSetup.hasLoginCookie()) {
            finishTask(false, "未登录抖音网页版：请先在 App 内用手机号验证码登录");
            return;
        }
        if (sparkJs == null || sparkJs.length() == 0) {
            finishTask(false, "缺少自动化脚本，请重新安装应用");
            return;
        }

        TaskLog.append(this, "任务开始：自动识别火花好友（仅一对一好友，群聊自动跳过）");
        setStatus("正在准备…", COLOR_BLUE, COLOR_BLUE_BG);
        showLoading(true, "正在准备文案并打开聊天页…");
        TaskNotifier.notifyProgress(this, "正在续火花", "准备文案并打开聊天页…", 5, true);

        prepareMessageAsync();
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                if (!finished) loadChatPage();
            }
        }, 120L);
    }

    private void bindThemeColors() {
        UiTheme.Palette p = UiTheme.palette(this);
        COLOR_BG = p.bg;
        COLOR_CARD = p.card;
        COLOR_TEXT = p.text;
        COLOR_SUB = p.sub;
        COLOR_BLUE = p.primary;
        COLOR_BLUE_BG = p.primaryTint;
        COLOR_GREEN = p.green;
        COLOR_GREEN_BG = p.statusGreenBg;
        COLOR_RED = p.statusErrText;
        COLOR_RED_BG = p.statusErrBg;
        COLOR_CONTROL_BG = p.input;
    }

    private void applyLockScreenFlags() {
        try {
            Window w = getWindow();
            if (Build.VERSION.SDK_INT >= 27) {
                setShowWhenLocked(true);
                setTurnScreenOn(true);
            } else {
                w.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                        | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
            }
            w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            UiTheme.applySystemBarIcons(this, UiTheme.isDark(this));
            w.setStatusBarColor(COLOR_BG);
            w.setNavigationBarColor(COLOR_CARD);
        } catch (Throwable ignored) {}
    }

    private TextView makeText(String text, float sizeSp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(sizeSp);
        tv.setTextColor(color);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COLOR_BG);

        // 顶栏
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(COLOR_CARD);
        bar.setPadding(dp(14), dp(8), dp(16), dp(8));
        bar.setElevation(dp(1));

        TextView closeBtn = makeText("×", 22, COLOR_TEXT, false);
        closeBtn.setGravity(Gravity.CENTER);
        closeBtn.setBackground(rounded(COLOR_CONTROL_BG, 20));
        closeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finishTask(false, "任务已手动取消"); }
        });
        bar.addView(closeBtn, new LinearLayout.LayoutParams(dp(40), dp(40)));

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleLp.leftMargin = dp(10);
        statusTitle = makeText("正在续火花", 17, COLOR_TEXT, true);
        statusTitle.setSingleLine(true);
        TextView sub = makeText("自动翻页识别火花好友 · 跳过群聊", 11, COLOR_SUB, false);
        sub.setSingleLine(true);
        titleCol.addView(statusTitle);
        titleCol.addView(sub);
        bar.addView(titleCol, titleLp);

        statusPill = makeText("进行中", 13, COLOR_BLUE, true);
        statusPill.setGravity(Gravity.CENTER);
        statusPill.setBackground(rounded(COLOR_BLUE_BG, 18));
        statusPill.setPadding(dp(14), dp(7), dp(14), dp(7));
        bar.addView(statusPill);

        root.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 内容区（竖屏手机样式）
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(14), dp(12), dp(14), dp(12));

        TextView previewLabel = makeText("实时页面 · 自动向下翻页识别好友火花（跳过群聊）", 11, COLOR_SUB, false);
        previewLabel.setSingleLine(true);
        previewLabel.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams previewLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        previewLp.leftMargin = dp(4);
        previewLp.bottomMargin = dp(8);
        content.addView(previewLabel, previewLp);

        int screenW = getResources().getDisplayMetrics().widthPixels;
        int cardW = Math.max(dp(240), screenW - dp(28));
        int cardH = Math.max(dp(150), Math.round(cardW * 480f / 1067f));
        float webScale = cardW / (float) dp(1067);

        webCard = new FrameLayout(this);
        webCard.setBackground(rounded(COLOR_CARD, 20));
        webCard.setClipToOutline(true);
        webCard.setClipChildren(true);
        webCard.setElevation(dp(1));

        webView = new WebView(this);
        WebViewSetup.configure(webView);
        webView.setBackgroundColor(Color.WHITE);
        webView.addJavascriptInterface(new SparkBridge(), "SparkBridge");
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                try {
                    WebResourceResponse doc = WebViewSetup.interceptMainDocument(request);
                    if (doc != null) return doc;
                } catch (Throwable ignored) {}
                try {
                    WebResourceResponse stub = WebViewSetup.interceptAppLog(request);
                    if (stub != null) return stub;
                } catch (Throwable ignored) {}
                return super.shouldInterceptRequest(view, request);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request == null ? null : request.getUrl();
                if (uri == null) return false;
                String host = uri.getHost();
                if (host != null && (host.endsWith("douyin.com") || host.endsWith("bytedance.com"))) {
                    return false;
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (finished || pageLoaded) return;
                if (url != null && url.contains("douyin.com")) {
                    TaskLog.append(WebTaskActivity.this, "聊天页已加载，等待页面渲染…");
                    handler.postDelayed(new Runnable() {
                        @Override public void run() {
                            if (finished) return;
                            pageLoaded = true;
                            updateTaskProgress(15, "聊天页已加载，等待页面渲染…");
                            maybeInjectScript();
                        }
                    }, PAGE_SETTLE_MS);
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (finished) return;
                if (request != null && request.isForMainFrame()) {
                    String desc = error == null ? "网络错误" : String.valueOf(error.getDescription());
                    finishTask(false, "页面加载失败：" + desc);
                }
            }
        });

        // 关键：竖屏 Activity 内的 WebView 仍按 1067×480dp 的桌面视口布局，
        // 再等比缩小成卡片里的实时预览，保留与横屏时完全一致的抖音桌面聊天页
        // DOM 结构、列表滚动容器和会话选择器。
        webCard.addView(webView, new FrameLayout.LayoutParams(dp(1067), dp(480)));
        webView.setPivotX(0f);
        webView.setPivotY(0f);
        webView.setScaleX(webScale);
        webView.setScaleY(webScale);
        webView.setTranslationX(0f);
        webView.setTranslationY(0f);

        loadingOverlay = new LinearLayout(this);
        loadingOverlay.setOrientation(LinearLayout.VERTICAL);
        loadingOverlay.setGravity(Gravity.CENTER);
        loadingOverlay.setBackgroundColor(UiTheme.isDark(this) ? 0xE61A1F28 : 0xF7FFFFFF);
        loadingSpinner = new ProgressBar(this);
        loadingOverlay.addView(loadingSpinner, new LinearLayout.LayoutParams(dp(34), dp(34)));
        loadingText = makeText("正在打开聊天页…", 13, COLOR_SUB, false);
        loadingText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ltp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ltp.topMargin = dp(10);
        loadingOverlay.addView(loadingText, ltp);
        webCard.addView(loadingOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        content.addView(webCard, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, cardH));

        // 底部实时运行日志卡片
        LinearLayout logCard = new LinearLayout(this);
        logCard.setOrientation(LinearLayout.VERTICAL);
        logCard.setBackground(rounded(COLOR_CARD, 20));
        logCard.setPadding(dp(16), dp(14), dp(16), dp(12));
        logCard.setElevation(dp(1));

        LinearLayout logHeader = new LinearLayout(this);
        logHeader.setOrientation(LinearLayout.HORIZONTAL);
        logHeader.setGravity(Gravity.CENTER_VERTICAL);
        View logBar = new View(this);
        logBar.setBackground(rounded(COLOR_BLUE, 2));
        logHeader.addView(logBar, new LinearLayout.LayoutParams(dp(4), dp(14)));
        TextView logTitle = makeText("运行日志", 13, COLOR_TEXT, true);
        LinearLayout.LayoutParams logTitleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        logTitleLp.leftMargin = dp(8);
        logHeader.addView(logTitle, logTitleLp);
        TextView logHint = makeText("实时更新", 11, COLOR_SUB, false);
        logHint.setGravity(Gravity.RIGHT);
        logHeader.addView(logHint, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        logCard.addView(logHeader);

        logScroll = new ScrollView(this);
        logScroll.setFillViewport(true);
        logScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        logTv = makeText("正在启动任务…", 12, COLOR_SUB, false);
        logTv.setLineSpacing(dp(4), 1f);
        logScroll.addView(logTv, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams logScrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        logScrollLp.topMargin = dp(8);
        logCard.addView(logScroll, logScrollLp);

        LinearLayout.LayoutParams logCardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        logCardLp.topMargin = dp(14);
        content.addView(logCard, logCardLp);

        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    private byte[] readAssetBytes(String name) throws Exception {
        InputStream in = getAssets().open(name);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toByteArray();
        } finally {
            try { in.close(); } catch (Throwable ignored) {}
        }
    }

    private String readAsset(String name) throws Exception {
        return new String(readAssetBytes(name), StandardCharsets.UTF_8);
    }

    private void setStatus(String text, int textColor, int bgColor) {
        if (statusPill == null) return;
        statusPill.setText(text);
        statusPill.setTextColor(textColor);
        statusPill.setBackground(rounded(bgColor, 18));
    }

    private void showLoading(boolean show, String text) {
        if (loadingOverlay == null) return;
        loadingOverlay.setVisibility(show ? View.VISIBLE : View.GONE);
        if (loadingText != null && text != null) loadingText.setText(text);
    }

    private void updateLogLine(String msg) {
        if (msg == null) return;
        String time = new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date());
        uiLogs.add(time + " " + msg);
        while (uiLogs.size() > 40) uiLogs.remove(0);
        if (logTv != null) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < uiLogs.size(); i++) {
                if (i > 0) sb.append("\n");
                sb.append(uiLogs.get(i));
            }
            logTv.setText(sb.toString());
        }
        if (logScroll != null) {
            logScroll.post(new Runnable() {
                @Override public void run() {
                    try { logScroll.fullScroll(View.FOCUS_DOWN); } catch (Throwable ignored) {}
                }
            });
        }
    }

    private void prepareMessageAsync() {
        final String rawMessages = sp.getString(AlarmScheduler.KEY_MESSAGES, AlarmScheduler.DEFAULT_MESSAGES);
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                String result = "";
                if (apiKey.length() > 0) {
                    try {
                        String generated = AiMessageGenerator.generate("好友", apiKey, apiUrl, apiModel);
                        if (generated != null && generated.trim().length() > 0) {
                            result = generated.trim();
                            TaskLog.append(WebTaskActivity.this, "AI 文案生成成功：" + result);
                        }
                    } catch (Throwable e) {
                        TaskLog.append(WebTaskActivity.this,
                                "AI 文案生成失败，回退本地文案：" + AiMessageGenerator.describeError(e));
                    }
                }
                if (result.length() == 0) {
                    result = pickLocalMessage(rawMessages);
                }
                final String picked = result;
                handler.post(new Runnable() {
                    @Override public void run() {
                        if (finished) return;
                        message = picked;
                        messageReady = true;
                        TaskLog.append(WebTaskActivity.this, "准备发送：" + message);
                        maybeInjectScript();
                    }
                });
            }
        }, "spark-msg");
        t.start();
    }

    private String pickLocalMessage(String raw) {
        ArrayList<String> list = new ArrayList<String>();
        if (raw != null) {
            for (String line : raw.split("\\r?\\n")) {
                String s = line.trim();
                if (s.length() > 0) list.add(s);
            }
        }
        if (list.isEmpty()) {
            for (String line : AlarmScheduler.DEFAULT_MESSAGES.split("\\r?\\n")) {
                String s = line.trim();
                if (s.length() > 0) list.add(s);
            }
        }
        if (list.isEmpty()) return "今天也来续个火花🔥";
        return list.get(new Random().nextInt(list.size()));
    }

    private void loadChatPage() {
        if (finished || webView == null) return;
        showLoading(true, "正在打开抖音聊天页…");
        try {
            webView.loadUrl(WebViewSetup.CHAT_URL);
            TaskLog.append(this, "加载抖音聊天页…");
        } catch (Throwable t) {
            finishTask(false, "打开聊天页失败：" + t.getMessage());
        }
    }

    private void maybeInjectScript() {
        if (finished || scriptInjected || !pageLoaded || !messageReady) return;
        scriptInjected = true;
        showLoading(true, "正在自动识别火花好友并发送…");
        setStatus("正在识别…", COLOR_BLUE, COLOR_BLUE_BG);
        updateTaskProgress(20, "正在识别火花好友…");
        try {
            JSONObject cfg = new JSONObject();
            cfg.put("message", message);
            cfg.put("maxFriends", 100);
            // v1.7：好友数量完全由自动识别决定，不再传 expectedFriends；只传好友间隔毫秒数
            cfg.put("friendGapMs", friendGapMs);
            String code = "window.__SPARK_TASK__=" + cfg.toString() + ";\n" + sparkJs;
            webView.evaluateJavascript(code, null);
            TaskLog.append(this, "已注入自动识别与发送脚本（仅识别一对一好友，群聊自动跳过；自动统计人数，好友间隔 " + friendGapMs + " 毫秒）");
        } catch (Throwable t) {
            finishTask(false, "注入脚本失败：" + t.getMessage());
        }
    }

    private void updateTaskProgress(int percent, String msg) {
        if (finished) return;
        int p = Math.max(0, Math.min(99, percent));
        String text = msg == null ? "" : msg;
        if (p == lastProgressPercent && text.equals(lastProgressText)) return;
        lastProgressPercent = p;
        lastProgressText = text;
        if (statusPill != null && p >= 20) {
            setStatus(p + "%", COLOR_BLUE, COLOR_BLUE_BG);
        }
        TaskNotifier.notifyProgress(this, "正在续火花",
                text.length() == 0 ? "处理中…" : text, p, false);
    }

    private void finishTask(boolean success, String msg) {
        if (finished) return;
        finished = true;
        sRunning = false;
        handler.removeCallbacksAndMessages(null);
        if (webView != null) {
            try { webView.stopLoading(); } catch (Throwable ignored) {}
        }
        String safeMsg = msg == null || msg.length() == 0
                ? (success ? "消息已发送" : "任务失败") : msg;
        try {
            String time = new SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(new Date());
            sp.edit()
                    .putString(AlarmScheduler.KEY_LAST_RESULT, success ? "成功 · " + safeMsg : "失败 · " + safeMsg)
                    .putString(AlarmScheduler.KEY_LAST_TIME, time)
                    .apply();
        } catch (Throwable ignored) {}
        TaskLog.append(this, (success ? "任务成功：" : "任务失败：") + safeMsg);
        updateLogLine((success ? "✓ " : "✕ ") + safeMsg);
        setStatus(success ? "已完成" : "失败", success ? COLOR_GREEN : COLOR_RED,
                success ? COLOR_GREEN_BG : COLOR_RED_BG);
        if (statusTitle != null) statusTitle.setText(success ? "续火花完成" : "续火花失败");
        showLoading(true, success ? "✓ " + safeMsg : "✕ " + safeMsg);
        loadingSpinner.setVisibility(View.GONE);
        if (loadingText != null) {
            loadingText.setTextColor(success ? COLOR_GREEN : COLOR_RED);
        }
        TaskNotifier.notifyResult(this, success, success ? "续火花成功" : "续火花失败", safeMsg);
        try { AlarmScheduler.scheduleNextAfterTask(this); } catch (Throwable ignored) {}
        long delay = success ? 1200L : 2400L;
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                if (!isFinishing()) finish();
            }
        }, delay);
    }

    @Override
    public void onBackPressed() {
        if (!finished) {
            finishTask(false, "任务已手动取消");
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (!finished) {
            sRunning = false;
            TaskLog.append(this, "任务页被关闭，任务中断");
            TaskNotifier.cancelProgress(this);
            try { AlarmScheduler.scheduleNextAfterTask(this); } catch (Throwable ignored) {}
            TaskNotifier.notifyResult(this, false, "续火花任务已中断", "任务页被关闭，本次任务未完成");
        }
        if (webView != null) {
            try {
                webView.removeJavascriptInterface("SparkBridge");
                webView.loadUrl("about:blank");
                webView.stopLoading();
                webView.destroy();
            } catch (Throwable ignored) {}
            webView = null;
        }
    }

    private class SparkBridge {
        @JavascriptInterface
        public void onLog(final String msg) {
            if (msg == null) return;
            Log.d(TAG, msg);
            TaskLog.append(WebTaskActivity.this, msg);
            handler.post(new Runnable() {
                @Override public void run() {
                    if (!finished) updateLogLine(msg);
                }
            });
        }

        @JavascriptInterface
        public void onProgress(final int percent, final String message) {
            handler.post(new Runnable() {
                @Override public void run() {
                    if (!finished) updateTaskProgress(percent, message);
                }
            });
        }

        @JavascriptInterface
        public void onFriends(final String json) {
            try {
                FriendStore.applyUpdate(getApplicationContext(), json);
            } catch (Throwable ignored) {}
        }

        @JavascriptInterface
        public void onDone(final String status, final String message) {
            final String st = status == null ? "" : status;
            final String msg = message == null ? "" : message;
            handler.post(new Runnable() {
                @Override public void run() {
                    if (finished) return;
                    if ("success".equalsIgnoreCase(st) || "ok".equalsIgnoreCase(st)) {
                        finishTask(true, msg.length() == 0 ? "消息已发送" : msg);
                    } else if ("login_required".equalsIgnoreCase(st) || "need_login".equalsIgnoreCase(st)) {
                        finishTask(false, "登录已失效：请重新用手机号验证码登录抖音网页版");
                    } else {
                        finishTask(false, msg.length() == 0 ? "发送失败" : msg);
                    }
                }
            });
        }
    }
}
