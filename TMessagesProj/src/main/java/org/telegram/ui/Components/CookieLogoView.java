package org.telegram.ui.Components;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.core.content.ContextCompat;

/**
 * Логотип: тёмный круг + вращающийся цветок + неподвижный самолётик.
 * Ресурсы: R.drawable.cookie_logo_bg / cookie_logo_flower / cookie_logo_plane
 * (если R в проекте импортируется иначе, поправь import под свой пакет).
 */
public class CookieLogoView extends View {

    private final Drawable bg, flower, plane;
    private final ValueAnimator animator;
    private float angle;

    public CookieLogoView(Context context) {
        super(context);
        bg = ContextCompat.getDrawable(context, org.telegram.messenger.R.drawable.cookie_logo_bg);
        flower = ContextCompat.getDrawable(context, org.telegram.messenger.R.drawable.cookie_logo_flower);
        plane = ContextCompat.getDrawable(context, org.telegram.messenger.R.drawable.cookie_logo_plane);
        animator = ValueAnimator.ofFloat(0f, 360f);
        animator.setDuration(12000);              // один оборот за 12 секунд
        animator.setInterpolator(new LinearInterpolator());
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.addUpdateListener(a -> {
            angle = (float) a.getAnimatedValue();
            invalidate();
        });
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); animator.start(); }
    @Override protected void onDetachedFromWindow() { animator.cancel(); super.onDetachedFromWindow(); }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        bg.setBounds(0, 0, w, h);
        bg.draw(canvas);
        canvas.save();
        canvas.rotate(angle, w / 2f, h / 2f);
        flower.setBounds(0, 0, w, h);
        flower.draw(canvas);
        canvas.restore();
        plane.setBounds(0, 0, w, h);
        plane.draw(canvas);
    }
}
