package app.exteraless.appearance;

import android.content.SharedPreferences;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;

public final class SectionMotion {
    public static final int RISE = 0, SLIDE = 1, FADE = 2, INSTANT = 3;

    public record Options(int style, int duration, int distance) {
        public void apply(View view, float visible) {
            float travel = AndroidUtilities.dp(distance) * (1f - visible);
            view.setTranslationX(style == SLIDE ? (view.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? -travel : travel) : 0f);
            view.setTranslationY(style == RISE ? travel : 0f);
            float scale = style == RISE ? AndroidUtilities.lerp(.985f, 1f, visible) : 1f;
            view.setScaleX(scale);
            view.setScaleY(scale);
            view.setAlpha(visible);
        }
    }

    private static final String STYLE = "materialless_section_motion_style";
    private static final String DURATION = "materialless_section_motion_duration";
    private static final String DISTANCE = "materialless_section_motion_distance";

    private SectionMotion() {}

    public static Options preset(int style) {
        return switch (style) {
            case SLIDE -> new Options(SLIDE, 280, 64);
            case FADE -> new Options(FADE, 200, 0);
            case INSTANT -> new Options(INSTANT, 0, 0);
            default -> new Options(RISE, 260, 18);
        };
    }

    public static Options current() {
        SharedPreferences prefs = MessagesController.getGlobalMainSettings();
        Options base = preset(prefs.getInt(STYLE, RISE));
        if (base.style == INSTANT) return base;
        int duration = Math.max(120, Math.min(480, prefs.getInt(DURATION, base.duration)));
        int distance = base.style == FADE ? 0 : Math.max(0, Math.min(96, prefs.getInt(DISTANCE, base.distance)));
        return new Options(base.style, duration, distance);
    }

    public static void save(Options options) {
        MessagesController.getGlobalMainSettings().edit()
                .putInt(STYLE, options.style).putInt(DURATION, options.duration).putInt(DISTANCE, options.distance).apply();
    }
}
