package com.rainbowcat.dyxuhuohua;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * v1.7：火花好友列表本地存储。
 * 数据由任务运行时 shared/spark_web.js 通过 SparkBridge.onFriends(json) 回传，
 * 保存在 spark_prefs 的 friends_json / friends_time 中，供「好友」页展示。
 * 字段：name（原始昵称）、displayName（展示名，空白昵称兜底为「空白昵称好友」）、
 * days（连续火花天数）、blank（是否空白昵称）、status（pending/sending/sent/failed/skipped）、reason（失败原因）。
 */
public final class FriendStore {

    public static final String KEY_FRIENDS_JSON = "friends_json";
    public static final String KEY_FRIENDS_TIME = "friends_time";

    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_SENDING = "sending";
    public static final String STATUS_SENT = "sent";
    public static final String STATUS_FAILED = "failed";
    public static final String STATUS_SKIPPED = "skipped";

    private FriendStore() {}

    public static final class Friend {
        public String name = "";
        public String displayName = "";
        public int days = 0;
        public boolean blank = false;
        public String status = STATUS_PENDING;
        public String reason = "";

        public String label() {
            if (displayName != null && displayName.trim().length() > 0) return displayName;
            if (name != null && name.trim().length() > 0) return name;
            return blank ? "空白昵称好友" : "未命名好友";
        }

        public String initial() {
            String l = label();
            if (l.length() == 0) return "友";
            return l.substring(0, 1).toUpperCase();
        }

        public boolean isSent() { return STATUS_SENT.equals(status); }
        public boolean isFailed() { return STATUS_FAILED.equals(status); }
        public boolean isSkipped() { return STATUS_SKIPPED.equals(status); }
        public boolean isPending() { return !isSent() && !isFailed() && !isSkipped(); }
    }

    public static List<Friend> load(Context ctx) {
        List<Friend> out = new ArrayList<>();
        if (ctx == null) return out;
        SharedPreferences sp = ctx.getSharedPreferences(AlarmScheduler.PREFS, Context.MODE_PRIVATE);
        String json = sp.getString(KEY_FRIENDS_JSON, "");
        if (json == null || json.length() == 0) return out;
        try {
            JSONObject root = new JSONObject(json);
            JSONArray arr = root.optJSONArray("friends");
            if (arr == null) return out;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                Friend f = new Friend();
                f.name = o.optString("name", "");
                f.displayName = o.optString("displayName", "");
                f.days = o.optInt("days", 0);
                f.blank = o.optBoolean("blank", false);
                f.status = normalizeStatus(o.optString("status", STATUS_PENDING));
                f.reason = o.optString("reason", "");
                out.add(f);
            }
        } catch (Throwable ignored) {}
        return out;
    }

    public static long updatedAt(Context ctx) {
        if (ctx == null) return 0L;
        return ctx.getSharedPreferences(AlarmScheduler.PREFS, Context.MODE_PRIVATE)
                .getLong(KEY_FRIENDS_TIME, 0L);
    }

    /** 由 SparkBridge.onFriends 在后台线程调用：整表替换为最新一轮扫描/发送状态。 */
    public static void applyUpdate(Context ctx, String json) {
        if (ctx == null || json == null) return;
        String trimmed = json.trim();
        if (trimmed.length() == 0) return;
        try {
            JSONObject root = new JSONObject(trimmed);
            JSONArray arr = root.optJSONArray("friends");
            if (arr == null) return;
            long ts = root.optLong("ts", 0L);
            if (ts <= 0L) ts = System.currentTimeMillis();
            JSONArray clean = new JSONArray();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                JSONObject c = new JSONObject();
                c.put("name", o.optString("name", ""));
                c.put("displayName", o.optString("displayName", ""));
                c.put("days", o.optInt("days", 0));
                c.put("blank", o.optBoolean("blank", false));
                c.put("status", normalizeStatus(o.optString("status", STATUS_PENDING)));
                c.put("reason", o.optString("reason", ""));
                clean.put(c);
            }
            JSONObject out = new JSONObject();
            out.put("friends", clean);
            ctx.getSharedPreferences(AlarmScheduler.PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_FRIENDS_JSON, out.toString())
                    .putLong(KEY_FRIENDS_TIME, ts)
                    .apply();
        } catch (Throwable ignored) {}
    }

    public static void clear(Context ctx) {
        if (ctx == null) return;
        ctx.getSharedPreferences(AlarmScheduler.PREFS, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_FRIENDS_JSON)
                .remove(KEY_FRIENDS_TIME)
                .apply();
    }

    private static String normalizeStatus(String s) {
        if (STATUS_SENT.equals(s) || STATUS_FAILED.equals(s) || STATUS_SKIPPED.equals(s)
                || STATUS_SENDING.equals(s) || STATUS_PENDING.equals(s)) return s;
        return STATUS_PENDING;
    }
}
