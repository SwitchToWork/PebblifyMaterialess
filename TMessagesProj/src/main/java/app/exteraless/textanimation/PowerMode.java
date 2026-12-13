package app.exteraless.textanimation;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.Editable;
import android.text.Layout;
import android.text.TextPaint;
import android.view.View;
import android.widget.EditText;

final class PowerMode {
    private static final int POWER_MAX_COMBO = 30;
    private static final int POWER_MILESTONE = 10;
    private final ViewHelper helper;
    private final Settings settings;

    PowerMode(Settings settings, ViewHelper viewHelper) {
        this.settings = settings;
        this.helper = viewHelper;
    }

    void registerTypingCombo(EditText editText, AnimationState animationState, int i, long j) {
        if (!this.settings.powerModeEnabled) {
            animationState.combo = 0;
            return;
        }
        if (i > 4) {
            return;
        }
        if (animationState.lastTypeTime > 0 && j - animationState.lastTypeTime <= this.settings.powerComboWindow) {
            animationState.combo = Math.min(999, animationState.combo + 1);
        } else {
            animationState.combo = 1;
        }
        animationState.lastTypeTime = j;
        if (animationState.combo > 0 && animationState.combo % POWER_MILESTONE == 0) {
            triggerShake(editText, animationState, j, 1.0f);
            this.helper.haptic(editText, true);
        }
    }

    float comboIntensity(AnimationState animationState, long j) {
        if (!this.settings.powerModeEnabled || animationState.combo <= 1 || animationState.lastTypeTime <= 0) {
            return 0.0f;
        }
        long jMax = Math.max(200, this.settings.powerComboWindow);
        long j2 = j - animationState.lastTypeTime;
        if (j2 > 2 * jMax) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, Math.min(1.0f, animationState.combo / 30.0f) * (j2 <= jMax ? 1.0f : 1.0f - ((j2 - jMax) / jMax))));
    }

    void triggerShake(View view, AnimationState animationState, long j, float f) {
        if (this.settings.powerShake <= 0 || f <= 0.0f || view == null) {
            return;
        }
        animationState.shakeStartTime = j;
        animationState.shakeAmp = this.helper.dp(view, this.settings.powerShake) * f;
        view.invalidate();
    }

    void applyShake(View view, AnimationState animationState, Canvas canvas) {
        try {
            if (animationState.shakeStartTime > 0 && animationState.shakeAmp > 0.0f) {
                long jCurrentTimeMillis = System.currentTimeMillis();
                if (jCurrentTimeMillis < animationState.shakeStartTime) {
                    view.invalidate();
                    return;
                }
                float f = (jCurrentTimeMillis - animationState.shakeStartTime) / 320.0f;
                if (f >= 1.0f) {
                    animationState.shakeStartTime = 0L;
                    animationState.shakeAmp = 0.0f;
                    return;
                }
                if (canvas != null) {
                    float f2 = 1.0f - f;
                    float f3 = animationState.shakeAmp * f2 * f2;
                    float fSin = ((float) Math.sin(42.0f * f)) * f3;
                    float fCos = ((float) Math.cos(f * 33.0f)) * f3 * 0.55f;
                    animationState.shakeSaveCount = canvas.save();
                    canvas.translate(fSin, fCos);
                    view.invalidate();
                }
            }
        } catch (Throwable th) {
            AnimLog.report("applyShake", th);
        }
    }

    void drawComboLabel(EditText editText, Canvas canvas, AnimationState animationState, long j) {
        Layout layout;
        float fMax;
        try {
            if (this.settings.powerModeEnabled && this.settings.powerShowCombo && animationState.combo >= 2) {
                float fComboIntensity = comboIntensity(animationState, j);
                if (fComboIntensity <= 0.02f || (layout = editText.getLayout()) == null) {
                    return;
                }
                if (animationState.comboPaint == null) {
                    animationState.comboPaint = new Paint(1);
                    animationState.comboPaint.setTextAlign(Paint.Align.LEFT);
                }
                TextPaint paint = editText.getPaint();
                float fDp = paint == null ? this.helper.dp(editText, 16.0f) : paint.getTextSize();
                animationState.comboPaint.setColor(paint == null ? -7829368 : paint.getColor());
                animationState.comboPaint.setTextSize(fDp * ((0.3f * fComboIntensity) + 0.58f));
                animationState.comboPaint.setAlpha(Math.round(Math.min(1.0f, (fComboIntensity * 0.75f) + 0.25f) * 175.0f));
                String str = "x" + animationState.combo;
                float fMeasureText = animationState.comboPaint.measureText(str);
                Editable text = editText.getText();
                int lineForOffset = layout.getLineForOffset(Math.max(0, Math.min(editText.getSelectionEnd(), text == null ? 0 : text.length())));
                if (this.settings.rtlEnabled && layout.getParagraphDirection(lineForOffset) == -1) {
                    float paddingLeft = editText.getPaddingLeft() + layout.getLineLeft(lineForOffset);
                    fMax = (Math.min(paddingLeft, animationState.cursorX >= 0.0f ? animationState.cursorX : paddingLeft) - this.helper.dp(editText, 9.0f)) - fMeasureText;
                    if (fMax < editText.getScrollX() + editText.getPaddingLeft() + this.helper.dp(editText, 2.0f)) {
                        return;
                    }
                } else {
                    float paddingLeft2 = editText.getPaddingLeft() + layout.getLineRight(lineForOffset);
                    fMax = Math.max(paddingLeft2, animationState.cursorX >= 0.0f ? animationState.cursorX : paddingLeft2) + this.helper.dp(editText, 9.0f);
                    if (fMeasureText + fMax > ((editText.getScrollX() + editText.getWidth()) - editText.getPaddingRight()) - this.helper.dp(editText, 2.0f)) {
                        return;
                    }
                }
                canvas.drawText(str, fMax, this.helper.textTop(editText) + layout.getLineBaseline(lineForOffset), animationState.comboPaint);
                editText.invalidate();
            }
        } catch (Throwable th) {
            AnimLog.report("drawComboLabel", th);
        }
    }
}
