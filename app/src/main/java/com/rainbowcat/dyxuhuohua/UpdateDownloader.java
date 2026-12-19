package com.rainbowcat.dyxuhuohua;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * 应用内 APK 下载器：处理 GitHub Releases 的资源重定向，并把下载进度回调给 UI / 通知。
 */
public class UpdateDownloader {

    public interface Listener {
        void onProgress(int percent, long downloaded, long total);
        void onSuccess(File apk);
        void onError(String message);
    }

    private volatile boolean cancelled = false;
    private volatile Thread thread;
    private volatile boolean running = false;

    public boolean isRunning() {
        return running;
    }

    public void cancel() {
        cancelled = true;
        Thread t = thread;
        if (t != null) t.interrupt();
    }

    public void start(final Context ctx, final String url, final long expectedSize,
                      final File target, final Listener listener) {
        cancel();
        cancelled = false;
        running = true;
        final Context appCtx = ctx.getApplicationContext();
        thread = new Thread(new Runnable() {
            @Override public void run() {
                download(appCtx, url, expectedSize, target, listener);
            }
        }, "spark-update-download");
        thread.start();
    }

    private void download(Context ctx, String url, long expectedSize, File target, Listener listener) {
        File tmp = new File(target.getParentFile(), target.getName() + ".part");
        HttpURLConnection conn = null;
        FileOutputStream out = null;
        InputStream in = null;
        try {
            if (target.getParentFile() != null && !target.getParentFile().exists()) {
                //noinspection ResultOfMethodCallIgnored
                target.getParentFile().mkdirs();
            }
            if (tmp.exists()) {
                //noinspection ResultOfMethodCallIgnored
                tmp.delete();
            }
            String current = url;
            for (int hop = 0; hop < 7; hop++) {
                if (cancelled) return;
                URL u = new URL(current);
                conn = (HttpURLConnection) u.openConnection();
                conn.setInstanceFollowRedirects(false);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", "dy-xuhuohua-Android/" + UpdateChecker.currentVersionName(ctx));
                conn.setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive, */*");
                conn.setRequestProperty("Cache-Control", "no-cache");
                int code = conn.getResponseCode();
                if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                    String location = conn.getHeaderField("Location");
                    try { conn.disconnect(); } catch (Throwable ignored) {}
                    conn = null;
                    if (location == null || location.trim().length() == 0) {
                        throw new Exception("GitHub 下载跳转缺少地址");
                    }
                    current = new URL(u, location).toString();
                    continue;
                }
                if (code < 200 || code >= 300) {
                    throw new Exception("下载服务器返回 HTTP " + code);
                }
                break;
            }
            if (conn == null) throw new Exception("下载跳转次数过多");

            long total = conn.getContentLengthLong();
            if (total <= 0) total = expectedSize;
            in = conn.getInputStream();
            out = new FileOutputStream(tmp);
            byte[] buf = new byte[16384];
            long downloaded = 0L;
            long lastNotify = 0L;
            int n;
            while ((n = in.read(buf)) != -1) {
                if (cancelled) throw new InterruptedException("cancelled");
                out.write(buf, 0, n);
                downloaded += n;
                long now = System.currentTimeMillis();
                int pct = total > 0 ? (int) Math.min(99L, downloaded * 100L / total) : -1;
                if (now - lastNotify >= 160L || (total > 0 && downloaded >= total)) {
                    lastNotify = now;
                    if (listener != null) listener.onProgress(pct, downloaded, total);
                }
            }
            out.flush();
            try { out.close(); } catch (Throwable ignored) {}
            out = null;
            try { in.close(); } catch (Throwable ignored) {}
            in = null;
            if (total > 0 && downloaded != total) {
                throw new Exception("下载不完整（" + downloaded + "/" + total + " 字节）");
            }
            if (downloaded <= 0) throw new Exception("下载到的安装包为空");
            if (target.exists()) {
                //noinspection ResultOfMethodCallIgnored
                target.delete();
            }
            if (!tmp.renameTo(target)) throw new Exception("保存安装包失败");
            if (listener != null) listener.onProgress(100, downloaded, total > 0 ? total : downloaded);
            if (!cancelled && listener != null) listener.onSuccess(target);
        } catch (Throwable t) {
            try { if (out != null) out.close(); } catch (Throwable ignored) {}
            try { if (in != null) in.close(); } catch (Throwable ignored) {}
            if (tmp.exists()) {
                //noinspection ResultOfMethodCallIgnored
                tmp.delete();
            }
            if (!cancelled && listener != null) {
                String msg = t.getMessage();
                if (msg == null || msg.length() == 0) msg = t.getClass().getSimpleName();
                listener.onError(msg);
            }
        } finally {
            if (conn != null) {
                try { conn.disconnect(); } catch (Throwable ignored) {}
            }
            running = false;
        }
    }
}