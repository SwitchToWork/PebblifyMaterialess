public class ScrollBlurLifecycleTest {
    static class Build { static class VERSION { static int SDK_INT = 37; } }
    static class SystemClock { static long uptimeMillis() { return 1000; } }
    static class BuiltInFeatures {
        static int strength = 1;
        static int scrollBlurStrength() { return strength; }
    }
    static class MaterialMotion {
        static boolean enabled = true;
        static boolean scrollBlur() { return enabled; }
    }
    static class Shader { enum TileMode { CLAMP } }
    static class RenderEffect {
        final int radius;
        static int created;
        RenderEffect(int radius) { this.radius = radius; }
        static RenderEffect createBlurEffect(float x, float y, Shader.TileMode mode) {
            if (x != 0) throw new AssertionError("Blur must be vertical");
            created++;
            return new RenderEffect((int) y);
        }
    }
    static class View {
        boolean attached = true, hardware = true;
        Runnable pending;
        RenderEffect effect;
        boolean isHardwareAccelerated() { return hardware; }
        boolean isAttachedToWindow() { return attached; }
        void postOnAnimation(Runnable frame) {
            if (pending != null) throw new AssertionError("Duplicate callback");
            pending = frame;
        }
        void removeCallbacks(Runnable frame) { if (pending == frame) pending = null; }
        void setRenderEffect(RenderEffect effect) { this.effect = effect; }
        void drawFrame() {
            if (pending == null) throw new AssertionError("Frame was not scheduled");
            Runnable frame = pending;
            pending = null;
            frame.run();
        }
    }
    static class ScrollMotion {
        int radius = 12;
        int blurRadius(long now) { return radius; }
    }

    // PRODUCTION_BLUR

    static void expect(boolean expression, String reason) {
        if (!expression) throw new AssertionError(reason);
    }
    public static void main(String[] args) {
        View view = new View();
        ScrollMotion motion = new ScrollMotion();
        ScrollBlur blur = new ScrollBlur(view);
        motion.radius = 0;
        blur.request(motion);
        expect(view.pending == null, "Slow movement schedules no render frame");
        motion.radius = 12;
        blur.request(motion);
        blur.request(motion);
        view.drawFrame();
        expect(view.effect != null && view.effect.radius == 12 && RenderEffect.created == 1, "Apply directional blur");
        view.drawFrame();
        expect(RenderEffect.created == 1, "Reuse effect at the same radius");
        motion.radius = 13;
        view.drawFrame();
        expect(view.effect.radius == 12 && RenderEffect.created == 1, "One-pixel jitter does not replace the effect");
        motion.radius = 12;
        BuiltInFeatures.strength = 0;
        view.drawFrame();
        expect(view.effect.radius == 7, "Soft intensity");
        BuiltInFeatures.strength = 2;
        view.drawFrame();
        expect(view.effect.radius == 18, "Strong intensity");
        expect(ScrollBlur.scaledRadius(22, 2) == 33, "Strong intensity is bounded");
        BuiltInFeatures.strength = 1;
        int cachedEffects = RenderEffect.created;
        motion.radius = 0;
        view.drawFrame();
        expect(view.effect == null && view.pending == null, "Stop at zero radius");
        motion.radius = 12;
        blur.request(motion);
        view.drawFrame();
        expect(RenderEffect.created == cachedEffects, "Reuse cached radius on the next gesture");
        MaterialMotion.enabled = false;
        view.drawFrame();
        expect(view.effect == null && view.pending == null, "Disabled blur clears its layer");
        MaterialMotion.enabled = true;
        blur.request(motion);
        view.drawFrame();
        blur.clear();
        expect(view.effect == null && view.pending == null, "Detach removes pending frames and effect");
        Build.VERSION.SDK_INT = 30;
        blur.request(motion);
        expect(view.pending == null && view.effect == null, "No hardware effect before Android 12");
    }
}
