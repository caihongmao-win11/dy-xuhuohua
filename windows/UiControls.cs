using System.Drawing.Drawing2D;
using Microsoft.Win32;

namespace DyXuhuohua.Windows;

/// <summary>双主题调色板：跟随系统 / 浅色 / 深色（v1.7 起为 SukiSU 风格绿色系）。</summary>
internal static class Theme
{
    public static string Mode { get; private set; } = "system";
    public static bool IsDark { get; private set; }

    public static Color Bg { get; private set; }
    public static Color Card { get; private set; }
    public static Color CardBorder { get; private set; }
    public static Color Line { get; private set; }
    public static Color Splitter { get; private set; }
    public static Color Text { get; private set; }
    public static Color Sub { get; private set; }
    public static Color Hint { get; private set; }
    public static Color InputBg { get; private set; }
    public static Color InputBorder { get; private set; }
    public static Color Primary { get; private set; }
    public static Color PrimaryHover { get; private set; }
    public static Color PrimaryPressed { get; private set; }
    public static Color PrimaryGradientEnd { get; private set; }
    public static Color PrimaryDisabled { get; private set; }
    public static Color PrimaryTint { get; private set; }
    public static Color PrimaryTintHover { get; private set; }
    public static Color PrimaryTintPressed { get; private set; }
    public static Color OnPrimary { get; private set; }
    public static Color Green { get; private set; }
    public static Color Warn { get; private set; }
    public static Color Danger { get; private set; }
    public static Color DangerTint { get; private set; }
    public static Color DangerTintHover { get; private set; }
    public static Color DangerTintPressed { get; private set; }
    public static Color DangerDisabled { get; private set; }
    public static Color ControlDisabled { get; private set; }
    public static Color LogBg { get; private set; }
    public static Color LogText { get; private set; }
    public static Color SwitchOff { get; private set; }
    public static Color ProgressTrack { get; private set; }
    public static Color HeroFill { get; private set; }
    public static Color HeroBorder { get; private set; }
    public static Color HeroStart { get; private set; }
    public static Color HeroEnd { get; private set; }
    public static Color HeroSub { get; private set; }
    public static Color HeroAccent { get; private set; }
    public static Color HeroBadStart { get; private set; }
    public static Color HeroBadEnd { get; private set; }
    public static Color NavBg { get; private set; }
    public static Color NavBorder { get; private set; }
    public static Color NavHover { get; private set; }
    public static Color NavUnselected { get; private set; }
    public static Color BannerStart { get; private set; }
    public static Color BannerEnd { get; private set; }
    public static Color BannerBorder { get; private set; }
    public static Color ChangelogBg { get; private set; }
    public static Color PillBg { get; private set; }
    public static Color StatusGreenBg { get; private set; }
    public static Color StatusWarnBg { get; private set; }
    public static Color StatusErrBg { get; private set; }
    public static Color StatusErrText { get; private set; }

    static Theme()
    {
        ApplyLight();
    }

    public static void Apply(string mode)
    {
        string normalized = NormalizeMode(mode);
        Mode = normalized;
        IsDark = normalized == "dark" || (normalized == "system" && IsSystemDark());
        if (IsDark) ApplyDark(); else ApplyLight();
    }

    public static string NormalizeMode(string mode)
    {
        return string.Equals(mode, "dark", StringComparison.OrdinalIgnoreCase) ? "dark"
            : string.Equals(mode, "light", StringComparison.OrdinalIgnoreCase) ? "light" : "system";
    }

    public static bool IsSystemDark()
    {
        try
        {
            using RegistryKey key = Registry.CurrentUser.OpenSubKey(
                @"Software\Microsoft\Windows\CurrentVersion\Themes\Personalize");
            object value = key?.GetValue("AppsUseLightTheme");
            if (value is int i) return i == 0;
        }
        catch { }
        return false;
    }

    private static void ApplyLight()
    {
        Bg = Color.FromArgb(0xF4, 0xF6, 0xF4);
        Card = Color.White;
        CardBorder = Color.FromArgb(0xE4, 0xEA, 0xE6);
        Line = Color.FromArgb(0xED, 0xEF, 0xEE);
        Splitter = Color.FromArgb(0xE4, 0xEA, 0xE6);
        Text = Color.FromArgb(0x11, 0x15, 0x13);
        Sub = Color.FromArgb(0x6B, 0x73, 0x70);
        Hint = Color.FromArgb(0xA0, 0xA7, 0xA4);
        InputBg = Color.FromArgb(0xF1, 0xF4, 0xF2);
        InputBorder = Color.FromArgb(0xDF, 0xE6, 0xE1);
        Primary = Color.FromArgb(0x17, 0xA6, 0x5A);
        PrimaryHover = Color.FromArgb(0x1F, 0xB4, 0x66);
        PrimaryPressed = Color.FromArgb(0x12, 0x8B, 0x4A);
        PrimaryGradientEnd = Color.FromArgb(0x2B, 0xBF, 0x6E);
        PrimaryDisabled = Color.FromArgb(0xA9, 0xDC, 0xC0);
        PrimaryTint = Color.FromArgb(0xE5, 0xF6, 0xEC);
        PrimaryTintHover = Color.FromArgb(0xD9, 0xF1, 0xE3);
        PrimaryTintPressed = Color.FromArgb(0xD4, 0xEF, 0xDF);
        OnPrimary = Color.White;
        Green = Color.FromArgb(0x17, 0xA6, 0x5A);
        Warn = Color.FromArgb(0xD9, 0x77, 0x06);
        Danger = Color.FromArgb(0xD9, 0x4B, 0x4B);
        DangerTint = Color.FromArgb(0xFF, 0xF1, 0xF0);
        DangerTintHover = Color.FromArgb(0xFF, 0xE1, 0xDF);
        DangerTintPressed = Color.FromArgb(0xFF, 0xD9, 0xD6);
        DangerDisabled = Color.FromArgb(0xF0, 0xF2, 0xF1);
        ControlDisabled = Color.FromArgb(0xF0, 0xF2, 0xF1);
        LogBg = Color.FromArgb(0xF6, 0xF8, 0xF7);
        LogText = Color.FromArgb(0x4B, 0x55, 0x63);
        SwitchOff = Color.FromArgb(0xD8, 0xDE, 0xDA);
        ProgressTrack = Color.FromArgb(0xE6, 0xEB, 0xE7);
        HeroFill = Color.FromArgb(0x1F, 0xA8, 0x5E);
        HeroBorder = Color.FromArgb(0x15, 0x7A, 0x44);
        HeroStart = Color.FromArgb(0x1F, 0xA8, 0x5E);
        HeroEnd = Color.FromArgb(0x15, 0x7A, 0x44);
        HeroSub = Color.FromArgb(0xD6, 0xF5, 0xE2);
        HeroAccent = Color.FromArgb(0xBD, 0xF6, 0xD4);
        HeroBadStart = Color.FromArgb(0x4B, 0x55, 0x63);
        HeroBadEnd = Color.FromArgb(0x37, 0x41, 0x51);
        NavBg = Color.FromArgb(0xF7, 0xFA, 0xF8);
        NavBorder = Color.FromArgb(0xE4, 0xEA, 0xE6);
        NavHover = Color.FromArgb(0xF0, 0xF5, 0xF1);
        NavUnselected = Color.FromArgb(0x6B, 0x73, 0x70);
        BannerStart = Color.FromArgb(0xE9, 0xF8, 0xEF);
        BannerEnd = Color.FromArgb(0xF8, 0xFC, 0xFA);
        BannerBorder = Color.FromArgb(0xCF, 0xEE, 0xDD);
        ChangelogBg = Color.FromArgb(0xF6, 0xF8, 0xF7);
        PillBg = Color.FromArgb(0xF0, 0xF2, 0xF1);
        StatusGreenBg = Color.FromArgb(0xE4, 0xF7, 0xEC);
        StatusWarnBg = Color.FromArgb(0xFF, 0xF4, 0xE5);
        StatusErrBg = Color.FromArgb(0xFD, 0xEC, 0xEC);
        StatusErrText = Color.FromArgb(0xD6, 0x45, 0x45);
    }

