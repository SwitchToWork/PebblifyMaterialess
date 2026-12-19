package app.exteraless.appearance;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;

/** Переключатель новогодней шапочки над заголовком materialless. */
public final class NewYearHat {

    private static final String PREFS = "materialless_hat";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_TILTED = "tilted_right";

    private NewYearHat() {
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean enabled() {
        return app.exteraless.features.BuiltInFeatures.redesignsEnabled() && prefs().getBoolean(KEY_ENABLED, true);
    }

    public static void setEnabled(boolean value) {
        prefs().edit().putBoolean(KEY_ENABLED, value).apply();
    }

    public static boolean tilted() {
        return prefs().getBoolean(KEY_TILTED, false);
    }

    public static void setTilted(boolean value) {
        prefs().edit().putBoolean(KEY_TILTED, value).apply();
    }

    // The brim runs from (5, 54) to (58, 43) in the original 66 × 61 artwork.
    // Rotate around the centre of its bottom edge, not the centre of the bitmap.
    public static float angle() {
        return tilted() ? 27f : 11.7f;
    }

    public static void draw(android.graphics.Canvas canvas, android.graphics.drawable.Drawable hat,
                            float left, float right, float top, float alpha) {
        float width = Math.abs(right - left);
        if (width < 1 || alpha <= 0) return;
        float cx = (left + right) * .5f;
        int w = Math.max(1, Math.round(width * 1.06f));
        int h = Math.round(w * 61f / 66f);
        int x = Math.round(cx - w * .48f);
        int y = Math.round(top - h * .87f);
        hat.setBounds(x, y, x + w, y + h);
        hat.setAlpha(Math.round(255 * Math.min(1f, alpha)));
        int save = canvas.save();
        canvas.rotate(angle(), cx, top);
        hat.draw(canvas);
        canvas.restoreToCount(save);
    }
}
