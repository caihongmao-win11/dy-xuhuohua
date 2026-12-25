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
    private const string AppVersion = "1.7";
    private const string Repo = "caihongmao-win11/dy-xuhuohua";
    private const string ReleasesUrl = "https://github.com/" + Repo + "/releases/latest";
    private const string SiteUrl = "https://dy-xuhuohua.chm666.top/";
    /// <summary>更新下载入口：官网下载页（v1.7 起不再跳转网盘，页面内可选夸克 / 迅雷网盘）。</summary>
    private const string DownloadPageUrl = "https://dy-xuhuohua.chm666.top/#download";
    private const string GuideUrl = "https://github.com/" + Repo
        + "/blob/main/%E7%BB%AD%E7%81%AB%E8%8A%B1%E5%8A%A9%E6%89%8B-%E4%BD%BF%E7%94%A8%E8%AF%B4%E6%98%8E.md";
    private const string AuthorName = "彩虹猫-win11";
    private const string ChatUrl = "https://www.douyin.com/chat";
    private const string QqGroup = "1138412014";
    private const string QqUrl = "https://qun.qq.com/universal-share/share?ac=1&authKey=apYFdSnUcjZoKBMAvMAv29hwzPUct7Bb5IVUFbUWInOwUsSoZxRK3JnRMatoORrI&busi_data=eyJncm91cENvZGUiOiIxMTM4NDEyMDE0IiwidG9rZW4iOiJhS3VMZ0hKQ0ZyV2h5WThNbDZvd3RqeE9JVzRzTDh1N2gwMTFiWE9wVldiemNLaG9VdUJwNVVDTmtsTktwOWs4IiwidWluIjoiNDAwNzQ2NTAifQ%3D%3D&data=dIKUX9TKnYhEz6owWgseuHkwgJ5bMs0VjYPh64gjFg4Wa1nkRi_wxulJDIidZvya98g0OI94CBVc-18MpR1Rgg&svctype=4&tempid=h5_group_info";

    private const string DefaultMessages =
        "今天也来续个火花🔥\n打卡～\n别忘了我们的火花🔥\n在忙啥呢\n滴，今日份续火花";
    private const string DefaultApiUrl = "https://api.deepseek.com/chat/completions";
    private const string DefaultApiModel = "deepseek-chat";

    private const int TAB_HOME = 0;
    private const int TAB_FRIENDS = 1;
    private const int TAB_SETTINGS = 2;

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
    },
    onFriends: function(json){
      try { window.chrome.webview.postMessage({type:'friends', json:String(json == null ? '' : json)}); } catch(e) {}
    }
  };
})();
";

    private readonly AppSettings settings;
    private readonly string sparkJs;
    private readonly HttpClient http = new() { Timeout = TimeSpan.FromMinutes(10) };
    private readonly System.Windows.Forms.Timer scheduleTimer = new() { Interval = 20000 };

    // —— 窗口骨架 ——
    private Panel mainHost;
    private PillNav nav;
    private readonly Panel[] pages = new Panel[3];
    private int currentTab = TAB_HOME;

    // —— 内嵌浏览器 ——
    private WebView2 webView;
    private Label webLoadingLabel;
    private UiButton btnBackChat;
    private UiButton btnReload;

    // —— 首页 ——
    private ScrollCol homeCol;
    private int bannerRow = -1;
    private CardPanel updateBanner;
    private Label bannerTitle;
    private Label bannerSub;
    private HeroCard heroCard;
    private Label statFriendsLabel;
    private Label statSentLabel;
    private Label statDaysLabel;
    private UiButton btnStart;
    private UiButton btnStop;
    private Label loginStatusValue;
    private Label nextTimeValue;
    private Label lastResultValue;
    private Panel accountDot;
    private Label accountStatusLabel;
    private UiButton btnLogout;
    private ToggleSwitch autoToggle;
    private NumericUpDown hourNum;
    private NumericUpDown minuteNum;
    private NumericUpDown jitterNum;
    private NumericUpDown gapNum;
    private Label detectedTotalLabel;
    private InputBox messageInput;
    private InputBox apiKeyInput;
    private InputBox apiUrlInput;
    private InputBox apiModelInput;
    private RoundedProgressBar progressBar;
    private Label statusLabel;
    private TextBox logBox;
    private UiButton btnSaveHome;

    // —— 好友页 ——
    private ScrollCol friendsCol;
    private Label friendTimeLabel;
    private readonly SummaryCard[] summaryCards = new SummaryCard[3];

    // —— 设置页 ——
    private ScrollCol settingsCol;
    private Label versionLabel;
    private PillLabel updateStatusPill;
    private Label latestVersionLabel;
    private Label latestMetaLabel;
    private TextBox changelogBox;
    private Label lastCheckLabel;
    private UiButton btnUpdate;
    private UiButton btnDownload;
    private Label updateHintLabel;
    private readonly UiButton[] themeButtons = new UiButton[3];
    private ToggleSwitch autoStartToggle;
    private ToggleSwitch trayToggle;

    // —— 运行状态 ——
    private NotifyIcon trayIcon;
    private ContextMenuStrip trayMenu;

    private bool webReady = false;
    private bool taskRunning = false;
    private bool currentTaskScheduled = false;
    private bool updating = false;
    private bool isLogged = false;
    private DateTime nextRun = DateTime.MinValue;
    private bool allowExit = false;
    private bool startMinimized = false;
    private bool trayHintShown = false;
    private int lastProgressNotifyBucket = -1;
    private DateTime lastProgressNotifyAt = DateTime.MinValue;

    // —— 更新状态 ——
    private bool hasUpdate = false;
    private string latestTag = "";
    private string latestName = "";
    private string latestBody = "";
    private string latestUrl = "";
    private string latestPublished = "";
    private string lastError = "";
    private long lastCheckTime = 0;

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
        Width = 1380;
        Height = 900;
        MinimumSize = new Size(1120, 740);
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

    private static void SetDotColor(Panel dot, Color color)
    {
        if (dot == null) return;
        dot.BackColor = color;
        using GraphicsPath path = Theme.RoundPath(new RectangleF(0, 0, dot.Width, dot.Height), dot.Width / 2F);
        Region old = dot.Region;
        dot.Region = new Region(path);
        old?.Dispose();
    }

    private static void AttachClick(Control root, Action action)
    {
        if (root == null) return;
        root.Cursor = Cursors.Hand;
        root.Click += (_, _) => action?.Invoke();
        foreach (Control c in root.Controls) AttachClick(c, action);
    }

    /// <summary>可滚动的单列布局容器（内容宽度随容器自适应）。</summary>
    private sealed class ScrollCol
    {
        public readonly Panel Scroll;
        public readonly TableLayoutPanel Table;
        private readonly int sidePad;
        private readonly List<float> heights = new();

        public ScrollCol(int topPad, int sidePad = 16, int bottomPad = 16)
        {
            this.sidePad = sidePad;
            Scroll = new Panel
            {
                Dock = DockStyle.Fill,
                AutoScroll = true,
                BackColor = Theme.Bg,
                Padding = new Padding(0)
            };
            Table = new TableLayoutPanel
            {
                AutoSize = false,
                ColumnCount = 1,
                BackColor = Theme.Bg,
                Location = new Point(sidePad, topPad),
                Margin = new Padding(0),
                Padding = new Padding(0)
            };
            Table.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100F));
            Scroll.Controls.Add(Table);
            Scroll.Resize += (_, _) => SyncWidth();
            Scroll.Controls.Add(new Panel
            {
                Dock = DockStyle.Bottom,
                Height = bottomPad,
                BackColor = Theme.Bg
            });
        }

        public void SyncWidth()
        {
            if (Scroll == null || Table == null) return;
            int w = Math.Max(300, Scroll.ClientSize.Width - sidePad * 2 - 18);
            if (Table.Width != w) Table.Width = w;
        }

        public int Add(Control c, int height, int gapAfter = 10)
        {
            Table.SuspendLayout();
            c.Dock = DockStyle.Fill;
            c.Margin = new Padding(0, 0, 0, gapAfter);
            float rowH = height + gapAfter;
            heights.Add(rowH);
            Table.RowStyles.Add(new RowStyle(SizeType.Absolute, rowH));
            int row = Table.RowStyles.Count - 1;
            Table.Controls.Add(c, 0, row);
            Table.Height = (int)Math.Max(120F, SumHeight() + 16F);
            Table.ResumeLayout();
            return row;
        }

        private float SumHeight()
        {
            float total = 0;
            foreach (float h in heights) total += h;
            return total;
        }

        public void SetRowHeight(int row, float rowHeight)
        {
            if (row < 0 || row >= heights.Count) return;
            heights[row] = rowHeight;
            Table.RowStyles[row].Height = rowHeight;
            Table.Height = (int)Math.Max(120F, SumHeight() + 16F);
        }

        public void Clear()
        {
            Table.SuspendLayout();
            Control[] olds = Table.Controls.Cast<Control>().ToArray();
            Table.Controls.Clear();
            foreach (Control c in olds)
            {
                try { c.Dispose(); } catch { }
            }
            Table.RowStyles.Clear();
            heights.Clear();
            Table.Height = 120;
            Table.ResumeLayout();
        }
    }

    private UiButton MakeSmallButton(string text, bool primary, int height = 34, int minWidth = 76)
    {
        UiButton b = Ui.Button(text, primary ? UiButtonStyle.Primary : UiButtonStyle.Secondary, height);
        int w = TextRenderer.MeasureText(text, b.Font).Width + 32;
        b.AutoSize = false;
        b.Size = new Size(Math.Max(minWidth, w), height);
        b.CornerRadius = height / 2;
        b.Margin = new Padding(0);
        return b;
    }

    private CardPanel MakeStatCard(Label valueOut, string caption)
    {
        CardPanel card = new()
        {
            Dock = DockStyle.Fill,
            CornerRadius = 20,
            BackColor = Theme.Card,
            BorderColor = Theme.CardBorder,
            BorderWidth = 1,
            Padding = new Padding(14, 12, 12, 10),
            Margin = new Padding(0)
        };
        TableLayoutPanel t = Ui.Table(1, Theme.Card, 2);
        SetRows(t, 34F, 22F);
        valueOut.Text = "—";
        valueOut.Dock = DockStyle.Fill;
        valueOut.TextAlign = ContentAlignment.MiddleLeft;
        valueOut.Font = Theme.UiFont(17F, FontStyle.Bold);
        valueOut.ForeColor = Theme.Text;
        valueOut.BackColor = Theme.Card;
        valueOut.Margin = new Padding(0);
        valueOut.UseMnemonic = false;
        Label cap = new()
        {
            Text = caption,
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(8.2F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        t.Controls.Add(valueOut, 0, 0);
        t.Controls.Add(cap, 0, 1);
        card.Controls.Add(t);
        return card;
    }

    private TableLayoutPanel MakeSwitchRow(string title, string sub, ToggleSwitch toggle, Color bg)
    {
        TableLayoutPanel row = Ui.Table(2, bg);
        SetCols(row, (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        row.Controls.Add(Ui.Stack(title, sub, bg), 0, 0);
        toggle.Anchor = AnchorStyles.Right;
        toggle.Margin = new Padding(8, 0, 2, 0);
        row.Controls.Add(toggle, 1, 0);
        return row;
    }

    private TableLayoutPanel MakeInfoRow(string label, Label valueOut, Color bg)
    {
        TableLayoutPanel row = Ui.Table(2, bg);
        SetCols(row, (SizeType.AutoSize, 0F), (SizeType.Percent, 100F));
        Label l = new()
        {
            Text = label,
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(9.6F),
            ForeColor = Theme.Text,
            BackColor = bg,
            AutoSize = true,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        valueOut.Text = "—";
        valueOut.Dock = DockStyle.Fill;
        valueOut.TextAlign = ContentAlignment.MiddleRight;
        valueOut.Font = Theme.UiFont(8.8F);
        valueOut.ForeColor = Theme.Sub;
        valueOut.BackColor = bg;
        valueOut.AutoEllipsis = true;
        valueOut.Margin = new Padding(12, 0, 0, 0);
        valueOut.UseMnemonic = false;
        row.Controls.Add(l, 0, 0);
        row.Controls.Add(valueOut, 1, 0);
        return row;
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
            Font = Theme.UiFont(8.4F),
            ForeColor = Theme.Sub,
            BackColor = bg,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        row.Controls.Add(l, 0, 0);
        row.Controls.Add(input, 1, 0);
        return row;
    }

    // ======================= 界面搭建 =======================

    private void BuildUi()
    {
        SuspendLayout();
        mainHost = new Panel { Dock = DockStyle.Fill, BackColor = Theme.Bg };

        pages[TAB_HOME] = BuildHomePage();
        pages[TAB_FRIENDS] = BuildFriendsPage();
        pages[TAB_SETTINGS] = BuildSettingsPage();
        foreach (Panel p in pages)
        {
            p.Dock = DockStyle.Fill;
            p.Visible = false;
            mainHost.Controls.Add(p);
        }

        nav = new PillNav { Dock = DockStyle.Bottom, Height = 72, BackColor = Theme.Bg };
        nav.SelectedIndexChanged += (_, _) => SelectTab(nav.SelectedIndex, false);

        Controls.Add(mainHost);
        Controls.Add(nav);

        RefreshFriendsUi();
        RefreshUpdateUi();
        RefreshHomeState();
        ResumeLayout(true);
        SelectTab(TAB_HOME, true);
    }

    private Panel BuildHomePage()
    {
        Panel page = new() { BackColor = Theme.Bg };
        TableLayoutPanel grid = Ui.Table(2, Theme.Bg);
        SetCols(grid, (SizeType.Percent, 100F), (SizeType.Absolute, 524F));
        grid.Dock = DockStyle.Fill;

        // —— 左：内嵌浏览器 ——
        Panel browserHost = new()
        {
            Dock = DockStyle.Fill,
            BackColor = Theme.Bg,
            Padding = new Padding(14, 12, 8, 14)
        };
        TableLayoutPanel browserCol = Ui.Table(1, Theme.Bg, 2);
        SetRows(browserCol, 42F, 100F);
        browserCol.Dock = DockStyle.Fill;
        browserCol.RowStyles[1] = new RowStyle(SizeType.Percent, 100F);

        TableLayoutPanel browserBar = Ui.Table(2, Theme.Bg);
        SetCols(browserBar, (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        Label browserTitle = new()
        {
            Text = "内嵌浏览器 · 抖音聊天页",
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(9.2F, FontStyle.Bold),
            ForeColor = Theme.Text,
            BackColor = Theme.Bg,
            Margin = new Padding(2, 0, 0, 0),
            UseMnemonic = false
        };
        browserBar.Controls.Add(browserTitle, 0, 0);
        FlowLayoutPanel browserBtns = new()
        {
            AutoSize = true,
            AutoSizeMode = AutoSizeMode.GrowAndShrink,
            WrapContents = false,
            FlowDirection = FlowDirection.RightToLeft,
            BackColor = Theme.Bg,
            Margin = new Padding(0),
            Padding = new Padding(0)
        };
        btnReload = MakeSmallButton("刷新页面", false, 32, 72);
        btnReload.Margin = new Padding(6, 0, 0, 0);
        btnReload.Click += (_, _) => { if (webReady) webView.Reload(); };
        btnBackChat = MakeSmallButton("回到聊天页", false, 32, 86);
        btnBackChat.Margin = new Padding(6, 0, 0, 0);
        btnBackChat.Click += (_, _) =>
        {
            if (!webReady) return;
            webView.CoreWebView2.Navigate(ChatUrl);
            AppendLog("已回到抖音聊天页");
        };
        browserBtns.Controls.Add(btnReload);
        browserBtns.Controls.Add(btnBackChat);
        browserBar.Controls.Add(browserBtns, 1, 0);
        browserCol.Controls.Add(browserBar, 0, 0);

        CardPanel browserFrame = new()
        {
            Dock = DockStyle.Fill,
            CornerRadius = 18,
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
        browserCol.Controls.Add(browserFrame, 0, 1);
        browserHost.Controls.Add(browserCol);
        grid.Controls.Add(browserHost, 0, 0);

        // —— 右：可滚动内容 ——
        Panel rightHost = new() { Dock = DockStyle.Fill, BackColor = Theme.Bg, Padding = new Padding(0) };
        homeCol = new ScrollCol(14, 14, 14);
        homeCol.Scroll.Dock = DockStyle.Fill;

        Panel saveBar = new()
        {
            Dock = DockStyle.Bottom,
            Height = 66,
            BackColor = Theme.Bg,
            Padding = new Padding(14, 6, 14, 12)
        };
        btnSaveHome = Ui.Button("保存设置", UiButtonStyle.Primary, 46);
        btnSaveHome.Dock = DockStyle.Fill;
        btnSaveHome.Click += (_, _) =>
        {
            SaveAndApplySettings();
            if (autoToggle.Checked) ComputeNextRun();
            statusLabel.Text = "设置已保存";
            AppendLog("设置已保存到本机");
            RefreshHomeState();
        };
        saveBar.Controls.Add(btnSaveHome);
        rightHost.Controls.Add(homeCol.Scroll);
        rightHost.Controls.Add(saveBar);
        grid.Controls.Add(rightHost, 1, 0);

        page.Controls.Add(grid);

        // 1. 顶栏：品牌胶囊 + 设置快捷入口
        TableLayoutPanel topBar = Ui.Table(2, Theme.Bg);
        SetCols(topBar, (SizeType.AutoSize, 0F), (SizeType.Percent, 100F));
        topBar.Height = 34;
        BrandChip brand = new() { Anchor = AnchorStyles.Left, Margin = new Padding(0) };
        topBar.Controls.Add(brand, 0, 0);
        FlowLayoutPanel gearWrap = new()
        {
            AutoSize = true,
            AutoSizeMode = AutoSizeMode.GrowAndShrink,
            WrapContents = false,
            FlowDirection = FlowDirection.RightToLeft,
            BackColor = Theme.Bg,
            Anchor = AnchorStyles.Right,
            Margin = new Padding(0),
            Padding = new Padding(0)
        };
        UiButton gearBtn = MakeSmallButton("设置", false, 32, 64);
        gearBtn.Click += (_, _) => SelectTab(TAB_SETTINGS, true);
        gearWrap.Controls.Add(gearBtn);
        topBar.Controls.Add(gearWrap, 1, 0);
        homeCol.Add(topBar, 34, 12);

        // 2. 大标题
        Panel titleBlock = new() { BackColor = Theme.Bg };
        Label bigTitle = new()
        {
            Text = "续火花",
            AutoSize = true,
            Font = Theme.UiFont(23F, FontStyle.Bold),
            ForeColor = Theme.Text,
            BackColor = Theme.Bg,
            Location = new Point(0, 0),
            UseMnemonic = false
        };
        Label subTitle = new()
        {
            Text = "每日定时 · 自动识别火花好友 · 自动统计人数",
            AutoSize = true,
            Font = Theme.UiFont(9F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Bg,
            Location = new Point(1, 44),
            UseMnemonic = false
        };
        titleBlock.Controls.Add(bigTitle);
        titleBlock.Controls.Add(subTitle);
        homeCol.Add(titleBlock, 66, 10);

        // 3. 发现新版本横幅（默认隐藏）
        updateBanner = new CardPanel
        {
            CornerRadius = 18,
            BackColor = Theme.BannerStart,
            BorderColor = Theme.BannerBorder,
            BorderWidth = 1,
            Padding = new Padding(14, 10, 14, 10),
            Visible = false
        };
        TableLayoutPanel bannerGrid = Ui.Table(2, Theme.BannerStart);
        SetCols(bannerGrid, (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        bannerTitle = new Label
        {
            Text = "发现新版本",
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(10F, FontStyle.Bold),
            ForeColor = Theme.Text,
            BackColor = Theme.BannerStart,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        bannerSub = new Label
        {
            Text = "点击查看更新日志与官网下载",
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(8.2F),
            ForeColor = Theme.Sub,
            BackColor = Theme.BannerStart,
            Margin = new Padding(0, 2, 0, 0),
            UseMnemonic = false
        };
        TableLayoutPanel bannerText = Ui.Table(1, Theme.BannerStart, 2);
        SetRows(bannerText, 22F, 18F);
        bannerText.Controls.Add(bannerTitle, 0, 0);
        bannerText.Controls.Add(bannerSub, 0, 1);
        bannerGrid.Controls.Add(bannerText, 0, 0);
        Label bannerAction = new()
        {
            Text = "查看 ›",
            Dock = DockStyle.Fill,
            AutoSize = true,
            TextAlign = ContentAlignment.MiddleRight,
            Font = Theme.UiFont(9.5F, FontStyle.Bold),
            ForeColor = Theme.Primary,
            BackColor = Theme.BannerStart,
            Margin = new Padding(8, 0, 0, 0),
            UseMnemonic = false
        };
        bannerGrid.Controls.Add(bannerAction, 1, 0);
        updateBanner.Controls.Add(bannerGrid);
        AttachClick(updateBanner, () => SelectTab(TAB_SETTINGS, true));
        bannerRow = homeCol.Add(updateBanner, 58, 12);
        homeCol.SetRowHeight(bannerRow, 0);

        // 4. 绿色主状态卡
        heroCard = new HeroCard { Dock = DockStyle.Fill };
        homeCol.Add(heroCard, 176, 14);

        // 5. 三张数据小卡
        TableLayoutPanel statRow = Ui.Table(3, Theme.Bg);
        SetCols(statRow, (SizeType.Percent, 33.34F), (SizeType.Percent, 33.33F), (SizeType.Percent, 33.33F));
        statFriendsLabel = new Label();
        statSentLabel = new Label();
        statDaysLabel = new Label();
        CardPanel c1 = MakeStatCard(statFriendsLabel, "火花好友");
        c1.Margin = new Padding(0, 0, 10, 0);
        CardPanel c2 = MakeStatCard(statSentLabel, "本轮已续");
        c2.Margin = new Padding(0, 0, 10, 0);
        CardPanel c3 = MakeStatCard(statDaysLabel, "最高连火");
        c3.Margin = new Padding(0);
        statRow.Controls.Add(c1, 0, 0);
        statRow.Controls.Add(c2, 1, 0);
        statRow.Controls.Add(c3, 2, 0);
        homeCol.Add(statRow, 86, 12);

        // 6. 快捷操作
        CardPanel actionCard = Ui.Card(76, new Padding(14, 14, 14, 14));
        TableLayoutPanel actionGrid = Ui.Table(2, Theme.Card);
        SetCols(actionGrid, (SizeType.Percent, 100F), (SizeType.Absolute, 108F));
        btnStart = Ui.Button("立即续火花", UiButtonStyle.Primary, 46);
        btnStart.Dock = DockStyle.Fill;
        btnStart.Margin = new Padding(0, 0, 10, 0);
        btnStart.Click += async (_, _) => await StartTaskAsync(false);
        btnStop = Ui.Button("停止", UiButtonStyle.Secondary, 46);
        btnStop.Dock = DockStyle.Fill;
        btnStop.Enabled = false;
        btnStop.Margin = new Padding(0);
        btnStop.Click += (_, _) => StopTask("任务已手动停止");
        actionGrid.Controls.Add(btnStart, 0, 0);
        actionGrid.Controls.Add(btnStop, 1, 0);
        actionCard.Controls.Add(actionGrid);
        homeCol.Add(actionCard, 76, 12);

        // 7. 续火花信息
        homeCol.Add(Ui.Section("续火花信息", Theme.Bg), 28, 2);
        CardPanel infoCard = Ui.Card(132, new Padding(16, 10, 16, 10));
        TableLayoutPanel infoGrid = Ui.Table(1, Theme.Card, 3);
        SetRows(infoGrid, 36F, 36F, 36F);
        loginStatusValue = new Label();
        nextTimeValue = new Label();
        lastResultValue = new Label();
        infoGrid.Controls.Add(MakeInfoRow("登录状态", loginStatusValue, Theme.Card), 0, 0);
        infoGrid.Controls.Add(MakeInfoRow("下次自动发送", nextTimeValue, Theme.Card), 0, 1);
        infoGrid.Controls.Add(MakeInfoRow("上次执行结果", lastResultValue, Theme.Card), 0, 2);
        infoCard.Controls.Add(infoGrid);
        homeCol.Add(infoCard, 132, 12);

        // 8. 账号与登录
        CardPanel accountCard = Ui.Card(106, new Padding(16, 12, 16, 10));
        TableLayoutPanel accountGrid = Ui.Table(1, Theme.Card, 2);
        SetRows(accountGrid, 40F, 40F);
        TableLayoutPanel accountRow = Ui.Table(3, Theme.Card);
        SetCols(accountRow, (SizeType.Absolute, 18F), (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        accountDot = new Panel { Size = new Size(9, 9), Anchor = AnchorStyles.None, Margin = new Padding(0), BackColor = Theme.Warn };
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
        btnLogout = Ui.Button("退出登录", UiButtonStyle.Danger, 32);
        btnLogout.AutoSize = false;
        btnLogout.Size = new Size(88, 32);
        btnLogout.Anchor = AnchorStyles.Right;
        btnLogout.CornerRadius = 16;
        btnLogout.Margin = new Padding(6, 0, 0, 0);
        btnLogout.Enabled = false;
        btnLogout.Click += async (_, _) => await LogoutAsync();
        accountRow.Controls.Add(accountDot, 0, 0);
        accountRow.Controls.Add(accountStatusLabel, 1, 0);
        accountRow.Controls.Add(btnLogout, 2, 0);
        accountGrid.Controls.Add(accountRow, 0, 0);
        Label accTip = new()
        {
            Text = "登录在左侧内嵌网页完成；退出后会清除本机登录 Cookie 与网页缓存，方便更换其他账号。",
            Dock = DockStyle.Fill,
            Font = Theme.UiFont(8F),
            ForeColor = Theme.Hint,
            BackColor = Theme.Card,
            TextAlign = ContentAlignment.MiddleLeft,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        accountGrid.Controls.Add(accTip, 0, 1);
        accountCard.Controls.Add(accountGrid);
        homeCol.Add(accountCard, 106, 12);

        // 9. 自动任务
        homeCol.Add(Ui.Section("自动任务", Theme.Bg), 28, 2);
        CardPanel taskCard = Ui.Card(182, new Padding(16, 12, 16, 12));
        TableLayoutPanel taskGrid = Ui.Table(1, Theme.Card, 5);
        SetRows(taskGrid, 44F, 10F, 48F, 10F, 48F);
        autoToggle = new ToggleSwitch();
        autoToggle.CheckedChanged += (_, _) =>
        {
            if (autoToggle.Checked) ComputeNextRun();
            else nextRun = DateTime.MinValue;
            RefreshHomeState();
        };
        taskGrid.Controls.Add(MakeSwitchRow("启用每日自动发送", "到点自动发送消息并通知", autoToggle, Theme.Card), 0, 0);
        taskGrid.Controls.Add(Ui.Divider(Theme.Card), 0, 1);

        TableLayoutPanel timeRow = Ui.Table(2, Theme.Card);
        SetCols(timeRow, (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        timeRow.Controls.Add(Ui.Stack("发送时间", "24 小时制", Theme.Card), 0, 0);
        TableLayoutPanel timeRight = Ui.Table(3, Theme.Card);
        SetCols(timeRight, (SizeType.Absolute, 64F), (SizeType.Absolute, 18F), (SizeType.Absolute, 64F));
        timeRight.Size = new Size(146, 46);
        timeRight.Anchor = AnchorStyles.Right;
        timeRight.Margin = new Padding(0);
        hourNum = new NumericUpDown { Minimum = 0, Maximum = 23, Value = 8 };
        CardPanel hourHost = InputBox.ForNumeric(hourNum, 38);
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
        CardPanel minuteHost = InputBox.ForNumeric(minuteNum, 38);
        minuteHost.Dock = DockStyle.Fill;
        minuteHost.Margin = new Padding(0, 4, 0, 4);
        timeRight.Controls.Add(hourHost, 0, 0);
        timeRight.Controls.Add(colon, 1, 0);
        timeRight.Controls.Add(minuteHost, 2, 0);
        timeRow.Controls.Add(timeRight, 1, 0);
        taskGrid.Controls.Add(timeRow, 0, 2);
        taskGrid.Controls.Add(Ui.Divider(Theme.Card), 0, 3);

        TableLayoutPanel jitterRow = Ui.Table(2, Theme.Card);
        SetCols(jitterRow, (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        jitterRow.Controls.Add(Ui.Stack("随机延迟", "在设定时间后随机等待 0–N 分钟", Theme.Card), 0, 0);
        FlowLayoutPanel jitterRight = new()
        {
            AutoSize = true,
            AutoSizeMode = AutoSizeMode.GrowAndShrink,
            WrapContents = false,
            BackColor = Theme.Card,
            Anchor = AnchorStyles.Right,
            Margin = new Padding(0),
            Padding = new Padding(0)
        };
        jitterNum = new NumericUpDown { Minimum = 0, Maximum = 180, Value = 15 };
        CardPanel jitterHost = InputBox.ForNumeric(jitterNum, 38);
        jitterHost.Size = new Size(66, 38);
        jitterHost.Margin = new Padding(0, 4, 6, 4);
        Label minUnit = new()
        {
            Text = "分钟",
            AutoSize = true,
            Font = Theme.UiFont(8.6F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Card,
            Margin = new Padding(0, 13, 0, 0),
            UseMnemonic = false
        };
        jitterRight.Controls.Add(jitterHost);
        jitterRight.Controls.Add(minUnit);
        jitterRow.Controls.Add(jitterRight, 1, 0);
        taskGrid.Controls.Add(jitterRow, 0, 4);
        taskCard.Controls.Add(taskGrid);
        homeCol.Add(taskCard, 182, 12);

        // 10. 高级与性能
        homeCol.Add(Ui.Section("高级与性能", Theme.Bg), 28, 2);
        CardPanel perfCard = Ui.Card(118, new Padding(16, 12, 16, 12));
        TableLayoutPanel perfGrid = Ui.Table(1, Theme.Card, 3);
        SetRows(perfGrid, 48F, 10F, 36F);
        TableLayoutPanel gapRow = Ui.Table(2, Theme.Card);
        SetCols(gapRow, (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        gapRow.Controls.Add(Ui.Stack("好友间隔", "每位好友之间的停顿，越短越快（0.3–5 秒，推荐 0.9 秒）", Theme.Card), 0, 0);
        FlowLayoutPanel gapRight = new()
        {
            AutoSize = true,
            AutoSizeMode = AutoSizeMode.GrowAndShrink,
            WrapContents = false,
            BackColor = Theme.Card,
            Anchor = AnchorStyles.Right,
            Margin = new Padding(0),
            Padding = new Padding(0)
        };
        gapNum = new NumericUpDown { Minimum = 0.3M, Maximum = 5.0M, DecimalPlaces = 1, Increment = 0.1M, Value = 0.9M };
        CardPanel gapHost = InputBox.ForNumeric(gapNum, 38);
        gapHost.Size = new Size(72, 38);
        gapHost.Margin = new Padding(0, 4, 6, 4);
        Label secUnit = new()
        {
            Text = "秒",
            AutoSize = true,
            Font = Theme.UiFont(8.6F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Card,
            Margin = new Padding(0, 13, 0, 0),
            UseMnemonic = false
        };
        gapRight.Controls.Add(gapHost);
        gapRight.Controls.Add(secUnit);
        gapRow.Controls.Add(gapRight, 1, 0);
        perfGrid.Controls.Add(gapRow, 0, 0);
        perfGrid.Controls.Add(Ui.Divider(Theme.Card), 0, 1);
        TableLayoutPanel autoCountRow = Ui.Table(2, Theme.Card);
        SetCols(autoCountRow, (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        Label acLabel = new()
        {
            Text = "自动统计火花好友",
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(9.6F),
            ForeColor = Theme.Text,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        detectedTotalLabel = new Label
        {
            Text = "无需填写数量",
            Dock = DockStyle.Fill,
            AutoSize = true,
            TextAlign = ContentAlignment.MiddleRight,
            Font = Theme.UiFont(8.8F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Card,
            Margin = new Padding(8, 0, 0, 0),
            UseMnemonic = false
        };
        autoCountRow.Controls.Add(acLabel, 0, 0);
        autoCountRow.Controls.Add(detectedTotalLabel, 1, 0);
        perfGrid.Controls.Add(autoCountRow, 0, 2);
        perfCard.Controls.Add(perfGrid);
        homeCol.Add(perfCard, 118, 12);

        // 11. 自动识别与文案
        homeCol.Add(Ui.Section("自动识别与文案", Theme.Bg), 28, 2);
        CardPanel msgCard = Ui.Card(462, new Padding(16, 12, 16, 12));
        TableLayoutPanel msgGrid = Ui.Table(1, Theme.Card, 13);
        SetRows(msgGrid, 24F, 32F, 36F, 10F, 22F, 20F, 104F, 10F, 22F, 40F, 40F, 40F, 24F);
        msgGrid.Controls.Add(Ui.Label("自动识别火花会话", 10F, Theme.Text, false, Theme.Card), 0, 0);
        Label friendSub = new()
        {
            Text = "无需填写好友名：自动扫描聊天列表中的火花标识，仅识别一对一好友并发送今日文案，群聊火花自动跳过。",
            Dock = DockStyle.Fill,
            Font = Theme.UiFont(8.2F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        msgGrid.Controls.Add(friendSub, 0, 1);
        Label autoCountNote = new()
        {
            Text = "火花好友数量自动统计：扫描到列表底部后按实际人数发送，无需手动填写（最多 100 位；群聊自动跳过，不计数）。",
            Dock = DockStyle.Fill,
            Font = Theme.UiFont(8.2F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        msgGrid.Controls.Add(autoCountNote, 0, 2);
        msgGrid.Controls.Add(Ui.Divider(Theme.Card), 0, 3);
        msgGrid.Controls.Add(Ui.Label("本地备用文案", 10F, Theme.Text, false, Theme.Card), 0, 4);
        Label msgSub = new()
        {
            Text = "一行一条，每天随机选一条；AI 失败时也会回退到这里",
            Dock = DockStyle.Fill,
            Font = Theme.UiFont(8.2F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        msgGrid.Controls.Add(msgSub, 0, 5);
        messageInput = new InputBox(true) { Dock = DockStyle.Fill };
        msgGrid.Controls.Add(messageInput, 0, 6);
        msgGrid.Controls.Add(Ui.Divider(Theme.Card), 0, 7);
        msgGrid.Controls.Add(Ui.Label("AI 文案生成（可选）", 10F, Theme.Text, false, Theme.Card), 0, 8);
        apiKeyInput = new InputBox(false, true) { Dock = DockStyle.Fill };
        apiUrlInput = new InputBox(false) { Dock = DockStyle.Fill };
        apiModelInput = new InputBox(false) { Dock = DockStyle.Fill };
        msgGrid.Controls.Add(MakeAiRow("API Key", apiKeyInput, Theme.Card), 0, 9);
        msgGrid.Controls.Add(MakeAiRow("接口地址", apiUrlInput, Theme.Card), 0, 10);
        msgGrid.Controls.Add(MakeAiRow("模型名称", apiModelInput, Theme.Card), 0, 11);
        Label aiTip = new()
        {
            Text = "兼容 OpenAI / DeepSeek 接口；Key 仅保存在本机，失败时自动回退本地文案。",
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(8F),
            ForeColor = Theme.Hint,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        msgGrid.Controls.Add(aiTip, 0, 12);
        msgCard.Controls.Add(msgGrid);
        homeCol.Add(msgCard, 462, 12);

        // 12. 运行状态
        homeCol.Add(Ui.Section("运行状态", Theme.Bg), 28, 2);
        CardPanel statusCard = Ui.Card(104, new Padding(16, 12, 16, 12));
        TableLayoutPanel statusGrid = Ui.Table(1, Theme.Card, 3);
        SetRows(statusGrid, 14F, 30F, 22F);
        progressBar = new RoundedProgressBar { Dock = DockStyle.Fill, BackColor = Theme.Card };
        statusGrid.Controls.Add(progressBar, 0, 0);
        statusLabel = new Label
        {
            Text = "尚未开始",
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(9.6F, FontStyle.Bold),
            ForeColor = Theme.Primary,
            BackColor = Theme.Card,
            AutoEllipsis = true,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        statusGrid.Controls.Add(statusLabel, 0, 1);
        Label statusTip = new()
        {
            Text = "任务执行时同步更新进度条与左侧网页的当前阶段。",
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(8F),
            ForeColor = Theme.Hint,
            BackColor = Theme.Card,
            AutoEllipsis = true,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        statusGrid.Controls.Add(statusTip, 0, 2);
        statusCard.Controls.Add(statusGrid);
        homeCol.Add(statusCard, 104, 12);

        // 13. 运行日志
        homeCol.Add(Ui.Section("运行日志", Theme.Bg), 28, 2);
        CardPanel logCard = Ui.Card(240, new Padding(16, 12, 16, 12));
        TableLayoutPanel logGrid = Ui.Table(1, Theme.Card, 2);
        SetRows(logGrid, 28F, 178F);
        TableLayoutPanel logHead = Ui.Table(2, Theme.Card);
        SetCols(logHead, (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        logHead.Controls.Add(Ui.Label("最近一次任务", 9.6F, Theme.Text, false, Theme.Card), 0, 0);
        UiButton btnCopyLog = MakeSmallButton("复制", false, 26, 54);
        btnCopyLog.Anchor = AnchorStyles.Right;
        btnCopyLog.Click += (_, _) =>
        {
            try
            {
                if (logBox != null && logBox.TextLength > 0) Clipboard.SetText(logBox.Text);
                AppendLog("已复制运行日志");
            }
            catch { }
        };
        logHead.Controls.Add(btnCopyLog, 1, 0);
        logGrid.Controls.Add(logHead, 0, 0);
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
        logGrid.Controls.Add(logHost, 0, 1);
        logCard.Controls.Add(logGrid);
        homeCol.Add(logCard, 240, 12);

        // 14. 免责声明
        Label disclaimer = new()
        {
            Text = "免责声明：本工具为个人学习与开源项目，与抖音、字节跳动及其关联公司无关；自动化操作第三方平台可能带来账号风控等风险。",
            Dock = DockStyle.Fill,
            Font = Theme.UiFont(8F),
            ForeColor = Theme.Hint,
            BackColor = Theme.Bg,
            TextAlign = ContentAlignment.TopLeft,
            Margin = new Padding(2, 0, 2, 0),
            UseMnemonic = false
        };
        homeCol.Add(disclaimer, 52, 8);

        return page;
    }

    private Panel BuildFriendsPage()
    {
        Panel page = new() { BackColor = Theme.Bg };
        Panel topBar = new()
        {
            Dock = DockStyle.Top,
            Height = 58,
            BackColor = Theme.Bg,
            Padding = new Padding(22, 14, 22, 6)
        };
        FlowLayoutPanel rightBtns = new()
        {
            Dock = DockStyle.Right,
            AutoSize = true,
            AutoSizeMode = AutoSizeMode.GrowAndShrink,
            FlowDirection = FlowDirection.RightToLeft,
            WrapContents = false,
            BackColor = Theme.Bg,
            Margin = new Padding(0),
            Padding = new Padding(0)
        };
        UiButton refreshBtn = MakeSmallButton("刷新", false, 32, 70);
        refreshBtn.Click += (_, _) => RefreshFriendsUi(true);
        rightBtns.Controls.Add(refreshBtn);
        topBar.Controls.Add(rightBtns);

        friendsCol = new ScrollCol(2, 22, 16);
        page.Controls.Add(friendsCol.Scroll);
        page.Controls.Add(topBar);
        return page;
    }

    private Panel BuildSettingsPage()
    {
        Panel page = new() { BackColor = Theme.Bg };
        settingsCol = new ScrollCol(22, 24, 20);
        page.Controls.Add(settingsCol.Scroll);

        // 标题
        Panel titleBlock = new() { BackColor = Theme.Bg };
        Label title = new()
        {
            Text = "设置",
            AutoSize = true,
            Font = Theme.UiFont(23F, FontStyle.Bold),
            ForeColor = Theme.Text,
            BackColor = Theme.Bg,
            Location = new Point(0, 0),
            UseMnemonic = false
        };
        Label sub = new()
        {
            Text = "版本更新 · 外观 · 后台运行 · 关于软件",
            AutoSize = true,
            Font = Theme.UiFont(9F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Bg,
            Location = new Point(1, 44),
            UseMnemonic = false
        };
        titleBlock.Controls.Add(title);
        titleBlock.Controls.Add(sub);
        settingsCol.Add(titleBlock, 66, 10);

        // —— 版本与更新 ——
        settingsCol.Add(Ui.Section("版本与更新", Theme.Bg), 28, 2);
        CardPanel updateCard = Ui.Card(430, new Padding(18, 14, 18, 14), Theme.Card, Theme.CardBorder, 22);
        TableLayoutPanel upGrid = Ui.Table(1, Theme.Card, 10);
        SetRows(upGrid, 46F, 26F, 40F, 12F, 26F, 34F, 20F, 106F, 50F, 40F);

        TableLayoutPanel upHead = Ui.Table(3, Theme.Card);
        SetCols(upHead, (SizeType.Percent, 100F), (SizeType.AutoSize, 0F), (SizeType.AutoSize, 0F));
        TableLayoutPanel upHeadText = Ui.Table(1, Theme.Card, 2);
        SetRows(upHeadText, 24F, 18F);
        upHeadText.Controls.Add(Ui.Label("续火花助手", 12F, Theme.Text, true, Theme.Card), 0, 0);
        versionLabel = new Label
        {
            Text = "当前版本 v" + AppVersion,
            Dock = DockStyle.Fill,
            Font = Theme.UiFont(8.2F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        upHeadText.Controls.Add(versionLabel, 0, 1);
        upHead.Controls.Add(upHeadText, 0, 0);
        updateStatusPill = new PillLabel { Anchor = AnchorStyles.Right, Margin = new Padding(8, 0, 0, 0) };
        updateStatusPill.SetPill("尚未检查", Theme.PillBg, Theme.Sub);
        upHead.Controls.Add(updateStatusPill, 2, 0);
        upGrid.Controls.Add(upHead, 0, 0);

        upGrid.Controls.Add(Ui.Label("让每一簇火花，都不缺席。", 10F, Theme.Text, true, Theme.Card), 0, 1);
        Label intro = new()
        {
            Text = "在内置抖音网页版中模拟真人点击、输入和发送，不直接调用发消息接口，保留官方登录与风控链路；支持自动识别火花好友、跳过群聊、每日定时与本机 / AI 双文案。",
            Dock = DockStyle.Fill,
            Font = Theme.UiFont(8.2F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        upGrid.Controls.Add(intro, 0, 2);
        upGrid.Controls.Add(Ui.Divider(Theme.Card), 0, 3);

        latestVersionLabel = new Label
        {
            Text = "最新发行版 · 尚未检查",
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(10.5F, FontStyle.Bold),
            ForeColor = Theme.Text,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        upGrid.Controls.Add(latestVersionLabel, 0, 4);
        latestMetaLabel = new Label
        {
            Text = "点击「检查更新」获取 GitHub 上的最新版本",
            Dock = DockStyle.Fill,
            Font = Theme.UiFont(8.2F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        upGrid.Controls.Add(latestMetaLabel, 0, 5);

        TableLayoutPanel notesHead = Ui.Table(2, Theme.Card);
        SetCols(notesHead, (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        notesHead.Controls.Add(Ui.Label("更新日志", 8.6F, Theme.Sub, false, Theme.Card), 0, 0);
        lastCheckLabel = new Label
        {
            Text = "",
            Dock = DockStyle.Fill,
            AutoSize = true,
            TextAlign = ContentAlignment.MiddleRight,
            Font = Theme.UiFont(8F),
            ForeColor = Theme.Hint,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        notesHead.Controls.Add(lastCheckLabel, 1, 0);
        upGrid.Controls.Add(notesHead, 0, 6);

        CardPanel changeHost = new()
        {
            Dock = DockStyle.Fill,
            CornerRadius = 14,
            BorderWidth = 1,
            BorderColor = Theme.CardBorder,
            BackColor = Theme.ChangelogBg,
            Padding = new Padding(10, 8, 6, 8),
            Margin = new Padding(0, 4, 0, 6)
        };
        changelogBox = new TextBox
        {
            Multiline = true,
            ReadOnly = true,
            ScrollBars = ScrollBars.Vertical,
            BorderStyle = BorderStyle.None,
            BackColor = Theme.ChangelogBg,
            ForeColor = Theme.LogText,
            Font = Theme.UiFont(8.6F),
            Text = "暂无更新日志",
            Dock = DockStyle.Fill
        };
        changeHost.Controls.Add(changelogBox);
        upGrid.Controls.Add(changeHost, 0, 7);

        TableLayoutPanel upBtnRow = Ui.Table(2, Theme.Card);
        SetCols(upBtnRow, (SizeType.Percent, 50F), (SizeType.Percent, 50F));
        btnUpdate = Ui.Button("检查更新", UiButtonStyle.Primary, 44);
        btnUpdate.Dock = DockStyle.Fill;
        btnUpdate.Margin = new Padding(0, 0, 5, 0);
        btnUpdate.Click += async (_, _) => await CheckUpdatesAsync();
        btnDownload = Ui.Button("前往官网下载", UiButtonStyle.Secondary, 44);
        btnDownload.Dock = DockStyle.Fill;
        btnDownload.Margin = new Padding(5, 0, 0, 0);
        btnDownload.Click += (_, _) =>
        {
            if (hasUpdate)
            {
                OpenUrl(DownloadPageUrl);
                AppendLog("已打开官网下载页：" + DownloadPageUrl);
                statusLabel.Text = "已打开官网下载页";
            }
            else
            {
                OpenUrl(string.IsNullOrEmpty(latestUrl) ? ReleasesUrl : latestUrl);
            }
        };
        upBtnRow.Controls.Add(btnUpdate, 0, 0);
        upBtnRow.Controls.Add(btnDownload, 1, 0);
        upGrid.Controls.Add(upBtnRow, 0, 8);

        updateHintLabel = new Label
        {
            Text = "发现新版本后将调用系统浏览器打开官网下载页（dy-xuhuohua.chm666.top）；当前版本已是最新时，将打开发行说明页。",
            Dock = DockStyle.Fill,
            Font = Theme.UiFont(8F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        upGrid.Controls.Add(updateHintLabel, 0, 9);
        updateCard.Controls.Add(upGrid);
        settingsCol.Add(updateCard, 430, 12);

        // —— 外观 ——
        settingsCol.Add(Ui.Section("外观", Theme.Bg), 28, 2);
        CardPanel themeCard = Ui.Card(98, new Padding(16, 12, 16, 12));
        TableLayoutPanel themeGrid = Ui.Table(1, Theme.Card, 2);
        SetRows(themeGrid, 24F, 44F);
        TableLayoutPanel themeHead = Ui.Table(2, Theme.Card);
        SetCols(themeHead, (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));
        themeHead.Controls.Add(Ui.Label("主题模式", 9.6F, Theme.Text, false, Theme.Card), 0, 0);
        themeHead.Controls.Add(Ui.Label("跟随系统 / 浅色 / 深色", 8.2F, Theme.Sub, false, Theme.Card), 1, 0);
        themeGrid.Controls.Add(themeHead, 0, 0);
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
                selected ? UiButtonStyle.Primary : UiButtonStyle.Secondary, 38);
            themeBtn.Dock = DockStyle.Fill;
            themeBtn.CornerRadius = 14;
            themeBtn.Margin = new Padding(0, 0, i < themeModes.Length - 1 ? 8 : 0, 0);
            themeBtn.Click += (_, _) => SelectThemeMode(key);
            themeRow.Controls.Add(themeBtn, i, 0);
            themeButtons[i] = themeBtn;
        }
        themeGrid.Controls.Add(themeRow, 0, 1);
        themeCard.Controls.Add(themeGrid);
        settingsCol.Add(themeCard, 98, 12);

        // —— 后台运行与通知 ——
        settingsCol.Add(Ui.Section("后台运行与通知", Theme.Bg), 28, 2);
        CardPanel backgroundCard = Ui.Card(166, new Padding(16, 12, 16, 10));
        TableLayoutPanel bgGrid = Ui.Table(1, Theme.Card, 5);
        SetRows(bgGrid, 46F, 10F, 46F, 10F, 30F);
        autoStartToggle = new ToggleSwitch();
        autoStartToggle.CheckedChanged += (_, _) =>
        {
            try { StartupManager.Apply(autoStartToggle.Checked); } catch { }
        };
        bgGrid.Controls.Add(MakeSwitchRow("开机自动启动", "登录 Windows 后自动在托盘运行", autoStartToggle, Theme.Card), 0, 0);
        bgGrid.Controls.Add(Ui.Divider(Theme.Card), 0, 1);
        trayToggle = new ToggleSwitch();
        bgGrid.Controls.Add(MakeSwitchRow("关闭 / 最小化到托盘", "后台常驻，定时任务不中断", trayToggle, Theme.Card), 0, 2);
        bgGrid.Controls.Add(Ui.Divider(Theme.Card), 0, 3);
        Label bgTip = new()
        {
            Text = "关窗不退出，到点照常执行；任务开始、进度与完成 / 失败会通过系统通知提醒。",
            Dock = DockStyle.Fill,
            Font = Theme.UiFont(8F),
            ForeColor = Theme.Hint,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        bgGrid.Controls.Add(bgTip, 0, 4);
        backgroundCard.Controls.Add(bgGrid);
        settingsCol.Add(backgroundCard, 166, 12);

        // —— 关于与软件 ——
        settingsCol.Add(Ui.Section("关于与软件", Theme.Bg), 28, 2);
        CardPanel aboutCard = Ui.Card(288, new Padding(16, 6, 16, 6));
        TableLayoutPanel aboutGrid = Ui.Table(1, Theme.Card, 5);
        SetRows(aboutGrid, 54F, 54F, 54F, 54F, 54F);
        aboutGrid.Controls.Add(Ui.LinkRow("官方网站", "dy-xuhuohua.chm666.top", Theme.Card, () => OpenUrl(SiteUrl)), 0, 0);
        aboutGrid.Controls.Add(Ui.LinkRow("QQ 交流群", "群号 " + QqGroup + " · 点击加入交流群", Theme.Card, OpenQqGroup), 0, 1);
        aboutGrid.Controls.Add(Ui.LinkRow("赞赏码", "打开对应 App 扫一扫，赞赏完全自愿", Theme.Card, ShowDonateDialog), 0, 2);
        aboutGrid.Controls.Add(Ui.LinkRow("使用说明", "安装、登录、定时与故障排查完整教程", Theme.Card, () => OpenUrl(GuideUrl)), 0, 3);
        aboutGrid.Controls.Add(Ui.LinkRow("说明与关于", "版本信息、主要功能与隐私声明", Theme.Card, ShowAboutDialog), 0, 4);
        aboutCard.Controls.Add(aboutGrid);
        settingsCol.Add(aboutCard, 288, 12);

        // —— 免责声明 ——
        settingsCol.Add(Ui.Section("免责声明", Theme.Bg), 28, 2);
        CardPanel discCard = Ui.Card(112, new Padding(16, 12, 16, 12));
        Label disc = new()
        {
            Text = "本工具为个人学习与开源项目，与抖音、字节跳动及其关联公司无关；模拟网页操作相对降低风控风险，但不承诺不会被封号，请自行评估并遵守平台规则。登录状态、设置与 API Key 仅保存在本机，不收集、不上传用户数据。",
            Dock = DockStyle.Fill,
            Font = Theme.UiFont(8.2F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        discCard.Controls.Add(disc);
        settingsCol.Add(discCard, 112, 10);

        Label footer = new()
        {
            Text = "dy-xuhuohua · v" + AppVersion + " · GPL-3.0 License · " + AuthorName,
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleCenter,
            Font = Theme.UiFont(8F),
            ForeColor = Theme.Hint,
            BackColor = Theme.Bg,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        settingsCol.Add(footer, 30, 10);

        return page;
    }

    // ======================= 标签页 =======================

    private void SelectTab(int tab, bool force)
    {
        if (tab < 0 || tab >= pages.Length) tab = TAB_HOME;
        if (!force && tab == currentTab)
        {
            // 仍刷新一次目标页
        }
        currentTab = tab;
        for (int i = 0; i < pages.Length; i++)
        {
            if (pages[i] != null) pages[i].Visible = i == tab;
        }
        if (nav != null) nav.SelectedIndex = tab;
        if (tab == TAB_FRIENDS) RefreshFriendsUi(true);
        else if (tab == TAB_SETTINGS) RefreshUpdateUi();
        else RefreshHomeState();
    }

    // ======================= 首页状态刷新 =======================

    private string FormatNextRun()
    {
        return nextRun == DateTime.MinValue ? "" : nextRun.ToString("M月d日 HH:mm");
    }

    private void RefreshStats()
    {
        List<FriendRecord> list = settings.Friends ?? new List<FriendRecord>();
        int total = list.Count;
        int sent = 0, maxDays = 0;
        foreach (FriendRecord f in list)
        {
            if (f.IsSent) sent++;
            if (f.Days > maxDays) maxDays = f.Days;
        }
        if (statFriendsLabel != null) statFriendsLabel.Text = total > 0 ? total.ToString() : "—";
        if (statSentLabel != null) statSentLabel.Text = total > 0 ? sent.ToString() : "—";
        if (statDaysLabel != null) statDaysLabel.Text = total > 0 ? maxDays.ToString() : "—";
        if (detectedTotalLabel != null) detectedTotalLabel.Text = total > 0 ? "最近识别 " + total + " 位" : "无需填写数量";
    }

    private void RefreshHomeState()
    {
        if (heroCard == null) return;
        bool enabled = autoToggle != null && autoToggle.Checked;
        bool good = taskRunning || (isLogged && enabled && nextRun != DateTime.MinValue);

        if (taskRunning)
        {
            heroCard.SetState("任务进行中", "续火花中", "正在抖音网页版中逐个发送，完成后会自动返回聊天页。", true);
        }
        else if (isLogged && enabled && nextRun != DateTime.MinValue)
        {
            heroCard.SetState("自动任务 · 已开启", "已就绪", "下次自动发送 " + FormatNextRun(), true);
        }
        else if (isLogged)
        {
            heroCard.SetState("自动任务 · 未开启", "待开启", "打开「启用每日自动发送」并保存，到点自动续火花。", false);
        }
        else
        {
            heroCard.SetState("抖音网页版 · 未登录", "待登录", "在左侧内嵌网页用手机号和短信验证码登录，登录状态会保存在本机。", false);
        }

        if (loginStatusValue != null)
        {
            loginStatusValue.Text = isLogged ? "已登录" : "未登录";
            loginStatusValue.ForeColor = isLogged ? Theme.Green : Theme.Warn;
        }
        if (nextTimeValue != null)
        {
            if (enabled && nextRun != DateTime.MinValue)
            {
                nextTimeValue.Text = FormatNextRun();
                nextTimeValue.ForeColor = Theme.Text;
            }
            else
            {
                nextTimeValue.Text = "未开启";
                nextTimeValue.ForeColor = Theme.Sub;
            }
        }
        if (lastResultValue != null)
        {
            string last = settings.LastResult ?? "";
            if (last.Length > 0)
            {
                string time = settings.LastResultTime ?? "";
                string cleaned = System.Text.RegularExpressions.Regex.Replace(last, "^(成功|失败) · ", "$1：");
                lastResultValue.Text = cleaned + (time.Length > 0 ? " · " + time : "");
                lastResultValue.ForeColor = last.StartsWith("失败", StringComparison.Ordinal) ? Theme.StatusErrText : Theme.Text;
            }
            else
            {
                lastResultValue.Text = "暂无执行记录";
                lastResultValue.ForeColor = Theme.Sub;
            }
        }
        SetTaskButtons();
    }

    private void SetTaskButtons()
    {
        if (btnStart != null) btnStart.Enabled = webReady && !taskRunning;
        if (btnStop != null) btnStop.Enabled = taskRunning;
        if (btnLogout != null) btnLogout.Enabled = webReady && !taskRunning;
    }

    // ======================= 好友页 =======================

    private string friendsSignature = "";

    private void RefreshFriendsUi(bool force = false)
    {
        RefreshStats();
        if (friendsCol == null) return;

        List<FriendRecord> list = settings.Friends ?? new List<FriendRecord>();
        long time = settings.FriendsUpdatedAt;
        StringBuilder sig = new();
        sig.Append(time).Append('|').Append(list.Count);
        foreach (FriendRecord f in list)
            sig.Append('|').Append(f.Label()).Append(',').Append(f.Days).Append(',').Append(f.Status).Append(',').Append(f.Reason);
        sig.Append("|g").Append((settings.SkippedGroups ?? new List<SkippedGroup>()).Count);
        string signature = sig.ToString();
        if (!force && signature == friendsSignature) return;
        friendsSignature = signature;
        int total = list.Count;
        int sent = 0, failed = 0, pendingOrSending = 0;
        foreach (FriendRecord f in list)
        {
            if (f.IsSent) sent++;
            if (f.IsFailed) failed++;
            if (f.IsPending) pendingOrSending++;
        }

        friendsCol.Clear();

        // 标题
        Panel titleBlock = new() { BackColor = Theme.Bg };
        Label title = new()
        {
            Text = "火花好友",
            AutoSize = true,
            Font = Theme.UiFont(23F, FontStyle.Bold),
            ForeColor = Theme.Text,
            BackColor = Theme.Bg,
            Location = new Point(0, 0),
            UseMnemonic = false
        };
        titleBlock.Controls.Add(title);
        friendsCol.Add(titleBlock, 42, 4);

        // 时间线说明
        friendTimeLabel = new Label
        {
            Dock = DockStyle.Fill,
            Font = Theme.UiFont(9F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Bg,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        if (total > 0)
        {
            string t = time > 0
                ? DateTimeOffset.FromUnixTimeMilliseconds(time).LocalDateTime.ToString("M月d日 HH:mm")
                : "";
            friendTimeLabel.Text = "共 " + total + " 位火花好友 · 已续 " + sent + " 位 · 未完成 " + (failed + pendingOrSending) + " 位"
                + (t.Length > 0 ? " · 更新于 " + t : "");
        }
        else
        {
            friendTimeLabel.Text = "尚未识别到好友 · 在「续火花」页点击立即续火花后自动生成";
        }
        friendsCol.Add(friendTimeLabel, 36, 12);

        // 汇总三小卡
        TableLayoutPanel summaryRow = Ui.Table(3, Theme.Bg);
        SetCols(summaryRow, (SizeType.Percent, 33.34F), (SizeType.Percent, 33.33F), (SizeType.Percent, 33.33F));
        string[] caps = { "全部 " + total, "已续 " + sent, "未完成 " + (failed + pendingOrSending) };
        for (int i = 0; i < 3; i++)
        {
            SummaryCard sc = new()
            {
                Dock = DockStyle.Fill,
                Caption = caps[i],
                Active = i == 0,
                Margin = new Padding(0, 0, i < 2 ? 10 : 0, 0)
            };
            summaryCards[i] = sc;
            summaryRow.Controls.Add(sc, i, 0);
        }
        friendsCol.Add(summaryRow, 64, 14);

        if (total == 0)
        {
            friendsCol.Add(BuildFriendEmptyBox(), 236, 10);
            return;
        }

        foreach (FriendRecord f in list)
        {
            friendsCol.Add(BuildFriendRow(f), 66, 10);
        }

        List<SkippedGroup> skipped = settings.SkippedGroups ?? new List<SkippedGroup>();
        if (skipped.Count > 0)
        {
            StringBuilder sb = new();
            sb.Append("已跳过群聊（不发送）：");
            for (int i = 0; i < skipped.Count; i++)
            {
                if (i > 0) sb.Append("、");
                sb.Append(skipped[i].Name);
                if (skipped[i].Days > 0) sb.Append("（").Append(skipped[i].Days).Append(" 天）");
            }
            Label skipLabel = new()
            {
                Text = sb.ToString(),
                Dock = DockStyle.Fill,
                Font = Theme.UiFont(8.2F),
                ForeColor = Theme.Hint,
                BackColor = Theme.Bg,
                Margin = new Padding(4, 2, 4, 0),
                UseMnemonic = false
            };
            friendsCol.Add(skipLabel, 34, 6);
        }
    }

    private CardPanel BuildFriendEmptyBox()
    {
        CardPanel box = new()
        {
            CornerRadius = 22,
            BackColor = Theme.Card,
            BorderColor = Theme.CardBorder,
            BorderWidth = 1,
            Padding = new Padding(20, 18, 20, 16)
        };
        TableLayoutPanel t = Ui.Table(1, Theme.Card, 4);
        SetRows(t, 74F, 34F, 54F, 56F);

        Panel iconWrap = new() { Dock = DockStyle.Fill, BackColor = Theme.Card };
        AvatarView icon = new() { Flame = true, Size = new Size(66, 66), BackColor = Theme.PrimaryTint, ForeColor = Theme.Primary };
        iconWrap.Controls.Add(icon);
        iconWrap.Resize += (_, _) => icon.Location = new Point(Math.Max(0, (iconWrap.Width - icon.Width) / 2), 4);
        icon.Location = new Point(0, 4);
        t.Controls.Add(iconWrap, 0, 0);

        Label title = new()
        {
            Text = "还没有好友记录",
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleCenter,
            Font = Theme.UiFont(11.5F, FontStyle.Bold),
            ForeColor = Theme.Text,
            BackColor = Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        t.Controls.Add(title, 0, 1);

        Label desc = new()
        {
            Text = "在「续火花」页点击「立即续火花」执行一次，自动识别到的火花好友与发送结果会保存在这里。",
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.TopCenter,
            Font = Theme.UiFont(8.6F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Card,
            Margin = new Padding(12, 0, 12, 0),
            UseMnemonic = false
        };
        t.Controls.Add(desc, 0, 2);

        Panel btnWrap = new() { Dock = DockStyle.Fill, BackColor = Theme.Card };
        UiButton go = Ui.Button("去续火花", UiButtonStyle.Primary, 42);
        go.AutoSize = false;
        go.Size = new Size(150, 42);
        go.CornerRadius = 21;
        go.Click += (_, _) => SelectTab(TAB_HOME, true);
        btnWrap.Controls.Add(go);
        btnWrap.Resize += (_, _) => go.Location = new Point(Math.Max(0, (btnWrap.Width - go.Width) / 2), 4);
        t.Controls.Add(btnWrap, 0, 3);

        box.Controls.Add(t);
        return box;
    }

    private CardPanel BuildFriendRow(FriendRecord f)
    {
        CardPanel row = new()
        {
            CornerRadius = 18,
            BackColor = Theme.Card,
            BorderColor = Theme.CardBorder,
            BorderWidth = 1,
            Padding = new Padding(12, 9, 14, 9)
        };
        TableLayoutPanel grid = Ui.Table(3, Theme.Card);
        SetCols(grid, (SizeType.Absolute, 46F), (SizeType.Percent, 100F), (SizeType.AutoSize, 0F));

        AvatarView avatar = new()
        {
            Size = new Size(42, 42),
            BackColor = Theme.PrimaryTint,
            ForeColor = Theme.Primary,
            Initial = f.Initial(),
            Anchor = AnchorStyles.Left,
            Margin = new Padding(0)
        };
        grid.Controls.Add(avatar, 0, 0);

        TableLayoutPanel textCol = Ui.Table(1, Theme.Card, 2);
        SetRows(textCol, 24F, 18F);
        textCol.Margin = new Padding(12, 0, 8, 0);
        Label name = new()
        {
            Text = f.Label(),
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(10F, FontStyle.Bold),
            ForeColor = Theme.Text,
            BackColor = Theme.Card,
            AutoEllipsis = true,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        string subText;
        if (f.IsSent) subText = "火花 " + f.Days + " 天 · 今日已续";
        else if (f.IsFailed) subText = "火花 " + f.Days + " 天 · " + (string.IsNullOrEmpty(f.Reason) ? "发送失败" : f.Reason);
        else if (f.IsSkipped) subText = "火花 " + f.Days + " 天 · 群聊已跳过";
        else if (string.Equals(f.Status, "sending", StringComparison.OrdinalIgnoreCase)) subText = "火花 " + f.Days + " 天 · 正在发送…";
        else subText = "火花 " + f.Days + " 天 · 尚未发送";
        if (f.Blank) subText = "空白昵称 · " + subText;
        Label sub = new()
        {
            Text = subText,
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleLeft,
            Font = Theme.UiFont(8F),
            ForeColor = Theme.Sub,
            BackColor = Theme.Card,
            AutoEllipsis = true,
            Margin = new Padding(0),
            UseMnemonic = false
        };
        textCol.Controls.Add(name, 0, 0);
        textCol.Controls.Add(sub, 0, 1);
        grid.Controls.Add(textCol, 1, 0);

        string pillText;
        Color pillFg;
        Color pillBg;
        if (f.IsSent) { pillText = "已续"; pillFg = Theme.Green; pillBg = Theme.StatusGreenBg; }
        else if (f.IsFailed) { pillText = "失败"; pillFg = Theme.StatusErrText; pillBg = Theme.StatusErrBg; }
        else if (f.IsSkipped) { pillText = "已跳过"; pillFg = Theme.Sub; pillBg = Theme.PillBg; }
        else if (string.Equals(f.Status, "sending", StringComparison.OrdinalIgnoreCase)) { pillText = "发送中"; pillFg = Theme.Primary; pillBg = Theme.PrimaryTint; }
        else { pillText = "未发送"; pillFg = Theme.Sub; pillBg = Theme.PillBg; }
        PillLabel pill = new() { Anchor = AnchorStyles.Right, Margin = new Padding(8, 0, 0, 0) };
        pill.SetPill(pillText, pillBg, pillFg);
        grid.Controls.Add(pill, 2, 0);

        row.Controls.Add(grid);
        return row;
    }

    // ======================= 更新相关 =======================

    private void RefreshUpdateUi()
    {
        if (versionLabel != null) versionLabel.Text = "当前版本 v" + AppVersion;
        bool available = hasUpdate;
        if (updateStatusPill != null)
        {
            if (updating) updateStatusPill.SetPill("检查中…", Theme.PrimaryTint, Theme.Primary);
            else if (lastError.Length > 0) updateStatusPill.SetPill("检查失败", Theme.StatusErrBg, Theme.StatusErrText);
            else if (latestTag.Length == 0) updateStatusPill.SetPill("尚未检查", Theme.PillBg, Theme.Sub);
            else if (available) updateStatusPill.SetPill("发现新版本", Theme.StatusWarnBg, Theme.Warn);
            else updateStatusPill.SetPill("已是最新版本", Theme.StatusGreenBg, Theme.Green);
        }
        if (btnUpdate != null)
        {
            btnUpdate.Enabled = !updating;
            btnUpdate.Text = updating ? "检查中…" : "检查更新";
        }
        if (latestVersionLabel != null)
        {
            if (latestTag.Length == 0)
            {
                latestVersionLabel.Text = "最新发行版 · 尚未检查";
            }
            else
            {
                string tagDisp = "v" + NormalizeTag(latestTag);
                latestVersionLabel.Text = (available ? "发现新版本 " : "最新发行版 ") + tagDisp;
            }
        }
        if (latestMetaLabel != null)
        {
            if (latestTag.Length == 0)
            {
                latestMetaLabel.Text = lastError.Length > 0
                    ? "检查失败：" + lastError
                    : "点击「检查更新」获取 GitHub 上的最新版本与更新日志";
            }
            else
            {
                StringBuilder meta = new();
                string tagDisp = "v" + NormalizeTag(latestTag);
                if (latestName.Length > 0 && !latestName.Equals(latestTag, StringComparison.OrdinalIgnoreCase)
                    && !latestName.Equals(tagDisp, StringComparison.OrdinalIgnoreCase))
                    meta.Append(latestName).Append(" · ");
                string date = latestPublished.Length >= 10 ? latestPublished.Substring(0, 10) : latestPublished;
                if (date.Length > 0) meta.Append(date).Append(" 发布");
                else meta.Append("来自 GitHub Releases");
                if (lastError.Length > 0) meta.Append(" · 最近一次检查失败");
                latestMetaLabel.Text = meta.ToString();
            }
        }
        if (changelogBox != null)
        {
            if (latestTag.Length == 0)
            {
                changelogBox.Text = "暂无更新日志";
            }
            else
            {
                string notes = CleanMarkdownForDialog(latestBody);
                if (notes.Length > 0) changelogBox.Text = notes;
                else changelogBox.Text = !string.IsNullOrWhiteSpace(latestBody) ? "本次更新以修复与优化为主" : "暂无更新日志";
            }
        }
        if (lastCheckLabel != null)
        {
            lastCheckLabel.Text = lastCheckTime <= 0
                ? ""
                : "上次检查 " + DateTimeOffset.FromUnixTimeMilliseconds(lastCheckTime).LocalDateTime.ToString("M月d日 HH:mm");
        }
        if (btnDownload != null) btnDownload.Text = available ? "前往官网下载" : "打开发行页";

        if (updateBanner != null && homeCol != null && bannerRow >= 0)
        {
            updateBanner.Visible = available;
            homeCol.SetRowHeight(bannerRow, available ? 70F : 0F);
            if (available)
            {
                bannerTitle.Text = "发现新版本 v" + NormalizeTag(latestTag);
                bannerSub.Text = "点击查看更新日志与官网下载";
            }
        }
        if (nav != null) nav.BadgeVisible = available;
    }

    private static string NormalizeTag(string tag)
    {
        string t = (tag ?? "").Trim();
        if (t.StartsWith("v", StringComparison.OrdinalIgnoreCase)) t = t.Substring(1);
        return t;
    }

    private async Task CheckUpdatesAsync()
    {
        if (updating) return;
        updating = true;
        lastError = "";
        RefreshUpdateUi();
        if (statusLabel != null) statusLabel.Text = "正在检查更新…";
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
            latestTag = root.TryGetProperty("tag_name", out JsonElement tagEl)
                ? (tagEl.GetString() ?? "").Trim() : "";
            latestName = root.TryGetProperty("name", out JsonElement nameEl)
                ? (nameEl.GetString() ?? "").Trim() : "";
            latestBody = root.TryGetProperty("body", out JsonElement bodyEl)
                ? (bodyEl.GetString() ?? "") : "";
            latestUrl = root.TryGetProperty("html_url", out JsonElement urlEl)
                ? (urlEl.GetString() ?? "").Trim() : "";
            latestPublished = root.TryGetProperty("published_at", out JsonElement pubEl)
                ? (pubEl.GetString() ?? "").Trim() : "";
            lastCheckTime = DateTimeOffset.Now.ToUnixTimeMilliseconds();
            hasUpdate = IsNewerVersion(latestTag, AppVersion);
            updating = false;
            RefreshUpdateUi();

            if (!hasUpdate)
            {
                if (statusLabel != null) statusLabel.Text = "当前已是最新版本 v" + AppVersion;
                AppendLog("检查更新：当前已是最新版本 v" + AppVersion);
                MessageBox.Show(this, "当前已是最新版本 v" + AppVersion, "检查更新",
                    MessageBoxButtons.OK, MessageBoxIcon.Information);
                return;
            }

            string notes = CleanMarkdownForDialog(latestBody);
            // v1.7 起不在应用内下载新版：改由系统默认浏览器打开官网下载页（页面内可选夸克 / 迅雷网盘）。
            DialogResult result = MessageBox.Show(this,
                "发现新版本 " + latestTag + "\n\n" + notes + "\n\n是否打开系统默认浏览器前往官网下载页下载新版？",
                "发现新版本", MessageBoxButtons.YesNo, MessageBoxIcon.Information);
            if (result == DialogResult.Yes)
            {
                OpenUrl(DownloadPageUrl);
                AppendLog("检查更新：发现新版本 " + latestTag + "，已打开官网下载页");
                if (statusLabel != null) statusLabel.Text = "已打开官网下载页";
            }
        }
        catch (Exception ex)
        {
            updating = false;
            lastError = ex.Message;
            RefreshUpdateUi();
            AppendLog("检查更新失败：" + ex.Message);
            if (statusLabel != null) statusLabel.Text = "检查更新失败";
            MessageBox.Show(this, "检查更新失败：\n\n" + ex.Message, "检查更新失败",
                MessageBoxButtons.OK, MessageBoxIcon.Warning);
        }
        finally
        {
            updating = false;
            RefreshUpdateUi();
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

    // ======================= 主题切换 =======================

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

    /// <summary>按新主题重建整个主界面（保留设置、日志与当前页，重新初始化内嵌浏览器）。</summary>
    private void RebuildUiForTheme()
    {
        Theme.Apply(settings.ThemeMode);
        string oldLog = logBox != null && !logBox.IsDisposed ? logBox.Text : "";
        int keepTab = currentTab;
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
            if (logBox != null) logBox.Text = oldLog;
            SelectTab(keepTab, true);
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

    protected override void OnShown(EventArgs e)
    {
        base.OnShown(e);
        ApplyTitleBarTheme();
        homeCol?.SyncWidth();
        friendsCol?.SyncWidth();
        settingsCol?.SyncWidth();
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

    // ======================= 内嵌浏览器 =======================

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
            AppendLog("已打开抖音聊天页：请在左侧页面内完成登录（登录状态会自动保存在本机）");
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
        isLogged = logged;
        if (accountStatusLabel != null)
        {
            accountStatusLabel.Text = logged ? "已登录 · 登录状态保存在本机" : "未登录 · 请在左侧内嵌网页登录";
            accountStatusLabel.ForeColor = logged ? Theme.Green : Theme.Sub;
        }
        if (accountDot != null) SetDotColor(accountDot, logged ? Theme.Green : Theme.Warn);
        RefreshHomeState();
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
            else if (type == "friends")
            {
                string json = root.TryGetProperty("json", out JsonElement jEl) ? (jEl.GetString() ?? "") : "";
                HandleFriendsMessage(json);
            }
        }
        catch (Exception ex)
        {
            AppendLog("处理网页消息失败：" + ex.Message);
        }
    }

    private void HandleFriendsMessage(string json)
    {
        if (string.IsNullOrWhiteSpace(json)) return;
        try
        {
            using JsonDocument doc = JsonDocument.Parse(json);
            JsonElement root = doc.RootElement;
            long ts = DateTimeOffset.Now.ToUnixTimeMilliseconds();
            if (root.TryGetProperty("ts", out JsonElement tsEl) && tsEl.ValueKind == JsonValueKind.Number)
            {
                tsEl.TryGetInt64(out ts);
            }
            List<FriendRecord> list = new();
            if (root.TryGetProperty("friends", out JsonElement arr) && arr.ValueKind == JsonValueKind.Array)
            {
                foreach (JsonElement e in arr.EnumerateArray())
                {
                    if (e.ValueKind != JsonValueKind.Object) continue;
                    FriendRecord f = new()
                    {
                        Name = ReadString(e, "name"),
                        DisplayName = ReadString(e, "displayName"),
                        Days = ReadInt(e, "days"),
                        Blank = ReadBool(e, "blank"),
                        Status = ReadString(e, "status"),
                        Reason = ReadString(e, "reason")
                    };
                    if (f.Status.Length == 0) f.Status = "pending";
                    list.Add(f);
                }
            }
            List<SkippedGroup> skipped = new();
            if (root.TryGetProperty("skippedGroups", out JsonElement sk) && sk.ValueKind == JsonValueKind.Array)
            {
                foreach (JsonElement e in sk.EnumerateArray())
                {
                    if (e.ValueKind != JsonValueKind.Object) continue;
                    skipped.Add(new SkippedGroup { Name = ReadString(e, "name"), Days = ReadInt(e, "days") });
                }
            }
            settings.Friends = list;
            settings.SkippedGroups = skipped;
            settings.FriendsUpdatedAt = ts;
            settings.Save();
            RefreshFriendsUi(true);
        }
        catch (Exception ex)
        {
            AppendLog("解析好友列表失败：" + ex.Message);
        }
    }

    private static string ReadString(JsonElement e, string name)
    {
        if (!e.TryGetProperty(name, out JsonElement el)) return "";
        if (el.ValueKind == JsonValueKind.String) return el.GetString() ?? "";
        if (el.ValueKind == JsonValueKind.Null || el.ValueKind == JsonValueKind.Undefined) return "";
        return el.ToString();
    }

    private static int ReadInt(JsonElement e, string name)
    {
        if (!e.TryGetProperty(name, out JsonElement el)) return 0;
        if (el.ValueKind == JsonValueKind.Number && el.TryGetInt32(out int v)) return v;
        if (el.ValueKind == JsonValueKind.String && int.TryParse(el.GetString(), out int sv)) return sv;
        return 0;
    }

    private static bool ReadBool(JsonElement e, string name)
    {
        if (!e.TryGetProperty(name, out JsonElement el)) return false;
        return el.ValueKind == JsonValueKind.True
            || (el.ValueKind == JsonValueKind.String && bool.TryParse(el.GetString(), out bool b) && b);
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
            if (logBox == null || logBox.IsDisposed) return;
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

    // ======================= 设置读写 =======================

    private void ApplySettingsToUi()
    {
        messageInput.Box.Text = string.IsNullOrWhiteSpace(settings.MessageText) ? DefaultMessages : settings.MessageText;
        int gapMs = Math.Clamp(settings.FriendGapMs, 300, 5000);
        gapNum.Value = Math.Clamp(gapMs / 1000M, 0.3M, 5.0M);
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
        else nextRun = DateTime.MinValue;
        if (!string.IsNullOrWhiteSpace(settings.LastResult))
        {
            statusLabel.Text = "上次结果：" + settings.LastResult;
        }
        RefreshFriendsUi(true);
        RefreshUpdateUi();
        RefreshHomeState();
    }

    private void SaveUiToSettings()
    {
        if (messageInput == null || messageInput.IsDisposed) return;
        settings.MessageText = messageInput.Box.Text;
        settings.FriendGapMs = Math.Clamp((int)Math.Round(gapNum.Value * 1000M), 300, 5000);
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
        RefreshHomeState();
    }

    private async Task OnScheduleTickAsync()
    {
        if (autoToggle == null || !autoToggle.Checked || taskRunning || !webReady) return;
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

    // ======================= 任务执行 =======================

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
        RefreshHomeState();
        progressBar.Value = 0;
        statusLabel.Text = "正在准备文案并注入自动化脚本…";
        ShowNativeNotification("任务开始",
            scheduled ? "每日定时任务已启动，正在准备发送…" : "手动任务已启动，正在准备发送…",
            ToolTipIcon.Info);

        string message = await PickMessageAsync();
        int gapMs = Math.Clamp(settings.FriendGapMs, 300, 5000);
        AppendLog((scheduled ? "[定时任务] " : "") + "任务开始，准备发送：" + message);
        try
        {
            string cfg = "window.__SPARK_TASK__ = " + JsonSerializer.Serialize(new Dictionary<string, object>
            {
                ["message"] = message,
                ["maxFriends"] = 100,
                ["friendGapMs"] = gapMs
            }) + ";";
            await webView.CoreWebView2.ExecuteScriptAsync(cfg);
            await webView.CoreWebView2.ExecuteScriptAsync(sparkJs);
            AppendLog("已注入自动识别与发送脚本（仅识别一对一好友，群聊自动跳过；自动统计人数，好友间隔 " + gapMs + " 毫秒）");
        }
        catch (Exception ex)
        {
            taskRunning = false;
            SetTaskButtons();
            RefreshHomeState();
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
        RefreshHomeState();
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
        RefreshHomeState();
        ShowNativeNotification(success ? "续火花完成" : "续火花失败", safeMsg,
            success ? ToolTipIcon.Info : ToolTipIcon.Error);
        if (!currentTaskScheduled)
        {
            MessageBox.Show(this, safeMsg, success ? "续火花成功" : "续火花失败",
                MessageBoxButtons.OK,
                success ? MessageBoxIcon.Information : MessageBoxIcon.Warning);
        }
    }

    // ======================= 链接 / 弹窗 =======================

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
            ClientSize = new Size(470, 600),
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
            CornerRadius = 22,
            BackColor = Theme.HeroStart,
            BorderColor = Theme.HeroBorder,
            BorderWidth = 1
        };
        Label name = Ui.Label("续火花助手", 15F, Color.White, true, Theme.HeroStart);
        name.Location = new Point(18, 15);
        TagBadge ver = new("Windows 版 v" + AppVersion, Theme.Card, Theme.Primary)
        {
            Location = new Point(126, 17)
        };
        Label slogan = Ui.Label("让每一簇火花，都不缺席。", 10.5F, Color.White, true, Theme.HeroStart);
        slogan.Location = new Point(18, 50);
        Label desc = new()
        {
            Text = "在 Windows 上通过内嵌 Edge 浏览器登录抖音网页版，本地自动续火花。",
            AutoSize = false,
            Size = new Size(326, 34),
            Font = Theme.UiFont(8.8F),
            ForeColor = Theme.HeroSub,
            BackColor = Theme.HeroStart,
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
                    BackColor = Theme.HeroStart,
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
            Size = new Size(434, 378),
            CornerRadius = 22,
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
                 + "• 自动识别一对一火花好友、跳过群聊，自动统计人数，无需手动填写；本地文案与 AI 文案均可选\r\n"
                 + "• 每日定时自动发送 + 随机延迟；支持开机自启动、最小化到托盘后后台常驻，并显示系统通知（开始 / 进度 / 完成 / 失败）\r\n"
                 + "• 三页界面：续火花 / 好友 / 设置；好友页保存最近一次识别到的火花好友与发送结果\r\n"
                 + "• 支持跟随系统 / 浅色 / 深色主题，应用内检查更新，发现新版本时打开系统浏览器前往官网下载页；支持退出登录 / 更换账号\r\n"
                 + "• 官网、QQ 交流群（" + QqGroup + "）、赞赏码入口\r\n\r\n"
                 + "隐私与声明\r\n"
                 + "登录状态、设置与 API Key 仅保存在本机，不收集、不上传用户数据。\r\n"
                 + "本工具为个人学习与开源项目，与抖音、字节跳动及其关联公司无关；模拟网页操作相对降低风控风险，但不承诺不会被封号，请自行评估并遵守平台规则。"
        };
        body.Controls.Add(bodyText);

        UiButton ok = Ui.Button("知道了", UiButtonStyle.Primary, 38);
        ok.AutoSize = false;
        ok.Size = new Size(120, 38);
        ok.Location = new Point((dlg.ClientSize.Width - 120) / 2, 540);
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
