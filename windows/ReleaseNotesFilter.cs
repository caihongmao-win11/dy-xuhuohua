using System.Text;
using System.Text.RegularExpressions;

namespace DyXuhuohua.Windows;

/// <summary>
/// 整理 GitHub Release 的 Markdown 正文：客户端只显示「### 新增」分节，
/// 并按平台过滤：Windows 端只保留 Windows 相关与双端通用内容，隐藏 Android 专属条目。
/// </summary>
internal static class ReleaseNotesFilter
{
    private const int PlatformAndroid = 1;
    private const int PlatformWindows = 2;
    private const int PlatformBoth = PlatformAndroid | PlatformWindows;

    private static readonly Regex HeadingRe = new(@"^(#{1,6})\s+(.+)$");
    private static readonly Regex BulletRe = new(@"^(\s*)([-*+]|\d+\.)\s+(.+)$");
    private static readonly Regex NumberedRe = new(@"^\d+\.\s+.*$");
    private static readonly Regex InlineImageRe = new(@"!\[[^\]]*\]\([^)]*\)");
    private static readonly Regex InlineLinkRe = new(@"\[([^\]]+)\]\([^)]+\)");

    private static readonly Regex AndroidHintRe = new(
        @"(?:android|安卓|手机端|(?<![a-z0-9_])apk(?![a-z0-9_]))",
        RegexOptions.IgnoreCase | RegexOptions.CultureInvariant);

    private static readonly Regex WindowsHintRe = new(
        @"(?:(?<![a-z0-9_/\\])windows(?![a-z0-9_/\\])|电脑端|桌面端|(?<![a-z0-9_])pc\s*端|winforms|webview2|win[- ]?x64|(?<![a-z0-9_])exe(?![a-z0-9_]))",
        RegexOptions.IgnoreCase | RegexOptions.CultureInvariant);

    private sealed class Block
    {
        public bool Heading;
        public int Level;
        public int Platforms;
        public string Text = "";
    }

    public static string Filter(string body)
    {
        if (string.IsNullOrWhiteSpace(body)) return "";
        string text = body.Replace("\r\n", "\n").Replace('\r', '\n');
        if (text.Trim().Length == 0) return "";

        List<Block> blocks = ParseBlocks(text);
        blocks = ExtractNewSection(blocks);
        if (blocks.Count == 0) return "";
        int forcedPlatform = 0;
        foreach (Block block in blocks)
        {
            if (block.Heading)
            {
                int flags = DetectPlatforms(block.Text);
                forcedPlatform = flags == PlatformAndroid ? PlatformAndroid
                    : flags == PlatformWindows ? PlatformWindows : 0;
                block.Platforms = flags == 0 ? PlatformBoth : flags;
            }
            else if (forcedPlatform != 0)
            {
                block.Platforms = forcedPlatform;
            }
            else
            {
                int flags = DetectPlatforms(block.Text);
                block.Platforms = flags == 0 ? PlatformBoth : flags;
            }
        }

        const int wanted = PlatformWindows;
        bool[] visible = new bool[blocks.Count];
        for (int i = 0; i < blocks.Count; i++)
            visible[i] = (blocks[i].Platforms & wanted) != 0;

        // 过滤后没有内容的标题一并隐藏，避免只看到空章节。
        for (int i = 0; i < blocks.Count; i++)
        {
            if (!visible[i] || !blocks[i].Heading) continue;
            int level = blocks[i].Level;
            bool hasContent = false;
            for (int j = i + 1; j < blocks.Count; j++)
            {
                Block next = blocks[j];
                if (next.Heading && next.Level <= level) break;
                if (visible[j] && !next.Heading)
                {
                    hasContent = true;
                    break;
                }
            }
            if (!hasContent) visible[i] = false;
        }

        StringBuilder output = new();
        bool previousWasHeading = false;
        for (int i = 0; i < blocks.Count; i++)
        {
            if (!visible[i]) continue;
            Block block = blocks[i];
            string formatted = block.Heading ? FormatHeading(block.Text) : FormatContent(block.Text);
            if (formatted.Length == 0) continue;
            if (output.Length > 0 && (block.Heading || previousWasHeading)) output.Append('\n');
            output.Append(formatted).Append('\n');
            previousWasHeading = block.Heading;
        }
        return output.ToString().Trim();
    }

    private static List<Block> ExtractNewSection(List<Block> blocks)
    {
        int start = -1;
        int level = 0;
        for (int i = 0; i < blocks.Count; i++)
        {
            if (!blocks[i].Heading) continue;
            Match hm = HeadingRe.Match(blocks[i].Text.Trim());
            if (!hm.Success) continue;
            string title = CleanupInline(hm.Groups[2].Value).Trim().Trim('：', ':');
            if (Regex.IsMatch(title, @"^新增(?:功能)?$"))
            {
                start = i;
                level = blocks[i].Level;
                break;
            }
        }
        List<Block> result = new();
        if (start < 0) return result;
        result.Add(blocks[start]);
        for (int i = start + 1; i < blocks.Count; i++)
        {
            if (blocks[i].Heading && blocks[i].Level <= level) break;
            result.Add(blocks[i]);
        }
        return result;
    }

