package com.rainbowcat.dyxuhuohua;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Collections;

/**
 * 任务通知：
 * - 旧版 Android 使用普通进度通知（setProgress）
 * - Android 16+ 在系统支持且允许时叠加原生 ProgressStyle + Live Updates 请求，
 *   HyperOS 支持原生映射时即可显示在超级岛；不允许或不支持时自动保持普通通知。
 */
public class TaskNotifier {

    private static final String CHANNEL_ID = "spark_result_channel";
    private static final String PROGRESS_CHANNEL_ID = "spark_progress_channel";
    private static final int NOTIFY_ID = 3001;
    private static final int PROGRESS_ID = 3003;

    private TaskNotifier() {}

    private static void ensureChannel(Context ctx) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "续火花结果",
                        NotificationManager.IMPORTANCE_DEFAULT);
                ch.setDescription("续火花任务执行结果通知");
                nm.createNotificationChannel(ch);
            }
        }
    }

    private static void ensureProgressChannel(Context ctx) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (nm.getNotificationChannel(PROGRESS_CHANNEL_ID) == null) {
                NotificationChannel ch = new NotificationChannel(PROGRESS_CHANNEL_ID, "任务进度",
                        NotificationManager.IMPORTANCE_LOW);
                ch.setDescription("续火花与安装包下载的后台进度通知");
                ch.setShowBadge(false);
                ch.enableVibration(false);
                ch.setSound(null, null);
                nm.createNotificationChannel(ch);
            }
        }
    }

    private static PendingIntent mainPendingIntent(Context ctx) {
        Intent i = new Intent(ctx, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(ctx, 3002, i, flags);
    }

    /** Android 16+：检查是否有权限发布 promoted ongoing（Live Updates）通知。 */
    public static boolean canPostPromotedNotifications(Context ctx) {
        if (Build.VERSION.SDK_INT < 36) return false;
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return false;
            Object result = nm.getClass().getMethod("canPostPromotedNotifications").invoke(nm);
            return Boolean.TRUE.equals(result);
        } catch (Throwable t) {
            return false;
        }
    }

    /** 用反射调用 Android 16+ 的 Notification.ProgressStyle，保持 compileSdk 34 兼容。 */
    private static void applyLiveProgressStyle(Notification.Builder b, int percent) {
        if (Build.VERSION.SDK_INT < 36) return;
        try {
            Class<?> segmentCls = Class.forName("android.app.Notification$ProgressStyle$Segment");
            Object segment = segmentCls.getConstructor(int.class).newInstance(100);
            try {
                segmentCls.getMethod("setColor", int.class).invoke(segment, 0xFF3482FF);
            } catch (Throwable ignored) {}
            Class<?> styleCls = Class.forName("android.app.Notification$ProgressStyle");
            Object style = styleCls.getConstructor().newInstance();
            try {
                styleCls.getMethod("setStyledByProgress", boolean.class).invoke(style, false);
            } catch (Throwable ignored) {}
            styleCls.getMethod("setProgressSegments", java.util.List.class)
                    .invoke(style, Collections.singletonList(segment));
            styleCls.getMethod("setProgress", int.class).invoke(style, Math.max(0, Math.min(100, percent)));
            b.setStyle((Notification.Style) style);
        } catch (Throwable ignored) {}
    }

    private static void requestPromotionIfAllowed(Context ctx, Notification.Builder b, int percent) {
        if (Build.VERSION.SDK_INT < 36) return;
        try {
            if (canPostPromotedNotifications(ctx)) {
                Notification.Builder.class
                        .getMethod("setRequestPromotedOngoing", boolean.class)
                        .invoke(b, true);
            }
        } catch (Throwable ignored) {}
        try {
            Notification.Builder.class
                    .getMethod("setShortCriticalText", String.class)
                    .invoke(b, Math.max(0, Math.min(100, percent)) + "%");
        } catch (Throwable ignored) {}
    }

    /**
     * 显示 / 更新进行中的任务进度通知。
     * 同一个 PROGRESS_ID 会原地更新，不会不断堆叠通知。
     */
    public static void notifyProgress(Context ctx, String title, String text, int percent, boolean indeterminate) {
        if (ctx == null) return;
        try {
            ensureProgressChannel(ctx);
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            int p = Math.max(0, Math.min(100, percent));
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                b = new Notification.Builder(ctx, PROGRESS_CHANNEL_ID);
            } else {
                b = new Notification.Builder(ctx);
            }
            b.setSmallIcon(android.R.drawable.stat_sys_download)
                    .setContentTitle(title == null ? "正在续火花" : title)
                    .setContentText(text == null ? "" : text)
                    .setSubText("续火花助手")
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setAutoCancel(false)
                    .setShowWhen(false)
                    .setCategory(Notification.CATEGORY_PROGRESS)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setContentIntent(mainPendingIntent(ctx));
            if (indeterminate) {
                b.setProgress(0, 0, true);
            } else {
                b.setProgress(100, p, false);
                if (Build.VERSION.SDK_INT >= 36) {
                    applyLiveProgressStyle(b, p);
                    requestPromotionIfAllowed(ctx, b, p);
                }
            }
            nm.notify(PROGRESS_ID, b.build());
        } catch (Throwable ignored) {}
    }

    public static void cancelProgress(Context ctx) {
        if (ctx == null) return;
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(PROGRESS_ID);
        } catch (Throwable ignored) {}
    }

    public static void notifyResult(Context ctx, boolean success, String title, String message) {
        if (ctx == null) return;
        cancelProgress(ctx);
        try {
            ensureChannel(ctx);
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                b = new Notification.Builder(ctx, CHANNEL_ID);
            } else {
                b = new Notification.Builder(ctx);
            }
            b.setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle(title == null ? (success ? "续火花成功" : "续火花失败") : title)
                    .setContentText(message == null ? "" : message)
                    .setStyle(new Notification.BigTextStyle().bigText(message == null ? "" : message))
                    .setAutoCancel(true)
                    .setContentIntent(mainPendingIntent(ctx));
            nm.notify(NOTIFY_ID, b.build());
        } catch (Throwable ignored) {}
    }

    public static boolean areNotificationsEnabled(Context ctx) {
        if (ctx == null) return false;
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            return nm == null || nm.areNotificationsEnabled();
        } catch (Throwable t) {
            return false;
        }
    }

    public static void notifyPermission(Context ctx, String message) {
        notifyResult(ctx, false, "续火花需要悬浮窗权限", message);
    }
}