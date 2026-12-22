package org.telegram.ui.Components;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.collection.LongSparseArray;
import androidx.core.graphics.ColorUtils;
import androidx.core.math.MathUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.FileLog;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.Premium.PremiumLockIconView;
import org.telegram.ui.Components.Reactions.HwEmojis;
import org.telegram.ui.SelectAnimatedEmojiDialog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import tw.nekomimi.nekogram.NekoConfig;

public class EmojiTabsStrip extends ScrollableHorizontalScrollView {

    private int recentDrawableId = R.drawable.msg_emoji_recent;
    private int giftsDrawableId = R.drawable.msg_emoji_gem;
    private static int[] emojiTabsDrawableIds = {
            R.drawable.msg_emoji_smiles,
            R.drawable.msg_emoji_cat,
            R.drawable.msg_emoji_food,
            R.drawable.msg_emoji_activities,
            R.drawable.msg_emoji_travel,
            R.drawable.msg_emoji_objects,
            R.drawable.msg_emoji_other,
            R.drawable.msg_emoji_flags
    };
    private static int[] emojiTabsAnimatedDrawableIds = {
            R.raw.msg_emoji_smiles,
            R.raw.msg_emoji_cat,
            R.raw.msg_emoji_food,
            R.raw.msg_emoji_activities,
            R.raw.msg_emoji_travel,
            R.raw.msg_emoji_objects,
            R.raw.msg_emoji_other,
            R.raw.msg_emoji_flags
    };
    private int settingsDrawableId = R.drawable.smiles_tab_settings;

    private boolean forceTabsShow = !UserConfig.getInstance(UserConfig.selectedAccount).isPremium();
    private boolean showSelected = true;
    private AnimatedFloat showSelectedAlpha;

    private Theme.ResourcesProvider resourcesProvider;
    private boolean includeAnimated;

    public EmojiTabButton toggleEmojiStickersTab;
    public EmojiTabButton recentTab;
    public EmojiTabButton giftsTab;
    private EmojiTabButton settingsTab;
    private EmojiTabsView emojiTabs;
    private HashMap<View, Rect> removingViews = new HashMap<>();

    private int packsIndexStart;

    private ValueAnimator selectAnimator;
    private float selectT = 0f;
    private float selectAnimationT = 0f;
    private int selected = 0;
    private int wasIndex = 0;

    public boolean animateAppear = true;

    private final boolean isGlassDesign;
    private final int accentColor;
    private Runnable onSettingsOpenRunnable;
    private int animatedEmojiCacheType = AnimatedEmojiDrawable.CACHE_TYPE_TAB_STRIP;
    private int currentType;
    public boolean updateButtonDrawables = true;

    public EmojiTabsStrip(Context context, Theme.ResourcesProvider resourcesProvider,
                          boolean includeRecent, boolean includeGifts, boolean includeStandard,
                          boolean includeAnimated, int type, Runnable onSettingsOpen) {
        this(context, resourcesProvider, includeRecent, includeGifts, includeStandard, includeAnimated, type, onSettingsOpen, Theme.getColor(Theme.key_windowBackgroundWhiteBlueIcon, resourcesProvider), false);
    }

    public EmojiTabsStrip(Context context, Theme.ResourcesProvider resourcesProvider,
                          boolean includeRecent, boolean includeGifts, boolean includeStandard,
                          boolean includeAnimated, int type, Runnable onSettingsOpen, boolean isGlassDesign) {
        this(context, resourcesProvider, includeRecent, includeGifts, includeStandard, includeAnimated, type, onSettingsOpen, Theme.getColor(Theme.key_windowBackgroundWhiteBlueIcon, resourcesProvider), isGlassDesign);
    }

    public EmojiTabsStrip(Context context, Theme.ResourcesProvider resourcesProvider,
                          boolean includeRecent, boolean includeGifts, boolean includeStandard,
                          boolean includeAnimated, int type, Runnable onSettingsOpen, int accentColor
    ) {
        this(context, resourcesProvider, includeRecent, includeGifts, includeStandard, includeAnimated, type, onSettingsOpen, accentColor, false);
    }