    private static void ApplyDark()
    {
        Bg = Color.FromArgb(0x00, 0x00, 0x00);
        Card = Color.FromArgb(0x1C, 0x1C, 0x1E);
        CardBorder = Color.FromArgb(0x2A, 0x2A, 0x2D);
        Line = Color.FromArgb(0x2A, 0x2A, 0x2D);
        Splitter = Color.FromArgb(0x2A, 0x2A, 0x2D);
        Text = Color.FromArgb(0xF5, 0xF5, 0xF7);
        Sub = Color.FromArgb(0x98, 0x98, 0x9F);
        Hint = Color.FromArgb(0x6C, 0x6C, 0x72);
        InputBg = Color.FromArgb(0x26, 0x26, 0x29);
        InputBorder = Color.FromArgb(0x34, 0x34, 0x38);
        Primary = Color.FromArgb(0x4A, 0xDE, 0x80);
        PrimaryHover = Color.FromArgb(0x5F, 0xE6, 0x8F);
        PrimaryPressed = Color.FromArgb(0x36, 0xC6, 0x6A);
        PrimaryGradientEnd = Color.FromArgb(0x36, 0xC6, 0x6A);
        PrimaryDisabled = Color.FromArgb(0x1E, 0x4A, 0x30);
        PrimaryTint = Color.FromArgb(0x12, 0x33, 0x23);
        PrimaryTintHover = Color.FromArgb(0x17, 0x40, 0x2C);
        PrimaryTintPressed = Color.FromArgb(0x1A, 0x45, 0x30);
        OnPrimary = Color.FromArgb(0x06, 0x21, 0x0F);
        Green = Color.FromArgb(0x4A, 0xDE, 0x80);
        Warn = Color.FromArgb(0xF5, 0xB0, 0x4C);
        Danger = Color.FromArgb(0xFF, 0x7A, 0x7A);
        DangerTint = Color.FromArgb(0x3A, 0x1F, 0x22);
        DangerTintHover = Color.FromArgb(0x4A, 0x28, 0x2C);
        DangerTintPressed = Color.FromArgb(0x52, 0x2C, 0x31);
        DangerDisabled = Color.FromArgb(0x26, 0x26, 0x29);
        ControlDisabled = Color.FromArgb(0x26, 0x26, 0x29);
        LogBg = Color.FromArgb(0x12, 0x12, 0x14);
        LogText = Color.FromArgb(0xC7, 0xC7, 0xCC);
        SwitchOff = Color.FromArgb(0x3A, 0x3A, 0x3E);
        ProgressTrack = Color.FromArgb(0x2A, 0x2A, 0x2D);
        HeroFill = Color.FromArgb(0x1F, 0x4D, 0x38);
        HeroBorder = Color.FromArgb(0x2A, 0x5A, 0x43);
        HeroStart = Color.FromArgb(0x1F, 0x4D, 0x38);
        HeroEnd = Color.FromArgb(0x0E, 0x23, 0x19);
        HeroSub = Color.FromArgb(0xA6, 0xC9, 0xB5);
        HeroAccent = Color.FromArgb(0x5F, 0xE3, 0x9A);
        HeroBadStart = Color.FromArgb(0x2C, 0x2C, 0x30);
        HeroBadEnd = Color.FromArgb(0x1C, 0x1C, 0x1E);
        NavBg = Color.FromArgb(0x1C, 0x1C, 0x1E);
        NavBorder = Color.FromArgb(0x2A, 0x2A, 0x2D);
        NavHover = Color.FromArgb(0x2C, 0x2C, 0x30);
        NavUnselected = Color.FromArgb(0x8E, 0x8E, 0x93);
        BannerStart = Color.FromArgb(0x16, 0x27, 0x1E);
        BannerEnd = Color.FromArgb(0x14, 0x14, 0x16);
        BannerBorder = Color.FromArgb(0x2A, 0x46, 0x36);
        ChangelogBg = Color.FromArgb(0x12, 0x12, 0x14);
        PillBg = Color.FromArgb(0x2C, 0x2C, 0x30);
        StatusGreenBg = Color.FromArgb(0x12, 0x30, 0x1F);
        StatusWarnBg = Color.FromArgb(0x33, 0x27, 0x0F);
        StatusErrBg = Color.FromArgb(0x3A, 0x1F, 0x22);
        StatusErrText = Color.FromArgb(0xFF, 0x7A, 0x7A);
    }

    public static Font UiFont(float size = 9F, FontStyle style = FontStyle.Regular) =>
        new("Microsoft YaHei UI", size, style);

