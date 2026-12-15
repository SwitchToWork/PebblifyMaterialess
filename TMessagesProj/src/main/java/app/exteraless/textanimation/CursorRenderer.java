package app.exteraless.textanimation;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.RectShape;
import android.os.Build;
import android.os.SystemClock;
import android.text.Layout;
import android.view.View;
import android.widget.EditText;

final class CursorRenderer {
    private static final long BLINK_FRAME_MS = 32;
    private final ViewHelper helper;
    private final Settings settings;
    private final TelegramReflection telegram;

    CursorRenderer(Settings settings, TelegramReflection telegram, ViewHelper helper) {
        this.settings = settings;
        this.telegram = telegram;
        this.helper = helper;
    }

    void resetCursorEffects(AnimationState state) {
        state.cursorX = state.cursorY = -1;
        state.cursorMotion = 0;
        state.lastCursorDrawTime = state.cursorBlinkAnchor = state.cursorWakeTime = 0;
        state.spaceJumpStartTime = state.enterDiveStartTime = 0;
        state.backspacePulseStartTime = state.selectionStretchStartTime = 0;
        state.selectionStretchBoost = 0;
        state.lastSelectionOffset = -1;
        resetSelectionHandles(state);
    }

    private void resetSelectionHandles(AnimationState state) {
        state.lastSelectionStart = state.lastSelectionEnd = -1;
        state.selectionEffectStartTime = 0;
        state.selectionStartX = state.selectionStartY = -1;
        state.selectionEndX = state.selectionEndY = -1;
        state.selectionStartSnap = state.selectionEndSnap = 0;
    }

    void triggerSpaceCursorJump(EditText view, AnimationState state, String text, int start, int end) {
        if (!settings.cursorEnabled || !settings.liquidCursorEnabled || view == null || text == null) return;
        Layout layout = view.getLayout();
        int offset = text.indexOf(' ', Math.max(0, start));
        if (layout == null || offset == -1 || offset >= end || offset > layout.getText().length()) return;
        int line = layout.getLineForOffset(offset);
        state.spaceJumpX = view.getPaddingLeft() + layout.getPrimaryHorizontal(offset);
        state.spaceJumpY = helper.textTop(view) + layout.getLineBottom(line)
                - .08f * (layout.getLineBottom(line) - layout.getLineTop(line));
        state.spaceJumpStartTime = SystemClock.uptimeMillis();
        view.invalidate();
    }

    void triggerEnterCursorDive(EditText view, AnimationState state, String text, int start, int end) {
        if (!settings.cursorEnabled || !settings.liquidCursorEnabled || view == null || text == null) return;
        int offset = text.indexOf('\n', Math.max(0, start));
        if (offset == -1 || offset >= end) return;
        state.enterDiveStartTime = SystemClock.uptimeMillis();
        view.invalidate();
    }

    void triggerBackspaceCursorPulse(EditText view, AnimationState state) {
        if (!settings.cursorEnabled || !settings.liquidCursorEnabled || view == null) return;
        state.backspacePulseStartTime = SystemClock.uptimeMillis();
        view.invalidate();
    }

    void hideSystemCursor(EditText view, AnimationState state) {
        if (telegram.isEditTextBoldCursor(view)) {
            if (!state.cursorDrawSuppressed) {
                state.originalAllowDrawCursor = telegram.readAllowDrawCursor(view);
                state.cursorDrawSuppressed = true;
            }
            if (telegram.readAllowDrawCursor(view)) {
                state.originalAllowDrawCursor = true;
                telegram.setAllowDrawCursor(view, false);
            }
            return;
        }
        if (Build.VERSION.SDK_INT >= 29) {
            if (state.cursorDrawableReplaced) return;
            try {
                ShapeDrawable invisible = new ShapeDrawable(new RectShape());
                invisible.getPaint().setColor(0);
                invisible.setIntrinsicWidth(Math.max(1, Math.round(helper.dp(view, settings.cursorWidth))));
                invisible.setIntrinsicHeight(Math.max(1, Math.round(view.getTextSize())));
                state.originalCursorDrawable = view.getTextCursorDrawable();
                view.setTextCursorDrawable(invisible);
                state.cursorDrawableReplaced = true;
                return;
            } catch (RuntimeException error) {
                AnimLog.report("hide cursor drawable", error);
                state.originalCursorDrawable = null;
            }
        }
        if (!state.hasOriginalCursorVisible) {
            state.originalCursorVisible = view.isCursorVisible();
            state.hasOriginalCursorVisible = true;
        }
        if (view.isCursorVisible()) view.setCursorVisible(false);
    }

