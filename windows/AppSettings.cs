using System.Text;
using System.Text.Json;

namespace DyXuhuohua.Windows;

internal sealed class AppSettings
{
    public string MessageText { get; set; } =
        "今天也来续个火花🔥\n打卡～\n别忘了我们的火花🔥\n在忙啥呢\n滴，今日份续火花";
    public int FriendCount { get; set; } = 0;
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
                if (s != null) return s;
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