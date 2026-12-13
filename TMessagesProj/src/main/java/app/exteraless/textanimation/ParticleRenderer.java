package app.exteraless.textanimation;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.widget.EditText;
import java.util.Iterator;

final class ParticleRenderer {
    private final ViewHelper helper;
    private final Settings settings;
    private final TiltSensor tilt;

    ParticleRenderer(Settings settings, ViewHelper viewHelper, TiltSensor tiltSensor) {
        this.settings = settings;
        this.helper = viewHelper;
        this.tilt = tiltSensor;
    }

    void drawParticles(EditText editText, Canvas canvas, AnimationState animationState) {
        float f;
        Particle particle;
        Particle particle2;
        if (animationState.particlePaint == null) {
            animationState.particlePaint = new Paint(1);
        }
        if (animationState.particleStrokePaint == null) {
            animationState.particleStrokePaint = new Paint(1);
            animationState.particleStrokePaint.setStyle(Paint.Style.STROKE);
            animationState.particleStrokePaint.setStrokeCap(Paint.Cap.ROUND);
        }
        if (animationState.particleTextPaint == null) {
            animationState.particleTextPaint = new Paint(1);
            animationState.particleTextPaint.setTextAlign(Paint.Align.CENTER);
        }
        animationState.particleTextPaint.setTypeface(editText.getPaint().getTypeface());
        this.tilt.ensure(editText);
        long jCurrentTimeMillis = System.currentTimeMillis();
        int i = 0;
        boolean z = animationState.lastParticleUpdateTime == 0 || jCurrentTimeMillis - animationState.lastParticleUpdateTime >= 4;
        long jMax = animationState.lastParticleUpdateTime == 0 ? 16L : Math.max(8L, Math.min(48L, jCurrentTimeMillis - animationState.lastParticleUpdateTime));
        if (z) {
            animationState.lastParticleUpdateTime = jCurrentTimeMillis;
        }
        float scrollX = editText.getScrollX();
        float width = scrollX + editText.getWidth();
        float fMin = 1.0f;
        float scrollY = (editText.getScrollY() + editText.getHeight()) - this.helper.dp(editText, 1.0f);
        if (this.settings.tiltWindEnabled && this.tilt.tiltRegistered) {
            float fMin2 = Math.min(1.5f, this.settings.tiltWindStrength / 100.0f);
            float f2 = this.tilt.tiltX * fMin2;
            fMin = 1.0f + ((this.tilt.tiltY - 1.0f) * Math.min(1.0f, fMin2));
            f = f2;
        } else {
            f = 0.0f;
        }
        boolean z2 = this.settings.cursorPushParticles && this.settings.cursorEnabled && animationState.cursorX >= 0.0f && animationState.cursorMotion > 0.6f;
        float fDp = z2 ? this.helper.dp(editText, 30.0f) : 0.0f;
        float fMin3 = z2 ? Math.min(2.4f, animationState.cursorMotion * 0.11f) : 0.0f;
        Iterator<Particle> it = animationState.particles.iterator();
        while (it.hasNext()) {
            Particle next = it.next();
            if (next.delay > 0.0f) {
                fMin3 = fMin3;
                fDp = fDp;
                fMin = fMin;
                f = f;
                particle = next;
            } else {
                int iMax = Math.max(i, Math.min(255, (int) (next.fade() * 255.0f)));
                if (iMax <= 0) {
                    particle2 = next;
                } else {
                    particle2 = next;
                    drawParticleShape(canvas, animationState, particle2, iMax, next.color);
                }
                if (!z2 || !z) {
                    particle = particle2;
                } else {
                    particle = particle2;
                    particle.applyPush(animationState.cursorX, animationState.cursorY, fDp, fMin3);
                }
            }
            if (z) {
                if (particle.bounded) {
                    particle.setBounds(scrollX, width, scrollY);
                }
                fMin = fMin;
                if (!particle.update(jMax, f, fMin)) {
                    it.remove();
                }
                i = 0;
            } else {
                fMin = fMin;
                i = 0;
            }
        }
        if (animationState.particles.isEmpty()) {
            animationState.lastParticleUpdateTime = 0L;
        }
    }

    private void drawParticleShape(Canvas canvas, AnimationState animationState, Particle particle, int i, int i2) {
        if (particle.style == 1) {
            drawSparkParticle(canvas, animationState, particle, i, i2);
            return;
        }
        if (particle.style == 2) {
            drawSnowParticle(canvas, animationState, particle, i, i2);
            return;
        }
        if (particle.style == 3) {
            drawSakuraParticle(canvas, animationState, particle, i, i2);
        } else if (particle.style == 4 || particle.style == 5) {
            drawTextParticle(canvas, animationState, particle, i, i2);
        } else {
            drawDustParticle(canvas, animationState, particle, i, i2);
        }
    }