    public static GraphicsPath RoundPath(RectangleF r, float radius)
    {
        float rr = Math.Max(0, Math.Min(radius, Math.Min(r.Width, r.Height) / 2F));
        GraphicsPath path = new();
        if (rr <= 0.01F)
        {
            path.AddRectangle(r);
            return path;
        }
        float d = rr * 2F;
        path.AddArc(r.X, r.Y, d, d, 180, 90);
        path.AddArc(r.Right - d, r.Y, d, d, 270, 90);
        path.AddArc(r.Right - d, r.Bottom - d, d, d, 0, 90);
        path.AddArc(r.X, r.Bottom - d, d, d, 90, 90);
        path.CloseFigure();
        return path;
    }
}

internal static class Ui
{
    public static TableLayoutPanel Table(int columns, Color bg, int rows = 1)
    {
        TableLayoutPanel t = new()
        {
            Dock = DockStyle.Fill,
            ColumnCount = columns,
            RowCount = rows,
            BackColor = bg,
            Margin = new Padding(0),
            Padding = new Padding(0)
        };
        for (int i = 0; i < columns; i++)
            t.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100F / Math.Max(1, columns)));
        for (int i = 0; i < rows; i++)
            t.RowStyles.Add(new RowStyle(SizeType.Percent, 100F / Math.Max(1, rows)));
        return t;
    }

    public static Label Label(string text, float size, Color color, bool bold = false, Color? bg = null)
    {
        return new Label
        {
            Text = text,
            AutoSize = true,
            Font = Theme.UiFont(size, bold ? FontStyle.Bold : FontStyle.Regular),
            ForeColor = color,
            BackColor = bg ?? Theme.Card,
            Margin = new Padding(0),
            UseMnemonic = false
        };
    }

    /// <summary>左侧主标题 + 副说明，右侧可放任意控件。</summary>
    public static Panel Stack(string title, string sub, Color bg)
    {
        Panel p = new()
        {
            Dock = DockStyle.Fill,
            BackColor = bg,
            Margin = new Padding(0)
        };
        Label t = Label(title, 10F, Theme.Text, false, bg);
        t.Location = new Point(0, 1);
        p.Controls.Add(t);
        if (!string.IsNullOrEmpty(sub))
        {
            Label s = Label(sub, 8F, Theme.Sub, false, bg);
            s.Location = new Point(0, 24);
            p.Controls.Add(s);
        }
        return p;
    }

    /// <summary>SukiSU 风格小节标题：小号灰字，左对齐在卡片上方。</summary>
    public static Label Section(string text, Color bg)
    {
        return new Label
        {
            Text = text,
            Dock = DockStyle.Fill,
            TextAlign = ContentAlignment.BottomLeft,
            Font = Theme.UiFont(8.8F),
            ForeColor = Theme.Sub,
            BackColor = bg,
            Padding = new Padding(4, 0, 0, 4),
            Margin = new Padding(0),
            UseMnemonic = false
        };
    }

    public static Panel Divider(Color bg)
    {
        Panel host = new() { Dock = DockStyle.Fill, BackColor = bg, Margin = new Padding(0) };
        Panel line = new()
        {
            Height = 1,
            BackColor = Theme.Line,
            Location = new Point(0, 7)
        };
        host.Controls.Add(line);
        host.Resize += (_, _) => line.Width = host.Width;
        return host;
    }

    public static CardPanel Card(int height, Padding? padding = null, Color? fill = null, Color? border = null, int radius = 20)
    {
        return new CardPanel
        {
            CornerRadius = radius,
            BackColor = fill ?? Theme.Card,
            BorderColor = border ?? Theme.CardBorder,
            BorderWidth = 1,
            Padding = padding ?? new Padding(16, 14, 16, 14),
            Margin = new Padding(0),
            Height = height
        };
    }

    public static UiButton Button(string text, UiButtonStyle style = UiButtonStyle.Secondary, int height = 38)
    {
        UiButton b = new()
        {
            Text = text,
            Height = height,
            Font = Theme.UiFont(9F, FontStyle.Bold),
            CornerRadius = Math.Max(10, height / 2),
            Cursor = Cursors.Hand
        };
        ApplyButtonStyle(b, style);
        return b;
    }

    public static void ApplyButtonStyle(UiButton b, UiButtonStyle style)
    {
        switch (style)
        {
            case UiButtonStyle.Primary:
                b.NormalColor = Theme.Primary;
                b.HoverColor = Theme.PrimaryHover;
                b.PressedColor = Theme.PrimaryPressed;
                b.ForeColor = Theme.OnPrimary;
                b.DisabledColor = Theme.PrimaryDisabled;
                b.DisabledTextColor = Theme.OnPrimary;
                break;
            case UiButtonStyle.Danger:
                b.NormalColor = Theme.DangerTint;
                b.HoverColor = Theme.DangerTintHover;
                b.PressedColor = Theme.DangerTintPressed;
                b.ForeColor = Theme.Danger;
                b.DisabledColor = Theme.DangerDisabled;
                b.DisabledTextColor = Theme.Hint;
                break;
            default:
                b.NormalColor = Theme.PrimaryTint;
                b.HoverColor = Theme.PrimaryTintHover;
                b.PressedColor = Theme.PrimaryTintPressed;
                b.ForeColor = Theme.Primary;
                b.DisabledColor = Theme.ControlDisabled;
                b.DisabledTextColor = Theme.Hint;
                break;
        }
        b.Invalidate();
    }

    /// <summary>整行可点击的链接行：左标题 + 副说明，右侧箭头。</summary>
    public static Panel LinkRow(string title, string sub, Color bg, Action onClick)
    {
        Panel row = new() { Dock = DockStyle.Fill, BackColor = bg, Margin = new Padding(0), Cursor = Cursors.Hand };
        Label t = Label(title, 10F, Theme.Text, false, bg);
        t.Location = new Point(0, 4);
        Label s = Label(sub, 8.2F, Theme.Sub, false, bg);
        s.Location = new Point(0, 26);
        Label arrow = Label("›", 13F, Theme.Hint, true, bg);
        arrow.Anchor = AnchorStyles.Right | AnchorStyles.Top;
        arrow.Location = new Point(row.Width - 16, 12);
        row.Controls.Add(t);
        row.Controls.Add(s);
        row.Controls.Add(arrow);
        row.Resize += (_, _) => arrow.Location = new Point(Math.Max(0, row.Width - 16), 12);
        void Hook(Control c) { c.Click += (_, _) => onClick?.Invoke(); }
        Hook(row); Hook(t); Hook(s); Hook(arrow);
        return row;
    }
}

internal enum UiButtonStyle
{
    Secondary,
    Primary,
    Danger
}

