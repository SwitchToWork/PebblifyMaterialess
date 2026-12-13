package app.exteraless.textanimation;

final class Easing {
    private Easing() {
    }

    static float applyEasing(int i, float f) {
        float fMax = Math.max(0.0f, Math.min(1.0f, f));
        switch (i) {
            case 1:
                return fMax;
            case Particle.STYLE_SNOW /* 2 */:
                float f2 = 1.0f - fMax;
                return 1.0f - ((f2 * f2) * f2);
            case Particle.STYLE_SAKURA /* 3 */:
                float f3 = fMax - 1.0f;
                return (2.70158f * f3 * f3 * f3) + 1.0f + (1.70158f * f3 * f3);
            case Particle.STYLE_TEXT /* 4 */:
                if (fMax <= 0.0f || fMax >= 1.0f) {
                    return fMax;
                }
                double d = fMax;
                Double.isNaN(d);
                double dPow = Math.pow(2.0d, (-10.0d) * d);
                Double.isNaN(d);
                return (float) ((dPow * Math.sin(((d * 10.0d) - 0.75d) * 2.0943951023931953d)) + 1.0d);
            case Particle.STYLE_FALL /* 5 */:
                return bounceOut(fMax);
            default:
                return easeOutQuint(fMax);
        }
    }

    private static float bounceOut(float f) {
        if (f < 0.36363637f) {
            return 7.5625f * f * f;
        }
        if (f < 0.72727275f) {
            float f2 = f - 0.54545456f;
            return (7.5625f * f2 * f2) + 0.75f;
        }
        if (f < 0.90909094f) {
            float f3 = f - 0.8181818f;
            return (7.5625f * f3 * f3) + 0.9375f;
        }
        float f4 = f - 0.95454544f;
        return (7.5625f * f4 * f4) + 0.984375f;
    }

    static float smoothStep(float f) {
        float fMax = Math.max(0.0f, Math.min(1.0f, f));
        return fMax * fMax * (3.0f - (fMax * 2.0f));
    }

    private static float easeOutQuint(float f) {
        float fMax = 1.0f - Math.max(0.0f, Math.min(1.0f, f));
        return 1.0f - ((((fMax * fMax) * fMax) * fMax) * fMax);
    }
}