    public EmojiTabsStrip(Context context, Theme.ResourcesProvider resourcesProvider,
            boolean includeRecent, boolean includeGifts, boolean includeStandard,
            boolean includeAnimated, int type, Runnable onSettingsOpen, int accentColor, boolean isGlassDesign
    ) {
        super(context);
        this.includeAnimated = includeAnimated;
        this.resourcesProvider = resourcesProvider;
        this.onSettingsOpenRunnable = onSettingsOpen;
        this.currentType = type;
        this.accentColor = accentColor;
        this.isGlassDesign = isGlassDesign;

        contentView = new LinearLayout(context) {

            private final LongSparseArray<Integer> lastX = new LongSparseArray<>();

            @Override
            protected void onLayout(boolean changed, int l, int t, int r, int b) {
                int cy = (b - t) / 2;
                if (includeAnimated) {
                    int x = getPaddingLeft();
                    boolean motion = app.exteraless.appearance.MaterialMotion.enabled() && !HwEmojis.isHwEnabledOrPreparing();
                    for (int i = 0; i < getChildCount(); ++i) {
                        View child = getChildAt(i);
                        if (child == settingsTab || removingViews.containsKey(child)) {
                            continue;
                        }
                        if (child != null) {
                            child.layout(x, cy - child.getMeasuredHeight() / 2, x + child.getMeasuredWidth(), cy + child.getMeasuredHeight() / 2);
                            Long id = child instanceof EmojiTabButton ? ((EmojiTabButton) child).id() : (child instanceof EmojiTabsView ? (Long) ((EmojiTabsView) child).id : null);
                            if (animateAppear && child instanceof EmojiTabButton && ((EmojiTabButton) child).newly) {
                                ((EmojiTabButton) child).newly = false;
                                if (motion) {
                                    child.setScaleX(0);
                                    child.setScaleY(0);
                                    child.setAlpha(0);
                                    child.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(200).setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT).start();
                                } else {
                                    child.setScaleX(1f);
                                    child.setScaleY(1f);
                                    child.setAlpha(1f);
                                }
                            }
                            if (id != null) {
                                Integer lx = lastX.get(id);
                                if (motion && lx != null && lx != x && Math.abs(lx - x) < AndroidUtilities.dp(45)) {
                                    child.setTranslationX(lx - x);
                                    child.animate().translationX(0).setDuration(250).setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT).start();
                                }
                                lastX.put(id, x);
                            }
                            if (child == recentTab && !recentIsShown || child == giftsTab && !giftsIsShown) {
                                continue;
                            }
                            x += child.getMeasuredWidth() + AndroidUtilities.dp(3);
                        }
                    }
                    if (settingsTab != null) {
                        Long id = settingsTab.id;
                        if (x + settingsTab.getMeasuredWidth() + getPaddingRight() <= EmojiTabsStrip.this.getMeasuredWidth()) {
                            settingsTab.layout(x = (r - l - getPaddingRight() - settingsTab.getMeasuredWidth()), cy - settingsTab.getMeasuredHeight() / 2, r - l - getPaddingRight(), cy + settingsTab.getMeasuredHeight() / 2);
                        } else {
                            settingsTab.layout(x, cy - settingsTab.getMeasuredHeight() / 2, x + settingsTab.getMeasuredWidth(), cy + settingsTab.getMeasuredHeight() / 2);
                        }
                        if (id != null) {
                            if (motion && lastX.get(id) != null && lastX.get(id) != x) {
                                settingsTab.setTranslationX(lastX.get(id) - x);
                                settingsTab.animate().translationX(0).setDuration(350).start();
                            }
                            lastX.put(id, x);
                        }
                    }
                } else {
                    final int hidden = (recentTab != null && !recentIsShown ? 1 : 0) + (giftsTab != null && !giftsIsShown ? 1 : 0);
                    final int childCount = getChildCount() - hidden;
                    int margin = (int) ((r - l - getPaddingLeft() - getPaddingRight() - childCount * AndroidUtilities.dp(30)) / (float) Math.max(1, childCount - 1));
                    int x = getPaddingLeft();
                    for (int i = 0; i < getChildCount(); ++i) {
                        View child = getChildAt(i);
                        if (child == recentTab && !recentIsShown || child == giftsTab && !giftsIsShown) continue;
                        child.layout(x, cy - child.getMeasuredHeight() / 2, x + child.getMeasuredWidth(), cy + child.getMeasuredHeight() / 2);
                        x += child.getMeasuredWidth() + margin;
                    }
                }
            }

            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                final int AT_MOST = MeasureSpec.makeMeasureSpec(99999999, MeasureSpec.AT_MOST);
                int width = getPaddingLeft() + getPaddingRight();
                boolean hasTab = false;
                for (int i = 0; i < getChildCount(); ++i) {
                    View child = getChildAt(i);
                    if (child != null) {
                        child.measure(AT_MOST, heightMeasureSpec);
                        if (child == recentTab && !recentIsShown || child == giftsTab && !giftsIsShown || removingViews.containsKey(child)) continue;
                        width += child.getMeasuredWidth() + (hasTab ? AndroidUtilities.dp(3) : 0);
                        hasTab = true;
                    }
                }
                if (!includeAnimated) {
                    setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(heightMeasureSpec));
                    return;
                }
                setMeasuredDimension(Math.max(width, MeasureSpec.getSize(widthMeasureSpec)), MeasureSpec.getSize(heightMeasureSpec));
            }

            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF from = new RectF();
            private final RectF to = new RectF();
            private final RectF rect = new RectF();
            private final Path path = new Path();

            @Override
            protected void dispatchDraw(Canvas canvas) {
                for (Map.Entry<View, Rect> entry : removingViews.entrySet()) {
                    View view = entry.getKey();
                    if (view != null) {
                        Rect bounds = entry.getValue();
                        canvas.save();
                        canvas.translate(bounds.left, bounds.top);
                        canvas.scale(view.getScaleX(), view.getScaleY(), bounds.width() / 2f, bounds.height() / 2f);
                        view.draw(canvas);
                        canvas.restore();
                    }
                }

                if (showSelectedAlpha == null) {
                    showSelectedAlpha = new AnimatedFloat(this, 350, CubicBezierInterpolator.EASE_OUT_QUINT);
                }
                float alpha = showSelectedAlpha.set(showSelected ? 1 : 0);

                int selectFrom = (int) Math.floor(selectT), selectTo = (int) Math.ceil(selectT);
                getChildBounds(selectFrom, from);
                getChildBounds(selectTo, to);
                AndroidUtilities.lerp(from, to, selectT - selectFrom, rect);
                float isEmojiTabs = emojiTabs == null ? 0 : 1f - Utilities.clamp01(Math.abs(selectT - indexOfChild(emojiTabs)));
                float isMiddle = 4f * selectAnimationT * (1f - selectAnimationT);
                float hw = rect.width() / 2 * (1f + isMiddle * .3f);
                float hh = rect.height() / 2 * (1f - isMiddle * .05f);
                rect.set(rect.centerX() - hw, rect.centerY() - hh, rect.centerX() + hw, rect.centerY() + hh);
                EmojiTabsStrip.this.fitEdgeSelection(rect);
                float r = AndroidUtilities.dp(AndroidUtilities.lerp(8f, 16f, isEmojiTabs));
                paint.setColor(selectorColor());
                if (forceTabsShow) {
                    paint.setAlpha((int) (paint.getAlpha() * alpha * (1f - isEmojiTabs * .5f)));
                } else {
                    paint.setAlpha((int) (paint.getAlpha() * alpha));
                }

                path.rewind();
                path.addRoundRect(rect,
                    isGlassDesign ? rect.height() / 2f : r,
                    isGlassDesign ? rect.height() / 2f : r,
                    Path.Direction.CW);
                canvas.drawPath(path, paint);

                if (forceTabsShow) {
                    path.rewind();
                    getChildBounds(emojiTabs == null ? 1 : indexOfChild(emojiTabs), rect);
                    path.addRoundRect(rect, AndroidUtilities.dpf2(16), AndroidUtilities.dpf2(16), Path.Direction.CW);
                    paint.setColor(selectorColor());
                    paint.setAlpha((int) (paint.getAlpha() * .5f));
                    canvas.drawPath(path, paint);
                }

                super.dispatchDraw(canvas);
            }

            @Override
            protected boolean drawChild(Canvas canvas, View child, long drawingTime) {
                if (child instanceof EmojiTabButton) {
                    int save = EmojiTabsStrip.this.fitEdgeTab(canvas, child);
                    boolean res = super.drawChild(canvas, child, drawingTime);
                    if (save >= 0) canvas.restoreToCount(save);
                    return res;
                }
                return super.drawChild(canvas, child, drawingTime);
            }

            private void getChildBounds(int i, RectF out) {
                View child = getChildAt(MathUtils.clamp(i, 0, getChildCount() - 1));
                if (child == null || child == settingsTab || child == toggleEmojiStickersTab || child == giftsTab && !giftsIsShown || child == recentTab && !recentIsShown) {
                    out.setEmpty();
                    return;
                }
                out.set(child.getX(), child.getY(), child.getX() + child.getWidth(), child.getY() + child.getHeight());
                out.set(
                        out.centerX() - out.width() / 2f * child.getScaleX(),
                        out.centerY() - out.height() / 2f * child.getScaleY(),
                        out.centerX() + out.width() / 2f * child.getScaleX(),
                        out.centerY() + out.height() / 2f * child.getScaleY()
                );
//                out.offset(recentIsShown ? recentTab.getTranslationX() : AndroidUtilities.dp(30 + 3) - recentTab.getTranslationX(), 0);
            }
        };
        contentView.setClipToPadding(false);
        contentView.setOrientation(LinearLayout.HORIZONTAL);
        setVerticalScrollBarEnabled(false);
        setHorizontalScrollBarEnabled(false);
        addView(contentView);

        if (type == SelectAnimatedEmojiDialog.TYPE_AVATAR_CONSTRUCTOR) {
            contentView.addView(toggleEmojiStickersTab = new EmojiTabButton(context, R.drawable.msg_emoji_stickers, false, false));
            toggleEmojiStickersTab.setContentDescription(LocaleController.getString(R.string.AccDescrStickers));
        }
        if (type == SelectAnimatedEmojiDialog.TYPE_TOPIC_ICON) {
            recentDrawableId = R.drawable.msg_emoji_smiles;
        }
        if (type == SelectAnimatedEmojiDialog.TYPE_CHAT_REACTIONS) {
            recentDrawableId = R.drawable.emoji_love;
        }
        if (includeRecent) {
            contentView.addView(recentTab = new EmojiTabButton(context, recentDrawableId, false, false));
            recentTab.setContentDescription(LocaleController.getString(R.string.RecentlyUsed));
            recentTab.id = (long) "recent".hashCode();
        }
        if (includeGifts) {
            contentView.addView(giftsTab = new EmojiTabButton(context, giftsDrawableId, false, false));
            giftsTab.setContentDescription(LocaleController.getString(R.string.EmojiPackCollectibles));
            giftsTab.setAlpha(0.0f);
            giftsTab.id = (long) "gifts".hashCode();
        }
        if (!includeAnimated) {
            for (int i = 0; i < emojiTabsDrawableIds.length; ++i) {
                EmojiTabButton categoryTab = new EmojiTabButton(context, emojiTabsDrawableIds[i], false, i == 0);
                categoryTab.setContentDescription(getEmojiCategoryName(i));
                contentView.addView(categoryTab);
            }
            updateClickListeners();
        } else {
            if (includeStandard) {
                contentView.addView(emojiTabs = new EmojiTabsView(context));
                emojiTabs.id = (long) "tabs".hashCode();
            }
            packsIndexStart = contentView.getChildCount();
            if (onSettingsOpen != null) {
                contentView.addView(settingsTab = new EmojiTabButton(context, settingsDrawableId, false, true));
                settingsTab.setContentDescription(LocaleController.getString(R.string.Settings));
                settingsTab.id = (long) "settings".hashCode();
                settingsTab.setAlpha(0);
            }
            updateClickListeners();
        }
    }

    public void showRecentTabStub(boolean show) {
        if (recentTab == null) {
            return;
        }
        if (show) {
            recentTab.setBackground(new StabDrawable(selectorColor()));
        } else {
            recentTab.setBackground(null);
        }
    }

    public void showSelected(boolean show) {
        this.showSelected = show;
        this.contentView.invalidate();
    }

    private boolean recentFirstChange = true;
    private boolean recentIsShown = true;

    public void showRecent(boolean show) {
        if (recentTab == null || recentIsShown == show) {
            return;
        }
        recentIsShown = show;
        recentTab.setEnabled(show);
        if (recentFirstChange || !app.exteraless.appearance.MaterialMotion.enabled()) {
            recentTab.animate().cancel();
            recentTab.setAlpha(show ? 1f : 0f);
        } else {
            recentTab.animate().alpha(show ? 1f : 0f).setDuration(200).setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT).start();
        }
        if (!show && selected == 0 || show && selected == 1) {
            select(0, !recentFirstChange);
        }
        contentView.requestLayout();
        recentFirstChange = false;
    }

    private boolean giftsFirstChange = true;
    private boolean giftsIsShown = false;

    public void showGifts(boolean show) {
        if (giftsTab == null || !giftsFirstChange && giftsIsShown == show) {
            return;
        }
        boolean reselection = !show && contentView.getChildAt(selected) == giftsTab;
        giftsIsShown = show;
        giftsTab.setEnabled(show);
        giftsTab.animate().cancel();
        if (giftsFirstChange || !app.exteraless.appearance.MaterialMotion.enabled()) {
            giftsTab.setVisibility(show ? View.VISIBLE : View.GONE);
            giftsTab.setAlpha(show ? 1f : 0f);
        } else {
            giftsTab.setVisibility(View.VISIBLE);
            giftsTab.animate().alpha(show ? 1f : 0f).setDuration(200).setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT).withEndAction(() -> {
                if (!giftsIsShown) {
                    giftsTab.setVisibility(View.GONE);
                }
            }).start();
        }
        contentView.requestLayout();
        giftsFirstChange = false;
        if (reselection) select(0, false);
        updateClickListeners();
    }

    public boolean isGiftsVisible() {
        return giftsTab != null && giftsIsShown;
    }

    protected boolean doIncludeFeatured() {
        return true;
    }

    private boolean isFreeEmojiPack(TLRPC.StickerSet set, ArrayList<TLRPC.Document> documents) {
        if (set == null || documents == null) {
            return false;
        }
        for (int i = 0; i < documents.size(); ++i) {
            if (!MessageObject.isFreeEmoji(documents.get(i))) {
                return false;
            }
        }
        return true;
    }

    private TLRPC.Document getThumbDocument(TLRPC.StickerSet set, ArrayList<TLRPC.Document> documents) {
        if (set == null) {
            return null;
        }
        if (documents != null) {
            for (int i = 0; i < documents.size(); ++i) {
                TLRPC.Document d = documents.get(i);
                if (d.id == set.thumb_document_id) {
                    return d;
                }
            }
        }
        if (documents != null && documents.size() >= 1) {
            return documents.get(0);
        }
        return null;
    }

    private static class StabDrawable extends Drawable {
        private final Paint paint = new Paint();
        private final RectF rectF = new RectF();

        public StabDrawable(int color){
            paint.setAlpha(45);
            paint.setColor(color);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            rectF.set(0, 0, AndroidUtilities.dp(30), AndroidUtilities.dp(30));
            canvas.drawRoundRect(rectF, AndroidUtilities.dpf2(8), AndroidUtilities.dpf2(8), paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {

        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    protected boolean isInstalled(EmojiView.EmojiPack pack) {
        return pack.installed;
    }

    protected void onTabCreate(EmojiTabButton button) {

    }

    protected boolean allowEmojisForNonPremium() {
        return false;
    }

    protected int getEmojiAccount() {
        return UserConfig.selectedAccount;
    }

    boolean first = true;

    public void updateEmojiPacks(ArrayList<EmojiView.EmojiPack> emojiPacks) {
        if (!includeAnimated) {
            return;
        }
        if (first && (emojiPacks == null || emojiPacks.isEmpty())
                && !MediaDataController.getInstance(getEmojiAccount()).areStickersLoaded(MediaDataController.TYPE_EMOJIPACKS)) {
            return;
        }
        first = false;
        if (emojiPacks == null) {
            return;
        }
        final boolean isPremium = UserConfig.getInstance(getEmojiAccount()).isPremium() || allowEmojisForNonPremium();
        boolean hasInstalledUnlockedPacks = false;
        for (int i = 0; i < emojiPacks.size(); ++i) {
            EmojiView.EmojiPack pack = emojiPacks.get(i);
            if (pack != null && (pack.free || pack.enabledForNonPremium) && !pack.featured && isInstalled(pack)) {
                hasInstalledUnlockedPacks = true;
                break;
            }
        }
        final boolean hidePacks = currentType != SelectAnimatedEmojiDialog.TYPE_REACTIONS
                && currentType != SelectAnimatedEmojiDialog.TYPE_BADGE && NekoConfig.disableTrending.Bool() && !isPremium && !hasInstalledUnlockedPacks;
        final int childCount = contentView.getChildCount() - packsIndexStart - (settingsTab != null ? 1 : 0);
        final int previous = selected - packsIndexStart;
        final Long selectedId = previous >= 0 && previous < childCount ? ((EmojiTabButton) contentView.getChildAt(selected)).id() : null;
        int restored = -1;
        int count = 0;
        for (int i = 0; !hidePacks && i < emojiPacks.size(); ++i) {
            EmojiView.EmojiPack newPack = emojiPacks.get(i);
            if (newPack == null) continue;
            int position = packsIndexStart + count;
            EmojiTabButton currentPackButton = count < childCount ? (EmojiTabButton) contentView.getChildAt(position) : null;
            // Resource icons have no lock view or animated image callbacks.
            if (currentPackButton != null && currentPackButton.isAnimatedEmoji != (newPack.resId == 0)) {
                contentView.removeViewAt(position);
                currentPackButton = null;
            }
            if (newPack.resId != 0) {
                if (currentPackButton == null) {
                    currentPackButton = new EmojiTabButton(getContext(), newPack.resId, false, false);
                } else if (currentPackButton.id == null || currentPackButton.id != newPack.resId) {
                    currentPackButton.setDrawable(getResources().getDrawable(newPack.resId).mutate());
                    currentPackButton.updateColor();
                }
                currentPackButton.id = (long) newPack.resId;
            } else {
                final boolean free = newPack.free || newPack.enabledForNonPremium && isInstalled(newPack) && !newPack.featured;
                if (newPack.thumbDocumentId != null) {
                    if (currentPackButton == null) {
                        currentPackButton = new EmojiTabButton(getContext(), newPack.thumbDocumentId, free, false, false);
                    } else {
                        currentPackButton.setAnimatedEmojiDocumentId(newPack.thumbDocumentId);
                    }
                } else {
                    TLRPC.Document thumbDocument = getThumbDocument(newPack.set, newPack.documents);
                    if (currentPackButton == null) {
                        currentPackButton = new EmojiTabButton(getContext(), thumbDocument, free, false, false);
                    } else if (thumbDocument != null) {
                        currentPackButton.setAnimatedEmojiDocument(thumbDocument);
                    }
                    if (thumbDocument == null) currentPackButton.setStickerThumb(newPack);
                }
                currentPackButton.id = newPack.set != null && newPack.set.id != 0 ? newPack.set.id : null;
                if (newPack.forGroup) currentPackButton.id = (long) "forGroup".hashCode();
                if (currentType == SelectAnimatedEmojiDialog.TYPE_AVATAR_CONSTRUCTOR) {
                    currentPackButton.setLock(!isPremium && !free ? true : null, false);
                } else if (currentType == SelectAnimatedEmojiDialog.TYPE_FOLDER_ICON || currentType == SelectAnimatedEmojiDialog.TYPE_BADGE || currentType == SelectAnimatedEmojiDialog.TYPE_CHAT_REACTIONS || currentType == SelectAnimatedEmojiDialog.TYPE_SET_REPLY_ICON || currentType == SelectAnimatedEmojiDialog.TYPE_SET_REPLY_ICON_BOTTOM) {
                    currentPackButton.setLock(null, false);
                } else if (!isPremium && !free) {
                    currentPackButton.setLock(true, false);
                } else if (!this.isInstalled(newPack)) {
                    currentPackButton.setLock(false, false);
                } else {
                    currentPackButton.setLock(null, false);
                }
            }
            currentPackButton.setContentDescription(newPack.set != null ? newPack.set.title : null);
            if (currentPackButton.getParent() == null) {
                onTabCreate(currentPackButton);
                contentView.addView(currentPackButton, position);
            }
            if (selectedId != null && selectedId.equals(currentPackButton.id())) restored = count;
            count++;
        }
        if (count < childCount) {
            contentView.removeViews(packsIndexStart + count, childCount - count);
        }
        showSettingsTab();
        if (previous >= 0) {
            // Public indices flatten the standard categories and omit the avatar toggle.
            int firstPack = (recentTab != null ? 1 : 0) + (isGiftsVisible() ? 1 : 0)
                    + (emojiTabs != null ? emojiTabs.contentView.getChildCount() : 0);
            int next = restored >= 0 ? restored : Math.min(previous, count - 1);
            if (next != previous || childCount == 0 || count == 0) {
                select(count == 0 ? 0 : firstPack + next, false);
            } else {
                ((EmojiTabButton) contentView.getChildAt(selected)).updateSelect(true, false);
            }
        }
        updateClickListeners();
    }

    private void showSettingsTab() {
        if (settingsTab != null) {
            settingsTab.bringToFront();
            if (!app.exteraless.appearance.MaterialMotion.enabled()) {
                settingsTab.animate().cancel();
                settingsTab.setAlpha(1f);
            } else if (settingsTab.getAlpha() < 1) {
                settingsTab.animate().alpha(1f).setDuration(HwEmojis.isHwEnabledOrPreparing() ? 0 : 200).setInterpolator(CubicBezierInterpolator.DEFAULT).start();
            }
        }
    }

    private boolean isUnindexableTab(View view) {
        return view == null || view == settingsTab || view == giftsTab && !giftsIsShown || view.getVisibility() == View.GONE;
    }

    public void updateClickListeners() {
        int index = 0;
        for (int i = 0; i < contentView.getChildCount(); ++i) {
            View child = contentView.getChildAt(i);
            if (isUnindexableTab(child)) {
                if (child != null) {
                    child.setOnClickListener(null);
                }
                continue;
            }
            if (child instanceof EmojiTabsView tabsView) {
                for (int a = 0; a < tabsView.contentView.getChildCount(); ++a) {
                    View tab = tabsView.contentView.getChildAt(a);
                    if (isUnindexableTab(tab)) {
                        tab.setOnClickListener(null);
                        continue;
                    }
                    final int tabIndex = index++;
                    tab.setOnClickListener(e -> {
                        if (onTabClick(tabIndex)) tabsView.revealTab(tab, true);
                    });
                }
            } else {
                final int tabIndex = index++;
                child.setOnClickListener(e -> {
                    if (onTabClick(tabIndex)) revealTab(child, true);
                });
            }
        }
        if (settingsTab != null) {
            settingsTab.setOnClickListener(e -> {
                if (onSettingsOpenRunnable != null) {
                    onSettingsOpenRunnable.run();
                }
            });
        }
    }

    protected boolean onTabClick(int index) {
        return true;
    }

    private float paddingLeftDp = 5 + 6;

    public void setPaddingLeft(float paddingLeftDp) {
        if (this.paddingLeftDp == paddingLeftDp) return;
        this.paddingLeftDp = paddingLeftDp;
        requestLayout();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        contentView.setPadding(AndroidUtilities.dp(paddingLeftDp), 0, AndroidUtilities.dp(5 + 6), 0);
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    public void updateColors() {
        if (recentTab != null) {
            recentTab.updateColor();
        }
    }

    public void select(int index) {
        select(index, true);
    }

    public void select(int index, boolean animated) {
        animated = animated && !first && app.exteraless.appearance.MaterialMotion.enabled();
        if (toggleEmojiStickersTab != null) {
            index++;
        }
        if (!recentIsShown || toggleEmojiStickersTab != null) {
            index = Math.max(1, index);
        }
        final int wasSelected = selected;
        View selectedCategory = null;
        int tabIndex = 0;
        for (int i = 0; i < contentView.getChildCount(); ++i) {
            View child = contentView.getChildAt(i);
            if (isUnindexableTab(child)) {
                continue;
            }
            final int from = tabIndex;
            if (child instanceof EmojiTabsView tabs) {
                for (int a = 0; a < tabs.contentView.getChildCount(); ++a) {
                    View child2 = tabs.contentView.getChildAt(a);
                    if (isUnindexableTab(child2)) {
                        continue;
                    }
                    if (child2 instanceof EmojiTabButton emojiTabButton) {
                        emojiTabButton.updateSelect(index == tabIndex, animated);
                        if (index == tabIndex) selectedCategory = child2;
                    }
                    tabIndex++;
                }
                final int to = tabIndex - 1;
                if (index >= from && index <= to) {
                    selected = i;
                }
            } else if (child instanceof EmojiTabButton emojiTabButton) {
                emojiTabButton.updateSelect(index == tabIndex, animated);
                if (index == tabIndex) {
                    selected = i;
                }
                tabIndex++;
            } else {
                if (index == tabIndex) {
                    selected = i;
                }
                tabIndex++;
            }
        }
        if (wasSelected != selected) {
            if (selectAnimator != null) {
                selectAnimator.cancel();
            }
            final float from = selectT, to = selected;
            if (animated) {
                selectAnimator = ValueAnimator.ofFloat(0, 1);
                selectAnimator.addUpdateListener(a -> {
                    selectAnimationT = (float) a.getAnimatedValue();
                    selectT = AndroidUtilities.lerp(from, to, selectAnimationT);
                    contentView.invalidate();
                });
                selectAnimator.setDuration(350);
                selectAnimator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
                selectAnimator.start();
            } else {
                selectAnimationT = 1f;
                selectT = AndroidUtilities.lerp(from, to, selectAnimationT);
                contentView.invalidate();
            }

            if (emojiTabs != null) {
                emojiTabs.show(contentView.getChildAt(selected) == emojiTabs || forceTabsShow, animated);
            }

        }

        if (wasSelected != selected || wasIndex != index || !animated && !isTouch()) {
            View child = contentView.getChildAt(selected);
            if (child != null) revealTab(child, animated);
            if (selectedCategory != null) emojiTabs.revealTab(selectedCategory, animated);
        }
        wasIndex = index;
    }

    protected ColorFilter getEmojiColorFilter() {
        return Theme.getAnimatedEmojiColorFilter(resourcesProvider);
    }

    private int selectorColor() {
        if (isGlassDesign) {
            return getGlassIconColor(0.05f);
        }

        if (currentType == SelectAnimatedEmojiDialog.TYPE_SET_REPLY_ICON || currentType == SelectAnimatedEmojiDialog.TYPE_SET_REPLY_ICON_BOTTOM) {
            return Theme.multAlpha(accentColor, .09f);
        }
        return Theme.multAlpha(Theme.getColor(Theme.key_chat_emojiPanelIcon, resourcesProvider), .18f);
    }

    private int getGlassIconColor(float alpha) {
        return ColorUtils.setAlphaComponent(
            Theme.getColor(Theme.key_glass_defaultIcon, resourcesProvider),
            (int) (255 * alpha));
    }

    public void setAnimatedEmojiCacheType(int cacheType) {
        this.animatedEmojiCacheType = cacheType;
    }

    private static String getEmojiCategoryName(int index) {
        switch (index) {
            case 0: return LocaleController.getString(R.string.Emoji1);
            case 1: return LocaleController.getString(R.string.Emoji2);
            case 2: return LocaleController.getString(R.string.Emoji3);
            case 3: return LocaleController.getString(R.string.Emoji4);
            case 4: return LocaleController.getString(R.string.Emoji5);
            case 5: return LocaleController.getString(R.string.Emoji6);
            case 6: return LocaleController.getString(R.string.Emoji7);
            case 7: return LocaleController.getString(R.string.Emoji8);
            default: return null;
        }
    }

    public class EmojiTabButton extends ViewGroup implements Theme.Colorable {
        public boolean shown = true;

        public Long id;
        public boolean newly;
        private boolean isAnimatedEmoji;

        {
            setFocusable(true);
        }

        @Override
        public void onInitializeAccessibilityNodeInfo(@NonNull AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            CharSequence base = info.getContentDescription();
            if (base == null) {
                if (setObject != null && setObject.set != null && setObject.set.title != null) {
                    base = setObject.set.title;
                } else if (animatedEmojiDocument != null) {
                    base = MessageObject.findAnimatedEmojiEmoticon(animatedEmojiDocument, null);
                } else if (animatedEmojiDocumentId != null) {
                    TLRPC.Document doc = AnimatedEmojiDrawable.findDocument(getEmojiAccount(), animatedEmojiDocumentId);
                    if (doc != null) {
                        base = MessageObject.findAnimatedEmojiEmoticon(doc, null);
                    }
                }
            }
            if (lastLock != null && !lastLock) {
                String featured = LocaleController.getString(R.string.FeaturedStickersShort);
                base = base == null ? featured : base + ", " + featured;
            }
            if (base != null) {
                info.setContentDescription(base);
            }
            info.setSelected(selected);
        }

        private BackupImageView imageView;
        private RLottieDrawable lottieDrawable;
        private PremiumLockIconView lockView;
        private boolean round, forceSelector;
        Long animatedEmojiDocumentId;
        TLRPC.Document animatedEmojiDocument;
        EmojiView.EmojiPack setObject;
        AnimatedEmojiDrawable animatedEmoji;
        boolean attached;

        public Long id() {
            if (id != null) {
                return id;
            }
            if (setObject != null && setObject.set != null) {
                return setObject.set.id;
            }
            if (animatedEmojiDocumentId != null) {
                return animatedEmojiDocumentId;
            }
            if (animatedEmojiDocument != null) {
                return animatedEmojiDocument.id;
            }
            return null;
        }

        public EmojiTabButton(Context context, int drawableId, int lottieId, boolean roundSelector, boolean forceSelector) {
            super(context);
            this.round = roundSelector;
            this.forceSelector = forceSelector;
            if (round) {
                setBackground(Theme.createCircleSelectorDrawable(selectorColor(), 0, 0));
            } else if (forceSelector) {
                setBackground(Theme.createRadSelectorDrawable(selectorColor(), 8, 8));
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                lottieDrawable = new RLottieDrawable(lottieId, AndroidUtilities.dp(24), AndroidUtilities.dp(24), false, null);
                lottieDrawable.setBounds(AndroidUtilities.dp(3), AndroidUtilities.dp(3), AndroidUtilities.dp(27), AndroidUtilities.dp(27));
                lottieDrawable.setMasterParent(this);
                lottieDrawable.setAllowDecodeSingleFrame(true);
                lottieDrawable.start();
            } else {
                imageView = new BackupImageView(context);
                imageView.applyAttach = false;
                imageView.setImageDrawable(context.getResources().getDrawable(drawableId).mutate());
                addView(imageView);
            }
            updateColor();
        }

        public EmojiTabButton(Context context, int drawableId, boolean roundSelector, boolean forceSelector) {
            super(context);
            this.round = roundSelector;
            this.forceSelector = forceSelector;
            if (round) {
                setBackground(Theme.createCircleSelectorDrawable(selectorColor(), 0, 0));
            } else if (forceSelector) {
                setBackground(Theme.createRadSelectorDrawable(selectorColor(), 8, 8));
            }

            imageView = new BackupImageView(context);
            imageView.applyAttach = false;
            imageView.setImageDrawable(context.getResources().getDrawable(drawableId).mutate());
            updateColor();

            addView(imageView);
        }

        public EmojiTabButton(Context context, TLRPC.Document emojiDocument, boolean free, boolean roundSelector, boolean forceSelector) {
            super(context);
            this.newly = true;
            this.round = roundSelector;
            this.forceSelector = forceSelector;
            if (round) {
                setBackground(Theme.createCircleSelectorDrawable(selectorColor(), 0, 0));
            } else if (forceSelector) {
                setBackground(Theme.createRadSelectorDrawable(selectorColor(), 8, 8));
            }

            imageView = new BackupImageView(context) {
                @Override
                public void invalidate() {
                    if (HwEmojis.grab(this)) {
                        return;
                    }
                    super.invalidate();
                    updateLockImageReceiver();
                }

                @Override
                public void invalidate(int l, int t, int r, int b) {
                    if (HwEmojis.grab(this)) {
                        return;
                    }
                    super.invalidate(l, t, r, b);
                }
            };
            imageView.applyAttach = false;
            animatedEmojiDocument = emojiDocument;
            isAnimatedEmoji = true;
            imageView.setColorFilter(getEmojiColorFilter());
            addView(imageView);

            lockView = new PremiumLockIconView(context, PremiumLockIconView.TYPE_STICKERS_PREMIUM_LOCKED, resourcesProvider) {
                @Override
                public void invalidate() {
                    if (HwEmojis.grab(this)) {
                        return;
                    }
                    super.invalidate();
                }

                @Override
                public void invalidate(int l, int t, int r, int b) {
                    if (HwEmojis.grab(this)) {
                        return;
                    }
                    super.invalidate(l, t, r, b);
                }
            };
            lockView.setAlpha(0f);
            lockView.setScaleX(0);
            lockView.setScaleY(0);
            updateLockImageReceiver();
            addView(lockView);

            updateColor();
        }

        public EmojiTabButton(Context context, long emojiDocumentId, boolean free, boolean roundSelector, boolean forceSelector) {
            super(context);
            this.newly = true;
            this.round = roundSelector;
            this.forceSelector = forceSelector;
            if (round) {
                setBackground(Theme.createCircleSelectorDrawable(selectorColor(), 0, 0));
            } else if (forceSelector) {
                setBackground(Theme.createRadSelectorDrawable(selectorColor(), 8, 8));
            }

            imageView = new BackupImageView(context) {
                @Override
                public void invalidate() {
                    if (HwEmojis.grab(this)) {
                        return;
                    }
                    super.invalidate();
                    updateLockImageReceiver();
                }

                @Override
                public void invalidate(int l, int t, int r, int b) {
                    if (HwEmojis.grab(this)) {
                        return;
                    }
                    super.invalidate(l, t, r, b);
                }
            };
            imageView.applyAttach = false;
            animatedEmojiDocumentId = emojiDocumentId;
            isAnimatedEmoji = true;
            imageView.setColorFilter(getEmojiColorFilter());
            addView(imageView);

            lockView = new PremiumLockIconView(context, PremiumLockIconView.TYPE_STICKERS_PREMIUM_LOCKED, resourcesProvider) {
                @Override
                public void invalidate() {
                    if (HwEmojis.grab(this)) {
                        return;
                    }
                    super.invalidate();
                }

                @Override
                public void invalidate(int l, int t, int r, int b) {
                    if (HwEmojis.grab(this)) {
                        return;
                    }
                    super.invalidate(l, t, r, b);
                }
            };
            lockView.setAlpha(0f);
            lockView.setScaleX(0);
            lockView.setScaleY(0);
            updateLockImageReceiver();
            addView(lockView);

            updateColor();
        }

        @Override
        public void invalidate() {
            if (HwEmojis.grab(this)) {
                return;
            }
            super.invalidate();
        }

        @Override
        public void invalidate(int l, int t, int r, int b) {
            if (HwEmojis.grab(this)) {
                return;
            }
            super.invalidate(l, t, r, b);
        }

        @Override
        protected void dispatchDraw(Canvas canvas) {
            super.dispatchDraw(canvas);
            if (lottieDrawable != null && isVisible) {
                lottieDrawable.draw(canvas);
            }
        }

        @Override
        protected boolean drawChild(Canvas canvas, View child, long drawingTime) {
            if (!isVisible) {
                return true;
            }
            return super.drawChild(canvas, child, drawingTime);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (!isVisible) {
                return;
            }
            super.onDraw(canvas);
        }

        @Override
        public boolean performClick() {
            playAnimation();
            return super.performClick();
        }

        public void setDrawable(Drawable drawable) {
            if (isAnimatedEmoji) resetThumbnail();
            imageView.setImageDrawable(drawable);
        }

        private void resetThumbnail() {
            if (animatedEmoji != null) {
                animatedEmoji.removeView(imageView);
                animatedEmoji = null;
            }
            animatedEmojiDocument = null;
            animatedEmojiDocumentId = null;
            setObject = null;
            imageView.setImageDrawable(null);
            if (lockView != null) {
                lockView.setImageReceiver(null);
                lockView.resetColor();
            }
        }

        public void setAnimatedEmojiDocument(TLRPC.Document document) {
            if (animatedEmojiDocument == null && animatedEmojiDocumentId == null || document == null || (animatedEmojiDocumentId != null ? animatedEmojiDocumentId : animatedEmojiDocument.id) != document.id) {
                resetThumbnail();
                animatedEmojiDocument = document;
                updateAttachState();
            }
        }

        public void setAnimatedEmojiDocumentId(long documentId) {
            if (animatedEmojiDocument == null && animatedEmojiDocumentId == null || documentId == 0 || (animatedEmojiDocumentId != null ? animatedEmojiDocumentId : animatedEmojiDocument.id) != documentId) {
                resetThumbnail();
                animatedEmojiDocumentId = documentId == 0 ? null : documentId;
                updateAttachState();
            }
        }

        public void setStickerThumb(EmojiView.EmojiPack set) {
            if (set != null && set.set == null) set = null;
            if (setObject == null || set == null || setObject.set.id != set.set.id) {
                resetThumbnail();
                setObject = set;
                updateAttachState();
            }
        }

        private void playAnimation() {
            if (animatedEmoji != null) {
                ImageReceiver imageReceiver = animatedEmoji.getImageReceiver();
                if (imageReceiver != null) {
                    if (imageReceiver.getAnimation() != null) {
                        imageReceiver.getAnimation().seekTo(0, true);
                    }
                    imageReceiver.startAnimation();
                }
            }
        }

        private void stopAnimation() {
            if (animatedEmoji != null) {
                ImageReceiver imageReceiver = animatedEmoji.getImageReceiver();
                if (imageReceiver != null) {
                    if (imageReceiver.getLottieAnimation() != null) {
                        imageReceiver.getLottieAnimation().setCurrentFrame(0);
                        imageReceiver.getLottieAnimation().stop();
                    } else if (imageReceiver.getAnimation() != null) {
                        imageReceiver.getAnimation().stop();
                    }
                }
            }
        }

        private boolean isVisible;

        public void updateVisibilityInbounds(boolean visible, boolean ignore) {
            if (!isVisible && visible) {
                if (lottieDrawable != null && !lottieDrawable.isRunning() && !ignore) {
                    lottieDrawable.setProgress(0);
                    lottieDrawable.start();
                }
            }
            if (isVisible != visible) {
                isVisible = visible;
                if (visible) {
                    invalidate();
                    if (lockView != null) {
                        lockView.invalidate();
                    }
                    if (imageView != null) {
                        imageView.invalidate();
                    }
                } else {
                    stopAnimation();
                }
                updateAttachState();
            }
        }

        private Boolean lastLock;

        public void setLock(Boolean lock, boolean animated) {
            if (lockView == null) {
                return;
            }
            lastLock = lock;
            if (lock == null) {
                updateLock(false, animated);
            } else {
                updateLock(true, animated);
                if (lock) {
                    lockView.setImageResource(R.drawable.msg_mini_lockedemoji);
                } else {
                    Drawable addIcon = getResources().getDrawable(R.drawable.msg_mini_addemoji).mutate();
                    addIcon.setColorFilter(new PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.MULTIPLY));
                    lockView.setImageDrawable(addIcon);
                }
            }
        }

        private float lockT;
        private ValueAnimator lockAnimator;

        private void updateLock(boolean enable, boolean animated) {
            if (lockAnimator != null) {
                lockAnimator.cancel();
            }
            if (Math.abs(lockT - (enable ? 1f : 0f)) < 0.01f) {
                return;
            }
            if (animated) {
                lockView.setVisibility(View.VISIBLE);
                lockAnimator = ValueAnimator.ofFloat(lockT, enable ? 1f : 0f);
                lockAnimator.addUpdateListener(anm -> {
                    lockT = (float) anm.getAnimatedValue();
                    lockView.setScaleX(lockT);
                    lockView.setScaleY(lockT);
                    lockView.setAlpha(lockT);
                });
                lockAnimator.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        if (!enable) {
                            lockView.setVisibility(View.GONE);
                        }
                    }
                });
                lockAnimator.setInterpolator(CubicBezierInterpolator.DEFAULT);
                lockAnimator.setDuration(HwEmojis.isHwEnabledOrPreparing() ? 0 : 200);
                lockAnimator.start();
            } else {
                lockT = enable ? 1f : 0f;
                lockView.setScaleX(lockT);
                lockView.setScaleY(lockT);
                lockView.setAlpha(lockT);
                lockView.setVisibility(enable ? View.VISIBLE : View.GONE);
            }
        }

        public void updateLockImageReceiver() {
            if (lockView != null && !lockView.done() && animatedEmoji != null) {
                if (animatedEmoji.canOverrideColor()) {
                    lockView.setImageReceiver(null);
                    lockView.setColor(accentColor);
                } else {
                    ImageReceiver imageReceiver = animatedEmoji.getImageReceiver();
                    if (imageReceiver != null && imageReceiver != lockView.getImageReceiver()) {
                        lockView.setImageReceiver(imageReceiver);
                        lockView.invalidate();
                    }
                }
            }
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(AndroidUtilities.dp(30), AndroidUtilities.dp(30));
            if (imageView != null) {
                imageView.measure(
                        MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(24), MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(24), MeasureSpec.EXACTLY)
                );
            }
            if (lockView != null) {
                lockView.measure(
                        MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(12), MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(12), MeasureSpec.EXACTLY)
                );
            }
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            if (imageView != null) {
                int cx = (r - l) / 2, cy = (b - t) / 2;
                imageView.layout(cx - imageView.getMeasuredWidth() / 2, cy - imageView.getMeasuredHeight() / 2, cx + imageView.getMeasuredWidth() / 2, cy + imageView.getMeasuredHeight() / 2);
            }
            if (lockView != null) {
                lockView.layout(r - l - lockView.getMeasuredWidth(), b - t - lockView.getMeasuredHeight(), r - l, b - t);
            }
        }

        public Drawable getDrawable() {
            return imageView != null ? imageView.getImageReceiver().getDrawable() : null;
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            attached = true;
            updateAttachState();
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            attached = false;
            updateAttachState();
        }

        private void updateAttachState() {
            if (imageView == null) {
                return;
            }
            if (attached && isVisible) {
                if (animatedEmoji == null && (animatedEmojiDocument != null || animatedEmojiDocumentId != null)) {
                    imageView.clearImage();
                    if (animatedEmojiDocument != null) {
                        animatedEmoji = AnimatedEmojiDrawable.make(getEmojiAccount(), animatedEmojiCacheType, animatedEmojiDocument);
                    } else {
                        animatedEmoji = AnimatedEmojiDrawable.make(getEmojiAccount(), animatedEmojiCacheType, animatedEmojiDocumentId);
                    }
                    animatedEmoji.addView(imageView);
                    imageView.setImageDrawable(animatedEmoji);
                } else if (setObject != null) {
                    imageView.setImage(ImageLocation.getForStickerSet(setObject.set), "24_24", null, null, setObject);
                    if (setObject.needLoadSet != null) {
                        MediaDataController.getInstance(getEmojiAccount()).getStickerSet(setObject.needLoadSet, false);
                        setObject.needLoadSet = null;
                    }
                }
            } else {
                if (animatedEmoji != null) {
                    animatedEmoji.removeView(imageView);
                    animatedEmoji = null;
                }
                imageView.clearImage();
            }
            if (attached && isVisible) {
                imageView.onAttachedToWindow();
            } else {
                imageView.onDetachedFromWindow();
            }
            updateLockImageReceiver();
        }

        private float selectT;
        private boolean selected;
        private ValueAnimator selectAnimator;

        public void updateSelect(boolean selected, boolean animated) {
            if (this.selected == selected) {
                return;
            }
            this.selected = selected;
            if (selectAnimator != null) {
                selectAnimator.cancel();
                selectAnimator = null;
            }

            if (!selected) {
                stopAnimation();
            }

            if (animated) {
                selectAnimator = ValueAnimator.ofFloat(selectT, selected ? 1f : 0f);
                selectAnimator.addUpdateListener(a -> {
                    selectT = (float) a.getAnimatedValue();
                    updateColor();
                });
                selectAnimator.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        if (updateButtonDrawables && !round) {
                            if (selected || forceSelector) {
                                if (getBackground() == null) {
                                    setBackground(Theme.createRadSelectorDrawable(selectorColor(), 8, 8));
                                }
                            } else {
                                setBackground(null);
                            }
                        }
                    }
                });
                selectAnimator.setDuration(HwEmojis.isHwEnabledOrPreparing() ? 0 : 350);
                selectAnimator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
                selectAnimator.start();
            } else {
                selectT = selected ? 1f : 0f;
                updateColor();
            }
        }

        private int lastThemeIconColor, lastThemeIconSelectedColor, lastThemeSelectorColor;
        private float lastThemeSelectT = -1;

        @Override
        public void updateColors() {
            try {
                // updateColor() creates a color filter: only when a theme color it reads actually changed
                final int iconColor = Theme.getColor(Theme.key_chat_emojiPanelIcon, resourcesProvider);
                final int iconSelectedColor = Theme.getColor(Theme.key_chat_emojiPanelIconSelected, resourcesProvider);
                final int selector = selectorColor();
                if (iconColor == lastThemeIconColor && iconSelectedColor == lastThemeIconSelectedColor && selector == lastThemeSelectorColor && lastThemeSelectT == selectT) {
                    return;
                }
                lastThemeIconColor = iconColor;
                lastThemeIconSelectedColor = iconSelectedColor;
                lastThemeSelectorColor = selector;
                lastThemeSelectT = selectT;
                updateColor();
            } catch (Exception e) {
                FileLog.e(e);
            }
        }

        @Override
        public void addColorKeys(java.util.HashSet<Integer> colors) {
            colors.add(Theme.key_chat_emojiPanelIcon);
            colors.add(Theme.key_chat_emojiPanelIconSelected);
            colors.add(Theme.key_glass_defaultIcon);
        }

        public void updateColor() {
            Theme.setSelectorDrawableColor(getBackground(), selectorColor(), false);
            if (isGlassDesign) {
                setColor(getGlassIconColor(AndroidUtilities.lerp(0.4f, 0.8f, selectT)));
            } else {
                setColor(ColorUtils.blendARGB(
                    Theme.getColor(Theme.key_chat_emojiPanelIcon, resourcesProvider),
                    Theme.getColor(Theme.key_chat_emojiPanelIconSelected, resourcesProvider),
                    selectT
                ));
            }
        }

        private void setColor(int color) {
            if (currentType == SelectAnimatedEmojiDialog.TYPE_SET_REPLY_ICON || currentType == SelectAnimatedEmojiDialog.TYPE_SET_REPLY_ICON_BOTTOM) {
                color = accentColor;
            }
            PorterDuffColorFilter colorFilter = new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN);
            if (imageView != null && !isAnimatedEmoji) {
                imageView.setColorFilter(colorFilter);
                imageView.invalidate();
            }
            if (lottieDrawable != null) {
                lottieDrawable.setColorFilter(colorFilter);
                invalidate();
            }
        }
    }

    private class EmojiTabsView extends ScrollableHorizontalScrollView {
        public long id;

        public EmojiTabsView(Context context) {
            super(context);
            setSmoothScrollingEnabled(true);
            setHorizontalScrollBarEnabled(false);
            setVerticalScrollBarEnabled(false);
            setNestedScrollingEnabled(true);
            contentView = new LinearLayout(context) {
                @Override
                protected boolean drawChild(Canvas canvas, View child, long time) {
                    int save = EmojiTabsView.this.fitEdgeTab(canvas, child);
                    boolean result = super.drawChild(canvas, child, time);
                    if (save >= 0) canvas.restoreToCount(save);
                    return result;
                }

                @Override
                protected void onLayout(boolean changed, int l, int t, int r, int b) {
                    int x = getPaddingLeft(), cy = (b - t) / 2;
                    for (int i = 0; i < getChildCount(); ++i) {
                        View child = getChildAt(i);
                        if (child == settingsTab) {
                            continue;
                        }
                        if (child != null) {
                            child.layout(x, cy - child.getMeasuredHeight() / 2, x + child.getMeasuredWidth(), cy + child.getMeasuredHeight() / 2);
                            x += child.getMeasuredWidth() + AndroidUtilities.dp(2);
                        }
                    }
                }

                @Override
                protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                    int count = getChildCount();
                    int width = AndroidUtilities.dp(30) * count + AndroidUtilities.dp(2) * Math.max(0, count - 1);
                    super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), heightMeasureSpec);
                }
            };
            contentView.setOrientation(LinearLayout.HORIZONTAL);
            addView(contentView, new LayoutParams(LayoutHelper.WRAP_CONTENT, LayoutHelper.MATCH_PARENT));

            for (int i = 0; i < emojiTabsDrawableIds.length; ++i) {
                EmojiTabButton categoryTab = new EmojiTabButton(context, emojiTabsDrawableIds[i], emojiTabsAnimatedDrawableIds[i], true, false) {
                    @Override
                    public boolean onTouchEvent(MotionEvent ev) {
                        intercept(ev);
                        return super.onTouchEvent(ev);
                    }
                };
                categoryTab.setContentDescription(getEmojiCategoryName(i));
                contentView.addView(categoryTab);
            }
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(
                    MeasureSpec.makeMeasureSpec(AndroidUtilities.lerp(AndroidUtilities.dp(30), maxWidth(), showT), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(30), MeasureSpec.EXACTLY)
            );
        }

        public int maxWidth() {
            int count = Math.min(6, contentView.getChildCount());
            return AndroidUtilities.dp(30) * count + AndroidUtilities.dp(2) * Math.max(0, count - 1);
        }

        private void intercept(MotionEvent ev) {
            if (shown && !scrollingAnimation) {
                switch (ev.getAction()) {
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        touching = false;
                        EmojiTabsStrip.this.requestDisallowInterceptTouchEvent(false);
                        break;
                    case MotionEvent.ACTION_DOWN:
                    case MotionEvent.ACTION_MOVE:
                        touching = true;
                        if (!scrollingAnimation) {
                            resetScrollTo();
                        }
                        EmojiTabsStrip.this.requestDisallowInterceptTouchEvent(true);
                        break;
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            intercept(ev);
            return super.onTouchEvent(ev);
        }

        private boolean shown = forceTabsShow;
        private float showT = forceTabsShow ? 1f : 0f;

        public void show(boolean show, boolean animated) {
            if (show == shown) {
                return;
            }
            shown = show;
            if (!show) {
                scrollTo(0);
            }

            if (showAnimator != null) {
                showAnimator.cancel();
            }
            if (animated) {
                showAnimator = ValueAnimator.ofFloat(showT, show ? 1f : 0f);
                showAnimator.addUpdateListener(a -> {
                    showT = (float) a.getAnimatedValue();
                    invalidate();
                    requestLayout();
                    updateButtonsVisibility();
                    EmojiTabsStrip.this.contentView.invalidate();
                });
                showAnimator.setDuration(475);
                showAnimator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
                showAnimator.start();
            } else {
                showT = show ? 1f : 0f;
                invalidate();
                requestLayout();
                updateButtonsVisibility();
                EmojiTabsStrip.this.contentView.invalidate();
            }
        }
    }
}