/// <summary>带圆角、细边框的卡片容器，子控件放在卡片内。</summary>
internal class CardPanel : Panel
{
    private int _cornerRadius = 20;

    public int CornerRadius
    {
        get => _cornerRadius;
        set { _cornerRadius = Math.Max(0, value); UpdateRegion(); Invalidate(); }
    }

    public Color BorderColor { get; set; } = Theme.CardBorder;

    public int BorderWidth { get; set; } = 1;

    public CardPanel()
    {
        SetStyle(ControlStyles.UserPaint
            | ControlStyles.AllPaintingInWmPaint
            | ControlStyles.OptimizedDoubleBuffer
            | ControlStyles.ResizeRedraw, true);
        BackColor = Theme.Card;
        Margin = new Padding(0);
    }

    protected override void OnResize(EventArgs eventargs)
    {
        base.OnResize(eventargs);
        UpdateRegion();
    }

    private void UpdateRegion()
    {
        if (Width <= 0 || Height <= 0) return;
        using GraphicsPath path = Theme.RoundPath(new RectangleF(0, 0, Width, Height), CornerRadius);
        Region old = Region;
        Region = new Region(path);
        old?.Dispose();
    }

    protected override void OnPaint(PaintEventArgs e)
    {
        base.OnPaint(e);
        if (BorderWidth <= 0 || BorderColor.A == 0) return;
        e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
        float half = BorderWidth / 2F;
        RectangleF rect = new(half, half, Math.Max(1, Width - BorderWidth), Math.Max(1, Height - BorderWidth));
        using GraphicsPath path = Theme.RoundPath(rect, Math.Max(0, CornerRadius - half));
        using Pen pen = new(BorderColor, BorderWidth);
        e.Graphics.DrawPath(pen, path);
    }
}

/// <summary>自绘圆角胶囊按钮，支持悬停 / 按下 / 禁用状态。</summary>
internal sealed class UiButton : Button
{
    private bool _hover;
    private bool _pressed;

    public Color NormalColor { get; set; } = Theme.PrimaryTint;
    public Color HoverColor { get; set; } = Theme.PrimaryTintHover;
    public Color PressedColor { get; set; } = Theme.PrimaryTintPressed;
    public Color DisabledColor { get; set; } = Theme.ControlDisabled;
    public Color DisabledTextColor { get; set; } = Theme.Hint;
    public Color HoverBorderColor { get; set; } = Color.Transparent;
    public int CornerRadius { get; set; } = 18;

    public UiButton()
    {
        SetStyle(ControlStyles.UserPaint
            | ControlStyles.AllPaintingInWmPaint
            | ControlStyles.OptimizedDoubleBuffer
            | ControlStyles.ResizeRedraw
            | ControlStyles.SupportsTransparentBackColor, true);
        FlatStyle = FlatStyle.Flat;
        FlatAppearance.BorderSize = 0;
        BackColor = Color.Transparent;
        UseVisualStyleBackColor = false;
        UseMnemonic = false;
        TabStop = false;
    }

    protected override void OnMouseEnter(EventArgs e)
    {
        base.OnMouseEnter(e);
        _hover = true;
        Invalidate();
    }

    protected override void OnMouseLeave(EventArgs e)
    {
        base.OnMouseLeave(e);
        _hover = false;
        _pressed = false;
        Invalidate();
    }

    protected override void OnMouseDown(MouseEventArgs mevent)
    {
        base.OnMouseDown(mevent);
        if (mevent.Button == MouseButtons.Left)
        {
            _pressed = true;
            Invalidate();
        }
    }

    protected override void OnMouseUp(MouseEventArgs mevent)
    {
        base.OnMouseUp(mevent);
        _pressed = false;
        Invalidate();
    }

    protected override void OnEnabledChanged(EventArgs e)
    {
        base.OnEnabledChanged(e);
        if (!Enabled) _pressed = false;
        Invalidate();
    }

    protected override void OnPaint(PaintEventArgs e)
    {
        Color parentBg = Parent?.BackColor ?? Theme.Card;
        if (parentBg.A == 0) parentBg = Theme.Card;
        e.Graphics.Clear(parentBg);
        e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;

        Color fill = !Enabled ? DisabledColor : (_pressed ? PressedColor : (_hover ? HoverColor : NormalColor));
        RectangleF rect = new(0.5F, 0.5F, Math.Max(1, Width - 1F), Math.Max(1, Height - 1F));
        using (GraphicsPath path = Theme.RoundPath(rect, CornerRadius))
        using (SolidBrush brush = new(fill))
        {
            e.Graphics.FillPath(brush, path);
        }
        if (Enabled && _hover && HoverBorderColor.A > 0)
        {
            using GraphicsPath path = Theme.RoundPath(rect, CornerRadius);
            using Pen pen = new(HoverBorderColor, 1F);
            e.Graphics.DrawPath(pen, path);
        }
        Color fg = Enabled ? ForeColor : DisabledTextColor;
        TextRenderer.DrawText(e.Graphics, Text, Font, ClientRectangle, fg,
            TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter
            | TextFormatFlags.EndEllipsis | TextFormatFlags.NoPrefix);
    }
}

/// <summary>圆角输入框容器，内部 TextBox 无边框。</summary>
internal sealed class InputBox : CardPanel
{
    public TextBox Box { get; }

    public InputBox(bool multiline = false, bool password = false)
    {
        CornerRadius = 12;
        BorderWidth = 1;
        BorderColor = Theme.InputBorder;
        BackColor = Theme.InputBg;
        Padding = multiline ? new Padding(11, 9, 8, 8) : new Padding(11, 6, 10, 6);
        Margin = new Padding(0);

        Box = new TextBox
        {
            BorderStyle = BorderStyle.None,
            BackColor = Theme.InputBg,
            ForeColor = Theme.Text,
            Font = Theme.UiFont(9.5F),
            Multiline = multiline,
            ScrollBars = multiline ? ScrollBars.Vertical : ScrollBars.None,
            PasswordChar = password ? '●' : '\0',
            Dock = DockStyle.Fill
        };
        Controls.Add(Box);
        Box.Enter += (_, _) => SetFocusedBorder(true);
        Box.Leave += (_, _) => SetFocusedBorder(false);
    }

    private void SetFocusedBorder(bool focused)
    {
        BorderColor = focused ? Theme.Primary : Theme.InputBorder;
        Invalidate();
    }

