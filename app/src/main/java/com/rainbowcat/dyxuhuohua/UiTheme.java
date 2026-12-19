package com.rainbowcat.dyxuhuohua;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;

/**
 * 跨页面主题调色板：支持跟随系统、浅色、深色三种模式。
 * 设置保存在 spark_prefs 的 theme_mode 键中，选择后 Activity 会重建以应用新主题。
 */
public final class UiTheme {

    public static final String MODE_SYSTEM = "system";
    public static final String MODE_LIGHT = "light";
    public static final String MODE_DARK = "dark";

    private UiTheme() {}

    public static String getMode(Context ctx) {
        String mode = ctx.getSharedPreferences(AlarmScheduler.PREFS, Context.MODE_PRIVATE)
                .getString(AlarmScheduler.KEY_THEME_MODE, MODE_SYSTEM);
        if (MODE_LIGHT.equals(mode) || MODE_DARK.equals(mode) || MODE_SYSTEM.equals(mode)) return mode;
        return MODE_SYSTEM;
    }

    public static boolean isDark(Context ctx) {
        String mode = getMode(ctx);
        if (MODE_DARK.equals(mode)) return true;
        if (MODE_LIGHT.equals(mode)) return false;
        int uiMode = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return uiMode == Configuration.UI_MODE_NIGHT_YES;
    }

    /** 必须在 Activity.onCreate 的 super.onCreate 之前调用。 */
    public static void applyActivityTheme(Activity activity) {
        try {
            activity.setTheme(isDark(activity)
                    ? android.R.style.Theme_Material_NoActionBar
                    : android.R.style.Theme_Material_Light_NoActionBar);
        } catch (Throwable ignored) {}
    }

    public static void applySystemBarIcons(Activity activity, boolean dark) {
        try {
            android.view.Window w = activity.getWindow();
            int flags = 0;
            if (!dark) {
                flags |= android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= 26) flags |= android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            w.getDecorView().setSystemUiVisibility(flags);
        } catch (Throwable ignored) {}
    }

    public static Palette palette(Context ctx) {
        return isDark(ctx) ? Palette.dark() : Palette.light();
    }

    public static final class Palette {
        public int bg, card, text, sub, hint, line, input;
        public int primary, primaryPress, primaryTint, primaryTintPress;
        public int green, warn;
        public int switchOff, navPress, logText, pillBg, changelogBg;
        public int heroStart, heroEnd, heroBorder;
        public int bannerStart, bannerEnd, bannerBorder;
        public int updateStart, updateEnd, updateBorder;
        public int qqBg, qqTint, qqBlue, heartBg;
        public int logoutBg, logoutBgPress, danger;
        public int statusGreenBg, statusWarnBg, statusErrBg, statusErrText;
        public int logBg;

        private static Palette light() {
            Palette p = new Palette();
            p.bg = 0xFFF5F6F8;
            p.card = 0xFFFFFFFF;
            p.text = 0xFF111111;
            p.sub = 0xFF7A808A;
            p.hint = 0xFFA8ADB6;
            p.line = 0xFFF0F1F4;
            p.input = 0xFFF4F5F7;
            p.primary = 0xFF3482FF;
            p.primaryPress = 0xFF2B6FE0;
            p.primaryTint = 0xFFEAF2FF;
            p.primaryTintPress = 0xFFDCE9FF;
            p.green = 0xFF1DB56C;
            p.warn = 0xFFD97706;
            p.switchOff = 0xFFD8DBE0;
            p.navPress = 0xFFF4F7FC;
            p.logText = 0xFF4B5563;
            p.pillBg = 0xFFF0F2F5;
            p.changelogBg = 0xFFF7F9FC;
            p.heroStart = 0xFFEDF5FF;
            p.heroEnd = 0xFFFFFFFF;
            p.heroBorder = 0xFFDDE9FF;
            p.bannerStart = 0xFFEAF3FF;
            p.bannerEnd = 0xFFF7FAFF;
            p.bannerBorder = 0xFFD7E6FF;
            p.updateStart = 0xFFEAF3FF;
            p.updateEnd = 0xFFFFFFFF;
            p.updateBorder = 0xFFDCE8FF;
            p.qqBg = 0xFFF0F7FF;
            p.qqTint = 0xFFE8F4FF;
            p.qqBlue = 0xFF1688F0;
            p.heartBg = 0xFFFFEFEC;
            p.logoutBg = 0xFFFFF1F0;
            p.logoutBgPress = 0xFFFFE1DF;
            p.danger = 0xFFD94B4B;
            p.statusGreenBg = 0xFFE7F8EF;
            p.statusWarnBg = 0xFFFFF4E5;
            p.statusErrBg = 0xFFFDECEC;
            p.statusErrText = 0xFFD64545;
            p.logBg = 0xFFFFFFFF;
            return p;
        }

        private static Palette dark() {
            Palette p = new Palette();
            p.bg = 0xFF0F1218;
            p.card = 0xFF1A1F28;
            p.text = 0xFFF1F4FA;
            p.sub = 0xFF9AA4B4;
            p.hint = 0xFF6E7788;
            p.line = 0xFF2A313D;
            p.input = 0xFF232A36;
            p.primary = 0xFF6CA2FF;
            p.primaryPress = 0xFF4F86EB;
            p.primaryTint = 0xFF1E2D47;
            p.primaryTintPress = 0xFF263A5C;
            p.green = 0xFF3DD68C;
            p.warn = 0xFFF0A63A;
            p.switchOff = 0xFF444D5C;
            p.navPress = 0xFF252C39;
            p.logText = 0xFFC5CDDA;
            p.pillBg = 0xFF272E3A;
            p.changelogBg = 0xFF131821;
            p.heroStart = 0xFF18243A;
            p.heroEnd = 0xFF1A1F28;
            p.heroBorder = 0xFF2A3A55;
            p.bannerStart = 0xFF17243A;
            p.bannerEnd = 0xFF1A1F28;
            p.bannerBorder = 0xFF2A3F60;
            p.updateStart = 0xFF17243A;
            p.updateEnd = 0xFF1A1F28;
            p.updateBorder = 0xFF2C405F;
            p.qqBg = 0xFF17263C;
            p.qqTint = 0xFF1C3350;
            p.qqBlue = 0xFF5CB0FF;
            p.heartBg = 0xFF382522;
            p.logoutBg = 0xFF3A2225;
            p.logoutBgPress = 0xFF4A2A2E;
            p.danger = 0xFFFF8585;
            p.statusGreenBg = 0xFF173326;
            p.statusWarnBg = 0xFF362A17;
            p.statusErrBg = 0xFF3A2225;
            p.statusErrText = 0xFFFF8585;
            p.logBg = 0xFF131821;
            return p;
        }
    }

    public static int blend(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }
}