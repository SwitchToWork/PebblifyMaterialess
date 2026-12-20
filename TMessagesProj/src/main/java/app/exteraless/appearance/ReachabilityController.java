package app.exteraless.appearance;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Components.CubicBezierInterpolator;

/**
 * Режим досягаемости (one-handed): свайп тремя пальцами вниз опускает содержимое экрана
 * к большому пальцу, как Reachability в iOS. Тап по любому месту возвращает всё обратно.
 *
 * Три пальца выбраны намеренно: два заняты масштабированием фото и чатов, поэтому
 * перехват двухпальцевых жестов ломал бы зум.
 */
public final class ReachabilityController {

    /** Насколько экран опускается: 45% высоты — шапка оказывается под большим пальцем. */
    private static final float SHIFT_FRACTION = 0.45f;
    /** Свайп короче этого не считается жестом. */
    private static final float DRAG_THRESHOLD_DP = 36f;

    private static FrameLayout root;
    private static View dim;
    private static ValueAnimator animator;
    private static boolean shifted;
    private static float startY = -1f;

    private ReachabilityController() {
    }

    public static void attach(FrameLayout frameLayout) {
        root = frameLayout;
        reset();
    }

    /** Сбрасывает состояние: содержимое на месте, затемнение скрыто. */
    public static void reset() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
        final View content = content();
        if (content != null) {
            content.setTranslationY(0f);
        }
        if (dim != null) {
            dim.setAlpha(0f);
            dim.setVisibility(View.GONE);
        }
        shifted = false;
        startY = -1f;
    }

    private static View content() {
        if (root == null) {
            return null;
        }
        for (int i = root.getChildCount() - 1; i >= 0; i--) {
            final View child = root.getChildAt(i);
            if (child != dim) {
                return child;
            }
        }
        return null;
    }

    private static void ensureDim() {
        if (dim != null || root == null) {
            return;
        }
        dim = new View(root.getContext());
        dim.setBackgroundColor(0x66000000);
        dim.setAlpha(0f);
        dim.setVisibility(View.GONE);
        root.addView(dim, 0, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    private static void animateTo(final float target, final boolean shift) {
        final View content = content();
        if (content == null) {
            return;
        }
        if (animator != null) {
            animator.cancel();
        }
        ensureDim();
        final float from = content.getTranslationY();
        final ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(shift ? 260 : 200);
        a.setInterpolator(shift ? CubicBezierInterpolator.EASE_OUT_QUINT : CubicBezierInterpolator.EASE_OUT);
        a.addUpdateListener(animation -> {
            final float f = (float) animation.getAnimatedValue();
            content.setTranslationY(from + (target - from) * f);
            if (dim != null) {
                dim.setAlpha(shift ? f : 1f - f);
            }
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (!shift && dim != null) {
                    dim.setVisibility(View.GONE);
                }
                animator = null;
            }
        });
        if (shift && dim != null) {
            dim.setVisibility(View.VISIBLE);
        }
        animator = a;
        a.start();
    }

    private static void shift() {
        if (root == null || shifted) {
            return;
        }
        shifted = true;
        animateTo(root.getHeight() * SHIFT_FRACTION, true);
    }

    private static void restore() {
        if (!shifted) {
            return;
        }
        shifted = false;
        animateTo(0f, false);
    }

    /**
     * @return true, если событие обработано и его не нужно отдавать дальше.
     */
    public static boolean onTouch(MotionEvent ev) {
        if (root == null || !AppearanceConfig.oneHandedReachability()) {
            return false;
        }
        final int action = ev.getActionMasked();
        if (shifted) {
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_UP) {
                restore();
            }
            return true;
        }
        if (ev.getPointerCount() >= 3) {
            switch (action) {
                case MotionEvent.ACTION_POINTER_DOWN:
                case MotionEvent.ACTION_MOVE:
                    if (startY < 0f) {
                        startY = ev.getY(0);
                    } else if (ev.getY(0) - startY > AndroidUtilities.dp(DRAG_THRESHOLD_DP)) {
                        startY = -1f;
                        shift();
                    }
                    return true;
                case MotionEvent.ACTION_POINTER_UP:
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    startY = -1f;
                    return true;
                default:
                    break;
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            startY = -1f;
        }
        return false;
    }
}