    public static CardPanel ForNumeric(NumericUpDown num, int height = 36)
    {
        CardPanel host = new()
        {
            CornerRadius = 12,
            BorderWidth = 1,
            BorderColor = Theme.InputBorder,
            BackColor = Theme.InputBg,
            Padding = new Padding(6, Math.Max(3, (height - 24) / 2), 2, Math.Max(3, (height - 24) / 2)),
            Margin = new Padding(0),
            Height = height
        };
        num.BorderStyle = BorderStyle.None;
        num.BackColor = Theme.InputBg;
        num.ForeColor = Theme.Text;
        num.Font = Theme.UiFont(9.5F);
        num.Dock = DockStyle.Fill;
        num.TextAlign = HorizontalAlignment.Center;
        host.Controls.Add(num);
        num.Enter += (_, _) => { host.BorderColor = Theme.Primary; host.Invalidate(); };
        num.Leave += (_, _) => { host.BorderColor = Theme.InputBorder; host.Invalidate(); };
        return host;
    }
}

/// <summary>仿 Android 的圆角开关。</summary>
internal sealed class ToggleSwitch : Control
{
    private bool _checked;

    public bool Checked
    {
        get => _checked;
        set
        {
            if (_checked == value) return;
            _checked = value;
            Invalidate();
            CheckedChanged?.Invoke(this, EventArgs.Empty);
        }
    }

    public event EventHandler CheckedChanged;

    public ToggleSwitch()
    {
        SetStyle(ControlStyles.UserPaint
            | ControlStyles.AllPaintingInWmPaint
            | ControlStyles.OptimizedDoubleBuffer
            | ControlStyles.ResizeRedraw
            | ControlStyles.SupportsTransparentBackColor
            | ControlStyles.Selectable, true);
        Size = new Size(44, 24);
        Cursor = Cursors.Hand;
        BackColor = Color.Transparent;
        TabStop = true;
    }

    protected override void OnClick(EventArgs e)
    {
        base.OnClick(e);
        Checked = !Checked;
    }

    protected override void OnKeyDown(KeyEventArgs e)
    {
        base.OnKeyDown(e);
        if (e.KeyCode == Keys.Space || e.KeyCode == Keys.Enter)
        {
            Checked = !Checked;
            e.Handled = true;
        }
    }

    protected override void OnPaint(PaintEventArgs e)
    {
        Color parentBg = Parent?.BackColor ?? Theme.Card;
        e.Graphics.Clear(parentBg);
        e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
        RectangleF track = new(0.5F, (Height - 24F) / 2F + 0.5F, Width - 1F, 23F);
        using (GraphicsPath tp = Theme.RoundPath(track, 11.5F))
        using (SolidBrush tb = new(_checked ? Theme.Primary : Theme.SwitchOff))
        {
            e.Graphics.FillPath(tb, tp);
        }
        float thumb = 18F;
        float tx = _checked ? Width - thumb - 3F : 3F;
        float ty = (Height - thumb) / 2F;
        using SolidBrush sb = new(Color.White);
        e.Graphics.FillEllipse(sb, tx, ty, thumb, thumb);
    }
}

/// <summary>圆角进度条。</summary>
internal sealed class RoundedProgressBar : Control
{
    private int _value;
    public int Maximum { get; set; } = 100;

    public int Value
    {
        get => _value;
        set
        {
            int v = Math.Clamp(value, 0, Maximum);
            if (_value == v) return;
            _value = v;
            Invalidate();
        }
    }

    public RoundedProgressBar()
    {
        SetStyle(ControlStyles.UserPaint
            | ControlStyles.AllPaintingInWmPaint
            | ControlStyles.OptimizedDoubleBuffer
            | ControlStyles.ResizeRedraw, true);
        Height = 12;
        BackColor = Theme.Card;
    }

    protected override void OnPaint(PaintEventArgs e)
    {
        e.Graphics.Clear(BackColor);
        e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
        float h = Math.Min(8F, Height);
        float y = (Height - h) / 2F;
        RectangleF track = new(0, y, Math.Max(1, Width), h);
        using (GraphicsPath tp = Theme.RoundPath(track, h / 2F))
        using (SolidBrush tb = new(Theme.ProgressTrack))
        {
            e.Graphics.FillPath(tb, tp);
        }
        if (_value <= 0) return;
        float ratio = Maximum > 0 ? (float)_value / Maximum : 0F;
        float w = Math.Max(h, Math.Max(1, Width) * ratio);
        RectangleF bar = new(0, y, Math.Min(Width, w), h);
        using GraphicsPath bp = Theme.RoundPath(bar, h / 2F);
        using LinearGradientBrush lb = new(bar, Theme.Primary, Theme.PrimaryGradientEnd, LinearGradientMode.Horizontal);
        e.Graphics.FillPath(lb, bp);
    }
}

/// <summary>小号圆角标签（版本号 / 状态）。</summary>
internal sealed class TagBadge : Control
{
    public int CornerRadius { get; set; } = 11;

    public TagBadge(string text, Color bg, Color fg)
    {
        SetStyle(ControlStyles.UserPaint
            | ControlStyles.AllPaintingInWmPaint
            | ControlStyles.OptimizedDoubleBuffer
            | ControlStyles.ResizeRedraw, true);
        Text = text;
        BackColor = bg;
        ForeColor = fg;
        Font = Theme.UiFont(8F, FontStyle.Bold);
        Size sz = TextRenderer.MeasureText(text, Font);
        Size = new Size(sz.Width + 18, 24);
        Margin = new Padding(0);
    }

    protected override void OnPaint(PaintEventArgs e)
    {
        Color parentBg = Parent?.BackColor ?? Theme.Card;
        e.Graphics.Clear(parentBg);
        e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
        RectangleF rect = new(0.5F, 0.5F, Math.Max(1, Width - 1F), Math.Max(1, Height - 1F));
        using GraphicsPath path = Theme.RoundPath(rect, CornerRadius);
        using SolidBrush b = new(BackColor);
        e.Graphics.FillPath(b, path);
        TextRenderer.DrawText(e.Graphics, Text, Font, ClientRectangle, ForeColor,
            TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter | TextFormatFlags.NoPrefix);
    }
}

/// <summary>可动态改文字与颜色的圆角状态胶囊（更新状态 / 好友发送状态）。</summary>
internal sealed class PillLabel : Control
{
    public Color PillBack { get; set; } = Theme.PillBg;
    public Color PillFore { get; set; } = Theme.Sub;