    void restoreSystemCursor(View view, AnimationState state) {
        if (!(view instanceof EditText)) return;
        EditText field = (EditText) view;
        if (state.cursorDrawSuppressed) {
            state.cursorDrawSuppressed = false;
            if (telegram.readAllowDrawCursor(field) != state.originalAllowDrawCursor) {
                telegram.setAllowDrawCursor(field, state.originalAllowDrawCursor);
            }
            state.originalAllowDrawCursor = true;
        }
        if (state.cursorDrawableReplaced && Build.VERSION.SDK_INT >= 29) {
            try {
                field.setTextCursorDrawable(state.originalCursorDrawable);
            } catch (RuntimeException error) {
                AnimLog.report("restore cursor drawable", error);
            }
            state.cursorDrawableReplaced = false;
            state.originalCursorDrawable = null;
        }
        if (state.hasOriginalCursorVisible) {
            field.setCursorVisible(state.originalCursorVisible);
            state.hasOriginalCursorVisible = false;
        }
    }

    private boolean wantsCursor(EditText view, AnimationState state) {
        if (!view.isFocused() || !view.hasWindowFocus() || !view.isShown()) return false;
        if (state.cursorDrawSuppressed ? !state.originalAllowDrawCursor : !telegram.readAllowDrawCursor(view)) return false;
        return state.hasOriginalCursorVisible ? state.originalCursorVisible : view.isCursorVisible();
    }

    // The setting is a fraction of the remaining distance per 16 ms. Compose fractions over time.
    private static float approach(float fraction, long delta) {
        return 1f - (float) Math.pow(1f - Math.min(1f, Math.max(.05f, fraction)), delta / 16.0);
    }

    private static float pulse(long now, long start, int duration) {
        if (start == 0 || now < start || now - start >= duration) return 0;
        return (float) Math.sin(Math.PI * (now - start) / duration);
    }

