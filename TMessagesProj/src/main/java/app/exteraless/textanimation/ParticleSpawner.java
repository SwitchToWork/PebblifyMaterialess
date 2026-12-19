package app.exteraless.textanimation;

import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.text.Editable;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.widget.EditText;
import java.util.Random;

final class ParticleSpawner {
    private static final int MAX_PARTICLES = 350;
    private static final int SEND_BURST_BUDGET = 260;
    private static final Random SPAWN_RANDOM = new Random();
    private final GraphemeClusters clusters;
    private final ViewHelper helper;
    private final Settings settings;

    ParticleSpawner(Settings settings, ViewHelper viewHelper, GraphemeClusters graphemeClusters) {
        this.settings = settings;
        this.helper = viewHelper;
        this.clusters = graphemeClusters;
    }

    Layout deletionLayout(EditText editText, AnimationState animationState, int i, String str) {
        Layout layoutBuildGhostLayout;
        Layout layout = editText.getLayout();
        Editable text = editText.getText();
        int length = text == null ? 0 : text.length();
        if (str.length() > 1) {
            if ((layout == null || i + str.length() > length) && (layoutBuildGhostLayout = buildGhostLayout(editText, animationState.prevText)) != null) {
                return layoutBuildGhostLayout;
            }
            return layout;
        }
        return layout;
    }

    void spawnDeleteParticles(EditText editText, AnimationState animationState, Layout layout, int i, String str, boolean z) {
        int i2;
        float f;
        float f2;
        float f3;
        float scrollX;
        float scrollY;
        if (str == null || str.length() == 0 || this.settings.particleCount <= 0 || layout == null) {
            return;
        }
        this.clusters.setText(str);
        int length = str.length();
        int i3 = 0;
        int i4 = 0;
        int i5 = 0;
        while (i4 < length) {
            int next = this.clusters.next(i4, length);
            if (!this.settings.ignoreSpaces || !str.substring(i4, next).trim().isEmpty()) {
                i5++;
            }
            i4 = next;
        }
        if (i5 == 0) {
            return;
        }
        int i6 = this.settings.particleCount;
        if (z) {
            float fMax = Math.max(0.1f, this.settings.sendBurstPower / 100.0f);
            int iMax = Math.max(1, Math.min(this.settings.particleCount, SEND_BURST_BUDGET / i5));
            if (animationState.hasSendTarget) {
                scrollX = animationState.sendTargetX;
                scrollY = animationState.sendTargetY;
            } else {
                scrollX = this.helper.isRtlView(editText) ? editText.getScrollX() - this.helper.dp(editText, 36.0f) : editText.getScrollX() + editText.getWidth() + this.helper.dp(editText, 36.0f);
                scrollY = (editText.getScrollY() + editText.getHeight()) - this.helper.dp(editText, 2.0f);
            }
            f = fMax * 0.45f;
            i2 = iMax;
            f2 = scrollX;
            f3 = scrollY;
        } else {
            i2 = i6;
            f = 0.0f;
            f2 = 0.0f;
            f3 = 0.0f;
        }
        while (i3 < length) {
            int next2 = this.clusters.next(i3, length);
            String strSubstring = str.substring(i3, next2);
            if (!this.settings.ignoreSpaces || !strSubstring.trim().isEmpty()) {
                spawnDeleteParticlesAt(editText, animationState, layout, i + i3, strSubstring, i2, f2, f3, f);
            }
            i3 = next2;
        }
    }

    private Layout buildGhostLayout(EditText editText, String str) {
        int width;
        if (str != null) {
            try {
                if (str.length() == 0 || (width = (editText.getWidth() - editText.getCompoundPaddingLeft()) - editText.getCompoundPaddingRight()) <= 0) {
                    return null;
                }
                return new StaticLayout(str, editText.getPaint(), width, Layout.Alignment.ALIGN_NORMAL, editText.getLineSpacingMultiplier(), editText.getLineSpacingExtra(), false);
            } catch (Throwable th) {
                AnimLog.report("buildGhostLayout", th);
                return null;
            }
        }
        return null;
    }

