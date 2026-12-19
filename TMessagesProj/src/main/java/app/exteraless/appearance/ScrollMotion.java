package app.exteraless.appearance;

import android.os.SystemClock;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;

import app.exteraless.features.BuiltInFeatures;

import java.util.IdentityHashMap;

/** Draw-only entrance motion. RecyclerView keeps ownership of item position and selection. */
public final class ScrollMotion {
    private static final int CHAT_DURATION = 175;
    private static final int ENTER_DURATION = 650;
    private static final double FREQUENCY = Math.sqrt(300);

    public static final class Frame {
        public final float offset, scale, alpha;

        private Frame(float offset, float scale, float alpha) {
            this.offset = offset;
            this.scale = scale;
            this.alpha = alpha;
        }
    }

    private static final class Entrance {
        final long attachedAt = SystemClock.uptimeMillis();
        long startedAt = -1;
        int direction;
        float intensity;
        float springRate, damping, shiftMultiplier, scaleMultiplier;
        long lastFrameTime = -1;
        Frame lastFrame;
    }

    private final IdentityHashMap<View, Entrance> entering = new IdentityHashMap<>();
    private int direction;
    private float travel;
    private int lastDistance;
    private float velocity;
    private long lastScroll;
    private long lastInvalidation = Long.MIN_VALUE;

    public void attached(View child) {
        entering.put(child, new Entrance());
    }

    public void detached(View child) {
        entering.remove(child);
    }

    public boolean hasEntrance(View child) {
        return entering.containsKey(child);
    }

    public void scroll(int dy, int height) {
        if (dy == 0 || height <= 0) return;
        if (Math.abs(dy) > height) {
            clear();
            return;
        }
        int nextDirection = dy > 0 ? 1 : -1;
        long now = SystemClock.uptimeMillis();
        long elapsed = lastScroll == 0 ? 16 : now - lastScroll;
        float measured = Math.abs(dy) * 1000f / Math.max(8, Math.min(64, elapsed));
        measured = Math.min(measured, AndroidUtilities.dp(12000));
        if (direction != nextDirection || elapsed > 120 || lastScroll == 0) {
            velocity = measured;
            travel = 0;
        } else {
            // Smooth event timing without assuming a particular display refresh rate.
            float weight = (float) (1 - Math.exp(-Math.max(8, elapsed) / 42.0));
            velocity += (measured - velocity) * weight;
        }
        direction = nextDirection;
        float cap = AndroidUtilities.dp(5);
        travel = Math.max(-cap, Math.min(cap, travel * decay(now - lastScroll) * .68f + dy * .12f));
        lastDistance = Math.abs(dy);
        lastScroll = now;
    }

    public void clearEntrances() {
        entering.clear();
    }

    public void clear() {
        clearEntrances();
        direction = 0;
        travel = 0;
        velocity = 0;
        lastDistance = 0;
        lastScroll = 0;
        lastInvalidation = Long.MIN_VALUE;
    }

    static float decay(long elapsed) {
        float t = 1f - Math.max(0f, Math.min(1f, elapsed / (float) CHAT_DURATION));
        return t * t * t;
    }

    private float speedAt(long now) {
        return velocity * (float) Math.exp(-Math.max(0, now - lastScroll) / 75.0);
    }

    private float intensityAt(long now) {
        float slow = AndroidUtilities.dp(140);
        float fast = AndroidUtilities.dp(2400);
        return Math.max(0f, Math.min(1f, (speedAt(now) - slow) / Math.max(1f, fast - slow)));
    }

    /** Radius in physical pixels: slow scrolling stays sharp and stopped content fades back to sharp. */
    public int blurRadius(long now) {
        float distancePerFrame = speedAt(now) / 60f;
        return Math.round(Math.max(0f, Math.min(22f, (distancePerFrame - 4f) * .45f)));
    }

    /** Solution of a damped spring with zero initial velocity and final position 1. */
    static float dampingFor(int bounce) {
        float centered = (Math.max(0, Math.min(100, bounce)) - 50) / 50f;
        return .62f - centered * (centered < 0f ? .38f : .16f);
    }