    void drawCursor(EditText view, Canvas canvas, AnimationState state) {
        Layout layout = view.getLayout();
        int start = view.getSelectionStart(), end = view.getSelectionEnd();
        if (!settings.cursorEnabled || !wantsCursor(view, state) || layout == null || start < 0 || end < 0
                || Math.max(start, end) > layout.getText().length()) {
            resetCursorEffects(state);
            return;
        }
        if (state.cursorPaint == null) state.cursorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (state.cursorRect == null) state.cursorRect = new RectF();
        state.cursorPaint.setColor(telegram.getCursorColor(view, view.getCurrentTextColor()));
        float width = Math.max(1f, helper.dp(view, settings.cursorWidth));
        long now = SystemClock.uptimeMillis();
        long delta = state.lastCursorDrawTime == 0 ? 16 : Math.max(0, now - state.lastCursorDrawTime);
        state.lastCursorDrawTime = now;
        if (start != end) {
            if (settings.selectionCursorEffect == 0) {
                resetCursorEffects(state);
            } else {
                drawSelection(view, layout, canvas, state, Math.min(start, end), Math.max(start, end), width, now, delta);
            }
            return;
        }
        resetSelectionHandles(state);
        int line = layout.getLineForOffset(end);
        float x = view.getPaddingLeft() + layout.getPrimaryHorizontal(end);
        float height = Math.max(1, layout.getLineBottom(line) - layout.getLineTop(line));
        float y = helper.textTop(view) + layout.getLineTop(line) + height * .5f;
        boolean changed = state.lastSelectionOffset != end;
        if (settings.liquidCursorEnabled && state.lastSelectionOffset >= 0 && Math.abs(state.lastSelectionOffset - end) > 2) {
            state.selectionStretchBoost = Math.min(1f, Math.abs(state.lastSelectionOffset - end) / 18f);
            state.selectionStretchStartTime = now;
        }
        state.lastSelectionOffset = end;
        if (state.cursorX < 0 || state.cursorY < 0) {
            state.cursorX = x;
            state.cursorY = y;
        } else {
            // An idle blink may be hundreds of ms old when the first keystroke arrives.
            float t = approach(settings.cursorSpeed / 100f, changed ? Math.min(delta, 16) : delta);
            state.cursorX += (x - state.cursorX) * t;
            state.cursorY += (y - state.cursorY) * t;
        }
        float dx = x - state.cursorX, dy = y - state.cursorY;
        float distance = (float) Math.hypot(dx, dy);
        boolean moving = distance > .5f;
        if (!moving) {
            state.cursorX = x;
            state.cursorY = y;
        }
        state.cursorMotion += (distance - state.cursorMotion) * approach(.32f, delta);
        if (!moving && (!settings.liquidCursorEnabled || state.cursorMotion < .2f || distance >= state.cursorMotion)) state.cursorMotion = 0;
        float left = state.cursorX;
        if (layout.getParagraphDirection(line) < 0) left -= width;
        float min = view.getScrollX() + view.getPaddingLeft();
        float max = view.getScrollX() + view.getWidth() - view.getPaddingRight() - width;
        left = Math.max(min, Math.min(max, left));
        state.cursorRect.set(left, state.cursorY - height * .42f, left + width, state.cursorY + height * .42f);
        if (settings.liquidCursorEnabled) moving |= deform(view, state, now, dx, height, width);
        float alpha = blink(view, state, now, moving, changed);
        if (alpha > 0) {
            state.cursorPaint.setAlpha(Math.round(alpha * 255));
            float radius = state.cursorRect.width() * .5f;
            canvas.drawRoundRect(state.cursorRect, radius, radius, state.cursorPaint);
        }
        if (moving) view.postInvalidateOnAnimation();
    }

    private boolean deform(EditText view, AnimationState state, long now, float dx, float height, float width) {
        float jump = pulse(now, state.spaceJumpStartTime, 260);
        float dive = pulse(now, state.enterDiveStartTime, 340);
        float squeeze = pulse(now, state.backspacePulseStartTime, 190);
        float stretch = pulse(now, state.selectionStretchStartTime, 420) * state.selectionStretchBoost;
        if (now - state.spaceJumpStartTime >= 260) state.spaceJumpStartTime = 0;
        if (now - state.enterDiveStartTime >= 340) state.enterDiveStartTime = 0;
        if (now - state.backspacePulseStartTime >= 190) state.backspacePulseStartTime = 0;
        if (now - state.selectionStretchStartTime >= 420) state.selectionStretchStartTime = 0;
        float max = Math.max(width, helper.dp(view, settings.liquidScaleFactor));
        float speed = Math.min(1, state.cursorMotion / max);
        float extension = Math.min(max * (1 + .7f * stretch), .46f * state.cursorMotion + 1.8f * width * stretch);
        RectF r = state.cursorRect;
        r.inset(width * (.17f * squeeze - .11f * speed), height * (.18f * speed + .14f * squeeze + .08f * dive));
        if (dx < 0) r.left -= extension;
        else r.right += extension;
        r.offset(0, height * .28f * dive);
        if (jump > 0) {
            float size = Math.max(width * 2.7f, height * .36f);
            r.left += (state.spaceJumpX - size * .5f - r.left) * jump;
            r.right += (state.spaceJumpX + size * .5f - r.right) * jump;
            r.top += (state.spaceJumpY - size - r.top) * jump;
            r.bottom += (state.spaceJumpY - r.bottom) * jump;
        }
        return state.cursorMotion > 0 || state.spaceJumpStartTime != 0 || state.enterDiveStartTime != 0
                || state.backspacePulseStartTime != 0 || state.selectionStretchStartTime != 0;
    }

