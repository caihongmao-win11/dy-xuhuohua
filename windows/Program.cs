using System.Text;

namespace DyXuhuohua.Windows;

internal static class Program
{
    [STAThread]
    private static void Main(string[] args)
    {
        Application.SetHighDpiMode(HighDpiMode.PerMonitorV2);
        Application.EnableVisualStyles();
        Application.SetCompatibleTextRenderingDefault(false);
        Application.ThreadException += (_, e) => LogCrash("ThreadException", e.Exception);
        AppDomain.CurrentDomain.UnhandledException += (_, e) =>
            LogCrash("UnhandledException", e.ExceptionObject as Exception);
        TaskScheduler.UnobservedTaskException += (_, e) =>
        {
            LogCrash("UnobservedTaskException", e.Exception);
            e.SetObserved();
        };
        try
        {
            bool startMinimized = args != null && args.Any(a =>
                a != null && a.Equals("--minimized", StringComparison.OrdinalIgnoreCase));
            Application.Run(new MainForm(startMinimized));
        }
        catch (Exception ex)
        {
            LogCrash("Main", ex);
            MessageBox.Show("续火花助手启动失败：\n\n" + ex.Message, "续火花助手",
                MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }

    private static void LogCrash(string source, Exception ex)
    {
        try
        {
            string dir = Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                "RainbowCat", "dy-xuhuohua");
            Directory.CreateDirectory(dir);
            string path = Path.Combine(dir, "crash.log");
            StringBuilder sb = new();
            sb.AppendLine("[" + DateTime.Now.ToString("yyyy-MM-dd HH:mm:ss") + "] " + source);
            sb.AppendLine(ex?.ToString() ?? "(unknown)");
            sb.AppendLine();
            File.AppendAllText(path, sb.ToString(), Encoding.UTF8);
        }
        catch { }
    }
}