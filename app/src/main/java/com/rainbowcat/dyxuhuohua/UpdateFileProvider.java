package com.rainbowcat.dyxuhuohua;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * 只读文件提供者：把应用私有目录里的更新 APK 通过 content:// URI 共享给系统安装器。
 */
public class UpdateFileProvider extends ContentProvider {

    public static final String AUTHORITY_SUFFIX = ".updates";

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) throw new SecurityException("更新文件仅支持只读访问");
        Context ctx = getContext();
        if (ctx == null) throw new FileNotFoundException("上下文不可用");
        String name = uri == null ? null : uri.getLastPathSegment();
        if (name == null || name.length() == 0 || name.contains("/") || name.contains("..")) {
            throw new FileNotFoundException("文件名无效");
        }
        File file = new File(UpdateInstaller.updatesDir(ctx), name);
        if (!file.exists() || !file.isFile()) throw new FileNotFoundException("更新包不存在");
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public String getType(Uri uri) {
        return "application/vnd.android.package-archive";
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}