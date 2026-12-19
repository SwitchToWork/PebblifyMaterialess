public class InputPlateMotionTest {
    static class AndroidUtilities {
        static int dp(int value) { return value * 3; }
    }

    float measured, visible;
    final InputPlateMotionTest animatorInputFieldHeight = this;
    float getToFactor() { return measured; }
    float getFactor() { return visible; }

    // GEOMETRY

    float top(float height, float animated, float buttons) {
        measured = height;
        visible = animated;
        // Coordinates relative to the bottom of the composer, density 3.
        return pillTop(1f, -75f, height - getInputFieldTopOffset(), 132f, buttons);
    }

    void checkMotion() {
        for (int height = 132; height <= 432; height++) {
            float growing = top(432, height, 0);
            float shrinking = top(132, height, 0);
            if (growing != shrinking || growing != -height - 13f) {
                throw new AssertionError("Layout jump at " + height);
            }
        }
        // The native one-line height varies with font size and inline-bot hints.
        for (int nativeHeight : new int[]{132, 141, 168}) {
            float top = pillTop(1f, -75f, nativeHeight, nativeHeight, 0);
            if (top != -145f || (-5f - top) != DIAM) {
                throw new AssertionError("Single-line pill is not the same diameter as the controls");
            }
        }
        float previous = top(432, 432, 1);
        for (int frame = 0; frame <= 100; frame++) {
            float remaining = 1 - frame / 100f;
            float next = top(132, 132 + 300 * remaining, remaining);
            if (next < previous || next - previous > 3.01f) throw new AssertionError("Send jump");
            previous = next;
        }
        if (previous != top(132, 132, 0)) throw new AssertionError("Delayed collapse");
        if (top(252, 252, 1) != -309f) throw new AssertionError("Missing space for controls");
        if (top(132, 132, 0.01f) < -147f) throw new AssertionError("Transparent controls reserve a row");
    }

    public static void main(String[] args) {
        new InputPlateMotionTest().checkMotion();
        float portrait = scale(1080);
        float landscape = scale(2354);
        if (Math.abs(DIAM * portrait - AndroidUtilities.dp(46)) > .01f
                || Math.abs(DIAM * landscape - AndroidUtilities.dp(46)) > .01f) {
            throw new AssertionError("Composer controls must match the header's 46dp diameter");
        }
        float headerTitleLeft = AndroidUtilities.dp(21) / 2 + AndroidUtilities.dp(46) + AndroidUtilities.dp(25) / 2;
        if (Math.abs(210f * landscape - headerTitleLeft) > 2f) {
            throw new AssertionError("The landscape composer and title pill must line up");
        }
        float leftButton = 102f * landscape;
        float rightButton = rightX(2354, landscape, 978f);
        if (Math.abs(leftButton - (2354 - rightButton)) > .01f) {
            throw new AssertionError("Side buttons must stay aligned to opposite edges");
        }
        if (rightX(2354, landscape, 870f) - 210f * landscape < 1600f) {
            throw new AssertionError("Landscape composer must occupy the available width");
        }
    }
}
