using System.Drawing.Drawing2D;
using Microsoft.Win32;

namespace DyXuhuohua.Windows;

/// <summary>双主题调色板：跟随系统 / 浅色 / 深色，应用启动或切换主题时重建界面。</summary>
internal static class Theme
{
    public static string Mode { get; private set; } = "system";
    public static bool IsDark { get; private set; }

    public static Color Bg { get; private set; } = Color.FromArgb(245, 246, 248);
    public static Color Card { get; private set; } = Color.White;
    public static Color HeroFill { get; private set; } = Color.FromArgb(238, 245, 255);
    public static Color HeroBorder { get; private set; } = Color.FromArgb(220, 232, 255);
    public static Color HeroAccent { get; private set; } = Color.FromArgb(86, 124, 190);
    public static Color Text { get; private set; } = Color.FromArgb(17, 17, 17);
    public static Color Sub { get; private set; } = Color.FromArgb(122, 128, 138);
    public static Color Hint { get; private set; } = Color.FromArgb(156, 162, 172);
    public static Color Line { get; private set; } = Color.FromArgb(240, 241, 244);
    public static Color CardBorder { get; private set; } = Color.FromArgb(235, 238, 244);
    public static Color Splitter { get; private set; } = Color.FromArgb(234, 237, 242);
    public static Color InputBg { get; private set; } = Color.FromArgb(245, 247, 250);
    public static Color InputBorder { get; private set; } = Color.FromArgb(232, 236, 243);
    public static Color Primary { get; private set; } = Color.FromArgb(52, 130, 255);
    public static Color PrimaryHover { get; private set; } = Color.FromArgb(66, 140, 255);
    public static Color PrimaryPressed { get; private set; } = Color.FromArgb(43, 111, 224);
    public static Color PrimaryGradientEnd { get; private set; } = Color.FromArgb(107, 168, 255);
    public static Color PrimaryDisabled { get; private set; } = Color.FromArgb(190, 212, 250);
    public static Color PrimaryTint { get; private set; } = Color.FromArgb(234, 242, 255);
    public static Color PrimaryTintHover { get; private set; } = Color.FromArgb(220, 233, 255);
    public static Color PrimaryTintPressed { get; private set; } = Color.FromArgb(206, 224, 255);
    public static Color Green { get; private set; } = Color.FromArgb(29, 181, 108);
    public static Color Warn { get; private set; } = Color.FromArgb(217, 119, 6);
    public static Color Danger { get; private set; } = Color.FromArgb(217, 75, 75);
    public static Color DangerTint { get; private set; } = Color.FromArgb(255, 241, 240);
    public static Color DangerTintHover { get; private set; } = Color.FromArgb(255, 227, 225);
    public static Color DangerTintPressed { get; private set; } = Color.FromArgb(255, 214, 211);
    public static Color DangerDisabled { get; private set; } = Color.FromArgb(244, 245, 248);
    public static Color ControlDisabled { get; private set; } = Color.FromArgb(240, 242, 246);
    public static Color LogBg { get; private set; } = Color.FromArgb(247, 249, 252);
    public static Color LogText { get; private set; } = Color.FromArgb(75, 85, 99);
    public static Color SwitchOff { get; private set; } = Color.FromArgb(208, 213, 222);
    public static Color ProgressTrack { get; private set; } = Color.FromArgb(233, 237, 244);

    public static void Apply(string mode)
    {
        string normalized = string.Equals(mode, "dark", StringComparison.OrdinalIgnoreCase) ? "dark"
            : string.Equals(mode, "light", StringComparison.OrdinalIgnoreCase) ? "light" : "system";
        Mode = normalized;
        IsDark = normalized == "dark" || (normalized == "system" && IsSystemDark());
        if (IsDark) ApplyDark(); else ApplyLight();
    }

    public static string NormalizeMode(string mode)
    {
        return string.Equals(mode, "dark", StringComparison.OrdinalIgnoreCase) ? "dark"
            : string.Equals(mode, "light", StringComparison.OrdinalIgnoreCase) ? "light" : "system";
    }

