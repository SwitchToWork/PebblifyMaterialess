package app.exteraless.appearance;

import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

import androidx.annotation.RequiresApi;

import app.exteraless.features.BuiltInFeatures;

/** Vertical blur of a moving list. No animation callbacks remain once the list is sharp again. */
public final class ScrollBlur {
    private final View view;
    private ScrollMotion motion;
    private boolean scheduled;
    private int appliedRadius;

    public ScrollBlur(View view) {
        this.view = view;
    }

    public static boolean enabled(View view) {
        return Build.VERSION.SDK_INT >= 31 && view.isHardwareAccelerated() && MaterialMotion.scrollBlur();
    }

    public void request(ScrollMotion motion) {
        if (!enabled(view)) {
            clear();
            return;
        }
        this.motion = motion;
        // Slow scrolling never needs a render effect or a posted frame.
        if (appliedRadius == 0 && !scheduled && radiusAt(SystemClock.uptimeMillis()) == 0) return;
        schedule();
    }

    private void schedule() {
        if (scheduled) return;
        scheduled = true;
        view.postOnAnimation(frame);
    }

    private final Runnable frame = this::updateFrame;

    private void updateFrame() {
        scheduled = false;
        if (motion == null || !view.isAttachedToWindow() || !enabled(view)) {
            clear();
            return;
        }
        int radius = radiusAt(SystemClock.uptimeMillis());
        setRadius(radius);
        if (radius > 0) schedule();
    }

    private int radiusAt(long now) {
        return scaledRadius(motion.blurRadius(now), BuiltInFeatures.scrollBlurStrength());
    }

    static int scaledRadius(int radius, int strength) {
        float multiplier = strength == 0 ? .6f : strength == 2 ? 1.5f : 1f;
        return Math.max(0, Math.min(33, Math.round(radius * multiplier)));
    }

    public void clear() {
        if (scheduled) view.removeCallbacks(frame);
        scheduled = false;
        motion = null;
        setRadius(0);
    }

    private void setRadius(int radius) {
        if (appliedRadius == radius || (appliedRadius > 0 && radius > 0 && Math.abs(appliedRadius - radius) < 2)) return;
        appliedRadius = radius;
        if (Build.VERSION.SDK_INT >= 31) Effects.apply(view, radius);
    }

    @RequiresApi(31)
    private static final class Effects {
        private static final RenderEffect[] vertical = new RenderEffect[34];

        static void apply(View view, int radius) {
            if (radius == 0) {
                view.setRenderEffect(null);
                return;
            }
            if (vertical[radius] == null) {
                vertical[radius] = RenderEffect.createBlurEffect(0f, radius, Shader.TileMode.CLAMP);
            }
            view.setRenderEffect(vertical[radius]);
        }
    }
}
