package com.rainbowcat.dyxuhuohua;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.util.Xml;

import org.json.JSONArray;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * GitHub Releases 更新检查器。
 * 只读取公开的 latest release 接口，不发送任何用户数据。
 */
public class UpdateChecker {

    public static final String REPO = "caihongmao-win11/dy-xuhuohua";
    public static final String API_URL = "https://api.github.com/repos/" + REPO + "/releases/latest";
    public static final String RELEASES_URL = "https://github.com/" + REPO + "/releases/latest";
    public static final String REPO_URL = "https://github.com/" + REPO;
    public static final String SITE_URL = "https://caihongmao-win11.github.io/dy-xuhuohua/";
    public static final String AUTHOR_NAME = "彩虹猫-win11";
    public static final String AUTHOR_URL = "https://github.com/caihongmao-win11";
    public static final String DOUYIN_URL = "https://v.douyin.com/VdndDerqsF4/";
    public static final String QQ_GROUP = "1138412014";
    public static final String QQ_GROUP_SCHEME = "mqqapi://card/show_pslcard?src_type=internal&version=1&uin="
            + QQ_GROUP + "&card_type=group&source=qrcode";
    public static final String GUIDE_URL = "https://github.com/" + REPO
            + "/blob/main/%E7%BB%AD%E7%81%AB%E8%8A%B1%E5%8A%A9%E6%89%8B-%E4%BD%BF%E7%94%A8%E8%AF%B4%E6%98%8E.md";
    public static final String LICENSE_URL = "https://github.com/" + REPO + "/blob/main/LICENSE";

    public static final String KEY_AUTO_CHECK = "auto_update_check";
    public static final String KEY_LATEST_TAG = "latest_tag";
    public static final String KEY_LATEST_NAME = "latest_name";
    public static final String KEY_LATEST_BODY = "latest_body";
    public static final String KEY_LATEST_URL = "latest_url";
    public static final String KEY_LATEST_PUBLISHED = "latest_published";
    public static final String KEY_LATEST_APK_URL = "latest_apk_url";
    public static final String KEY_LATEST_APK_NAME = "latest_apk_name";
    public static final String KEY_LATEST_APK_SIZE = "latest_apk_size";
    public static final String KEY_LAST_CHECK = "latest_checked_at";

    public static class Release {
        public String tagName = "";
        public String name = "";
        public String body = "";
        public String htmlUrl = "";
        public String publishedAt = "";
        public String apkUrl = "";
        public String apkName = "";
        public long apkSize = 0L;
    }

    public static String normalizedTag(String tag) {
        String t = tag == null ? "" : tag.trim();
        if (t.length() == 0) return "";
        if (!t.startsWith("v") && !t.startsWith("V")) t = "v" + t;
        return t;
    }

    public static String apkAssetName(String tag) {
        String t = normalizedTag(tag);
        return "dy-xuhuohua-" + (t.length() == 0 ? "latest" : t) + ".apk";
    }

    public static String apkDownloadUrl(String tag) {
        String t = normalizedTag(tag);
        if (t.length() == 0) return "";
        return "https://github.com/" + REPO + "/releases/download/" + t + "/" + apkAssetName(t);
    }

    public static String currentVersionName(Context ctx) {
        try {
            PackageInfo info = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            return info.versionName == null ? "1.3" : info.versionName;
        } catch (Throwable t) {
            return "1.3";
        }
    }

    public static int currentVersionCode(Context ctx) {
        try {
            PackageInfo info = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            if (android.os.Build.VERSION.SDK_INT >= 28) return (int) info.getLongVersionCode();
            return info.versionCode;
        } catch (Throwable t) {
            return 4;
        }
    }

