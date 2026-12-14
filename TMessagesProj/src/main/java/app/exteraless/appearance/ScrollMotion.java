package app.exteraless.appearance;

import android.os.SystemClock;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;

import java.util.IdentityHashMap;

/** Only moves the drawing canvas. Never takes ownership of RecyclerView's item transforms. */
public final class ScrollMotion {
    private static final int DURATION = 175;
    private final IdentityHashMap<View, Long> entering = new IdentityHashMap<>();
    private int direction;
    private float travel;
    private long lastScroll;

    public void attached(View child) {
        entering.put(child, 0L);
    }

    public void detached(View child) { entering.remove(child); }

    public void scroll(int dy, int height) {
        if (dy == 0 || height <= 0) return;
        int sign = dy > 0 ? 1 : -1;
        if (direction != 0 && sign != direction) clear();
        if (Math.abs(dy) > height / 3) { clear(); return; }
        direction = sign;
        long now = SystemClock.uptimeMillis();
        float cap = AndroidUtilities.dp(5);
        travel = Math.max(-cap, Math.min(cap, travel * decay(now - lastScroll) * .68f + dy * .12f));
        lastScroll = now;
    }

    public void clear() {
        entering.clear();
        direction = 0;
        travel = 0;
        lastScroll = 0;
    }

    static float decay(long elapsed) {
        float t = 1f - Math.max(0f, Math.min(1f, elapsed / (float) DURATION));
        return t * t * t;
    }

    public float row(View list, View child) {
        if (direction == 0 || entering.isEmpty()) return 0;
        Long started = entering.get(child);
        if (started == null) return 0;
        if (child.isPressed() || child.getTranslationX() != 0 || child.getTranslationY() != 0
                || child.getAlpha() != 1 || child.getHeight() > list.getHeight() * .6f || child.getHeight() < AndroidUtilities.dp(28)) {
            entering.remove(child);
            return 0;
        }
        long now = SystemClock.uptimeMillis();
        if (started == 0) {
            if (child.getBottom() <= 0 || child.getTop() >= list.getHeight()) return 0;
            int edge = direction > 0 ? list.getHeight() - child.getBottom() - list.getPaddingBottom()
                    : child.getTop() - list.getPaddingTop();
            if (edge > AndroidUtilities.dp(36) || now - lastScroll > DURATION) {
                entering.remove(child);
                return 0;
            }
            entering.put(child, started = now);
        }
        float factor = decay(now - started);
        if (factor <= .005f) { entering.remove(child); return 0; }
        list.postInvalidateOnAnimation();
        return direction * factor * Math.min(AndroidUtilities.dp(9), child.getHeight() * .13f);
    }

    /** All layers of a chat, including media groups and avatars, travel together. */
    public float chat(View list) {
        float delta = travel * decay(SystemClock.uptimeMillis() - lastScroll);
        if (Math.abs(delta) < .07f) return 0;
        list.postInvalidateOnAnimation();
        return delta;
    }
}
