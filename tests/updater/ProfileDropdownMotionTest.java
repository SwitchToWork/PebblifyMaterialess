public class ProfileDropdownMotionTest {
    static class Build { static class VERSION { static int SDK_INT = 31; } }
    static class AndroidUtilities { static int dp(int value) { return value; } }
    static class Shader { enum TileMode { CLAMP } }
    static class RenderEffect {
        final float radius;
        RenderEffect(float radius) { this.radius = radius; }
        static RenderEffect createBlurEffect(float x, float y, Shader.TileMode mode) {
            if (x != y) throw new AssertionError("Background blur must be uniform");
            return new RenderEffect(x);
        }
    }
    static class View {
        boolean hardware = true;
        RenderEffect effect;
        boolean isHardwareAccelerated() { return hardware; }
        void setRenderEffect(RenderEffect effect) { this.effect = effect; }
    }

    // PRODUCTION_MOTION

    public static void main(String[] args) {
        View view = new View();
        ProfileDropdownMotion motion = new ProfileDropdownMotion(view);
        check(ProfileDropdownMotion.offset(800, 0) == -800, "Open from above");
        check(ProfileDropdownMotion.offset(800, 1) == 0, "Final position");
        check(ProfileDropdownMotion.alpha(-1) == 0 && ProfileDropdownMotion.alpha(2) == 1, "Clamped opacity");
        check(ProfileDropdownMotion.alpha(.1f) < .1f && ProfileDropdownMotion.alpha(.9f) > .9f, "Soft fade endpoints");
        motion.update(.5f);
        check(view.effect != null && view.effect.radius == 12, "Mid-transition blur");
        motion.update(1f);
        check(view.effect == null, "Opening ends with no blur");
        motion.update(.5f);
        motion.update(0f);
        check(view.effect == null, "Closing ends with no blur");
        motion.update(.5f);
        motion.clear();
        check(view.effect == null, "Cancellation clears blur");
        Build.VERSION.SDK_INT = 30;
        motion.update(.5f);
        check(view.effect == null, "Older Android fallback");
        Build.VERSION.SDK_INT = 31;
        view.hardware = false;
        motion.update(.5f);
        check(view.effect == null, "Software rendering fallback");
    }

    static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
