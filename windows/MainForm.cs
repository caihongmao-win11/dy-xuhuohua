using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Reflection;
using System.Runtime.InteropServices;
using System.Text;
using System.Text.Json;
using System.Windows.Forms;
using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;

namespace DyXuhuohua.Windows;

public sealed class MainForm : Form
{
    private const string AppVersion = "1.5";
    private const string Repo = "caihongmao-win11/dy-xuhuohua";
    private const string ReleasesUrl = "https://github.com/" + Repo + "/releases/latest";
    private const string SiteUrl = "https://caihongmao-win11.github.io/dy-xuhuohua/";
    private const string AuthorName = "彩虹猫-win11";
    private const string ChatUrl = "https://www.douyin.com/chat";
    private const string QqGroup = "1138412014";
    private const string QqUrl = "https://qun.qq.com/universal-share/share?ac=1&authKey=apYFdSnUcjZoKBMAvMAv29hwzPUct7Bb5IVUFbUWInOwUsSoZxRK3JnRMatoORrI&busi_data=eyJncm91cENvZGUiOiIxMTM4NDEyMDE0IiwidG9rZW4iOiJhS3VMZ0hKQ0ZyV2h5WThNbDZvd3RqeE9JVzRzTDh1N2gwMTFiWE9wVldiemNLaG9VdUJwNVVDTmtsTktwOWs4IiwidWluIjoiNDAwNzQ2NTAifQ%3D%3D&data=dIKUX9TKnYhEz6owWgseuHkwgJ5bMs0VjYPh64gjFg4Wa1nkRi_wxulJDIidZvya98g0OI94CBVc-18MpR1Rgg&svctype=4&tempid=h5_group_info";

    private const string DefaultMessages =
        "今天也来续个火花🔥\n打卡～\n别忘了我们的火花🔥\n在忙啥呢\n滴，今日份续火花";
    private const string DefaultApiUrl = "https://api.deepseek.com/chat/completions";
    private const string DefaultApiModel = "deepseek-chat";

    private const string BridgeScript = @"
(function(){
  window.SparkBridge = {
    onLog: function(msg){
      try { window.chrome.webview.postMessage({type:'log', msg:String(msg == null ? '' : msg)}); } catch(e) {}
    },
    onProgress: function(pct, msg){
      try { window.chrome.webview.postMessage({type:'progress', pct:Number(pct) || 0, msg:String(msg == null ? '' : msg)}); } catch(e) {}
    },
    onDone: function(status, msg){
      try { window.chrome.webview.postMessage({type:'done', status:String(status == null ? '' : status), msg:String(msg == null ? '' : msg)}); } catch(e) {}
    }
  };
})();
";

    private readonly AppSettings settings;
    private readonly string sparkJs;
    private readonly HttpClient http = new() { Timeout = TimeSpan.FromMinutes(10) };
    private readonly System.Windows.Forms.Timer scheduleTimer = new() { Interval = 20000 };

    private WebView2 webView;
    private Label webLoadingLabel;
    private Label statusLabel;
    private RoundedProgressBar progressBar;
    private TextBox logBox;
    private InputBox messageInput;
    private InputBox apiKeyInput;
    private InputBox apiUrlInput;
    private InputBox apiModelInput;
    private NumericUpDown friendCountNum;
    private NumericUpDown hourNum;
    private NumericUpDown minuteNum;
    private NumericUpDown jitterNum;
    private ToggleSwitch autoToggle;
    private ToggleSwitch autoStartToggle;
    private ToggleSwitch trayToggle;
    private NotifyIcon trayIcon;
    private ContextMenuStrip trayMenu;
    private Label accountStatusLabel;
    private Panel accountDot;
    private UiButton btnLogout;
    private UiButton btnStart;
    private UiButton btnStop;
    private UiButton btnUpdate;
    private SplitContainer splitContainer;
    private Panel rightScroll;
    private TableLayoutPanel rightLayout;

    private bool webReady = false;
    private bool taskRunning = false;
    private bool currentTaskScheduled = false;
    private bool updating = false;
    private DateTime nextRun = DateTime.MinValue;
    private bool allowExit = false;
    private bool startMinimized = false;
    private bool trayHintShown = false;
    private int lastProgressNotifyBucket = -1;
    private DateTime lastProgressNotifyAt = DateTime.MinValue;

    public MainForm(bool startMinimized = false)
    {
        this.startMinimized = startMinimized;
        settings = AppSettings.Load();
        Theme.Apply(settings.ThemeMode);
        sparkJs = LoadEmbeddedText("spark_web.js");
        InitializeWindow();
        BuildUi();
        ApplySettingsToUi();
        InitTrayIcon();
        StartupManager.Apply(settings.AutoStart);

        scheduleTimer.Tick += async (_, _) => await OnScheduleTickAsync();
        scheduleTimer.Start();

        Resize += (_, _) =>
        {
            if (WindowState == FormWindowState.Minimized && ShouldMinimizeToTray())
            {
                try { BeginInvoke(new Action(HideToTray)); } catch { }
            }
        };

        FormClosing += (_, e) =>
        {
            if (e.CloseReason == CloseReason.UserClosing && ShouldMinimizeToTray() && !allowExit)
            {
                e.Cancel = true;
                HideToTray();
                return;
            }
            SaveAndApplySettings();
            timerStopSafe();
            try { if (trayIcon != null) trayIcon.Visible = false; } catch { }
        };
        FormClosed += (_, _) =>
        {
            try { trayIcon?.Dispose(); } catch { }
            try { trayMenu?.Dispose(); } catch { }
        };
    }

    private bool ShouldMinimizeToTray()
    {
        if (trayToggle != null) return trayToggle.Checked;
        return settings.MinimizeToTray;
    }

    private void InitTrayIcon()
    {
        trayMenu = new ContextMenuStrip();
        trayMenu.Items.Add("打开主界面", null, (_, _) => RestoreFromTray());
        trayMenu.Items.Add("立即执行一次", null, async (_, _) =>
        {
            RestoreFromTray();
            await StartTaskAsync(false);
        });
        trayMenu.Items.Add(new ToolStripSeparator());
        trayMenu.Items.Add("退出", null, (_, _) => ExitApplication());
        trayIcon = new NotifyIcon
        {
            Icon = Icon ?? SystemIcons.Application,
            Text = "续火花助手 v" + AppVersion,
            ContextMenuStrip = trayMenu,
            Visible = true
        };
        trayIcon.DoubleClick += (_, _) => RestoreFromTray();
        trayIcon.BalloonTipClicked += (_, _) => RestoreFromTray();
    }

    private void HideToTray()
    {
        if (IsDisposed) return;
        SaveAndApplySettings();
        if (WindowState == FormWindowState.Minimized) WindowState = FormWindowState.Normal;
        ShowInTaskbar = false;
        Hide();
        if (!trayHintShown)
        {
            trayHintShown = true;
            ShowNativeNotification("已在后台运行",
                "窗口已收起到系统托盘，每日定时任务会继续按时执行。", ToolTipIcon.Info);
        }
    }

    private void RestoreFromTray()
    {
        if (IsDisposed) return;
        Opacity = 1d;
        ShowInTaskbar = true;
        if (WindowState == FormWindowState.Minimized) WindowState = FormWindowState.Normal;
        Show();
        Activate();
        BringToFront();
    }

    private void ExitApplication()
    {
        allowExit = true;
        try { if (trayIcon != null) trayIcon.Visible = false; } catch { }
        Close();
    }

    private void ShowNativeNotification(string title, string text, ToolTipIcon icon = ToolTipIcon.Info)
    {
        if (InvokeRequired)
        {
            try { BeginInvoke(new Action<string, string, ToolTipIcon>(ShowNativeNotification), title, text, icon); } catch { }
            return;
        }
        if (trayIcon == null || !trayIcon.Visible) return;
        try
        {
            trayIcon.BalloonTipTitle = "续火花助手 · " + title;
            trayIcon.BalloonTipText = string.IsNullOrWhiteSpace(text) ? title : text.Trim();
            trayIcon.BalloonTipIcon = icon;
            trayIcon.ShowBalloonTip(5000);
        }
        catch { }
    }

    private void SaveAndApplySettings()
    {
        SaveUiToSettings();
        settings.Save();
        StartupManager.Apply(settings.AutoStart);
    }

    private static string LoadEmbeddedText(string name)
    {
        using Stream s = Assembly.GetExecutingAssembly().GetManifestResourceStream(name);
        if (s == null) throw new InvalidOperationException("缺少内嵌资源：" + name);
        using StreamReader reader = new StreamReader(s, Encoding.UTF8);
        return reader.ReadToEnd();
    }

    private void InitializeWindow()
    {
        Text = "续火花助手 v" + AppVersion;
        Width = 1360;
        Height = 860;
        MinimumSize = new Size(1080, 700);
        StartPosition = FormStartPosition.CenterScreen;
        BackColor = Theme.Bg;
        Font = Theme.UiFont(9F);
        if (startMinimized)
        {
            ShowInTaskbar = false;
            WindowState = FormWindowState.Minimized;
            Opacity = 0d;
        }
        try
        {
            using Stream iconStream = Assembly.GetExecutingAssembly().GetManifestResourceStream("app.ico");
            if (iconStream != null) Icon = new Icon(iconStream);
        }
        catch { }
    }

    private static void SetRows(TableLayoutPanel table, params float[] heights)
    {
        table.RowStyles.Clear();
        foreach (float h in heights)
            table.RowStyles.Add(new RowStyle(SizeType.Absolute, h));
    }