    public PillLabel()
    {
        SetStyle(ControlStyles.UserPaint
            | ControlStyles.AllPaintingInWmPaint
            | ControlStyles.OptimizedDoubleBuffer
            | ControlStyles.ResizeRedraw, true);
        Font = Theme.UiFont(8F, FontStyle.Bold);
        Size = new Size(60, 24);
        Margin = new Padding(0);
    }

    public void SetPill(string text, Color back, Color fore)
    {
        PillBack = back;
        PillFore = fore;
        Text = text ?? "";
        Size sz = TextRenderer.MeasureText(Text, Font);
        Size = new Size(Math.Max(24, sz.Width + 18), 24);
        Invalidate();
    }

    protected override void OnPaint(PaintEventArgs e)
    {
        Color parentBg = Parent?.BackColor ?? Theme.Card;
        if (parentBg.A == 0) parentBg = Theme.Card;
        e.Graphics.Clear(parentBg);
        e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
        RectangleF rect = new(0.5F, 0.5F, Math.Max(1, Width - 1F), Math.Max(1, Height - 1F));
        using GraphicsPath path = Theme.RoundPath(rect, Height / 2F);
        using SolidBrush b = new(PillBack);
        e.Graphics.FillPath(b, path);
        TextRenderer.DrawText(e.Graphics, Text, Font, ClientRectangle, PillFore,
            TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter | TextFormatFlags.NoPrefix);
    }
}

/// <summary>矢量导航 / 品牌图标绘制。</summary>
internal static class NavIcons
{
    public static void Draw(Graphics g, int index, RectangleF r, Color color)
    {
        switch (index)
        {
            case 0:
                DrawFlame(g, r, color);
                break;
            case 1:
                DrawPeople(g, r, color);
                break;
            default:
                DrawGear(g, r, color);
                break;
        }
    }

    public static void DrawFlame(Graphics g, RectangleF r, Color color)
    {
        float cx = r.X + r.Width / 2F;
        float top = r.Y;
        float bottom = r.Y + r.Height;
        float w = r.Width;
        float h = r.Height;
        using GraphicsPath p = new();
        p.AddBezier(cx, top,
            cx + w * 0.10F, top + h * 0.22F,
            cx + w * 0.36F, top + h * 0.40F,
            cx + w * 0.36F, top + h * 0.66F);
        p.AddBezier(cx + w * 0.36F, top + h * 0.66F,
            cx + w * 0.36F, top + h * 0.86F,
            cx + w * 0.20F, bottom,
            cx, bottom);
        p.AddBezier(cx, bottom,
            cx - w * 0.20F, bottom,
            cx - w * 0.36F, top + h * 0.86F,
            cx - w * 0.36F, top + h * 0.66F);
        p.AddBezier(cx - w * 0.36F, top + h * 0.66F,
            cx - w * 0.36F, top + h * 0.40F,
            cx - w * 0.10F, top + h * 0.22F,
            cx, top);
        p.CloseFigure();
        using SolidBrush b = new(color);
        g.FillPath(b, p);
    }

    private static void DrawPeople(Graphics g, RectangleF r, Color color)
    {
        float w = r.Width;
        float h = r.Height;
        using (SolidBrush back = new(Color.FromArgb(140, color)))
        {
            g.FillEllipse(back, r.X + w * 0.54F, r.Y + h * 0.16F, w * 0.30F, h * 0.30F);
            g.FillEllipse(back, r.X + w * 0.44F, r.Y + h * 0.54F, w * 0.50F, h * 0.44F);
        }
        using SolidBrush front = new(color);
        g.FillEllipse(front, r.X + w * 0.16F, r.Y + h * 0.14F, w * 0.38F, h * 0.38F);
        g.FillEllipse(front, r.X + w * 0.04F, r.Y + h * 0.56F, w * 0.64F, h * 0.42F);
    }

    private static void DrawGear(Graphics g, RectangleF r, Color color)
    {
        float cx = r.X + r.Width / 2F;
        float cy = r.Y + r.Height / 2F;
        float rad = r.Width / 2F;
        using (Pen pen = new(color, Math.Max(1.5F, r.Width * 0.15F))
        {
            StartCap = LineCap.Round,
            EndCap = LineCap.Round
        })
        {
            for (int i = 0; i < 8; i++)
            {
                double ang = i * Math.PI / 4.0;
                float c = (float)Math.Cos(ang);
                float s = (float)Math.Sin(ang);
                g.DrawLine(pen,
                    cx + c * rad * 0.62F, cy + s * rad * 0.62F,
                    cx + c * rad * 0.90F, cy + s * rad * 0.90F);
            }
        }
        using GraphicsPath gp = new(FillMode.Alternate);
        float ro = rad * 0.60F;
        float ri = rad * 0.24F;
        gp.AddEllipse(cx - ro, cy - ro, ro * 2F, ro * 2F);
        gp.AddEllipse(cx - ri, cy - ri, ri * 2F, ri * 2F);
        using SolidBrush b = new(color);
        g.FillPath(b, gp);
    }
}

/// <summary>品牌胶囊（火苗图标 + 文字），用于首页顶栏。</summary>
internal sealed class BrandChip : Control
{
    public BrandChip()
    {
        SetStyle(ControlStyles.UserPaint
            | ControlStyles.AllPaintingInWmPaint
            | ControlStyles.OptimizedDoubleBuffer
            | ControlStyles.ResizeRedraw, true);
        Font = Theme.UiFont(9F, FontStyle.Bold);
        BackColor = Theme.Bg;
        Size = new Size(118, 32);
        Margin = new Padding(0);
    }

    protected override void OnPaint(PaintEventArgs e)
    {
        e.Graphics.Clear(BackColor);
        e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
        RectangleF rect = new(0.5F, 0.5F, Math.Max(1, Width - 1F), Math.Max(1, Height - 1F));
        using (GraphicsPath path = Theme.RoundPath(rect, Height / 2F))
        using (SolidBrush b = new(Theme.Card))
        {
            e.Graphics.FillPath(b, path);
        }
        using (GraphicsPath path = Theme.RoundPath(rect, Height / 2F))
        using (Pen pen = new(Theme.CardBorder, 1F))
        {
            e.Graphics.DrawPath(pen, path);
        }
        NavIcons.DrawFlame(e.Graphics, new RectangleF(11, 8, 16, 16), Theme.Primary);
        TextRenderer.DrawText(e.Graphics, "抖音网页版", Font,
            new Rectangle(31, 0, Width - 38, Height), Theme.Text,
            TextFormatFlags.Left | TextFormatFlags.VerticalCenter | TextFormatFlags.NoPrefix);
    }
}

