package com.rainbowcat.dyxuhuohua;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 轻量运行日志：内存缓存 + 最近 200 行持久化到 SharedPreferences。
 */
public class TaskLog {

    private static final String PREFS = "spark_log";
    private static final String KEY_LOG = "log_text";
    private static final int MAX_CHARS = 12000;
    private static Context appCtx;
    private static String cache = null;

    private TaskLog() {}

    public static synchronized void attach(Context ctx) {
        if (ctx == null) return;
        appCtx = ctx.getApplicationContext();
        if (cache == null) {
            cache = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getString(KEY_LOG, "");
        }
    }

    private static String fmtNow() {
        return new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date());
    }

    public static synchronized void append(Context ctx, String msg) {
        if (ctx != null && appCtx == null) attach(ctx);
        String line = fmtNow() + " " + (msg == null ? "" : msg) + "\n";
        if (cache == null) cache = "";
        cache = cache + line;
        if (cache.length() > MAX_CHARS) {
            cache = cache.substring(cache.length() - MAX_CHARS);
            int nl = cache.indexOf('\n');
            if (nl > 0 && nl < 80) cache = cache.substring(nl + 1);
        }
        if (appCtx != null) {
            try {
                SharedPreferences sp = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                sp.edit().putString(KEY_LOG, cache).apply();
            } catch (Throwable ignored) {}
        }
    }

    public static synchronized String getLog() {
        if (appCtx != null && cache == null) {
            cache = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getString(KEY_LOG, "");
        }
        return cache == null ? "" : cache;
    }

    public static synchronized void clear(Context ctx) {
        cache = "";
        if (ctx != null) {
            appCtx = ctx.getApplicationContext();
            appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_LOG).apply();
        }
    }
}
