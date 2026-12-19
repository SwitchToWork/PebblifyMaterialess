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
        return Math.min(1f, progress(value) * 1.4f);
    }

    static int blurStep(float value) {
        return Math.round(9f * (float) Math.sin(Math.PI * progress(value)));
    }

    public void update(float value) {
        if (Build.VERSION.SDK_INT < 31 || !behind.isHardwareAccelerated()) return;
        int step = blurStep(value);
        if (step == appliedRadius) return;
        appliedRadius = step;
        Effects.apply(behind, step);
    }

    public void clear() {
        if (Build.VERSION.SDK_INT >= 31 && appliedRadius != 0) Effects.apply(behind, 0);
        appliedRadius = 0;
    }

    @RequiresApi(31)
    private static final class Effects {
        static void apply(View view, int step) {
            if (step == 0) {
                view.setRenderEffect(null);
                return;
            }
            float radius = AndroidUtilities.dp(step * 2);
            view.setRenderEffect(RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP));
        }
    }
}
