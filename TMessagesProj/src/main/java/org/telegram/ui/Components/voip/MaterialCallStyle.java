package org.telegram.ui.Components.voip;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import app.exteraless.features.BuiltInFeatures;
import app.exteraless.settingslist.ExpressiveSettings;

import org.telegram.messenger.LiteMode;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;

/** The shared Material surfaces and decoration of call screens. */
public final class MaterialCallStyle {
    private static final long FLOWER_PERIOD_MS = 44_000L;

    private MaterialCallStyle() {
    }

    public static boolean enabled() {
        return BuiltInFeatures.redesignsEnabled();
    }

    public record Palette(int background, int surface, int control, int highlight, int foreground, int onHighlight, int endCall) {
    }

    public static Palette palette() {
        int accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText);
        int themeSurface = Theme.getColor(Theme.key_windowBackgroundWhite);
        // Keep a dark companion to the active tint so that the call overlay remains legible
        // both over a camera feed and when the main theme is light.
        int base = ColorUtils.blendARGB(themeSurface, Color.BLACK,
                ColorUtils.calculateLuminance(themeSurface) > .25 ? .82f : .07f);
        int background = ColorUtils.blendARGB(base, accent, .15f);
        int surface = ColorUtils.blendARGB(base, accent, .22f);
        int control = ColorUtils.blendARGB(base, accent, .40f);
        int highlight = ColorUtils.blendARGB(accent, Color.WHITE, .62f);
        int foreground = ColorUtils.blendARGB(Color.WHITE, highlight, .22f);
        int red = ColorUtils.blendARGB(0xffb91b36, Theme.getColor(Theme.key_text_RedRegular), .34f);
        return new Palette(background, surface, control, highlight, foreground, background, red);
    }

    public static Drawable control(int radiusDp, int color, int ink) {
        return Theme.createSimpleSelectorRoundRectDrawable(dp(radiusDp), color, ColorUtils.setAlphaComponent(ink, 46));
    }

    public static View backdrop(Context context, Palette palette) {
        View view = new View(context) {
            private final Flowers flowers = new Flowers();

            @Override
            protected void onDraw(Canvas canvas) {
                canvas.drawColor(palette.background());
                flowers.drawBackground(this, canvas, 0, 0, getWidth(), getHeight(), palette);
            }
        };
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }

    static int sourceTitle(int source, boolean compact) {
        return switch (source) {
            case 0 -> R.string.MateriallessCallScreen;
            case 1 -> compact ? R.string.MateriallessCallFront : R.string.MateriallessCallFrontCamera;
            default -> compact ? R.string.MateriallessCallBack : R.string.MateriallessCallBackCamera;
        };
    }

    static int sourceIcon(int source) {
        return switch (source) {
            case 0 -> R.drawable.msg_screencast;
            case 1 -> R.drawable.calls_video;
            default -> R.drawable.msg_camera;
        };
    }

    static final class BroadcastHeader extends LinearLayout {
        private final TextView subtitle;
        private int source = -1;

        BroadcastHeader(Context context, Palette palette) {
            super(context);
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER);
            setPadding(dp(13), dp(6), dp(13), dp(7));
            setBackground(Theme.createRoundRectDrawable(dp(24), palette.background()));
            TextView title = new TextView(context);
            title.setGravity(Gravity.CENTER);
            title.setTypeface(AndroidUtilities.bold());
            title.setTextSize(20);
            title.setTextColor(palette.foreground());
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setText(LocaleController.getString(R.string.MateriallessCallBroadcast));
            addView(title, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            subtitle = new TextView(context);
            subtitle.setGravity(Gravity.CENTER);
            subtitle.setTextColor(palette.highlight());
            subtitle.setTextSize(13);
            subtitle.setSingleLine(true);
            subtitle.setEllipsize(TextUtils.TruncateAt.END);
            addView(subtitle, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        }

        void select(int source) {
            if (this.source == source) return;
            this.source = source;
            subtitle.setText(LocaleController.getString(sourceTitle(source, false)));
        }
    }

    static void selectSource(TextView control, boolean selected, Palette palette) {
        if (control.getBackground() != null && control.isSelected() == selected) return;
        control.setSelected(selected);
        int ink = selected ? palette.onHighlight() : palette.foreground();
        control.setTextColor(ink);
        control.setCompoundDrawableTintList(ColorStateList.valueOf(ink));
        control.setBackground(control(18, selected ? palette.highlight() : palette.control(),
                selected ? palette.onHighlight() : palette.foreground()));
    }

    public static final class Flowers {
        private final Path flower = new Path();
        private final Path cookie = new Path();
        private final Path avatarClip = new Path();
        private final Matrix avatarMatrix = new Matrix();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public Flowers() {
            ExpressiveSettings.cookie(flower, 0, 0, 1, 6, .13f);
            ExpressiveSettings.cookie(cookie, 0, 0, 1, 9, .06f);
        }

        public void drawBackground(View host, Canvas canvas, float left, float top, float right, float bottom, Palette palette) {
            float width = right - left;
            float height = bottom - top;
            if (width <= 0 || height <= 0) return;

            float phase = phase(host);
            float scale = Math.min(width, height);
            canvas.save();
            canvas.clipRect(left, top, right, bottom);
            draw(canvas, flower, left + width * .10f, top + height * .21f, scale * .58f, phase, palette.surface());
            draw(canvas, cookie, left + width * .88f, top + height * .59f, scale * .57f, 20f - phase, palette.surface());
            canvas.restore();
        }

        public void drawAvatar(View host, Canvas canvas, float x, float y, float radius, int color) {
            draw(canvas, cookie, x, y, radius, phase(host), color);
        }

        public void clipAvatar(Canvas canvas, float x, float y, float radius) {
            avatarMatrix.setScale(radius, radius);
            avatarMatrix.postTranslate(x, y);
            cookie.transform(avatarMatrix, avatarClip);
            canvas.clipPath(avatarClip);
        }

        private float phase(View host) {
            if (!LiteMode.isEnabled(LiteMode.FLAG_CALLS_ANIMATIONS) || Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()
                    || !host.isAttachedToWindow() || !host.isShown() || host.getWindowVisibility() != View.VISIBLE) {
                return 0f;
            }
            host.postInvalidateOnAnimation();
            return (SystemClock.uptimeMillis() % FLOWER_PERIOD_MS) * 360f / FLOWER_PERIOD_MS;
        }

        private void draw(Canvas canvas, Path path, float x, float y, float radius, float angle, int color) {
            paint.setColor(color);
            canvas.save();
            canvas.translate(x, y);
            canvas.rotate(angle);
            canvas.scale(radius, radius);
            canvas.drawPath(path, paint);
            canvas.restore();
        }
    }
}
