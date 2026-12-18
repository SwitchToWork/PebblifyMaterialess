package app.exteraless.appicons;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.view.View;
import android.graphics.Bitmap;

import androidx.core.graphics.ColorUtils;

import app.exteraless.appearance.FloatingDockConfig;
import app.exteraless.settingslist.ExpressiveStyle;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AnimatedTextView;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.LauncherIconController.LauncherIcon;

public class AppIconHeroView extends LinearLayout {

    public static final int PREVIEW_DP = 148;
    private static final int COLLAPSED_DP = 40;

    private final Theme.ResourcesProvider resourcesProvider;
    private final IconPreviewView preview;
    private final FrameLayout strip;
    private final IconPreviewView previousPreview, nextPreview;
    private final TextView customPreview;
    private final AnimatedTextView title;
    private final AnimatedTextView subtitle;
    private LauncherIcon icon;
    private float collapse;

    public AppIconHeroView(Context context, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        this.resourcesProvider = resourcesProvider;
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        setClipChildren(false);
        setClipToPadding(false);

        strip = new FrameLayout(context);
        strip.setClipChildren(false);
        strip.setClipToPadding(false);
        addView(strip, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, PREVIEW_DP, Gravity.CENTER_HORIZONTAL));

        previousPreview = new IconPreviewView(context, 0);
        nextPreview = new IconPreviewView(context, 0);
        int side = Math.round(PREVIEW_DP * .62f);
        strip.addView(previousPreview, LayoutHelper.createFrame(side, side, Gravity.LEFT | Gravity.CENTER_VERTICAL));
        strip.addView(nextPreview, LayoutHelper.createFrame(side, side, Gravity.RIGHT | Gravity.CENTER_VERTICAL));
        customPreview = new TextView(context);
        customPreview.setText("+");
        customPreview.setTextSize(34);
        customPreview.setTypeface(AndroidUtilities.bold());
        customPreview.setGravity(Gravity.CENTER);
        customPreview.setContentDescription(FloatingDockConfig.tr("Своя иконка", "Custom icon"));
        strip.addView(customPreview, LayoutHelper.createFrame(side, side, Gravity.LEFT | Gravity.CENTER_VERTICAL));
        customPreview.setVisibility(GONE);
        previousPreview.setVisibility(GONE);
        nextPreview.setVisibility(GONE);