class ScrollableHorizontalScrollView extends HorizontalScrollView {

    boolean touching;
    public LinearLayout contentView;
    ValueAnimator showAnimator;

    public ScrollableHorizontalScrollView(Context context) {
        super(context);
    }

    protected boolean scrollingAnimation;

    public boolean isScrolling() {
        return scrollingAnimation;
    }

    private final Rect visibleStrip = new Rect();

    private void viewport() {
        int start = getScrollX(), end = start + getWidth() - getPaddingLeft() - getPaddingRight();
        if (contentView != null && contentView.isAttachedToWindow() && contentView.getLocalVisibleRect(visibleStrip)) {
            start = Math.max(start, visibleStrip.left);
            end = Math.min(end, visibleStrip.right);
        }
        visibleStrip.set(start, 0, end, getHeight());
    }

    void fitEdgeSelection(RectF selection) {
        viewport();
        float start = Math.max(selection.left, visibleStrip.left), end = Math.min(selection.right, visibleStrip.right);
        if (start >= end) { selection.setEmpty(); return; }
        float half = selection.height() * .5f * (end - start) / selection.width();
        selection.set(start, selection.centerY() - half, end, selection.centerY() + half);
    }

    // During a drag keep the whole glyph (including its lock) in the visible part of its cell.
    // Leave the layout and hit target in the scroll view's own coordinate system.
    int fitEdgeTab(Canvas canvas, View tab) {
        float left = tab.getX(), right = left + tab.getWidth();
        viewport();
        float start = Math.max(left, visibleStrip.left);
        float end = Math.min(right, visibleStrip.right);
        if (start >= end || start == left && end == right) return -1;
        float scale = (end - start) / tab.getWidth();
        int save = canvas.save();
        canvas.translate((start + end - left - right) * .5f, 0);
        canvas.scale(scale, scale, (left + right) * .5f, tab.getY() + tab.getHeight() * .5f);
        return save;
    }

