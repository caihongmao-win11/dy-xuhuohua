using System.Diagnostics;
using System.Drawing;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Reflection;
using System.Text;
using System.Text.Json;
using System.Windows.Forms;
using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;

namespace DyXuhuohua.Windows;

public sealed class MainForm : Form
{
    private const string AppVersion = "1.3";
    private const string Repo = "caihongmao-win11/dy-xuhuohua";
    private const string ReleasesUrl = "https://github.com/" + Repo + "/releases/latest";
    private const string SiteUrl = "https://caihongmao-win11.github.io/dy-xuhuohua/";
    private const string AuthorName = "彩虹猫-win11";
    private const string ChatUrl = "https://www.douyin.com/chat";
    private const string QqGroup = "1138412014";
    private const string QqScheme = "mqqapi://card/show_pslcard?src_type=internal&version=1&uin="
        + QqGroup + "&card_type=group&source=qrcode";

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
    private ProgressBar progressBar;
    private TextBox logBox;
    private TextBox messageBox;
    private NumericUpDown friendCountNum;
    private TextBox apiKeyBox;
    private TextBox apiUrlBox;
    private TextBox apiModelBox;
    private CheckBox autoCheck;
    private DateTimePicker timePicker;
    private NumericUpDown jitterNum;
    private Button btnStart;
    private Button btnStop;
    private Button btnUpdate;
    private SplitContainer splitContainer;

    private bool webReady = false;
    private bool taskRunning = false;
    private bool currentTaskScheduled = false;
    private bool updating = false;
    private DateTime nextRun = DateTime.MinValue;

    public MainForm()
    {
        settings = AppSettings.Load();
        sparkJs = LoadEmbeddedText("spark_web.js");
        InitializeWindow();
        BuildUi();
        ApplySettingsToUi();

        scheduleTimer.Tick += async (_, _) => await OnScheduleTickAsync();
        scheduleTimer.Start();

        FormClosing += (_, _) =>
        {
            SaveUiToSettings();
            settings.Save();
            timerStopSafe();
        };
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
        Width = 1280;
        Height = 820;
        MinimumSize = new Size(980, 660);
        StartPosition = FormStartPosition.CenterScreen;
        BackColor = Color.FromArgb(245, 246, 248);
        Font = new Font("Microsoft YaHei UI", 9F);
        try
        {
            using Stream iconStream = Assembly.GetExecutingAssembly().GetManifestResourceStream("app.ico");
            if (iconStream != null) Icon = new Icon(iconStream);
        }
        catch { }
    }

