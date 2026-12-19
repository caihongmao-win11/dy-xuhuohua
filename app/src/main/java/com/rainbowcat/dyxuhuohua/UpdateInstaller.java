package com.rainbowcat.dyxuhuohua;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import java.io.File;

/**
 * 应用内更新安装辅助类。
 */
public class UpdateInstaller {

    private UpdateInstaller() {}

    public static File updatesDir(Context ctx) {
        File dir = null;
        try {
            dir = new File(ctx.getExternalFilesDir(null), "updates");
        } catch (Throwable ignored) {}
        if (dir == null) dir = new File(ctx.getFilesDir(), "updates");
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
    }

    public static File apkFile(Context ctx, String tag) {
        String safe = tag == null ? "latest" : tag.trim().replaceAll("[^A-Za-z0-9._-]", "_");
        if (safe.length() == 0) safe = "latest";
        return new File(updatesDir(ctx), "dy-xuhuohua-" + safe + ".apk");
    }

    public static File apkFileForName(Context ctx, String name) {
        String safe = name == null ? "update.apk" : name.trim().replaceAll("[^A-Za-z0-9._-]", "_");
        if (safe.length() == 0) safe = "update.apk";
        if (!safe.toLowerCase(java.util.Locale.ROOT).endsWith(".apk")) safe += ".apk";
        return new File(updatesDir(ctx), safe);
    }

    public static boolean canInstall(Context ctx) {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                return ctx.getPackageManager().canRequestPackageInstalls();
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static Intent installIntent(Context ctx, File apk) {
        Uri uri = new Uri.Builder()
                .scheme("content")
                .authority(ctx.getPackageName() + UpdateFileProvider.AUTHORITY_SUFFIX)
                .appendPath(apk.getName())
                .build();
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uri, "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return i;
    }

    public static void openUnknownSourcesSettings(Context ctx) {
        Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + ctx.getPackageName()));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ctx.startActivity(i);
    }
}