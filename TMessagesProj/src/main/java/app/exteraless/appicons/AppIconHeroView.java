package app.exteraless.appicons;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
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
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AnimatedTextView;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.LauncherIconController.LauncherIcon;

public class AppIconHeroView extends LinearLayout {

    public static final int PREVIEW_DP = 164;

    private final Theme.ResourcesProvider resourcesProvider;
    private final IconPreviewView preview;
    private final FrameLayout strip;
    private final IconPreviewView previousPreview, nextPreview, farPreviousPreview, farNextPreview;
    private final TextView customPreview;
    private final AnimatedTextView title;
    private final AnimatedTextView subtitle;
    private LauncherIcon icon;
    private ValueAnimator settleAnimator;
    private float swipePosition;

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

        previousPreview = new IconPreviewView(context, 0, app.exteraless.features.BuiltInFeatures.redesignsEnabled());
        nextPreview = new IconPreviewView(context, 0, app.exteraless.features.BuiltInFeatures.redesignsEnabled());
        farPreviousPreview = new IconPreviewView(context, 0, app.exteraless.features.BuiltInFeatures.redesignsEnabled());
        farNextPreview = new IconPreviewView(context, 0, app.exteraless.features.BuiltInFeatures.redesignsEnabled());
        int side = Math.round(PREVIEW_DP * .62f);
        strip.addView(farPreviousPreview, LayoutHelper.createFrame(side, side, Gravity.LEFT | Gravity.CENTER_VERTICAL));
        strip.addView(farNextPreview, LayoutHelper.createFrame(side, side, Gravity.RIGHT | Gravity.CENTER_VERTICAL));
        farPreviousPreview.setVisibility(GONE);
        farNextPreview.setVisibility(GONE);
        farPreviousPreview.setAlpha(0f);
        farNextPreview.setAlpha(0f);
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
        previousPreview.setAlpha(.58f);
        nextPreview.setAlpha(.58f);
        customPreview.setAlpha(.58f);

