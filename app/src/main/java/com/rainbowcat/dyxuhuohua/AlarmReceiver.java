package com.rainbowcat.dyxuhuohua;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

/**
 * 定时闹钟触发：校验悬浮窗权限后拉起任务页。
 */
public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            if (!Settings.canDrawOverlays(context)) {
                TaskNotifier.notifyPermission(context,
                        "请打开「显示在其他应用上层」权限，否则定时续火花无法在后台弹出任务页。点击通知前往设置。");
                return;
            }
            if (WebTaskActivity.sRunning) {
                TaskLog.append(context, "定时触发时上一个任务仍在运行，已跳过本次");
                return;
            }
            Intent task = new Intent(context, WebTaskActivity.class);
            task.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
            context.startActivity(task);
        } catch (Throwable t) {
            TaskLog.append(context, "拉起任务页失败：" + t);
            TaskNotifier.notifyResult(context, false, "续火花任务启动失败", String.valueOf(t));
        }
    }
}