    private static bool IsSystemDark()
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
        Bg = Color.FromArgb(245, 246, 248);
        Card = Color.White;
        HeroFill = Color.FromArgb(238, 245, 255);
        HeroBorder = Color.FromArgb(220, 232, 255);
        HeroAccent = Color.FromArgb(86, 124, 190);
        Text = Color.FromArgb(17, 17, 17);
        Sub = Color.FromArgb(122, 128, 138);
        Hint = Color.FromArgb(156, 162, 172);
        Line = Color.FromArgb(240, 241, 244);
        CardBorder = Color.FromArgb(235, 238, 244);
        Splitter = Color.FromArgb(234, 237, 242);
        InputBg = Color.FromArgb(245, 247, 250);
        InputBorder = Color.FromArgb(232, 236, 243);
        Primary = Color.FromArgb(52, 130, 255);
        PrimaryHover = Color.FromArgb(66, 140, 255);
        PrimaryPressed = Color.FromArgb(43, 111, 224);
        PrimaryGradientEnd = Color.FromArgb(107, 168, 255);
        PrimaryDisabled = Color.FromArgb(190, 212, 250);
        PrimaryTint = Color.FromArgb(234, 242, 255);
        PrimaryTintHover = Color.FromArgb(220, 233, 255);
        PrimaryTintPressed = Color.FromArgb(206, 224, 255);
        Green = Color.FromArgb(29, 181, 108);
        Warn = Color.FromArgb(217, 119, 6);
        Danger = Color.FromArgb(217, 75, 75);
        DangerTint = Color.FromArgb(255, 241, 240);
        DangerTintHover = Color.FromArgb(255, 227, 225);
        DangerTintPressed = Color.FromArgb(255, 214, 211);
        DangerDisabled = Color.FromArgb(244, 245, 248);
        ControlDisabled = Color.FromArgb(240, 242, 246);
        LogBg = Color.FromArgb(247, 249, 252);
        LogText = Color.FromArgb(75, 85, 99);
        SwitchOff = Color.FromArgb(208, 213, 222);
        ProgressTrack = Color.FromArgb(233, 237, 244);
    }

    private static void ApplyDark()
    {
        Bg = Color.FromArgb(15, 18, 24);
        Card = Color.FromArgb(26, 31, 40);
        HeroFill = Color.FromArgb(24, 36, 58);
        HeroBorder = Color.FromArgb(42, 58, 85);
        HeroAccent = Color.FromArgb(143, 184, 255);
        Text = Color.FromArgb(241, 244, 250);
        Sub = Color.FromArgb(154, 164, 180);
        Hint = Color.FromArgb(110, 119, 136);
        Line = Color.FromArgb(42, 49, 61);
        CardBorder = Color.FromArgb(42, 49, 61);
        Splitter = Color.FromArgb(34, 40, 52);
        InputBg = Color.FromArgb(35, 42, 54);
        InputBorder = Color.FromArgb(46, 54, 68);
        Primary = Color.FromArgb(108, 162, 255);
        PrimaryHover = Color.FromArgb(124, 176, 255);
        PrimaryPressed = Color.FromArgb(79, 134, 235);
        PrimaryGradientEnd = Color.FromArgb(90, 146, 245);
        PrimaryDisabled = Color.FromArgb(42, 61, 92);
        PrimaryTint = Color.FromArgb(30, 45, 71);
        PrimaryTintHover = Color.FromArgb(38, 58, 92);
        PrimaryTintPressed = Color.FromArgb(46, 69, 108);
        Green = Color.FromArgb(61, 214, 140);
        Warn = Color.FromArgb(240, 166, 58);
        Danger = Color.FromArgb(255, 133, 133);
        DangerTint = Color.FromArgb(58, 34, 37);
        DangerTintHover = Color.FromArgb(74, 42, 46);
        DangerTintPressed = Color.FromArgb(86, 50, 56);
        DangerDisabled = Color.FromArgb(35, 42, 54);
        ControlDisabled = Color.FromArgb(35, 42, 54);
        LogBg = Color.FromArgb(19, 24, 33);
        LogText = Color.FromArgb(197, 205, 218);
        SwitchOff = Color.FromArgb(68, 77, 92);
        ProgressTrack = Color.FromArgb(39, 46, 58);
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
        Label t = Label(title, 9.5F, Theme.Text, false, bg);
        t.Location = new Point(0, 1);
        p.Controls.Add(t);
        if (!string.IsNullOrEmpty(sub))
        {
            Label s = Label(sub, 8F, Theme.Sub, false, bg);
            s.Location = new Point(0, 22);
            p.Controls.Add(s);
        }
        return p;
    }

    public static TableLayoutPanel Header(string title, string hint, Color bg)
    {
        TableLayoutPanel t = Table(2, bg);
        t.RowStyles.Add(new RowStyle(SizeType.Absolute, 24F));
        t.ColumnStyles.Add(new ColumnStyle(SizeType.AutoSize));
        t.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100F));

        FlowLayoutPanel left = new()
        {
            Dock = DockStyle.Fill,
            FlowDirection = FlowDirection.LeftToRight,
            WrapContents = false,
            AutoSize = true,
            BackColor = bg,
            Margin = new Padding(0),
            Padding = new Padding(0)
        };
        Panel bar = new()
        {
            Size = new Size(4, 15),
            BackColor = Theme.Primary,
            Margin = new Padding(0, 4, 8, 0)
        };
        left.Controls.Add(bar);
        Label lbl = Label(title, 10.5F, Theme.Text, true, bg);
        lbl.Margin = new Padding(0, 1, 0, 0);
        left.Controls.Add(lbl);
        t.Controls.Add(left, 0, 0);

        if (!string.IsNullOrEmpty(hint))
        {
            Label h = new()
            {
                Text = hint,
                Dock = DockStyle.Fill,
                TextAlign = ContentAlignment.MiddleRight,
                Font = Theme.UiFont(8F),
                ForeColor = Theme.Hint,
                BackColor = bg,
                Margin = new Padding(6, 0, 0, 0),
                UseMnemonic = false
            };
            t.Controls.Add(h, 1, 0);
        }
        return t;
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
        switch (style)
        {
            case UiButtonStyle.Primary:
                b.NormalColor = Theme.Primary;
                b.HoverColor = Theme.PrimaryHover;
                b.PressedColor = Theme.PrimaryPressed;
                b.ForeColor = Color.White;
                b.DisabledColor = Theme.PrimaryDisabled;
                b.DisabledTextColor = Color.White;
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
        return b;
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
    private int _cornerRadius = 18;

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
        Padding = multiline ? new Padding(11, 9, 8, 8) : new Padding(11, 7, 10, 7);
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
            Padding = new Padding(8, Math.Max(4, (height - 24) / 2), 4, Math.Max(4, (height - 24) / 2)),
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
        Height = 14;
        BackColor = Theme.Card;
    }

    protected override void OnPaint(PaintEventArgs e)
    {
        e.Graphics.Clear(BackColor);
        e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
        float h = Math.Min(10F, Height);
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