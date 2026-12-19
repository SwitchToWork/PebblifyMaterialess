package app.exteraless.appearance;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.View;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;

import app.exteraless.features.BuiltInFeatures;

/** Title lights and the separate strand under selection headers. */
public final class SelectionGarland {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wire = new Path();
    private static final int[] COLORS = {0xffffae47, 0xffef686a, 0xffac8afa, 0xff54bbed, 0xff43c39b};

    public void drawTitle(View title, Canvas canvas, float left, float right, float baseline, float ascent, boolean front) {
        if (right <= left || title.getWindowVisibility() != View.VISIBLE || !title.isShown()) return;
        boolean animate = title.hasWindowFocus() && MaterialMotion.enabled();
        renderTitle(canvas, left, right, baseline, ascent, front, animate ? SystemClock.uptimeMillis() : 0);
        if (front && animate) title.postInvalidateDelayed(50);
    }

    void renderTitle(Canvas canvas, float left, float right, float baseline, float ascent, boolean front, long time) {
        float d = AndroidUtilities.density;
        float half = Math.max(5f * d, -ascent * .39f);
        float center = baseline - half;
        float amplitude = half + 2f * d;
        int turns = Math.max(2, Math.round((right - left) / (43 * d)));
        float step = (right - left - 6 * d) / (turns * 2);
        boolean dark = Theme.isCurrentThemeDark();
        float phase = (time % 4500L) / 900f;
        wire.rewind();
        for (int i = front ? 1 : 0; i < turns * 2; i += 2) {
            float x = left + 3 * d + i * step;
            float h = front ? amplitude : -amplitude;
            wire.moveTo(x, center - h);
            wire.cubicTo(x + step * .53f, center - h, x + step * .47f, center + h, x + step, center + h);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(d);
        paint.setColor(dark ? 0x9fe4ded0 : 0x99463e40);
        canvas.drawPath(wire, paint);
        paint.setStyle(Paint.Style.FILL);
        for (int i = front ? 1 : 0; i <= turns * 2; i += 2) {
            float x = left + 3 * d + i * step;
            float y = center + (front ? -1 : 1) * (amplitude + d);
            int index = (i + (int) phase) % COLORS.length;
            paint.setColor(ColorUtils.blendARGB(COLORS[index], COLORS[(index + 1) % COLORS.length], phase % 1f));
            paint.setAlpha(dark ? 70 : 48);
            canvas.drawCircle(x, y, 4.5f * d, paint);
            paint.setAlpha(255);
            canvas.drawCircle(x, y, 2.15f * d, paint);
            paint.setColor(0xceffffff);
            canvas.drawCircle(x - .55f * d, y - .65f * d, .65f * d, paint);
        }
    }

    public void draw(View bar, Canvas canvas, int top, float alpha) {
        if (alpha <= 0 || top >= bar.getHeight() || bar.getWidth() <= 0 || !BuiltInFeatures.garland()
                || bar.getWindowVisibility() != View.VISIBLE || !bar.isShown()) return;
        boolean animate = MaterialMotion.enabled() && bar.hasWindowFocus();
        render(canvas, bar.getWidth(), top, alpha, animate ? SystemClock.uptimeMillis() : 0);
        if (animate) bar.postInvalidateDelayed(50);
    }

    void render(Canvas canvas, int width, int top, float alpha, long time) {
        float density = AndroidUtilities.density;
        int spans = Math.max(2, Math.round(width / (92 * density)));
        float step = width / (float) spans;
        float y = top + 1.5f * density;
        boolean dark = Theme.isCurrentThemeDark();
        wire.rewind();
        wire.moveTo(0, y);
        for (int i = 0; i < spans; i++) wire.quadTo((i + .5f) * step, y + 8 * density, (i + 1) * step, y);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.1f * density);
        paint.setColor(dark ? 0xffe4ded0 : 0xff463e40);
        paint.setAlpha(Math.round(115 * alpha));
        canvas.drawPath(wire, paint);
        paint.setStyle(Paint.Style.FILL);
        int count = spans * 4;
        float phase = (time % 6500L) / 1300f;
        for (int i = 0; i < count; i++) {
            float f = (i % 4 + .5f) / 4;
            float x = (i + .5f) * width / count;
            float cy = y + (16 * f * (1 - f) + 3f) * density;
            int index = (i + (int) phase) % COLORS.length;
            int color = ColorUtils.blendARGB(COLORS[index], COLORS[(index + 1) % COLORS.length], phase % 1f);
            paint.setColor(color);
            paint.setAlpha(Math.round((dark ? 64 : 40) * alpha));
            canvas.drawCircle(x, cy, 5.8f * density, paint);
            if (!dark) paint.setColor(ColorUtils.blendARGB(color, 0xff592a42, .18f));
            paint.setAlpha(Math.round(255 * alpha));
            canvas.drawOval(x - 2.6f * density, cy - 3.4f * density, x + 2.6f * density, cy + 3.4f * density, paint);
            paint.setColor(0xffffffff);
            paint.setAlpha(Math.round(195 * alpha));
            canvas.drawCircle(x - .55f * density, cy - .7f * density, .65f * density, paint);
        }
    }
}