    static float springProgress(long elapsedMillis, float damping) {
        if (elapsedMillis >= ENTER_DURATION) return 1f;
        double seconds = Math.max(0, elapsedMillis) / 1000.0;
        double friction = Math.exp(-damping * FREQUENCY * seconds);
        // Critical damping removes the overshoot, while retaining a smooth start.
        if (damping >= .999f) return (float) (1 - friction * (1 + FREQUENCY * seconds));
        double oscillation = FREQUENCY * Math.sqrt(1 - damping * damping);
        double angle = oscillation * seconds;
        return (float) (1 - friction * (Math.cos(angle)
                + damping * FREQUENCY / oscillation * Math.sin(angle)));
    }

    public Frame frame(View list, View child, long drawingTime, boolean clipToPadding) {
        Entrance entrance = entering.get(child);
        if (entrance == null || direction == 0) return null;
        if (child.isPressed() || child.getTranslationX() != 0 || child.getTranslationY() != 0
                || child.getAlpha() != 1 || child.getHeight() > list.getHeight() * .6f
                || child.getHeight() < AndroidUtilities.dp(28)) {
            detached(child);
            return null;
        }

        long now = Math.max(drawingTime, lastScroll);
        int top = list.getPaddingTop();
        int bottom = list.getHeight() - list.getPaddingBottom();
        int visibleTop = clipToPadding ? top : 0;
        int visibleBottom = clipToPadding ? bottom : list.getHeight();
        boolean outside = child.getBottom() <= visibleTop || child.getTop() >= visibleBottom;
        if (entrance.startedAt >= 0 && outside) {
            // Fast flings can carry an active animation past the viewport before recycling it.
            detached(child);
            return null;
        }
        if (entrance.startedAt < 0) {
            // Prefetched rows start only as they cross the viewport edge during real scrolling.
            if (now - lastScroll > CHAT_DURATION || entrance.attachedAt > lastScroll + 32) {
                detached(child);
                return null;
            }
            if (outside) return null;
            int edgeDistance = direction > 0 ? bottom - child.getBottom() : child.getTop() - top;
            if (edgeDistance > Math.max(AndroidUtilities.dp(72), lastDistance + AndroidUtilities.dp(16))) {
                detached(child);
                return null;
            }
            entrance.startedAt = now;
            entrance.direction = direction;
            entrance.intensity = intensityAt(now);
            entrance.springRate = (.85f + 1.15f * entrance.intensity) * BuiltInFeatures.scrollAppearSpeed() / 100f;
            entrance.damping = dampingFor(BuiltInFeatures.scrollAppearBounce());
            entrance.shiftMultiplier = BuiltInFeatures.scrollAppearDistance() / 100f;
            entrance.scaleMultiplier = BuiltInFeatures.scrollAppearScale() / 100f;
        }

        long elapsed = Math.round((now - entrance.startedAt) * entrance.springRate);
        if (elapsed >= ENTER_DURATION) {
            detached(child);
            return null;
        }
        // A section background and its row use exactly the same sample within a rendering frame.
        if (entrance.lastFrameTime == now) return entrance.lastFrame;
        float progress = springProgress(elapsed, entrance.damping);
        entrance.lastFrameTime = now;
        float startScale = 1f - (.02f + .16f * entrance.intensity) * entrance.scaleMultiplier;
        float startAlpha = .85f * (1f - entrance.intensity);
        float shift = (AndroidUtilities.dp(12) + AndroidUtilities.dp(60) * entrance.intensity) * entrance.shiftMultiplier;
        entrance.lastFrame = new Frame(
                shift * (1f - progress) * entrance.direction,
                startScale + (1f - startScale) * progress,
                startAlpha + (1f - startAlpha) * Math.max(0f, Math.min(1f, progress * 1.25f)));
        invalidateForFrame(list, now);
        return entrance.lastFrame;
    }

    private void invalidateForFrame(View list, long now) {
        if (lastInvalidation == now) return;
        lastInvalidation = now;
        list.postInvalidateOnAnimation();
    }

    /** All layers of a chat, including media groups and avatars, travel together. */
    public float chat(View list) {
        long now = SystemClock.uptimeMillis();
        float delta = travel * decay(now - lastScroll);
        if (Math.abs(delta) < .07f) return 0;
        invalidateForFrame(list, now);
        return delta;
    }
}
