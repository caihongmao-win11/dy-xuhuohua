package com.rainbowcat.dyxuhuohua;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.method.DigitsKeyListener;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 抖音手机号验证码登录页（MIUIX / HyperOS 风格）。
 *
 * 不再使用二维码 / 自建 passport 请求：原生界面收集手机号与短信验证码，
 * 背后全屏 WebView 真实加载抖音官方 https://www.douyin.com/chat 登录弹窗
 * （只拦截拖慢加载的 applog 统计脚本）。原生 Java 通过 sms_login.js 操作官方
 * 弹窗里的「验证码登录」标签、手机号输入框、获取验证码、验证码输入框和登录按钮，
 * 官方页面自行完成 challenge / 风控校验 / send_code / login 并写入 sessionid Cookie。
 */
public class DouyinWebActivity extends Activity {

    private static final String TAG = "DyXuhuohuaSms";

    private static int COLOR_BG = 0xFFF5F6F8;
    private static int COLOR_CARD = 0xFFFFFFFF;
    private static int COLOR_TEXT = 0xFF111111;
    private static int COLOR_SUBTEXT = 0xFF7A808A;
    private static int COLOR_HINT = 0xFF9AA0A8;
    private static int COLOR_BLUE = 0xFF3482FF;
    private static int COLOR_BLUE_BG = 0xFFEAF2FF;
    private static int COLOR_ORANGE = 0xFFD97706;
    private static int COLOR_GREEN = 0xFF16A34A;
    private static int COLOR_DIVIDER = 0xFFEEF0F3;
    private static int COLOR_INPUT_BG = 0xFFF7F8FA;
    private static int COLOR_INPUT_STROKE = 0xFFE5E7EB;

    private static final String URL_CHAT = WebViewSetup.CHAT_URL;
    private static final String URL_HOME = "https://www.douyin.com/";

    private static final long CHAT_TIMEOUT_MS = 15000L;
    private static final long HOME_TIMEOUT_MS = 14000L;
    private static final long STATE_POLL_MS = 420L;
    private static final long COUNTDOWN_MS = 60000L;
    private static final long SEND_TIMEOUT_MS = 12000L;
    private static final long LOGIN_TIMEOUT_MS = 22000L;

    private static final int ST_LOADING = 0;
    private static final int ST_READY = 1;
    private static final int ST_SENDING = 2;
    private static final int ST_READY_SENT = 3;
    private static final int ST_LOGGING = 4;
    private static final int ST_SUCCESS = 5;
    private static final int ST_LOGGED_IN = 6;
    private static final int ST_ERROR = 7;
    private static final int ST_VERIFY = 8;

    private WebView hiddenWebView;
    private FrameLayout webWrapper;
    private LinearLayout verifyBar;
    private LinearLayout contentRoot;
    private boolean showingWebVerify = false;
    private String controllerJs = "";
    private EditText phoneEt;
    private EditText codeEt;
    private Button sendCodeBtn;
    private Button loginBtn;
    private ProgressBar statusSpinner;
    private TextView statusTv;
    private TextView detailTv;
    private View statusDot;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean destroyed = false;
    private boolean finishing = false;
    private boolean firstClearDone = false;
    private boolean triedHome = false;
    private boolean pageReady = false;
    private boolean codeSent = false;
    private String sentPhone = "";
    private long countdownUntil = 0L;
    private long actionStartedAt = 0L;
    private long lastControllerInjectAt = 0L;
    private long lastSmsTabClickAt = 0L;
    private long loadStartedAt = 0L;
    private String lastError = "";
    private String baselineError = "";
    private String lastUrl = "";
    private String lastReady = "";
    private String lastLines = "";
    private int flowState = ST_LOADING;

    private final Runnable statePoll = new Runnable() {
        @Override public void run() {
            if (destroyed || finishing || hiddenWebView == null) return;
            if (!isPollingState(flowState)) return;
            try {
                hiddenWebView.evaluateJavascript(
                        "(window.__SK__ && typeof window.__SK__.state === 'function') "
                                + "? JSON.stringify(window.__SK__.state()) : ''",
                        new ValueCallback<String>() {
                            @Override public void onReceiveValue(String value) {
                                if (destroyed || finishing) return;
                                JSONObject st = parseEvalResult(value);
                                if (st == null) {
                                    long now = SystemClock.uptimeMillis();
                                    if (now - lastControllerInjectAt > 1200L) {
                                        lastControllerInjectAt = now;
                                        injectController();
                                    }
                                } else {
                                    handleState(st);
                                }
                                scheduleNextPoll();
                            }
                        });
            } catch (Throwable t) {
                Log.w(TAG, "state poll", t);
                scheduleNextPoll();
            }
        }
    };

    private final Runnable pageTimeout = new Runnable() {
        @Override public void run() {
            if (destroyed || finishing || flowState != ST_LOADING) return;
            if (!triedHome) {
                Log.i(TAG, "chat page not ready before timeout, fallback to homepage");
                triedHome = true;
                lastSmsTabClickAt = 0L;
                detailTv.setText("正在切换备用方式加载登录页…");
                loadOfficialUrl(URL_HOME, HOME_TIMEOUT_MS);
                return;
            }
            showPageError("加载抖音官方登录页超时，请检查网络后重试\n" + diagnostic());
        }
    };

    private final Runnable cookiePoll = new Runnable() {
        @Override public void run() {
            if (destroyed || finishing) return;
            if (flowState == ST_LOGGED_IN || flowState == ST_ERROR) return;
            if (WebViewSetup.hasLoginCookie()) {
                finishSuccess();
                return;
            }
            handler.postDelayed(this, 500L);
        }
    };

