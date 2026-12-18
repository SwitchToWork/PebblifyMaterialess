import java.util.IdentityHashMap;

public class ScrollAppearanceTest {
    static class SystemClock {
        static long now = 1000;
        static long uptimeMillis() { return now; }
    }
    static class AndroidUtilities {
        static int dp(int value) { return value; }
    }
    static class View {
        int top, bottom, invalidations;
        float translationX, translationY, alpha = 1;
        boolean pressed;
        View(int top, int bottom) { this.top = top; this.bottom = bottom; }
        int getTop() { return top; }
        int getBottom() { return bottom; }
        int getHeight() { return bottom - top; }
        int getPaddingTop() { return 0; }
        int getPaddingBottom() { return 0; }
        float getTranslationX() { return translationX; }
        float getTranslationY() { return translationY; }
        float getAlpha() { return alpha; }
        boolean isPressed() { return pressed; }
        void postInvalidateOnAnimation() { invalidations++; }
    }

    // PRODUCTION_MOTION

    static void expect(boolean expression, String reason) {
        if (!expression) throw new AssertionError(reason);
    }
    public static void main(String[] args) {
        var motion = new ScrollMotion();
        var list = new View(0, 500);
        var existing = new View(200, 264);
        var bottom = new View(500, 564);
        motion.attached(bottom);
        expect(motion.frame(list, bottom, 1000) == null, "No animation on initial layout");
        motion.scroll(10, 500);
        expect(motion.frame(list, existing, 1000) == null, "Existing rows stay stable");
        expect(motion.frame(list, bottom, 1000) == null, "Prefetched offscreen row does not start");
        bottom.top = 470;
        bottom.bottom = 534;
        SystemClock.now = 1030;
        motion.scroll(30, 500);
        var start = motion.frame(list, bottom, 1030);
        expect(start != null && start.offset == 72 && start.scale == .82f && start.alpha == 0, "Enter from bottom");
        expect(motion.frame(list, bottom, 1030) == start, "Surface and content share one frame");
        var mid = motion.frame(list, bottom, 1130);
        expect(mid.alpha > 0 && mid.scale > .82f && mid.offset < 72, "Fade, scale, and slide together");
        var bounce = motion.frame(list, bottom, 1270);
        expect(bounce.scale > 1 && bounce.offset < 0 && bounce.alpha == 1, "Soft spring overshoot");

        SystemClock.now = 1300;
        var top = new View(-20, 44);
        motion.attached(top);
        motion.scroll(-30, 500);
        var reverse = motion.frame(list, top, 1300);
        expect(reverse.offset == -72 && reverse.scale == .82f, "Enter from top after reversal");
        expect(motion.frame(list, bottom, 1300) != null, "Prior entrance settles independently");
        expect(motion.frame(list, bottom, 1700) == null, "Completed animation stops");
        top.translationX = 12;
        expect(motion.frame(list, top, 1310) == null && top.translationX == 12, "Swipe owns translation");
        motion.detached(top);
        expect(motion.frame(list, top, 1320) == null, "Detached rows are removed");

        var late = new View(470, 534);
        SystemClock.now = 1500;
        motion.attached(late);
        expect(motion.frame(list, late, 1500) == null, "Data-only insert does not trigger appearance");
        motion.clear();
        expect(motion.chat(list) == 0, "Clearing restores chat rendering");
    }
}