    private View pendingTab;
    private boolean animateReveal;

    void revealTab(View child, boolean animated) {
        pendingTab = child;
        animateReveal = animated && app.exteraless.appearance.MaterialMotion.enabled();
        if (child.getWidth() == 0 || isLayoutRequested() || showAnimator != null && showAnimator.isRunning()) {
            requestLayout();
            return;
        }
        revealPendingTab();
    }

    private void revealPendingTab() {
        if (pendingTab == null || getWidth() == 0 || showAnimator != null && showAnimator.isRunning()) return;
        View tab = pendingTab;
        pendingTab = null;
        if (tab.getParent() == contentView && tab.getWidth() > 0) {
            scrollToVisible(tab.getLeft(), tab.getRight(), animateReveal);
        }
    }

    private int scrollRange() {
        if (getChildCount() == 0) return 0;
        return Math.max(0, getChildAt(0).getMeasuredWidth() + getPaddingLeft() + getPaddingRight() - getMeasuredWidth());
    }

    public boolean scrollToVisible(int left, int right) {
        return scrollToVisible(left, right, app.exteraless.appearance.MaterialMotion.enabled());
    }

    private boolean scrollToVisible(int left, int right, boolean animated) {
        if (getChildCount() <= 0) {
            return false;
        }
        int viewport = getMeasuredWidth() - getPaddingLeft() - getPaddingRight();
        final int padding = Math.min(AndroidUtilities.dp(36), Math.max(0, (viewport - (right - left)) / 2));
        int to;
        if (left < getScrollX() + padding) {
            to = left - padding;
        } else if (right > getScrollX() + viewport - padding) {
            to = right - viewport + padding;
        } else {
            resetScrollTo();
            return false;
        }

        int target = MathUtils.clamp(to, 0, scrollRange());
        if (animated) scrollTo(target);
        else {
            resetScrollTo();
            scrollTo(target, 0);
        }
        return true;
    }

