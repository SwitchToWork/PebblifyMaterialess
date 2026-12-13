package app.exteraless.textanimation;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.RectShape;
import android.os.Build;
import android.text.Layout;
import android.view.View;
import android.widget.EditText;

final class CursorRenderer {
    private static final long BLINK_FRAME_MS = 32;
    private final ViewHelper helper;
    private final Settings settings;
    private final TelegramReflection telegram;

    CursorRenderer(Settings settings, TelegramReflection telegramReflection, ViewHelper viewHelper) {
        this.settings = settings;
        this.telegram = telegramReflection;
        this.helper = viewHelper;
    }

    void resetCursorEffects(AnimationState animationState) {
        animationState.cursorMotion = 0.0f;
        animationState.spaceJumpStartTime = 0L;
        animationState.enterDiveStartTime = 0L;
        animationState.backspacePulseStartTime = 0L;
        animationState.selectionStretchStartTime = 0L;
        animationState.selectionStretchBoost = 0.0f;
        animationState.lastSelectionOffset = -1;
        resetSelectionHandles(animationState);
    }

    private void resetSelectionHandles(AnimationState animationState) {
        animationState.lastSelectionStart = -1;
        animationState.lastSelectionEnd = -1;
        animationState.selectionEffectStartTime = 0L;
        animationState.selectionStartX = -1.0f;
        animationState.selectionStartY = -1.0f;
        animationState.selectionEndX = -1.0f;
        animationState.selectionEndY = -1.0f;
        animationState.selectionStartSnap = 0.0f;
        animationState.selectionEndSnap = 0.0f;
    }

    void triggerSpaceCursorJump(EditText editText, AnimationState animationState, String str, int i, int i2) {
        if (!this.settings.cursorEnabled || !this.settings.liquidCursorEnabled || editText == null || str == null) {
            return;
        }
        try {
            Layout layout = editText.getLayout();
            if (layout == null) {
                return;
            }
            int iMax = Math.max(0, i);
            int iMin = Math.min(str.length(), Math.max(i, i2));
            while (true) {
                if (iMax >= iMin) {
                    iMax = -1;
                    break;
                }
                int iCodePointAt = str.codePointAt(iMax);
                if (iCodePointAt == 32) {
                    break;
                } else {
                    iMax += Character.charCount(iCodePointAt);
                }
            }
            if (iMax >= 0) {
                int iMax2 = Math.max(0, Math.min(iMax, editText.getText().length()));
                int lineForOffset = layout.getLineForOffset(iMax2);
                float paddingLeft = editText.getPaddingLeft() + layout.getPrimaryHorizontal(iMax2);
                float fTextTop = this.helper.textTop(editText) + layout.getLineTop(lineForOffset);
                float fTextTop2 = this.helper.textTop(editText) + layout.getLineBottom(lineForOffset);
                float fMax = Math.max(1.0f, fTextTop2 - fTextTop);
                animationState.spaceJumpX = paddingLeft;
                animationState.spaceJumpY = fTextTop2 - (fMax * 0.08f);
                animationState.spaceJumpStartTime = System.currentTimeMillis();
            }
        } catch (Throwable th) {
            AnimLog.report("space cursor jump", th);
        }
    }

    void triggerEnterCursorDive(EditText editText, AnimationState animationState, String str, int i, int i2) {
        if (!this.settings.cursorEnabled || !this.settings.liquidCursorEnabled || editText == null || str == null) {
            return;
        }
        try {
            int iMax = Math.max(0, i);
            int iMin = Math.min(str.length(), Math.max(i, i2));
            while (iMax < iMin) {
                int iCodePointAt = str.codePointAt(iMax);
                if (iCodePointAt == 10) {
                    animationState.enterDiveStartTime = System.currentTimeMillis();
                    editText.invalidate();
                    return;
                }
                iMax += Character.charCount(iCodePointAt);
            }
        } catch (Throwable th) {
            AnimLog.report("enter cursor dive", th);
        }
    }

    void triggerBackspaceCursorPulse(EditText editText, AnimationState animationState) {
        if (!this.settings.cursorEnabled || !this.settings.liquidCursorEnabled || editText == null) {
            return;
        }
        animationState.backspacePulseStartTime = System.currentTimeMillis();
        editText.invalidate();
    }

    void hideSystemCursor(EditText editText, AnimationState animationState) {
        try {
            if (suppressCursorDrawing(editText, animationState)) {
                return;
            }
            if (!animationState.hasOriginalCursorVisible) {
                animationState.originalCursorVisible = editText.isCursorVisible();
                animationState.hasOriginalCursorVisible = true;
            }
            if (editText.isCursorVisible()) {
                editText.setCursorVisible(false);
            }
        } catch (Throwable th) {
            AnimLog.report("hideSystemCursor", th);
        }
    }

    private boolean isCursorWanted(EditText editText, AnimationState animationState) {
        return animationState.hasOriginalCursorVisible ? animationState.originalCursorVisible : editText.isCursorVisible();
    }