    private float flickerFactor(Particle particle) {
        if (particle.flickerSpeed <= 0.0f) {
            return 1.0f;
        }
        return (((float) Math.sin((particle.time * particle.flickerSpeed) + particle.flickerPhase)) * 0.2f) + 0.8f;
    }

    private void setPaintColor(Paint paint, int i, int i2) {
        paint.setARGB(i2, (i >> 16) & 255, (i >> 8) & 255, i & 255);
    }

    private void drawDustParticle(Canvas canvas, AnimationState animationState, Particle particle, int i, int i2) {
        Paint paint = animationState.particlePaint;
        int iFlickerFactor = (int) (i * flickerFactor(particle));
        float fMax = Math.max(0.8f, particle.size * (((1.0f - particle.life) * 0.4f) + 0.5f) * 0.5f);
        float f = iFlickerFactor;
        setPaintColor(paint, lightenColor(i2, 0.3f), Math.min(255, (int) (0.32f * f)));
        canvas.drawCircle(particle.x, particle.y, fMax * 2.0f, paint);
        setPaintColor(paint, i2, (int) (0.88f * f));
        canvas.drawCircle(particle.x, particle.y, fMax, paint);
        if (particle.life > 0.5f) {
            setPaintColor(paint, lightenColor(i2, 0.7f), Math.min(255, (int) (f * (particle.life - 0.5f) * 2.0f * 0.85f)));
            canvas.drawCircle(particle.x, particle.y, fMax * 0.45f, paint);
        }
    }

    private void drawSparkParticle(Canvas canvas, AnimationState animationState, Particle particle, int i, int i2) {
        float fSin;
        float f;
        int iFlickerFactor = (int) (i * flickerFactor(particle));
        float fMax = Math.max(1.0f, particle.size * ((particle.life * 0.55f) + 0.45f));
        float fSqrt = (float) Math.sqrt((particle.vx * particle.vx) + (particle.vy * particle.vy));
        if (fSqrt > 0.05f) {
            f = particle.vx / fSqrt;
            fSin = particle.vy / fSqrt;
        } else {
            double radians = Math.toRadians(particle.rotation);
            float fCos = (float) Math.cos(radians);
            fSin = (float) Math.sin(radians);
            f = fCos;
        }
        float fMin = Math.min(7.0f * fMax, (1.6f * fMax) + (fSqrt * 3.2f));
        Paint paint = animationState.particleStrokePaint;
        float f2 = iFlickerFactor;
        setPaintColor(paint, i2, (int) (f2 * 0.45f));
        paint.setStrokeWidth(Math.max(1.0f, 0.3f * fMax));
        float f3 = f * fMin;
        float f4 = fSin * fMin;
        canvas.drawLine(particle.x - f3, particle.y - f4, particle.x, particle.y, paint);
        setPaintColor(paint, lightenColor(i2, (particle.life * 0.25f) + 0.35f), (int) (f2 * 0.85f));
        paint.setStrokeWidth(Math.max(1.0f, 0.42f * fMax));
        canvas.drawLine(particle.x - (f3 * 0.45f), particle.y - (f4 * 0.45f), particle.x, particle.y, paint);
        Paint paint2 = animationState.particlePaint;
        setPaintColor(paint2, lightenColor(i2, Math.min(0.9f, (particle.life * 0.35f) + 0.55f)), iFlickerFactor);
        canvas.drawCircle(particle.x, particle.y, Math.max(1.0f, fMax * 0.46f), paint2);
    }

    private void drawSnowParticle(Canvas canvas, AnimationState animationState, Particle particle, int i, int i2) {
        float fMax = Math.max(2.0f, particle.size * ((particle.life * 0.45f) + 0.55f));
        int iLightenColor = lightenColor(i2, 0.6f);
        Paint paint = animationState.particlePaint;
        float f = i;
        setPaintColor(paint, iLightenColor, (int) (0.16f * f));
        canvas.drawCircle(particle.x, particle.y, fMax * 0.85f, paint);
        Paint paint2 = animationState.particleStrokePaint;
        setPaintColor(paint2, iLightenColor, Math.max(32, i));
        paint2.setStrokeWidth(Math.max(1.0f, 0.13f * fMax));
        canvas.save();
        canvas.rotate(particle.rotation, particle.x, particle.y);
        float fMax2 = Math.max(2.0f, 0.5f * fMax);
        for (int i3 = 0; i3 < 3; i3++) {
            canvas.rotate(60.0f, particle.x, particle.y);
            canvas.drawLine(particle.x - fMax2, particle.y, particle.x + fMax2, particle.y, paint2);
            float f2 = fMax2 * 0.35f;
            float f3 = fMax2 * 0.38f;
            canvas.drawLine(particle.x + f3, particle.y, (particle.x + f3) - f2, particle.y - f2, paint2);
            canvas.drawLine(particle.x + f3, particle.y, (particle.x + f3) - f2, particle.y + f2, paint2);
        }
        canvas.restore();
        setPaintColor(paint, lightenColor(i2, 0.85f), (int) (f * 0.9f));
        canvas.drawCircle(particle.x, particle.y, Math.max(1.0f, fMax * 0.1f), paint);
    }