    private final Runnable sendTimeout = new Runnable() {
        @Override public void run() {
            if (destroyed || finishing || flowState != ST_SENDING) return;
            onSendResultUnknown();
        }
    };

    private final Runnable loginTimeout = new Runnable() {
        @Override public void run() {
            if (destroyed || finishing || flowState != ST_LOGGING) return;
            if (WebViewSetup.hasLoginCookie()) {
                finishSuccess();
                return;
            }
            onLoginFailed("登录超时：请检查验证码是否正确或网络后重试");
        }
    };

    private final Runnable countdownRunnable = new Runnable() {
        @Override public void run() {
            if (destroyed || finishing) return;
            if (flowState == ST_LOGGED_IN || flowState == ST_SUCCESS) return;
            long remain = countdownUntil - SystemClock.uptimeMillis();
            if (flowState == ST_VERIFY) {
                if (remain > 0) handler.postDelayed(this, 500L);
                return;
            }
            if (remain > 0) {
                int sec = (int) Math.ceil(remain / 1000.0);
                sendCodeBtn.setText(sec + "s 后重发");
                sendCodeBtn.setEnabled(false);
                sendCodeBtn.setAlpha(0.55f);
                handler.postDelayed(this, 500L);
            } else {
                countdownUntil = 0L;
                if (!codeSent && flowState == ST_READY_SENT) {
                    flowState = ST_READY;
                    setStatus("请输入手机号获取验证码", COLOR_BLUE, COLOR_BLUE);
                    detailTv.setText("请点「获取验证码」重新获取短信验证码");
                }
                sendCodeBtn.setText(codeSent ? "重新获取" : "获取验证码");
                updateButtons();
            }
        }
    };

    private final TextWatcher inputWatcher = new TextWatcher() {
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}