    /** 从网络读取 GitHub 最新 Release。该方法会阻塞，必须在子线程调用。 */
    public static Release fetchLatest(Context ctx) throws Exception {
        Exception apiError;
        try {
            return fetchLatestApi(ctx);
        } catch (Exception e) {
            apiError = e;
        }
        try {
            return fetchLatestAtom(ctx);
        } catch (Exception atomError) {
            String first = apiError.getMessage() == null ? "GitHub API 请求失败" : apiError.getMessage();
            String second = atomError.getMessage() == null ? "备用通道连接失败" : atomError.getMessage();
            throw new Exception(first + "；备用通道：" + second);
        }
    }

    private static Release fetchLatestApi(Context ctx) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(API_URL);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(12000);
            conn.setReadTimeout(18000);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
            conn.setRequestProperty("User-Agent", "dy-xuhuohua-Android/" + currentVersionName(ctx));

            int code = conn.getResponseCode();
            InputStream stream = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
            StringBuilder sb = new StringBuilder();
            if (stream != null) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
                String line;
                while ((line = reader.readLine()) != null) sb.append(line).append('\n');
                reader.close();
            }
            if (code < 200 || code >= 300) {
                String detail = sb.toString().trim();
                if (detail.length() > 120) detail = detail.substring(0, 120) + "…";
                if (code == 403 && detail.toLowerCase(Locale.ROOT).contains("rate limit")) {
                    throw new Exception("GitHub API 请求过于频繁，请稍后再试");
                }
                throw new Exception("GitHub API 返回 HTTP " + code + (detail.length() > 0 ? "：" + detail : ""));
            }

            JSONObject json = new JSONObject(sb.toString());
            Release r = new Release();
            r.tagName = json.optString("tag_name", "").trim();
            r.name = json.optString("name", "").trim();
            r.body = json.optString("body", "");
            r.htmlUrl = json.optString("html_url", "").trim();
            r.publishedAt = json.optString("published_at", "").trim();
            JSONArray assets = json.optJSONArray("assets");
            if (assets != null) {
                JSONObject apk = chooseApkAsset(assets);
                if (apk != null) {
                    r.apkName = apk.optString("name", "").trim();
                    r.apkUrl = apk.optString("browser_download_url", "").trim();
                    r.apkSize = apk.optLong("size", 0L);
                }
            }
            if (r.tagName.length() == 0) throw new Exception("最新 Release 缺少版本号");
            if (r.htmlUrl.length() == 0) r.htmlUrl = RELEASES_URL;
            if (r.apkUrl.length() == 0 && r.tagName.length() > 0) {
                r.apkUrl = apkDownloadUrl(r.tagName);
                if (r.apkName.length() == 0) r.apkName = apkAssetName(r.tagName);
            }
            return r;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** API 被限流或不可用时，从公开的 releases.atom 订阅源读取最新 Release。 */
    private static Release fetchLatestAtom(Context ctx) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL("https://github.com/" + REPO + "/releases.atom");
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(12000);
            conn.setReadTimeout(18000);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/atom+xml, application/xml;q=0.9, */*;q=0.8");
            conn.setRequestProperty("User-Agent", "dy-xuhuohua-Android/" + currentVersionName(ctx));
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) throw new Exception("releases.atom 返回 HTTP " + code);
            InputStream stream = conn.getInputStream();
            StringBuilder sb = new StringBuilder();
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) sb.append(line).append('\n');
            reader.close();

            String title = "";
            String htmlUrl = "";
            String updated = "";
            String content = "";
            boolean inEntry = false;
            boolean inContent = false;
            boolean gotEntry = false;
            XmlPullParser parser = Xml.newPullParser();
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false);
            parser.setInput(new StringReader(sb.toString()));
            int event = parser.getEventType();
            while (event != XmlPullParser.END_DOCUMENT) {
                String name = parser.getName();
                if (event == XmlPullParser.START_TAG) {
                    if ("entry".equals(name)) {
                        inEntry = true;
                        gotEntry = true;
                    } else if (inEntry && "title".equals(name)) {
                        title = readTagText(parser);
                    } else if (inEntry && "link".equals(name)) {
                        String rel = parser.getAttributeValue(null, "rel");
                        String href = parser.getAttributeValue(null, "href");
                        if (href != null && (rel == null || "alternate".equals(rel))) htmlUrl = href.trim();
                    } else if (inEntry && "updated".equals(name)) {
                        updated = readTagText(parser);
                    } else if (inEntry && "content".equals(name)) {
                        inContent = true;
                        content = readTagText(parser);
                        inContent = false;
                    }
                } else if (event == XmlPullParser.END_TAG) {
                    if ("entry".equals(name) && gotEntry) break;
                }
                event = parser.next();
            }
            if (!gotEntry || title.trim().length() == 0) throw new Exception("订阅源中没有可用的 Release");

            Release r = new Release();
            r.name = title.trim();
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("v?\\d+(?:\\.\\d+)+").matcher(r.name);
            r.tagName = m.find() ? m.group() : r.name;
            r.htmlUrl = htmlUrl.length() > 0 ? htmlUrl : RELEASES_URL;
            r.publishedAt = updated.trim();
            r.body = stripHtml(content);
            r.apkUrl = apkDownloadUrl(r.tagName);
            r.apkName = apkAssetName(r.tagName);
            return r;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static JSONObject chooseApkAsset(JSONArray assets) {
        JSONObject fallback = null;
        for (int i = 0; i < assets.length(); i++) {
            JSONObject o = assets.optJSONObject(i);
            if (o == null) continue;
            String name = o.optString("name", "").trim();
            String lower = name.toLowerCase(Locale.ROOT);
            if (!lower.endsWith(".apk")) continue;
            if (fallback == null) fallback = o;
            if (lower.contains("dy-xuhuohua") || lower.contains("xuhuohua")) return o;
        }
        return fallback;
    }

    private static String readTagText(XmlPullParser parser) throws Exception {
        StringBuilder sb = new StringBuilder();
        int depth = parser.getDepth();
        int event = parser.next();
        while (!(event == XmlPullParser.END_TAG && parser.getDepth() == depth)) {
            if (event == XmlPullParser.TEXT) sb.append(parser.getText());
            else if (event == XmlPullParser.START_TAG) sb.append(readTagText(parser));
            if (event == XmlPullParser.END_DOCUMENT) break;
            event = parser.next();
        }
        return sb.toString();
    }

    private static String stripHtml(String html) {
        if (html == null) return "";
        String text = html.replace("\r\n", "\n").replace("\r", "\n");
        text = text.replaceAll("(?i)<br\\s*/?>", "\n");
        text = text.replaceAll("(?i)</(p|div|li|h[1-6])>", "\n");
        text = text.replaceAll("(?s)<[^>]+>", "");
        text = text.replace("&nbsp;", " ")
                .replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&#39;", "'")
                .replace("&#x27;", "'").replace("&amp;", "&");
        text = text.replaceAll("[ \\t]+", " ").replaceAll("\\n{3,}", "\n\n");
        return text.trim();
    }

    public static String versionKey(String version) {
        if (version == null) return "";
        String v = version.trim();
        if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1);
        return v;
    }

    /** 比较版本号：latest 是否比 current 新。支持 v1.1 / 1.1.0 这类写法。 */
    public static boolean isNewer(String latest, String current) {
        List<Integer> a = parseVersion(latest);
        List<Integer> b = parseVersion(current);
        int n = Math.max(a.size(), b.size());
        for (int i = 0; i < n; i++) {
            int x = i < a.size() ? a.get(i) : 0;
            int y = i < b.size() ? b.get(i) : 0;
            if (x != y) return x > y;
        }
        return false;
    }

    private static List<Integer> parseVersion(String version) {
        List<Integer> out = new ArrayList<>();
        String v = versionKey(version);
        StringBuilder num = new StringBuilder();
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c >= '0' && c <= '9') {
                num.append(c);
            } else if (num.length() > 0) {
                try { out.add(Integer.parseInt(num.toString())); } catch (Throwable ignored) {}
                num.setLength(0);
                if (out.size() >= 4) break;
            }
        }
        if (num.length() > 0 && out.size() < 4) {
            try { out.add(Integer.parseInt(num.toString())); } catch (Throwable ignored) {}
        }
        if (out.isEmpty()) out.add(0);
        return out;
    }

    public static void cacheRelease(Context ctx, Release r) {
        SharedPreferences sp = ctx.getSharedPreferences(AlarmScheduler.PREFS, Context.MODE_PRIVATE);
        sp.edit()
                .putString(KEY_LATEST_TAG, r.tagName)
                .putString(KEY_LATEST_NAME, r.name)
                .putString(KEY_LATEST_BODY, r.body)
                .putString(KEY_LATEST_URL, r.htmlUrl)
                .putString(KEY_LATEST_PUBLISHED, r.publishedAt)
                .putString(KEY_LATEST_APK_URL, r.apkUrl)
                .putString(KEY_LATEST_APK_NAME, r.apkName)
                .putLong(KEY_LATEST_APK_SIZE, r.apkSize)
                .putLong(KEY_LAST_CHECK, System.currentTimeMillis())
                .apply();
    }

    public static Release loadCachedRelease(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(AlarmScheduler.PREFS, Context.MODE_PRIVATE);
        Release r = new Release();
        r.tagName = sp.getString(KEY_LATEST_TAG, "");
        r.name = sp.getString(KEY_LATEST_NAME, "");
        r.body = sp.getString(KEY_LATEST_BODY, "");
        r.htmlUrl = sp.getString(KEY_LATEST_URL, "");
        r.publishedAt = sp.getString(KEY_LATEST_PUBLISHED, "");
        r.apkUrl = sp.getString(KEY_LATEST_APK_URL, "");
        r.apkName = sp.getString(KEY_LATEST_APK_NAME, "");
        r.apkSize = sp.getLong(KEY_LATEST_APK_SIZE, 0L);
        return r;
    }

    public static long lastCheckTime(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(AlarmScheduler.PREFS, Context.MODE_PRIVATE);
        return sp.getLong(KEY_LAST_CHECK, 0L);
    }

    public static String formatPublished(String publishedAt) {
        if (publishedAt == null) return "";
        String s = publishedAt.trim();
        if (s.length() >= 10) return s.substring(0, 10);
        return s;
    }

    /** 把 GitHub Release 的 Markdown 正文整理成适合手机阅读的纯文本。 */
    public static String cleanReleaseNotes(String body) {
        if (body == null) return "";
        String text = body.replace("\r\n", "\n").replace("\r", "\n");
        text = text.replace("**", "").replace("__", "");
        text = text.replaceAll("!\\[[^\\]]*\\]\\([^)]*\\)", "");
        text = text.replaceAll("\\[([^\\]]+)\\]\\(([^)]+)\\)", "$1");
        String[] lines = text.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        boolean lastBlank = false;
        for (String raw : lines) {
            String line = raw.trim();
            if (line.length() == 0) {
                if (!lastBlank && sb.length() > 0) sb.append('\n');
                lastBlank = true;
                continue;
            }
            if (line.startsWith("### ")) line = "◆ " + line.substring(4).trim();
            else if (line.startsWith("## ")) line = "■ " + line.substring(3).trim();
            else if (line.startsWith("# ")) line = "▎ " + line.substring(2).trim();
            else if (line.startsWith("- ") || line.startsWith("* ")) line = "• " + line.substring(2).trim();
            else if (line.matches("^\\d+\\.\\s+.*")) line = line.replaceFirst("^\\d+\\.\\s+", "· ");
            sb.append(line).append('\n');
            lastBlank = false;
        }
        return sb.toString().trim();
    }
}