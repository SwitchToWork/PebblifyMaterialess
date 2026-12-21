package app.exteraless.appicons;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.LauncherIconController;
import org.telegram.ui.LauncherIconController.LauncherIcon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;

public final class AppIcons {

    private static final HashMap<String, Integer> DESCRIPTIONS = new HashMap<>();
    private static final ConcurrentHashMap<LauncherIcon, Integer> accents = new ConcurrentHashMap<>();
    private static final android.util.LruCache<String, Drawable.ConstantState> previews = new android.util.LruCache<>(32);
    private static volatile Change pending;

    private static final class Change {
        final LauncherIcon icon;
        final Utilities.Callback<Boolean> callback;

        Change(LauncherIcon icon, Utilities.Callback<Boolean> callback) {
            this.icon = icon;
            this.callback = callback;
        }

        void finish(boolean success) {
            AndroidUtilities.runOnUIThread(() -> {
                boolean latest;
                synchronized (AppIcons.class) {
                    latest = pending == this;
                    if (latest) pending = null;
                }
                if (latest && success) LauncherIconController.applySplashTheme(LaunchActivity.instance, icon);
                if (callback != null) callback.run(latest && success);
            });
        }
    }

    // пока все подписи пустые, строка под названием не показывается
    static {
        DESCRIPTIONS.put("EXTERALESS", R.string.AppIconInfoExteraless);
        DESCRIPTIONS.put("BLUEPRINT", R.string.AppIconInfoBlueprint);
        DESCRIPTIONS.put("RED", R.string.AppIconInfoRed);
        DESCRIPTIONS.put("NYA", R.string.AppIconInfoNya);
        DESCRIPTIONS.put("AYU", R.string.AppIconInfoAyu);
        DESCRIPTIONS.put("QUACK", R.string.AppIconInfoQuack);
        DESCRIPTIONS.put("GO", R.string.AppIconInfoGo);
        DESCRIPTIONS.put("HAND", R.string.AppIconInfoHand);
        DESCRIPTIONS.put("MONO", R.string.AppIconInfoMono);
        DESCRIPTIONS.put("NOTHING", R.string.AppIconInfoNothing);
        DESCRIPTIONS.put("PLUS", R.string.AppIconInfoPlus);
        DESCRIPTIONS.put("TELEGRAM", R.string.AppIconInfoTelegram);
        DESCRIPTIONS.put("VINTAGE", R.string.AppIconInfoVintage);
        DESCRIPTIONS.put("AQUA", R.string.AppIconInfoAqua);
        DESCRIPTIONS.put("PREMIUM", R.string.AppIconInfoPremium);
        DESCRIPTIONS.put("TURBO", R.string.AppIconInfoTurbo);
        DESCRIPTIONS.put("NOX", R.string.AppIconInfoNox);
    }

    private AppIcons() {
    }

    public static CharSequence title(LauncherIcon icon) {
        return LocaleController.getString(icon.title);
    }

    public static CharSequence description(LauncherIcon icon) {
        Integer res = DESCRIPTIONS.get(icon.name());
        return res == null ? null : LocaleController.getString(res);
    }

    public static boolean hasDescriptions() {
        for (int res : DESCRIPTIONS.values()) {
            if (!TextUtils.isEmpty(LocaleController.getString(res))) {
                return true;
            }
        }
        return false;
    }

    public static ArrayList<LauncherIcon> available(int account) {
        boolean blocked = MessagesController.getInstance(account).premiumFeaturesBlocked();
        ArrayList<LauncherIcon> icons = new ArrayList<>();
        for (LauncherIcon icon : LauncherIcon.values()) {
            if (!icon.premium || !blocked || LauncherIconController.isEnabled(icon)) {
                icons.add(icon);
            }
        }
        return icons;
    }

    public static boolean locked(LauncherIcon icon) {
        return icon.premium && !UserConfig.hasPremiumOnAccounts();
    }

    public static LauncherIcon current() {
        Change applying = pending;
        if (applying != null) {
            return applying.icon;
        }
        try {
            LauncherIcon enabled = enabledIcon();
            if (enabled != null) return enabled;
        } catch (RuntimeException e) {
            FileLog.e(e);
        }
        return LauncherIcon.MATERIALLESS_LIGHT;
    }

    private static LauncherIcon enabledIcon() {
        for (LauncherIcon icon : LauncherIcon.values()) {
            if (LauncherIconController.isEnabled(icon)) return icon;
        }
        return null;
    }

    public static void apply(LauncherIcon icon) {
        apply(icon, null);
    }

