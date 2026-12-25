package com.rainbowcat.dyxuhuohua;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.Calendar;
import java.util.Random;

/**
 * 负责计算下一次触发时间并注册 AlarmManager 定时。
 * 触发时会先预排下一次，开机 / 更新时间 / 时区或精确闹钟权限变化后也会重新注册。
 */
public class AlarmScheduler {

    public static final String PREFS = "spark_prefs";
    public static final String KEY_ENABLED = "enabled";
    public static final String KEY_FRIEND = "friend";
    public static final String KEY_MESSAGES = "messages";
    public static final String KEY_HOUR = "hour";
    public static final String KEY_MINUTE = "minute";
    public static final String KEY_JITTER = "jitter";
    public static final String KEY_NEXT = "next_trigger";
    public static final String KEY_LAST_RESULT = "last_result";
    public static final String KEY_LAST_TIME = "last_time";
    public static final String KEY_API_KEY = "api_key";
    public static final String KEY_API_URL = "api_url";
    public static final String KEY_API_MODEL = "api_model";
    public static final String KEY_FRIEND_COUNT = "friend_count";
    public static final String KEY_SEND_GAP = "send_gap_ms";
    public static final String KEY_GLASS_NAV = "glass_nav_enabled";
    public static final String KEY_THEME_MODE = "theme_mode";

    public static final String DEFAULT_MESSAGES = "今天也来续个火花🔥\n打卡～\n别忘了我们的火花🔥\n在忙啥呢\n滴，今日份续火花";
    public static final String DEFAULT_API_URL = "https://api.deepseek.com/chat/completions";
    public static final String DEFAULT_API_MODEL = "deepseek-chat";

    private static final int REQUEST_CODE = 2001;
    private static final long DAY_MS = 24L * 60L * 60L * 1000L;

    public static long computeNextTrigger(SharedPreferences sp, long now) {
        int hour = sp.getInt(KEY_HOUR, 9);
        int minute = sp.getInt(KEY_MINUTE, 0);
        int jitter = sp.getInt(KEY_JITTER, 15);
        if (hour < 0 || hour > 23) hour = 9;
        if (minute < 0 || minute > 59) minute = 0;
        if (jitter < 0) jitter = 0;
        if (jitter > 180) jitter = 180;

        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(now);
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long base = cal.getTimeInMillis();
        long candidate = base + (jitter > 0 ? new Random().nextInt(jitter + 1) * 60000L : 0L);
        if (candidate <= now + 5000L) {
            base += DAY_MS;
            candidate = base + (jitter > 0 ? new Random().nextInt(jitter + 1) * 60000L : 0L);
        }
        return candidate;
    }

    public static void schedule(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!sp.getBoolean(KEY_ENABLED, false)) {
            cancel(ctx);
            return;
        }
        long now = System.currentTimeMillis();
        long triggerAt = computeNextTrigger(sp, now);
        applyAlarm(ctx, triggerAt);
    }

    private static void applyAlarm(Context ctx, long triggerAt) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit().putLong(KEY_NEXT, triggerAt).apply();

        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent realPi = buildPendingIntent(ctx);
        try {
            boolean canExact = true;
            if (Build.VERSION.SDK_INT >= 31) {
                canExact = am.canScheduleExactAlarms();
            }
            if (canExact) {
                if (Build.VERSION.SDK_INT >= 23) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, realPi);
                } else {
                    am.setExact(AlarmManager.RTC_WAKEUP, triggerAt, realPi);
                }
            } else {
                if (Build.VERSION.SDK_INT >= 23) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, realPi);
                } else {
                    am.set(AlarmManager.RTC_WAKEUP, triggerAt, realPi);
                }
            }
        } catch (Throwable t) {
            try {
                if (Build.VERSION.SDK_INT >= 23) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, realPi);
                } else {
                    am.set(AlarmManager.RTC_WAKEUP, triggerAt, realPi);
                }
            } catch (Throwable ignored) {}
        }
    }

    private static Intent alarmIntent(Context ctx) {
        Intent i = new Intent(ctx, AlarmReceiver.class);
        i.setAction("com.rainbowcat.dyxuhuohua.ACTION_RUN_TASK");
        return i;
    }

    private static PendingIntent buildPendingIntent(Context ctx) {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(ctx, REQUEST_CODE, alarmIntent(ctx), flags);
    }

    public static void cancel(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit().remove(KEY_NEXT).apply();
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        try {
            PendingIntent pi = buildPendingIntent(ctx);
            am.cancel(pi);
            pi.cancel();
        } catch (Throwable ignored) {}
    }

    /** 闹钟刚触发时立刻预排下一天，避免任务页异常、权限缺失或跳过时定时链断掉。 */
    public static void scheduleNextAfterTrigger(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!sp.getBoolean(KEY_ENABLED, false)) return;
        long triggerAt = computeNextTrigger(sp, System.currentTimeMillis() + 1000L);
        applyAlarm(ctx, triggerAt);
    }

    /** 任务结束后调用：如果仍然启用，就把下一次触发时间顺延到明天。 */
    public static void scheduleNextAfterTask(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!sp.getBoolean(KEY_ENABLED, false)) return;
        long triggerAt = computeNextTrigger(sp, System.currentTimeMillis() + 1000L);
        applyAlarm(ctx, triggerAt);
    }
}