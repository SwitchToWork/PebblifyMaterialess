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
        int top, bottom, invalidations, paddingTop, paddingBottom;
        float translationX, translationY, alpha = 1;
        boolean pressed;
        View(int top, int bottom) { this.top = top; this.bottom = bottom; }
        int getTop() { return top; }
        int getBottom() { return bottom; }
        int getHeight() { return bottom - top; }
        int getPaddingTop() { return paddingTop; }
        int getPaddingBottom() { return paddingBottom; }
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
        expect(motion.frame(list, bottom, 1000, true) == null, "No animation on initial layout");
        motion.scroll(10, 500);
        expect(motion.frame(list, existing, 1000, true) == null, "Existing rows stay stable");
        expect(motion.frame(list, bottom, 1000, true) == null, "Prefetched offscreen row does not start");
        bottom.top = 470;
        bottom.bottom = 534;
        SystemClock.now = 1030;
        motion.scroll(30, 500);
        var start = motion.frame(list, bottom, 1030, true);
        expect(start != null && start.offset > 0 && start.scale < 1 && start.alpha < 1, "Enter from bottom");
        expect(motion.frame(list, bottom, 1030, true) == start, "Surface and content share one frame");
        var another = new View(440, 504);
        motion.attached(another);
        int invalidations = list.invalidations;
        expect(motion.frame(list, another, 1030, true) != null && list.invalidations == invalidations,
                "Several entering rows schedule only one invalidation per frame");
        another.top = -220;
        another.bottom = -156;
        expect(motion.frame(list, another, 1040, true) == null && !motion.hasEntrance(another),
                "Fling stops animating rows that have already left the viewport");
        var mid = motion.frame(list, bottom, 1130, true);
        expect(mid.alpha > start.alpha && mid.scale > start.scale && mid.offset < start.offset, "Fade, scale, and slide together");
        var bounce = motion.frame(list, bottom, 1270, true);
        expect(bounce.scale > 1 && bounce.offset < 0 && bounce.alpha == 1, "Soft spring overshoot");

        SystemClock.now = 1300;
        var top = new View(-20, 44);
        motion.attached(top);
        motion.scroll(-30, 500);
        var reverse = motion.frame(list, top, 1300, true);
        expect(reverse.offset < 0 && reverse.scale < 1, "Enter from top after reversal");
        expect(motion.frame(list, bottom, 1300, true) != null, "Prior entrance settles independently");
        expect(motion.frame(list, bottom, 1700, true) == null, "Completed animation stops");
        top.translationX = 12;
        expect(motion.frame(list, top, 1310, true) == null && top.translationX == 12, "Swipe owns translation");
        motion.detached(top);
        expect(motion.frame(list, top, 1320, true) == null, "Detached rows are removed");

        var late = new View(470, 534);
        SystemClock.now = 1500;
        motion.attached(late);
        expect(motion.frame(list, late, 1500, true) == null, "Data-only insert does not trigger appearance");
        motion.clear();
        expect(motion.chat(list) == 0, "Clearing restores chat rendering");

        SystemClock.now = 2000;
        var slow = new ScrollMotion();
        var gentle = new View(470, 534);
        slow.attached(gentle);
        slow.scroll(1, 500);
        var slowFrame = slow.frame(list, gentle, 2000, true);
        var fast = new ScrollMotion();
        var strong = new View(470, 534);
        fast.attached(strong);
        fast.scroll(100, 500);
        var fastFrame = fast.frame(list, strong, 2000, true);
        expect(slowFrame.offset < fastFrame.offset && slowFrame.scale > fastFrame.scale
                && slowFrame.alpha > fastFrame.alpha, "Slow entries are gentler");
        expect(fast.frame(list, strong, 2340, true) == null && slow.frame(list, gentle, 2340, true) != null,
                "Fast entries settle sooner");
        expect(slow.blurRadius(2000) == 0 && fast.blurRadius(2000) == 22, "Blur follows speed and is capped");
        expect(fast.blurRadius(2080) < fast.blurRadius(2000) && fast.blurRadius(2500) == 0,
                "Blur smoothly returns to sharp after the last scroll");

        SystemClock.now = 2000;
        var dockList = new View(0, 500);
        dockList.paddingBottom = 96;
        var dockRow = new View(455, 519);
        var underDock = new ScrollMotion();
        underDock.attached(dockRow);
        underDock.scroll(10, 500);
        expect(underDock.frame(dockList, dockRow, 2000, true) == null, "Clipped padding stays outside the viewport");
        var underDockStart = underDock.frame(dockList, dockRow, 2000, false);
        expect(underDockStart != null && underDockStart.offset > 0, "Unclipped dock padding starts the entrance");
        dockRow.top = 390;
        dockRow.bottom = 454;
        var underDockMid = underDock.frame(dockList, dockRow, 2080, false);
        expect(underDockMid != null && underDockMid.offset < underDockStart.offset, "Entrance is already progressing above the dock");
        dockRow.top = 500;
        dockRow.bottom = 564;
        expect(underDock.frame(dockList, dockRow, 2100, false) == null, "Actual viewport exit settles the row");

        BuiltInFeatures.distance = 0;
        BuiltInFeatures.scale = 0;
        BuiltInFeatures.speed = 150;
        BuiltInFeatures.bounce = 0;
        var custom = new ScrollMotion();
        var sample = new View(470, 534);
        custom.attached(sample);
        custom.scroll(100, 500);
        var customized = custom.frame(list, sample, 2000, true);
        expect(customized.offset == 0 && customized.scale == 1, "Distance and scale sliders change real entrances");
        expect(custom.frame(list, sample, 2230, true) == null, "Speed control advances the spring");
        expect(ScrollMotion.springProgress(250, ScrollMotion.dampingFor(0)) < 1f, "No bounce uses critical damping");
        expect(ScrollMotion.springProgress(250, ScrollMotion.dampingFor(100)) > 1f, "More bounce overshoots");
    }
}
