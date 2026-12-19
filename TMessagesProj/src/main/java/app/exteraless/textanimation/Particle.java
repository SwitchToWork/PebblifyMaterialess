package app.exteraless.textanimation;

import java.util.Random;

public class Particle {
    public static final int MODE_BURST = 0;
    public static final int MODE_IMPLODE = 1;
    private static final Random RANDOM = new Random();
    private static final int[] SAKURA_PALETTE = {16766948, 16761558, 16756427, 16488636};
    public static final int STYLE_DOTS = 0;
    public static final int STYLE_FALL = 5;
    public static final int STYLE_SAKURA = 3;
    public static final int STYLE_SNOW = 2;
    public static final int STYLE_SPARKS = 1;
    public static final int STYLE_TEXT = 4;
    private static final float TWO_PI = 6.2831855f;
    public float angularVelocity;
    public float attractPull;
    public float attractRadius;
    public float attractX;
    public float attractY;
    public float boundBottom;
    public float boundLeft;
    public float boundRight;
    public boolean bounded;
    public int color;
    public float decay;
    public float delay;
    public float drag;
    public float flickerPhase;
    public float flickerSpeed;
    public float gravity;
    public float homeX;
    public float homeY;
    public float originX;
    public float originY;
    public float restitution;
    public float rotation;
    public float size;
    public int style;
    public String text;
    public float time;
    public float turbAmp;
    public float turbFreqX;
    public float turbFreqY;
    public float turbPhaseX;
    public float turbPhaseY;
    public float vx;
    public float vy;
    public float wind;
    public float wobble;
    public float wobblePhase;
    public float x;
    public float y;
    public float life = 1.0f;
    public float spinDamping = 1.0f;
    public float wobbleSpeed = 0.08f;
    public float stretch = 1.0f;
    public int mode = 0;

    public Particle(float f, float f2, int i, float f3, float f4, float f5, int i2, String str, float f6) {
        this.x = f;
        this.y = f2;
        this.originX = f;
        this.originY = f2;
        this.color = i;
        this.style = i2;
        this.text = (str == null || str.length() == 0) ? "*" : str;
        Random random = RANDOM;
        this.rotation = random.nextFloat() * 360.0f;
        this.wobblePhase = random.nextFloat() * TWO_PI;
        this.flickerPhase = random.nextFloat() * TWO_PI;
        this.turbPhaseX = random.nextFloat() * TWO_PI;
        this.turbPhaseY = random.nextFloat() * TWO_PI;
        configure(f3, Math.max(0.1f, f4), Math.max(0.1f, f5), Math.max(0.0f, f6));
    }

    private float rand(float f, float f2) {
        return f + (RANDOM.nextFloat() * (f2 - f));
    }