    private void drawSakuraParticle(Canvas canvas, AnimationState animationState, Particle particle, int i, int i2) {
        Paint paint = animationState.particlePaint;
        float fMax = Math.max(2.0f, particle.size * ((particle.life * 0.45f) + 0.55f));
        Path path = animationState.particlePath;
        if (path == null) {
            path = new Path();
            animationState.particlePath = path;
        } else {
            path.reset();
        }
        float fMax2 = Math.max(2.0f, 0.62f * fMax);
        float fMax3 = Math.max(3.0f, particle.stretch * fMax);
        float f = -fMax3;
        float f2 = f * 0.5f;
        path.moveTo(0.0f, f2);
        float f3 = f * 0.58f;
        float f4 = fMax3 * 0.02f;
        float f5 = 0.42f * fMax3;
        path.cubicTo(fMax2 * 0.95f, f3, fMax2 * 1.03f, f4, fMax2 * 0.22f, f5);
        float f6 = fMax3 * 0.49f;
        float f7 = fMax3 * 0.52f;
        Path path2 = path;
        path2.cubicTo(fMax2 * 0.1f, f6, fMax2 * 0.04f, f7, 0.0f, fMax3 * 0.56f);
        float f8 = -fMax2;
        path2.cubicTo(f8 * 0.04f, f7, f8 * 0.1f, f6, f8 * 0.22f, f5);
        path2.cubicTo(f8 * 1.03f, f4, f8 * 0.95f, f3, 0.0f, f2);
        canvas.save();
        canvas.translate(particle.x, particle.y);
        canvas.rotate(particle.rotation);
        canvas.save();
        canvas.scale(1.3f, 1.24f);
        float f9 = i;
        setPaintColor(paint, lightenColor(i2, 0.45f), (int) (f9 * 0.22f));
        canvas.drawPath(path, paint);
        canvas.restore();
        setPaintColor(paint, i2, Math.max(24, i));
        canvas.drawPath(path, paint);
        canvas.save();
        canvas.scale(0.55f, 0.55f);
        canvas.translate(0.0f, f * 0.1f);
        setPaintColor(paint, lightenColor(i2, 0.35f), (int) (f9 * 0.45f));
        canvas.drawPath(path, paint);
        canvas.restore();
        Paint paint2 = animationState.particleStrokePaint;
        setPaintColor(paint2, mixColor(i2, 14706586, 0.55f), Math.min(160, Math.max(28, (i * 11) / 20)));
        paint2.setStrokeWidth(Math.max(1.0f, fMax * 0.08f));
        canvas.drawLine(0.0f, f * 0.28f, 0.0f, fMax3 * 0.38f, paint2);
        canvas.restore();
    }

    private void drawTextParticle(Canvas canvas, AnimationState animationState, Particle particle, int i, int i2) {
        Paint paint = animationState.particleTextPaint;
        float fMax = Math.max(6.0f, particle.size);
        float f = particle.style == 5 ? 1.0f : 0.55f + (particle.life * 0.45f);
        setPaintColor(paint, i2, i);
        paint.setTextSize(fMax);
        canvas.save();
        canvas.translate(particle.x, particle.y);
        canvas.rotate(particle.rotation);
        canvas.scale(f, f);
        canvas.drawText(particle.text, 0.0f, fMax * 0.35f, paint);
        canvas.restore();
    }

    private int lightenColor(int i, float f) {
        int i2 = (i >> 16) & 255;
        int i3 = (i >> 8) & 255;
        int i4 = i & 255;
        return (i4 + ((int) ((255 - i4) * f))) | ((i2 + ((int) ((255 - i2) * f))) << 16) | ((i3 + ((int) ((255 - i3) * f))) << 8);
    }

    private int mixColor(int i, int i2, float f) {
        float fMax = Math.max(0.0f, Math.min(1.0f, f));
        int i3 = (i >> 16) & 255;
        int i4 = (i >> 8) & 255;
        int i5 = i & 255;
        return ((int) (i5 + (((i2 & 255) - i5) * fMax))) | (((int) (i3 + ((((i2 >> 16) & 255) - i3) * fMax))) << 16) | (((int) (i4 + ((((i2 >> 8) & 255) - i4) * fMax))) << 8);
    }
}
