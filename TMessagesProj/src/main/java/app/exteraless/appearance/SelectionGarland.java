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

/** Small lights along the top seam of the selection bar, outside the action icons. */
public final class SelectionGarland {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wire = new Path();
    private static final int[] COLORS = {0xffffae47, 0xffef686a, 0xffac8afa, 0xff54bbed, 0xff43c39b};

    public void draw(View bar, Canvas canvas, int top, float alpha) {
        if (alpha <= 0 || !BuiltInFeatures.expressiveSettings() || !BuiltInFeatures.garland()
                || bar.getWindowVisibility() != View.VISIBLE || !bar.isShown()) return;
        boolean animate = MaterialMotion.enabled() && bar.hasWindowFocus();
        render(canvas, bar.getWidth(), top, alpha, animate ? SystemClock.uptimeMillis() : 0);
        if (animate) bar.postInvalidateDelayed(48);
    }

    void render(Canvas canvas, int width, int top, float alpha, long time) {
        float density = AndroidUtilities.density;
        int spans = Math.max(2, Math.round(width / (108 * density)));
        float step = width / (float) spans;
        float y = top + density;
        boolean dark = Theme.isCurrentThemeDark();
        wire.rewind();
        wire.moveTo(0, y);
        for (int i = 0; i < spans; i++) wire.quadTo((i + .5f) * step, y + 8 * density, (i + 1) * step, y);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(.85f * density);
        paint.setColor(dark ? 0xffe4ded0 : 0xff463e40);
        paint.setAlpha(Math.round(115 * alpha));
        canvas.drawPath(wire, paint);
        paint.setStyle(Paint.Style.FILL);
        int count = spans * 4;
        float phase = (time % 6500L) / 1300f;
        for (int i = 0; i < count; i++) {
            float f = (i % 4 + .5f) / 4;
            float x = (i + .5f) * width / count;
            float cy = y + (16 * f * (1 - f) + 2.4f) * density;
            int index = (i + (int) phase) % COLORS.length;
            int color = ColorUtils.blendARGB(COLORS[index], COLORS[(index + 1) % COLORS.length], phase % 1f);
            paint.setColor(color);
            paint.setAlpha(Math.round((dark ? 64 : 40) * alpha));
            canvas.drawCircle(x, cy, 4.5f * density, paint);
            if (!dark) paint.setColor(ColorUtils.blendARGB(color, 0xff592a42, .18f));
            paint.setAlpha(Math.round(255 * alpha));
            canvas.drawOval(x - 2 * density, cy - 2.8f * density, x + 2 * density, cy + 2.8f * density, paint);
            paint.setColor(0xffffffff);
            paint.setAlpha(Math.round(195 * alpha));
            canvas.drawCircle(x - .55f * density, cy - .7f * density, .65f * density, paint);
        }
    }
}