    private float blink(EditText view, AnimationState state, long now, boolean moving, boolean changed) {
        if (changed || moving || state.cursorBlinkAnchor == 0 || now < state.cursorBlinkAnchor) state.cursorBlinkAnchor = now;
        if (moving || !settings.cursorBlinkEnabled) return 1;
        int period = Math.max(2, settings.cursorBlinkPeriod);
        float half = period * .5f;
        float fade = half * Math.max(0, Math.min(100, settings.cursorBlinkSmoothness)) / 100f;
        float phase = (now - state.cursorBlinkAnchor) % period;
        float remaining = half - phase % half;
        long delay = remaining > fade ? (long) Math.ceil(remaining - fade) : Math.min(BLINK_FRAME_MS, (long) Math.ceil(remaining));
        if (state.cursorWakeTime <= now || state.cursorWakeTime > now + delay) {
            state.cursorWakeTime = now + delay;
            view.postInvalidateDelayed(delay);
        }
        float light = remaining >= fade ? 1 : Easing.smoothStep(remaining / fade);
        return phase < half ? light : 1 - light;
    }

    private void drawSelection(EditText view, Layout layout, Canvas canvas, AnimationState state, int start, int end,
                               float width, long now, long delta) {
        boolean movedStart = state.lastSelectionStart >= 0 && state.lastSelectionStart != start;
        boolean movedEnd = state.lastSelectionEnd >= 0 && state.lastSelectionEnd != end;
        if (state.lastSelectionStart != start || state.lastSelectionEnd != end) {
            state.selectionStartSnap = movedStart ? -1 : movedEnd ? .35f : 0;
            state.selectionEndSnap = movedEnd ? 1 : movedStart ? -.35f : 0;
            state.selectionEffectStartTime = now;
            state.lastSelectionStart = start;
            state.lastSelectionEnd = end;
        }
        float snap = pulse(now, state.selectionEffectStartTime, 360);
        float stretch = settings.selectionLiquidStretch / 100f;
        float side = settings.selectionLiquidSide / 100f;
        float t = approach(.3f - stretch * .055f, delta);
        float top = helper.textTop(view);
        boolean moving = now - state.selectionEffectStartTime < 360;
        for (int i = 0; i < 2; i++) {
            int offset = i == 0 ? start : end;
            int line = layout.getLineForOffset(offset);
            float x = view.getPaddingLeft() + layout.getPrimaryHorizontal(offset);
            float height = Math.max(1, layout.getLineBottom(line) - layout.getLineTop(line));
            float y = top + layout.getLineTop(line) + height / 2;
            float prevX = i == 0 ? state.selectionStartX : state.selectionEndX;
            float prevY = i == 0 ? state.selectionStartY : state.selectionEndY;
            float px = prevX < 0 ? x : prevX + (x - prevX) * t;
            float py = prevY < 0 ? y : prevY + (y - prevY) * t;
            if (i == 0) {
                state.selectionStartX = px;
                state.selectionStartY = py;
            } else {
                state.selectionEndX = px;
                state.selectionEndY = py;
            }
            moving |= Math.abs(x - px) > .5f || Math.abs(y - py) > .5f;
            float offsetX = (i == 0 ? state.selectionStartSnap : state.selectionEndSnap) * width * snap * (1 + side);
            float radius = width * (.55f + .12f * snap) + Math.min(Math.abs(x - px) * stretch, height * .24f);
            canvas.drawRoundRect(px + offsetX - radius, py - height * .4f, px + offsetX + radius, py + height * .4f,
                    radius, radius, state.cursorPaint);
        }
        if (moving) view.postInvalidateOnAnimation();
    }
}
