package io.github.kyan201314_blip.phantomglass;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/**
 * 自绘开关：圆角胶囊 + 滑动圆点，带颜色过渡动画。
 * 不依赖系统 Switch 的主题，保证在任何 Android 版本上外观一致。
 */
public class GlassSwitch extends View {

    public interface OnChange { void onChange(boolean checked); }

    private static final int TRACK_OFF = 0x33FFFFFF;
    private static final int TRACK_ON  = 0xFF7FB6FF;
    private static final int THUMB_OFF = 0xFF9AA8BC;
    private static final int THUMB_ON  = 0xFFFFFFFF;

    private boolean checked;
    private float progress;      // 0 = off, 1 = on
    private OnChange listener;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private final float density;

    public GlassSwitch(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
        shadowPaint.setColor(0x33000000);
        shadowPaint.setMaskFilter(new android.graphics.BlurMaskFilter(
                3f * density, android.graphics.BlurMaskFilter.Blur.NORMAL));
        setClickable(true);
        setFocusable(true);
    }

    public void setChecked(boolean v) {
        if (checked == v) return;
        checked = v;
        animateTo(v ? 1f : 0f);
    }

    public boolean isChecked() {
        return checked;
    }

    public void setOnChange(OnChange l) {
        listener = l;
    }

    private void animateTo(float target) {
        animate().cancel();
        animate().setDuration(180).setUpdateListener(a ->
                progress = progress + (target - progress) * 0.4f).start();
        progress = target;
        invalidate();
    }

    @Override
    public boolean performClick() {
        checked = !checked;
        animateTo(checked ? 1f : 0f);
        if (listener != null) listener.onChange(checked);
        return super.performClick();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = (int) (52 * density);
        int h = (int) (32 * density);
        setMeasuredDimension(
                resolveSize(w, widthSpec),
                resolveSize(h, heightSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float pad = 3 * density;

        // 轨道
        rect.set(0, 0, w, h);
        float radius = h / 2f;
        trackPaint.setColor(blend(TRACK_OFF, TRACK_ON, progress));
        canvas.drawRoundRect(rect, radius, radius, trackPaint);

        // 滑块
        float thumbR = radius - pad;
        float cx = radius + (w - 2 * radius) * progress;
        float cy = h / 2f;

        canvas.drawCircle(cx, cy, thumbR + 1 * density, shadowPaint);
        thumbPaint.setColor(blend(THUMB_OFF, THUMB_ON, progress));
        canvas.drawCircle(cx, cy, thumbR, thumbPaint);
    }

    private int blend(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int ar = Color.red(a), ag = Color.green(a), ab = Color.blue(a), aa = Color.alpha(a);
        int br = Color.red(b), bg = Color.green(b), bb = Color.blue(b), ba = Color.alpha(b);
        return Color.argb(
                (int) (aa + (ba - aa) * t),
                (int) (ar + (br - ar) * t),
                (int) (ag + (bg - ag) * t),
                (int) (ab + (bb - ab) * t));
    }
}