    private void spawnDeleteParticlesAt(EditText editText, AnimationState animationState, Layout layout, int i, String str, int i2, float f, float f2, float f3) {
        float f4;
        float f5;
        float fMax;
        try {
            TextPaint paint = editText.getPaint();
            if (layout != null && paint != null) {
                int i3 = 1;
                boolean z = this.settings.particleStyle == 5;
                int iMin = Math.min(z ? 1 : i2, 350 - animationState.particles.size());
                if (iMin <= 0) {
                    return;
                }
                int iMax = Math.max(0, Math.min(i, Math.max(0, layout.getText() == null ? 0 : layout.getText().length())));
                int lineForOffset = layout.getLineForOffset(iMax);
                float paddingLeft = editText.getPaddingLeft() + layout.getPrimaryHorizontal(iMax);
                float fTextTop = this.helper.textTop(editText) + layout.getLineBaseline(lineForOffset);
                float textSize = paint.getTextSize();
                float fMax2 = Math.max(1.0f, paint.measureText(str));
                if (!this.helper.isRtlGlyph(layout, iMax)) {
                    f4 = paddingLeft;
                } else {
                    f4 = paddingLeft - fMax2;
                }
                int color = paint.getColor();
                float f6 = fTextTop - (0.78f * textSize);
                float fMax3 = Math.max(1.0f, 0.82f * textSize);
                float f7 = fMax2 * 0.5f;
                float f8 = f4 + f7;
                float f9 = f6 + (0.55f * fMax3);
                float[] fArrSampleGlyphOutline = (!this.settings.glyphParticles || z) ? null : sampleGlyphOutline(animationState, paint, str, f4, fTextTop, iMin);
                float fDp = this.helper.dp(editText, 14.0f);
                int i4 = 0;
                while (true) {
                    int i5 = iMin;
                    if (i4 < i5) {
                        if (z) {
                            fMax = fTextTop - (Math.max(6.0f, this.settings.particleSize * textSize) * 0.35f);
                            f5 = f8;
                        } else if (fArrSampleGlyphOutline != null) {
                            int i6 = i4 * 2;
                            float f10 = fArrSampleGlyphOutline[i6];
                            fMax = fArrSampleGlyphOutline[i6 + 1];
                            f5 = f10;
                        } else {
                            float fMax4 = f4 + (((i4 + 0.5f) / Math.max(i3, i2)) * fMax2);
                            Random random = SPAWN_RANDOM;
                            float fNextFloat = fMax4 + ((random.nextFloat() - 0.5f) * fMax2 * 0.6f);
                            float fNextFloat2 = f6 + (random.nextFloat() * fMax3);
                            f5 = fNextFloat;
                            fMax = fNextFloat2;
                        }
                        float[] fArr = fArrSampleGlyphOutline;
                        Particle particle = new Particle(f5, fMax, color, textSize, this.settings.particleSpeed, this.settings.particleSize, this.settings.particleStyle, str, this.settings.particleSpread);
                        if (!z) {
                            float f11 = f7;
                            float fMax5 = (f5 - f8) / Math.max(1.0f, f11);
                            f7 = f11;
                            float fMax6 = (fMax - f9) / Math.max(1.0f, fMax3 * 0.5f);
                            particle.vx += fMax5 * ((this.settings.particleSpread * 0.9f) + 0.6f) * this.settings.particleSpeed;
                            particle.vy += fMax6 * 0.5f * this.settings.particleSpeed;
                        }
                        if (f3 > 0.0f) {
                            particle.attractTo(f, f2, f3, fDp);
                            particle.bounded = false;
                            particle.gravity *= 0.3f;
                            particle.decay *= 0.8f;
                            float f12 = f - f5;
                            float f13 = f2 - fMax;
                            particle.decay = Math.min(particle.decay, 0.5f / Math.min(150.0f, (((float) Math.sqrt((f12 * f12) + (f13 * f13))) / Math.max(1.0f, f3 / Math.max(0.01f, particle.drag))) + 12.0f));
                        }
                        animationState.particles.add(particle);
                        i4++;
                        fArrSampleGlyphOutline = fArr;
                        iMin = i5;
                        i3 = 1;
                    } else {
                        return;
                    }
                }
            }
        } catch (Throwable th) {
            AnimLog.report("particle spawn", th);
        }
    }

    private float[] sampleGlyphOutline(AnimationState animationState, Paint paint, String str, float f, float f2, int i) {
        Path path;
        if (i > 0 && str != null) {
            try {
                if (!str.trim().isEmpty()) {
                    Path path2 = animationState.glyphPath;
                    if (path2 == null) {
                        Path path3 = new Path();
                        animationState.glyphPath = path3;
                        path = path3;
                    } else {
                        path2.reset();
                        path = path2;
                    }
                    paint.getTextPath(str, 0, str.length(), f, f2, path);
                    if (path.isEmpty()) {
                        return null;
                    }
                    PathMeasure pathMeasure = animationState.pathMeasure;
                    if (pathMeasure == null) {
                        pathMeasure = new PathMeasure();
                        animationState.pathMeasure = pathMeasure;
                    }
                    pathMeasure.setPath(path, false);
                    float length = 0.0f;
                    int i2 = 0;
                    do {
                        length += pathMeasure.getLength();
                        i2++;
                        if (i2 >= 16) {
                            break;
                        }
                    } while (pathMeasure.nextContour());
                    if (length < 1.0f) {
                        return null;
                    }
                    float[] fArr = new float[i * 2];
                    float[] fArr2 = new float[2];
                    pathMeasure.setPath(path, false);
                    int i3 = 0;
                    int i4 = 0;
                    do {
                        float length2 = pathMeasure.getLength();
                        if (length2 > 0.5f) {
                            int iRound = Math.round(i * (length2 / length));
                            for (int i5 = 0; i5 < iRound && i4 < i; i5++) {
                                pathMeasure.getPosTan(SPAWN_RANDOM.nextFloat() * length2, fArr2, null);
                                int i6 = i4 * 2;
                                fArr[i6] = fArr2[0];
                                fArr[i6 + 1] = fArr2[1];
                                i4++;
                            }
                        }
                        i3++;
                        if (i4 >= i || i3 >= 16) {
                            break;
                        }
                    } while (pathMeasure.nextContour());
                    if (i4 == 0) {
                        return null;
                    }
                    if (i4 < i) {
                        pathMeasure.setPath(path, false);
                        float fMax = Math.max(1.0f, pathMeasure.getLength());
                        while (i4 < i) {
                            pathMeasure.getPosTan(SPAWN_RANDOM.nextFloat() * fMax, fArr2, null);
                            int i7 = i4 * 2;
                            fArr[i7] = fArr2[0];
                            fArr[i7 + 1] = fArr2[1];
                            i4++;
                        }
                    }
                    return fArr;
                }
            } catch (Throwable th) {
                AnimLog.report("sampleGlyphOutline", th);
                return null;
            }
        }
        return null;
    }