    private static void SetCols(TableLayoutPanel table, params (SizeType type, float value)[] cols)
    {
        table.ColumnStyles.Clear();
        foreach ((SizeType type, float value) in cols)
            table.ColumnStyles.Add(new ColumnStyle(type, value));
    }

    private static CardPanel MakeCard(int height, Color? fill = null, Color? border = null, int radius = 18, Padding? padding = null)
    {
        return new CardPanel
        {
            CornerRadius = radius,
            BackColor = fill ?? Theme.Card,
            BorderColor = border ?? Theme.CardBorder,
            BorderWidth = 1,
            Padding = padding ?? new Padding(16, 14, 16, 14),
            Margin = new Padding(0, 0, 0, 12),
            Height = height
        };
    }

    private TableLayoutPanel MakeAiRow(string label, InputBox input, Color bg)
    {
        input.Margin = new Padding(0, 2, 0, 2);
        input.Dock = DockStyle.Fill;
        TableLayoutPanel row = Ui.Table(2, bg);
        SetCols(row, (SizeType.Absolute, 64F), (SizeType.Percent, 100F));
        Label l = new()
        {
            Text = label,
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(8.5F),
            ForeColor = Theme.Sub,
            BackColor = bg,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        row.Controls.Add(l, 0, 0);
        row.Controls.Add(input, 1, 0);
        return row;
    }

    private static void SetDotColor(Panel dot, Color color)
    {
        if (dot == null) return;
        dot.BackColor = color;
        using GraphicsPath path = Theme.RoundPath(new RectangleF(0, 0, dot.Width, dot.Height), dot.Width / 2F);
        Region old = dot.Region;
        dot.Region = new Region(path);
        old?.Dispose();
    }

    private UiButton MakeToolbarButton(string text, bool primary)
    {
        UiButton b = Ui.Button(text, primary ? UiButtonStyle.Primary : UiButtonStyle.Secondary, 36);
        int w = TextRenderer.MeasureText(text, b.Font).Width + 30;
        b.AutoSize = false;
        b.Size = new Size(Math.Max(70, w), 36);
        b.Anchor = AnchorStyles.Left;
        b.Margin = new Padding(6, 0, 0, 0);
        b.CornerRadius = 18;
        return b;
    }

    private void BuildUi()
    {
        // 顶部工具栏
        Panel toolbar = new()
        {
            Dock = DockStyle.Top,
            Height = 68,
            BackColor = Theme.Card,
            Padding = new Padding(18, 0, 18, 0)
        };
        Panel toolbarBorder = new()
        {
            Dock = DockStyle.Bottom,
            Height = 1,
            BackColor = Theme.Line
        };
        TableLayoutPanel toolbarGrid = new()
        {
            Dock = DockStyle.Fill,
            ColumnCount = 6,
            RowCount = 1,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            Padding = new Padding(0)
        };
        toolbarGrid.RowStyles.Add(new RowStyle(SizeType.Percent, 100F));
        toolbarGrid.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100F));
        for (int i = 0; i < 5; i++) toolbarGrid.ColumnStyles.Add(new ColumnStyle(SizeType.AutoSize));