        preview = new IconPreviewView(context, 0);
        strip.addView(preview, LayoutHelper.createFrame(PREVIEW_DP, PREVIEW_DP, Gravity.CENTER));
        title = addText(22, true, 28, 18);
        subtitle = AppIcons.hasDescriptions() ? addText(14, false, 20, 6) : null;
        updateColors();
    }

    private AnimatedTextView addText(int sizeDp, boolean bold, int heightDp, int topDp) {
        AnimatedTextView view = new AnimatedTextView(getContext(), true, true, false);
        view.setGravity(Gravity.CENTER);
        view.setTypeface(bold ? AndroidUtilities.bold() : null);
        view.setTextSize(AndroidUtilities.dp(sizeDp));
        view.setIncludeFontPadding(false);
        view.setAllowCancel(true);
        view.setAnimationProperties(0.35f, 0, 260, CubicBezierInterpolator.EASE_OUT_QUINT);
        addView(view, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, heightDp, Gravity.CENTER_HORIZONTAL, 24, topDp, 24, 0));
        return view;
    }

    public void updateColors() {
        int color = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourcesProvider);
        title.setTextColor(color);
        ExpressiveStyle colors = new ExpressiveStyle(resourcesProvider);
        customPreview.setTextColor(colors.primary);
        customPreview.setBackground(ExpressiveStyle.shape(colors.hero, 22, 22));
        if (subtitle != null) {
            subtitle.setTextColor(ColorUtils.setAlphaComponent(color, 179));
        }
    }

    public void set(LauncherIcon icon) {
        if (this.icon == icon) {
            return;
        }
        boolean animated = this.icon != null;
        this.icon = icon;
        preview.setIcon(icon, animated);
        title.setText(AppIcons.title(icon), animated);
        if (subtitle != null) {
            CharSequence description = AppIcons.description(icon);
            subtitle.setText(TextUtils.isEmpty(description) ? "" : description, animated);
        }
    }

    public void setCustom(android.graphics.Bitmap bitmap, CharSequence name) {
        boolean animated = true;
        this.icon = null;
        preview.setCustom(bitmap);
        title.setText(name, animated);
        if (subtitle != null) {
            subtitle.setText("", animated);
        }
    }

    /** Adjacent choices frame the selected icon; the photo shortcut always comes first. */
    public void setNeighbors(LauncherIcon previous, boolean customOnLeft, Bitmap customBitmap, LauncherIcon next) {
        customPreview.setVisibility(customOnLeft && customBitmap == null ? VISIBLE : GONE);
        previousPreview.setVisibility(previous != null || customOnLeft && customBitmap != null ? VISIBLE : GONE);
        if (customOnLeft && customBitmap != null) {
            previousPreview.setCustom(customBitmap);
        } else if (previous != null) {
            previousPreview.setIcon(previous, false);
        }
        nextPreview.setVisibility(next != null ? VISIBLE : GONE);
        if (next != null) nextPreview.setIcon(next, false);
        applyCollapse();
    }

    public int neighborDirection(float x, float y) {
        x -= strip.getLeft();
        y -= strip.getTop();
        if (hitsNeighbor(previousPreview, x, y) || hitsNeighbor(customPreview, x, y)) return -1;
        return hitsNeighbor(nextPreview, x, y) ? 1 : 0;
    }

    private boolean hitsNeighbor(View view, float x, float y) {
        return view.getVisibility() == VISIBLE && view.getAlpha() > .1f &&
                x >= view.getLeft() && x < view.getRight() &&
                y >= view.getTop() && y < view.getBottom();
    }

    public void setPreviewSizeDp(int dp) {
        int size = AndroidUtilities.dp(dp);
        FrameLayout.LayoutParams center = (FrameLayout.LayoutParams) preview.getLayoutParams();
        if (center.width != size) {
            center.width = center.height = size;
            preview.requestLayout();
        }
        int side = Math.round(size * .62f);
        for (View neighbor : new View[]{previousPreview, nextPreview, customPreview}) {
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) neighbor.getLayoutParams();
            int margin = AndroidUtilities.dp(12);
            if (params.width != side || params.leftMargin != margin || params.rightMargin != margin) {
                params.width = params.height = side;
                params.leftMargin = params.rightMargin = margin;
                neighbor.requestLayout();
            }
        }
        LayoutParams stripParams = (LayoutParams) strip.getLayoutParams();
        int stripWidth = size + side * 2 + AndroidUtilities.dp(44);
        if (stripParams.height != size || stripParams.width != stripWidth) {
            stripParams.height = size;
            stripParams.width = stripWidth;
            strip.requestLayout();
        }
    }

    public int getTextBlockHeight() {
        return AndroidUtilities.dp(subtitle != null ? 46 + 26 : 46);
    }

    public float previewCenterY() {
        return getTop() + strip.getTop() + preview.getTop() + preview.getHeight() / 2f;
    }

    public void setCollapse(float collapse) {
        if (this.collapse != collapse) {
            this.collapse = collapse;
            applyCollapse();
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        applyCollapse();
    }

    private void applyCollapse() {
        float text = Math.min(1f, collapse / 0.35f);
        float neighborAlpha = .58f * (1f - text);
        previousPreview.setAlpha(neighborAlpha);
        nextPreview.setAlpha(neighborAlpha);
        customPreview.setAlpha(neighborAlpha);
        title.setAlpha(1f - text);
        title.setTranslationY(-AndroidUtilities.dp(12) * text);
        if (subtitle != null) {
            subtitle.setAlpha(1f - text);
            subtitle.setTranslationY(-AndroidUtilities.dp(12) * text);
        }
        int height = preview.getMeasuredHeight();
        if (height <= 0) {
            return;
        }
        float scale = AndroidUtilities.lerp(1f, AndroidUtilities.dp(COLLAPSED_DP) / (float) height, collapse);
        preview.setPivotX(preview.getMeasuredWidth() / 2f);
        preview.setPivotY(height / 2f);
        preview.setScaleX(scale);
        preview.setScaleY(scale);
        float target = AndroidUtilities.statusBarHeight + ActionBar.getCurrentActionBarHeight() / 2f - getTop();
        preview.setTranslationY((target - (strip.getTop() + preview.getTop() + height / 2f)) * collapse);
    }

    public void invalidateShape() {
        preview.invalidateShape();
        previousPreview.invalidateShape();
        nextPreview.invalidateShape();
    }
}