    private boolean suppressCursorDrawing(EditText editText, AnimationState animationState) {
        if (this.telegram.isEditTextBoldCursor(editText)) {
            try {
                if (!animationState.cursorDrawSuppressed) {
                    animationState.originalAllowDrawCursor = this.telegram.readAllowDrawCursor(editText);
                    animationState.cursorDrawSuppressed = true;
                    this.telegram.setAllowDrawCursor(editText, false);
                } else if (this.telegram.readAllowDrawCursor(editText)) {
                    this.telegram.setAllowDrawCursor(editText, false);
                }
                return true;
            } catch (Throwable th) {
                AnimLog.report("suppressCursorDrawing", th);
            }
        }
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                if (!animationState.cursorDrawableReplaced) {
                    animationState.originalCursorDrawable = editText.getTextCursorDrawable();
                    animationState.cursorDrawableReplaced = true;
                    editText.setTextCursorDrawable(createInvisibleCursorDrawable(editText));
                }
                return true;
            } catch (Throwable th2) {
                AnimLog.report("suppressCursorDrawing", th2);
                animationState.cursorDrawableReplaced = false;
                animationState.originalCursorDrawable = null;
            }
        }
        return false;
    }

    private Drawable createInvisibleCursorDrawable(EditText editText) {
        ShapeDrawable shapeDrawable = new ShapeDrawable(new RectShape());
        shapeDrawable.getPaint().setColor(0);
        shapeDrawable.setIntrinsicWidth(Math.max(1, Math.round(this.helper.dp(editText, 2.0f))));
        shapeDrawable.setIntrinsicHeight(Math.max(1, Math.round(editText.getTextSize())));
        return shapeDrawable;
    }

    void restoreSystemCursor(View view, AnimationState animationState) {
        try {
            if (animationState.cursorDrawSuppressed) {
                animationState.cursorDrawSuppressed = false;
                if ((view instanceof EditText) && this.telegram.isEditTextBoldCursor(view)) {
                    this.telegram.setAllowDrawCursor((EditText) view, animationState.originalAllowDrawCursor);
                }
                animationState.originalAllowDrawCursor = true;
            }
            if (animationState.cursorDrawableReplaced) {
                animationState.cursorDrawableReplaced = false;
                if ((view instanceof EditText) && Build.VERSION.SDK_INT >= 29) {
                    ((EditText) view).setTextCursorDrawable(animationState.originalCursorDrawable);
                }
                animationState.originalCursorDrawable = null;
            }
            if ((view instanceof EditText) && animationState.hasOriginalCursorVisible) {
                ((EditText) view).setCursorVisible(animationState.originalCursorVisible);
                animationState.hasOriginalCursorVisible = false;
            }
        } catch (Throwable th) {
            AnimLog.report("restoreSystemCursor", th);
        }
    }

    private boolean getCursorMetrics(EditText editText, Layout layout, int i, float[] fArr) {
        try {
            int iMax = Math.max(0, Math.min(i, editText.getText().length()));
            int lineForOffset = layout.getLineForOffset(iMax);
            float paddingLeft = editText.getPaddingLeft() + layout.getPrimaryHorizontal(iMax);
            float fTextTop = this.helper.textTop(editText) + layout.getLineTop(lineForOffset);
            float fTextTop2 = this.helper.textTop(editText) + layout.getLineBottom(lineForOffset);
            fArr[0] = paddingLeft;
            fArr[1] = fTextTop;
            fArr[2] = fTextTop2;
            fArr[3] = (fTextTop + fTextTop2) / 2.0f;
            fArr[4] = Math.max(1.0f, fTextTop2 - fTextTop);
            return true;
        } catch (Throwable th) {
            AnimLog.report("getCursorMetrics", th);
            return false;
        }
    }

    private boolean drawSelectionCursorEffects(EditText editText, Canvas canvas, AnimationState animationState, Layout layout, int i, int i2, int i3, float f, long j) {
        float f2;
        float f3;
        int iMax = Math.max(0, Math.min(i, i2));
        int iMin = Math.min(Math.max(0, Math.max(i, i2)), editText.getText().length());
        if (iMax == iMin) {
            return false;
        }
        boolean z = animationState.lastSelectionStart >= 0 && animationState.lastSelectionStart != iMax;
        boolean z2 = animationState.lastSelectionEnd >= 0 && animationState.lastSelectionEnd != iMin;
        if (animationState.lastSelectionStart != iMax || animationState.lastSelectionEnd != iMin) {
            if (z) {
                f2 = -1.0f;
            } else {
                f2 = z2 ? 0.35f : 0.0f;
            }
            animationState.selectionStartSnap = f2;
            if (z2) {
                f3 = 1.0f;
            } else {
                f3 = z ? -0.35f : 0.0f;
            }
            animationState.selectionEndSnap = f3;
            animationState.lastSelectionStart = iMax;
            animationState.lastSelectionEnd = iMin;
            animationState.selectionEffectStartTime = j;
        }
        float[] fArr = new float[5];
        float[] fArr2 = new float[5];
        if (!getCursorMetrics(editText, layout, iMax, fArr) || !getCursorMetrics(editText, layout, iMin, fArr2)) {
            return false;
        }
        float fMin = animationState.selectionEffectStartTime == 0 ? 1.0f : Math.min(1.0f, (j - animationState.selectionEffectStartTime) / 360.0f);
        double d = fMin;
        Double.isNaN(d);
        float fSin = (float) Math.sin(d * 3.141592653589793d);
        if (fMin >= 1.0f) {
            animationState.selectionStartSnap = 0.0f;
            animationState.selectionEndSnap = 0.0f;
        }
        float f4 = this.settings.selectionLiquidStretch / 100.0f;
        float f5 = this.settings.selectionLiquidSide / 100.0f;
        float fMin2 = Math.min(1.15f, (0.35f * f4) + (0.22f * f5)) + 0.88f;
        float fMax = Math.max(0.12f, Math.min(0.42f, 0.3f - (f4 * 0.055f)));
        if (animationState.selectionStartX < 0.0f || animationState.selectionStartY < 0.0f) {
            animationState.selectionStartX = fArr[0];
            animationState.selectionStartY = fArr[3];
        } else {
            animationState.selectionStartX += (fArr[0] - animationState.selectionStartX) * fMax;
            animationState.selectionStartY += (fArr[3] - animationState.selectionStartY) * fMax;
        }
        if (animationState.selectionEndX < 0.0f || animationState.selectionEndY < 0.0f) {
            animationState.selectionEndX = fArr2[0];
            animationState.selectionEndY = fArr2[3];
        } else {
            animationState.selectionEndX += (fArr2[0] - animationState.selectionEndX) * fMax;
            animationState.selectionEndY += (fArr2[3] - animationState.selectionEndY) * fMax;
        }
        float f6 = fArr2[0] - fArr[0];
        float f7 = fArr2[3] - fArr[3];
        float fMax2 = Math.max(0.0f, 1.0f - Math.min(1.0f, ((float) Math.sqrt((f6 * f6) + (f7 * f7))) / Math.max(this.helper.dp(editText, 18.0f), Math.max(fArr[4], fArr2[4]) * ((f5 * 0.45f) + 1.2f)))) * fMin2;
        float f8 = fArr[0] - animationState.selectionStartX;
        float f9 = fArr2[0] - animationState.selectionEndX;
        float fAbs = Math.abs(f8);
        float fAbs2 = Math.abs(f9);
        float f10 = fMin;
        drawSelectionHandle(canvas, animationState, fArr, animationState.selectionStartX, animationState.selectionStartY, i3, f, fSin, fMax2, animationState.selectionStartSnap, -1.0f, f8, fAbs);
        drawSelectionHandle(canvas, animationState, fArr2, animationState.selectionEndX, animationState.selectionEndY, i3, f, fSin, fMax2, animationState.selectionEndSnap, 1.0f, f9, fAbs2);
        return f10 < 1.0f || fAbs > 0.5f || fAbs2 > 0.5f || Math.abs(fArr[3] - animationState.selectionStartY) > 0.5f || Math.abs(fArr2[3] - animationState.selectionEndY) > 0.5f;
    }

    private void drawSelectionHandle(Canvas canvas, AnimationState animationState, float[] fArr, float f, float f2, int i, float f3, float f4, float f5, float f6, float f7, float f8, float f9) {
        if (animationState.cursorPaint == null) {
            animationState.cursorPaint = new Paint(1);
        }
        if (animationState.cursorRect == null) {
            animationState.cursorRect = new RectF();
        }
        float f10 = fArr[4];
        float f11 = (fArr[1] + fArr[2]) / 2.0f;
        float f12 = this.settings.selectionLiquidStretch / 100.0f;
        float f13 = this.settings.selectionLiquidSide / 100.0f;
        float fMin = Math.min(1.0f, Math.abs(f8) / Math.max(f3, f10 * 0.22f));
        float fMax = Math.max(1.0f, ((Math.min(1.0f, f9 / Math.max(f3, f10 * 0.25f)) * ((0.46f * f12) + 0.34f)) + 1.08f + (f4 * 0.18f) + (((0.28f * f13) + 0.18f) * f5)) * f3);
        float fMin2 = Math.min(((0.78f * f12) + 0.34f + (0.34f * f13)) * f10, (((0.72f * f12) + 0.38f) * f9) + (f3 * f4 * ((f12 * 1.25f) + 0.55f)));
        float f14 = f + (f7 * fMax * ((f5 * ((f13 * 0.3f) + 0.18f)) + 0.14f + (fMin * f13 * 0.22f))) + (f4 * f6 * f3 * ((0.65f * f13) + 1.25f)) + (f13 * f8 * 0.16f);
        float f15 = (f2 - f11) * 0.24f;
        float f16 = fArr[1] + ((0.1f - (0.03f * f4)) * f10) + f15;
        float f17 = (fArr[2] - (f10 * (0.1f - (0.018f * f4)))) + f15;
        float f18 = ((fMin * 0.3f) + 0.25f) * fMin2;
        float f19 = fMax / 2.0f;
        float f20 = (f14 - f19) - (f7 < 0.0f ? fMin2 : f18);
        float f21 = f14 + f19;
        if (f7 <= 0.0f) {
            fMin2 = f18;
        }
        animationState.cursorRect.set(f20, f16, f21 + fMin2, f17);
        animationState.cursorPaint.setColor(i);
        animationState.cursorPaint.setAlpha(255);
        canvas.drawRoundRect(animationState.cursorRect, fMax, fMax, animationState.cursorPaint);
    }

    void drawCursor(EditText editText, Canvas canvas, AnimationState animationState) {
        float f;
        float f2 = 0.0f;
        float fSin = 0.0f;
        float f3;
        float f4 = 0.0f;
        float fSin2 = 0.0f;
        float f5;
        float f6 = 0.0f;
        float fSin3 = 0.0f;
        float f7;
        long j = 0L;
        float fSin4 = 0.0f;
        float fMax;
        float fMin;
        float fDp;
        float fMin2;
        float f8;
        float fMax2;
        float f9;
        float f10;
        float f11;
        float f12;
        float f13;
        float f14;
        boolean z;
        long j2;
        float fUpdateCursorBlink;
        boolean z2;
        float fMin3;
        float fMin4;
        float fMin5;
        int iAbs;
        try {
            if (editText.isFocused() && editText.getSelectionStart() >= 0 && editText.getLayout() != null && isCursorWanted(editText, animationState)) {
                Layout layout = editText.getLayout();
                int iMax = Math.max(0, Math.min(editText.getSelectionStart(), editText.getText().length()));
                int iMax2 = Math.max(0, Math.min(editText.getSelectionEnd(), editText.getText().length()));
                boolean z3 = iMax != iMax2;
                if (z3 && this.settings.selectionCursorEffect == 0) {
                    return;
                }
                int i = z3 ? iMax2 : iMax;
                int lineForOffset = layout.getLineForOffset(i);
                float paddingLeft = editText.getPaddingLeft() + layout.getPrimaryHorizontal(i);
                float fTextTop = this.helper.textTop(editText) + layout.getLineTop(lineForOffset);
                float fTextTop2 = this.helper.textTop(editText) + layout.getLineBottom(lineForOffset);
                float f15 = (fTextTop + fTextTop2) / 2.0f;
                long jCurrentTimeMillis = System.currentTimeMillis();
                boolean z4 = z3;
                float fMin6 = animationState.lastCursorDrawTime == 0 ? 16.0f : Math.min(50.0f, jCurrentTimeMillis - animationState.lastCursorDrawTime);
                animationState.lastCursorDrawTime = jCurrentTimeMillis;
                if (this.settings.liquidCursorEnabled) {
                    if (animationState.lastSelectionOffset >= 0 && animationState.lastSelectionOffset != i && (iAbs = Math.abs(i - animationState.lastSelectionOffset)) > 2) {
                        animationState.selectionStretchBoost = Math.min(1.0f, iAbs / 18.0f);
                        animationState.selectionStretchStartTime = jCurrentTimeMillis;
                    }
                    animationState.lastSelectionOffset = i;
                }
                float f16 = fMin6 / 16.0f;
                float fMin7 = Math.min(1.0f, Math.max(0.05f, this.settings.cursorSpeed / 100.0f) * f16);
                if (animationState.cursorX < 0.0f || animationState.cursorY < 0.0f) {
                    animationState.cursorX = paddingLeft;
                    animationState.cursorY = f15;
                } else {
                    animationState.cursorX += (paddingLeft - animationState.cursorX) * fMin7;
                    animationState.cursorY += (f15 - animationState.cursorY) * fMin7;
                }
                float f17 = paddingLeft - animationState.cursorX;
                float f18 = f15 - animationState.cursorY;
                float fSqrt = (float) Math.sqrt((f17 * f17) + (f18 * f18));
                animationState.cursorMotion += (fSqrt - animationState.cursorMotion) * Math.min(1.0f, f16 * 0.32f);
                if (animationState.cursorPaint == null) {
                    animationState.cursorPaint = new Paint(1);
                }
                if (animationState.cursorRect == null) {
                    animationState.cursorRect = new RectF();
                }
                int themeColorForView = this.telegram.getCursorColor(editText, editText.getPaint().getColor());
                animationState.cursorPaint.setColor(themeColorForView);
                animationState.cursorPaint.setAlpha(255);
                float fMax3 = Math.max(1.0f, this.helper.dp(editText, this.settings.cursorWidth));
                if (!z4) {
                    resetSelectionHandles(animationState);
                    float f19 = animationState.cursorX;
                    float f20 = animationState.cursorY;
                    float fMax4 = Math.max(1.0f, fTextTop2 - fTextTop);
                    if (!this.settings.liquidCursorEnabled) {
                        f = fMax4;
                    } else {
                        f = fMax4;
                        if (animationState.spaceJumpStartTime > 0) {
                            float fMin8 = Math.min(1.0f, (jCurrentTimeMillis - animationState.spaceJumpStartTime) / 260.0f);
                            f2 = f15;
                            double d = fMin8;
                            Double.isNaN(d);
                            fSin = (float) Math.sin(d * 3.141592653589793d);
                            f19 += (animationState.spaceJumpX - f19) * fSin;
                            f20 += (animationState.spaceJumpY - f20) * fSin;
                            if (fMin8 >= 1.0f) {
                                animationState.spaceJumpStartTime = 0L;
                                animationState.spaceJumpX = -1.0f;
                                animationState.spaceJumpY = -1.0f;
                                fSin = 0.0f;
                            }
                        }
                        if (this.settings.liquidCursorEnabled) {
                            f3 = fSin;
                        } else {
                            f3 = fSin;
                            if (animationState.enterDiveStartTime > 0) {
                                fMin5 = Math.min(1.0f, (jCurrentTimeMillis - animationState.enterDiveStartTime) / 340.0f);
                                f4 = paddingLeft;
                                double d2 = fMin5;
                                Double.isNaN(d2);
                                fSin2 = (float) Math.sin(d2 * 3.141592653589793d);
                                f20 += f * 0.28f * fSin2;
                                if (fMin5 >= 1.0f) {
                                    animationState.enterDiveStartTime = 0L;
                                    fSin2 = 0.0f;
                                }
                            }
                            if (this.settings.liquidCursorEnabled) {
                                f5 = fTextTop;
                                if (animationState.backspacePulseStartTime > 0) {
                                    fMin4 = Math.min(1.0f, (jCurrentTimeMillis - animationState.backspacePulseStartTime) / 190.0f);
                                    f20 = f20;
                                    f6 = f;
                                    double d3 = fMin4;
                                    Double.isNaN(d3);
                                    fSin3 = (float) Math.sin(d3 * 3.141592653589793d);
                                    if (fMin4 >= 1.0f) {
                                        animationState.backspacePulseStartTime = 0L;
                                        fSin3 = 0.0f;
                                    }
                                }
                                if (this.settings.liquidCursorEnabled) {
                                    f7 = f5;
                                    if (animationState.selectionStretchStartTime > 0) {
                                        fMin3 = Math.min(1.0f, (jCurrentTimeMillis - animationState.selectionStretchStartTime) / 420.0f);
                                        j = jCurrentTimeMillis;
                                        double d4 = fMin3;
                                        Double.isNaN(d4);
                                        fSin4 = ((float) Math.sin(d4 * 3.141592653589793d)) * animationState.selectionStretchBoost;
                                        if (fMin3 >= 1.0f) {
                                            animationState.selectionStretchStartTime = 0L;
                                            animationState.selectionStretchBoost = 0.0f;
                                            fSin4 = 0.0f;
                                        }
                                    }
                                    fMax = Math.max(fMax3, this.helper.dp(editText, Math.max(1, this.settings.liquidScaleFactor)));
                                    if (this.settings.liquidCursorEnabled) {
                                        fMin = Math.min(1.0f, animationState.cursorMotion / fMax);
                                    } else {
                                        fMin = 0.0f;
                                    }
                                    fDp = this.helper.dp(editText, this.settings.liquidScaleFactor) * ((0.7f * fSin4) + 1.0f);
                                    if (this.settings.liquidCursorEnabled) {
                                        fMin2 = Math.min(fDp, (animationState.cursorMotion * ((fSin4 * 0.28f) + 0.46f)) + (1.4f * fMax3 * f3) + (1.8f * fMax3 * fSin4));
                                    } else {
                                        fMin2 = 0.0f;
                                    }
                                    f8 = fMin2;
                                    fMax2 = Math.max(fMax3 * 0.55f, ((((((0.22f * fMin) + 1.0f) + (0.28f * f3)) + (fSin2 * 0.1f)) + (fSin4 * 0.14f)) - (0.34f * fSin3)) * fMax3);
                                    if (Math.abs(f17) > 0.1f) {
                                        if (f17 > 0.0f) {
                                            f9 = 1.0f;
                                        } else {
                                            f9 = -1.0f;
                                        }
                                    } else if (f4 >= f19) {
                                        f9 = 1.0f;
                                    } else {
                                        f9 = -1.0f;
                                    }
                                    float f21 = fMax2 / 2.0f;
                                    float f22 = f19 - f21;
                                    if (f9 < 0.0f) {
                                        f10 = f8;
                                    } else {
                                        f10 = 0.0f;
                                    }
                                    f11 = f22 - f10;
                                    float f23 = f21 + f19;
                                    if (f9 >= 0.0f) {
                                        f8 = 0.0f;
                                    }
                                    f12 = f23 + f8;
                                    float fMax5 = Math.max(0.0f, ((fMin * 0.18f) + 0.08f + (0.1f * f3) + (0.08f * fSin2) + (0.14f * fSin3)) * f6);
                                    float f24 = f7 + fMax5;
                                    float f25 = (f20 - f2) * 0.12f;
                                    f13 = f24 + f25;
                                    f14 = (fTextTop2 - fMax5) + f25;
                                    if (f3 > 0.0f) {
                                        float fMax6 = Math.max(fMax3 * 2.7f, 0.36f * f6);
                                        float f26 = fMax6 / 2.0f;
                                        f11 += ((f19 - f26) - f11) * f3;
                                        f12 += ((f19 + f26) - f12) * f3;
                                        f13 += ((f20 - fMax6) - f13) * f3;
                                        f14 += (f20 - f14) * f3;
                                        fMax2 += (f26 - fMax2) * f3;
                                    }
                                    animationState.cursorRect.set(f11, f13, f12, f14);
                                    if (fSqrt <= 0.5f || animationState.cursorMotion > 0.35f || f3 > 0.001f || fSin2 > 0.001f || fSin3 > 0.001f || fSin4 > 0.001f) {
                                        z = true;
                                    } else {
                                        z = false;
                                    }
                                    j2 = j;
                                    fUpdateCursorBlink = updateCursorBlink(animationState, j2, z);
                                    if (fUpdateCursorBlink > 0.004f) {
                                        animationState.cursorPaint.setAlpha(Math.round(Math.max(0.0f, Math.min(1.0f, fUpdateCursorBlink)) * 255.0f));
                                        canvas.drawRoundRect(animationState.cursorRect, fMax2, fMax2, animationState.cursorPaint);
                                    }
                                    if (Math.abs(f4 - animationState.cursorX) <= 0.5f || Math.abs(f2 - animationState.cursorY) > 0.5f || animationState.cursorMotion > 0.2f || animationState.spaceJumpStartTime > 0 || animationState.enterDiveStartTime > 0 || animationState.backspacePulseStartTime > 0 || animationState.selectionStretchStartTime > 0) {
                                        z2 = true;
                                    } else {
                                        z2 = false;
                                    }
                                    if (z2) {
                                        editText.postInvalidateOnAnimation();
                                        return;
                                    } else {
                                        if (this.settings.cursorBlinkEnabled) {
                                            scheduleBlinkFrame(editText, animationState, j2);
                                            return;
                                        }
                                        return;
                                    }
                                }
                                f7 = f5;
                                j = jCurrentTimeMillis;
                                fSin4 = 0.0f;
                                fMax = Math.max(fMax3, this.helper.dp(editText, Math.max(1, this.settings.liquidScaleFactor)));
                                if (this.settings.liquidCursorEnabled) {
                                    fMin = Math.min(1.0f, animationState.cursorMotion / fMax);
                                } else {
                                    fMin = 0.0f;
                                }
                                fDp = this.helper.dp(editText, this.settings.liquidScaleFactor) * ((0.7f * fSin4) + 1.0f);
                                if (this.settings.liquidCursorEnabled) {
                                    fMin2 = Math.min(fDp, (animationState.cursorMotion * ((fSin4 * 0.28f) + 0.46f)) + (1.4f * fMax3 * f3) + (1.8f * fMax3 * fSin4));
                                } else {
                                    fMin2 = 0.0f;
                                }
                                f8 = fMin2;
                                fMax2 = Math.max(fMax3 * 0.55f, ((((((0.22f * fMin) + 1.0f) + (0.28f * f3)) + (fSin2 * 0.1f)) + (fSin4 * 0.14f)) - (0.34f * fSin3)) * fMax3);
                                if (Math.abs(f17) > 0.1f) {
                                    if (f17 > 0.0f) {
                                        f9 = 1.0f;
                                    } else {
                                        f9 = -1.0f;
                                    }
                                } else if (f4 >= f19) {
                                    f9 = 1.0f;
                                } else {
                                    f9 = -1.0f;
                                }
                                float f27 = fMax2 / 2.0f;
                                float f28 = f19 - f27;
                                if (f9 < 0.0f) {
                                    f10 = f8;
                                } else {
                                    f10 = 0.0f;
                                }
                                f11 = f28 - f10;
                                float f29 = f27 + f19;
                                if (f9 >= 0.0f) {
                                    f8 = 0.0f;
                                }
                                f12 = f29 + f8;
                                float fMax7 = Math.max(0.0f, ((fMin * 0.18f) + 0.08f + (0.1f * f3) + (0.08f * fSin2) + (0.14f * fSin3)) * f6);
                                float f210 = f7 + fMax7;
                                float f211 = (f20 - f2) * 0.12f;
                                f13 = f210 + f211;
                                f14 = (fTextTop2 - fMax7) + f211;
                                if (f3 > 0.0f) {
                                    float fMax8 = Math.max(fMax3 * 2.7f, 0.36f * f6);
                                    float f212 = fMax8 / 2.0f;
                                    f11 += ((f19 - f212) - f11) * f3;
                                    f12 += ((f19 + f212) - f12) * f3;
                                    f13 += ((f20 - fMax8) - f13) * f3;
                                    f14 += (f20 - f14) * f3;
                                    fMax2 += (f212 - fMax2) * f3;
                                }
                                animationState.cursorRect.set(f11, f13, f12, f14);
                                if (fSqrt <= 0.5f) {
                                    z = true;
                                } else {
                                    z = true;
                                }
                                j2 = j;
                                fUpdateCursorBlink = updateCursorBlink(animationState, j2, z);
                                if (fUpdateCursorBlink > 0.004f) {
                                    animationState.cursorPaint.setAlpha(Math.round(Math.max(0.0f, Math.min(1.0f, fUpdateCursorBlink)) * 255.0f));
                                    canvas.drawRoundRect(animationState.cursorRect, fMax2, fMax2, animationState.cursorPaint);
                                }
                                if (Math.abs(f4 - animationState.cursorX) <= 0.5f) {
                                    z2 = true;
                                } else {
                                    z2 = true;
                                }
                                if (z2) {
                                    editText.postInvalidateOnAnimation();
                                    return;
                                } else {
                                    if (this.settings.cursorBlinkEnabled) {
                                        scheduleBlinkFrame(editText, animationState, j2);
                                        return;
                                    }
                                    return;
                                }
                            }
                            f5 = fTextTop;
                            f6 = f;
                            fSin3 = 0.0f;
                            if (this.settings.liquidCursorEnabled) {
                                f7 = f5;
                                if (animationState.selectionStretchStartTime > 0) {
                                    fMin3 = Math.min(1.0f, (jCurrentTimeMillis - animationState.selectionStretchStartTime) / 420.0f);
                                    j = jCurrentTimeMillis;
                                    double d5 = fMin3;
                                    Double.isNaN(d5);
                                    fSin4 = ((float) Math.sin(d5 * 3.141592653589793d)) * animationState.selectionStretchBoost;
                                    if (fMin3 >= 1.0f) {
                                        animationState.selectionStretchStartTime = 0L;
                                        animationState.selectionStretchBoost = 0.0f;
                                        fSin4 = 0.0f;
                                    }
                                }
                                fMax = Math.max(fMax3, this.helper.dp(editText, Math.max(1, this.settings.liquidScaleFactor)));
                                if (this.settings.liquidCursorEnabled) {
                                    fMin = Math.min(1.0f, animationState.cursorMotion / fMax);
                                } else {
                                    fMin = 0.0f;
                                }
                                fDp = this.helper.dp(editText, this.settings.liquidScaleFactor) * ((0.7f * fSin4) + 1.0f);
                                if (this.settings.liquidCursorEnabled) {
                                    fMin2 = Math.min(fDp, (animationState.cursorMotion * ((fSin4 * 0.28f) + 0.46f)) + (1.4f * fMax3 * f3) + (1.8f * fMax3 * fSin4));
                                } else {
                                    fMin2 = 0.0f;
                                }
                                f8 = fMin2;
                                fMax2 = Math.max(fMax3 * 0.55f, ((((((0.22f * fMin) + 1.0f) + (0.28f * f3)) + (fSin2 * 0.1f)) + (fSin4 * 0.14f)) - (0.34f * fSin3)) * fMax3);
                                if (Math.abs(f17) > 0.1f) {
                                    if (f17 > 0.0f) {
                                        f9 = 1.0f;
                                    } else {
                                        f9 = -1.0f;
                                    }
                                } else if (f4 >= f19) {
                                    f9 = 1.0f;
                                } else {
                                    f9 = -1.0f;
                                }
                                float f213 = fMax2 / 2.0f;
                                float f214 = f19 - f213;
                                if (f9 < 0.0f) {
                                    f10 = f8;
                                } else {
                                    f10 = 0.0f;
                                }
                                f11 = f214 - f10;
                                float f215 = f213 + f19;
                                if (f9 >= 0.0f) {
                                    f8 = 0.0f;
                                }
                                f12 = f215 + f8;
                                float fMax9 = Math.max(0.0f, ((fMin * 0.18f) + 0.08f + (0.1f * f3) + (0.08f * fSin2) + (0.14f * fSin3)) * f6);
                                float f216 = f7 + fMax9;
                                float f217 = (f20 - f2) * 0.12f;
                                f13 = f216 + f217;
                                f14 = (fTextTop2 - fMax9) + f217;
                                if (f3 > 0.0f) {
                                    float fMax10 = Math.max(fMax3 * 2.7f, 0.36f * f6);
                                    float f218 = fMax10 / 2.0f;
                                    f11 += ((f19 - f218) - f11) * f3;
                                    f12 += ((f19 + f218) - f12) * f3;
                                    f13 += ((f20 - fMax10) - f13) * f3;
                                    f14 += (f20 - f14) * f3;
                                    fMax2 += (f218 - fMax2) * f3;
                                }
                                animationState.cursorRect.set(f11, f13, f12, f14);
                                if (fSqrt <= 0.5f) {
                                    z = true;
                                } else {
                                    z = true;
                                }
                                j2 = j;
                                fUpdateCursorBlink = updateCursorBlink(animationState, j2, z);
                                if (fUpdateCursorBlink > 0.004f) {
                                    animationState.cursorPaint.setAlpha(Math.round(Math.max(0.0f, Math.min(1.0f, fUpdateCursorBlink)) * 255.0f));
                                    canvas.drawRoundRect(animationState.cursorRect, fMax2, fMax2, animationState.cursorPaint);
                                }
                                if (Math.abs(f4 - animationState.cursorX) <= 0.5f) {
                                    z2 = true;
                                } else {
                                    z2 = true;
                                }
                                if (z2) {
                                    editText.postInvalidateOnAnimation();
                                    return;
                                } else {
                                    if (this.settings.cursorBlinkEnabled) {
                                        scheduleBlinkFrame(editText, animationState, j2);
                                        return;
                                    }
                                    return;
                                }
                            }
                            f7 = f5;
                            j = jCurrentTimeMillis;
                            fSin4 = 0.0f;
                            fMax = Math.max(fMax3, this.helper.dp(editText, Math.max(1, this.settings.liquidScaleFactor)));
                            if (this.settings.liquidCursorEnabled) {
                                fMin = Math.min(1.0f, animationState.cursorMotion / fMax);
                            } else {
                                fMin = 0.0f;
                            }
                            fDp = this.helper.dp(editText, this.settings.liquidScaleFactor) * ((0.7f * fSin4) + 1.0f);
                            if (this.settings.liquidCursorEnabled) {
                                fMin2 = Math.min(fDp, (animationState.cursorMotion * ((fSin4 * 0.28f) + 0.46f)) + (1.4f * fMax3 * f3) + (1.8f * fMax3 * fSin4));
                            } else {
                                fMin2 = 0.0f;
                            }
                            f8 = fMin2;
                            fMax2 = Math.max(fMax3 * 0.55f, ((((((0.22f * fMin) + 1.0f) + (0.28f * f3)) + (fSin2 * 0.1f)) + (fSin4 * 0.14f)) - (0.34f * fSin3)) * fMax3);
                            if (Math.abs(f17) > 0.1f) {
                                if (f17 > 0.0f) {
                                    f9 = 1.0f;
                                } else {
                                    f9 = -1.0f;
                                }
                            } else if (f4 >= f19) {
                                f9 = 1.0f;
                            } else {
                                f9 = -1.0f;
                            }
                            float f219 = fMax2 / 2.0f;
                            float f2110 = f19 - f219;
                            if (f9 < 0.0f) {
                                f10 = f8;
                            } else {
                                f10 = 0.0f;
                            }
                            f11 = f2110 - f10;
                            float f2111 = f219 + f19;
                            if (f9 >= 0.0f) {
                                f8 = 0.0f;
                            }
                            f12 = f2111 + f8;
                            float fMax11 = Math.max(0.0f, ((fMin * 0.18f) + 0.08f + (0.1f * f3) + (0.08f * fSin2) + (0.14f * fSin3)) * f6);
                            float f2112 = f7 + fMax11;
                            float f2113 = (f20 - f2) * 0.12f;
                            f13 = f2112 + f2113;
                            f14 = (fTextTop2 - fMax11) + f2113;
                            if (f3 > 0.0f) {
                                float fMax12 = Math.max(fMax3 * 2.7f, 0.36f * f6);
                                float f2114 = fMax12 / 2.0f;
                                f11 += ((f19 - f2114) - f11) * f3;
                                f12 += ((f19 + f2114) - f12) * f3;
                                f13 += ((f20 - fMax12) - f13) * f3;
                                f14 += (f20 - f14) * f3;
                                fMax2 += (f2114 - fMax2) * f3;
                            }
                            animationState.cursorRect.set(f11, f13, f12, f14);
                            if (fSqrt <= 0.5f) {
                                z = true;
                            } else {
                                z = true;
                            }
                            j2 = j;
                            fUpdateCursorBlink = updateCursorBlink(animationState, j2, z);
                            if (fUpdateCursorBlink > 0.004f) {
                                animationState.cursorPaint.setAlpha(Math.round(Math.max(0.0f, Math.min(1.0f, fUpdateCursorBlink)) * 255.0f));
                                canvas.drawRoundRect(animationState.cursorRect, fMax2, fMax2, animationState.cursorPaint);
                            }
                            if (Math.abs(f4 - animationState.cursorX) <= 0.5f) {
                                z2 = true;
                            } else {
                                z2 = true;
                            }
                            if (z2) {
                                editText.postInvalidateOnAnimation();
                                return;
                            } else {
                                if (this.settings.cursorBlinkEnabled) {
                                    scheduleBlinkFrame(editText, animationState, j2);
                                    return;
                                }
                                return;
                            }
                        }
                        f4 = paddingLeft;
                        fSin2 = 0.0f;
                        if (this.settings.liquidCursorEnabled) {
                            f5 = fTextTop;
                            if (animationState.backspacePulseStartTime > 0) {
                                fMin4 = Math.min(1.0f, (jCurrentTimeMillis - animationState.backspacePulseStartTime) / 190.0f);
                                f20 = f20;
                                f6 = f;
                                double d6 = fMin4;
                                Double.isNaN(d6);
                                fSin3 = (float) Math.sin(d6 * 3.141592653589793d);
                                if (fMin4 >= 1.0f) {
                                    animationState.backspacePulseStartTime = 0L;
                                    fSin3 = 0.0f;
                                }
                            }
                            if (this.settings.liquidCursorEnabled) {
                                f7 = f5;
                                if (animationState.selectionStretchStartTime > 0) {
                                    fMin3 = Math.min(1.0f, (jCurrentTimeMillis - animationState.selectionStretchStartTime) / 420.0f);
                                    j = jCurrentTimeMillis;
                                    double d7 = fMin3;
                                    Double.isNaN(d7);
                                    fSin4 = ((float) Math.sin(d7 * 3.141592653589793d)) * animationState.selectionStretchBoost;
                                    if (fMin3 >= 1.0f) {
                                        animationState.selectionStretchStartTime = 0L;
                                        animationState.selectionStretchBoost = 0.0f;
                                        fSin4 = 0.0f;
                                    }
                                }
                                fMax = Math.max(fMax3, this.helper.dp(editText, Math.max(1, this.settings.liquidScaleFactor)));
                                if (this.settings.liquidCursorEnabled) {
                                    fMin = Math.min(1.0f, animationState.cursorMotion / fMax);
                                } else {
                                    fMin = 0.0f;
                                }
                                fDp = this.helper.dp(editText, this.settings.liquidScaleFactor) * ((0.7f * fSin4) + 1.0f);
                                if (this.settings.liquidCursorEnabled) {
                                    fMin2 = Math.min(fDp, (animationState.cursorMotion * ((fSin4 * 0.28f) + 0.46f)) + (1.4f * fMax3 * f3) + (1.8f * fMax3 * fSin4));
                                } else {
                                    fMin2 = 0.0f;
                                }
                                f8 = fMin2;
                                fMax2 = Math.max(fMax3 * 0.55f, ((((((0.22f * fMin) + 1.0f) + (0.28f * f3)) + (fSin2 * 0.1f)) + (fSin4 * 0.14f)) - (0.34f * fSin3)) * fMax3);
                                if (Math.abs(f17) > 0.1f) {
                                    if (f17 > 0.0f) {
                                        f9 = 1.0f;
                                    } else {
                                        f9 = -1.0f;
                                    }
                                } else if (f4 >= f19) {
                                    f9 = 1.0f;
                                } else {
                                    f9 = -1.0f;
                                }
                                float f2115 = fMax2 / 2.0f;
                                float f2116 = f19 - f2115;
                                if (f9 < 0.0f) {
                                    f10 = f8;
                                } else {
                                    f10 = 0.0f;
                                }
                                f11 = f2116 - f10;
                                float f2117 = f2115 + f19;
                                if (f9 >= 0.0f) {
                                    f8 = 0.0f;
                                }
                                f12 = f2117 + f8;
                                float fMax13 = Math.max(0.0f, ((fMin * 0.18f) + 0.08f + (0.1f * f3) + (0.08f * fSin2) + (0.14f * fSin3)) * f6);
                                float f2118 = f7 + fMax13;
                                float f2119 = (f20 - f2) * 0.12f;
                                f13 = f2118 + f2119;
                                f14 = (fTextTop2 - fMax13) + f2119;
                                if (f3 > 0.0f) {
                                    float fMax14 = Math.max(fMax3 * 2.7f, 0.36f * f6);
                                    float f21110 = fMax14 / 2.0f;
                                    f11 += ((f19 - f21110) - f11) * f3;
                                    f12 += ((f19 + f21110) - f12) * f3;
                                    f13 += ((f20 - fMax14) - f13) * f3;
                                    f14 += (f20 - f14) * f3;
                                    fMax2 += (f21110 - fMax2) * f3;
                                }
                                animationState.cursorRect.set(f11, f13, f12, f14);
                                if (fSqrt <= 0.5f) {
                                    z = true;
                                } else {
                                    z = true;
                                }
                                j2 = j;
                                fUpdateCursorBlink = updateCursorBlink(animationState, j2, z);
                                if (fUpdateCursorBlink > 0.004f) {
                                    animationState.cursorPaint.setAlpha(Math.round(Math.max(0.0f, Math.min(1.0f, fUpdateCursorBlink)) * 255.0f));
                                    canvas.drawRoundRect(animationState.cursorRect, fMax2, fMax2, animationState.cursorPaint);
                                }
                                if (Math.abs(f4 - animationState.cursorX) <= 0.5f) {
                                    z2 = true;
                                } else {
                                    z2 = true;
                                }
                                if (z2) {
                                    editText.postInvalidateOnAnimation();
                                    return;
                                } else {
                                    if (this.settings.cursorBlinkEnabled) {
                                        scheduleBlinkFrame(editText, animationState, j2);
                                        return;
                                    }
                                    return;
                                }
                            }
                            f7 = f5;
                            j = jCurrentTimeMillis;
                            fSin4 = 0.0f;
                            fMax = Math.max(fMax3, this.helper.dp(editText, Math.max(1, this.settings.liquidScaleFactor)));
                            if (this.settings.liquidCursorEnabled) {
                                fMin = Math.min(1.0f, animationState.cursorMotion / fMax);
                            } else {
                                fMin = 0.0f;
                            }
                            fDp = this.helper.dp(editText, this.settings.liquidScaleFactor) * ((0.7f * fSin4) + 1.0f);
                            if (this.settings.liquidCursorEnabled) {
                                fMin2 = Math.min(fDp, (animationState.cursorMotion * ((fSin4 * 0.28f) + 0.46f)) + (1.4f * fMax3 * f3) + (1.8f * fMax3 * fSin4));
                            } else {
                                fMin2 = 0.0f;
                            }
                            f8 = fMin2;
                            fMax2 = Math.max(fMax3 * 0.55f, ((((((0.22f * fMin) + 1.0f) + (0.28f * f3)) + (fSin2 * 0.1f)) + (fSin4 * 0.14f)) - (0.34f * fSin3)) * fMax3);
                            if (Math.abs(f17) > 0.1f) {
                                if (f17 > 0.0f) {
                                    f9 = 1.0f;
                                } else {
                                    f9 = -1.0f;
                                }
                            } else if (f4 >= f19) {
                                f9 = 1.0f;
                            } else {
                                f9 = -1.0f;
                            }
                            float f21111 = fMax2 / 2.0f;
                            float f21112 = f19 - f21111;
                            if (f9 < 0.0f) {
                                f10 = f8;
                            } else {
                                f10 = 0.0f;
                            }
                            f11 = f21112 - f10;
                            float f21113 = f21111 + f19;
                            if (f9 >= 0.0f) {
                                f8 = 0.0f;
                            }
                            f12 = f21113 + f8;
                            float fMax15 = Math.max(0.0f, ((fMin * 0.18f) + 0.08f + (0.1f * f3) + (0.08f * fSin2) + (0.14f * fSin3)) * f6);
                            float f21114 = f7 + fMax15;
                            float f21115 = (f20 - f2) * 0.12f;
                            f13 = f21114 + f21115;
                            f14 = (fTextTop2 - fMax15) + f21115;
                            if (f3 > 0.0f) {
                                float fMax16 = Math.max(fMax3 * 2.7f, 0.36f * f6);
                                float f21116 = fMax16 / 2.0f;
                                f11 += ((f19 - f21116) - f11) * f3;
                                f12 += ((f19 + f21116) - f12) * f3;
                                f13 += ((f20 - fMax16) - f13) * f3;
                                f14 += (f20 - f14) * f3;
                                fMax2 += (f21116 - fMax2) * f3;
                            }
                            animationState.cursorRect.set(f11, f13, f12, f14);
                            if (fSqrt <= 0.5f) {
                                z = true;
                            } else {
                                z = true;
                            }
                            j2 = j;
                            fUpdateCursorBlink = updateCursorBlink(animationState, j2, z);
                            if (fUpdateCursorBlink > 0.004f) {
                                animationState.cursorPaint.setAlpha(Math.round(Math.max(0.0f, Math.min(1.0f, fUpdateCursorBlink)) * 255.0f));
                                canvas.drawRoundRect(animationState.cursorRect, fMax2, fMax2, animationState.cursorPaint);
                            }
                            if (Math.abs(f4 - animationState.cursorX) <= 0.5f) {
                                z2 = true;
                            } else {
                                z2 = true;
                            }
                            if (z2) {
                                editText.postInvalidateOnAnimation();
                                return;
                            } else {
                                if (this.settings.cursorBlinkEnabled) {
                                    scheduleBlinkFrame(editText, animationState, j2);
                                    return;
                                }
                                return;
                            }
                        }
                        f5 = fTextTop;
                        f6 = f;
                        fSin3 = 0.0f;
                        if (this.settings.liquidCursorEnabled) {
                            f7 = f5;
                            if (animationState.selectionStretchStartTime > 0) {
                                fMin3 = Math.min(1.0f, (jCurrentTimeMillis - animationState.selectionStretchStartTime) / 420.0f);
                                j = jCurrentTimeMillis;
                                double d8 = fMin3;
                                Double.isNaN(d8);
                                fSin4 = ((float) Math.sin(d8 * 3.141592653589793d)) * animationState.selectionStretchBoost;
                                if (fMin3 >= 1.0f) {
                                    animationState.selectionStretchStartTime = 0L;
                                    animationState.selectionStretchBoost = 0.0f;
                                    fSin4 = 0.0f;
                                }
                            }
                            fMax = Math.max(fMax3, this.helper.dp(editText, Math.max(1, this.settings.liquidScaleFactor)));
                            if (this.settings.liquidCursorEnabled) {
                                fMin = Math.min(1.0f, animationState.cursorMotion / fMax);
                            } else {
                                fMin = 0.0f;
                            }
                            fDp = this.helper.dp(editText, this.settings.liquidScaleFactor) * ((0.7f * fSin4) + 1.0f);
                            if (this.settings.liquidCursorEnabled) {
                                fMin2 = Math.min(fDp, (animationState.cursorMotion * ((fSin4 * 0.28f) + 0.46f)) + (1.4f * fMax3 * f3) + (1.8f * fMax3 * fSin4));
                            } else {
                                fMin2 = 0.0f;
                            }
                            f8 = fMin2;
                            fMax2 = Math.max(fMax3 * 0.55f, ((((((0.22f * fMin) + 1.0f) + (0.28f * f3)) + (fSin2 * 0.1f)) + (fSin4 * 0.14f)) - (0.34f * fSin3)) * fMax3);
                            if (Math.abs(f17) > 0.1f) {
                                if (f17 > 0.0f) {
                                    f9 = 1.0f;
                                } else {
                                    f9 = -1.0f;
                                }
                            } else if (f4 >= f19) {
                                f9 = 1.0f;
                            } else {
                                f9 = -1.0f;
                            }
                            float f21117 = fMax2 / 2.0f;
                            float f21118 = f19 - f21117;
                            if (f9 < 0.0f) {
                                f10 = f8;
                            } else {
                                f10 = 0.0f;
                            }
                            f11 = f21118 - f10;
                            float f21119 = f21117 + f19;
                            if (f9 >= 0.0f) {
                                f8 = 0.0f;
                            }
                            f12 = f21119 + f8;
                            float fMax17 = Math.max(0.0f, ((fMin * 0.18f) + 0.08f + (0.1f * f3) + (0.08f * fSin2) + (0.14f * fSin3)) * f6);
                            float f211110 = f7 + fMax17;
                            float f211111 = (f20 - f2) * 0.12f;
                            f13 = f211110 + f211111;
                            f14 = (fTextTop2 - fMax17) + f211111;
                            if (f3 > 0.0f) {
                                float fMax18 = Math.max(fMax3 * 2.7f, 0.36f * f6);
                                float f211112 = fMax18 / 2.0f;
                                f11 += ((f19 - f211112) - f11) * f3;
                                f12 += ((f19 + f211112) - f12) * f3;
                                f13 += ((f20 - fMax18) - f13) * f3;
                                f14 += (f20 - f14) * f3;
                                fMax2 += (f211112 - fMax2) * f3;
                            }
                            animationState.cursorRect.set(f11, f13, f12, f14);
                            if (fSqrt <= 0.5f) {
                                z = true;
                            } else {
                                z = true;
                            }
                            j2 = j;
                            fUpdateCursorBlink = updateCursorBlink(animationState, j2, z);
                            if (fUpdateCursorBlink > 0.004f) {
                                animationState.cursorPaint.setAlpha(Math.round(Math.max(0.0f, Math.min(1.0f, fUpdateCursorBlink)) * 255.0f));
                                canvas.drawRoundRect(animationState.cursorRect, fMax2, fMax2, animationState.cursorPaint);
                            }
                            if (Math.abs(f4 - animationState.cursorX) <= 0.5f) {
                                z2 = true;
                            } else {
                                z2 = true;
                            }
                            if (z2) {
                                editText.postInvalidateOnAnimation();
                                return;
                            } else {
                                if (this.settings.cursorBlinkEnabled) {
                                    scheduleBlinkFrame(editText, animationState, j2);
                                    return;
                                }
                                return;
                            }
                        }
                        f7 = f5;
                        j = jCurrentTimeMillis;
                        fSin4 = 0.0f;
                        fMax = Math.max(fMax3, this.helper.dp(editText, Math.max(1, this.settings.liquidScaleFactor)));
                        if (this.settings.liquidCursorEnabled) {
                            fMin = Math.min(1.0f, animationState.cursorMotion / fMax);
                        } else {
                            fMin = 0.0f;
                        }
                        fDp = this.helper.dp(editText, this.settings.liquidScaleFactor) * ((0.7f * fSin4) + 1.0f);
                        if (this.settings.liquidCursorEnabled) {
                            fMin2 = Math.min(fDp, (animationState.cursorMotion * ((fSin4 * 0.28f) + 0.46f)) + (1.4f * fMax3 * f3) + (1.8f * fMax3 * fSin4));
                        } else {
                            fMin2 = 0.0f;
                        }
                        f8 = fMin2;
                        fMax2 = Math.max(fMax3 * 0.55f, ((((((0.22f * fMin) + 1.0f) + (0.28f * f3)) + (fSin2 * 0.1f)) + (fSin4 * 0.14f)) - (0.34f * fSin3)) * fMax3);
                        if (Math.abs(f17) > 0.1f) {
                            if (f17 > 0.0f) {
                                f9 = 1.0f;
                            } else {
                                f9 = -1.0f;
                            }
                        } else if (f4 >= f19) {
                            f9 = 1.0f;
                        } else {
                            f9 = -1.0f;
                        }
                        float f211113 = fMax2 / 2.0f;
                        float f211114 = f19 - f211113;
                        if (f9 < 0.0f) {
                            f10 = f8;
                        } else {
                            f10 = 0.0f;
                        }
                        f11 = f211114 - f10;
                        float f211115 = f211113 + f19;
                        if (f9 >= 0.0f) {
                            f8 = 0.0f;
                        }
                        f12 = f211115 + f8;
                        float fMax19 = Math.max(0.0f, ((fMin * 0.18f) + 0.08f + (0.1f * f3) + (0.08f * fSin2) + (0.14f * fSin3)) * f6);
                        float f211116 = f7 + fMax19;
                        float f211117 = (f20 - f2) * 0.12f;
                        f13 = f211116 + f211117;
                        f14 = (fTextTop2 - fMax19) + f211117;
                        if (f3 > 0.0f) {
                            float fMax110 = Math.max(fMax3 * 2.7f, 0.36f * f6);
                            float f211118 = fMax110 / 2.0f;
                            f11 += ((f19 - f211118) - f11) * f3;
                            f12 += ((f19 + f211118) - f12) * f3;
                            f13 += ((f20 - fMax110) - f13) * f3;
                            f14 += (f20 - f14) * f3;
                            fMax2 += (f211118 - fMax2) * f3;
                        }
                        animationState.cursorRect.set(f11, f13, f12, f14);
                        if (fSqrt <= 0.5f) {
                            z = true;
                        } else {
                            z = true;
                        }
                        j2 = j;
                        fUpdateCursorBlink = updateCursorBlink(animationState, j2, z);
                        if (fUpdateCursorBlink > 0.004f) {
                            animationState.cursorPaint.setAlpha(Math.round(Math.max(0.0f, Math.min(1.0f, fUpdateCursorBlink)) * 255.0f));
                            canvas.drawRoundRect(animationState.cursorRect, fMax2, fMax2, animationState.cursorPaint);
                        }
                        if (Math.abs(f4 - animationState.cursorX) <= 0.5f) {
                            z2 = true;
                        } else {
                            z2 = true;
                        }
                        if (z2) {
                            editText.postInvalidateOnAnimation();
                            return;
                        } else {
                            if (this.settings.cursorBlinkEnabled) {
                                scheduleBlinkFrame(editText, animationState, j2);
                                return;
                            }
                            return;
                        }
                    }
                    f2 = f15;
                    fSin = 0.0f;
                    if (this.settings.liquidCursorEnabled) {
                        f3 = fSin;
                    } else {
                        f3 = fSin;
                        if (animationState.enterDiveStartTime > 0) {
                            fMin5 = Math.min(1.0f, (jCurrentTimeMillis - animationState.enterDiveStartTime) / 340.0f);
                            f4 = paddingLeft;
                            double d9 = fMin5;
                            Double.isNaN(d9);
                            fSin2 = (float) Math.sin(d9 * 3.141592653589793d);
                            f20 += f * 0.28f * fSin2;
                            if (fMin5 >= 1.0f) {
                                animationState.enterDiveStartTime = 0L;
                                fSin2 = 0.0f;
                            }
                        }
                        if (this.settings.liquidCursorEnabled) {
                            f5 = fTextTop;
                            if (animationState.backspacePulseStartTime > 0) {
                                fMin4 = Math.min(1.0f, (jCurrentTimeMillis - animationState.backspacePulseStartTime) / 190.0f);
                                f20 = f20;
                                f6 = f;
                                double d10 = fMin4;
                                Double.isNaN(d10);
                                fSin3 = (float) Math.sin(d10 * 3.141592653589793d);
                                if (fMin4 >= 1.0f) {
                                    animationState.backspacePulseStartTime = 0L;
                                    fSin3 = 0.0f;
                                }
                            }
                            if (this.settings.liquidCursorEnabled) {
                                f7 = f5;
                                if (animationState.selectionStretchStartTime > 0) {
                                    fMin3 = Math.min(1.0f, (jCurrentTimeMillis - animationState.selectionStretchStartTime) / 420.0f);
                                    j = jCurrentTimeMillis;
                                    double d11 = fMin3;
                                    Double.isNaN(d11);
                                    fSin4 = ((float) Math.sin(d11 * 3.141592653589793d)) * animationState.selectionStretchBoost;
                                    if (fMin3 >= 1.0f) {
                                        animationState.selectionStretchStartTime = 0L;
                                        animationState.selectionStretchBoost = 0.0f;
                                        fSin4 = 0.0f;
                                    }
                                }
                                fMax = Math.max(fMax3, this.helper.dp(editText, Math.max(1, this.settings.liquidScaleFactor)));
                                if (this.settings.liquidCursorEnabled) {
                                    fMin = Math.min(1.0f, animationState.cursorMotion / fMax);
                                } else {
                                    fMin = 0.0f;
                                }
                                fDp = this.helper.dp(editText, this.settings.liquidScaleFactor) * ((0.7f * fSin4) + 1.0f);
                                if (this.settings.liquidCursorEnabled) {
                                    fMin2 = Math.min(fDp, (animationState.cursorMotion * ((fSin4 * 0.28f) + 0.46f)) + (1.4f * fMax3 * f3) + (1.8f * fMax3 * fSin4));
                                } else {
                                    fMin2 = 0.0f;
                                }
                                f8 = fMin2;
                                fMax2 = Math.max(fMax3 * 0.55f, ((((((0.22f * fMin) + 1.0f) + (0.28f * f3)) + (fSin2 * 0.1f)) + (fSin4 * 0.14f)) - (0.34f * fSin3)) * fMax3);
                                if (Math.abs(f17) > 0.1f) {
                                    if (f17 > 0.0f) {
                                        f9 = 1.0f;
                                    } else {
                                        f9 = -1.0f;
                                    }
                                } else if (f4 >= f19) {
                                    f9 = 1.0f;
                                } else {
                                    f9 = -1.0f;
                                }
                                float f211119 = fMax2 / 2.0f;
                                float f2111110 = f19 - f211119;
                                if (f9 < 0.0f) {
                                    f10 = f8;
                                } else {
                                    f10 = 0.0f;
                                }
                                f11 = f2111110 - f10;
                                float f2111111 = f211119 + f19;
                                if (f9 >= 0.0f) {
                                    f8 = 0.0f;
                                }
                                f12 = f2111111 + f8;
                                float fMax111 = Math.max(0.0f, ((fMin * 0.18f) + 0.08f + (0.1f * f3) + (0.08f * fSin2) + (0.14f * fSin3)) * f6);
                                float f2111112 = f7 + fMax111;
                                float f2111113 = (f20 - f2) * 0.12f;
                                f13 = f2111112 + f2111113;
                                f14 = (fTextTop2 - fMax111) + f2111113;
                                if (f3 > 0.0f) {
                                    float fMax112 = Math.max(fMax3 * 2.7f, 0.36f * f6);
                                    float f2111114 = fMax112 / 2.0f;
                                    f11 += ((f19 - f2111114) - f11) * f3;
                                    f12 += ((f19 + f2111114) - f12) * f3;
                                    f13 += ((f20 - fMax112) - f13) * f3;
                                    f14 += (f20 - f14) * f3;
                                    fMax2 += (f2111114 - fMax2) * f3;
                                }
                                animationState.cursorRect.set(f11, f13, f12, f14);
                                if (fSqrt <= 0.5f) {
                                    z = true;
                                } else {
                                    z = true;
                                }
                                j2 = j;
                                fUpdateCursorBlink = updateCursorBlink(animationState, j2, z);
                                if (fUpdateCursorBlink > 0.004f) {
                                    animationState.cursorPaint.setAlpha(Math.round(Math.max(0.0f, Math.min(1.0f, fUpdateCursorBlink)) * 255.0f));
                                    canvas.drawRoundRect(animationState.cursorRect, fMax2, fMax2, animationState.cursorPaint);
                                }
                                if (Math.abs(f4 - animationState.cursorX) <= 0.5f) {
                                    z2 = true;
                                } else {
                                    z2 = true;
                                }
                                if (z2) {
                                    editText.postInvalidateOnAnimation();
                                    return;
                                } else {
                                    if (this.settings.cursorBlinkEnabled) {
                                        scheduleBlinkFrame(editText, animationState, j2);
                                        return;
                                    }
                                    return;
                                }
                            }
                            f7 = f5;
                            j = jCurrentTimeMillis;
                            fSin4 = 0.0f;
                            fMax = Math.max(fMax3, this.helper.dp(editText, Math.max(1, this.settings.liquidScaleFactor)));
                            if (this.settings.liquidCursorEnabled) {
                                fMin = Math.min(1.0f, animationState.cursorMotion / fMax);
                            } else {
                                fMin = 0.0f;
                            }
                            fDp = this.helper.dp(editText, this.settings.liquidScaleFactor) * ((0.7f * fSin4) + 1.0f);
                            if (this.settings.liquidCursorEnabled) {
                                fMin2 = Math.min(fDp, (animationState.cursorMotion * ((fSin4 * 0.28f) + 0.46f)) + (1.4f * fMax3 * f3) + (1.8f * fMax3 * fSin4));
                            } else {
                                fMin2 = 0.0f;
                            }
                            f8 = fMin2;
                            fMax2 = Math.max(fMax3 * 0.55f, ((((((0.22f * fMin) + 1.0f) + (0.28f * f3)) + (fSin2 * 0.1f)) + (fSin4 * 0.14f)) - (0.34f * fSin3)) * fMax3);
                            if (Math.abs(f17) > 0.1f) {
                                if (f17 > 0.0f) {
                                    f9 = 1.0f;
                                } else {
                                    f9 = -1.0f;
                                }
                            } else if (f4 >= f19) {
                                f9 = 1.0f;
                            } else {
                                f9 = -1.0f;
                            }
                            float f2111115 = fMax2 / 2.0f;
                            float f2111116 = f19 - f2111115;
                            if (f9 < 0.0f) {
                                f10 = f8;
                            } else {
                                f10 = 0.0f;
                            }
                            f11 = f2111116 - f10;
                            float f2111117 = f2111115 + f19;
                            if (f9 >= 0.0f) {
                                f8 = 0.0f;
                            }
                            f12 = f2111117 + f8;
                            float fMax113 = Math.max(0.0f, ((fMin * 0.18f) + 0.08f + (0.1f * f3) + (0.08f * fSin2) + (0.14f * fSin3)) * f6);
                            float f2111118 = f7 + fMax113;
                            float f2111119 = (f20 - f2) * 0.12f;
                            f13 = f2111118 + f2111119;
                            f14 = (fTextTop2 - fMax113) + f2111119;
                            if (f3 > 0.0f) {
                                float fMax114 = Math.max(fMax3 * 2.7f, 0.36f * f6);
                                float f21111110 = fMax114 / 2.0f;
                                f11 += ((f19 - f21111110) - f11) * f3;
                                f12 += ((f19 + f21111110) - f12) * f3;
                                f13 += ((f20 - fMax114) - f13) * f3;
                                f14 += (f20 - f14) * f3;
                                fMax2 += (f21111110 - fMax2) * f3;
                            }
                            animationState.cursorRect.set(f11, f13, f12, f14);
                            if (fSqrt <= 0.5f) {
                                z = true;
                            } else {
                                z = true;
                            }
                            j2 = j;
                            fUpdateCursorBlink = updateCursorBlink(animationState, j2, z);
                            if (fUpdateCursorBlink > 0.004f) {
                                animationState.cursorPaint.setAlpha(Math.round(Math.max(0.0f, Math.min(1.0f, fUpdateCursorBlink)) * 255.0f));
                                canvas.drawRoundRect(animationState.cursorRect, fMax2, fMax2, animationState.cursorPaint);
                            }
                            if (Math.abs(f4 - animationState.cursorX) <= 0.5f) {
                                z2 = true;
                            } else {
                                z2 = true;
                            }
                            if (z2) {
                                editText.postInvalidateOnAnimation();
                                return;
                            } else {
                                if (this.settings.cursorBlinkEnabled) {
                                    scheduleBlinkFrame(editText, animationState, j2);
                                    return;
                                }
                                return;
                            }
                        }
                        f5 = fTextTop;
                        f6 = f;
                        fSin3 = 0.0f;
                        if (this.settings.liquidCursorEnabled) {
                            f7 = f5;
                            if (animationState.selectionStretchStartTime > 0) {
                                fMin3 = Math.min(1.0f, (jCurrentTimeMillis - animationState.selectionStretchStartTime) / 420.0f);
                                j = jCurrentTimeMillis;
                                double d12 = fMin3;
                                Double.isNaN(d12);
                                fSin4 = ((float) Math.sin(d12 * 3.141592653589793d)) * animationState.selectionStretchBoost;
                                if (fMin3 >= 1.0f) {
                                    animationState.selectionStretchStartTime = 0L;
                                    animationState.selectionStretchBoost = 0.0f;
                                    fSin4 = 0.0f;
                                }
                            }
                            fMax = Math.max(fMax3, this.helper.dp(editText, Math.max(1, this.settings.liquidScaleFactor)));
                            if (this.settings.liquidCursorEnabled) {
                                fMin = Math.min(1.0f, animationState.cursorMotion / fMax);
                            } else {
                                fMin = 0.0f;
                            }
                            fDp = this.helper.dp(editText, this.settings.liquidScaleFactor) * ((0.7f * fSin4) + 1.0f);
                            if (this.settings.liquidCursorEnabled) {
                                fMin2 = Math.min(fDp, (animationState.cursorMotion * ((fSin4 * 0.28f) + 0.46f)) + (1.4f * fMax3 * f3) + (1.8f * fMax3 * fSin4));
                            } else {
                                fMin2 = 0.0f;
                            }
                            f8 = fMin2;
                            fMax2 = Math.max(fMax3 * 0.55f, ((((((0.22f * fMin) + 1.0f) + (0.28f * f3)) + (fSin2 * 0.1f)) + (fSin4 * 0.14f)) - (0.34f * fSin3)) * fMax3);
                            if (Math.abs(f17) > 0.1f) {
                                if (f17 > 0.0f) {
                                    f9 = 1.0f;
                                } else {
                                    f9 = -1.0f;
                                }
                            } else if (f4 >= f19) {
                                f9 = 1.0f;
                            } else {
                                f9 = -1.0f;
                            }
                            float f21111111 = fMax2 / 2.0f;
                            float f21111112 = f19 - f21111111;
                            if (f9 < 0.0f) {
                                f10 = f8;
                            } else {
                                f10 = 0.0f;
                            }
                            f11 = f21111112 - f10;
                            float f21111113 = f21111111 + f19;
                            if (f9 >= 0.0f) {
                                f8 = 0.0f;
                            }
                            f12 = f21111113 + f8;
                            float fMax115 = Math.max(0.0f, ((fMin * 0.18f) + 0.08f + (0.1f * f3) + (0.08f * fSin2) + (0.14f * fSin3)) * f6);
                            float f21111114 = f7 + fMax115;
                            float f21111115 = (f20 - f2) * 0.12f;
                            f13 = f21111114 + f21111115;
                            f14 = (fTextTop2 - fMax115) + f21111115;
                            if (f3 > 0.0f) {
                                float fMax116 = Math.max(fMax3 * 2.7f, 0.36f * f6);
                                float f21111116 = fMax116 / 2.0f;
                                f11 += ((f19 - f21111116) - f11) * f3;
                                f12 += ((f19 + f21111116) - f12) * f3;
                                f13 += ((f20 - fMax116) - f13) * f3;
                                f14 += (f20 - f14) * f3;
                                fMax2 += (f21111116 - fMax2) * f3;
                            }
                            animationState.cursorRect.set(f11, f13, f12, f14);
                            if (fSqrt <= 0.5f) {
                                z = true;
                            } else {
                                z = true;
                            }
                            j2 = j;
                            fUpdateCursorBlink = updateCursorBlink(animationState, j2, z);
                            if (fUpdateCursorBlink > 0.004f) {
                                animationState.cursorPaint.setAlpha(Math.round(Math.max(0.0f, Math.min(1.0f, fUpdateCursorBlink)) * 255.0f));
                                canvas.drawRoundRect(animationState.cursorRect, fMax2, fMax2, animationState.cursorPaint);
                            }
                            if (Math.abs(f4 - animationState.cursorX) <= 0.5f) {
                                z2 = true;
                            } else {
                                z2 = true;
                            }
                            if (z2) {
                                editText.postInvalidateOnAnimation();
                                return;
                            } else {
                                if (this.settings.cursorBlinkEnabled) {
                                    scheduleBlinkFrame(editText, animationState, j2);
                                    return;
                                }
                                return;
                            }
                        }
                        f7 = f5;
                        j = jCurrentTimeMillis;
                        fSin4 = 0.0f;
                        fMax = Math.max(fMax3, this.helper.dp(editText, Math.max(1, this.settings.liquidScaleFactor)));
                        if (this.settings.liquidCursorEnabled) {
                            fMin = Math.min(1.0f, animationState.cursorMotion / fMax);
                        } else {
                            fMin = 0.0f;
                        }
                        fDp = this.helper.dp(editText, this.settings.liquidScaleFactor) * ((0.7f * fSin4) + 1.0f);
                        if (this.settings.liquidCursorEnabled) {
                            fMin2 = Math.min(fDp, (animationState.cursorMotion * ((fSin4 * 0.28f) + 0.46f)) + (1.4f * fMax3 * f3) + (1.8f * fMax3 * fSin4));
                        } else {
                            fMin2 = 0.0f;
                        }
                        f8 = fMin2;
                        fMax2 = Math.max(fMax3 * 0.55f, ((((((0.22f * fMin) + 1.0f) + (0.28f * f3)) + (fSin2 * 0.1f)) + (fSin4 * 0.14f)) - (0.34f * fSin3)) * fMax3);
                        if (Math.abs(f17) > 0.1f) {
                            if (f17 > 0.0f) {
                                f9 = 1.0f;
                            } else {
                                f9 = -1.0f;
                            }
                        } else if (f4 >= f19) {
                            f9 = 1.0f;
                        } else {
                            f9 = -1.0f;
                        }
                        float f21111117 = fMax2 / 2.0f;
                        float f21111118 = f19 - f21111117;
                        if (f9 < 0.0f) {
                            f10 = f8;
                        } else {
                            f10 = 0.0f;
                        }
                        f11 = f21111118 - f10;
                        float f21111119 = f21111117 + f19;
                        if (f9 >= 0.0f) {
                            f8 = 0.0f;
                        }
                        f12 = f21111119 + f8;
                        float fMax117 = Math.max(0.0f, ((fMin * 0.18f) + 0.08f + (0.1f * f3) + (0.08f * fSin2) + (0.14f * fSin3)) * f6);
                        float f211111110 = f7 + fMax117;
                        float f211111111 = (f20 - f2) * 0.12f;
                        f13 = f211111110 + f211111111;
                        f14 = (fTextTop2 - fMax117) + f211111111;
                        if (f3 > 0.0f) {
                            float fMax118 = Math.max(fMax3 * 2.7f, 0.36f * f6);
                            float f211111112 = fMax118 / 2.0f;
                            f11 += ((f19 - f211111112) - f11) * f3;
                            f12 += ((f19 + f211111112) - f12) * f3;
                            f13 += ((f20 - fMax118) - f13) * f3;
                            f14 += (f20 - f14) * f3;
                            fMax2 += (f211111112 - fMax2) * f3;
                        }
                        animationState.cursorRect.set(f11, f13, f12, f14);
                        if (fSqrt <= 0.5f) {
                            z = true;
                        } else {
                            z = true;
                        }
                        j2 = j;
                        fUpdateCursorBlink = updateCursorBlink(animationState, j2, z);
                        if (fUpdateCursorBlink > 0.004f) {
                            animationState.cursorPaint.setAlpha(Math.round(Math.max(0.0f, Math.min(1.0f, fUpdateCursorBlink)) * 255.0f));
                            canvas.drawRoundRect(animationState.cursorRect, fMax2, fMax2, animationState.cursorPaint);
                        }
                        if (Math.abs(f4 - animationState.cursorX) <= 0.5f) {
                            z2 = true;
                        } else {
                            z2 = true;
                        }
                        if (z2) {
                            editText.postInvalidateOnAnimation();
                            return;
                        } else {
                            if (this.settings.cursorBlinkEnabled) {
                                scheduleBlinkFrame(editText, animationState, j2);
                                return;
                            }
                            return;
                        }
                    }
                    f4 = paddingLeft;
                    fSin2 = 0.0f;
                    if (this.settings.liquidCursorEnabled) {
                        f5 = fTextTop;
                        if (animationState.backspacePulseStartTime > 0) {
                            fMin4 = Math.min(1.0f, (jCurrentTimeMillis - animationState.backspacePulseStartTime) / 190.0f);
                            f20 = f20;
                            f6 = f;
                            double d13 = fMin4;
                            Double.isNaN(d13);
                            fSin3 = (float) Math.sin(d13 * 3.141592653589793d);
                            if (fMin4 >= 1.0f) {
                                animationState.backspacePulseStartTime = 0L;
                                fSin3 = 0.0f;
                            }
                        }
                        if (this.settings.liquidCursorEnabled) {
                            f7 = f5;
                            if (animationState.selectionStretchStartTime > 0) {
                                fMin3 = Math.min(1.0f, (jCurrentTimeMillis - animationState.selectionStretchStartTime) / 420.0f);
                                j = jCurrentTimeMillis;
                                double d14 = fMin3;
                                Double.isNaN(d14);
                                fSin4 = ((float) Math.sin(d14 * 3.141592653589793d)) * animationState.selectionStretchBoost;
                                if (fMin3 >= 1.0f) {
                                    animationState.selectionStretchStartTime = 0L;
                                    animationState.selectionStretchBoost = 0.0f;
                                    fSin4 = 0.0f;
                                }
                            }
                            fMax = Math.max(fMax3, this.helper.dp(editText, Math.max(1, this.settings.liquidScaleFactor)));
                            if (this.settings.liquidCursorEnabled) {
                                fMin = Math.min(1.0f, animationState.cursorMotion / fMax);
                            } else {
                                fMin = 0.0f;
                            }
                            fDp = this.helper.dp(editText, this.settings.liquidScaleFactor) * ((0.7f * fSin4) + 1.0f);
                            if (this.settings.liquidCursorEnabled) {
                                fMin2 = Math.min(fDp, (animationState.cursorMotion * ((fSin4 * 0.28f) + 0.46f)) + (1.4f * fMax3 * f3) + (1.8f * fMax3 * fSin4));
                            } else {
                                fMin2 = 0.0f;
                            }
                            f8 = fMin2;
                            fMax2 = Math.max(fMax3 * 0.55f, ((((((0.22f * fMin) + 1.0f) + (0.28f * f3)) + (fSin2 * 0.1f)) + (fSin4 * 0.14f)) - (0.34f * fSin3)) * fMax3);
                            if (Math.abs(f17) > 0.1f) {
                                if (f17 > 0.0f) {
                                    f9 = 1.0f;
                                } else {
                                    f9 = -1.0f;
                                }
                            } else if (f4 >= f19) {
                                f9 = 1.0f;
                            } else {
                                f9 = -1.0f;
                            }
                            float f211111113 = fMax2 / 2.0f;
                            float f211111114 = f19 - f211111113;
                            if (f9 < 0.0f) {
                                f10 = f8;
                            } else {
                                f10 = 0.0f;
                            }
                            f11 = f211111114 - f10;
                            float f211111115 = f211111113 + f19;
                            if (f9 >= 0.0f) {
                                f8 = 0.0f;
                            }
                            f12 = f211111115 + f8;
                            float fMax119 = Math.max(0.0f, ((fMin * 0.18f) + 0.08f + (0.1f * f3) + (0.08f * fSin2) + (0.14f * fSin3)) * f6);
                            float f211111116 = f7 + fMax119;
                            float f211111117 = (f20 - f2) * 0.12f;
                            f13 = f211111116 + f211111117;
                            f14 = (fTextTop2 - fMax119) + f211111117;
                            if (f3 > 0.0f) {
                                float fMax1110 = Math.max(fMax3 * 2.7f, 0.36f * f6);
                                float f211111118 = fMax1110 / 2.0f;
                                f11 += ((f19 - f211111118) - f11) * f3;
                                f12 += ((f19 + f211111118) - f12) * f3;
                                f13 += ((f20 - fMax1110) - f13) * f3;
                                f14 += (f20 - f14) * f3;
                                fMax2 += (f211111118 - fMax2) * f3;
                            }
                            animationState.cursorRect.set(f11, f13, f12, f14);
                            if (fSqrt <= 0.5f) {
                                z = true;
                            } else {
                                z = true;
                            }
                            j2 = j;
                            fUpdateCursorBlink = updateCursorBlink(animationState, j2, z);
                            if (fUpdateCursorBlink > 0.004f) {
                                animationState.cursorPaint.setAlpha(Math.round(Math.max(0.0f, Math.min(1.0f, fUpdateCursorBlink)) * 255.0f));
                                canvas.drawRoundRect(animationState.cursorRect, fMax2, fMax2, animationState.cursorPaint);
                            }
                            if (Math.abs(f4 - animationState.cursorX) <= 0.5f) {
                                z2 = true;
                            } else {
                                z2 = true;
                            }
                            if (z2) {
                                editText.postInvalidateOnAnimation();
                                return;
                            } else {
                                if (this.settings.cursorBlinkEnabled) {
                                    scheduleBlinkFrame(editText, animationState, j2);
                                    return;
                                }
                                return;
                            }
                        }
                        f7 = f5;
                        j = jCurrentTimeMillis;
                        fSin4 = 0.0f;
                        fMax = Math.max(fMax3, this.helper.dp(editText, Math.max(1, this.settings.liquidScaleFactor)));
                        if (this.settings.liquidCursorEnabled) {
                            fMin = Math.min(1.0f, animationState.cursorMotion / fMax);
                        } else {
                            fMin = 0.0f;
                        }
                        fDp = this.helper.dp(editText, this.settings.liquidScaleFactor) * ((0.7f * fSin4) + 1.0f);
                        if (this.settings.liquidCursorEnabled) {
                            fMin2 = Math.min(fDp, (animationState.cursorMotion * ((fSin4 * 0.28f) + 0.46f)) + (1.4f * fMax3 * f3) + (1.8f * fMax3 * fSin4));
                        } else {
                            fMin2 = 0.0f;
                        }
                        f8 = fMin2;
                        fMax2 = Math.max(fMax3 * 0.55f, ((((((0.22f * fMin) + 1.0f) + (0.28f * f3)) + (fSin2 * 0.1f)) + (fSin4 * 0.14f)) - (0.34f * fSin3)) * fMax3);
                        if (Math.abs(f17) > 0.1f) {
                            if (f17 > 0.0f) {
                                f9 = 1.0f;
                            } else {
                                f9 = -1.0f;
                            }
                        } else if (f4 >= f19) {
                            f9 = 1.0f;
                        } else {
                            f9 = -1.0f;
                        }
                        float f211111119 = fMax2 / 2.0f;
                        float f2111111110 = f19 - f211111119;
                        if (f9 < 0.0f) {
                            f10 = f8;
                        } else {
                            f10 = 0.0f;
                        }
                        f11 = f2111111110 - f10;
                        float f2111111111 = f211111119 + f19;
                        if (f9 >= 0.0f) {
                            f8 = 0.0f;
                        }
                        f12 = f2111111111 + f8;
                        float fMax1111 = Math.max(0.0f, ((fMin * 0.18f) + 0.08f + (0.1f * f3) + (0.08f * fSin2) + (0.14f * fSin3)) * f6);
                        float f2111111112 = f7 + fMax1111;
                        float f2111111113 = (f20 - f2) * 0.12f;
                        f13 = f2111111112 + f2111111113;
                        f14 = (fTextTop2 - fMax1111) + f2111111113;
                        if (f3 > 0.0f) {
                            float fMax1112 = Math.max(fMax3 * 2.7f, 0.36f * f6);
                            float f2111111114 = fMax1112 / 2.0f;
                            f11 += ((f19 - f2111111114) - f11) * f3;
                            f12 += ((f19 + f2111111114) - f12) * f3;
                            f13 += ((f20 - fMax1112) - f13) * f3;
                            f14 += (f20 - f14) * f3;
                            fMax2 += (f2111111114 - fMax2) * f3;
                        }
                        animationState.cursorRect.set(f11, f13, f12, f14);
                        if (fSqrt <= 0.5f) {
                            z = true;
                        } else {
                            z = true;
                        }
                        j2 = j;
                        fUpdateCursorBlink = updateCursorBlink(animationState, j2, z);
                        if (fUpdateCursorBlink > 0.004f) {
                            animationState.cursorPaint.setAlpha(Math.round(Math.max(0.0f, Math.min(1.0f, fUpdateCursorBlink)) * 255.0f));
                            canvas.drawRoundRect(animationState.cursorRect, fMax2, fMax2, animationState.cursorPaint);
                        }
                        if (Math.abs(f4 - animationState.cursorX) <= 0.5f) {
                            z2 = true;
                        } else {
                            z2 = true;
                        }
                        if (z2) {
                            editText.postInvalidateOnAnimation();
                            return;
                        } else {
                            if (this.settings.cursorBlinkEnabled) {
                                scheduleBlinkFrame(editText, animationState, j2);
                                return;
                            }
                            return;
                        }
                    }
                    f5 = fTextTop;
                    f6 = f;
                    fSin3 = 0.0f;
                    if (this.settings.liquidCursorEnabled) {
                        f7 = f5;
                        if (animationState.selectionStretchStartTime > 0) {
                            fMin3 = Math.min(1.0f, (jCurrentTimeMillis - animationState.selectionStretchStartTime) / 420.0f);
                            j = jCurrentTimeMillis;
                            double d15 = fMin3;
                            Double.isNaN(d15);
                            fSin4 = ((float) Math.sin(d15 * 3.141592653589793d)) * animationState.selectionStretchBoost;
                            if (fMin3 >= 1.0f) {
                                animationState.selectionStretchStartTime = 0L;
                                animationState.selectionStretchBoost = 0.0f;
                                fSin4 = 0.0f;
                            }
                        }
                        fMax = Math.max(fMax3, this.helper.dp(editText, Math.max(1, this.settings.liquidScaleFactor)));
                        if (this.settings.liquidCursorEnabled) {
                            fMin = Math.min(1.0f, animationState.cursorMotion / fMax);
                        } else {
                            fMin = 0.0f;
                        }
                        fDp = this.helper.dp(editText, this.settings.liquidScaleFactor) * ((0.7f * fSin4) + 1.0f);
                        if (this.settings.liquidCursorEnabled) {
                            fMin2 = Math.min(fDp, (animationState.cursorMotion * ((fSin4 * 0.28f) + 0.46f)) + (1.4f * fMax3 * f3) + (1.8f * fMax3 * fSin4));
                        } else {
                            fMin2 = 0.0f;
                        }
                        f8 = fMin2;
                        fMax2 = Math.max(fMax3 * 0.55f, ((((((0.22f * fMin) + 1.0f) + (0.28f * f3)) + (fSin2 * 0.1f)) + (fSin4 * 0.14f)) - (0.34f * fSin3)) * fMax3);
                        if (Math.abs(f17) > 0.1f) {
                            if (f17 > 0.0f) {
                                f9 = 1.0f;
                            } else {
                                f9 = -1.0f;
                            }
                        } else if (f4 >= f19) {
                            f9 = 1.0f;
                        } else {
                            f9 = -1.0f;
                        }
                        float f2111111115 = fMax2 / 2.0f;
                        float f2111111116 = f19 - f2111111115;
                        if (f9 < 0.0f) {
                            f10 = f8;
                        } else {
                            f10 = 0.0f;
                        }
                        f11 = f2111111116 - f10;
                        float f2111111117 = f2111111115 + f19;
                        if (f9 >= 0.0f) {
                            f8 = 0.0f;
                        }
                        f12 = f2111111117 + f8;
                        float fMax1113 = Math.max(0.0f, ((fMin * 0.18f) + 0.08f + (0.1f * f3) + (0.08f * fSin2) + (0.14f * fSin3)) * f6);
                        float f2111111118 = f7 + fMax1113;
                        float f2111111119 = (f20 - f2) * 0.12f;
                        f13 = f2111111118 + f2111111119;
                        f14 = (fTextTop2 - fMax1113) + f2111111119;
                        if (f3 > 0.0f) {
                            float fMax1114 = Math.max(fMax3 * 2.7f, 0.36f * f6);
                            float f21111111110 = fMax1114 / 2.0f;
                            f11 += ((f19 - f21111111110) - f11) * f3;
                            f12 += ((f19 + f21111111110) - f12) * f3;
                            f13 += ((f20 - fMax1114) - f13) * f3;
                            f14 += (f20 - f14) * f3;
                            fMax2 += (f21111111110 - fMax2) * f3;
                        }
                        animationState.cursorRect.set(f11, f13, f12, f14);
                        if (fSqrt <= 0.5f) {
                            z = true;
                        } else {
                            z = true;
                        }
                        j2 = j;
                        fUpdateCursorBlink = updateCursorBlink(animationState, j2, z);
                        if (fUpdateCursorBlink > 0.004f) {
                            animationState.cursorPaint.setAlpha(Math.round(Math.max(0.0f, Math.min(1.0f, fUpdateCursorBlink)) * 255.0f));
                            canvas.drawRoundRect(animationState.cursorRect, fMax2, fMax2, animationState.cursorPaint);
                        }
                        if (Math.abs(f4 - animationState.cursorX) <= 0.5f) {
                            z2 = true;
                        } else {
                            z2 = true;
                        }
                        if (z2) {
                            editText.postInvalidateOnAnimation();
                            return;
                        } else {
                            if (this.settings.cursorBlinkEnabled) {
                                scheduleBlinkFrame(editText, animationState, j2);
                                return;
                            }
                            return;
                        }
                    }
                    f7 = f5;
                    j = jCurrentTimeMillis;
                    fSin4 = 0.0f;
                    fMax = Math.max(fMax3, this.helper.dp(editText, Math.max(1, this.settings.liquidScaleFactor)));
                    if (this.settings.liquidCursorEnabled) {
                        fMin = Math.min(1.0f, animationState.cursorMotion / fMax);
                    } else {
                        fMin = 0.0f;
                    }
                    fDp = this.helper.dp(editText, this.settings.liquidScaleFactor) * ((0.7f * fSin4) + 1.0f);
                    if (this.settings.liquidCursorEnabled) {
                        fMin2 = Math.min(fDp, (animationState.cursorMotion * ((fSin4 * 0.28f) + 0.46f)) + (1.4f * fMax3 * f3) + (1.8f * fMax3 * fSin4));
                    } else {
                        fMin2 = 0.0f;
                    }
                    f8 = fMin2;
                    fMax2 = Math.max(fMax3 * 0.55f, ((((((0.22f * fMin) + 1.0f) + (0.28f * f3)) + (fSin2 * 0.1f)) + (fSin4 * 0.14f)) - (0.34f * fSin3)) * fMax3);
                    if (Math.abs(f17) > 0.1f) {
                        if (f17 > 0.0f) {
                            f9 = 1.0f;
                        } else {
                            f9 = -1.0f;
                        }
                    } else if (f4 >= f19) {
                        f9 = 1.0f;
                    } else {
                        f9 = -1.0f;
                    }
                    float f21111111111 = fMax2 / 2.0f;
                    float f21111111112 = f19 - f21111111111;
                    if (f9 < 0.0f) {
                        f10 = f8;
                    } else {
                        f10 = 0.0f;
                    }
                    f11 = f21111111112 - f10;
                    float f21111111113 = f21111111111 + f19;
                    if (f9 >= 0.0f) {
                        f8 = 0.0f;
                    }
                    f12 = f21111111113 + f8;
                    float fMax1115 = Math.max(0.0f, ((fMin * 0.18f) + 0.08f + (0.1f * f3) + (0.08f * fSin2) + (0.14f * fSin3)) * f6);
                    float f21111111114 = f7 + fMax1115;
                    float f21111111115 = (f20 - f2) * 0.12f;
                    f13 = f21111111114 + f21111111115;
                    f14 = (fTextTop2 - fMax1115) + f21111111115;
                    if (f3 > 0.0f) {
                        float fMax1116 = Math.max(fMax3 * 2.7f, 0.36f * f6);
                        float f21111111116 = fMax1116 / 2.0f;
                        f11 += ((f19 - f21111111116) - f11) * f3;
                        f12 += ((f19 + f21111111116) - f12) * f3;
                        f13 += ((f20 - fMax1116) - f13) * f3;
                        f14 += (f20 - f14) * f3;
                        fMax2 += (f21111111116 - fMax2) * f3;
                    }
                    animationState.cursorRect.set(f11, f13, f12, f14);
                    if (fSqrt <= 0.5f) {
                        z = true;
                    } else {
                        z = true;
                    }
                    j2 = j;
                    fUpdateCursorBlink = updateCursorBlink(animationState, j2, z);
                    if (fUpdateCursorBlink > 0.004f) {
                        animationState.cursorPaint.setAlpha(Math.round(Math.max(0.0f, Math.min(1.0f, fUpdateCursorBlink)) * 255.0f));
                        canvas.drawRoundRect(animationState.cursorRect, fMax2, fMax2, animationState.cursorPaint);
                    }
                    if (Math.abs(f4 - animationState.cursorX) <= 0.5f) {
                        z2 = true;
                    } else {
                        z2 = true;
                    }
                    if (z2) {
                        editText.postInvalidateOnAnimation();
                        return;
                    } else {
                        if (this.settings.cursorBlinkEnabled) {
                            scheduleBlinkFrame(editText, animationState, j2);
                            return;
                        }
                        return;
                    }
                }
                if (drawSelectionCursorEffects(editText, canvas, animationState, layout, iMax, iMax2, themeColorForView, fMax3, jCurrentTimeMillis)) {
                    editText.postInvalidateOnAnimation();
                }
            }
        } catch (Throwable th) {
            AnimLog.report("cursor draw", th);
        }
    }

    private float updateCursorBlink(AnimationState animationState, long j, boolean z) {
        if (!this.settings.cursorBlinkEnabled || z || animationState.cursorBlinkAnchor <= 0 || j < animationState.cursorBlinkAnchor) {
            animationState.cursorBlinkAnchor = j;
            return 1.0f;
        }
        float f = this.settings.cursorBlinkPeriod / 2.0f;
        float f2 = (this.settings.cursorBlinkSmoothness / 100.0f) * f;
        float f3 = f - f2;
        float f4 = (j - animationState.cursorBlinkAnchor) % ((long) this.settings.cursorBlinkPeriod);
        if (f4 < f3) {
            return 1.0f;
        }
        if (f4 < f) {
            return 1.0f - Easing.smoothStep((f4 - f3) / Math.max(1.0f, f2));
        }
        if (f4 < f + f3) {
            return 0.0f;
        }
        return Easing.smoothStep(((f4 - f) - f3) / Math.max(1.0f, f2));
    }

    private void scheduleBlinkFrame(View view, AnimationState animationState, long j) {
        float f = this.settings.cursorBlinkPeriod / 2.0f;
        float f2 = f - ((this.settings.cursorBlinkSmoothness / 100.0f) * f);
        float fMax = Math.max(0L, j - animationState.cursorBlinkAnchor) % ((long) this.settings.cursorBlinkPeriod);
        if (fMax >= f) {
            fMax -= f;
        }
        long jMax = fMax < f2 ? Math.max(1L, (long) Math.ceil(f2 - fMax)) : BLINK_FRAME_MS;
        long j2 = j + jMax;
        if (animationState.cursorWakeTime > j && animationState.cursorWakeTime <= j2) {
            return;
        }
        animationState.cursorWakeTime = j2;
        view.postInvalidateDelayed(jMax);
    }
}
