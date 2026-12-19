package app.exteraless.appearance;

import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;

import androidx.annotation.RequiresApi;

import org.telegram.messenger.AndroidUtilities;

/** Motion of the entire profile surface, with a temporary blur of the chat underneath. */
public final class ProfileDropdownMotion {
    private final View behind;
    private int appliedRadius;

    public ProfileDropdownMotion(View behind) {
        this.behind = behind;
    }

    static float progress(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    public static float offset(int height, float value) {
        return -Math.max(0, height) * (1f - progress(value));
    }

    public static float alpha(float value) {
        float t = progress(value);
        return t * t * (3f - 2f * t);
    }

    public static float controlsAlpha(float fraction) {
        return alpha((fraction - .65f) / .32f);
    }

    static int blurStep(float value) {
        return Math.round(12f * (float) Math.sin(Math.PI * progress(value)));
    }

    public void updateOpening(float value) {
        apply(Math.round(12f * alpha(value * 2f)));
    }

    public void update(float value) {
        apply(blurStep(value));
    }

    private void apply(int step) {
        if (Build.VERSION.SDK_INT < 31 || !behind.isHardwareAccelerated() || step == appliedRadius) return;
        appliedRadius = step;
        Effects.apply(behind, step);
    }

    public void clear() {
        if (Build.VERSION.SDK_INT >= 31 && appliedRadius != 0) Effects.apply(behind, 0);
        appliedRadius = 0;
    }

    @RequiresApi(31)
    private static final class Effects {
        private static final java.util.HashMap<Integer, RenderEffect> blurred = new java.util.HashMap<>();

        static void apply(View view, int step) {
            if (step == 0) {
                view.setRenderEffect(null);
                return;
            }
            int radius = AndroidUtilities.dp(step);
            RenderEffect effect = blurred.get(radius);
            if (effect == null) {
                effect = RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP);
                blurred.put(radius, effect);
            }
            view.setRenderEffect(effect);
        }
    }
}
