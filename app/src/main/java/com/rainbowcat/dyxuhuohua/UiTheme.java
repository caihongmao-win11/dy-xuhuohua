package com.rainbowcat.dyxuhuohua;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;

/**
 * 跨页面主题调色板：支持跟随系统（默认）、浅色、深色三种模式。
 * v1.7 起采用 SukiSU 风格：
 *  - 深色：纯黑背景 + 深灰圆角卡片 + 绿色主状态卡 / 绿色开关强调；
 *  - 浅色：浅灰绿背景 + 白色卡片 + 深绿主状态卡。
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
        public int primary, onPrimary, primaryPress, primaryTint, primaryTintPress;
        public int green, warn;
        public int switchOff, navPress, logText, pillBg, changelogBg;
        public int heroStart, heroEnd, heroBorder;
        public int heroText, heroSub, heroAccent;
        public int bannerStart, bannerEnd, bannerBorder;
        public int updateStart, updateEnd, updateBorder;
        public int qqBg, qqTint, qqBlue, heartBg;
        public int logoutBg, logoutBgPress, danger;
        public int statusGreenBg, statusWarnBg, statusErrBg, statusErrText;
        public int logBg;
        public int navUnselected, glassTop, glassMid, glassBottom, indTop, indMid, indBottom;

        private static Palette light() {
            Palette p = new Palette();
            p.bg = 0xFFF4F6F4;
            p.card = 0xFFFFFFFF;
            p.text = 0xFF111513;
            p.sub = 0xFF6B7370;
            p.hint = 0xFFA0A7A4;
            p.line = 0xFFEDEFEE;
            p.input = 0xFFF1F4F2;
            p.primary = 0xFF17A65A;
            p.onPrimary = 0xFFFFFFFF;
            p.primaryPress = 0xFF128B4A;
            p.primaryTint = 0xFFE5F6EC;
            p.primaryTintPress = 0xFFD4EFDF;
            p.green = 0xFF17A65A;
            p.warn = 0xFFD97706;
            p.switchOff = 0xFFD8DEDA;
            p.navPress = 0xFFF0F5F1;
            p.logText = 0xFF4B5563;
            p.pillBg = 0xFFF0F2F1;
            p.changelogBg = 0xFFF6F8F7;
            p.heroStart = 0xFF1FA85E;
            p.heroEnd = 0xFF157A44;
            p.heroBorder = 0xFF157A44;
            p.heroText = 0xFFFFFFFF;
            p.heroSub = 0xFFD6F5E2;
            p.heroAccent = 0xFFBDF6D4;
            p.bannerStart = 0xFFE9F8EF;
            p.bannerEnd = 0xFFF8FCFA;
            p.bannerBorder = 0xFFCFEEDD;
            p.updateStart = 0xFFE6F7ED;
            p.updateEnd = 0xFFFFFFFF;
            p.updateBorder = 0xFFCDEBD9;
            p.qqBg = 0xFFF0F7FF;
            p.qqTint = 0xFFE8F4FF;
            p.qqBlue = 0xFF1688F0;
            p.heartBg = 0xFFFFEFEC;
            p.logoutBg = 0xFFFFF1F0;
            p.logoutBgPress = 0xFFFFE1DF;
            p.danger = 0xFFD94B4B;
            p.statusGreenBg = 0xFFE4F7EC;
            p.statusWarnBg = 0xFFFFF4E5;
            p.statusErrBg = 0xFFFDECEC;
            p.statusErrText = 0xFFD64545;
            p.logBg = 0xFFFFFFFF;
            p.navUnselected = 0xFF6B7370;
            p.glassTop = 0xD9FFFFFF;
            p.glassMid = 0xCCEFF6F1;
            p.glassBottom = 0xC2E2EFE7;
            p.indTop = 0xF5E3F7EA;
            p.indMid = 0xE8D2F0DD;
            p.indBottom = 0xD9C0E8D2;
            return p;
        }

        private static Palette dark() {
            Palette p = new Palette();
            p.bg = 0xFF000000;
            p.card = 0xFF1C1C1E;
            p.text = 0xFFF5F5F7;
            p.sub = 0xFF98989F;
            p.hint = 0xFF6C6C72;
            p.line = 0xFF2A2A2D;
            p.input = 0xFF262629;
            p.primary = 0xFF4ADE80;
            p.onPrimary = 0xFF06210F;
            p.primaryPress = 0xFF36C66A;
            p.primaryTint = 0xFF123323;
            p.primaryTintPress = 0xFF1A4530;
            p.green = 0xFF4ADE80;
            p.warn = 0xFFF5B04C;
            p.switchOff = 0xFF3A3A3E;
            p.navPress = 0xFF2C2C30;
            p.logText = 0xFFC7C7CC;
            p.pillBg = 0xFF2C2C30;
            p.changelogBg = 0xFF121214;
            p.heroStart = 0xFF1F4D38;
            p.heroEnd = 0xFF0E2319;
            p.heroBorder = 0xFF2A5A43;
            p.heroText = 0xFFFFFFFF;
            p.heroSub = 0xFFA6C9B5;
            p.heroAccent = 0xFF5FE39A;
            p.bannerStart = 0xFF16271E;
            p.bannerEnd = 0xFF141416;
            p.bannerBorder = 0xFF2A4636;
            p.updateStart = 0xFF1A2B21;
            p.updateEnd = 0xFF1C1C1E;
            p.updateBorder = 0xFF2C4637;
            p.qqBg = 0xFF1B2330;
            p.qqTint = 0xFF1E314A;
            p.qqBlue = 0xFF6AAEFF;
            p.heartBg = 0xFF34201D;
            p.logoutBg = 0xFF3A1F22;
            p.logoutBgPress = 0xFF4A282C;
            p.danger = 0xFFFF7A7A;
            p.statusGreenBg = 0xFF12301F;
            p.statusWarnBg = 0xFF33270F;
            p.statusErrBg = 0xFF3A1F22;
            p.statusErrText = 0xFFFF7A7A;
            p.logBg = 0xFF121214;
            p.navUnselected = 0xFF8E8E93;
            p.glassTop = 0xE6242427;
            p.glassMid = 0xCC2A2A2D;
            p.glassBottom = 0xC22C2C30;
            p.indTop = 0xF5275039;
            p.indMid = 0xE8224631;
            p.indBottom = 0xD91D3B29;
            return p;
        }
    }

    public static int blend(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }
}