        Panel titlePanel = new() { Dock = DockStyle.Fill, BackColor = Theme.Card, Margin = new Padding(0) };
        Label appTitle = new()
        {
            Text = "续火花助手",
            AutoSize = true,
            Font = Theme.UiFont(14F, FontStyle.Bold),
            ForeColor = Theme.Text,
            BackColor = Theme.Card,
            Location = new Point(0, 10),
            UseMnemonic = false
        };
        int titleWidth = TextRenderer.MeasureText(appTitle.Text, appTitle.Font).Width;
        TagBadge verTag = new("Windows 版 v" + AppVersion, Theme.PrimaryTint, Theme.Primary)
        {
            Location = new Point(titleWidth + 14, 13)
        };
        Label subTitle = new()
        {
            Text = "抖音网页版 · 本地自动续火花",
            AutoSize = true,
            Font = Theme.UiFont(8.5F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Card,
            Location = new Point(0, 39),
            UseMnemonic = false
        };
        titlePanel.Controls.Add(appTitle);
        titlePanel.Controls.Add(verTag);
        titlePanel.Controls.Add(subTitle);
        toolbarGrid.Controls.Add(titlePanel, 0, 0);

        UiButton btnChat = MakeToolbarButton("回到聊天页", false);
        btnChat.Click += (_, _) =>
        {
            if (!webReady) return;
            webView.CoreWebView2.Navigate(ChatUrl);
            AppendLog("已回到抖音聊天页");
        };
        UiButton btnReload = MakeToolbarButton("刷新页面", false);
        btnReload.Click += (_, _) =>
        {
            if (webReady) webView.Reload();
        };
        btnStart = MakeToolbarButton("开始续火花", true);
        btnStart.Click += async (_, _) => await StartTaskAsync(false);
        btnStop = MakeToolbarButton("停止", false);
        btnStop.Enabled = false;
        btnStop.Click += (_, _) => StopTask("任务已手动停止");
        btnUpdate = MakeToolbarButton("检查更新", false);
        btnUpdate.Click += async (_, _) => await CheckUpdatesAsync();

        toolbarGrid.Controls.Add(btnChat, 1, 0);
        toolbarGrid.Controls.Add(btnReload, 2, 0);
        toolbarGrid.Controls.Add(btnStart, 3, 0);
        toolbarGrid.Controls.Add(btnStop, 4, 0);
        toolbarGrid.Controls.Add(btnUpdate, 5, 0);
        toolbar.Controls.Add(toolbarGrid);
        toolbar.Controls.Add(toolbarBorder);

        // 主体左右分栏
        splitContainer = new SplitContainer
        {
            Dock = DockStyle.Fill,
            Size = new Size(1320, 740),
            FixedPanel = FixedPanel.Panel2,
            Panel1MinSize = 560,
            Panel2MinSize = 410,
            SplitterWidth = 1,
            BackColor = Theme.Splitter
        };
        splitContainer.Panel1.BackColor = Theme.Bg;
        splitContainer.Panel2.BackColor = Theme.Bg;

        Panel browserHost = new()
        {
            Dock = DockStyle.Fill,
            BackColor = Theme.Bg,
            Padding = new Padding(12, 12, 8, 12)
        };
        CardPanel browserFrame = new()
        {
            Dock = DockStyle.Fill,
            CornerRadius = 16,
            BorderWidth = 1,
            BorderColor = Theme.CardBorder,
            BackColor = Theme.Card,
            Padding = new Padding(5)
        };
        webView = new WebView2 { Dock = DockStyle.Fill };
        webLoadingLabel = new Label
        {
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleCenter,
            BackColor = Theme.Card,
            ForeColor = Theme.Sub,
            Font = Theme.UiFont(9.5F),
            Text = "正在初始化内嵌浏览器（Microsoft Edge WebView2）…"
        };
        browserFrame.Controls.Add(webView);
        browserFrame.Controls.Add(webLoadingLabel);
        webLoadingLabel.BringToFront();
        browserHost.Controls.Add(browserFrame);
        splitContainer.Panel1.Controls.Add(browserHost);

        // 右侧滚动设置区
        rightScroll = new Panel
        {
            Dock = DockStyle.Fill,
            AutoScroll = true,
            BackColor = Theme.Bg,
            Padding = new Padding(0)
        };
        rightLayout = new TableLayoutPanel
        {
            AutoSize = false,
            ColumnCount = 1,
            BackColor = Theme.Bg,
            Location = new Point(14, 12),
            Size = new Size(385, 100),
            Margin = new Padding(0),
            Padding = new Padding(0)
        };
        rightLayout.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100F));
        rightScroll.Controls.Add(rightLayout);
        rightScroll.Resize += (_, _) => UpdateSidebarWidth();
        int totalRowsHeight = 0;

        void AddRight(Control c, int height)
        {
            c.Dock = DockStyle.Fill;
            c.Margin = new Padding(0, 0, 0, 12);
            rightLayout.RowStyles.Add(new RowStyle(SizeType.Absolute, height + 12F));
            rightLayout.Controls.Add(c, 0, rightLayout.RowStyles.Count - 1);
            totalRowsHeight += height + 12;
            rightLayout.Height = Math.Max(120, totalRowsHeight + 12);
        }

        // 顶部介绍卡片
        CardPanel heroCard = MakeCard(134, Theme.HeroFill, Theme.HeroBorder, 20, new Padding(18, 15, 18, 14));
        TableLayoutPanel heroGrid = Ui.Table(1, Theme.HeroFill, 3);
        SetRows(heroGrid, 30F, 48F, 28F);
        TableLayoutPanel heroTop = Ui.Table(2, Theme.HeroFill);
        SetCols(heroTop, (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        Label heroTitle = new()
        {
            Text = "抖音网页版 · 自动续火花",
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(12.5F, FontStyle.Bold),
            ForeColor = Theme.Text,
            BackColor = Theme.HeroFill,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        TagBadge heroTag = new("Windows 版 v" + AppVersion, Theme.Card, Theme.Primary)
        {
            Anchor = AnchorStyles.Right,
            Margin = new Padding(6, 3, 0, 3)
        };
        heroTop.Controls.Add(heroTitle, 0, 0);
        heroTop.Controls.Add(heroTag, 1, 0);
        heroGrid.Controls.Add(heroTop, 0, 0);
        Label heroDesc = new()
        {
            Text = "在左侧内嵌 Edge 浏览器登录抖音网页版，本地自动识别一对一火花好友并发送每日问候，自动跳过群聊。",
            Dock = DockStyle.Fill,
            Font = Theme.UiFont(8.8F),
            ForeColor = Theme.Sub,
            BackColor = Theme.HeroFill,
            Margin = new Padding(0, 2, 0, 0),
            UseMnemonic = false
        };
        heroGrid.Controls.Add(heroDesc, 0, 1);
        Label heroFoot = new()
        {
            Text = "本地运行 · Cookie 仅保存在本机 · 已支持退出登录",
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(8.2F),
            ForeColor = Theme.HeroAccent,
            BackColor = Theme.HeroFill,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        heroGrid.Controls.Add(heroFoot, 0, 2);
        heroCard.Controls.Add(heroGrid);
        AddRight(heroCard, 134);

        // 账号与登录卡片
        CardPanel accountCard = MakeCard(136, padding: new Padding(16, 13, 16, 13));
        TableLayoutPanel accountGrid = Ui.Table(1, Theme.Card, 5);
        SetRows(accountGrid, 24F, 8F, 40F, 6F, 32F);
        accountGrid.Controls.Add(Ui.Header("账号与登录", "仅保存在本机", Theme.Card), 0, 0);
        accountGrid.Controls.Add(new Panel { BackColor = Theme.Card }, 0, 1);

        TableLayoutPanel accountRow = Ui.Table(3, Theme.Card);
        SetCols(accountRow, (SizeType.Absolute, 16F), (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        accountDot = new Panel
        {
            Size = new Size(9, 9),
            Anchor = AnchorStyles.None,
            Margin = new Padding(0),
            BackColor = Theme.Warn
        };
        SetDotColor(accountDot, Theme.Warn);
        accountStatusLabel = new Label
        {
            Text = "正在检查登录状态…",
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(9F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Card,
            AutoEllipsis = true,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        btnLogout = Ui.Button("退出登录", UiButtonStyle.Danger, 34);
        btnLogout.AutoSize = false;
        btnLogout.Size = new Size(92, 34);
        btnLogout.Anchor = AnchorStyles.Right;
        btnLogout.CornerRadius = 17;
        btnLogout.Margin = new Padding(6, 0, 0, 0);
        btnLogout.Enabled = false;
        btnLogout.Click += async (_, _) => await LogoutAsync();
        accountRow.Controls.Add(accountDot, 0, 0);
        accountRow.Controls.Add(accountStatusLabel, 1, 0);
        accountRow.Controls.Add(btnLogout, 2, 0);
        accountGrid.Controls.Add(accountRow, 0, 2);

        accountGrid.Controls.Add(new Panel { BackColor = Theme.Card }, 0, 3);
        Label accTip = new()
        {
            Text = "退出后会清除本机登录 Cookie 与网页缓存，并回到抖音登录页，方便更换其他账号。",
            Dock = DockStyle.Fill,
            Font = Theme.UiFont(8.2F),
            ForeColor = Theme.Hint,
            BackColor = Theme.Card,
            TextAlign = ContentAlignment.MiddleLeft,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        accountGrid.Controls.Add(accTip, 0, 4);
        accountCard.Controls.Add(accountGrid);
        AddRight(accountCard, 136);

        // 消息文案卡片
        CardPanel msgCard = MakeCard(198);
        TableLayoutPanel msgGrid = Ui.Table(1, Theme.Card, 5);
        SetRows(msgGrid, 24F, 8F, 100F, 6F, 32F);
        msgGrid.Controls.Add(Ui.Header("消息文案", "每行一条 · 随机选择", Theme.Card), 0, 0);
        msgGrid.Controls.Add(new Panel { BackColor = Theme.Card }, 0, 1);
        messageInput = new InputBox(true) { Dock = DockStyle.Fill };
        msgGrid.Controls.Add(messageInput, 0, 2);
        msgGrid.Controls.Add(new Panel { BackColor = Theme.Card }, 0, 3);
        Label msgTip = new()
        {
            Text = "每行一条，任务执行时随机选择；建议填写 3–6 条自然简短的问候语，运行时不会发送空行。",
            Dock = DockStyle.Fill,
            Font = Theme.UiFont(8.2F),
            ForeColor = Theme.Hint,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        msgGrid.Controls.Add(msgTip, 0, 4);
        msgCard.Controls.Add(msgGrid);
        AddRight(msgCard, 198);

        // 发送设置卡片
        CardPanel setCard = MakeCard(284);
        TableLayoutPanel setGrid = Ui.Table(1, Theme.Card, 9);
        SetRows(setGrid, 24F, 8F, 46F, 15F, 44F, 15F, 44F, 15F, 44F);
        setGrid.Controls.Add(Ui.Header("发送设置", "自动保存到本机", Theme.Card), 0, 0);
        setGrid.Controls.Add(new Panel { BackColor = Theme.Card }, 0, 1);

        TableLayoutPanel friendRow = Ui.Table(2, Theme.Card);
        SetCols(friendRow, (SizeType.Percent, 100F), (SizeType.Absolute, 82F));
        friendRow.Controls.Add(Ui.Stack("火花好友总数", "0 = 自动扫到列表底部", Theme.Card), 0, 0);
        friendCountNum = new NumericUpDown { Minimum = 0, Maximum = 100, Value = 0 };
        CardPanel friendHost = InputBox.ForNumeric(friendCountNum, 36);
        friendHost.Dock = DockStyle.Fill;
        friendHost.Margin = new Padding(0, 5, 0, 5);
        friendRow.Controls.Add(friendHost, 1, 0);
        setGrid.Controls.Add(friendRow, 0, 2);
        setGrid.Controls.Add(Ui.Divider(Theme.Card), 0, 3);

        TableLayoutPanel autoRow = Ui.Table(2, Theme.Card);
        SetCols(autoRow, (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        autoRow.Controls.Add(Ui.Stack("启用每日自动发送", "到点自动发送消息并通知", Theme.Card), 0, 0);
        autoToggle = new ToggleSwitch { Anchor = AnchorStyles.Right, Margin = new Padding(0, 0, 2, 0) };
        autoToggle.CheckedChanged += (_, _) =>
        {
            if (autoToggle.Checked) ComputeNextRun();
            else nextRun = DateTime.MinValue;
        };
        autoRow.Controls.Add(autoToggle, 1, 0);
        setGrid.Controls.Add(autoRow, 0, 4);
        setGrid.Controls.Add(Ui.Divider(Theme.Card), 0, 5);

        TableLayoutPanel timeRow = Ui.Table(2, Theme.Card);
        SetCols(timeRow, (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        timeRow.Controls.Add(Ui.Stack("发送时间", "24 小时制", Theme.Card), 0, 0);
        TableLayoutPanel timeRight = Ui.Table(3, Theme.Card);
        SetCols(timeRight, (SizeType.Absolute, 58F), (SizeType.Absolute, 18F), (SizeType.Absolute, 58F));
        timeRight.Size = new Size(134, 44);
        timeRight.Anchor = AnchorStyles.Right;
        timeRight.Margin = new Padding(0);
        hourNum = new NumericUpDown { Minimum = 0, Maximum = 23, Value = 8 };
        CardPanel hourHost = InputBox.ForNumeric(hourNum, 36);
        hourHost.Dock = DockStyle.Fill;
        hourHost.Margin = new Padding(0, 4, 0, 4);
        Label colon = new()
        {
            Text = ":",
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleCenter,
            Font = Theme.UiFont(11F, FontStyle.Bold),
            ForeColor = Theme.Text,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        minuteNum = new NumericUpDown { Minimum = 0, Maximum = 59, Value = 30 };
        CardPanel minuteHost = InputBox.ForNumeric(minuteNum, 36);
        minuteHost.Dock = DockStyle.Fill;
        minuteHost.Margin = new Padding(0, 4, 0, 4);
        timeRight.Controls.Add(hourHost, 0, 0);
        timeRight.Controls.Add(colon, 1, 0);
        timeRight.Controls.Add(minuteHost, 2, 0);
        timeRow.Controls.Add(timeRight, 1, 0);
        setGrid.Controls.Add(timeRow, 0, 6);
        setGrid.Controls.Add(Ui.Divider(Theme.Card), 0, 7);

        TableLayoutPanel jitterRow = Ui.Table(2, Theme.Card);
        SetCols(jitterRow, (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        jitterRow.Controls.Add(Ui.Stack("随机延迟", "在设定时间后随机等待 0–N 分钟", Theme.Card), 0, 0);
        FlowLayoutPanel jitterRight = new()
        {
            Size = new Size(140, 44),
            Anchor = AnchorStyles.Right,
            FlowDirection = FlowDirection.LeftToRight,
            WrapContents = false,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            Padding = new Padding(0)
        };
        jitterNum = new NumericUpDown { Minimum = 0, Maximum = 180, Value = 15 };
        CardPanel jitterHost = InputBox.ForNumeric(jitterNum, 36);
        jitterHost.Size = new Size(64, 36);
        jitterHost.Margin = new Padding(0, 4, 8, 4);
        Label minUnit = new()
        {
            Text = "分钟",
            AutoSize = true,
            Font = Theme.UiFont(8.8F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Card,
            Margin = new Padding(0, 13, 0, 0),
            UseMnemonic = false
        };
        jitterRight.Controls.Add(jitterHost);
        jitterRight.Controls.Add(minUnit);
        jitterRow.Controls.Add(jitterRight, 1, 0);
        setGrid.Controls.Add(jitterRow, 0, 8);
        setCard.Controls.Add(setGrid);
        AddRight(setCard, 284);

        // 后台运行与通知卡片
        CardPanel backgroundCard = MakeCard(172);
        TableLayoutPanel backgroundGrid = Ui.Table(1, Theme.Card, 5);
        SetRows(backgroundGrid, 24F, 8F, 44F, 12F, 44F);
        backgroundGrid.Controls.Add(Ui.Header("后台运行与通知", "关窗不退出 · 到点照常执行", Theme.Card), 0, 0);
        backgroundGrid.Controls.Add(new Panel { BackColor = Theme.Card }, 0, 1);

        TableLayoutPanel autoStartRow = Ui.Table(2, Theme.Card);
        SetCols(autoStartRow, (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        autoStartRow.Controls.Add(Ui.Stack("开机自动启动", "登录 Windows 后自动在托盘运行", Theme.Card), 0, 0);
        autoStartToggle = new ToggleSwitch { Anchor = AnchorStyles.Right, Margin = new Padding(0, 0, 2, 0) };
        autoStartRow.Controls.Add(autoStartToggle, 1, 0);
        backgroundGrid.Controls.Add(autoStartRow, 0, 2);

        TableLayoutPanel trayRow = Ui.Table(2, Theme.Card);
        SetCols(trayRow, (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        trayRow.Controls.Add(Ui.Stack("关闭 / 最小化到托盘", "后台常驻，定时任务不中断", Theme.Card), 0, 0);
        trayToggle = new ToggleSwitch { Anchor = AnchorStyles.Right, Margin = new Padding(0, 0, 2, 0) };
        trayRow.Controls.Add(trayToggle, 1, 0);
        backgroundGrid.Controls.Add(trayRow, 0, 4);
        backgroundCard.Controls.Add(backgroundGrid);
        AddRight(backgroundCard, 172);

        // 外观（主题模式）
        CardPanel themeCard = MakeCard(104);
        TableLayoutPanel themeGrid = Ui.Table(1, Theme.Card, 3);
        SetRows(themeGrid, 24F, 8F, 38F);
        themeGrid.Controls.Add(Ui.Header("外观", "跟随系统 / 浅色 / 深色", Theme.Card), 0, 0);
        themeGrid.Controls.Add(new Panel { BackColor = Theme.Card }, 0, 1);
        TableLayoutPanel themeRow = Ui.Table(3, Theme.Card);
        (string key, string label)[] themeModes =
        {
            ("system", "跟随系统"),
            ("light", "浅色"),
            ("dark", "深色")
        };
        for (int i = 0; i < themeModes.Length; i++)
        {
            string key = themeModes[i].key;
            bool selected = string.Equals(Theme.Mode, key, StringComparison.OrdinalIgnoreCase);
            UiButton themeBtn = Ui.Button(themeModes[i].label,
                selected ? UiButtonStyle.Primary : UiButtonStyle.Secondary, 34);
            themeBtn.Dock = DockStyle.Fill;
            themeBtn.CornerRadius = 12;
            themeBtn.Margin = new Padding(0, 0, i < themeModes.Length - 1 ? 6 : 0, 0);
            themeBtn.Click += (_, _) => SelectThemeMode(key);
            themeRow.Controls.Add(themeBtn, i, 0);
        }
        themeGrid.Controls.Add(themeRow, 0, 2);
        themeCard.Controls.Add(themeGrid);
        AddRight(themeCard, 104);

        // AI 文案卡片
        CardPanel aiCard = MakeCard(212);
        TableLayoutPanel aiGrid = Ui.Table(1, Theme.Card, 7);
        SetRows(aiGrid, 24F, 8F, 38F, 38F, 38F, 6F, 32F);
        aiGrid.Controls.Add(Ui.Header("AI 文案", "可选 · 不填则用本地文案", Theme.Card), 0, 0);
        aiGrid.Controls.Add(new Panel { BackColor = Theme.Card }, 0, 1);
        apiKeyInput = new InputBox(false, true) { Dock = DockStyle.Fill };
        apiUrlInput = new InputBox(false) { Dock = DockStyle.Fill };
        apiModelInput = new InputBox(false) { Dock = DockStyle.Fill };
        aiGrid.Controls.Add(MakeAiRow("API Key", apiKeyInput, Theme.Card), 0, 2);
        aiGrid.Controls.Add(MakeAiRow("接口地址", apiUrlInput, Theme.Card), 0, 3);
        aiGrid.Controls.Add(MakeAiRow("模型名称", apiModelInput, Theme.Card), 0, 4);
        aiGrid.Controls.Add(new Panel { BackColor = Theme.Card }, 0, 5);
        Label aiTip = new()
        {
            Text = "兼容 OpenAI / DeepSeek 接口；Key 仅保存在本机，失败时自动回退本地文案。",
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(8.2F),
            ForeColor = Theme.Hint,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        aiGrid.Controls.Add(aiTip, 0, 6);
        aiCard.Controls.Add(aiGrid);
        AddRight(aiCard, 212);

        // 运行状态卡片
        CardPanel statusCard = MakeCard(126);
        TableLayoutPanel statusGrid = Ui.Table(1, Theme.Card, 7);
        SetRows(statusGrid, 24F, 8F, 14F, 8F, 22F, 4F, 18F);
        statusGrid.Controls.Add(Ui.Header("运行状态", "", Theme.Card), 0, 0);
        statusGrid.Controls.Add(new Panel { BackColor = Theme.Card }, 0, 1);
        progressBar = new RoundedProgressBar { Dock = DockStyle.Fill, BackColor = Theme.Card };
        statusGrid.Controls.Add(progressBar, 0, 2);
        statusGrid.Controls.Add(new Panel { BackColor = Theme.Card }, 0, 3);
        statusLabel = new Label
        {
            Text = "尚未开始",
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(9.5F, FontStyle.Bold),
            ForeColor = Theme.Primary,
            BackColor = Theme.Card,
            AutoEllipsis = true,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        statusGrid.Controls.Add(statusLabel, 0, 4);
        statusGrid.Controls.Add(new Panel { BackColor = Theme.Card }, 0, 5);
        Label statusTip = new()
        {
            Text = "任务执行时同步更新进度条与左侧网页的当前阶段。",
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(8.2F),
            ForeColor = Theme.Hint,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            AutoEllipsis = true,
            UseMnemonic = false
        };
        statusGrid.Controls.Add(statusTip, 0, 6);
        statusCard.Controls.Add(statusGrid);
        AddRight(statusCard, 126);

        // 功能与关于卡片（网格布局，保证所有按钮完整显示）
        CardPanel actionCard = MakeCard(192);
        TableLayoutPanel actionGrid = Ui.Table(2, Theme.Card, 7);
        SetCols(actionGrid, (SizeType.Percent, 50F), (SizeType.Percent, 50F));
        SetRows(actionGrid, 24F, 10F, 38F, 8F, 38F, 8F, 38F);
        TableLayoutPanel actionHeader = Ui.Header("功能与关于", "官网 · QQ群 · 赞赏 · 说明", Theme.Card);
        actionGrid.Controls.Add(actionHeader, 0, 0);
        actionGrid.SetColumnSpan(actionHeader, 2);
        Panel actionSpacer = new() { BackColor = Theme.Card };
        actionGrid.Controls.Add(actionSpacer, 0, 1);
        actionGrid.SetColumnSpan(actionSpacer, 2);

        UiButton btnSave = Ui.Button("保存设置", UiButtonStyle.Primary, 38);
        btnSave.Dock = DockStyle.Fill;
        btnSave.Margin = new Padding(0, 0, 5, 0);
        btnSave.Click += (_, _) =>
        {
            SaveAndApplySettings();
            if (autoToggle.Checked) ComputeNextRun();
            statusLabel.Text = "设置已保存";
            AppendLog("设置已保存到本机");
        };
        UiButton btnSite = Ui.Button("官网", UiButtonStyle.Secondary, 38);
        btnSite.Dock = DockStyle.Fill;
        btnSite.Margin = new Padding(5, 0, 0, 0);
        btnSite.Click += (_, _) => OpenUrl(SiteUrl);
        UiButton btnQq = Ui.Button("QQ 交流群", UiButtonStyle.Secondary, 38);
        btnQq.Dock = DockStyle.Fill;
        btnQq.Margin = new Padding(0, 0, 5, 0);
        btnQq.Click += (_, _) => OpenQqGroup();
        UiButton btnDonate = Ui.Button("赞赏码", UiButtonStyle.Secondary, 38);
        btnDonate.Dock = DockStyle.Fill;
        btnDonate.Margin = new Padding(5, 0, 0, 0);
        btnDonate.Click += (_, _) => ShowDonateDialog();
        UiButton btnAbout = Ui.Button("说明与关于", UiButtonStyle.Secondary, 38);
        btnAbout.Dock = DockStyle.Fill;
        btnAbout.Margin = new Padding(0);
        btnAbout.Click += (_, _) => ShowAboutDialog();

        actionGrid.Controls.Add(btnSave, 0, 2);
        actionGrid.Controls.Add(btnSite, 1, 2);
        actionGrid.Controls.Add(btnQq, 0, 4);
        actionGrid.Controls.Add(btnDonate, 1, 4);
        actionGrid.Controls.Add(btnAbout, 0, 6);
        actionGrid.SetColumnSpan(btnAbout, 2);
        actionCard.Controls.Add(actionGrid);
        AddRight(actionCard, 192);

        // 运行日志卡片
        CardPanel logCard = MakeCard(250);
        TableLayoutPanel logGrid = Ui.Table(1, Theme.Card, 3);
        SetRows(logGrid, 24F, 8F, 190F);
        logGrid.Controls.Add(Ui.Header("运行日志", "自动滚动到最新", Theme.Card), 0, 0);
        logGrid.Controls.Add(new Panel { BackColor = Theme.Card }, 0, 1);
        CardPanel logHost = new()
        {
            Dock = DockStyle.Fill,
            CornerRadius = 12,
            BorderWidth = 1,
            BorderColor = Theme.CardBorder,
            BackColor = Theme.LogBg,
            Padding = new Padding(10, 8, 6, 8),
            Margin = new Padding(0)
        };
        logBox = new TextBox
        {
            Multiline = true,
            ReadOnly = true,
            ScrollBars = ScrollBars.Vertical,
            BorderStyle = BorderStyle.None,
            BackColor = Theme.LogBg,
            ForeColor = Theme.LogText,
            Font = new Font("Consolas", 8.5F),
            Dock = DockStyle.Fill
        };
        logHost.Controls.Add(logBox);
        logGrid.Controls.Add(logHost, 0, 2);
        logCard.Controls.Add(logGrid);
        AddRight(logCard, 250);

        Label disclaimer = new()
        {
            Text = "免责声明：本工具为个人学习与开源项目，与抖音、字节跳动及其关联公司无关；自动化操作第三方平台可能带来账号风控等风险。",
            Dock = DockStyle.Fill,
            Font = Theme.UiFont(8F),
            ForeColor = Theme.Hint,
            BackColor = Theme.Bg,
            TextAlign = ContentAlignment.TopLeft,
            Margin = new Padding(2, 0, 2, 12),
            UseMnemonic = false
        };
        AddRight(disclaimer, 58);

        splitContainer.Panel2.Controls.Add(rightScroll);

        Controls.Add(splitContainer);
        Controls.Add(toolbar);
    }

    private void UpdateSidebarWidth()
    {
        if (rightScroll == null || rightLayout == null) return;
        int w = Math.Max(340, rightScroll.ClientSize.Width - 28 - 16);
        if (rightLayout.Width != w) rightLayout.Width = w;
    }

    protected override void OnShown(EventArgs e)
    {
        base.OnShown(e);
        ApplyTitleBarTheme();
        try
        {
            if (splitContainer != null && splitContainer.Width > 1000)
                splitContainer.SplitterDistance = Math.Max(splitContainer.Panel1MinSize,
                    splitContainer.Width - 448);
        }
        catch { }
        UpdateSidebarWidth();
        _ = InitWebViewAsync();
        if (startMinimized)
        {
            startMinimized = false;
            try { BeginInvoke(new Action(HideToTray)); } catch { }
        }
        else
        {
            Opacity = 1d;
        }
    }

    private void SelectThemeMode(string mode)
    {
        mode = Theme.NormalizeMode(mode);
        if (string.Equals(settings.ThemeMode ?? "system", mode, StringComparison.OrdinalIgnoreCase)) return;
        if (taskRunning)
        {
            if (statusLabel != null) statusLabel.Text = "任务进行中，结束后再切换主题";
            AppendLog("任务进行中，暂不能切换主题，请在任务结束后重试");
            return;
        }
        SaveUiToSettings();
        settings.ThemeMode = mode;
        settings.Save();
        RebuildUiForTheme();
    }

    /// <summary>按新主题重建整个主界面（保留设置与日志，重新初始化内嵌浏览器）。</summary>
    private void RebuildUiForTheme()
    {
        Theme.Apply(settings.ThemeMode);
        string oldLog = logBox != null && !logBox.IsDisposed ? logBox.Text : "";
        webReady = false;
        SuspendLayout();
        try
        {
            Control[] olds = Controls.Cast<Control>().ToArray();
            Controls.Clear();
            foreach (Control c in olds)
            {
                try { c.Dispose(); } catch { }
            }
            webView = null;
            BackColor = Theme.Bg;
            BuildUi();
            ApplySettingsToUi();
            if (splitContainer != null && splitContainer.Width > 1000)
            {
                try
                {
                    splitContainer.SplitterDistance = Math.Max(splitContainer.Panel1MinSize,
                        splitContainer.Width - 448);
                }
                catch { }
            }
            UpdateSidebarWidth();
            if (logBox != null) logBox.Text = oldLog;
        }
        finally
        {
            ResumeLayout(true);
        }
        ApplyTitleBarTheme();
        string label = settings.ThemeMode == "dark" ? "深色" : settings.ThemeMode == "light" ? "浅色" : "跟随系统";
        AppendLog("已切换为「" + label + "」主题" + (settings.ThemeMode == "system" ? (Theme.IsDark ? "（当前深色）" : "（当前浅色）") : ""));
        _ = InitWebViewAsync();
    }

    private void ApplyTitleBarTheme()
    {
        try
        {
            if (!IsHandleCreated) return;
            int value = Theme.IsDark ? 1 : 0;
            // DWMWA_USE_IMMERSIVE_DARK_MODE：Win10 2004+ 为 20，旧版本尝试 19
            if (DwmSetWindowAttribute(Handle, 20, ref value, sizeof(int)) != 0)
                DwmSetWindowAttribute(Handle, 19, ref value, sizeof(int));
        }
        catch { }
    }

    [DllImport("dwmapi.dll")]
    private static extern int DwmSetWindowAttribute(IntPtr hwnd, int attr, ref int attrValue, int attrSize);

    private static Image LoadEmbeddedImage(string name)
    {
        using Stream s = Assembly.GetExecutingAssembly().GetManifestResourceStream(name);
        if (s == null) return null;
        using MemoryStream ms = new();
        s.CopyTo(ms);
        using MemoryStream imgStream = new(ms.ToArray());
        return Image.FromStream(imgStream);
    }

    protected override void OnHandleCreated(EventArgs e)
    {
        base.OnHandleCreated(e);
        ApplyTitleBarTheme();
    }

    private async Task InitWebViewAsync()
    {
        try
        {
            string dataDir = Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                "RainbowCat", "dy-xuhuohua", "WebView2");
            Directory.CreateDirectory(dataDir);
            CoreWebView2Environment env = await CoreWebView2Environment.CreateAsync(null, dataDir);
            await webView.EnsureCoreWebView2Async(env);
            CoreWebView2 core = webView.CoreWebView2;
            core.Settings.IsWebMessageEnabled = true;
            core.Settings.AreDevToolsEnabled = false;
            core.Settings.IsStatusBarEnabled = false;
            core.Settings.IsPasswordAutosaveEnabled = true;
            core.Settings.IsGeneralAutofillEnabled = true;
            core.Settings.AreDefaultContextMenusEnabled = true;
            await core.AddScriptToExecuteOnDocumentCreatedAsync(BridgeScript);
            core.WebMessageReceived += OnWebMessageReceived;
            core.NavigationStarting += OnNavigationStarting;
            core.NewWindowRequested += OnNewWindowRequested;
            core.NavigationCompleted += async (_, _) =>
            {
                await RefreshAccountStateAsync();
            };
            core.ProcessFailed += (_, args) =>
            {
                try
                {
                    BeginInvoke(new Action(() => AppendLog("内嵌浏览器进程异常：" + args.ProcessFailedKind)));
                }
                catch { }
            };
            webReady = true;
            webLoadingLabel.Visible = false;
            core.Navigate(ChatUrl);
            SetTaskButtons();
            AppendLog("已打开抖音聊天页：请在页面内完成登录（登录状态会自动保存在本机）");
            await RefreshAccountStateAsync();
        }
        catch (Exception ex)
        {
            webLoadingLabel.Text = "内嵌浏览器初始化失败：\n" + ex.Message
                + "\n\n请确认系统已安装 Microsoft Edge WebView2 Runtime。";
            AppendLog("WebView2 初始化失败：" + ex.Message);
        }
    }

    private async Task RefreshAccountStateAsync()
    {
        if (!webReady || webView == null || webView.IsDisposed || webView.CoreWebView2 == null) return;
        try
        {
            var cookies = await webView.CoreWebView2.CookieManager.GetCookiesAsync("https://www.douyin.com");
            bool logged = false;
            foreach (CoreWebView2Cookie c in cookies)
            {
                if (c.Name == "sessionid" || c.Name == "sessionid_ss" || c.Name == "sid_tt")
                {
                    logged = true;
                    break;
                }
            }
            UpdateAccountState(logged);
        }
        catch
        {
            // 忽略读取 Cookie 失败，保持上一次状态
        }
    }

    private void UpdateAccountState(bool logged)
    {
        if (InvokeRequired)
        {
            try { BeginInvoke(new Action<bool>(UpdateAccountState), logged); } catch { }
            return;
        }
        if (accountStatusLabel != null)
        {
            accountStatusLabel.Text = logged ? "已登录 · 登录状态保存在本机" : "未登录 · 请在左侧内嵌网页登录";
            accountStatusLabel.ForeColor = logged ? Theme.Green : Theme.Sub;
        }
        if (accountDot != null) SetDotColor(accountDot, logged ? Theme.Green : Theme.Warn);
    }

    private async Task LogoutAsync()
    {
        if (!webReady) return;
        DialogResult confirm = MessageBox.Show(this,
            "确定退出当前抖音账号吗？\n\n将清除本机保存的登录 Cookie、网页缓存与本地存储，然后重新打开抖音登录页，方便更换其他账号。",
            "退出登录", MessageBoxButtons.YesNo, MessageBoxIcon.Question,
            MessageBoxDefaultButton.Button2);
        if (confirm != DialogResult.Yes) return;

        if (taskRunning) StopTask("已退出登录，当前任务已中断");
        btnLogout.Enabled = false;
        statusLabel.Text = "正在退出登录并清理本机登录数据…";
        try
        {
            CoreWebView2 core = webView.CoreWebView2;
            core.CookieManager.DeleteAllCookies();
            await core.Profile.ClearBrowsingDataAsync(CoreWebView2BrowsingDataKinds.AllProfile);
            core.CookieManager.DeleteAllCookies();
            try { await core.ExecuteScriptAsync("try{localStorage.clear();sessionStorage.clear();}catch(e){}"); } catch { }
            UpdateAccountState(false);
            AppendLog("已退出登录：已清除本机登录 Cookie 与网页缓存");
            if (!webReady || webView.IsDisposed) return;
            core.Navigate(ChatUrl);
            statusLabel.Text = "已退出登录，请在左侧重新登录其他账号";
        }
        catch (Exception ex)
        {
            AppendLog("退出登录失败：" + ex.Message);
            MessageBox.Show(this, "退出登录失败：\n\n" + ex.Message, "退出登录失败",
                MessageBoxButtons.OK, MessageBoxIcon.Warning);
        }
        finally
        {
            if (btnLogout != null) btnLogout.Enabled = webReady && !taskRunning;
        }
    }

    private void OnNavigationStarting(object sender, CoreWebView2NavigationStartingEventArgs e)
    {
        if (taskRunning)
        {
            StopTask("页面发生跳转，当前任务已中断");
        }
    }

    private void OnNewWindowRequested(object sender, CoreWebView2NewWindowRequestedEventArgs e)
    {
        e.Handled = true;
        try
        {
            if (Uri.TryCreate(e.Uri, UriKind.Absolute, out Uri uri)
                && (uri.Host.EndsWith("douyin.com", StringComparison.OrdinalIgnoreCase)
                    || uri.Host.EndsWith("bytedance.com", StringComparison.OrdinalIgnoreCase)))
            {
                webView.CoreWebView2.Navigate(e.Uri);
            }
            else
            {
                OpenUrl(e.Uri);
            }
        }
        catch { }
    }

    private void OnWebMessageReceived(object sender, CoreWebView2WebMessageReceivedEventArgs e)
    {
        try
        {
            using JsonDocument doc = JsonDocument.Parse(e.WebMessageAsJson);
            JsonElement root = doc.RootElement;
            string type = root.TryGetProperty("type", out JsonElement tEl) ? (tEl.GetString() ?? "") : "";
            string msg = root.TryGetProperty("msg", out JsonElement mEl) ? (mEl.GetString() ?? "") : "";
            if (type == "log")
            {
                AppendLog(msg);
            }
            else if (type == "progress")
            {
                int pct = 0;
                if (root.TryGetProperty("pct", out JsonElement pEl))
                {
                    if (pEl.ValueKind == JsonValueKind.Number) pEl.TryGetInt32(out pct);
                    else int.TryParse(pEl.ToString(), out pct);
                }
                if (taskRunning)
                {
                    progressBar.Value = Math.Clamp(pct, 0, 100);
                    statusLabel.Text = "正在执行 " + progressBar.Value + "%"
                        + (msg.Length > 0 ? " · " + msg : "");
                    int v = progressBar.Value;
                    int bucket = v >= 100 ? 4 : v / 25;
                    if (v > 0 && bucket != lastProgressNotifyBucket)
                    {
                        lastProgressNotifyBucket = bucket;
                        lastProgressNotifyAt = DateTime.Now;
                        ShowNativeNotification("任务进度 " + v + "%",
                            msg.Length > 0 ? msg : "正在处理中…", ToolTipIcon.Info);
                    }
                }
            }
            else if (type == "done")
            {
                string status = root.TryGetProperty("status", out JsonElement sEl) ? (sEl.GetString() ?? "") : "";
                bool ok = status.Equals("success", StringComparison.OrdinalIgnoreCase)
                    || status.Equals("ok", StringComparison.OrdinalIgnoreCase);
                FinishTask(ok, msg);
            }
        }
        catch (Exception ex)
        {
            AppendLog("处理网页消息失败：" + ex.Message);
        }
    }

    private void AppendLog(string msg)
    {
        if (msg == null) return;
        if (InvokeRequired)
        {
            try { BeginInvoke(new Action<string>(AppendLog), msg); } catch { }
            return;
        }
        try
        {
            string line = "[" + DateTime.Now.ToString("HH:mm:ss") + "] " + msg + Environment.NewLine;
            if (logBox.TextLength > 50000)
            {
                logBox.Text = logBox.Text.Substring(logBox.TextLength - 30000);
            }
            logBox.AppendText(line);
            logBox.SelectionStart = logBox.TextLength;
            logBox.ScrollToCaret();
        }
        catch { }
    }

    private void ApplySettingsToUi()
    {
        messageInput.Box.Text = string.IsNullOrWhiteSpace(settings.MessageText) ? DefaultMessages : settings.MessageText;
        friendCountNum.Value = Math.Clamp(settings.FriendCount, 0, 100);
        apiKeyInput.Box.Text = settings.ApiKey ?? "";
        apiUrlInput.Box.Text = string.IsNullOrWhiteSpace(settings.ApiUrl) ? DefaultApiUrl : settings.ApiUrl;
        apiModelInput.Box.Text = string.IsNullOrWhiteSpace(settings.ApiModel) ? DefaultApiModel : settings.ApiModel;
        hourNum.Value = Math.Clamp(settings.Hour, 0, 23);
        minuteNum.Value = Math.Clamp(settings.Minute, 0, 59);
        jitterNum.Value = Math.Clamp(settings.JitterMinutes, 0, 180);
        autoToggle.Checked = settings.AutoEnabled;
        if (autoStartToggle != null) autoStartToggle.Checked = settings.AutoStart;
        if (trayToggle != null) trayToggle.Checked = settings.MinimizeToTray;
        if (autoToggle.Checked) ComputeNextRun();
        if (!string.IsNullOrWhiteSpace(settings.LastResult))
        {
            statusLabel.Text = "上次结果：" + settings.LastResult;
        }
    }

    private void SaveUiToSettings()
    {
        settings.MessageText = messageInput.Box.Text;
        settings.FriendCount = (int)friendCountNum.Value;
        settings.ApiKey = apiKeyInput.Box.Text.Trim();
        settings.ApiUrl = apiUrlInput.Box.Text.Trim();
        settings.ApiModel = apiModelInput.Box.Text.Trim();
        settings.AutoEnabled = autoToggle.Checked;
        settings.Hour = (int)hourNum.Value;
        settings.Minute = (int)minuteNum.Value;
        settings.JitterMinutes = (int)jitterNum.Value;
        if (autoStartToggle != null) settings.AutoStart = autoStartToggle.Checked;
        if (trayToggle != null) settings.MinimizeToTray = trayToggle.Checked;
    }

    private void ComputeNextRun()
    {
        int h = (int)hourNum.Value;
        int m = (int)minuteNum.Value;
        int jitter = (int)jitterNum.Value;
        int extra = jitter > 0 ? Random.Shared.Next(0, jitter + 1) : 0;
        DateTime candidate = DateTime.Today.AddHours(h).AddMinutes(m).AddMinutes(extra);
        if (candidate <= DateTime.Now.AddSeconds(5)) candidate = candidate.AddDays(1);
        nextRun = candidate;
        AppendLog("下一次自动发送：" + nextRun.ToString("M月d日 HH:mm"));
    }

    private async Task OnScheduleTickAsync()
    {
        if (!autoToggle.Checked || taskRunning || !webReady) return;
        if (nextRun == DateTime.MinValue)
        {
            ComputeNextRun();
            return;
        }
        if (DateTime.Now >= nextRun)
        {
            ComputeNextRun();
            await StartTaskAsync(true);
        }
    }

    private async Task StartTaskAsync(bool scheduled)
    {
        if (!webReady)
        {
            AppendLog("内嵌浏览器尚未就绪，请稍候");
            return;
        }
        if (taskRunning)
        {
            AppendLog("任务正在执行中，请稍候");
            return;
        }
        SaveUiToSettings();
        settings.Save();
        currentTaskScheduled = scheduled;
        taskRunning = true;
        lastProgressNotifyBucket = -1;
        SetTaskButtons();
        progressBar.Value = 0;
        statusLabel.Text = "正在准备文案并注入自动化脚本…";
        ShowNativeNotification("任务开始",
            scheduled ? "每日定时任务已启动，正在准备发送…" : "手动任务已启动，正在准备发送…",
            ToolTipIcon.Info);

        string message = await PickMessageAsync();
        int expected = (int)friendCountNum.Value;
        AppendLog((scheduled ? "[定时任务] " : "") + "任务开始，准备发送：" + message);
        try
        {
            string cfg = "window.__SPARK_TASK__ = " + JsonSerializer.Serialize(new Dictionary<string, object>
            {
                ["message"] = message,
                ["maxFriends"] = 100,
                ["expectedFriends"] = expected
            }) + ";";
            await webView.CoreWebView2.ExecuteScriptAsync(cfg);
            await webView.CoreWebView2.ExecuteScriptAsync(sparkJs);
        }
        catch (Exception ex)
        {
            taskRunning = false;
            SetTaskButtons();
            statusLabel.Text = "任务启动失败";
            AppendLog("注入脚本失败：" + ex.Message);
            ShowNativeNotification("续火花失败", "任务启动失败：" + ex.Message, ToolTipIcon.Error);
        }
    }

    private async Task<string> PickMessageAsync()
    {
        string key = apiKeyInput.Box.Text.Trim();
        if (key.Length > 0)
        {
            try
            {
                string url = apiUrlInput.Box.Text.Trim();
                if (url.Length == 0) url = DefaultApiUrl;
                string model = apiModelInput.Box.Text.Trim();
                if (model.Length == 0) model = DefaultApiModel;

                using HttpRequestMessage req = new(HttpMethod.Post, url);
                req.Headers.Authorization = new AuthenticationHeaderValue("Bearer", key);
                string payload = JsonSerializer.Serialize(new Dictionary<string, object>
                {
                    ["model"] = model,
                    ["messages"] = new object[]
                    {
                        new Dictionary<string, string>
                        {
                            ["role"] = "user",
                            ["content"] = "请生成一句简短自然的中文抖音续火花问候语，不超过25个字，只输出这一句话，不要解释。"
                        }
                    },
                    ["max_tokens"] = 80,
                    ["temperature"] = 0.9
                });
                req.Content = new StringContent(payload, Encoding.UTF8, "application/json");
                using HttpResponseMessage resp = await http.SendAsync(req);
                string body = await resp.Content.ReadAsStringAsync();
                if (!resp.IsSuccessStatusCode)
                    throw new Exception("HTTP " + (int)resp.StatusCode);
                using JsonDocument doc = JsonDocument.Parse(body);
                string text = doc.RootElement.GetProperty("choices")[0]
                    .GetProperty("message").GetProperty("content").GetString() ?? "";
                text = text.Trim().Trim('"', '“', '”', '\'', '‘', '’', '\r', '\n');
                if (text.Length > 0)
                {
                    AppendLog("AI 文案生成成功：" + text);
                    return text;
                }
            }
            catch (Exception ex)
            {
                AppendLog("AI 文案生成失败，回退本地文案：" + ex.Message);
            }
        }
        return PickLocalMessage(messageInput.Box.Text);
    }

    private static string PickLocalMessage(string raw)
    {
        List<string> list = new();
        if (!string.IsNullOrWhiteSpace(raw))
        {
            foreach (string line in raw.Split(new[] { '\r', '\n' }, StringSplitOptions.RemoveEmptyEntries))
            {
                string s = line.Trim();
                if (s.Length > 0) list.Add(s);
            }
        }
        if (list.Count == 0)
        {
            foreach (string line in DefaultMessages.Split('\n'))
            {
                string s = line.Trim();
                if (s.Length > 0) list.Add(s);
            }
        }
        if (list.Count == 0) return "今天也来续个火花🔥";
        return list[Random.Shared.Next(list.Count)];
    }

    private void StopTask(string reason)
    {
        if (!taskRunning) return;
        taskRunning = false;
        SetTaskButtons();
        progressBar.Value = 0;
        statusLabel.Text = reason;
        AppendLog(reason);
        ShowNativeNotification("任务已停止", reason, ToolTipIcon.Warning);
        try
        {
            if (webReady) webView.CoreWebView2.Navigate(ChatUrl);
        }
        catch { }
    }

    private void FinishTask(bool success, string message)
    {
        if (!taskRunning) return;
        taskRunning = false;
        SetTaskButtons();
        if (success) progressBar.Value = 100;
        string safeMsg = string.IsNullOrWhiteSpace(message)
            ? (success ? "消息已发送" : "任务失败")
            : message.Trim();
        statusLabel.Text = success ? "续火花完成" : "续火花失败";
        AppendLog((success ? "任务成功：" : "任务失败：") + safeMsg);
        settings.LastResult = (success ? "成功 · " : "失败 · ") + safeMsg;
        settings.LastResultTime = DateTime.Now.ToString("M月d日 HH:mm");
        settings.Save();
        ShowNativeNotification(success ? "续火花完成" : "续火花失败", safeMsg,
            success ? ToolTipIcon.Info : ToolTipIcon.Error);
        if (!currentTaskScheduled)
        {
            MessageBox.Show(this, safeMsg, success ? "续火花成功" : "续火花失败",
                MessageBoxButtons.OK,
                success ? MessageBoxIcon.Information : MessageBoxIcon.Warning);
        }
    }

    private void SetTaskButtons()
    {
        if (btnStart != null) btnStart.Enabled = webReady && !taskRunning;
        if (btnStop != null) btnStop.Enabled = taskRunning;
        if (btnLogout != null) btnLogout.Enabled = webReady && !taskRunning;
    }

    private async Task CheckUpdatesAsync()
    {
        if (updating) return;
        updating = true;
        btnUpdate.Enabled = false;
        statusLabel.Text = "正在检查更新…";
        try
        {
            using HttpRequestMessage req = new(HttpMethod.Get,
                "https://api.github.com/repos/" + Repo + "/releases/latest");
            req.Headers.UserAgent.ParseAdd("dy-xuhuohua-Windows/" + AppVersion);
            req.Headers.Accept.ParseAdd("application/vnd.github+json");
            using HttpResponseMessage resp = await http.SendAsync(req);
            string text = await resp.Content.ReadAsStringAsync();
            if (!resp.IsSuccessStatusCode)
                throw new Exception("GitHub API 返回 HTTP " + (int)resp.StatusCode);
            using JsonDocument doc = JsonDocument.Parse(text);
            JsonElement root = doc.RootElement;
            string tag = root.TryGetProperty("tag_name", out JsonElement tagEl)
                ? (tagEl.GetString() ?? "").Trim() : "";
            string body = root.TryGetProperty("body", out JsonElement bodyEl)
                ? (bodyEl.GetString() ?? "") : "";
            string html = root.TryGetProperty("html_url", out JsonElement htmlEl)
                ? (htmlEl.GetString() ?? ReleasesUrl) : ReleasesUrl;
            if (!IsNewerVersion(tag, AppVersion))
            {
                statusLabel.Text = "当前已是最新版本 v" + AppVersion;
                AppendLog("检查更新：当前已是最新版本 v" + AppVersion);
                MessageBox.Show(this, "当前已是最新版本 v" + AppVersion, "检查更新",
                    MessageBoxButtons.OK, MessageBoxIcon.Information);
                return;
            }

            string assetUrl = null;
            string assetName = null;
            if (root.TryGetProperty("assets", out JsonElement assets) && assets.ValueKind == JsonValueKind.Array)
            {
                foreach (JsonElement a in assets.EnumerateArray())
                {
                    string name = a.TryGetProperty("name", out JsonElement nEl) ? (nEl.GetString() ?? "") : "";
                    string lower = name.ToLowerInvariant();
                    string url = a.TryGetProperty("browser_download_url", out JsonElement uEl)
                        ? (uEl.GetString() ?? "") : "";
                    if (url.Length == 0) continue;
                    bool isWinAsset = lower.EndsWith(".exe") || lower.EndsWith(".zip");
                    if (!isWinAsset) continue;
                    bool preferred = lower.Contains("windows") || lower.Contains("win-x64") || lower.Contains("xuhuohua");
                    if (assetUrl == null || preferred)
                    {
                        assetUrl = url;
                        assetName = name;
                        if (preferred) break;
                    }
                }
            }

            string notes = CleanMarkdownForDialog(body);
            if (string.IsNullOrEmpty(assetUrl))
            {
                DialogResult open = MessageBox.Show(this,
                    "发现新版本 " + tag + "\n\n" + notes + "\n\n未找到 Windows 安装包，是否打开发行页？",
                    "发现新版本", MessageBoxButtons.YesNo, MessageBoxIcon.Information);
                if (open == DialogResult.Yes) OpenUrl(html);
                return;
            }

            DialogResult result = MessageBox.Show(this,
                "发现新版本 " + tag + "\n\n" + notes + "\n\n是否在应用内下载 Windows 新版？\n下载完成后会自动启动新版本。",
                "发现新版本", MessageBoxButtons.YesNo, MessageBoxIcon.Information);
            if (result == DialogResult.Yes)
            {
                await DownloadWindowsUpdateAsync(assetUrl, assetName);
            }
        }
        catch (Exception ex)
        {
            AppendLog("检查更新失败：" + ex.Message);
            statusLabel.Text = "检查更新失败";
            MessageBox.Show(this, "检查更新失败：\n\n" + ex.Message, "检查更新失败",
                MessageBoxButtons.OK, MessageBoxIcon.Warning);
        }
        finally
        {
            updating = false;
            btnUpdate.Enabled = true;
        }
    }

    private async Task DownloadWindowsUpdateAsync(string assetUrl, string assetName)
    {
        try
        {
            string dir = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.UserProfile),
                "Downloads", "dy-xuhuohua-updates");
            Directory.CreateDirectory(dir);
            string fileName = string.IsNullOrWhiteSpace(assetName)
                ? "dy-xuhuohua-windows-update.exe"
                : Path.GetFileName(assetName);
            string path = Path.Combine(dir, fileName);
            AppendLog("开始下载 Windows 新版：" + fileName);
            using HttpResponseMessage resp = await http.GetAsync(assetUrl, HttpCompletionOption.ResponseHeadersRead);
            if (!resp.IsSuccessStatusCode)
                throw new Exception("下载服务器返回 HTTP " + (int)resp.StatusCode);
            long total = resp.Content.Headers.ContentLength ?? 0;
            using (Stream input = await resp.Content.ReadAsStreamAsync())
            using (FileStream output = File.Create(path))
            {
                byte[] buffer = new byte[81920];
                long read = 0;
                long lastTick = 0;
                int n;
                while ((n = await input.ReadAsync(buffer)) > 0)
                {
                    await output.WriteAsync(buffer.AsMemory(0, n));
                    read += n;
                    long now = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
                    if (now - lastTick >= 160)
                    {
                        lastTick = now;
                        int pct = total > 0 ? (int)Math.Min(99, read * 100 / total) : 0;
                        progressBar.Value = pct;
                        statusLabel.Text = "正在下载 Windows 新版 " + pct + "%";
                    }
                }
            }
            progressBar.Value = 100;
            statusLabel.Text = "Windows 新版下载完成，正在启动安装包…";
            AppendLog("Windows 新版已下载到：" + path);
            Process.Start(new ProcessStartInfo(path) { UseShellExecute = true });
        }
        catch (Exception ex)
        {
            AppendLog("下载 Windows 新版失败：" + ex.Message);
            MessageBox.Show(this, "下载 Windows 新版失败：\n\n" + ex.Message, "更新失败",
                MessageBoxButtons.OK, MessageBoxIcon.Warning);
        }
    }

    private static string CleanMarkdownForDialog(string body)
    {
        // 客户端仅展示 Release 的「### 新增」分节，并只保留 Windows 端与双端通用内容。
        string result = ReleaseNotesFilter.Filter(body);
        if (result.Length == 0) return "本次更新以修复与优化为主";
        return result.Length > 2400 ? result.Substring(0, 2400) + "…" : result;
    }

    private static bool IsNewerVersion(string latest, string current)
    {
        int[] a = ParseVersion(latest);
        int[] b = ParseVersion(current);
        int n = Math.Max(a.Length, b.Length);
        for (int i = 0; i < n; i++)
        {
            int x = i < a.Length ? a[i] : 0;
            int y = i < b.Length ? b[i] : 0;
            if (x != y) return x > y;
        }
        return false;
    }

    private static int[] ParseVersion(string version)
    {
        List<int> parts = new();
        StringBuilder num = new();
        string v = (version ?? "").Trim().TrimStart('v', 'V');
        foreach (char c in v)
        {
            if (c >= '0' && c <= '9')
            {
                num.Append(c);
            }
            else if (num.Length > 0)
            {
                if (int.TryParse(num.ToString(), out int n)) parts.Add(n);
                num.Clear();
                if (parts.Count >= 4) break;
            }
        }
        if (num.Length > 0 && parts.Count < 4 && int.TryParse(num.ToString(), out int last)) parts.Add(last);
        if (parts.Count == 0) parts.Add(0);
        return parts.ToArray();
    }

    private void OpenUrl(string url)
    {
        try
        {
            Process.Start(new ProcessStartInfo(url) { UseShellExecute = true });
        }
        catch (Exception ex)
        {
            AppendLog("无法打开链接：" + ex.Message);
        }
    }

    private void OpenQqGroup()
    {
        try
        {
            Process.Start(new ProcessStartInfo(QqUrl) { UseShellExecute = true });
        }
        catch
        {
            try { Clipboard.SetText(QqGroup); } catch { }
            MessageBox.Show(this,
                "无法打开 QQ 群链接。\n\n已复制群号 " + QqGroup + "，请打开 QQ 搜索该群号加入交流群。",
                "QQ 交流群", MessageBoxButtons.OK, MessageBoxIcon.Information);
        }
    }

    private void ShowAboutDialog()
    {
        using Form dlg = new()
        {
            Text = "关于续火花助手",
            ClientSize = new Size(470, 580),
            BackColor = Theme.Bg,
            FormBorderStyle = FormBorderStyle.FixedDialog,
            MaximizeBox = false,
            MinimizeBox = false,
            ShowInTaskbar = false,
            StartPosition = FormStartPosition.CenterParent,
            Font = Theme.UiFont(9F)
        };
        try { if (Icon != null) dlg.Icon = Icon; } catch { }

        CardPanel hero = new()
        {
            Location = new Point(18, 18),
            Size = new Size(434, 112),
            CornerRadius = 20,
            BackColor = Theme.HeroFill,
            BorderColor = Theme.HeroBorder,
            BorderWidth = 1
        };
        Label name = Ui.Label("续火花助手", 15F, Theme.Text, true, Theme.HeroFill);
        name.Location = new Point(18, 15);
        TagBadge ver = new("Windows 版 v" + AppVersion, Theme.Card, Theme.Primary)
        {
            Location = new Point(126, 17)
        };
        Label slogan = Ui.Label("让每一簇火花，都不缺席。", 10.5F, Theme.Text, true, Theme.HeroFill);
        slogan.Location = new Point(18, 50);
        Label desc = new()
        {
            Text = "在 Windows 上通过内嵌 Edge 浏览器登录抖音网页版，本地自动续火花。",
            AutoSize = false,
            Size = new Size(326, 34),
            Font = Theme.UiFont(8.8F),
            ForeColor = Theme.Sub,
            BackColor = Theme.HeroFill,
            Location = new Point(18, 76),
            UseMnemonic = false
        };
        hero.Controls.Add(name);
        hero.Controls.Add(ver);
        hero.Controls.Add(slogan);
        hero.Controls.Add(desc);
        try
        {
            Image flame = LoadEmbeddedImage("flame.png");
            if (flame != null)
            {
                PictureBox logo = new()
                {
                    Image = flame,
                    SizeMode = PictureBoxSizeMode.Zoom,
                    BackColor = Theme.HeroFill,
                    Location = new Point(350, 20),
                    Size = new Size(64, 64),
                    TabStop = false
                };
                logo.Disposed += (_, _) => flame.Dispose();
                hero.Controls.Add(logo);
                logo.BringToFront();
            }
        }
        catch { }

        CardPanel body = new()
        {
            Location = new Point(18, 144),
            Size = new Size(434, 358),
            CornerRadius = 20,
            BackColor = Theme.Card,
            BorderColor = Theme.CardBorder,
            BorderWidth = 1,
            Padding = new Padding(18, 14, 18, 14)
        };
        Label bodyText = new()
        {
            Dock = DockStyle.Fill,
            AutoSize = false,
            Font = Theme.UiFont(8.8F),
            ForeColor = Theme.LogText,
            BackColor = Theme.Card,
            UseMnemonic = false,
            Text = "版本：v" + AppVersion + "（Android 与 Windows 同版本同步发布）\r\n\r\n"
                 + "主要功能\r\n"
                 + "• 在内置抖音网页版中模拟真人点击、输入和发送，不直接调用发消息接口，保留官方登录与风控链路\r\n"
                 + "• 自动识别一对一火花好友、跳过群聊，本地文案与 AI 文案均可选\r\n"
                 + "• 每日定时自动发送 + 随机延迟；支持开机自启动、最小化到托盘后后台常驻，并显示系统通知（开始 / 进度 / 完成 / 失败）\r\n"
                 + "• 支持跟随系统 / 浅色 / 深色主题，圆角应用图标与透明火苗标识\r\n"
                 + "• 应用内检查更新并下载 Windows 新版；支持退出登录 / 更换账号\r\n"
                 + "• 官网、QQ 交流群（" + QqGroup + "）、赞赏码入口\r\n\r\n"
                 + "隐私与声明\r\n"
                 + "登录状态、设置与 API Key 仅保存在本机，不收集、不上传用户数据。\r\n"
                 + "本工具为个人学习与开源项目，与抖音、字节跳动及其关联公司无关；模拟网页操作相对降低风控风险，但不承诺不会被封号，请自行评估并遵守平台规则。"
        };
        body.Controls.Add(bodyText);

        UiButton ok = Ui.Button("知道了", UiButtonStyle.Primary, 38);
        ok.AutoSize = false;
        ok.Size = new Size(120, 38);
        ok.Location = new Point((dlg.ClientSize.Width - 120) / 2, 520);
        ok.CornerRadius = 19;
        ok.Click += (_, _) => dlg.Close();

        dlg.Controls.Add(hero);
        dlg.Controls.Add(body);
        dlg.Controls.Add(ok);
        dlg.ShowDialog(this);
    }

    private void ShowDonateDialog()
    {
        try
        {
            using Stream s = Assembly.GetExecutingAssembly().GetManifestResourceStream("donate_qr_code.png");
            if (s == null)
            {
                OpenUrl(SiteUrl);
                return;
            }
            using MemoryStream ms = new();
            s.CopyTo(ms);
            using MemoryStream imgStream = new(ms.ToArray());
            using Image img = Image.FromStream(imgStream);
            using Form dlg = new()
            {
                Text = AuthorName + " 的赞赏码",
                StartPosition = FormStartPosition.CenterParent,
                FormBorderStyle = FormBorderStyle.FixedDialog,
                MaximizeBox = false,
                MinimizeBox = false,
                BackColor = Theme.Card,
                ClientSize = new Size(380, 470),
                Font = Theme.UiFont(9F)
            };
            PictureBox pic = new()
            {
                Dock = DockStyle.Fill,
                SizeMode = PictureBoxSizeMode.Zoom,
                Image = img,
                BackColor = Theme.Card,
                Padding = new Padding(20)
            };
            Label tip = new()
            {
                Text = "打开对应 App 扫一扫，赞赏完全自愿",
                Dock = DockStyle.Bottom,
                Height = 44,
                BackColor = Theme.Card,
                TextAlign = ContentAlignment.MiddleCenter,
                ForeColor = Theme.Sub
            };
            dlg.Controls.Add(pic);
            dlg.Controls.Add(tip);
            dlg.ShowDialog(this);
        }
        catch (Exception ex)
        {
            AppendLog("无法显示赞赏码：" + ex.Message);
            OpenUrl(SiteUrl);
        }
    }

    private void timerStopSafe()
    {
        try { scheduleTimer.Stop(); } catch { }
    }
}