    static synchronized void apply(LauncherIcon icon, Utilities.Callback<Boolean> callback) {
        if (icon == null) {
            if (callback != null) AndroidUtilities.runOnUIThread(() -> callback.run(false));
            return;
        }
        Change change = new Change(icon, callback);
        pending = change;
        if (!Utilities.globalQueue.postRunnable(() -> {
            boolean success = false;
            try {
                if (pending != change) return;
                Context context = ApplicationLoader.applicationContext;
                boolean custom = CustomAppIcon.hasSelection(context);
                LauncherIcon previous = custom ? enabledIcon() : null;
                if (!LauncherIconController.isEnabled(icon)) LauncherIconController.setIcon(icon);
                success = !custom || CustomAppIcon.disable(context, false);
                if (!success && previous != null && previous != icon) LauncherIconController.setIcon(previous);
            } catch (RuntimeException e) {
                FileLog.e(e);
            } finally {
                change.finish(success);
            }
        })) change.finish(false);
    }

    // слои 108dp, а видно только 72dp в центре
    static void draw(Canvas canvas, Drawable background, Drawable foreground, int size) {
        int bleed = size / 4;
        if (background != null) {
            background.setBounds(-bleed, -bleed, size + bleed, size + bleed);
            background.draw(canvas);
        }
        if (foreground != null) {
            foreground.setBounds(-bleed, -bleed, size + bleed, size + bleed);
            foreground.draw(canvas);
        }
    }

    static Drawable previewDrawable(Context context, int resourceId) {
        android.content.res.Resources resources = context.getResources();
        String key = resourceId + ":" + resources.getConfiguration().densityDpi + ":" + resources.getConfiguration().uiMode;
        Drawable.ConstantState state = previews.get(key);
        if (state != null) return state.newDrawable(resources, context.getTheme()).mutate();
        Drawable drawable = ContextCompat.getDrawable(context, resourceId);
        if (drawable != null && drawable.getConstantState() != null) {
            previews.put(key, drawable.getConstantState());
        }
        return drawable;
    }

    static int accent(Context context, LauncherIcon icon) {
        Integer cached = accents.get(icon);
        if (cached != null) {
            return cached;
        }
        int color = 0;
        try {
            int size = 24;
            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            draw(new Canvas(bitmap), previewDrawable(context, icon.background),
                    previewDrawable(context, icon.foreground), size);
            int[] pixels = new int[size * size];
            bitmap.getPixels(pixels, 0, size, 0, 0, size, size);
            bitmap.recycle();
            color = dominant(pixels);
        } catch (Exception e) {
            FileLog.e(e);
        }
        accents.put(icon, color);
        return color;
    }

    static int accent(Bitmap source) {
        try {
            final int size = 24;
            final Bitmap small = Bitmap.createScaledBitmap(source, size, size, true);
            final int[] pixels = new int[size * size];
            small.getPixels(pixels, 0, size, 0, 0, size, size);
            return dominant(pixels);
        } catch (Exception e) {
            FileLog.e(e);
            return 0;
        }
    }

    private static int dominant(int[] pixels) {
        int bins = 12;
        float[] weight = new float[bins];
        float[] hue = new float[bins];
        float[] saturation = new float[bins];
        float[] lightness = new float[bins];
        float[] hsl = new float[3];
        int colored = 0;
        int extreme = 0;
        float extremeLightness = 0f;
        for (int pixel : pixels) {
            if (Color.alpha(pixel) < 200) {
                continue;
            }
            ColorUtils.colorToHSL(pixel, hsl);
            if (hsl[1] < 0.15f) {
                continue;
            }
            if (hsl[2] < 0.06f || hsl[2] > 0.94f) {
                extreme++;
                extremeLightness += hsl[2];
                continue;
            }
            int bin = Math.min(bins - 1, (int) (hsl[0] / 360f * bins));
            float w = hsl[1] * (1f - Math.abs(hsl[2] * 2f - 1f));
            weight[bin] += w;
            hue[bin] += hsl[0] * w;
            saturation[bin] += hsl[1] * w;
            lightness[bin] += hsl[2] * w;
            colored++;
        }
        int best = 0;
        for (int i = 1; i < bins; i++) {
            if (weight[i] > weight[best]) {
                best = i;
            }
        }
        if (weight[best] > 0f && colored >= extreme * 0.15f) {
            hsl[0] = hue[best] / weight[best];
            hsl[1] = saturation[best] / weight[best];
            hsl[2] = lightness[best] / weight[best];
            return ColorUtils.HSLToColor(hsl);
        }
        if (extreme == 0) {
            return 0;
        }
        hsl[0] = 0f;
        hsl[1] = 0f;
        hsl[2] = extremeLightness / extreme;
        return ColorUtils.HSLToColor(hsl);
    }

    static int tint(int accent) {
        if (accent == 0) {
            return 0;
        }
        float[] hsl = new float[3];
        ColorUtils.colorToHSL(accent, hsl);
        hsl[1] = Math.min(hsl[1], 0.6f);
        hsl[2] = Theme.isCurrentThemeDark() ? 0.22f : 0.86f;
        return ColorUtils.HSLToColor(hsl);
    }
}
