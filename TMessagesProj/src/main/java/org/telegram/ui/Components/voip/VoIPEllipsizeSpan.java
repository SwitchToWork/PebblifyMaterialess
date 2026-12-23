package org.telegram.ui.Components.voip;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.text.style.ReplacementSpan;
import android.view.View;

import org.telegram.ui.Components.CubicBezierInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class VoIPEllipsizeSpan extends ReplacementSpan {

    private final CubicBezierInterpolator interpolator = new CubicBezierInterpolator(0.33, 0.00, 0.67, 1.00);

    private final View[] parents;
    private final android.graphics.Path wave = MaterialCallStyle.enabled() ? new android.graphics.Path() : null;
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);

    public VoIPEllipsizeSpan(View... parents) {
        this.parents = parents;
    }

    @Override
    public int getSize(@NonNull Paint paint, CharSequence text, int start, int end, @Nullable Paint.FontMetricsInt fm) {
        return dp(wave == null ? 20 : 66);
    }

    @Override
    public void draw(@NonNull Canvas canvas, CharSequence text, int start, int end, float x, int top, int y, int bottom, @NonNull Paint paint) {
        if (wave != null) {
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(dp(4));
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setColor(paint.getColor());
            float center = y + (paint.ascent() + paint.descent()) / 2;
            wave.rewind();
            boolean animate = app.exteraless.appearance.MaterialMotion.enabled();
            double phase = animate ? SystemClock.uptimeMillis() % 960L / 960.0 * Math.PI * 2 : 0;
            for (int i = 0; i <= 108; i++) {
                float px = x + dpf2(8 + i * .5f);
                float py = center + dpf2(4) * (float) Math.sin(i * Math.PI / 18 - phase);
                if (i == 0) wave.moveTo(px, py);
                else wave.lineTo(px, py);
            }
            canvas.drawPath(wave, stroke);
            if (animate) for (View parent : parents) parent.postInvalidateOnAnimation();
            return;
        }
        canvas.save();
        canvas.translate(x + dp(4), y / 2f);
        long time = SystemClock.uptimeMillis() % 250 + 500;
        for (int i = 0; i < 3; i++) {
            long pointTime = (time + i * 250L) % 750;
            float moveFraction = Math.min(1, pointTime / 667f);
            float scale;
            if (moveFraction <= 0.425f) {
                scale = interpolator.getInterpolation(moveFraction / 0.425f);
            } else {
                scale = 1f - interpolator.getInterpolation((moveFraction - 0.425f) / 0.575f);
            }
            moveFraction = interpolator.getInterpolation(moveFraction);
            canvas.drawCircle(dpf2(1.667f + moveFraction * 16f), dp(3), dpf2(2 * scale), paint);
        }
        canvas.restore();
        for (View parent : parents) {
            parent.invalidate();
        }
    }
}
