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
    public static final int NAVIGATION_SPRING_DURATION = 300;
    public static final float NAVIGATION_SPRING_STIFFNESS = 740f;
    public static final float NAVIGATION_SPRING_DAMPING = .85f;
    public static final Interpolator SECTION_OPEN = progress -> {
        // A damped spring with a short, clean settle at the end of the timed transition.
        final double drag = 7.5;
        final double frequency = 4.65;
        final double phase = frequency * progress;
        final double settle = 1 - Math.pow(progress, 4);
        final double offset = Math.exp(-drag * progress)
                * (Math.cos(phase) + drag / frequency * Math.sin(phase));
        return (float) (1 - offset * settle * settle);
    };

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

    public static boolean springNavigation() {
        return BuiltInFeatures.springNavigation() && enabled();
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