    private int scrollingTo = -1;
    private ValueAnimator scrollAnimator;

    public void scrollTo(int x) {
        if (getChildCount() == 0) return;
        x = MathUtils.clamp(x, 0, scrollRange());
        if (scrollAnimator != null && scrollingTo == x) {
            return;
        }
        resetScrollTo();
        if (this.getScrollX() == x) {
            return;
        }
        if (!app.exteraless.appearance.MaterialMotion.enabled()) {
            scrollTo(x, 0);
            return;
        }
        scrollingTo = x;
        scrollAnimator = ValueAnimator.ofFloat(this.getScrollX(), x);
        scrollAnimator.addUpdateListener(a -> scrollTo(Math.round((float) a.getAnimatedValue()), 0));
        scrollAnimator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
        scrollAnimator.setDuration(250);
        scrollAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                scrollingAnimation = false;
                scrollAnimator = null;
                scrollingTo = -1;
                updateButtonsVisibility();
            }

            @Override
            public void onAnimationStart(Animator animation) {
                scrollingAnimation = true;
                if (getParent() instanceof HorizontalScrollView) {
                    ((HorizontalScrollView) getParent()).requestDisallowInterceptTouchEvent(false);
                }
            }
        });
        scrollAnimator.start();
    }

    public void resetScrollTo() {
        if (scrollAnimator != null) scrollAnimator.cancel();
        scrollingTo = -1;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
            pendingTab = null;
            resetScrollTo();
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    protected void onDetachedFromWindow() {
        pendingTab = null;
        resetScrollTo();
        touching = touch = false;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        revealPendingTab();
        updateButtonsVisibility();
    }

    @Override
    protected void onScrollChanged(int l, int t, int oldl, int oldt) {
        super.onScrollChanged(l, t, oldl, oldt);
        if (Math.abs(l - oldl) < 2 || l >= scrollRange() || l == 0) {
            if (!touching) {
                requestDisallowInterceptTouchEvent(false);
            }
        }
        updateButtonsVisibility();
    }

    void updateButtonsVisibility() {
        if (contentView == null) return;
        final int count = contentView.getChildCount();
        for (int i = 0; i < count; ++i) {
            View child = contentView.getChildAt(i);
            if (child instanceof EmojiTabsStrip.EmojiTabButton) {
                int buffer = AndroidUtilities.dp(33);
                float left = child.getX() - getScrollX();
                boolean nearby = left + child.getWidth() > -buffer && left < getMeasuredWidth() + buffer;
                ((EmojiTabsStrip.EmojiTabButton) child).updateVisibilityInbounds(nearby, scrollingAnimation && !(showAnimator != null && showAnimator.isRunning()));
            }
        }
    }

    private boolean touch;

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (ev.getAction() == MotionEvent.ACTION_DOWN) {
            touch = true;
        } else if (ev.getAction() == MotionEvent.ACTION_UP || ev.getAction() == MotionEvent.ACTION_CANCEL) {
            touch = false;
        }
        return super.onTouchEvent(ev);
    }

    public boolean isTouch() {
        return touch;
    }
}