    private static List<Block> ParseBlocks(string text)
    {
        string[] lines = text.Split('\n');
        List<Block> blocks = new();
        int i = 0;
        while (i < lines.Length)
        {
            string raw = lines[i];
            string trimmed = raw.Trim();
            if (trimmed.Length == 0)
            {
                i++;
                continue;
            }
            if (HeadingRe.IsMatch(trimmed))
            {
                Match hm = HeadingRe.Match(trimmed);
                blocks.Add(new Block
                {
                    Heading = true,
                    Level = hm.Groups[1].Value.Length,
                    Text = trimmed
                });
                i++;
                continue;
            }

            Match bullet = BulletRe.Match(raw);
            if (bullet.Success)
            {
                int indent = bullet.Groups[1].Value.Length;
                StringBuilder blockText = new(raw);
                i++;
                while (i < lines.Length)
                {
                    string next = lines[i];
                    string nextTrim = next.Trim();
                    if (nextTrim.Length == 0) break;
                    if (HeadingRe.IsMatch(nextTrim)) break;
                    Match nextBullet = BulletRe.Match(next);
                    if (nextBullet.Success && nextBullet.Groups[1].Value.Length <= indent) break;
                    blockText.Append('\n').Append(next);
                    i++;
                }
                blocks.Add(new Block { Text = blockText.ToString() });
                continue;
            }

            StringBuilder paragraph = new(raw);
            i++;
            while (i < lines.Length)
            {
                string next = lines[i];
                string nextTrim = next.Trim();
                if (nextTrim.Length == 0) break;
                if (HeadingRe.IsMatch(nextTrim)) break;
                if (BulletRe.IsMatch(next)) break;
                paragraph.Append('\n').Append(next);
                i++;
            }
            blocks.Add(new Block { Text = paragraph.ToString() });
        }
        return blocks;
    }

    private static int DetectPlatforms(string raw)
    {
        if (string.IsNullOrEmpty(raw)) return 0;
        // 首行已经明确平台时以首行为准，避免安装包嵌套说明中的
        // “与 Android 同仓库发布”把 Windows 安装包误判成双端内容。
        foreach (string line in raw.Replace("\r\n", "\n").Replace('\r', '\n').Split('\n'))
        {
            if (line.Trim().Length == 0) continue;
            int firstFlags = DetectPlatformsLine(line);
            if (firstFlags != 0) return firstFlags;
            break;
        }
        return DetectPlatformsLine(raw.Replace('\n', ' '));
    }

    private static int DetectPlatformsLine(string raw)
    {
        string text = raw.Replace("**", " ").Replace("__", " ");
        bool android = AndroidHintRe.IsMatch(text);
        bool windows = WindowsHintRe.IsMatch(text);
        int flags = 0;
        if (android) flags |= PlatformAndroid;
        if (windows) flags |= PlatformWindows;
        return flags;
    }

    private static string FormatHeading(string line)
    {
        string trimmed = line.Trim();
        Match match = HeadingRe.Match(trimmed);
        if (!match.Success) return trimmed;
        int level = match.Groups[1].Value.Length;
        string title = CleanupInline(match.Groups[2].Value.Trim());
        if (level <= 1) return "▎ " + title;
        if (level == 2) return "■ " + title;
        if (level == 3) return "◆ " + title;
        return "· " + title;
    }

    private static string FormatContent(string blockText)
    {
        string cleaned = CleanupInline(blockText);
        StringBuilder sb = new();
        foreach (string raw in cleaned.Split('\n'))
        {
            string trimmed = raw.Trim();
            if (trimmed.Length == 0) continue;
            int indent = 0;
            while (indent < raw.Length && char.IsWhiteSpace(raw[indent])) indent++;
            string prefix = indent >= 2 ? "  " : "";
            Match bullet = BulletRe.Match(raw);
            if (bullet.Success)
            {
                bool numbered = bullet.Groups[2].Value.EndsWith('.');
                sb.Append(prefix)
                    .Append(numbered ? "· " : "• ")
                    .Append(bullet.Groups[3].Value.Trim())
                    .Append('\n');
            }
            else if (NumberedRe.IsMatch(trimmed))
            {
                sb.Append(prefix).Append("· ")
                    .Append(Regex.Replace(trimmed, @"^\d+\.\s+", ""))
                    .Append('\n');
            }
            else
            {
                sb.Append(trimmed).Append('\n');
            }
        }
        return sb.ToString().Trim();
    }

    private static string CleanupInline(string text)
    {
        string value = text ?? "";
        value = value.Replace("**", "").Replace("__", "");
        value = InlineImageRe.Replace(value, "");
        value = InlineLinkRe.Replace(value, "$1");
        return value;
    }
}