/// <summary>绿色主状态卡（仿 SukiSU 大状态卡）：渐变背景 + 状态胶囊 + 大标题 + 说明 + 对勾圆环。</summary>
internal sealed class HeroCard : Control
{
    private string _pill = "自动任务 · 未开启";
    private string _title = "待开启";
    private string _sub = "";
    private bool _good = false;

    public HeroCard()
    {
        SetStyle(ControlStyles.UserPaint
            | ControlStyles.AllPaintingInWmPaint
            | ControlStyles.OptimizedDoubleBuffer
            | ControlStyles.ResizeRedraw, true);
        BackColor = Theme.Bg;
        Height = 172;
        Margin = new Padding(0);
    }

    public void SetState(string pill, string title, string sub, bool good)
    {
        _pill = pill ?? "";
        _title = title ?? "";
        _sub = sub ?? "";
        _good = good;
        Invalidate();
    }

    protected override void OnPaint(PaintEventArgs e)
    {
        Graphics g = e.Graphics;
        g.Clear(BackColor);
        g.SmoothingMode = SmoothingMode.AntiAlias;
        Rectangle rect = new(0, 0, Width, Height);
        using (GraphicsPath path = Theme.RoundPath(rect, 26F))
        using (LinearGradientBrush brush = new(rect,
            _good ? Theme.HeroStart : Theme.HeroBadStart,
            _good ? Theme.HeroEnd : Theme.HeroBadEnd, 45F))
        {
            g.FillPath(brush, path);
        }
        using (GraphicsPath path = Theme.RoundPath(new RectangleF(0.5F, 0.5F, Width - 1F, Height - 1F), 25.5F))
        using (Pen pen = new(_good ? Theme.HeroBorder : Color.FromArgb(60, 255, 255, 255), 1F))
        {
            g.DrawPath(pen, path);
        }

        // 状态胶囊
        using (Font pillFont = Theme.UiFont(8.6F, FontStyle.Bold))
        {
            Size pillText = TextRenderer.MeasureText(_pill, pillFont);
            RectangleF pillRect = new(20, 18, pillText.Width + 20, 24);
            using (GraphicsPath pp = Theme.RoundPath(pillRect, 10F))
            using (SolidBrush pb = new(Color.FromArgb(0x33, 255, 255, 255)))
            {
                g.FillPath(pb, pp);
            }
            TextRenderer.DrawText(g, _pill, pillFont,
                new Rectangle((int)pillRect.X, (int)pillRect.Y, (int)pillRect.Width, (int)pillRect.Height),
                Color.White, TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter | TextFormatFlags.NoPrefix);
        }

        // 右上角对勾圆环
        Color ringColor = _good ? Theme.HeroAccent : Color.FromArgb(150, 255, 255, 255);
        float rcx = Width - 62F;
        float rcy = 52F;
        float rr = 30F;
        using (SolidBrush ringBg = new(Color.FromArgb(0x22, 255, 255, 255)))
        {
            g.FillEllipse(ringBg, rcx - rr, rcy - rr, rr * 2F, rr * 2F);
        }
        using (Pen ringPen = new(ringColor, 5.5F))
        {
            g.DrawEllipse(ringPen, rcx - rr + 3F, rcy - rr + 3F, rr * 2F - 6F, rr * 2F - 6F);
        }
        using (Pen checkPen = new(ringColor, 5F) { StartCap = LineCap.Round, EndCap = LineCap.Round, LineJoin = LineJoin.Round })
        {
            g.DrawLines(checkPen, new[]
            {
                new PointF(rcx - 12F, rcy + 1F),
                new PointF(rcx - 3F, rcy + 10F),
                new PointF(rcx + 14F, rcy - 9F)
            });
        }

        // 大标题
        using (Font titleFont = Theme.UiFont(23F, FontStyle.Bold))
        {
            TextRenderer.DrawText(g, _title, titleFont,
                new Rectangle(20, 52, Math.Max(10, Width - 120), 48), Color.White,
                TextFormatFlags.Left | TextFormatFlags.VerticalCenter | TextFormatFlags.EndEllipsis | TextFormatFlags.NoPrefix);
        }

        // 说明文字
        using (Font subFont = Theme.UiFont(9.2F))
        {
            Color subColor = _good ? Theme.HeroSub : Color.FromArgb(225, 235, 232, 236);
            TextRenderer.DrawText(g, _sub, subFont,
                new Rectangle(20, 104, Math.Max(10, Width - 40), Math.Max(10, Height - 112)), subColor,
                TextFormatFlags.Left | TextFormatFlags.Top | TextFormatFlags.WordBreak | TextFormatFlags.NoPrefix);
        }
    }
}

/// <summary>好友页汇总小卡：高亮主色底（对应 SukiSU 的筛选胶囊「全部」）。</summary>
internal sealed class SummaryCard : Control
{
    private string _text = "";
    private bool _active;

    public string Caption
    {
        get => _text;
        set { _text = value ?? ""; Invalidate(); }
    }

    public bool Active
    {
        get => _active;
        set { _active = value; Invalidate(); }
    }

    public SummaryCard()
    {
        SetStyle(ControlStyles.UserPaint
            | ControlStyles.AllPaintingInWmPaint
            | ControlStyles.OptimizedDoubleBuffer
            | ControlStyles.ResizeRedraw, true);
        Font = Theme.UiFont(10F, FontStyle.Bold);
        BackColor = Theme.Bg;
        Height = 64;
        Margin = new Padding(0);
    }

    protected override void OnPaint(PaintEventArgs e)
    {
        e.Graphics.Clear(BackColor);
        e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
        RectangleF rect = new(0.5F, 0.5F, Math.Max(1, Width - 1F), Math.Max(1, Height - 1F));
        using (GraphicsPath path = Theme.RoundPath(rect, 18F))
        using (SolidBrush b = new(_active ? Theme.Primary : Theme.Card))
        {
            e.Graphics.FillPath(b, path);
        }
        if (!_active)
        {
            using GraphicsPath path = Theme.RoundPath(rect, 18F);
            using Pen pen = new(Theme.CardBorder, 1F);
            e.Graphics.DrawPath(pen, path);
        }
        TextRenderer.DrawText(e.Graphics, _text, Font, ClientRectangle,
            _active ? Theme.OnPrimary : Theme.Text,
            TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter | TextFormatFlags.NoPrefix);
    }
}

