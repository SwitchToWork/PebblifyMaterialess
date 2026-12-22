package app.exteraless.appearance;

import android.graphics.Matrix;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.CompoundButton;

import androidx.appcompat.view.WindowCallbackWrapper;

import org.telegram.ui.ActionBar.ActionBarMenuSubItem;

import tw.nekomimi.nekogram.NekoConfig;

public final class TapFeedback {
    private static long lastPulse = -100;

    private TapFeedback() {}

    public static void attach(Window window) {
        if (window == null || window.getCallback() == null || window.getCallback() instanceof TouchCallback) return;
        window.setCallback(new TouchCallback(window));
    }

    public static void perform(View view) {
        if (view == null || !view.isEnabled() || NekoConfig.disableVibration.Bool()) return;
        long now = SystemClock.uptimeMillis();
        if (now - lastPulse >= 55 && view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)) {
            lastPulse = now;
        }
    }

    private static final class TouchCallback extends WindowCallbackWrapper {
        private final Window window;
        private final Matrix inverse = new Matrix();
        private final float[] point = new float[2];
        private View pressed;
        private float downX, downY;

        TouchCallback(Window window) {
            super(window.getCallback());
            this.window = window;
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent event) {
            View decor = window.peekDecorView();
            if (decor == null || NekoConfig.disableVibration.Bool() ||
                    (event.getSource() & InputDevice.SOURCE_TOUCHSCREEN) != InputDevice.SOURCE_TOUCHSCREEN) {
                pressed = null;
                return super.dispatchTouchEvent(event);
            }
            float x = event.getX(), y = event.getY();
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = x;
                    downY = y;
                    pressed = viewAt(decor, x, y);
                    break;
                case MotionEvent.ACTION_MOVE:
                    int slop = ViewConfiguration.get(decor.getContext()).getScaledTouchSlop();
                    if (Math.abs(x - downX) > slop || Math.abs(y - downY) > slop) pressed = null;
                    break;
                case MotionEvent.ACTION_UP:
                    View target = pressed;
                    pressed = null;
                    if (target != null && (target.hasOnClickListeners() || target instanceof CompoundButton) && !target.onCheckIsTextEditor() &&
                            !(target instanceof ActionBarMenuSubItem) &&
                            event.getEventTime() - event.getDownTime() < ViewConfiguration.getLongPressTimeout() &&
                            target == viewAt(decor, x, y)) {
                        perform(target);
                    }
                    break;
                case MotionEvent.ACTION_CANCEL:
                case MotionEvent.ACTION_POINTER_DOWN:
                    pressed = null;
                    break;
            }
            boolean handled = super.dispatchTouchEvent(event);
            if (!handled && event.getActionMasked() == MotionEvent.ACTION_DOWN) pressed = null;
            return handled;
        }

        private View viewAt(View view, float x, float y) {
            if (view.getVisibility() != View.VISIBLE || view.getAlpha() <= .05f ||
                    x < 0 || y < 0 || x >= view.getWidth() || y >= view.getHeight()) return null;

            if (view instanceof ViewGroup group) {
                View hit = null;
                float elevation = Float.NEGATIVE_INFINITY;
                for (int i = group.getChildCount() - 1; i >= 0; i--) {
                    View child = group.getChildAt(i);
                    if (child.getZ() <= elevation) continue;
                    float childX = x + group.getScrollX() - child.getLeft();
                    float childY = y + group.getScrollY() - child.getTop();
                    Matrix transform = child.getMatrix();
                    if (!transform.isIdentity()) {
                        if (!transform.invert(inverse)) continue;
                        point[0] = childX;
                        point[1] = childY;
                        inverse.mapPoints(point);
                        childX = point[0];
                        childY = point[1];
                    }
                    View candidate = viewAt(child, childX, childY);
                    if (candidate != null) {
                        hit = candidate;
                        elevation = child.getZ();
                    }
                }
                if (hit != null) return hit;
            }
            return view.isClickable() || view.isLongClickable() ? view : null;
        }
    }
}
