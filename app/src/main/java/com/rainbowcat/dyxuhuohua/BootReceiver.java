package com.rainbowcat.dyxuhuohua;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/**
 * 开机、应用更新、系统时间 / 时区变化或精确闹钟权限变化后恢复下一次定时。
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            SharedPreferences sp = context.getSharedPreferences(AlarmScheduler.PREFS, Context.MODE_PRIVATE);
            if (sp.getBoolean(AlarmScheduler.KEY_ENABLED, false)) {
                AlarmScheduler.schedule(context);
            }
        } catch (Throwable ignored) {}
    }
}