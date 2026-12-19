package com.rainbowcat.dyxuhuohua;

import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 抖音网页版 WebView 的公共配置。
 */
public class WebViewSetup {

    // 使用桌面版 Chrome UA，抖音网页版聊天页 /chat 面向桌面浏览器设计。
    public static final String DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) "
                    + "Chrome/131.0.0.0 Safari/537.36";

    public static final String CHAT_URL = "https://www.douyin.com/chat";

    private static final Pattern LOGIN_COOKIE =
            Pattern.compile("(^|;\\s*)(sessionid|sessionid_ss|sid_tt)=([^;]+)");

    /**
     * 抖音网页版会在 <head> 里通过 document.write 同步加载 lf-static.applogcdn.com 的统计 SDK。
     * 如果这个第三方域名在 WebView 中被网络/广告拦截卡住，后面的 HTML 解析和 React 水合都会停住，
     * 页面就会永远停在「抖音聊天」骨架屏，登录弹窗也不会出现。
     * 这里直接返回一个等价的本地空实现：保留 collectEvent('getVar', ..., callback) 回调能力，
     * 让页面 A/B 配置逻辑正常完成，但不向第三方发送任何统计请求。
     */
    private static final String APP_LOG_STUB =
            "(function(){\n"
            + "  function noop(){}\n"
            + "  function ev(){\n"
            + "    var a = Array.prototype.slice.call(arguments);\n"
            + "    var name = a[0];\n"
            + "    if (name === 'getVar' || name === 'getConfig' || name === 'getAbConfig') {\n"
            + "      var def = a[2], cb = a[3];\n"
            + "      if (typeof def === 'function') { try { return def(); } catch (e) {} }\n"
            + "      if (typeof cb === 'function') { try { cb(def); } catch (e) {} }\n"
            + "      return def;\n"
            + "    }\n"
            + "    return undefined;\n"
            + "  }\n"
            + "  ev.getVar = function(k, d, cb) {\n"
            + "    if (typeof d === 'function') { try { return d(); } catch (e) {} }\n"
            + "    if (typeof cb === 'function') { try { cb(d); } catch (e) {} }\n"
            + "    return d;\n"
            + "  };\n"
            + "  ev.on = function(){ return ev; };\n"
            + "  ev.off = function(){ return ev; };\n"
            + "  ev.once = function(){ return ev; };\n"
            + "  ev.init = noop; ev.config = noop; ev.start = noop; ev.stop = noop;\n"
            + "  ev.send = noop; ev.set = noop; ev.setUserID = noop; ev.setHeader = noop;\n"
            + "  ev.getConfig = function(k, d){ return d; };\n"
            + "  window.collectEvent = ev;\n"
            + "})();\n";

    private static final byte[] APP_LOG_STUB_BYTES =
            APP_LOG_STUB.getBytes(StandardCharsets.UTF_8);

    private WebViewSetup() {
    }

    public static void configure(WebView webView) {
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setUserAgentString(DESKTOP_UA);
        // 关键：不要让 Android WebView 按手机端 viewport 规则解析 meta viewport（抖音页面里的
        // initial-scale=0.5 会把布局宽度放大成两倍并进入移动视口模式），否则官方 /chat 页面
        // 在真机上只渲染骨架屏「抖音聊天」，登录弹窗永远不出现。关闭 wide viewport 后，
        // WebView 按控件 CSS 像素宽度布局（约 1000×480），与桌面浏览器一致，官方登录弹窗可正常出现。
        s.setUseWideViewPort(false);
        s.setLoadWithOverviewMode(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setTextZoom(100);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        try { s.setAllowFileAccessFromFileURLs(false); } catch (Throwable ignored) {}
        try { s.setAllowUniversalAccessFromFileURLs(false); } catch (Throwable ignored) {}
        if (Build.VERSION.SDK_INT >= 26) {
            try { s.setSafeBrowsingEnabled(true); } catch (Throwable ignored) {}
        }
        webView.setBackgroundColor(Color.WHITE);
        webView.setOverScrollMode(WebView.OVER_SCROLL_NEVER);

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        try { cm.setAcceptThirdPartyCookies(webView, true); } catch (Throwable ignored) {}
    }

    /**
     * 拦截拖慢/卡住登录页的统计 SDK 脚本，返回本地桩。返回 null 表示不拦截。
     */
    public static WebResourceResponse interceptAppLog(WebResourceRequest request) {
        if (request == null) return null;
        Uri uri = request.getUrl();
        if (uri == null) return null;
        String host = uri.getHost();
        if (host == null) return null;
        host = host.toLowerCase(Locale.US);
        if (!host.equals("applogcdn.com") && !host.endsWith(".applogcdn.com")) return null;
        String path = uri.getPath();
        if (path == null || !path.endsWith(".js")) return null;
        try {
            Map<String, String> headers = new HashMap<String, String>();
            headers.put("Access-Control-Allow-Origin", "*");
            headers.put("Cache-Control", "max-age=86400");
            return new WebResourceResponse(
                    "application/javascript", "UTF-8", 200, "OK", headers,
                    new ByteArrayInputStream(APP_LOG_STUB_BYTES));
        } catch (Throwable t) {
            return null;
        }
    }

    private static final String TAG = "DyXuhuohuaWeb";

    /**
     * 桌面 UA + Android WebView 时，WebView 的 navigator.userAgentData.mobile 仍为 true，
     * 抖音网页版前端据此判定为移动设备，只渲染「抖音聊天」骨架屏，登录弹窗不会出现。
     * 这里在主文档 HTML 的 <head> 最前面注入脚本，把 userAgentData.mobile 改成 false，
     * 同时去掉响应里的 CSP 限制，保证内联脚本能在页面业务脚本之前执行。
     */
    private static final String UA_MOBILE_SPOOF_SCRIPT =
            "<script>(function(){try{"
            + "var uad=window.navigator&&window.navigator.userAgentData;"
            + "var protos=[];"
            + "try{if(window.NavigatorUAData&&window.NavigatorUAData.prototype)protos.push(window.NavigatorUAData.prototype);}catch(e){}"
            + "try{if(uad){var p=Object.getPrototypeOf(uad);if(p&&protos.indexOf(p)<0)protos.push(p);}}catch(e){}"
            + "for(var i=0;i<protos.length;i++){var pr=protos[i];"
            + "try{Object.defineProperty(pr,'mobile',{get:function(){return false;},configurable:true});}catch(e){}"
            + "try{Object.defineProperty(pr,'platform',{get:function(){return 'Windows';},configurable:true});}catch(e){}"
            + "}"
            + "try{if(uad){Object.defineProperty(uad,'mobile',{get:function(){return false;},configurable:true});}}catch(e){}"
            + "}catch(e){}})();</script>";

    private static String headerIgnoreCase(Map<String, String> headers, String name) {
        if (headers == null || name == null) return null;
        for (Map.Entry<String, String> e : headers.entrySet()) {
            if (e.getKey() != null && e.getKey().equalsIgnoreCase(name)) return e.getValue();
        }
        return null;
    }

    private static boolean isDouyinHost(String host) {
        if (host == null) return false;
        host = host.toLowerCase(Locale.US);
        return host.equals("douyin.com") || host.endsWith(".douyin.com");
    }

    /**
     * 拦截抖音主文档（GET HTML），用桌面方式重新请求并在 <head> 顶部注入 UA 伪装脚本。
     * 拦截不到或不适用时返回 null，WebView 会按原方式正常加载。
     */
    public static WebResourceResponse interceptMainDocument(WebResourceRequest request) {
        if (request == null || !request.isForMainFrame()) return null;
        String method = request.getMethod();
        if (method != null && !"GET".equalsIgnoreCase(method)) return null;
        Uri uri = request.getUrl();
        if (uri == null || !"https".equalsIgnoreCase(uri.getScheme())) return null;
        if (uri.getHost() == null || !"www.douyin.com".equalsIgnoreCase(uri.getHost())) return null;
        String accept = headerIgnoreCase(request.getRequestHeaders(), "Accept");
        if (accept != null && accept.length() > 0 && accept.indexOf("text/html") < 0) return null;

        HttpURLConnection conn = null;
        try {
            CookieManager cm = CookieManager.getInstance();
            String curUrl = uri.toString();
            for (int hop = 0; hop < 5; hop++) {
                URL u = new URL(curUrl);
                conn = (HttpURLConnection) u.openConnection();
                conn.setInstanceFollowRedirects(false);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", DESKTOP_UA);
                conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8");
                conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8");
                conn.setRequestProperty("Accept-Encoding", "identity");
                conn.setRequestProperty("Upgrade-Insecure-Requests", "1");
                conn.setRequestProperty("Sec-Fetch-Mode", "navigate");
                conn.setRequestProperty("Sec-Fetch-Dest", "document");
                conn.setRequestProperty("Sec-Fetch-Site", "none");
                conn.setRequestProperty("Sec-Fetch-User", "?1");
                String cookie = cm.getCookie(curUrl);
                if (cookie != null && cookie.length() > 0) conn.setRequestProperty("Cookie", cookie);

                int code = conn.getResponseCode();
                Map<String, List<String>> hf = conn.getHeaderFields();
                if (hf != null) {
                    for (Map.Entry<String, List<String>> e : hf.entrySet()) {
                        if (e.getKey() != null && e.getKey().equalsIgnoreCase("Set-Cookie") && e.getValue() != null) {
                            for (String val : e.getValue()) {
                                try { if (val != null) cm.setCookie(curUrl, val); } catch (Throwable ignored) {}
                            }
                        }
                    }
                }
                try { cm.flush(); } catch (Throwable ignored) {}

                if (code >= 300 && code < 400) {
                    // 重定向交给 WebView 自己跟随，最终地址会再次进入本方法被注入脚本
                    try { conn.disconnect(); } catch (Throwable ignored) {}
                    conn = null;
                    return null;
                }
                if (code != 200) {
                    try { conn.disconnect(); } catch (Throwable ignored) {}
                    conn = null;
                    return null;
                }
                String ctype = conn.getContentType();
                if (ctype != null && ctype.toLowerCase(Locale.US).indexOf("text/html") < 0) {
                    try { conn.disconnect(); } catch (Throwable ignored) {}
                    return null;
                }
                InputStream in = conn.getInputStream();
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                int total = 0;
                try {
                    while ((n = in.read(buf)) != -1) {
                        total += n;
                        if (total > 6 * 1024 * 1024) {
                            try { in.close(); } catch (Throwable ignored) {}
                            try { conn.disconnect(); } catch (Throwable ignored) {}
                            return null;
                        }
                        bos.write(buf, 0, n);
                    }
                } finally {
                    try { in.close(); } catch (Throwable ignored) {}
                    try { conn.disconnect(); } catch (Throwable ignored) {}
                }
                conn = null;
                String html = new String(bos.toByteArray(), StandardCharsets.UTF_8);
                if (html.toLowerCase(Locale.US).indexOf("<html") < 0
                        && html.toLowerCase(Locale.US).indexOf("<head") < 0) {
                    return null;
                }
                String patched = injectSpoofIntoHtml(html);
                byte[] outBytes = patched.getBytes(StandardCharsets.UTF_8);
                Map<String, String> headers = new HashMap<String, String>();
                headers.put("Content-Type", "text/html; charset=utf-8");
                headers.put("Cache-Control", "no-store");
                Log.i(TAG, "patched main document " + curUrl + " (" + outBytes.length + " bytes)");
                return new WebResourceResponse(
                        "text/html", "utf-8", 200, "OK", headers,
                        new ByteArrayInputStream(outBytes));
            }
        } catch (Throwable t) {
            Log.w(TAG, "interceptMainDocument failed", t);
            if (conn != null) {
                try { conn.disconnect(); } catch (Throwable ignored) {}
            }
        }
        return null;
    }

    private static String injectSpoofIntoHtml(String html) {
        String cleaned = html;
        try {
            cleaned = cleaned.replaceAll(
                    "(?is)<meta[^>]+http-equiv\\s*=\\s*[\"']?content-security-policy[\"']?[^>]*>", "");
        } catch (Throwable ignored) {}
        try {
            Matcher head = Pattern.compile("(?is)<head[^>]*>").matcher(cleaned);
            if (head.find()) {
                return cleaned.substring(0, head.end()) + UA_MOBILE_SPOOF_SCRIPT + cleaned.substring(head.end());
            }
            Matcher script = Pattern.compile("(?is)<script[^>]*>").matcher(cleaned);
            if (script.find()) {
                return cleaned.substring(0, script.start()) + UA_MOBILE_SPOOF_SCRIPT + cleaned.substring(script.start());
            }
        } catch (Throwable ignored) {}
        return UA_MOBILE_SPOOF_SCRIPT + cleaned;
    }

    public static void flushCookies() {
        try { CookieManager.getInstance().flush(); } catch (Throwable ignored) {}
    }

    /**
     * 清除本机抖音网页版登录状态（Cookie、WebStorage），完成后在主线程回调。
     * 用于设置页「退出登录 / 更换账号」。
     */
    public static void clearAllLoginData(final Runnable after) {
        final Handler main = new Handler(Looper.getMainLooper());
        final AtomicBoolean once = new AtomicBoolean(false);
        final Runnable fire = new Runnable() {
            @Override public void run() {
                if (once.compareAndSet(false, true) && after != null) after.run();
            }
        };
        try { WebStorage.getInstance().deleteAllData(); } catch (Throwable ignored) {}
        try {
            final CookieManager cm = CookieManager.getInstance();
            cm.removeAllCookies(value -> {
                try { cm.flush(); } catch (Throwable ignored) {}
                main.post(fire);
            });
        } catch (Throwable t) {
            Log.w("WebViewSetup", "clear cookies", t);
            main.post(fire);
            return;
        }
        main.postDelayed(fire, 1000L);
    }

    /**
     * 通过 Cookie 粗略判断是否登录过抖音网页版（sessionid 等）。
     */
    public static boolean hasLoginCookie() {
        try {
            String cookie = CookieManager.getInstance().getCookie("https://www.douyin.com");
            if (cookie == null || cookie.length() == 0) return false;
            return LOGIN_COOKIE.matcher(cookie).find();
        } catch (Throwable t) {
            return false;
        }
    }
}