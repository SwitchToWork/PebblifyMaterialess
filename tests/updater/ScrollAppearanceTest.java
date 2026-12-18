import java.util.IdentityHashMap;

public class ScrollAppearanceTest {
    static class SystemClock {
        static long now = 1000;
        static long uptimeMillis() { return now; }
    }
    static class BuiltInFeatures {
        static int speed = 100, distance = 100, scale = 100, bounce = 50;
        static int scrollAppearSpeed() { return speed; }
        static int scrollAppearDistance() { return distance; }
        static int scrollAppearScale() { return scale; }
        static int scrollAppearBounce() { return bounce; }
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
        expect(start != null && start.offset > 0 && start.scale < 1 && start.alpha < 1, "Enter from bottom");
        expect(motion.frame(list, bottom, 1030) == start, "Surface and content share one frame");
        var another = new View(440, 504);
        motion.attached(another);
        int invalidations = list.invalidations;
        expect(motion.frame(list, another, 1030) != null && list.invalidations == invalidations,
                "Several entering rows schedule only one invalidation per frame");
        another.top = -220;
        another.bottom = -156;
        expect(motion.frame(list, another, 1040) == null && !motion.hasEntrance(another),
                "Fling stops animating rows that have already left the viewport");
        var mid = motion.frame(list, bottom, 1130);
        expect(mid.alpha > start.alpha && mid.scale > start.scale && mid.offset < start.offset, "Fade, scale, and slide together");
        var bounce = motion.frame(list, bottom, 1270);
        expect(bounce.scale > 1 && bounce.offset < 0 && bounce.alpha == 1, "Soft spring overshoot");

        SystemClock.now = 1300;
        var top = new View(-20, 44);
        motion.attached(top);
        motion.scroll(-30, 500);
        var reverse = motion.frame(list, top, 1300);
        expect(reverse.offset < 0 && reverse.scale < 1, "Enter from top after reversal");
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

        SystemClock.now = 2000;
        var slow = new ScrollMotion();
        var gentle = new View(470, 534);
        slow.attached(gentle);
        slow.scroll(1, 500);
        var slowFrame = slow.frame(list, gentle, 2000);
        var fast = new ScrollMotion();
        var strong = new View(470, 534);
        fast.attached(strong);
        fast.scroll(100, 500);
        var fastFrame = fast.frame(list, strong, 2000);
        expect(slowFrame.offset < fastFrame.offset && slowFrame.scale > fastFrame.scale
                && slowFrame.alpha > fastFrame.alpha, "Slow entries are gentler");
        expect(fast.frame(list, strong, 2340) == null && slow.frame(list, gentle, 2340) != null,
                "Fast entries settle sooner");
        expect(slow.blurRadius(2000) == 0 && fast.blurRadius(2000) == 22, "Blur follows speed and is capped");
        expect(fast.blurRadius(2080) < fast.blurRadius(2000) && fast.blurRadius(2500) == 0,
                "Blur smoothly returns to sharp after the last scroll");

        BuiltInFeatures.distance = 0;
        BuiltInFeatures.scale = 0;
        BuiltInFeatures.speed = 150;
        BuiltInFeatures.bounce = 0;
        var custom = new ScrollMotion();
        var sample = new View(470, 534);
        custom.attached(sample);
        custom.scroll(100, 500);
        var customized = custom.frame(list, sample, 2000);
        expect(customized.offset == 0 && customized.scale == 1, "Distance and scale sliders change real entrances");
        expect(custom.frame(list, sample, 2230) == null, "Speed control advances the spring");
        expect(ScrollMotion.springProgress(250, ScrollMotion.dampingFor(0)) < 1f, "No bounce uses critical damping");
        expect(ScrollMotion.springProgress(250, ScrollMotion.dampingFor(100)) > 1f, "More bounce overshoots");
    }
}