    void spawnImplodeParticles(EditText editText, AnimationState animationState, int i, String str, long j) {
        int iMin;
        try {
            Layout layout = editText.getLayout();
            TextPaint paint = editText.getPaint();
            if (layout == null || paint == null || (iMin = Math.min(this.settings.implodeCount, 350 - animationState.particles.size())) <= 0) {
                return;
            }
            Editable text = editText.getText();
            int i2 = 0;
            int iMax = Math.max(0, Math.min(i, text == null ? 0 : text.length()));
            int lineForOffset = layout.getLineForOffset(iMax);
            float paddingLeft = editText.getPaddingLeft() + layout.getPrimaryHorizontal(iMax);
            float fTextTop = this.helper.textTop(editText) + layout.getLineBaseline(lineForOffset);
            float textSize = paint.getTextSize();
            float fMax = Math.max(1.0f, paint.measureText(str));
            if (this.helper.isRtlGlyph(layout, iMax)) {
                paddingLeft -= fMax;
            }
            float f = paddingLeft + (fMax * 0.5f);
            float f2 = fTextTop - (0.32f * textSize);
            int color = paint.getColor();
            float fMax2 = Math.max(0.95f * textSize, this.helper.dp(editText, 13.0f)) * ((this.settings.particleSpread * 0.6f) + 0.7f);
            float f3 = j / 16.0f;
            int i3 = this.settings.particleStyle == 5 ? 4 : this.settings.particleStyle;
            while (i2 < iMin) {
                double d = i2;
                double d2 = iMin;
                Double.isNaN(d);
                Double.isNaN(d2);
                double d3 = (d / d2) * 3.141592653589793d * 2.0d;
                Random random = SPAWN_RANDOM;
                int i4 = i2;
                double dNextFloat = random.nextFloat();
                Double.isNaN(dNextFloat);
                double d4 = d3 + (dNextFloat * 0.8d);
                float fNextFloat = ((random.nextFloat() * 0.8f) + 0.7f) * fMax2;
                Particle particle = new Particle((((float) Math.cos(d4)) * fNextFloat) + f, f2 + (((float) Math.sin(d4)) * fNextFloat * 0.78f), color, textSize, this.settings.particleSpeed, this.settings.particleSize * 0.75f, i3, str, this.settings.particleSpread);
                particle.becomeImplode(f, f2, Math.max(140, this.settings.duration), f3);
                animationState.particles.add(particle);
                i2 = i4 + 1;
            }
        } catch (Throwable th) {
            AnimLog.report("implode spawn", th);
        }
    }

    void spawnStyledParticles(EditText editText, AnimationState animationState, int i, String str, int i2, int i3, float f) {
        int iMin;
        try {
            Layout layout = editText.getLayout();
            TextPaint paint = editText.getPaint();
            if (layout == null || paint == null || (iMin = Math.min(i2, 350 - animationState.particles.size())) <= 0) {
                return;
            }
            Editable text = editText.getText();
            int iMax = Math.max(0, Math.min(i, text == null ? 0 : text.length()));
            int lineForOffset = layout.getLineForOffset(iMax);
            float paddingLeft = editText.getPaddingLeft() + layout.getPrimaryHorizontal(iMax);
            float fTextTop = this.helper.textTop(editText) + layout.getLineBaseline(lineForOffset);
            float textSize = paint.getTextSize();
            float fMax = Math.max(1.0f, paint.measureText(str));
            if (this.helper.isRtlGlyph(layout, iMax)) {
                paddingLeft -= fMax;
            }
            int color = paint.getColor();
            for (int i4 = 0; i4 < iMin; i4++) {
                Random random = SPAWN_RANDOM;
                animationState.particles.add(new Particle(paddingLeft + (random.nextFloat() * fMax), fTextTop - (((random.nextFloat() * 0.6f) + 0.2f) * textSize), color, textSize, this.settings.particleSpeed, this.settings.particleSize * f, i3, str, this.settings.particleSpread));
            }
        } catch (Throwable th) {
            AnimLog.report("styled particle spawn", th);
        }
    }
}
