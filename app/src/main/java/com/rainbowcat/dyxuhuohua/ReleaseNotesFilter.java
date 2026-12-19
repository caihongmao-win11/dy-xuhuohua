package com.rainbowcat.dyxuhuohua;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 把 GitHub Release 的 Markdown 正文整理成适合 App 阅读的纯文本：
 * 客户端只显示「### 新增」分节，并按平台过滤——Android 端只显示 Android 相关与双端通用内容，
 * Windows 端只显示 Windows 相关与双端通用内容。
 */
final class ReleaseNotesFilter {

    private static final int PLATFORM_ANDROID = 1;
    private static final int PLATFORM_WINDOWS = 2;
    private static final int PLATFORM_BOTH = PLATFORM_ANDROID | PLATFORM_WINDOWS;

    private static final Pattern HEADING = Pattern.compile("^(#{1,6})\\s+(.+)$");
    private static final Pattern BULLET = Pattern.compile("^(\\s*)([-*+]|\\d+\\.)\\s+(.+)$");
    private static final Pattern NUMBERED = Pattern.compile("^\\d+\\.\\s+.*");

    private static final Pattern ANDROID_HINT = Pattern.compile(
            "(?i)(?:android|安卓|手机端|(?<![a-z0-9_])apk(?![a-z0-9_]))");
    private static final Pattern WINDOWS_HINT = Pattern.compile(
            "(?i)(?:(?<![a-z0-9_/\\\\])windows(?![a-z0-9_/\\\\])"
                    + "|电脑端|桌面端|(?<![a-z0-9_])pc\\s*端"
                    + "|winforms|webview2|win[- ]?x64|(?<![a-z0-9_])exe(?![a-z0-9_]))");

    private static final class Block {
        boolean heading;
        int level;
        int platforms;
        String text;
    }

    private ReleaseNotesFilter() {
    }

    static String filter(String body, boolean forWindows) {
        if (body == null) return "";
        String text = body.replace("\r\n", "\n").replace("\r", "\n");
        if (text.trim().length() == 0) return "";

        List<Block> blocks = parseBlocks(text);
        blocks = extractNewSection(blocks);
        if (blocks.isEmpty()) return "";
        int forcedPlatform = 0;
        for (Block b : blocks) {
            if (b.heading) {
                int flags = detectPlatforms(b.text);
                if (flags == PLATFORM_ANDROID) forcedPlatform = PLATFORM_ANDROID;
                else if (flags == PLATFORM_WINDOWS) forcedPlatform = PLATFORM_WINDOWS;
                else forcedPlatform = 0;
                b.platforms = flags == 0 ? PLATFORM_BOTH : flags;
            } else if (forcedPlatform != 0) {
                b.platforms = forcedPlatform;
            } else {
                int flags = detectPlatforms(b.text);
                b.platforms = flags == 0 ? PLATFORM_BOTH : flags;
            }
        }

        int wanted = forWindows ? PLATFORM_WINDOWS : PLATFORM_ANDROID;
        boolean[] visible = new boolean[blocks.size()];
        for (int i = 0; i < blocks.size(); i++) {
            visible[i] = (blocks.get(i).platforms & wanted) != 0;
        }

        // 过滤后如果某个标题下面已经没有任何内容，就把这个空标题一并隐藏。
        for (int i = 0; i < blocks.size(); i++) {
            if (!visible[i] || !blocks.get(i).heading) continue;
            int level = blocks.get(i).level;
            boolean hasContent = false;
            for (int j = i + 1; j < blocks.size(); j++) {
                Block next = blocks.get(j);
                if (next.heading && next.level <= level) break;
                if (visible[j] && !next.heading) {
                    hasContent = true;
                    break;
                }
            }
            if (!hasContent) visible[i] = false;
        }

        StringBuilder out = new StringBuilder();
        boolean previousWasHeading = false;
        for (int i = 0; i < blocks.size(); i++) {
            if (!visible[i]) continue;
            Block b = blocks.get(i);
            String formatted = b.heading ? formatHeading(b.text) : formatContent(b.text);
            if (formatted.length() == 0) continue;
            if (out.length() > 0 && (b.heading || previousWasHeading)) out.append('\n');
            out.append(formatted).append('\n');
            previousWasHeading = b.heading;
        }
        return out.toString().trim();
    }

    private static List<Block> extractNewSection(List<Block> blocks) {
        int start = -1;
        int level = 0;
        for (int i = 0; i < blocks.size(); i++) {
            Block b = blocks.get(i);
            if (!b.heading) continue;
            Matcher hm = HEADING.matcher(b.text.trim());
            if (!hm.matches()) continue;
            String title = cleanupInline(hm.group(2).trim()).trim();
            while (title.endsWith("：") || title.endsWith(":")) {
                title = title.substring(0, title.length() - 1).trim();
            }
            if (title.matches("新增(功能)?")) {
                start = i;
                level = b.level;
                break;
            }
        }
        List<Block> result = new ArrayList<>();
        if (start < 0) return result;
        result.add(blocks.get(start));
        for (int i = start + 1; i < blocks.size(); i++) {
            Block b = blocks.get(i);
            if (b.heading && b.level <= level) break;
            result.add(b);
        }
        return result;
    }