    private void configure(float f, float f2, float f3, float f4) {
        float f5;
        float f6;
        float fMax = Math.max(1.0f, f);
        float f7 = (0.95f * f4) + 0.35f;
        float f8 = (0.7f * f4) + 0.55f;
        int i = this.style;
        if (i == 1) {
            Random random = RANDOM;
            float fNextFloat = random.nextFloat() * TWO_PI;
            float fRand = rand(2.6f, 7.0f) * f2;
            double d = fNextFloat;
            this.vx = ((float) Math.cos(d)) * fRand * f7;
            this.vy = (((((float) Math.sin(d)) * fRand) * f8) * 0.85f) - (rand(1.2f, 2.4f) * f2);
            this.size = Math.max(1.0f, rand(fMax / 12.0f, fMax / 7.5f) * f3);
            if (random.nextFloat() < 0.3f) {
                f5 = 0.045f;
                f6 = 0.075f;
            } else {
                f5 = 0.02f;
                f6 = 0.04f;
            }
            this.decay = rand(f5, f6);
            this.gravity = 0.11f;
            this.drag = 0.055f;
            this.wind = rand(-0.012f, 0.012f) * f2;
            this.turbAmp = 0.02f * f2;
            this.turbFreqX = rand(0.14f, 0.3f);
            this.turbFreqY = rand(0.12f, 0.26f);
            this.flickerSpeed = rand(0.55f, 1.1f);
            this.angularVelocity = rand(-12.0f, 12.0f);
            return;
        }
        if (i == 2) {
            this.vx = rand(-0.8f, 0.8f) * f2 * f7;
            this.vy = rand(-0.6f, 0.25f) * f2 * f8;
            this.size = Math.max(2.0f, rand(fMax / 9.0f, fMax / 5.5f) * f3);
            this.decay = rand(0.007f, 0.015f);
            this.gravity = 0.014f;
            this.drag = 0.025f;
            this.wind = rand(0.004f, 0.014f) * f2;
            this.wobble = rand(0.45f, 1.3f);
            this.wobbleSpeed = rand(0.05f, 0.09f);
            this.angularVelocity = rand(-2.5f, 2.5f);
            this.spinDamping = 0.998f;
            this.turbAmp = f2 * 0.012f;
            this.turbFreqX = rand(0.06f, 0.14f);
            this.turbFreqY = rand(0.05f, 0.12f);
            return;
        }
        if (i == 3) {
            int[] iArr = SAKURA_PALETTE;
            this.color = iArr[RANDOM.nextInt(iArr.length)];
            this.vx = (rand(-0.9f, 1.2f) * f2 * f7 * 0.8f) + (rand(0.05f, 0.3f) * f2);
            this.vy = rand(-1.0f, 0.15f) * f2 * f8 * 0.55f;
            this.size = Math.max(2.6f, rand(fMax / 6.8f, fMax / 4.4f) * f3);
            this.decay = rand(0.006f, 0.013f);
            this.gravity = 0.03f;
            this.drag = 0.03f;
            this.wind = rand(0.004f, 0.014f) * f2 * ((0.45f * f4) + 0.55f);
            this.wobble = rand(0.8f, 1.8f) * ((0.4f * f4) + 0.6f);
            this.wobbleSpeed = rand(0.045f, 0.075f);
            this.angularVelocity = rand(-2.2f, 2.2f);
            this.spinDamping = 0.985f;
            this.stretch = rand(1.45f, 2.0f);
            this.turbAmp = 0.008f * f2;
            this.turbFreqX = rand(0.05f, 0.12f);
            this.turbFreqY = rand(0.04f, 0.1f);
            return;
        }
        if (i == 4) {
            float fRand2 = rand(-1.1f, 1.1f) - 1.5707964f;
            float fRand3 = rand(1.6f, 3.8f) * f2;
            double d2 = fRand2;
            this.vx = ((float) Math.cos(d2)) * fRand3 * f7;
            this.vy = ((float) Math.sin(d2)) * fRand3 * f8;
            this.size = Math.max(4.0f, fMax * rand(0.5f, 0.72f) * f3);
            this.decay = rand(0.014f, 0.028f);
            this.gravity = 0.09f;
            this.drag = 0.015f;
            this.wind = rand(-0.01f, 0.01f) * f2;
            this.angularVelocity = rand(-14.0f, 14.0f);
            this.spinDamping = 0.992f;
            this.turbAmp = 0.008f * f2;
            this.turbFreqX = rand(0.08f, 0.16f);
            this.turbFreqY = rand(0.07f, 0.14f);
            return;
        }
        if (i == 5) {
            this.vx = rand(-0.05f, 0.05f) * fMax * f2 * (f4 + 0.4f);
            this.vy = (-rand(0.09f, 0.18f)) * fMax * f2;
            this.size = Math.max(6.0f, fMax * f3);
            this.decay = rand(0.0045f, 0.0065f);
            this.gravity = fMax * 0.011f;
            this.drag = 0.012f;
            this.rotation = 0.0f;
            this.angularVelocity = rand(-5.0f, 5.0f);
            this.spinDamping = 0.995f;
            this.restitution = rand(0.35f, 0.5f);
            this.bounded = true;
            return;
        }
        float fNextFloat2 = RANDOM.nextFloat() * TWO_PI;
        float fRand4 = rand(0.6f, 2.6f) * f2;
        double d3 = fNextFloat2;
        this.vx = ((float) Math.cos(d3)) * fRand4 * f7;
        this.vy = (((((float) Math.sin(d3)) * fRand4) * f8) * 0.6f) - (rand(0.5f, 1.3f) * f2);
        this.size = Math.max(1.5f, rand(fMax / 11.0f, fMax / 5.5f) * f3);
        this.decay = rand(0.014f, 0.032f);
        this.gravity = 0.012f;
        this.drag = 0.05f;
        this.wind = rand(-0.01f, 0.01f) * f2;
        this.turbAmp = 0.055f * f2;
        this.turbFreqX = rand(0.11f, 0.23f);
        this.turbFreqY = rand(0.09f, 0.19f);
        this.flickerSpeed = rand(0.25f, 0.5f);
        this.angularVelocity = rand(-4.0f, 4.0f);
    }

