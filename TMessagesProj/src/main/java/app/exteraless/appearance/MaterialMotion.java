package app.exteraless.appearance;

import android.animation.ValueAnimator;
import android.os.Build;
import android.view.View;
import android.view.animation.Interpolator;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LiteMode;
import org.telegram.messenger.MessagesController;
import org.telegram.ui.Components.CubicBezierInterpolator;

import app.exteraless.features.BuiltInFeatures;

/** Timings shared by Material controls. Decorative motion follows the system and Telegram. */
public final class MaterialMotion {
    public static final int PRESS = 120, EXIT = 160, ENTER = 240, EMPHASIS = 320;
    public static final Interpolator ROUTE_EASING = new CubicBezierInterpolator(.2, 0, 0, 1);

    private MaterialMotion() {}

    public static boolean enabled() {
        return (Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled())
                && BuiltInFeatures.materialMotion()
                && !LiteMode.isPowerSaverApplied()
                && MessagesController.getGlobalMainSettings().getBoolean("view_animations", true);
    }

    public static boolean scrollAppear() {
        return enabled() && BuiltInFeatures.scrollAppear();
    }

    public static boolean scrollBlur() {
        return enabled() && BuiltInFeatures.scrollBlur();
    }

    public static boolean expressive() {
        return BuiltInFeatures.expressiveSettings() && enabled();
    }

    public static boolean navigationTransitions() {
        return BuiltInFeatures.springNavigation() && expressive();
    }

    public static void changed(View text, int distance) {
        text.animate().cancel();
        if (!text.isAttachedToWindow() || !enabled()) {
            text.setTranslationY(0);
            text.setAlpha(1f);
            return;
        }
        text.setTranslationY(AndroidUtilities.dp(distance));
        text.setAlpha(.65f);
        text.animate().alpha(1f).translationY(0).setStartDelay(0).setDuration(ENTER)
                .setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT).start();
    }
}