/// <summary>圆形头像：首字或火苗图标（好友列表 / 空态）。</summary>
internal sealed class AvatarView : Control
{
    private string _initial = "";
    private bool _flame;

    public string Initial
    {
        get => _initial;
        set { _initial = value ?? ""; Invalidate(); }
    }

    public bool Flame
    {
        get => _flame;
        set { _flame = value; Invalidate(); }
    }

    public AvatarView()
    {
        SetStyle(ControlStyles.UserPaint
            | ControlStyles.AllPaintingInWmPaint
            | ControlStyles.OptimizedDoubleBuffer
            | ControlStyles.ResizeRedraw, true);
        BackColor = Theme.PrimaryTint;
        ForeColor = Theme.Primary;
        Size = new Size(42, 42);
        Margin = new Padding(0);
    }

    protected override void OnPaint(PaintEventArgs e)
    {
        e.Graphics.Clear(Parent?.BackColor ?? Theme.Card);
        e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
        RectangleF rect = new(0, 0, Width, Height);
        using (SolidBrush b = new(BackColor))
        {
            e.Graphics.FillEllipse(b, rect);
        }
        if (_flame)
        {
            float size = Math.Min(Width, Height) * 0.5F;
            NavIcons.DrawFlame(e.Graphics,
                new RectangleF((Width - size) / 2F, (Height - size) / 2F, size, size), ForeColor);
            return;
        }
        using Font f = Theme.UiFont(Math.Max(9F, Height * 0.36F), FontStyle.Bold);
        TextRenderer.DrawText(e.Graphics, _initial, f, ClientRectangle, ForeColor,
            TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter | TextFormatFlags.NoPrefix);
    }
}

/// <summary>底部三页导航：圆角胶囊底条 + 选中胶囊高亮 + 设置页红点。</summary>
internal sealed class PillNav : Control
{
    private static readonly string[] Labels = { "续火花", "好友", "设置" };
    private int _selectedIndex = 0;
    private int _hoverIndex = -1;
    private bool _badgeVisible = false;

    public int SelectedIndex
    {
        get => _selectedIndex;
        set
        {
            int v = Math.Clamp(value, 0, Labels.Length - 1);
            if (_selectedIndex == v) return;
            _selectedIndex = v;
            Invalidate();
        }
    }

    public bool BadgeVisible
    {
        get => _badgeVisible;
        set
        {
            if (_badgeVisible == value) return;
            _badgeVisible = value;
            Invalidate();
        }
    }

    public event EventHandler SelectedIndexChanged;

    public PillNav()
    {
        SetStyle(ControlStyles.UserPaint
            | ControlStyles.AllPaintingInWmPaint
            | ControlStyles.OptimizedDoubleBuffer
            | ControlStyles.ResizeRedraw, true);
        BackColor = Theme.Bg;
        Height = 72;
        Cursor = Cursors.Hand;
    }

    private RectangleF BarRect => new(12, 6, Math.Max(10, Width - 24), Math.Max(10, Height - 16));

    private RectangleF ItemRect(int i)
    {
        RectangleF bar = BarRect;
        float itemW = (bar.Width - 8F) / Labels.Length;
        return new RectangleF(bar.X + 4F + i * itemW, bar.Y + 4F, itemW - 4F, bar.Height - 8F);
    }

    private int HitIndex(Point p)
    {
        for (int i = 0; i < Labels.Length; i++)
        {
            if (ItemRect(i).Contains(p)) return i;
        }
        return -1;
    }

    protected override void OnMouseMove(MouseEventArgs e)
    {
        base.OnMouseMove(e);
        int idx = HitIndex(e.Location);
        if (idx != _hoverIndex)
        {
            _hoverIndex = idx;
            Invalidate();
        }
    }

    protected override void OnMouseLeave(EventArgs e)
    {
        base.OnMouseLeave(e);
        if (_hoverIndex != -1)
        {
            _hoverIndex = -1;
            Invalidate();
        }
    }

    protected override void OnMouseDown(MouseEventArgs e)
    {
        base.OnMouseDown(e);
        if (e.Button != MouseButtons.Left) return;
        int idx = HitIndex(e.Location);
        if (idx < 0) return;
        if (idx == _selectedIndex) return;
        _selectedIndex = idx;
        Invalidate();
        SelectedIndexChanged?.Invoke(this, EventArgs.Empty);
    }

    protected override void OnPaint(PaintEventArgs e)
    {
        Graphics g = e.Graphics;
        g.Clear(BackColor);
        g.SmoothingMode = SmoothingMode.AntiAlias;

        RectangleF bar = BarRect;
        using (GraphicsPath barPath = Theme.RoundPath(bar, bar.Height / 2F))
        using (SolidBrush bb = new(Theme.NavBg))
        {
            g.FillPath(bb, barPath);
        }
        using (GraphicsPath barPath = Theme.RoundPath(new RectangleF(bar.X + 0.5F, bar.Y + 0.5F, bar.Width - 1F, bar.Height - 1F), bar.Height / 2F))
        using (Pen bp = new(Theme.NavBorder, 1F))
        {
            g.DrawPath(bp, barPath);
        }

        for (int i = 0; i < Labels.Length; i++)
        {
            RectangleF item = ItemRect(i);
            bool selected = i == _selectedIndex;
            if (selected || i == _hoverIndex)
            {
                using GraphicsPath ip = Theme.RoundPath(item, item.Height / 2F);
                using SolidBrush ib = new(selected ? Theme.PrimaryTint : Theme.NavHover);
                g.FillPath(ib, ip);
            }
            Color fg = selected ? Theme.Primary : Theme.NavUnselected;
            float iconSize = 21F;
            float iconX = item.X + (item.Width - iconSize) / 2F;
            float iconY = item.Y + 6F;
            NavIcons.Draw(g, i, new RectangleF(iconX, iconY, iconSize, iconSize), fg);
            using Font f = Theme.UiFont(8F, selected ? FontStyle.Bold : FontStyle.Regular);
            TextRenderer.DrawText(g, Labels[i], f,
                new Rectangle((int)item.X, (int)(item.Y + 30F), (int)item.Width, 18), fg,
                TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter | TextFormatFlags.NoPrefix);
            if (i == 2 && _badgeVisible)
            {
                using SolidBrush db = new(Color.FromArgb(0xFF, 0x5A, 0x5F));
                g.FillEllipse(db, iconX + iconSize - 4F, iconY - 2F, 8F, 8F);
            }
        }
    }
}