    private static List<Block> parseBlocks(String text) {
        String[] lines = text.split("\n", -1);
        List<Block> blocks = new ArrayList<>();
        int i = 0;
        while (i < lines.length) {
            String raw = lines[i];
            String trimmed = raw.trim();
            if (trimmed.length() == 0) {
                i++;
                continue;
            }
            if (HEADING.matcher(trimmed).matches()) {
                Block b = new Block();
                b.heading = true;
                Matcher hm = HEADING.matcher(trimmed);
                if (hm.matches()) b.level = hm.group(1).length();
                b.text = trimmed;
                blocks.add(b);
                i++;
                continue;
            }
            Matcher bullet = BULLET.matcher(raw);
            if (bullet.matches()) {
                int indent = bullet.group(1).length();
                StringBuilder blockText = new StringBuilder(raw);
                i++;
                while (i < lines.length) {
                    String next = lines[i];
                    String nextTrim = next.trim();
                    if (nextTrim.length() == 0) break;
                    if (HEADING.matcher(nextTrim).matches()) break;
                    Matcher nextBullet = BULLET.matcher(next);
                    if (nextBullet.matches() && nextBullet.group(1).length() <= indent) break;
                    blockText.append('\n').append(next);
                    i++;
                }
                Block b = new Block();
                b.text = blockText.toString();
                blocks.add(b);
                continue;
            }

            StringBuilder paragraph = new StringBuilder(raw);
            i++;
            while (i < lines.length) {
                String next = lines[i];
                String nextTrim = next.trim();
                if (nextTrim.length() == 0) break;
                if (HEADING.matcher(nextTrim).matches()) break;
                if (BULLET.matcher(next).matches()) break;
                paragraph.append('\n').append(next);
                i++;
            }
            Block b = new Block();
            b.text = paragraph.toString();
            blocks.add(b);
        }
        return blocks;
    }

    private static int detectPlatforms(String raw) {
        if (raw == null) return 0;
        // 列表项/安装包条目的首行已经明确平台时，以首行为准，避免嵌套说明里的
        // “与 Android 同仓库发布”等字样把 Windows 安装包误判成双端内容。
        String[] lines = raw.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        for (String line : lines) {
            if (line.trim().length() == 0) continue;
            int firstFlags = detectPlatformsLine(line);
            if (firstFlags != 0) return firstFlags;
            break;
        }
        return detectPlatformsLine(raw.replace('\n', ' '));
    }

    private static int detectPlatformsLine(String raw) {
        String text = raw.replace("**", " ").replace("__", " ");
        boolean android = ANDROID_HINT.matcher(text).find();
        boolean windows = WINDOWS_HINT.matcher(text).find();
        int flags = 0;
        if (android) flags |= PLATFORM_ANDROID;
        if (windows) flags |= PLATFORM_WINDOWS;
        return flags;
    }

    private static String formatHeading(String line) {
        String trimmed = line.trim();
        Matcher m = HEADING.matcher(trimmed);
        if (!m.matches()) return trimmed;
        int level = m.group(1).length();
        String title = cleanupInline(m.group(2).trim());
        if (level <= 1) return "▎ " + title;
        if (level == 2) return "■ " + title;
        if (level == 3) return "◆ " + title;
        return "· " + title;
    }

    private static String formatContent(String blockText) {
        String cleaned = cleanupInline(blockText);
        String[] lines = cleaned.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        for (String raw : lines) {
            String trim = raw.trim();
            if (trim.length() == 0) continue;
            int indent = 0;
            for (int k = 0; k < raw.length() && Character.isWhitespace(raw.charAt(k)); k++) indent++;
            String prefix = indent >= 2 ? "  " : "";
            Matcher bullet = BULLET.matcher(raw);
            if (bullet.matches()) {
                String marker = bullet.group(2).matches("\\d+\\.") ? "· " : "• ";
                sb.append(prefix).append(marker).append(bullet.group(3).trim()).append('\n');
            } else if (NUMBERED.matcher(trim).matches()) {
                sb.append(prefix).append("· ").append(trim.replaceFirst("^\\d+\\.\\s+", "")).append('\n');
            } else {
                sb.append(trim).append('\n');
            }
        }
        return sb.toString().trim();
    }

    private static String cleanupInline(String text) {
        String t = text == null ? "" : text;
        t = t.replace("**", "").replace("__", "");
        t = t.replaceAll("!\\[[^\\]]*\\]\\([^)]*\\)", "");
        t = t.replaceAll("\\[([^\\]]+)\\]\\([^)]+\\)", "$1");
        return t;
    }
}