package app.exteraless.appearance;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import android.widget.RadioButton;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.ScaleStateListAnimator;

import app.exteraless.features.BuiltInFeatures;

/** A single choice in a row of shape previews. The caption, if any, belongs to the same touch target. */
public abstract class ShapePreview extends FrameLayout {
    private final PreviewBackgroundDrawable classic;
    private final RectF bounds = new RectF();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private ValueAnimator animator;
    private float progress;

    protected ShapePreview(Context context, String label, int radius) {
        super(context);
        classic = new PreviewBackgroundDrawable(radius);
        setLayoutDirection(LocaleController.isRTL ? LAYOUT_DIRECTION_RTL : LAYOUT_DIRECTION_LTR);
        setContentDescription(label);
        setFocusable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setWillNotDraw(false);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName(RadioButton.class.getName());
        info.setCheckable(true);
        info.setChecked(isSelected());
    }

    private void updatePressMotion(boolean enabled) {
        if (enabled && getStateListAnimator() == null) {
            ScaleStateListAnimator.apply(this, .03f, 1.5f);
        } else if (!enabled && getStateListAnimator() != null) {
            ScaleStateListAnimator.reset(this);
            setScaleX(1f);
            setScaleY(1f);
        }
    }

    @Override public void setPressed(boolean pressed) {
        if (pressed) updatePressMotion(MaterialMotion.enabled());
        super.setPressed(pressed);
    }

    public final void setChecked(boolean checked, boolean animate) {
        boolean motion = MaterialMotion.enabled();
        updatePressMotion(motion);
        if (animate && motion && isSelected() == checked && animator != null && animator.isRunning()) return;
        setSelected(checked);
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
        float target = checked ? 1f : 0f;
        if (!animate || !motion || !isAttachedToWindow() || target == progress) {
            setProgress(target);
            return;
        }
        animator = ValueAnimator.ofFloat(progress, target).setDuration(MaterialMotion.ENTER);
        animator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
        animator.addUpdateListener(a -> setProgress((float) a.getAnimatedValue()));
        animator.start();
    }

    private void setProgress(float value) {
        progress = value;
        classic.setSelectionProgress(value);
        invalidate();
    }

    @Override protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
        updatePressMotion(false);
        setProgress(isSelected() ? 1f : 0f);
        super.onDetachedFromWindow();
    }

    protected abstract void drawSample(Canvas canvas, int width, int height, float selection);

    @Override protected void onDraw(Canvas canvas) {
        drawCard(canvas, 0, 0, getWidth(), getHeight());
    }

    protected final void drawCard(Canvas canvas, int left, int top, int width, int height) {
        if (width <= 0 || height <= 0) return;
        int save = canvas.save();
        canvas.translate(left, top);
        boolean material = BuiltInFeatures.expressiveSettings();
        int accent = Theme.getColor(Theme.key_windowBackgroundWhiteValueText) | Color.BLACK;
        int text = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int surface = Theme.getColor(Theme.key_windowBackgroundWhite) | Color.BLACK;
        if (ColorUtils.calculateContrast(accent, surface) < 3) accent = text;
        if (material) {
            int radius = dp(16);
            float half = dp(1) * progress;
            bounds.set(half, half, width - half, height - half);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(ColorUtils.blendARGB(surface, text, .055f));
            paint.setColor(ColorUtils.blendARGB(paint.getColor(), accent, progress * .13f));
            canvas.drawRoundRect(bounds, radius, radius, paint);
            if (progress > 0) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(half * 2);
                paint.setColor(Theme.multAlpha(accent, progress));
                canvas.drawRoundRect(bounds, radius, radius, paint);
            }
        } else {
            classic.setBounds(0, 0, width, height);
            classic.draw(canvas);
        }
        drawSample(canvas, width, height, material ? progress : 0f);
        if (material && progress > 0f) {
            float x = LocaleController.isRTL ? dp(15) : width - dp(15), y = dp(15);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Theme.multAlpha(accent, progress));
            canvas.drawCircle(x, y, dp(9) * progress, paint);
            paint.setColor(Theme.multAlpha(ColorUtils.calculateLuminance(accent) > .18 ? Color.BLACK : Color.WHITE, progress));
            paint.setStrokeWidth(dp(1.75f));
            float unit = dp(4) * progress;
            canvas.drawLine(x - unit, y, x - unit * .3f, y + unit * .65f, paint);
            canvas.drawLine(x - unit * .3f, y + unit * .65f, x + unit, y - unit * .7f, paint);
        }
        if (isFocused() || isPressed()) {
            paint.setStyle(isFocused() ? Paint.Style.STROKE : Paint.Style.FILL);
            paint.setStrokeWidth(dp(2));
            paint.setColor(isFocused() ? text : Theme.multAlpha(text, .09f));
            int inset = dp(4);
            bounds.set(inset, inset, width - inset, height - inset);
            canvas.drawRoundRect(bounds, dp(10), dp(10), paint);
        }
        canvas.restoreToCount(save);
    }
}
