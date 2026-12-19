package app.exteraless.textanimation;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import java.lang.ref.WeakReference;

final class ParticleOverlay {
    private final int[] location = new int[2];
    private final ParticleRenderer particles;
    private final Settings settings;

    ParticleOverlay(Settings settings, ParticleRenderer particleRenderer) {
        this.settings = settings;
        this.particles = particleRenderer;
    }

    boolean sync(EditText editText, AnimationState animationState) {
        try {
            if (this.settings.particlesOverlayEnabled && !animationState.particles.isEmpty() && editText.getWindowToken() != null) {
                View rootView = editText.getRootView();
                ViewGroup viewGroup = animationState.overlayHost == null ? null : animationState.overlayHost.get();
                if (viewGroup != null && viewGroup == rootView && animationState.overlayDrawable != null) {
                    return true;
                }
                detach(animationState);
                if ((rootView instanceof ViewGroup) && rootView != editText) {
                    ViewGroup viewGroup2 = (ViewGroup) rootView;
                    Layer layer = new Layer(editText, animationState, viewGroup2);
                    layer.setBounds(0, 0, viewGroup2.getWidth(), viewGroup2.getHeight());
                    viewGroup2.getOverlay().add(layer);
                    animationState.overlayHost = new WeakReference<>(viewGroup2);
                    animationState.overlayDrawable = layer;
                    return true;
                }
                return false;
            }
            detach(animationState);
            return false;
        } catch (Throwable th) {
            AnimLog.report("overlay sync", th);
            detach(animationState);
            return false;
        }
    }

    void invalidate(AnimationState animationState) {
        ViewGroup viewGroup = animationState.overlayHost == null ? null : animationState.overlayHost.get();
        if (viewGroup != null && animationState.overlayDrawable != null) {
            viewGroup.invalidate();
        }
    }

    void detach(AnimationState animationState) {
        Drawable drawable = animationState.overlayDrawable;
        ViewGroup viewGroup = animationState.overlayHost == null ? null : animationState.overlayHost.get();
        animationState.overlayDrawable = null;
        animationState.overlayHost = null;
        if (drawable == null || viewGroup == null) {
            return;
        }
        try {
            viewGroup.getOverlay().remove(drawable);
            viewGroup.invalidate();
        } catch (Throwable th) {
            AnimLog.report("overlay detach", th);
        }
    }

    private final class Layer extends Drawable {
        private final WeakReference<ViewGroup> hostRef;
        private final AnimationState state;
        private final WeakReference<EditText> viewRef;

        Layer(EditText editText, AnimationState animationState, ViewGroup viewGroup) {
            this.viewRef = new WeakReference<>(editText);
            this.hostRef = new WeakReference<>(viewGroup);
            this.state = animationState;
        }

        @Override // android.graphics.drawable.Drawable
        public void draw(Canvas canvas) {
            try {
                EditText editText = this.viewRef.get();
                ViewGroup viewGroup = this.hostRef.get();
                if (editText != null && viewGroup != null && this.state.overlayDrawable == this && !this.state.particles.isEmpty() && editText.getWindowToken() != null && editText.isShown()) {
                    editText.getLocationInWindow(ParticleOverlay.this.location);
                    float f = ParticleOverlay.this.location[0];
                    float f2 = ParticleOverlay.this.location[1];
                    viewGroup.getLocationInWindow(ParticleOverlay.this.location);
                    float scrollX = f + ((viewGroup.getScrollX() - ParticleOverlay.this.location[0]) - editText.getScrollX());
                    float scrollY = f2 + ((viewGroup.getScrollY() - ParticleOverlay.this.location[1]) - editText.getScrollY());
                    int iSave = canvas.save();
                    try {
                        canvas.translate(scrollX, scrollY);
                        ParticleOverlay.this.particles.drawParticles(editText, canvas, this.state);
                    } finally {
                        canvas.restoreToCount(iSave);
                    }
                }
            } catch (Throwable th) {
                AnimLog.report("overlay draw", th);
            }
        }

        @Override // android.graphics.drawable.Drawable
        public void setAlpha(int i) {
        }

        @Override // android.graphics.drawable.Drawable
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override // android.graphics.drawable.Drawable
        public int getOpacity() {
            return -3;
        }
    }
}