    public void becomeImplode(float f, float f2, int i, float f3) {
        this.mode = 1;
        this.homeX = f;
        this.homeY = f2;
        this.originX = this.x;
        this.originY = this.y;
        this.delay = Math.max(0.0f, f3);
        this.decay = 16.0f / Math.max(80.0f, i);
        this.angularVelocity = rand(-9.0f, 9.0f);
    }

    public void attractTo(float f, float f2, float f3, float f4) {
        this.attractX = f;
        this.attractY = f2;
        this.attractPull = Math.max(0.0f, f3);
        this.attractRadius = Math.max(0.0f, f4);
    }

    public void setBounds(float f, float f2, float f3) {
        this.boundLeft = f;
        this.boundRight = f2;
        this.boundBottom = f3;
    }

    private void collide(float f) {
        float f2 = this.size * 0.32f;
        float f3 = this.x;
        float f4 = f3 - f2;
        float f5 = this.boundLeft;
        if (f4 < f5) {
            this.x = f5 + f2;
            float f6 = this.vx;
            if (f6 < 0.0f) {
                this.vx = (-f6) * this.restitution;
            }
        } else {
            float f7 = f3 + f2;
            float f8 = this.boundRight;
            if (f7 > f8) {
                this.x = f8 - f2;
                float f9 = this.vx;
                if (f9 > 0.0f) {
                    this.vx = (-f9) * this.restitution;
                }
            }
        }
        float f10 = this.y + f2;
        float f11 = this.boundBottom;
        if (f10 <= f11) {
            return;
        }
        this.y = f11 - f2;
        float f12 = this.vy;
        if (f12 > 0.0f) {
            this.vy = f12 >= this.gravity * 2.5f ? (-f12) * this.restitution : 0.0f;
        }
        float fPow = this.vx * ((float) Math.pow(0.9649999737739563d, f));
        this.vx = fPow;
        float fMax = (fPow / Math.max(1.0f, f2)) * 57.29578f;
        float f13 = this.angularVelocity;
        this.angularVelocity = f13 + ((fMax - f13) * Math.min(1.0f, f * 0.25f));
    }

    public void applyPush(float f, float f2, float f3, float f4) {
        if (this.mode == 1 || f3 <= 0.0f || this.delay > 0.0f) {
            return;
        }
        float f5 = this.x - f;
        float f6 = this.y - f2;
        float f7 = (f5 * f5) + (f6 * f6);
        if (f7 > f3 * f3 || f7 < 0.01f) {
            return;
        }
        float fSqrt = (float) Math.sqrt(f7);
        float f8 = 1.0f - (fSqrt / f3);
        this.vx += (f5 / fSqrt) * f8 * f4;
        this.vy += (f6 / fSqrt) * f8 * f4 * 0.6f;
    }

