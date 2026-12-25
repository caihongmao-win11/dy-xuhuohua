using System.Text;
using System.Text.Json;

namespace DyXuhuohua.Windows;

/// <summary>本地好友记录（结构与 Android 端 FriendStore 对齐）。</summary>
internal sealed class FriendRecord
{
    public string Name { get; set; } = "";
    public string DisplayName { get; set; } = "";
    public int Days { get; set; } = 0;
    public bool Blank { get; set; } = false;
    public string Status { get; set; } = "pending";
    public string Reason { get; set; } = "";

    public string Label()
    {
        string n = string.IsNullOrWhiteSpace(DisplayName) ? (Name ?? "") : DisplayName;
        n = (n ?? "").Trim();
        if (n.Length == 0) return "（空白昵称）";
        return n;
    }

    public string Initial()
    {
        string n = Label();
        if (n.StartsWith("（", StringComparison.Ordinal)) return "火";
        return n.Substring(0, 1).ToUpperInvariant();
    }

    public bool IsSent => string.Equals(Status, "sent", StringComparison.OrdinalIgnoreCase);
    public bool IsFailed => string.Equals(Status, "failed", StringComparison.OrdinalIgnoreCase);
    public bool IsSkipped => string.Equals(Status, "skipped", StringComparison.OrdinalIgnoreCase);
    public bool IsPending => !IsSent && !IsFailed && !IsSkipped;
}

internal sealed class SkippedGroup
{
    public string Name { get; set; } = "";
    public int Days { get; set; } = 1;
}

internal sealed class AppSettings
{
    public string MessageText { get; set; } =
        "今天也来续个火花🔥\n打卡～\n别忘了我们的火花🔥\n在忙啥呢\n滴，今日份续火花";
    /// <summary>旧版「火花好友总数」，v1.7 起不再使用（改为自动统计），仅保留兼容读取。</summary>
    public int FriendCount { get; set; } = 0;
    /// <summary>好友间隔（毫秒），范围 300–5000，默认 900。</summary>
    public int FriendGapMs { get; set; } = 900;
    public string ApiKey { get; set; } = "";
    public string ApiUrl { get; set; } = "https://api.deepseek.com/chat/completions";
    public string ApiModel { get; set; } = "deepseek-chat";
    public bool AutoEnabled { get; set; } = false;
    public int Hour { get; set; } = 9;
    public int Minute { get; set; } = 0;
    public int JitterMinutes { get; set; } = 15;
    public bool AutoStart { get; set; } = true;
    public bool MinimizeToTray { get; set; } = true;
    public string ThemeMode { get; set; } = "system";
    public string LastResult { get; set; } = "";
    public string LastResultTime { get; set; } = "";
    public long FriendsUpdatedAt { get; set; } = 0;
    public List<FriendRecord> Friends { get; set; } = new();
    public List<SkippedGroup> SkippedGroups { get; set; } = new();

    private static string SettingsDir =>
        Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
            "RainbowCat", "dy-xuhuohua");

    private static string SettingsPath => Path.Combine(SettingsDir, "settings.json");

    public static AppSettings Load()
    {
        try
        {
            if (File.Exists(SettingsPath))
            {
                string json = File.ReadAllText(SettingsPath, Encoding.UTF8);
                AppSettings s = JsonSerializer.Deserialize<AppSettings>(json);
                if (s != null)
                {
                    s.Friends ??= new List<FriendRecord>();
                    s.SkippedGroups ??= new List<SkippedGroup>();
                    if (s.FriendGapMs < 300 || s.FriendGapMs > 5000) s.FriendGapMs = 900;
                    return s;
                }
            }
        }
        catch
        {
            // 设置文件损坏时回退默认值
        }
        return new AppSettings();
    }

    public void Save()
    {
        try
        {
            Directory.CreateDirectory(SettingsDir);
            string json = JsonSerializer.Serialize(this, new JsonSerializerOptions { WriteIndented = true });
            File.WriteAllText(SettingsPath, json, Encoding.UTF8);
        }
        catch
        {
            // 忽略写入失败，不影响主功能
        }
    }
}
