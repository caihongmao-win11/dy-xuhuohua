package com.rainbowcat.dyxuhuohua;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewTreeObserver;

/**
 * 原生 View 自研的液态玻璃底部导航栏（v1.7 起支持 3 个 Tab：续火花 / 好友 / 设置）：
 * 玻璃胶囊、背景模糊与圆角折射/色散（Android 13+ AGSL RuntimeShader，低版本磨砂降级）、
 * 液滴选中指示器滑动回弹、边缘高光、按压形变与手势拖拽切换。
 * 不依赖 Compose / Miuix 或任何第三方库。
 */
public class LiquidGlassNavView extends View {

    public interface OnTabClickListener {
        void onTabClick(int index);
    }

    private final int colorPrimary;
    private final int colorUnselected;
    private final boolean dark;
    private final int colorGlassTop;
    private final int colorGlassMid;
    private final int colorGlassBottom;
    private final int colorIndTop;
    private final int colorIndMid;
    private final int colorIndBottom;
    private final int colorFallbackBg;
    private static final int C_BADGE = 0xFFFF5A5F;
    /** v1.7：底部导航固定 3 个 Tab —— 续火花、好友、设置。 */
    private static final int TAB_COUNT = 3;
    private static final String[] TAB_LABELS = new String[]{"续火花", "好友", "设置"};

    private static final String AGSL_SRC =
            "uniform shader content;\n" +
            "uniform float2 size;\n" +
            "uniform float radius;\n" +
            "uniform float refraction;\n" +
            "uniform float dispersion;\n" +
            "uniform float darkMode;\n" +
            "float sdRoundBox(float2 p, float2 b, float r) {\n" +
            "    float2 q = abs(p) - b + r;\n" +
            "    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;\n" +
            "}\n" +
            "half4 main(float2 fragCoord) {\n" +
            "    float2 halfSize = size * 0.5;\n" +
            "    float2 p = fragCoord - halfSize;\n" +
            "    float2 b = max(halfSize - float2(radius), float2(1.0));\n" +
            "    float d = sdRoundBox(p, b, radius);\n" +
            "    float band = max(8.0, radius * 0.62);\n" +
            "    float edge = 1.0 - smoothstep(-band, 0.0, d);\n" +
            "    float2 n = normalize(p / max(halfSize, float2(1.0)) + float2(0.0001, 0.0001));\n" +
            "    float strength = edge * edge * refraction;\n" +
            "    float2 uv = fragCoord;\n" +
            "    float2 off = n * strength;\n" +
            "    float4 base = float4(content.eval(uv - off * 0.32));\n" +
            "    float rr = float(content.eval(uv - off * (0.32 + dispersion)).r);\n" +
            "    float bb = float(content.eval(uv - off * (0.32 - dispersion)).b);\n" +
            "    float3 col = float3(rr, base.g, bb);\n" +
            "    col = mix(col, mix(float3(1.0, 1.0, 1.0), float3(0.11, 0.11, 0.12), darkMode), 0.72);\n" +
            "    float light = 1.0 - fragCoord.y / max(size.y, 1.0);\n" +
            "    col += mix(float3(0.02, 0.035, 0.06), float3(0.0, 0.0, 0.0), darkMode) * light;\n" +
            "    col += float3(0.9, 0.97, 1.0) * edge * edge * mix(0.10, 0.15, darkMode);\n" +
            "    return half4(half3(col.r, col.g, col.b), half(base.a));\n" +
            "}\n";

    private static final float CAPTURE_SCALE = 3f;
    private static final float BLUR_RADIUS = 4.2f;

    private final float density;
    private final float scaledDensity;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF capsule = new RectF();
    private final Path capsulePath = new Path();
    private final RectF indicatorRect = new RectF();

    private final Drawable[] tabIcons = new Drawable[TAB_COUNT];

    private int selectedIndex = 0;
    private boolean badgeVisible = false;
    private boolean pendingIndicatorInit = true;
    private float pillW;
    private float pillH;

    private final Spring indLeft = new Spring();
    private final Spring indRight = new Spring();
    private final Spring pressSpring = new Spring();
    private float pressTarget = 0f;
    private boolean frameScheduled = false;
    private long lastFrameNanos = 0L;

    private View backdropSource;
    private Bitmap backdropBitmap;
    private Bitmap blurredBitmap;
    private boolean backdropDirty = true;
    private long lastCaptureTime = 0L;
    private int[] pixels;
    private View.OnLayoutChangeListener sourceLayoutListener;

