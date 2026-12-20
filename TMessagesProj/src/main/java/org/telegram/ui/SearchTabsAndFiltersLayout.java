package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;

public class SearchTabsAndFiltersLayout extends FrameLayout implements Theme.Colorable {
    private final Path clipPath = new Path();
    private BlurredBackgroundDrawable blurredBackgroundDrawable;
    private boolean materialFolderStyle;

    public void setMaterialFolderStyle(boolean enabled) {
        if (materialFolderStyle == enabled) return;
        materialFolderStyle = enabled;
        setBlurredBackground(blurredBackgroundDrawable);
        invalidate();
    }

    public SearchTabsAndFiltersLayout(@NonNull Context context) {
        super(context);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        clipPath.rewind();
        clipPath.addRoundRect(dp(9), dp(9), w - dp(9), h - dp(9),
                dp(16), dp(16), Path.Direction.CW);
    }

    @Override
    protected void dispatchDraw(@NonNull Canvas canvas) {
        if (materialFolderStyle) {
            super.dispatchDraw(canvas);
            return;
        }
        canvas.save();
        canvas.clipPath(clipPath);
        super.dispatchDraw(canvas);
        canvas.restore();
    }

    public void setBlurredBackground(BlurredBackgroundDrawable drawable) {
        blurredBackgroundDrawable = drawable;
        if (materialFolderStyle) {
            setBackground(null);
        } else if (app.exteraless.features.BuiltInFeatures.expressiveSettings()) {
            setBackground(Theme.createRoundRectDrawable(dp(24), Theme.getColor(Theme.key_windowBackgroundWhite)));
        } else {
            setBackground(drawable);
        }
    }

    @Override
    public void updateColors() {
        if (materialFolderStyle) {
            return;
        }
        if (app.exteraless.features.BuiltInFeatures.expressiveSettings()) {
            setBackground(Theme.createRoundRectDrawable(dp(24), Theme.getColor(Theme.key_windowBackgroundWhite)));
        } else if (blurredBackgroundDrawable != null) {
            blurredBackgroundDrawable.updateColors();
        }
    }
}