    public float fade() {
        float fMax = Math.max(0.0f, Math.min(1.0f, this.life));
        if (this.mode == 1) {
            double d = 1.0f - fMax;
            Double.isNaN(d);
            return (float) Math.sin(d * 3.141592653589793d);
        }
        if (this.style == 5) {
            return Math.min(1.0f, fMax / 0.2f);
        }
        return fMax * fMax * (3.0f - (fMax * 2.0f));
    }

    public boolean update(long j, float f, float f2) {
        float fMax = Math.max(0.25f, Math.min(3.0f, j / 16.0f));
        float f3 = this.delay;
        if (f3 > 0.0f) {
            this.delay = f3 - fMax;
            return true;
        }
        float f4 = this.time + fMax;
        this.time = f4;
        if (this.mode == 1) {
            float f5 = this.life - (this.decay * fMax);
            this.life = f5;
            float fMax2 = 1.0f - Math.max(0.0f, Math.min(1.0f, 1.0f - f5));
            float f6 = 1.0f - ((fMax2 * fMax2) * fMax2);
            float f7 = this.originX;
            this.x = f7 + ((this.homeX - f7) * f6);
            float f8 = this.originY;
            this.y = f8 + ((this.homeY - f8) * f6);
            this.rotation += this.angularVelocity * fMax * fMax2;
            return this.life > 0.0f;
        }
        this.wobblePhase += this.wobbleSpeed * fMax;
        float f9 = this.vx + (this.wind * fMax);
        this.vx = f9;
        if (this.turbAmp != 0.0f) {
            this.vx = f9 + (((float) Math.sin((f4 * this.turbFreqX) + this.turbPhaseX)) * this.turbAmp * fMax);
            this.vy += ((float) Math.cos((this.time * this.turbFreqY) + this.turbPhaseY)) * this.turbAmp * 0.6f * fMax;
        }
        if (this.attractPull > 0.0f) {
            float f10 = this.attractX - this.x;
            float f11 = this.attractY - this.y;
            float fSqrt = (float) Math.sqrt((f10 * f10) + (f11 * f11));
            if (fSqrt > 1.0f) {
                float f12 = this.vx;
                float f13 = this.attractPull;
                this.vx = f12 + ((f10 / fSqrt) * f13 * fMax);
                this.vy += (f11 / fSqrt) * f13 * fMax;
            }
            if (fSqrt < this.attractRadius) {
                this.life -= 0.12f * fMax;
            }
        }
        this.x += (this.vx + (this.wobble == 0.0f ? 0.0f : ((float) Math.sin(this.wobblePhase)) * this.wobble)) * fMax;
        float f14 = this.y + (this.vy * fMax);
        this.y = f14;
        if (this.style == 3 && this.wobble != 0.0f) {
            this.y = f14 + (((float) Math.cos(this.wobblePhase * 2.0f)) * this.wobble * 0.18f * fMax);
            this.rotation += ((float) Math.cos(this.wobblePhase)) * 1.9f * fMax;
        }
        float f15 = this.vx;
        float f16 = this.gravity;
        this.vx = f15 + (f * f16 * fMax);
        this.vy += f16 * f2 * fMax;
        double d = fMax;
        float fPow = (float) Math.pow(1.0f - Math.min(0.5f, this.drag), d);
        this.vx *= fPow;
        this.vy *= 1.0f - ((1.0f - fPow) * 0.55f);
        float f17 = this.rotation;
        float f18 = this.angularVelocity;
        this.rotation = f17 + (f18 * fMax);
        float f19 = this.spinDamping;
        if (f19 < 1.0f) {
            this.angularVelocity = f18 * ((float) Math.pow(f19, d));
        }
        if (this.bounded && this.boundRight > this.boundLeft) {
            collide(fMax);
        }
        float f20 = this.life - (this.decay * fMax);
        this.life = f20;
        return f20 > 0.0f;
    }
}