    private Object runtimeShaderObj;
    private Paint runtimePaint;
    private boolean runtimeShaderFailed = false;

    private OnTabClickListener tabClickListener;
    private int downTab = -1;
    private float downX;
    private float downY;
    private boolean dragging = false;
    private final int touchSlop;

    private final ViewTreeObserver.OnScrollChangedListener scrollListener =
            new ViewTreeObserver.OnScrollChangedListener() {
                @Override public void onScrollChanged() {
                    refreshBackdrop();
                }
            };

    private final Choreographer.FrameCallback frameCallback = new Choreographer.FrameCallback() {
        @Override public void doFrame(long frameTimeNanos) {
            frameScheduled = false;
            if (lastFrameNanos == 0L) lastFrameNanos = frameTimeNanos;
            float dt = (frameTimeNanos - lastFrameNanos) / 1_000_000_000f;
            lastFrameNanos = frameTimeNanos;
            if (dt <= 0f) dt = 0.016f;
            if (dt > 0.032f) dt = 0.032f;
            boolean active = indLeft.step(dt) | indRight.step(dt) | pressSpring.step(dt);
            invalidate();
            if (active) scheduleFrame();
            else lastFrameNanos = 0L;
        }
    };

    public LiquidGlassNavView(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        scaledDensity = context.getResources().getDisplayMetrics().scaledDensity;
        UiTheme.Palette palette = UiTheme.palette(context);
        dark = UiTheme.isDark(context);
        colorPrimary = palette.primary;
        colorUnselected = palette.navUnselected;
        colorGlassTop = palette.glassTop;
        colorGlassMid = palette.glassMid;
        colorGlassBottom = palette.glassBottom;
        colorIndTop = palette.indTop;
        colorIndMid = palette.indMid;
        colorIndBottom = palette.indBottom;
        colorFallbackBg = palette.card;
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        setLayerType(LAYER_TYPE_HARDWARE, null);
        setFocusable(true);
        setClickable(true);
        setContentDescription("底部导航：续火花、好友、设置");
        int[] iconRes = new int[]{R.drawable.ic_home, R.drawable.ic_group, R.drawable.ic_settings};
        try {
            for (int i = 0; i < TAB_COUNT; i++) {
                tabIcons[i] = context.getResources().getDrawable(iconRes[i], context.getTheme()).mutate();
            }
        } catch (Throwable ignored) {}
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.DEFAULT);
        pressSpring.value = 0f;
        pressSpring.target = 0f;
    }

    private float dp(float v) {
        return v * density;
    }

    public void setTabClickListener(OnTabClickListener listener) {
        this.tabClickListener = listener;
    }

    public void setBadgeVisible(boolean visible) {
        if (badgeVisible != visible) {
            badgeVisible = visible;
            invalidate();
        }
    }

    public void setBackdropSource(View source) {
        if (backdropSource == source) return;
        if (backdropSource != null && sourceLayoutListener != null) {
            backdropSource.removeOnLayoutChangeListener(sourceLayoutListener);
        }
        backdropSource = source;
        if (source != null) {
            sourceLayoutListener = new View.OnLayoutChangeListener() {
                @Override public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                                     int oldLeft, int oldTop, int oldRight, int oldBottom) {
                    refreshBackdrop();
                }
            };
            source.addOnLayoutChangeListener(sourceLayoutListener);
        }
        refreshBackdrop();
    }

    public void refreshBackdrop() {
        backdropDirty = true;
        if (isAttachedToWindow()) postInvalidateOnAnimation();
        else invalidate();
    }

    public void setSelectedIndex(int index, boolean animate) {
        if (index < 0 || index >= TAB_COUNT) return;
        selectedIndex = index;
        if (getWidth() <= 0 || capsule.width() <= 0f) {
            pendingIndicatorInit = true;
            invalidate();
            return;
        }
        float center = slotCenter(index);
        float half = pillW * 0.5f;
        float targetL = center - half;
        float targetR = center + half;
        if (!animate) {
            indLeft.value = targetL;
            indLeft.velocity = 0f;
            indLeft.target = targetL;
            indLeft.active = false;
            indRight.value = targetR;
            indRight.velocity = 0f;
            indRight.target = targetR;
            indRight.active = false;
            pendingIndicatorInit = false;
        } else {
            if (pendingIndicatorInit) {
                indLeft.value = targetL;
                indRight.value = targetR;
                pendingIndicatorInit = false;
            }
            indLeft.setTarget(targetL);
            indRight.setTarget(targetR);
            scheduleFrame();
        }
        invalidate();
    }

    private float slotCenter(int index) {
        return capsule.left + capsule.width() * ((index + 0.5f) / TAB_COUNT);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        int h = MeasureSpec.getSize(heightMeasureSpec);
        int minH = (int) dp(76);
        if (h < minH) h = minH;
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float mx = dp(14);
        float top = dp(6);
        float bottom = h - dp(10);
        capsule.set(mx, top, w - mx, bottom);
        float r = Math.min(capsule.height() * 0.5f, dp(30));
        capsulePath.reset();
        capsulePath.addRoundRect(capsule, r, r, Path.Direction.CW);
        pillW = capsule.width() / TAB_COUNT - dp(10);
        pillH = capsule.height() - dp(12);
        float center = slotCenter(selectedIndex);
        float targetL = center - pillW * 0.5f;
        float targetR = center + pillW * 0.5f;
        indLeft.value = indLeft.target = targetL;
        indRight.value = indRight.target = targetR;
        indLeft.velocity = indRight.velocity = 0f;
        indLeft.active = indRight.active = false;
        pendingIndicatorInit = false;
        backdropDirty = true;
        releaseBitmaps();
    }

    private void releaseBitmaps() {
        if (backdropBitmap != null) {
            try { backdropBitmap.recycle(); } catch (Throwable ignored) {}
            backdropBitmap = null;
        }
        if (blurredBitmap != null) {
            try { blurredBitmap.recycle(); } catch (Throwable ignored) {}
            blurredBitmap = null;
        }
        pixels = null;
        runtimeShaderObj = null;
        runtimePaint = null;
        runtimeShaderFailed = false;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (backdropSource != null) {
            try { backdropSource.getViewTreeObserver().addOnScrollChangedListener(scrollListener); }
            catch (Throwable ignored) {}
        }
        refreshBackdrop();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        try { Choreographer.getInstance().removeFrameCallback(frameCallback); } catch (Throwable ignored) {}
        frameScheduled = false;
        lastFrameNanos = 0L;
        if (backdropSource != null) {
            try { backdropSource.getViewTreeObserver().removeOnScrollChangedListener(scrollListener); }
            catch (Throwable ignored) {}
        }
        releaseBitmaps();
    }

    private void scheduleFrame() {
        if (frameScheduled || !isAttachedToWindow()) return;
        frameScheduled = true;
        try { Choreographer.getInstance().postFrameCallback(frameCallback); }
        catch (Throwable t) { frameScheduled = false; }
    }

    private int nearestTab(float x) {
        if (capsule.width() <= 0f) return 0;
        float slot = capsule.width() / TAB_COUNT;
        int idx = (int) Math.floor((x - capsule.left) / slot);
        if (idx < 0) idx = 0;
        if (idx >= TAB_COUNT) idx = TAB_COUNT - 1;
        return idx;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (!capsule.contains(x, y)) return false;
                downTab = nearestTab(x);
                downX = x;
                downY = y;
                dragging = false;
                pressTarget = 1f;
                pressSpring.setTarget(pressTarget);
                scheduleFrame();
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = x - downX;
                float dy = y - downY;
                if (!dragging && Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy)) {
                    dragging = true;
                }
                if (dragging) {
                    float half = pillW * 0.5f;
                    float minC = capsule.left + half + dp(2);
                    float maxC = capsule.right - half - dp(2);
                    float c = Math.max(minC, Math.min(maxC, x));
                    indLeft.value = c - half;
                    indRight.value = c + half;
                    indLeft.velocity = 0f;
                    indRight.velocity = 0f;
                    indLeft.active = false;
                    indRight.active = false;
                    invalidate();
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                pressTarget = 0f;
                pressSpring.setTarget(0f);
                boolean cancel = event.getActionMasked() == MotionEvent.ACTION_CANCEL;
                int chosen = cancel ? selectedIndex : (dragging ? nearestTab(x) : (downTab >= 0 ? downTab : nearestTab(x)));
                boolean changed = chosen != selectedIndex;
                if (changed) selectedIndex = chosen;
                if (getWidth() > 0 && capsule.width() > 0f) {
                    float center = slotCenter(selectedIndex);
                    float half = pillW * 0.5f;
                    indLeft.setTarget(center - half);
                    indRight.setTarget(center + half);
                }
                dragging = false;
                downTab = -1;
                scheduleFrame();
                if (changed && tabClickListener != null) tabClickListener.onTabClick(selectedIndex);
                if (!cancel) performClick();
                invalidate();
                return true;
            }
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (capsule.width() <= 0f || capsule.height() <= 0f) return;
        captureBackdropIfNeeded();
        drawShadow(canvas);

        boolean agslDrawn = false;
        if (Build.VERSION.SDK_INT >= 33 && !runtimeShaderFailed && blurredBitmap != null) {
            agslDrawn = tryDrawRuntimeShader(canvas);
        }
        if (!agslDrawn) drawFallbackGlass(canvas);
        drawGlassHighlights(canvas);
        drawIndicator(canvas);
        drawTabs(canvas);
    }

    private void drawShadow(Canvas canvas) {
        float r = Math.min(capsule.height() * 0.5f, dp(30));
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColor(0x12000000);
        canvas.drawRoundRect(capsule.left + dp(1), capsule.top + dp(7),
                capsule.right + dp(1), capsule.bottom + dp(8), r, r, paint);
        paint.setColor(0x1A000000);
        canvas.drawRoundRect(capsule.left, capsule.top + dp(4),
                capsule.right, capsule.bottom + dp(5), r, r, paint);
    }

    private boolean tryDrawRuntimeShader(Canvas canvas) {
        try {
            if (runtimeShaderObj == null) {
                runtimeShaderObj = new android.graphics.RuntimeShader(AGSL_SRC);
                runtimePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            }
            android.graphics.RuntimeShader rs = (android.graphics.RuntimeShader) runtimeShaderObj;
            BitmapShader input = new BitmapShader(blurredBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            Matrix m = new Matrix();
            m.setScale(getWidth() / (float) blurredBitmap.getWidth(),
                    getHeight() / (float) blurredBitmap.getHeight());
            m.postTranslate(-capsule.left, -capsule.top);
            input.setLocalMatrix(m);
            rs.setInputShader("content", input);
            float w = capsule.width();
            float h = capsule.height();
            rs.setFloatUniform("size", w, h);
            rs.setFloatUniform("radius", Math.min(w, h) * 0.5f);
            rs.setFloatUniform("refraction", dp(10) * (1f + pressSpring.value * 0.18f));
            rs.setFloatUniform("dispersion", 0.12f);
            rs.setFloatUniform("darkMode", dark ? 1f : 0f);
            runtimePaint.setShader(rs);
            canvas.save();
            canvas.translate(capsule.left, capsule.top);
            Path local = new Path();
            float rad = Math.min(h * 0.5f, dp(30));
            local.addRoundRect(new RectF(0, 0, w, h), rad, rad, Path.Direction.CW);
            canvas.clipPath(local);
            canvas.drawRect(0, 0, w, h, runtimePaint);
            canvas.restore();
            return true;
        } catch (Throwable t) {
            runtimeShaderFailed = true;
            runtimeShaderObj = null;
            runtimePaint = null;
            return false;
        }
    }

    private void drawFallbackGlass(Canvas canvas) {
        canvas.save();
        canvas.clipPath(capsulePath);
        if (blurredBitmap != null) {
            canvas.drawBitmap(blurredBitmap, null,
                    new RectF(0, 0, getWidth(), getHeight()), bitmapPaint);
        } else {
            canvas.drawColor(colorFallbackBg);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0, capsule.top, 0, capsule.bottom,
                new int[]{colorGlassTop, colorGlassMid, colorGlassBottom},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(capsule, paint);
        paint.setShader(null);
        canvas.restore();
    }

    private void drawGlassHighlights(Canvas canvas) {
        float r = Math.min(capsule.height() * 0.5f, dp(30));
        canvas.save();
        canvas.clipPath(capsulePath);
        // 顶部高光与底部内阴影
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0, capsule.top, 0, capsule.bottom,
                new int[]{0x66FFFFFF, 0x14FFFFFF, 0x00FFFFFF, 0x16000000},
                new float[]{0f, 0.40f, 0.72f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(capsule, paint);
        paint.setShader(null);
        // 边缘折射高光
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.2f));
        paint.setShader(new LinearGradient(capsule.left, capsule.top, capsule.right, capsule.bottom,
                new int[]{0xF2FFFFFF, 0x55FFFFFF, 0x66FFFFFF, 0xCCFFFFFF, 0xB3FFFFFF},
                new float[]{0f, 0.28f, 0.60f, 0.86f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(capsule, r, r, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        canvas.restore();
    }

    private void drawIndicator(Canvas canvas) {
        if (pillW <= 0f || pillH <= 0f) return;
        float press = Math.max(0f, Math.min(1.2f, pressSpring.value));
        float top = capsule.centerY() - pillH * 0.5f;
        float bottom = capsule.centerY() + pillH * 0.5f;
        float expand = dp(3.2f) * press;
        float inset = dp(3.0f) * press;
        float left = indLeft.value - expand;
        float right = indRight.value + expand;
        float cw = capsule.width();
        float leftBound = capsule.left + dp(4);
        float rightBound = capsule.right - dp(4);
        if (left < leftBound) left = leftBound;
        if (right > rightBound) right = rightBound;
        if (right < left + dp(20)) right = left + dp(20);
        indicatorRect.set(left, top + inset, right, bottom - inset);
        float r = indicatorRect.height() * 0.5f;

        // 柔和主色光晕
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColor((int) (0x20 + 0x18 * press) * 0x1000000 + (colorPrimary & 0xFFFFFF));
        canvas.drawRoundRect(indicatorRect.left - dp(1.5f), indicatorRect.top - dp(1.5f),
                indicatorRect.right + dp(1.5f), indicatorRect.bottom + dp(1.5f), r + dp(1.5f), r + dp(1.5f), paint);

        // 液滴胶囊主体
        paint.setShader(new LinearGradient(0, indicatorRect.top, 0, indicatorRect.bottom,
                new int[]{colorIndTop, colorIndMid, colorIndBottom},
                new float[]{0f, 0.58f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(indicatorRect, r, r, paint);
        paint.setShader(null);

        // 顶部液面高光
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1f));
        paint.setShader(new LinearGradient(0, indicatorRect.top, 0, indicatorRect.bottom,
                new int[]{0xFFFFFFFF, 0x66FFFFFF, 0x22FFFFFF},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(indicatorRect.left + dp(0.5f), indicatorRect.top + dp(0.5f),
                indicatorRect.right - dp(0.5f), indicatorRect.bottom - dp(0.5f), r, r, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
    }

    private void drawTabs(Canvas canvas) {
        for (int i = 0; i < TAB_COUNT; i++) {
            boolean selected = i == selectedIndex;
            int color = selected ? colorPrimary : colorUnselected;
            float cx = slotCenter(i);
            float iconCy = capsule.centerY() - dp(8);
            float iconSize = dp(21);
            Drawable icon = tabIcons[i];
            if (icon != null) {
                int b = (int) (iconSize * 0.5f);
                icon.setBounds((int) cx - b, (int) iconCy - b, (int) cx + b, (int) iconCy + b);
                icon.setColorFilter(color, PorterDuff.Mode.SRC_IN);
                icon.draw(canvas);
            }
            if (i == TAB_COUNT - 1 && badgeVisible) {
                paint.setStyle(Paint.Style.FILL);
                paint.setShader(null);
                paint.setColor(C_BADGE);
                canvas.drawCircle(cx + dp(10), iconCy - dp(8), dp(3.6f), paint);
                paint.setColor(0xFFFFFFFF);
                canvas.drawCircle(cx + dp(10), iconCy - dp(8), dp(1.4f), paint);
            }
            textPaint.setTextSize(11f * scaledDensity);
            textPaint.setColor(color);
            textPaint.setTypeface(selected ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            String label = TAB_LABELS[i];
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float baseline = capsule.centerY() + dp(11) - (fm.ascent + fm.descent) * 0.5f;
            canvas.drawText(label, cx, baseline, textPaint);
        }
    }

    private void captureBackdropIfNeeded() {
        long now = System.currentTimeMillis();
        if (!backdropDirty && blurredBitmap != null) return;
        if (blurredBitmap != null && now - lastCaptureTime < 40L) return;
        lastCaptureTime = now;
        backdropDirty = false;
        captureBackdrop();
    }

    private void captureBackdrop() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        int bw = Math.max(1, Math.round(w / CAPTURE_SCALE));
        int bh = Math.max(1, Math.round(h / CAPTURE_SCALE));
        if (backdropBitmap == null || backdropBitmap.isRecycled()
                || backdropBitmap.getWidth() != bw || backdropBitmap.getHeight() != bh) {
            backdropBitmap = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            blurredBitmap = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            pixels = new int[bw * bh];
            runtimeShaderObj = null;
            runtimePaint = null;
            runtimeShaderFailed = false;
        }
        if (backdropBitmap == null || blurredBitmap == null || pixels == null) return;
        try {
            Canvas c = new Canvas(backdropBitmap);
            c.drawColor(UiTheme.palette(getContext()).bg);
            if (backdropSource != null && backdropSource.getWidth() > 0 && backdropSource.getHeight() > 0) {
                int[] navLoc = new int[2];
                int[] srcLoc = new int[2];
                getLocationInWindow(navLoc);
                backdropSource.getLocationInWindow(srcLoc);
                c.save();
                c.clipRect(0, 0, bw, bh);
                c.scale(bw / (float) w, bh / (float) h);
                c.translate(srcLoc[0] - navLoc[0], srcLoc[1] - navLoc[1]);
                backdropSource.draw(c);
                c.restore();
            }
            backdropBitmap.getPixels(pixels, 0, bw, 0, 0, bw, bh);
            boxBlur(pixels, bw, bh, Math.max(2, Math.round(BLUR_RADIUS)));
            blurredBitmap.setPixels(pixels, 0, bw, 0, 0, bw, bh);
        } catch (Throwable t) {
            try { blurredBitmap.eraseColor(colorFallbackBg); } catch (Throwable ignored) {}
        }
    }

    /** 可分离盒式模糊：当前画布已降采样到 1/3，小尺寸下开销很低。 */
    private static void boxBlur(int[] pix, int w, int h, int radius) {
        if (w <= 1 || h <= 1 || radius <= 0) return;
        int[] tmp = new int[pix.length];
        int win = radius * 2 + 1;
        // 横向
        for (int y = 0; y < h; y++) {
            int a = 0, r = 0, g = 0, b = 0;
            int row = y * w;
            for (int i = -radius; i <= radius; i++) {
                int idx = row + Math.max(0, Math.min(w - 1, i));
                int p = pix[idx];
                a += (p >>> 24) & 0xFF; r += (p >> 16) & 0xFF;
                g += (p >> 8) & 0xFF; b += p & 0xFF;
            }
            for (int x = 0; x < w; x++) {
                tmp[row + x] = ((a / win) << 24) | ((r / win) << 16) | ((g / win) << 8) | (b / win);
                int out = pix[row + Math.max(0, Math.min(w - 1, x - radius))];
                int in = pix[row + Math.max(0, Math.min(w - 1, x + radius + 1))];
                a += ((in >>> 24) & 0xFF) - ((out >>> 24) & 0xFF);
                r += ((in >> 16) & 0xFF) - ((out >> 16) & 0xFF);
                g += ((in >> 8) & 0xFF) - ((out >> 8) & 0xFF);
                b += (in & 0xFF) - (out & 0xFF);
            }
        }
        // 纵向
        for (int x = 0; x < w; x++) {
            int a = 0, r = 0, g = 0, b = 0;
            for (int i = -radius; i <= radius; i++) {
                int yy = Math.max(0, Math.min(h - 1, i));
                int p = tmp[yy * w + x];
                a += (p >>> 24) & 0xFF; r += (p >> 16) & 0xFF;
                g += (p >> 8) & 0xFF; b += p & 0xFF;
            }
            for (int y = 0; y < h; y++) {
                pix[y * w + x] = ((a / win) << 24) | ((r / win) << 16) | ((g / win) << 8) | (b / win);
                int out = tmp[Math.max(0, Math.min(h - 1, y - radius)) * w + x];
                int in = tmp[Math.max(0, Math.min(h - 1, y + radius + 1)) * w + x];
                a += ((in >>> 24) & 0xFF) - ((out >>> 24) & 0xFF);
                r += ((in >> 16) & 0xFF) - ((out >> 16) & 0xFF);
                g += ((in >> 8) & 0xFF) - ((out >> 8) & 0xFF);
                b += (in & 0xFF) - (out & 0xFF);
            }
        }
    }

    /** 轻量欠阻尼弹簧，用于液滴指示器回弹与按压形变。 */
    private static class Spring {
        float value;
        float target;
        float velocity;
        boolean active;

        void setTarget(float t) {
            target = t;
            active = true;
        }

        boolean step(float dt) {
            if (!active) return false;
            final float stiffness = 360f;
            final float damping = 26f;
            float a = stiffness * (target - value) - damping * velocity;
            velocity += a * dt;
            value += velocity * dt;
            if (Math.abs(target - value) < 0.05f && Math.abs(velocity) < 0.5f) {
                value = target;
                velocity = 0f;
                active = false;
                return false;
            }
            return true;
        }
    }
}