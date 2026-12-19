package com.rainbowcat.dyxuhuohua;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * 通过 OpenAI 兼容的 /chat/completions 接口生成每日续火花文案。
 * 仅使用 HttpURLConnection + 系统自带 org.json，无第三方依赖。
 */
public class AiMessageGenerator {

    private static final int CONNECT_TIMEOUT_MS = 12000;
    private static final int READ_TIMEOUT_MS = 25000;

    private AiMessageGenerator() {
    }

    /**
     * 规范化 API 地址：支持填写 base 地址（如 https://api.deepseek.com）、/v1 地址
     * 或完整的 /chat/completions 地址。
     */
    public static String normalizeEndpoint(String raw) {
        String u = raw == null ? "" : raw.trim();
        if (u.length() == 0) u = AlarmScheduler.DEFAULT_API_URL;
        if (!u.startsWith("http://") && !u.startsWith("https://")) {
            if (u.contains("://")) {
                throw new IllegalArgumentException("API 地址只支持 http 或 https");
            }
            u = "https://" + u;
        }
        while (u.endsWith("/")) {
            u = u.substring(0, u.length() - 1);
        }
        String lower = u.toLowerCase(Locale.US);
        if (!lower.endsWith("/chat/completions")) {
            if (lower.endsWith("/v1")) {
                u = u + "/chat/completions";
            } else {
                u = u + "/v1/chat/completions";
            }
        }
        return u;
    }

    public static String generate(String friend, String apiKey, String apiUrl, String model) throws Exception {
        String key = apiKey == null ? "" : apiKey.trim();
        if (key.length() == 0) {
            throw new IllegalArgumentException("未填写 API Key");
        }
        String urlStr = normalizeEndpoint(apiUrl);
        String modelName = (model == null || model.trim().length() == 0)
                ? AlarmScheduler.DEFAULT_API_MODEL : model.trim();
        String friendName = (friend == null || friend.trim().length() == 0) ? "" : friend.trim();
        if ("好友".equals(friendName)) friendName = "";

        JSONArray messages = new JSONArray();

        JSONObject sys = new JSONObject();
        sys.put("role", "system");
        sys.put("content", "你是一个抖音聊天文案助手。请生成一条发给好友的日常问候或续火花文案。"
                + "要求：只输出这一条文案本身，不超过25个字，口语化、自然、积极，不要加引号、不要解释、不要分点。");
        messages.put(sys);

        JSONObject user = new JSONObject();
        user.put("role", "user");
        user.put("content", (friendName.length() > 0 ? "好友昵称：" + friendName + "。" : "")
                + "请写一条今天发给好友的续火花消息。");
        messages.put(user);

        JSONObject body = new JSONObject();
        body.put("model", modelName);
        body.put("messages", messages);
        body.put("temperature", 0.9);
        body.put("max_tokens", 60);
        body.put("stream", false);

        byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + key);
            OutputStream os = conn.getOutputStream();
            try {
                os.write(payload);
                os.flush();
            } finally {
                try { os.close(); } catch (Throwable ignored) {}
            }

            int code = conn.getResponseCode();
            InputStream in = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
            String resp = readAll(in);
            if (code < 200 || code >= 300) {
                String detail = "";
                try {
                    JSONObject err = new JSONObject(resp);
                    JSONObject e = err.optJSONObject("error");
                    detail = e != null ? e.optString("message", "") : err.optString("message", "");
                } catch (Throwable ignored) {}
                if (detail == null || detail.length() == 0) detail = resp;
                if (detail != null && detail.length() > 160) detail = detail.substring(0, 160);
                throw new IllegalStateException("接口返回 HTTP " + code + (detail.length() > 0 ? "：" + detail : ""));
            }

            JSONObject root = new JSONObject(resp);
            JSONArray choices = root.optJSONArray("choices");
            if (choices == null || choices.length() == 0) {
                throw new IllegalStateException("接口未返回文案内容");
            }
            JSONObject first = choices.optJSONObject(0);
            JSONObject msg = first == null ? null : first.optJSONObject("message");
            String content = msg == null ? "" : msg.optString("content", "");
            content = cleanText(content);
            if (content.length() == 0) {
                throw new IllegalStateException("接口返回的文案为空");
            }
            return content;
        } finally {
            if (conn != null) {
                try { conn.disconnect(); } catch (Throwable ignored) {}
            }
        }
    }

    private static String readAll(InputStream in) throws Exception {
        if (in == null) return "";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        } finally {
            try { in.close(); } catch (Throwable ignored) {}
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private static String cleanText(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        while (s.length() > 1 && (s.startsWith("\"") || s.startsWith("“") || s.startsWith("'"))
                && (s.endsWith("\"") || s.endsWith("”") || s.endsWith("'"))) {
            s = s.substring(1, s.length() - 1).trim();
        }
        s = s.replace("\r", " ").replace("\n", " ").trim();
        if (s.length() > 50) s = s.substring(0, 50);
        return s;
    }

    public static String describeError(Throwable t) {
        if (t == null) return "未知错误";
        if (t instanceof IllegalArgumentException) {
            String m = t.getMessage();
            return m == null || m.length() == 0 ? "API 配置不正确" : m;
        }
        if (t instanceof UnknownHostException) {
            return "无法解析接口域名，请检查 API 地址或网络";
        }
        if (t instanceof SocketTimeoutException) {
            return "请求超时，请检查网络后重试";
        }
        String m = t.getMessage();
        if (m == null || m.length() == 0) m = t.getClass().getSimpleName();
        return m;
    }
}