        preview = new IconPreviewView(context, 0, app.exteraless.features.BuiltInFeatures.redesignsEnabled());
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
        set(icon, true);
    }

    public void set(LauncherIcon icon, boolean fadeIcon) {
        if (this.icon == icon) {
            return;
        }
        boolean animated = this.icon != null;
        this.icon = icon;
        preview.setIcon(icon, animated && fadeIcon);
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
    public void setNeighbors(LauncherIcon previous, boolean customOnLeft, Bitmap customBitmap, LauncherIcon next,
                             LauncherIcon farPrevious, LauncherIcon farNext) {
        customPreview.setVisibility(customOnLeft && customBitmap == null ? VISIBLE : GONE);
        previousPreview.setVisibility(previous != null || customOnLeft && customBitmap != null ? VISIBLE : GONE);
        if (customOnLeft && customBitmap != null) {
            previousPreview.setCustom(customBitmap);
        } else if (previous != null) {
            previousPreview.setIcon(previous, false);
        }
        nextPreview.setVisibility(next != null ? VISIBLE : GONE);
        if (next != null) nextPreview.setIcon(next, false);
        farPreviousPreview.setVisibility(farPrevious == null ? GONE : VISIBLE);
        farNextPreview.setVisibility(farNext == null ? GONE : VISIBLE);
        if (farPrevious != null) farPreviousPreview.setIcon(farPrevious, false);
        if (farNext != null) farNextPreview.setIcon(farNext, false);
    }

    public int neighborDirection(float x, float y) {
        x -= strip.getX();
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
        for (View neighbor : new View[]{previousPreview, nextPreview, customPreview, farPreviousPreview, farNextPreview}) {
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) neighbor.getLayoutParams();
            int margin = AndroidUtilities.dp(12);
            if (params.width != side || params.leftMargin != margin || params.rightMargin != margin) {
                params.width = params.height = side;
                params.leftMargin = params.rightMargin = margin;
                neighbor.requestLayout();
            }
        }
        LayoutParams stripParams = (LayoutParams) strip.getLayoutParams();
        int stripWidth = size + side * 2 + AndroidUtilities.dp(60);
        if (stripParams.height != size || stripParams.width != stripWidth) {
            stripParams.height = size;
            stripParams.width = stripWidth;
            strip.requestLayout();
        }
    }

    public int getTextBlockHeight() {
        return AndroidUtilities.dp(subtitle != null ? 46 + 26 : 46);
    }

    public int carouselTop() {
        return strip.getTop();
    }

    public int carouselHeight() {
        return strip.getHeight();
    }

    public float previewCenterY() {
        return getTop() + strip.getTop() + preview.getTop() + preview.getHeight() / 2f;
    }

    public void setSwipeOffset(float distance) {
        int direction = distance < 0 ? 1 : -1;
        View incoming = neighbor(direction);
        float progress = distance / swipeDistance(direction);
        if (incoming.getVisibility() != VISIBLE) progress *= .16f;
        updateSwipePosition(Math.max(-1f, Math.min(1f, progress)));
    }

    public void settleSwipe() {
        settleSwipe(0, null);
    }

    public boolean isSettling() {
        return settleAnimator != null;
    }

    public void resetSwipe() {
        if (settleAnimator != null) {
            ValueAnimator animation = settleAnimator;
            settleAnimator = null;
            animation.cancel();
        }
        updateSwipePosition(0f);
    }

    public void settleSwipe(int direction, Runnable onSelected) {
        if (settleAnimator != null) return;
        ValueAnimator animation = ValueAnimator.ofFloat(swipePosition, -direction);
        settleAnimator = animation;
        float remaining = Math.min(1f, Math.abs(swipePosition + direction));
        animation.setDuration(140 + Math.round(130 * remaining));
        animation.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
        animation.addUpdateListener(a -> updateSwipePosition((float) a.getAnimatedValue()));
        animation.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animator) {
                if (settleAnimator != animation) return;
                settleAnimator = null;
                if (onSelected != null) onSelected.run();
                updateSwipePosition(0f);
            }
        });
        animation.start();
    }

    private View neighbor(int direction) {
        return direction > 0 ? nextPreview : customPreview.getVisibility() == VISIBLE ? customPreview : previousPreview;
    }

    private float swipeDistance(int direction) {
        View side = neighbor(direction);
        float distance = (strip.getWidth() - side.getWidth()) / 2f - AndroidUtilities.dp(12);
        return Math.max(1f, distance > 0 && side.getWidth() > 0 ? distance
                : (strip.getWidth() - preview.getWidth() * .62f) / 2f - AndroidUtilities.dp(12));
    }

    private void updateSwipePosition(float position) {
        swipePosition = position;
        int direction = position < 0 ? 1 : -1;
        View incoming = neighbor(direction);
        float progress = Math.abs(position);
        strip.setTranslationX(position * swipeDistance(direction));
        float sideScale = incoming.getVisibility() == VISIBLE && preview.getWidth() > 0 && incoming.getWidth() > 0
                ? (float) incoming.getWidth() / preview.getWidth() : .62f;
        preview.setScaleX(AndroidUtilities.lerp(1f, sideScale, progress));
        preview.setScaleY(preview.getScaleX());
        preview.setAlpha(AndroidUtilities.lerp(1f, .58f, progress));
        updateNeighbor(previousPreview, incoming, progress, sideScale);
        updateNeighbor(nextPreview, incoming, progress, sideScale);
        updateNeighbor(customPreview, incoming, progress, sideScale);
        farPreviousPreview.setTranslationX(-swipeDistance(-1));
        farNextPreview.setTranslationX(swipeDistance(1));
        farPreviousPreview.setAlpha(direction < 0 ? .58f * progress : 0f);
        farNextPreview.setAlpha(direction > 0 ? .58f * progress : 0f);
    }

    private void updateNeighbor(View side, View incoming, float progress, float sideScale) {
        float amount = side == incoming ? progress : 0f;
        side.setScaleX(AndroidUtilities.lerp(1f, 1f / sideScale, amount));
        side.setScaleY(side.getScaleX());
        side.setAlpha(AndroidUtilities.lerp(.58f, 1f, amount));
    }

    public void invalidateShape() {
        preview.invalidateShape();
        previousPreview.invalidateShape();
        nextPreview.invalidateShape();
        farPreviousPreview.invalidateShape();
        farNextPreview.invalidateShape();
    }
}
