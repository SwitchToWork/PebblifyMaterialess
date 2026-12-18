package app.exteraless.appearance;

import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

import androidx.annotation.RequiresApi;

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
        int radius = motion.blurRadius(SystemClock.uptimeMillis());
        setRadius(radius);
        if (radius > 0) schedule();
    }

    public void clear() {
        view.removeCallbacks(frame);
        scheduled = false;
        motion = null;
        setRadius(0);
    }

    private void setRadius(int radius) {
        if (appliedRadius == radius) return;
        appliedRadius = radius;
        if (Build.VERSION.SDK_INT >= 31) Effects.apply(view, radius);
    }

    @RequiresApi(31)
    private static final class Effects {
        private static final RenderEffect[] vertical = new RenderEffect[23];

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