        @Override public void afterTextChanged(Editable s) {
            if (destroyed || finishing) return;
            String p = phoneEt.getText().toString().trim();
            if (codeSent && sentPhone.length() > 0 && !p.equals(sentPhone)) {
                codeSent = false;
                sentPhone = "";
                if (flowState == ST_READY_SENT) {
                    if (countdownUntil > SystemClock.uptimeMillis()) {
                        setStatus("手机号已修改", COLOR_ORANGE, COLOR_ORANGE);
                        detailTv.setText("手机号已修改，倒计时结束后可重新获取验证码");
                    } else {
                        flowState = ST_READY;
                        setStatus("请输入手机号获取验证码", COLOR_BLUE, COLOR_BLUE);
                        detailTv.setText("手机号已修改，请重新获取验证码");
                    }
                }
            }
            updateButtons();
        }
    };

    private boolean isPollingState(int st) {
        return st == ST_LOADING || st == ST_READY || st == ST_SENDING
                || st == ST_READY_SENT || st == ST_LOGGING || st == ST_VERIFY;
    }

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

    private GradientDrawable inputBg() {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(COLOR_INPUT_BG);
        g.setCornerRadius(dp(12));
        g.setStroke(dp(1), COLOR_INPUT_STROKE);
        return g;
    }

    private GradientDrawable circle(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    private void bindThemeColors() {
        UiTheme.Palette p = UiTheme.palette(this);
        COLOR_BG = p.bg;
        COLOR_CARD = p.card;
        COLOR_TEXT = p.text;
        COLOR_SUBTEXT = p.sub;
        COLOR_HINT = p.hint;
        COLOR_BLUE = p.primary;
        COLOR_BLUE_BG = p.primaryTint;
        COLOR_ORANGE = p.warn;
        COLOR_GREEN = p.green;
        COLOR_DIVIDER = p.line;
        COLOR_INPUT_BG = p.input;
        COLOR_INPUT_STROKE = p.line;
    }

    private void applySystemBars() {
        try {
            Window w = getWindow();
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

    private TextView makePill(String text, int textColor, int bgColor, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(13);
        t.setTextColor(textColor);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        t.setBackground(rounded(bgColor, 18));
        t.setPadding(dp(14), dp(7), dp(14), dp(7));
        t.setClickable(true);
        return t;
    }

    private EditText makeInput(String hint, boolean numeric) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(COLOR_HINT);
        et.setTextSize(15);
        et.setTextColor(COLOR_TEXT);
        et.setSingleLine(true);
        et.setBackground(inputBg());
        et.setPadding(dp(12), 0, dp(12), 0);
        et.setGravity(Gravity.CENTER_VERTICAL);
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setKeyListener(DigitsKeyListener.getInstance("0123456789"));
        et.setIncludeFontPadding(false);
        if (numeric) et.setMaxLines(1);
        return et;
    }

    private Button makeButton(String text, boolean primary) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(primary ? 15 : 13);
        b.setTextColor(primary ? 0xFFFFFFFF : COLOR_BLUE);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setPadding(0, 0, 0, 0);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setStateListAnimator(null);
        b.setBackground(rounded(primary ? COLOR_BLUE : COLOR_BLUE_BG, 12));
        return b;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        UiTheme.applyActivityTheme(this);
        super.onCreate(savedInstanceState);
        bindThemeColors();
        applySystemBars();

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(COLOR_BG);

        try {
            controllerJs = readAssetText("sms_login.js");
        } catch (Throwable t) {
            Log.e(TAG, "read sms_login.js", t);
        }

        // 真实加载官方登录页面的 WebView：铺满屏幕放在原生界面背后。
        // 前景 content 使用不透明背景完全遮挡，网页按完整屏幕尺寸完成桌面布局，
        // 并由官方页面自己执行 challenge / send_code / login 风控链路。
        hiddenWebView = new WebView(this);
        WebViewSetup.configure(hiddenWebView);
        hiddenWebView.getSettings().setSupportMultipleWindows(false);
        hiddenWebView.getSettings().setJavaScriptCanOpenWindowsAutomatically(true);
        hiddenWebView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        hiddenWebView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                try {
                    WebResourceResponse doc = WebViewSetup.interceptMainDocument(request);
                    if (doc != null) return doc;
                } catch (Throwable t) {
                    Log.w(TAG, "intercept main document", t);
                }
                try {
                    WebResourceResponse stub = WebViewSetup.interceptAppLog(request);
                    if (stub != null) return stub;
                } catch (Throwable t) {
                    Log.w(TAG, "intercept applog", t);
                }
                return super.shouldInterceptRequest(view, request);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request == null ? null : request.getUrl();
                if (uri == null) return false;
                String scheme = uri.getScheme();
                return !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme));
            }

            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                lastControllerInjectAt = 0L;
                lastSmsTabClickAt = 0L;
                Log.d(TAG, "page started: " + url);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                Log.d(TAG, "page finished: " + url + " state=" + flowState);
                if (url != null && url.contains("douyin.com")) {
                    lastControllerInjectAt = SystemClock.uptimeMillis();
                    injectController();
                    // 页面刚加载完时可能弹窗还要稍等，主动多轮询一次
                    if (isPollingState(flowState) && !destroyed && !finishing) {
                        handler.removeCallbacks(statePoll);
                        handler.postDelayed(statePoll, 350L);
                    }
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (destroyed || finishing) return;
                if (request != null && request.isForMainFrame()) {
                    String desc = error == null ? "网络错误" : String.valueOf(error.getDescription());
                    Log.w(TAG, "main frame error: " + desc + " url=" + request.getUrl());
                    if (desc.indexOf("ERR_ABORTED") >= 0) return;
                    if (flowState == ST_LOADING && !triedHome) {
                        triedHome = true;
                        lastSmsTabClickAt = 0L;
                        detailTv.setText("正在切换备用方式加载登录页…");
                        loadOfficialUrl(URL_HOME, HOME_TIMEOUT_MS);
                    } else if (flowState == ST_LOADING) {
                        showPageError("页面加载失败：" + desc);
                    }
                }
            }
        });
        webWrapper = new FrameLayout(this);
        hiddenWebView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        webWrapper.addView(hiddenWebView);

        // 身份验证时浮在官方页面顶部的说明条与「返回」按钮
        verifyBar = new LinearLayout(this);
        verifyBar.setOrientation(LinearLayout.HORIZONTAL);
        verifyBar.setGravity(Gravity.CENTER_VERTICAL);
        verifyBar.setBackgroundColor(COLOR_CARD);
        verifyBar.setElevation(dp(6));
        verifyBar.setPadding(dp(14), dp(10), dp(14), dp(10));
        verifyBar.setClickable(true);
        verifyBar.setVisibility(View.GONE);
        TextView verifyTip = makeText(
                "抖音身份验证：用抖音APP扫一扫下方二维码；同一台手机可先截图，再到「扫一扫 → 相册」选择截图",
                12, COLOR_TEXT, false);
        verifyTip.setLineSpacing(dp(2), 1f);
        verifyTip.setMaxLines(3);
        verifyBar.addView(verifyTip, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView verifyBack = makeText("返回", 13, COLOR_BLUE, true);
        verifyBack.setGravity(Gravity.CENTER);
        verifyBack.setBackground(rounded(COLOR_BLUE_BG, 18));
        verifyBack.setPadding(dp(14), dp(7), dp(14), dp(7));
        verifyBack.setClickable(true);
        verifyBack.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hideVerifyWebPage(); }
        });
        LinearLayout.LayoutParams verifyBackLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        verifyBackLp.leftMargin = dp(10);
        verifyBar.addView(verifyBack, verifyBackLp);
        FrameLayout.LayoutParams verifyBarLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        verifyBarLp.gravity = Gravity.TOP;
        webWrapper.addView(verifyBar, verifyBarLp);
        root.addView(webWrapper, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 前景内容层（不透明背景，完全覆盖 WebView）
        LinearLayout content = new LinearLayout(this);
        contentRoot = content;
        content.setOrientation(LinearLayout.VERTICAL);
        content.setBackgroundColor(COLOR_BG);

        // ---------- 顶栏 ----------
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(COLOR_CARD);
        bar.setPadding(dp(12), dp(8), dp(14), dp(8));
        bar.setElevation(dp(1));

        TextView backBtn = new TextView(this);
        backBtn.setText("←");
        backBtn.setTextSize(20);
        backBtn.setTextColor(COLOR_TEXT);
        backBtn.setGravity(Gravity.CENTER);
        backBtn.setBackground(rounded(COLOR_CARD, 20));
        backBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        bar.addView(backBtn, new LinearLayout.LayoutParams(dp(40), dp(40)));

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleLp.leftMargin = dp(10);
        TextView title = makeText("登录抖音网页版", 17, COLOR_TEXT, true);
        title.setSingleLine(true);
        TextView subtitle = makeText("手机号验证码登录 · Cookie 自动保存在本机", 11, COLOR_SUBTEXT, false);
        subtitle.setSingleLine(true);
        titleCol.addView(title);
        titleCol.addView(subtitle);
        bar.addView(titleCol, titleLp);

        TextView doneBtn = makePill("完成", COLOR_BLUE, COLOR_BLUE_BG, true);
        doneBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                WebViewSetup.flushCookies();
                finish();
            }
        });
        bar.addView(doneBtn);
        content.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---------- 竖屏手机样式内容区 ----------
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setBackgroundColor(COLOR_BG);

        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        center.setPadding(dp(18), dp(14), dp(18), dp(20));

        // 顶部说明与实时状态卡片
        LinearLayout infoCard = new LinearLayout(this);
        infoCard.setOrientation(LinearLayout.VERTICAL);
        infoCard.setBackground(rounded(COLOR_CARD, 24));
        infoCard.setPadding(dp(20), dp(18), dp(20), dp(18));
        infoCard.setElevation(dp(1));

        LinearLayout tagRow = new LinearLayout(this);
        tagRow.setOrientation(LinearLayout.HORIZONTAL);
        tagRow.setGravity(Gravity.CENTER_VERTICAL);
        View tagDot = new View(this);
        tagDot.setBackground(circle(COLOR_BLUE));
        tagRow.addView(tagDot, new LinearLayout.LayoutParams(dp(7), dp(7)));
        TextView tagTv = makeText("免扫码 · 短信验证码", 12, COLOR_BLUE, true);
        LinearLayout.LayoutParams tagTvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tagTvLp.leftMargin = dp(6);
        tagRow.addView(tagTv, tagTvLp);
        infoCard.addView(tagRow);

        TextView headline = makeText("手机号验证码登录", 24, COLOR_TEXT, true);
        LinearLayout.LayoutParams headlineLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headlineLp.topMargin = dp(10);
        infoCard.addView(headline, headlineLp);

        TextView guide = makeText("输入抖音绑定手机号获取短信验证码\n填写 6 位验证码并点击「登录」", 13, COLOR_SUBTEXT, false);
        guide.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams guideLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        guideLp.topMargin = dp(8);
        infoCard.addView(guide, guideLp);

        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);
        statusDot = new View(this);
        statusDot.setBackground(circle(COLOR_BLUE));
        statusRow.addView(statusDot, new LinearLayout.LayoutParams(dp(8), dp(8)));
        statusTv = makeText("正在准备登录环境…", 14, COLOR_BLUE, true);
        LinearLayout.LayoutParams statusTvLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        statusTvLp.leftMargin = dp(8);
        statusRow.addView(statusTv, statusTvLp);
        statusSpinner = new ProgressBar(this);
        try { statusSpinner.setIndeterminateTintList(ColorStateList.valueOf(COLOR_BLUE)); } catch (Throwable ignored) {}
        LinearLayout.LayoutParams spinLp = new LinearLayout.LayoutParams(dp(18), dp(18));
        spinLp.leftMargin = dp(6);
        statusRow.addView(statusSpinner, spinLp);
        LinearLayout.LayoutParams statusRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusRowLp.topMargin = dp(16);
        infoCard.addView(statusRow, statusRowLp);

        detailTv = makeText("正在加载抖音官方登录页面…", 12, COLOR_HINT, false);
        detailTv.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams detailLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        detailLp.topMargin = dp(6);
        infoCard.addView(detailTv, detailLp);

        LinearLayout.LayoutParams infoCardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        center.addView(infoCard, infoCardLp);

        // 表单卡片（竖屏纵向排列）
        LinearLayout formCard = new LinearLayout(this);
        formCard.setOrientation(LinearLayout.VERTICAL);
        formCard.setBackground(rounded(COLOR_CARD, 24));
        formCard.setPadding(dp(20), dp(18), dp(20), dp(18));
        formCard.setElevation(dp(1));

        TextView phoneLabel = makeText("手机号", 13, COLOR_TEXT, true);
        formCard.addView(phoneLabel);

        phoneEt = makeInput("请输入 11 位手机号", false);
        phoneEt.setFilters(new InputFilter[]{new InputFilter.LengthFilter(11)});
        LinearLayout.LayoutParams phoneEtLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        phoneEtLp.topMargin = dp(8);
        formCard.addView(phoneEt, phoneEtLp);

        sendCodeBtn = makeButton("获取验证码", false);
        sendCodeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { onSendCodeClicked(); }
        });
        LinearLayout.LayoutParams sendLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        sendLp.topMargin = dp(10);
        formCard.addView(sendCodeBtn, sendLp);

        TextView codeLabel = makeText("验证码", 13, COLOR_TEXT, true);
        LinearLayout.LayoutParams codeLabelLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        codeLabelLp.topMargin = dp(16);
        formCard.addView(codeLabel, codeLabelLp);

        codeEt = makeInput("请输入 6 位短信验证码", true);
        codeEt.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        LinearLayout.LayoutParams codeEtLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        codeEtLp.topMargin = dp(8);
        formCard.addView(codeEt, codeEtLp);

        loginBtn = makeButton("登录", true);
        loginBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { onLoginClicked(); }
        });
        LinearLayout.LayoutParams loginLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        loginLp.topMargin = dp(16);
        formCard.addView(loginBtn, loginLp);

        TextView privacy = makeText("登录状态仅保存在本机 WebView，不会上传服务器", 11, COLOR_HINT, false);
        privacy.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams privacyLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        privacyLp.topMargin = dp(12);
        formCard.addView(privacy, privacyLp);

        LinearLayout.LayoutParams formCardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        formCardLp.topMargin = dp(14);
        center.addView(formCard, formCardLp);

        scroll.addView(center, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        root.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        phoneEt.addTextChangedListener(inputWatcher);
        codeEt.addTextChangedListener(inputWatcher);

        initLoginPage();
    }

    private String readAssetText(String name) throws Exception {
        InputStream in = getAssets().open(name);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString("UTF-8");
        } finally {
            try { in.close(); } catch (Throwable ignored) {}
        }
    }

    private void clearAllLoginData(final Runnable after) {
        final AtomicBoolean once = new AtomicBoolean(false);
        final Runnable fire = new Runnable() {
            @Override public void run() {
                if (!once.compareAndSet(false, true)) return;
                if (!destroyed && after != null) after.run();
            }
        };
        try { WebStorage.getInstance().deleteAllData(); } catch (Throwable ignored) {}
        try {
            final CookieManager cm = CookieManager.getInstance();
            cm.removeAllCookies(new ValueCallback<Boolean>() {
                @Override public void onReceiveValue(Boolean value) {
                    try { cm.flush(); } catch (Throwable ignored) {}
                    handler.post(fire);
                }
            });
        } catch (Throwable t) {
            Log.w(TAG, "clear cookies", t);
            handler.post(fire);
            return;
        }
        handler.postDelayed(fire, 900L);
    }

    private void initLoginPage() {
        if (destroyed || hiddenWebView == null) return;
        handler.removeCallbacksAndMessages(null);
        showingWebVerify = false;
        if (verifyBar != null) verifyBar.setVisibility(View.GONE);
        if (contentRoot != null) {
            try { contentRoot.bringToFront(); } catch (Throwable ignored) {}
        }
        finishing = false;
        flowState = ST_LOADING;
        pageReady = false;
        codeSent = false;
        sentPhone = "";
        countdownUntil = 0L;
        triedHome = false;
        lastSmsTabClickAt = 0L;
        lastControllerInjectAt = 0L;
        lastError = "";
        baselineError = "";
        showBusy(true);
        setStatus("正在准备登录环境…", COLOR_BLUE, COLOR_BLUE);
        detailTv.setText("正在加载抖音官方登录页面…");
        updateButtons();

        if (controllerJs == null || controllerJs.length() == 0) {
            showPageError("登录控制脚本缺失，请重新安装应用");
            return;
        }

        if (WebViewSetup.hasLoginCookie()) {
            flowState = ST_LOGGED_IN;
            pageReady = false;
            showBusy(false);
            setStatus("当前已登录抖音网页版", COLOR_GREEN, COLOR_GREEN);
            detailTv.setText("如需切换账号，点「重新登录」清除本机登录状态并重新验证");
            updateButtons();
            return;
        }

        if (!firstClearDone) {
            firstClearDone = true;
            detailTv.setText("正在清理旧登录缓存并加载官方登录页…");
            clearAllLoginData(new Runnable() {
                @Override public void run() {
                    if (!destroyed) loadOfficialUrl(URL_CHAT, CHAT_TIMEOUT_MS);
                }
            });
        } else {
            loadOfficialUrl(URL_CHAT, CHAT_TIMEOUT_MS);
        }
    }

    private void loadOfficialUrl(String url, long timeoutMs) {
        if (destroyed || hiddenWebView == null) return;
        lastSmsTabClickAt = 0L;
        lastControllerInjectAt = 0L;
        lastError = "";
        lastUrl = "";
        lastReady = "";
        lastLines = "";
        loadStartedAt = SystemClock.uptimeMillis();
        try {
            hiddenWebView.stopLoading();
            hiddenWebView.loadUrl(url);
        } catch (Throwable t) {
            Log.e(TAG, "loadOfficialUrl", t);
            showPageError("加载官方登录页失败：" + t.getMessage());
            return;
        }
        handler.removeCallbacks(pageTimeout);
        handler.postDelayed(pageTimeout, timeoutMs);
        handler.removeCallbacks(statePoll);
        handler.postDelayed(statePoll, 700L);
        handler.removeCallbacks(cookiePoll);
        handler.postDelayed(cookiePoll, 600L);
    }

    private void injectController() {
        if (destroyed || finishing || hiddenWebView == null) return;
        if (controllerJs == null || controllerJs.length() == 0) return;
        try {
            hiddenWebView.evaluateJavascript(controllerJs, null);
        } catch (Throwable t) {
            Log.w(TAG, "injectController", t);
        }
    }

    private void runJs(String code) {
        if (destroyed || finishing || hiddenWebView == null) return;
        try {
            hiddenWebView.evaluateJavascript(code, null);
        } catch (Throwable t) {
            Log.w(TAG, "runJs", t);
        }
    }

    private void scheduleNextPoll() {
        if (destroyed || finishing) return;
        if (!isPollingState(flowState)) return;
        handler.removeCallbacks(statePoll);
        handler.postDelayed(statePoll, STATE_POLL_MS);
    }

    private JSONObject parseEvalResult(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.length() == 0 || "null".equals(s) || "\"\"".equals(s)) return null;
        try {
            Object v = new JSONTokener(s).nextValue();
            if (v instanceof JSONObject) return (JSONObject) v;
            if (v instanceof String) {
                String inner = ((String) v).trim();
                if (inner.length() == 0 || "null".equals(inner)) return null;
                return new JSONObject(inner);
            }
        } catch (Throwable t) {
            Log.w(TAG, "parseEvalResult", t);
        }
        return null;
    }

    private boolean looksLikeSent(String btnText) {
        if (btnText == null) return false;
        String t = btnText.trim();
        return t.indexOf("后重新发送") >= 0
                || t.indexOf("后重发") >= 0
                || t.indexOf("后重新获取") >= 0
                || t.indexOf("重新发送") >= 0
                || t.indexOf("重新获取") >= 0
                || t.indexOf("已发送") >= 0
                || t.indexOf("秒后") >= 0
                || t.indexOf("s后") >= 0;
    }

    private void handleState(JSONObject st) {
        boolean smsTab = st.optBoolean("smsTab", false);
        boolean tabsPresent = st.optBoolean("tabsPresent", false) || st.optBoolean("hasModal", false);
        lastError = st.optString("error", "");
        lastUrl = st.optString("url", "");
        lastReady = st.optString("readyState", "");
        lastLines = st.optString("lines", "");
        boolean verifyVisible = st.optBoolean("verifyVisible", false);
        boolean needVerify = st.optBoolean("needVerify", false);
        String verifyText = st.optString("verifyText", "");
        long now = SystemClock.uptimeMillis();

        // 抖音短信登录后可能要求二次身份验证（刷脸 / 原设备扫码）。
        // 识别到后不再等 22 秒超时，而是直接切到官方验证页面让用户扫码。
        if (needVerify) {
            showIdentityVerification(verifyText);
            return;
        }
        if (flowState == ST_VERIFY && !showingWebVerify) {
            flowState = codeSent ? ST_READY_SENT : ST_READY;
            showBusy(false);
            setStatus("身份验证已关闭", COLOR_ORANGE, COLOR_ORANGE);
            detailTv.setText("可重新点击「登录」；如仍要求验证，再点「显示验证页」");
            updateButtons();
        }

        // /chat 页面已经加载完成但 8 秒内没有弹出登录框时，提前切到首页右上角「登录」兜底
        if (flowState == ST_LOADING && !smsTab && !tabsPresent) {
            String host = st.optString("host", "");
            String url = st.optString("url", "");
            String ready = st.optString("readyState", "");
            if (!triedHome && host.indexOf("douyin.com") >= 0
                    && "complete".equals(ready)
                    && url.indexOf("/chat") >= 0
                    && now - loadStartedAt > 8000L) {
                Log.i(TAG, "chat page loaded without modal, fallback to homepage");
                triedHome = true;
                lastSmsTabClickAt = 0L;
                detailTv.setText("正在切换备用方式加载登录页…");
                loadOfficialUrl(URL_HOME, HOME_TIMEOUT_MS);
                return;
            }
        }

        if (!smsTab) {
            if (flowState == ST_LOADING && tabsPresent) {
                if (now - lastSmsTabClickAt > 1500L) {
                    lastSmsTabClickAt = now;
                    Log.d(TAG, "open sms login tab");
                    runJs("window.__SK__ && window.__SK__.openSmsTab()");
                }
            }
            return;
        }

        if (flowState == ST_LOADING) {
            pageReady = true;
            handler.removeCallbacks(pageTimeout);
            flowState = ST_READY;
            showBusy(false);
            setStatus("请输入手机号获取验证码", COLOR_BLUE, COLOR_BLUE);
            detailTv.setText("先点「获取验证码」，收到短信后填写 6 位验证码并点「登录」");
            updateButtons();
            Log.d(TAG, "official sms login tab ready");
        }

        if (flowState == ST_SENDING) {
            String btnText = st.optString("codeBtnText", "");
            if (looksLikeSent(btnText)) {
                onCodeSent();
            } else if (verifyVisible && now - actionStartedAt > 1200L) {
                onSendFailed("触发安全验证，请稍后重试或切换网络");
            } else if (lastError.length() > 0
                    && (now - actionStartedAt > 1000L || !lastError.equals(baselineError))) {
                onSendFailed(lastError);
            }
        } else if (flowState == ST_LOGGING) {
            if (verifyVisible && now - actionStartedAt > 1000L) {
                onLoginFailed("触发安全验证，请稍后重试或切换网络");
            } else if (lastError.length() > 0
                    && (now - actionStartedAt > 1400L || !lastError.equals(baselineError))) {
                onLoginFailed(lastError);
            }
        }
    }

    private boolean phoneValid() {
        String p = phoneEt == null ? "" : phoneEt.getText().toString().trim();
        return p.matches("1[3-9]\\d{9}");
    }

    private boolean codeValid() {
        String c = codeEt == null ? "" : codeEt.getText().toString().trim();
        return c.matches("\\d{6}");
    }

    private String maskPhone(String phone) {
        if (phone == null) return "";
        if (phone.length() == 11) return phone.substring(0, 3) + "****" + phone.substring(7);
        return phone;
    }

    private String diagnostic() {
        String url = lastUrl == null ? "" : lastUrl;
        if (url.length() > 70) url = url.substring(0, 70) + "…";
        String lines = lastLines == null ? "" : lastLines;
        if (lines.length() > 110) lines = lines.substring(0, 110) + "…";
        return "页面诊断：" + (url.length() > 0 ? url : "未返回页面地址")
                + " · " + (lastReady.length() > 0 ? lastReady : "readyState未知")
                + (lines.length() > 0 ? " · " + lines : "");
    }

    private void updateButtons() {
        if (sendCodeBtn == null || loginBtn == null || phoneEt == null || codeEt == null) return;
        boolean loggedIn = flowState == ST_LOGGED_IN;
        boolean verify = flowState == ST_VERIFY;
        boolean loading = flowState == ST_LOADING;
        boolean busy = flowState == ST_SENDING || flowState == ST_LOGGING;
        boolean errorPage = flowState == ST_ERROR;
        boolean success = flowState == ST_SUCCESS;
        boolean countdown = countdownUntil > SystemClock.uptimeMillis();

        if (loggedIn) {
            phoneEt.setEnabled(false);
            codeEt.setEnabled(false);
            sendCodeBtn.setText("重新登录");
            sendCodeBtn.setEnabled(true);
            sendCodeBtn.setAlpha(1f);
            loginBtn.setText("登录");
            loginBtn.setEnabled(false);
            loginBtn.setAlpha(0.5f);
            return;
        }

        if (verify) {
            phoneEt.setEnabled(false);
            codeEt.setEnabled(false);
            sendCodeBtn.setText("显示验证页");
            sendCodeBtn.setEnabled(true);
            sendCodeBtn.setAlpha(1f);
            loginBtn.setText("等待验证");
            loginBtn.setEnabled(false);
            loginBtn.setAlpha(0.55f);
            return;
        }

        loginBtn.setText("登录");
        boolean phoneOk = phoneValid();
        boolean codeOk = codeValid();

        if (!countdown) {
            if (errorPage) sendCodeBtn.setText("重试加载");
            else sendCodeBtn.setText(codeSent ? "重新获取" : "获取验证码");
        }

        boolean sendEnabled;
        if (errorPage) {
            sendEnabled = true;
        } else {
            sendEnabled = pageReady && phoneOk && !busy && !loading && !countdown && !success;
        }
        sendCodeBtn.setEnabled(sendEnabled);
        sendCodeBtn.setAlpha(sendEnabled ? 1f : 0.55f);

        boolean loginEnabled = pageReady && phoneOk && codeOk && codeSent
                && !busy && !loading && !errorPage && !success;
        loginBtn.setEnabled(loginEnabled);
        loginBtn.setAlpha(loginEnabled ? 1f : 0.55f);

        boolean editEnabled = !busy && !loading && !errorPage && !success;
        phoneEt.setEnabled(editEnabled);
        codeEt.setEnabled(editEnabled);
    }

    private void showIdentityVerification(String verifyText) {
        if (destroyed || finishing) return;
        boolean first = flowState != ST_VERIFY;
        handler.removeCallbacks(loginTimeout);
        handler.removeCallbacks(sendTimeout);
        handler.removeCallbacks(pageTimeout);
        flowState = ST_VERIFY;
        pageReady = true;
        showBusy(false);
        setStatus("需要身份验证", COLOR_ORANGE, COLOR_ORANGE);
        String tip = verifyText == null ? "" : verifyText.trim();
        if (tip.length() > 0) {
            detailTv.setText("抖音要求先完成本人身份验证：" + tip + "。已打开官方验证页，扫码后自动继续登录");
        } else {
            detailTv.setText("抖音要求先完成本人身份验证；扫码后自动继续登录，返回后可点「显示验证页」再次打开");
        }
        updateButtons();
        if (first && !showingWebVerify) {
            Log.i(TAG, "identity verification required, show official web page");
            showVerifyWebPage();
        }
    }

    private void showVerifyWebPage() {
        if (destroyed || finishing || webWrapper == null || verifyBar == null) return;
        showingWebVerify = true;
        verifyBar.setVisibility(View.VISIBLE);
        try { webWrapper.bringToFront(); } catch (Throwable ignored) {}
        Toast.makeText(this,
                "请用抖音APP扫码验证；同一台手机可先截图，再用「扫一扫 → 相册」选择截图",
                Toast.LENGTH_LONG).show();
    }

    private void hideVerifyWebPage() {
        if (destroyed || finishing) return;
        showingWebVerify = false;
        if (verifyBar != null) verifyBar.setVisibility(View.GONE);
        if (contentRoot != null) {
            try { contentRoot.bringToFront(); } catch (Throwable ignored) {}
        }
        updateButtons();
    }

    @Override
    public void onBackPressed() {
        if (showingWebVerify) {
            hideVerifyWebPage();
            return;
        }
        super.onBackPressed();
    }

    private void onSendCodeClicked() {
        if (flowState == ST_VERIFY) {
            showVerifyWebPage();
            return;
        }
        if (flowState == ST_LOGGED_IN) {
            flowState = ST_LOADING;
            pageReady = false;
            codeSent = false;
            sentPhone = "";
            countdownUntil = 0L;
            firstClearDone = true;
            showBusy(true);
            setStatus("正在清除登录状态…", COLOR_BLUE, COLOR_BLUE);
            detailTv.setText("正在清除本机登录状态并重新加载登录页…");
            updateButtons();
            clearAllLoginData(new Runnable() {
                @Override public void run() {
                    if (!destroyed) initLoginPage();
                }
            });
            return;
        }
        if (flowState == ST_ERROR) {
            initLoginPage();
            return;
        }
        if (!pageReady || flowState == ST_SENDING || flowState == ST_LOGGING || flowState == ST_VERIFY) return;
        if (countdownUntil > SystemClock.uptimeMillis()) return;
        String phone = phoneEt.getText().toString().trim();
        if (!phoneValid()) {
            Toast.makeText(this, "请输入正确的 11 位手机号", Toast.LENGTH_SHORT).show();
            detailTv.setText("请输入正确的 11 位手机号，例如 138xxxxxxxx");
            return;
        }
        flowState = ST_SENDING;
        actionStartedAt = SystemClock.uptimeMillis();
        baselineError = lastError;
        showBusy(true);
        setStatus("正在发送验证码…", COLOR_ORANGE, COLOR_ORANGE);
        detailTv.setText("正在请求抖音官方发送短信验证码");
        updateButtons();
        runJs("window.__SK__ && window.__SK__.clickSend('" + phone + "')");
        handler.removeCallbacks(sendTimeout);
        handler.postDelayed(sendTimeout, SEND_TIMEOUT_MS);
    }

    private void onLoginClicked() {
        if (!pageReady || flowState == ST_SENDING || flowState == ST_LOGGING || flowState == ST_VERIFY) return;
        String phone = phoneEt.getText().toString().trim();
        String code = codeEt.getText().toString().trim();
        if (!phoneValid()) {
            Toast.makeText(this, "请输入正确的 11 位手机号", Toast.LENGTH_SHORT).show();
            detailTv.setText("请输入正确的 11 位手机号");
            return;
        }
        if (!codeValid()) {
            Toast.makeText(this, "请输入 6 位短信验证码", Toast.LENGTH_SHORT).show();
            detailTv.setText("请输入短信中的 6 位验证码");
            return;
        }
        if (!codeSent) {
            Toast.makeText(this, "请先点「获取验证码」", Toast.LENGTH_SHORT).show();
            detailTv.setText("请先点「获取验证码」，收到短信后再登录");
            return;
        }
        flowState = ST_LOGGING;
        actionStartedAt = SystemClock.uptimeMillis();
        baselineError = lastError;
        showBusy(true);
        setStatus("正在登录…", COLOR_ORANGE, COLOR_ORANGE);
        detailTv.setText("正在校验验证码并保存登录状态");
        updateButtons();
        runJs("window.__SK__ && window.__SK__.submit('" + phone + "', '" + code + "')");
        handler.removeCallbacks(loginTimeout);
        handler.postDelayed(loginTimeout, LOGIN_TIMEOUT_MS);
    }

    private void onCodeSent() {
        handler.removeCallbacks(sendTimeout);
        String phone = phoneEt.getText().toString().trim();
        flowState = ST_READY_SENT;
        codeSent = true;
        sentPhone = phone;
        countdownUntil = SystemClock.uptimeMillis() + COUNTDOWN_MS;
        showBusy(false);
        setStatus("验证码已发送", COLOR_GREEN, COLOR_GREEN);
        detailTv.setText("验证码已发送至 " + maskPhone(phone) + "，请填写 6 位验证码并点「登录」");
        handler.removeCallbacks(countdownRunnable);
        countdownRunnable.run();
        updateButtons();
        try { codeEt.requestFocus(); } catch (Throwable ignored) {}
        Log.d(TAG, "sms code sent to " + maskPhone(phone));
    }

    private void onSendFailed(String msg) {
        handler.removeCallbacks(sendTimeout);
        flowState = ST_READY;
        showBusy(false);
        setStatus("验证码发送失败", COLOR_ORANGE, COLOR_ORANGE);
        detailTv.setText(msg == null || msg.length() == 0 ? "发送验证码失败，请稍后重试" : msg);
        updateButtons();
        Log.w(TAG, "send code failed: " + msg);
    }

    private void onSendResultUnknown() {
        handler.removeCallbacks(sendTimeout);
        String phone = phoneEt.getText().toString().trim();
        codeSent = true;
        sentPhone = phone;
        flowState = ST_READY_SENT;
        showBusy(false);
        setStatus("发送结果未知", COLOR_ORANGE, COLOR_ORANGE);
        detailTv.setText("若已收到短信，请直接填写 6 位验证码并点「登录」；未收到可点「重新获取」");
        updateButtons();
        Log.w(TAG, "send code timeout, allow manual code login");
    }

    private void onLoginFailed(String msg) {
        handler.removeCallbacks(loginTimeout);
        flowState = codeSent ? ST_READY_SENT : ST_READY;
        showBusy(false);
        setStatus("登录失败", COLOR_ORANGE, COLOR_ORANGE);
        detailTv.setText(msg == null || msg.length() == 0 ? "登录失败，请检查验证码后重试" : msg);
        updateButtons();
        Log.w(TAG, "login failed: " + msg);
    }

    private void showPageError(String msg) {
        if (destroyed || finishing) return;
        handler.removeCallbacksAndMessages(null);
        flowState = ST_ERROR;
        pageReady = false;
        showBusy(false);
        setStatus("登录页加载失败", COLOR_ORANGE, COLOR_ORANGE);
        detailTv.setText(msg == null ? "请检查网络后重试" : msg);
        updateButtons();
        Log.w(TAG, "page error: " + msg);
    }

    private void setStatus(String text, int textColor, int dotColor) {
        if (statusTv != null) {
            statusTv.setText(text);
            statusTv.setTextColor(textColor);
        }
        if (statusDot != null) statusDot.setBackground(circle(dotColor));
    }

    private void showBusy(boolean busy) {
        if (statusSpinner != null) {
            statusSpinner.setVisibility(busy ? View.VISIBLE : View.GONE);
        }
    }

    private void finishSuccess() {
        if (destroyed || finishing) return;
        finishing = true;
        flowState = ST_SUCCESS;
        handler.removeCallbacksAndMessages(null);
        if (hiddenWebView != null) {
            try { hiddenWebView.stopLoading(); } catch (Throwable ignored) {}
        }
        WebViewSetup.flushCookies();
        showBusy(false);
        setStatus("登录成功", COLOR_GREEN, COLOR_GREEN);
        detailTv.setText("登录状态已保存到本机");
        if (sendCodeBtn != null) { sendCodeBtn.setEnabled(false); sendCodeBtn.setAlpha(0.55f); }
        if (loginBtn != null) { loginBtn.setEnabled(false); loginBtn.setAlpha(0.55f); }
        if (phoneEt != null) phoneEt.setEnabled(false);
        if (codeEt != null) codeEt.setEnabled(false);
        Toast.makeText(this, "抖音网页版登录成功", Toast.LENGTH_SHORT).show();
        handler.postDelayed(new Runnable() {
            @Override public void run() { finish(); }
        }, 350L);
    }

    @Override
    protected void onPause() {
        super.onPause();
        WebViewSetup.flushCookies();
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        handler.removeCallbacksAndMessages(null);
        WebViewSetup.flushCookies();
        if (hiddenWebView != null) {
            try {
                hiddenWebView.stopLoading();
                hiddenWebView.loadUrl("about:blank");
                hiddenWebView.destroy();
            } catch (Throwable ignored) {}
            hiddenWebView = null;
        }
        super.onDestroy();
    }
}