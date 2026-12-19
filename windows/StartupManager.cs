using System.Diagnostics;
using Microsoft.Win32;

namespace DyXuhuohua.Windows;

/// <summary>管理当前用户的开机自启动项（HKCU Run），不申请管理员权限。</summary>
internal static class StartupManager
{
    private const string RunKeyPath = @"Software\Microsoft\Windows\CurrentVersion\Run";
    private const string ValueName = "dy-xuhuohua";

    public static void Apply(bool enabled)
    {
        try
        {
            using RegistryKey key = Registry.CurrentUser.OpenSubKey(RunKeyPath, writable: true);
            if (key == null) return;
            if (!enabled)
            {
                try { key.DeleteValue(ValueName, throwOnMissingValue: false); } catch { }
                return;
            }
            string exe = Environment.ProcessPath;
            if (string.IsNullOrWhiteSpace(exe)) exe = Application.ExecutablePath;
            if (string.IsNullOrWhiteSpace(exe) || !File.Exists(exe)) return;
            key.SetValue(ValueName, "\"" + exe + "\" --minimized", RegistryValueKind.String);
        }
        catch (Exception ex)
        {
            try { Debug.WriteLine("StartupManager: " + ex.Message); } catch { }
        }
    }
}