    private void BuildUi()
    {
        Panel toolbar = new()
        {
            Dock = DockStyle.Top,
            Height = 54,
            BackColor = Color.White,
            Padding = new Padding(12, 8, 12, 8)
        };
        FlowLayoutPanel toolbarFlow = new()
        {
            Dock = DockStyle.Fill,
            FlowDirection = FlowDirection.LeftToRight,
            WrapContents = false,
            BackColor = Color.White
        };
        Label appTitle = new()
        {
            Text = "续火花助手",
            AutoSize = true,
            Font = new Font(Font.FontFamily, 13F, FontStyle.Bold),
            ForeColor = Color.FromArgb(17, 17, 17),
            Margin = new Padding(0, 10, 8, 0)
        };
        Label versionLabel = new()
        {
            Text = "Windows 版 v" + AppVersion,
            AutoSize = true,
            ForeColor = Color.FromArgb(122, 128, 138),
            Margin = new Padding(0, 13, 18, 0)
        };
        toolbarFlow.Controls.Add(appTitle);
        toolbarFlow.Controls.Add(versionLabel);

        Button btnChat = MakeToolButton("回到聊天页");
        btnChat.Click += (_, _) =>
        {
            if (!webReady) return;
            webView.CoreWebView2.Navigate(ChatUrl);
            AppendLog("已回到抖音聊天页");
        };
        Button btnReload = MakeToolButton("刷新页面");
        btnReload.Click += (_, _) =>
        {
            if (webReady) webView.Reload();
        };
        btnStart = MakePrimaryToolButton("开始续火花");
        btnStart.Click += async (_, _) => await StartTaskAsync(false);
        btnStop = MakeToolButton("停止");
        btnStop.Enabled = false;
        btnStop.Click += (_, _) => StopTask("任务已手动停止");
        btnUpdate = MakeToolButton("检查更新");
        btnUpdate.Click += async (_, _) => await CheckUpdatesAsync();

        toolbarFlow.Controls.Add(btnChat);
        toolbarFlow.Controls.Add(btnReload);
        toolbarFlow.Controls.Add(btnStart);
        toolbarFlow.Controls.Add(btnStop);
        toolbarFlow.Controls.Add(btnUpdate);
        toolbar.Controls.Add(toolbarFlow);

        splitContainer = new SplitContainer
        {
            Dock = DockStyle.Fill,
            Size = new Size(1200, 700),
            FixedPanel = FixedPanel.Panel2,
            Panel1MinSize = 520,
            Panel2MinSize = 340,
            SplitterWidth = 1,
            BackColor = Color.FromArgb(236, 238, 242)
        };

        webView = new WebView2 { Dock = DockStyle.Fill };
        webLoadingLabel = new Label
        {
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.MiddleCenter,
            BackColor = Color.White,
            ForeColor = Color.FromArgb(122, 128, 138),
            Text = "正在初始化内嵌浏览器（Microsoft Edge WebView2）…"
        };
        splitContainer.Panel1.Controls.Add(webView);
        splitContainer.Panel1.Controls.Add(webLoadingLabel);
        webLoadingLabel.BringToFront();

        Panel rightScroll = new()
        {
            Dock = DockStyle.Fill,
            AutoScroll = true,
            BackColor = Color.FromArgb(245, 246, 248),
            Padding = new Padding(12, 10, 12, 12)
        };
        TableLayoutPanel rightLayout = new()
        {
            Dock = DockStyle.Top,
            AutoSize = true,
            AutoSizeMode = AutoSizeMode.GrowAndShrink,
            ColumnCount = 1,
            Padding = new Padding(0)
        };
        rightLayout.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100F));
        rightScroll.Controls.Add(rightLayout);

        void AddRight(Control c, int height = 0)
        {
            c.Dock = DockStyle.Fill;
            if (height > 0) c.Height = height;
            c.Margin = new Padding(0, 0, 0, 8);
            rightLayout.RowStyles.Add(new RowStyle(SizeType.AutoSize));
            rightLayout.Controls.Add(c);
        }

        Label heading = new()
        {
            Text = "抖音网页版 · 本地自动续火花",
            AutoSize = true,
            Font = new Font(Font.FontFamily, 11.5F, FontStyle.Bold),
            ForeColor = Color.FromArgb(17, 17, 17),
            Margin = new Padding(0, 2, 0, 2)
        };
        AddRight(heading);

        Label intro = new()
        {
            Text = "右侧内嵌 Edge 浏览器登录抖音网页版，Cookie 保存在本机；与 Android 版共用同一套自动识别脚本。",
            AutoSize = false,
            Height = 40,
            ForeColor = Color.FromArgb(122, 128, 138),
            Margin = new Padding(0, 0, 0, 10)
        };
        AddRight(intro);

        AddRight(new Label { Text = "消息文案（每行一条，随机选择）", AutoSize = true, ForeColor = Color.FromArgb(122, 128, 138) });
        messageBox = new TextBox
        {
            Multiline = true,
            ScrollBars = ScrollBars.Vertical,
            Height = 104,
            BackColor = Color.White,
            BorderStyle = BorderStyle.FixedSingle
        };
        AddRight(messageBox);

        AddRight(new Label { Text = "火花好友总数（0 = 自动扫到列表底部）", AutoSize = true, ForeColor = Color.FromArgb(122, 128, 138) });
        friendCountNum = new NumericUpDown
        {
            Minimum = 0,
            Maximum = 100,
            Height = 32,
            BackColor = Color.White
        };
        AddRight(friendCountNum);

        GroupBox aiGroup = new()
        {
            Text = "AI 文案（可选，OpenAI / DeepSeek 兼容接口）",
            Height = 168,
            ForeColor = Color.FromArgb(75, 85, 99),
            BackColor = Color.White
        };
        TableLayoutPanel aiGrid = new()
        {
            Dock = DockStyle.Fill,
            ColumnCount = 2,
            RowCount = 3,
            Padding = new Padding(8, 4, 8, 6)
        };
        aiGrid.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute, 76F));
        aiGrid.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100F));
        aiGrid.RowStyles.Add(new RowStyle(SizeType.Percent, 33.3F));
        aiGrid.RowStyles.Add(new RowStyle(SizeType.Percent, 33.3F));
        aiGrid.RowStyles.Add(new RowStyle(SizeType.Percent, 33.3F));
        apiKeyBox = new TextBox { Dock = DockStyle.Fill, PasswordChar = '●', Margin = new Padding(2, 3, 2, 3) };
        apiUrlBox = new TextBox { Dock = DockStyle.Fill, Margin = new Padding(2, 3, 2, 3) };
        apiModelBox = new TextBox { Dock = DockStyle.Fill, Margin = new Padding(2, 3, 2, 3) };
        AddAiRow(aiGrid, 0, "API Key", apiKeyBox);
        AddAiRow(aiGrid, 1, "接口地址", apiUrlBox);
        AddAiRow(aiGrid, 2, "模型名称", apiModelBox);
        aiGroup.Controls.Add(aiGrid);
        AddRight(aiGroup);

        FlowLayoutPanel autoFlow = new()
        {
            Height = 62,
            WrapContents = true,
            BackColor = Color.Transparent,
            Padding = new Padding(0, 2, 0, 2)
        };
        autoCheck = new CheckBox
        {
            Text = "启用每日自动发送",
            AutoSize = true,
            Margin = new Padding(0, 6, 12, 4)
        };
        autoCheck.CheckedChanged += (_, _) =>
        {
            if (autoCheck.Checked) ComputeNextRun();
            else nextRun = DateTime.MinValue;
        };
        timePicker = new DateTimePicker
        {
            Format = DateTimePickerFormat.Custom,
            CustomFormat = "HH:mm",
            ShowUpDown = true,
            Width = 78,
            Margin = new Padding(0, 3, 8, 4)
        };
        timePicker.ValueChanged += (_, _) => { if (autoCheck.Checked) ComputeNextRun(); };
        jitterNum = new NumericUpDown
        {
            Minimum = 0,
            Maximum = 180,
            Width = 60,
            Margin = new Padding(0, 3, 4, 4)
        };
        jitterNum.ValueChanged += (_, _) => { if (autoCheck.Checked) ComputeNextRun(); };
        autoFlow.Controls.Add(autoCheck);
        autoFlow.Controls.Add(new Label { Text = "时间", AutoSize = true, Margin = new Padding(0, 8, 4, 4) });
        autoFlow.Controls.Add(timePicker);
        autoFlow.Controls.Add(new Label { Text = "随机延迟", AutoSize = true, Margin = new Padding(0, 8, 4, 4) });
        autoFlow.Controls.Add(jitterNum);
        autoFlow.Controls.Add(new Label { Text = "分钟", AutoSize = true, Margin = new Padding(0, 8, 0, 4) });
        AddRight(autoFlow);

        FlowLayoutPanel actionFlow = new()
        {
            Height = 36,
            WrapContents = false,
            BackColor = Color.Transparent
        };
        Button btnSave = MakeSmallButton("保存设置");
        btnSave.Click += (_, _) =>
        {
            SaveUiToSettings();
            settings.Save();
            if (autoCheck.Checked) ComputeNextRun();
            statusLabel.Text = "设置已保存";
            AppendLog("设置已保存到本机");
        };
        Button btnSite = MakeSmallButton("官网");
        btnSite.Click += (_, _) => OpenUrl(SiteUrl);
        Button btnQq = MakeSmallButton("QQ 群");
        btnQq.Click += (_, _) => OpenQqGroup();
        Button btnDonate = MakeSmallButton("赞赏码");
        btnDonate.Click += (_, _) => ShowDonateDialog();
        Button btnAbout = MakeSmallButton("说明");
        btnAbout.Click += (_, _) => MessageBox.Show(this,
            "续火花助手 Windows v" + AppVersion + "\n\n" +
            "在右侧内嵌 Edge 浏览器中登录抖音网页版后，点击顶部「开始续火花」即可自动识别一对一火花好友并发送问候，自动跳过群聊。\n\n" +
            "登录状态与设置仅保存在本机，不收集、不上传用户数据。\n\n" +
            "本工具为个人学习与开源项目，与抖音、字节跳动及其关联公司无关；自动化操作第三方平台可能带来账号风控等风险。",
            "关于续火花助手", MessageBoxButtons.OK, MessageBoxIcon.Information);
        actionFlow.Controls.Add(btnSave);
        actionFlow.Controls.Add(btnSite);
        actionFlow.Controls.Add(btnQq);
        actionFlow.Controls.Add(btnDonate);
        actionFlow.Controls.Add(btnAbout);
        foreach (Control c in actionFlow.Controls) c.Margin = new Padding(0, 2, 8, 2);
        AddRight(actionFlow);

        progressBar = new ProgressBar
        {
            Minimum = 0,
            Maximum = 100,
            Height = 12,
            Style = ProgressBarStyle.Continuous
        };
        AddRight(progressBar);

        statusLabel = new Label
        {
            Text = "尚未开始",
            AutoSize = true,
            ForeColor = Color.FromArgb(52, 130, 255),
            Margin = new Padding(0, 0, 0, 8)
        };
        AddRight(statusLabel);

        AddRight(new Label { Text = "运行日志", AutoSize = true, ForeColor = Color.FromArgb(122, 128, 138) });
        logBox = new TextBox
        {
            Multiline = true,
            ReadOnly = true,
            ScrollBars = ScrollBars.Vertical,
            Height = 230,
            Font = new Font("Consolas", 9F),
            BackColor = Color.White,
            BorderStyle = BorderStyle.FixedSingle
        };
        AddRight(logBox);

        Label disclaimer = new()
        {
            Text = "免责声明：本工具为个人学习与开源项目，与抖音、字节跳动及其关联公司无关；自动化操作第三方平台可能带来账号风控等风险。",
            AutoSize = false,
            Height = 46,
            ForeColor = Color.FromArgb(168, 173, 182),
            Margin = new Padding(0, 2, 0, 4)
        };
        AddRight(disclaimer);

        splitContainer.Panel2.Controls.Add(rightScroll);

        Controls.Add(splitContainer);
        Controls.Add(toolbar);
    }

    private static void AddAiRow(TableLayoutPanel grid, int row, string label, Control input)
    {
        Label l = new()
        {
            Text = label,
            AutoSize = true,
            Anchor = AnchorStyles.Left,
            ForeColor = Color.FromArgb(75, 85, 99),
            Margin = new Padding(0, 7, 4, 0)
        };
        grid.Controls.Add(l, 0, row);
        grid.Controls.Add(input, 1, row);
    }

    private Button MakeToolButton(string text)
    {
        Button b = new()
        {
            Text = text,
            AutoSize = true,
            Height = 36,
            FlatStyle = FlatStyle.Flat,
            BackColor = Color.FromArgb(234, 242, 255),
            ForeColor = Color.FromArgb(52, 130, 255),
            Font = new Font(Font, FontStyle.Bold),
            Cursor = Cursors.Hand,
            Margin = new Padding(0, 3, 8, 3),
            Padding = new Padding(8, 0, 8, 0)
        };
        b.FlatAppearance.BorderSize = 0;
        b.FlatAppearance.MouseOverBackColor = Color.FromArgb(220, 233, 255);
        return b;
    }

    private Button MakePrimaryToolButton(string text)
    {
        Button b = MakeToolButton(text);
        b.BackColor = Color.FromArgb(52, 130, 255);
        b.ForeColor = Color.White;
        b.FlatAppearance.MouseOverBackColor = Color.FromArgb(43, 111, 224);
        return b;
    }

    private Button MakeSmallButton(string text)
    {
        Button b = new()
        {
            Text = text,
            AutoSize = true,
            Height = 30,
            FlatStyle = FlatStyle.Flat,
            BackColor = Color.White,
            ForeColor = Color.FromArgb(52, 130, 255),
            Font = new Font(Font, FontStyle.Bold),
            Cursor = Cursors.Hand,
            Padding = new Padding(6, 0, 6, 0)
        };
        b.FlatAppearance.BorderColor = Color.FromArgb(220, 232, 255);
        b.FlatAppearance.BorderSize = 1;
        return b;
    }

    protected override void OnShown(EventArgs e)
    {
        base.OnShown(e);
        try
        {
            if (splitContainer != null && splitContainer.Width > 900)
                splitContainer.SplitterDistance = Math.Max(splitContainer.Panel1MinSize,
                    splitContainer.Width - 370);
        }
        catch { }
        _ = InitWebViewAsync();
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
        }
        catch (Exception ex)
        {
            webLoadingLabel.Text = "内嵌浏览器初始化失败：\n" + ex.Message
                + "\n\n请确认系统已安装 Microsoft Edge WebView2 Runtime。";
            AppendLog("WebView2 初始化失败：" + ex.Message);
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
        messageBox.Text = string.IsNullOrWhiteSpace(settings.MessageText) ? DefaultMessages : settings.MessageText;
        friendCountNum.Value = Math.Clamp(settings.FriendCount, 0, 100);
        apiKeyBox.Text = settings.ApiKey ?? "";
        apiUrlBox.Text = string.IsNullOrWhiteSpace(settings.ApiUrl) ? DefaultApiUrl : settings.ApiUrl;
        apiModelBox.Text = string.IsNullOrWhiteSpace(settings.ApiModel) ? DefaultApiModel : settings.ApiModel;
        autoCheck.Checked = settings.AutoEnabled;
        int h = Math.Clamp(settings.Hour, 0, 23);
        int m = Math.Clamp(settings.Minute, 0, 59);
        timePicker.Value = new DateTime(DateTime.Today.Year, DateTime.Today.Month, DateTime.Today.Day, h, m, 0);
        jitterNum.Value = Math.Clamp(settings.JitterMinutes, 0, 180);
        if (autoCheck.Checked) ComputeNextRun();
        if (!string.IsNullOrWhiteSpace(settings.LastResult))
        {
            statusLabel.Text = "上次结果：" + settings.LastResult;
        }
    }

    private void SaveUiToSettings()
    {
        settings.MessageText = messageBox.Text;
        settings.FriendCount = (int)friendCountNum.Value;
        settings.ApiKey = apiKeyBox.Text.Trim();
        settings.ApiUrl = apiUrlBox.Text.Trim();
        settings.ApiModel = apiModelBox.Text.Trim();
        settings.AutoEnabled = autoCheck.Checked;
        settings.Hour = timePicker.Value.Hour;
        settings.Minute = timePicker.Value.Minute;
        settings.JitterMinutes = (int)jitterNum.Value;
    }

    private void ComputeNextRun()
    {
        int h = timePicker.Value.Hour;
        int m = timePicker.Value.Minute;
        int jitter = (int)jitterNum.Value;
        int extra = jitter > 0 ? Random.Shared.Next(0, jitter + 1) : 0;
        DateTime candidate = DateTime.Today.AddHours(h).AddMinutes(m).AddMinutes(extra);
        if (candidate <= DateTime.Now.AddSeconds(5)) candidate = candidate.AddDays(1);
        nextRun = candidate;
        AppendLog("下一次自动发送：" + nextRun.ToString("M月d日 HH:mm"));
    }

    private async Task OnScheduleTickAsync()
    {
        if (!autoCheck.Checked || taskRunning || !webReady) return;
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
        SetTaskButtons();
        progressBar.Value = 0;
        statusLabel.Text = "正在准备文案并注入自动化脚本…";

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
        }
    }

    private async Task<string> PickMessageAsync()
    {
        string key = apiKeyBox.Text.Trim();
        if (key.Length > 0)
        {
            try
            {
                string url = apiUrlBox.Text.Trim();
                if (url.Length == 0) url = DefaultApiUrl;
                string model = apiModelBox.Text.Trim();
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
        return PickLocalMessage(messageBox.Text);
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
        if (string.IsNullOrWhiteSpace(body)) return "该版本暂无更新日志";
        string text = body.Replace("\r\n", "\n").Replace("\r", "\n");
        text = text.Replace("**", "").Replace("__", "");
        string[] lines = text.Split('\n');
        StringBuilder sb = new();
        foreach (string raw in lines)
        {
            string line = raw.Trim();
            if (line.Length == 0) continue;
            if (line.StartsWith("### ")) line = "◆ " + line.Substring(4).Trim();
            else if (line.StartsWith("## ")) line = "■ " + line.Substring(3).Trim();
            else if (line.StartsWith("# ")) line = "▎ " + line.Substring(2).Trim();
            else if (line.StartsWith("- ") || line.StartsWith("* ")) line = "• " + line.Substring(2).Trim();
            sb.AppendLine(line);
        }
        string result = sb.ToString().Trim();
        return result.Length > 800 ? result.Substring(0, 800) + "…" : result;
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
            Process.Start(new ProcessStartInfo(QqScheme) { UseShellExecute = true });
        }
        catch
        {
            try { Clipboard.SetText(QqGroup); } catch { }
            MessageBox.Show(this,
                "未检测到 QQ。\n\n已复制群号 " + QqGroup + "，请打开 QQ 搜索该群号加入交流群。",
                "QQ 交流群", MessageBoxButtons.OK, MessageBoxIcon.Information);
        }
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
                BackColor = Color.White,
                ClientSize = new Size(380, 470),
                Font = Font
            };
            PictureBox pic = new()
            {
                Dock = DockStyle.Fill,
                SizeMode = PictureBoxSizeMode.Zoom,
                Image = img,
                Padding = new Padding(20)
            };
            Label tip = new()
            {
                Text = "打开对应 App 扫一扫，赞赏完全自愿",
                Dock = DockStyle.Bottom,
                Height = 44,
                TextAlign = ContentAlignment.MiddleCenter,
                ForeColor = Color.FromArgb(122, 128, 138)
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