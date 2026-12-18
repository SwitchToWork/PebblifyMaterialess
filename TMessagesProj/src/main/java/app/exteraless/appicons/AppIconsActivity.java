package app.exteraless.appicons;

import static org.telegram.messenger.LocaleController.getString;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.text.TextUtils;
import android.util.TypedValue;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import app.exteraless.appearance.FloatingDockConfig;
import org.telegram.ui.Components.BulletinFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AppIconBulletinLayout;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.Premium.PremiumFeatureBottomSheet;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;
import org.telegram.utils.glass.source.GlassSourceColor;
import org.telegram.ui.LauncherIconController.LauncherIcon;
import org.telegram.ui.PremiumPreviewFragment;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;

import java.util.ArrayList;

public class AppIconsActivity extends BaseFragment {

    private final ArrayList<LauncherIcon> icons = new ArrayList<>();
    private LauncherIcon appliedIcon;
    private LauncherIcon previewIcon;

    private static final int REQUEST_CUSTOM_ICON = 5217;
    private static final int TYPE_CUSTOM = 1;
    private static final int ICON_SECTION = 6100;
    private static final String[] ICON_FAMILIES = {"", "MATERIALLESS", "EXTERALESS", "EXTERAGRAM", "AYUGRAM", "CHERRYGRAM"};
    private int iconSection;

    private void updateIconSection() {
        icons.clear();
        String family = ICON_FAMILIES[iconSection];
        for (LauncherIcon icon : AppIcons.available(currentAccount)) {
            if (icon.name().startsWith(family)) icons.add(icon);
        }
        if (listView != null) {
            listView.getAdapter().notifyDataSetChanged();
            if (!icons.isEmpty() && !customSelected && !icons.contains(previewIcon)) {
                preview(icons.get(0));
            }
            listView.scrollToPosition(currentPreviewPosition());
            updateHeroNeighbors();
        }
    }

    private ContentView contentView;
    private AppIconHeroView heroView;
    private RecyclerListView listView;
    private GridLayoutManager layoutManager;
    private FrameLayout buttonContainer;
    private ButtonWithCounterView button;
    private ButtonWithCounterView resetButton;
    private boolean customSelected;
    private boolean customDirty;
    private boolean changing;

    private int tint;
    private ValueAnimator tintAnimator;
    private GlassSourceColor glassSource;
    private int heroHeight;
    private int bottomInset;
    private float collapse;
    private float topFade;

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    public View createView(Context context) {
        listView = null;
        updateIconSection();
        changing = customDirty = false;
        appliedIcon = previewIcon = AppIcons.current();
        customSelected = CustomAppIcon.isApplied(context);
        final Bitmap startCustom = customSelected ? CustomAppIcon.load(context) : null;
        customSelected = startCustom != null;
        if (!customSelected && !icons.contains(previewIcon) && !icons.isEmpty()) {
            previewIcon = icons.get(0);
        }
        tint = AppIcons.tint(customSelected ? AppIcons.accent(startCustom) : AppIcons.accent(context, previewIcon));

        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(false);
        actionBar.setCastShadows(false);
        actionBar.setAddToContainer(false);
        actionBar.setItemsColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText), false);
        actionBar.setItemsBackgroundColor(getThemedColor(Theme.key_listSelector), false);
        var categories = actionBar.createMenu().addItem(ICON_SECTION, R.drawable.ic_ab_other);
        String[] names = {FloatingDockConfig.tr("Все иконки", "All icons"), "materialless", "exteraless", "exteragram", "ayugram", "cherrygram"};
        for (int i = 0; i < names.length; i++) {
            categories.addSubItem(ICON_SECTION + 1 + i, R.drawable.msg_customize, names[i]);
        }
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id > ICON_SECTION && id <= ICON_SECTION + ICON_FAMILIES.length) {
                    iconSection = id - ICON_SECTION - 1;
                    updateIconSection();
                }
            }
        });

        contentView = new ContentView(context);

        glassSource = new GlassSourceColor();
        glassSource.setColor(topColor());
        actionBar.setupGlass(new BlurredBackgroundDrawableViewFactory(glassSource),
                BlurredBackgroundProviderImpl.topPanelChatActivity(getResourceProvider()));
        if (RecyclerListView.materialSettingsEnabled()) {
            actionBar.setTitle(FloatingDockConfig.tr("Иконка приложения", "App icon"));
            actionBar.setCenterTitleAndGlass(true);
            getBaseSimpleGlass().applyMaterialHeader(actionBar, getResourceProvider());
        } else {
            actionBar.setGlassOnlyBack();
        }

        heroView = new AppIconHeroView(context, getResourceProvider());
        if (customSelected) {
            heroView.setCustom(startCustom, customTitle());
        } else {
            heroView.set(previewIcon);
        }
        contentView.addView(heroView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP));

        listView = new RecyclerListView(context, getResourceProvider());
        layoutManager = new GridLayoutManager(context, 1, RecyclerView.HORIZONTAL, false);
        listView.setLayoutManager(layoutManager);
        listView.setAdapter(new Adapter());
        listView.setClipToPadding(false);
        listView.setVerticalScrollBarEnabled(false);
        listView.setSelectorDrawableColor(Color.TRANSPARENT);
        listView.setOnItemClickListener((view, position) -> {
            if (changing) return;
            if (position == 0) {
                // фото уже выбрано: просто выбираем его; выбор нового только после сброса
                if (getParentActivity() != null && CustomAppIcon.exists(getParentActivity())) {
                    selectSavedCustom();
                } else {
                    pickCustomIcon();
                }
            } else if (position > 0 && position <= icons.size()) {
                preview(icons.get(position - 1));
            }
        });
        contentView.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 124, Gravity.BOTTOM, 0, 0, 0, 86));
        heroView.setOnTouchListener(new View.OnTouchListener() {
            private float downX;
            @Override public boolean onTouch(View view, android.view.MotionEvent e) {
                if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
                    downX = e.getX();
                    return true;
                }
                if (e.getActionMasked() == android.view.MotionEvent.ACTION_UP) {
                    float delta = e.getX() - downX;
                    if (Math.abs(delta) > AndroidUtilities.dp(36)) {
                        movePreview(delta < 0 ? 1 : -1);
                    } else if (Math.abs(delta) < AndroidUtilities.dp(12)) {
                        movePreview(heroView.neighborDirection(e.getX(), e.getY()));
                    }
                    return true;
                }
                return true;
            }
        });

        button = new ButtonWithCounterView(context, true, getResourceProvider());
        button.setRoundRadius(24);
        button.setOnClickListener(v -> apply());
        // «Сброс» слева на тёмной подложке, «Оставить эту» справа
        resetButton = new ButtonWithCounterView(context, true, getResourceProvider());
        resetButton.setRoundRadius(24);
        resetButton.setColor(getThemedColor(Theme.key_windowBackgroundGray));
        resetButton.setTextColorKey(Theme.key_featuredStickers_addButton);
        resetButton.setText(FloatingDockConfig.tr("Сброс", "Reset"), false);
        resetButton.setOnClickListener(v -> resetCustom());
        final LinearLayout buttons = new LinearLayout(context);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.addView(resetButton, LayoutHelper.createLinear(0, 48, 1f, 0, 0, 8, 0));
        buttons.addView(button, LayoutHelper.createLinear(0, 48, 1f, 0, 0, 0, 0));
        updateButton(false);
        listView.scrollToPosition(currentPreviewPosition());
        buttonContainer = new FrameLayout(context);
        buttonContainer.addView(buttons, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 48, Gravity.BOTTOM, 16, 12, 16, 12));
        buttonContainer.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> updateListPadding());
        contentView.addView(buttonContainer, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.BOTTOM));

        contentView.addView(actionBar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP));
        updateButtonFade();
        fragmentView = contentView;
        return contentView;
    }

    @Override
    public void onFragmentDestroy() {
        cancelTintAnimation();
        super.onFragmentDestroy();
    }

    private void cancelTintAnimation() {
        if (tintAnimator != null) {
            tintAnimator.removeAllListeners();
            tintAnimator.removeAllUpdateListeners();
            tintAnimator.cancel();
            tintAnimator = null;
        }
    }

    @Override
    public void onInsets(int left, int top, int right, int bottom) {
        bottomInset = bottom;
        if (contentView != null) {
            contentView.requestLayout();
        }
        updateListPadding();
    }

    @Override
    public boolean isLightStatusBar() {
        return AndroidUtilities.computePerceivedBrightness(topColor()) > 0.6f;
    }

    private int currentPreviewPosition() {
        return customSelected ? 0 : Math.max(0, icons.indexOf(previewIcon) + 1);
    }

    private void movePreview(int direction) {
        if (changing) return;
        int position = currentPreviewPosition();
        int next = Math.max(0, Math.min(icons.size(), position + direction));
        if (next == position) return;
        if (next == 0) {
            if (getParentActivity() != null && CustomAppIcon.exists(getParentActivity())) selectSavedCustom();
            else pickCustomIcon();
        } else {
            preview(icons.get(next - 1));
        }
        if (listView != null) listView.smoothScrollToPosition(next);
    }

    private void updateHeroNeighbors() {
        if (heroView == null || getContext() == null) return;
        int position = currentPreviewPosition();
        LauncherIcon previous = position > 1 ? icons.get(position - 2) : null;
        LauncherIcon next = position < icons.size() ? icons.get(position) : null;
        boolean customOnLeft = position == 1;
        Bitmap bitmap = customOnLeft ? CustomAppIcon.load(getContext()) : null;
        heroView.setNeighbors(previous, customOnLeft, bitmap, next);
    }

    private void preview(LauncherIcon icon) {
        if (icon == previewIcon && !customSelected) {
            return;
        }
        customSelected = false;
        previewIcon = icon;
        heroView.set(icon);
        animateTint(AppIcons.tint(AppIcons.accent(getContext(), icon)));
        updateButton(true);
        for (int i = 0; i < listView.getChildCount(); i++) {
            View child = listView.getChildAt(i);
            if (child instanceof AppIconCell) {
                AppIconCell cell = (AppIconCell) child;
                cell.set(cell.getIcon(), !customSelected && cell.getIcon() == previewIcon, true);
            } else if (child instanceof CustomCell) {
                ((CustomCell) child).bind();
            }
        }
    }

    /** Выбирает уже сохранённую свою иконку, не предлагая выбрать фото заново. */
    private void selectSavedCustom() {
        final Context context = getParentActivity();
        if (context == null || customSelected) {
            return;
        }
        final Bitmap bitmap = CustomAppIcon.load(context);
        if (bitmap == null) {
            pickCustomIcon();
            return;
        }
        customSelected = true;
        customDirty = !CustomAppIcon.isApplied(context);
        heroView.setCustom(bitmap, customTitle());
        animateTint(AppIcons.tint(AppIcons.accent(bitmap)));
        updateButton(true);
        refreshCells();
    }

    private void pickCustomIcon() {
        if (getParentActivity() == null) {
            return;
        }
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        getParentActivity().startActivityForResult(
                Intent.createChooser(intent, FloatingDockConfig.tr("Выберите изображение", "Choose an image")),
                REQUEST_CUSTOM_ICON);
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQUEST_CUSTOM_ICON) {
            super.onActivityResultFragment(requestCode, resultCode, data);
            return;
        }
        if (resultCode != android.app.Activity.RESULT_OK || data == null || data.getData() == null
                || getParentActivity() == null) {
            return;
        }
        final Uri uri = data.getData();
        final Context context = getParentActivity().getApplicationContext();
        runCustomTask(() -> CustomAppIcon.save(context, uri) ? CustomAppIcon.load(context) : null, bitmap -> {
            if (bitmap == null) {
                BulletinFactory.of(this).createSimpleBulletin(R.raw.error,
                        FloatingDockConfig.tr("Не удалось сохранить изображение", "Couldn’t save the image")).show();
                return;
            }
            customSelected = customDirty = true;
            heroView.setCustom(bitmap, customTitle());
            animateTint(AppIcons.tint(AppIcons.accent(bitmap)));
            updateButton(true);
            refreshCells();
        });
    }

    private CharSequence customTitle() {
        return FloatingDockConfig.tr("Ярлык из фото", "Photo shortcut");
    }

    private void refreshCells() {
        if (listView == null) {
            return;
        }
        for (int i = 0; i < listView.getChildCount(); i++) {
            final View child = listView.getChildAt(i);
            if (child instanceof AppIconCell) {
                final AppIconCell cell = (AppIconCell) child;
                cell.set(cell.getIcon(), !customSelected && cell.getIcon() == previewIcon, true);
            } else if (child instanceof CustomCell) {
                ((CustomCell) child).bind();
            }
        }
    }

    private void resetCustom() {
        if (getParentActivity() == null) return;
        final Context context = getParentActivity().getApplicationContext();
        runCustomTask(() -> CustomAppIcon.disable(context, true), success -> {
            if (!success) {
                showChangeError();
                return;
            }
            customSelected = customDirty = false;
            previewIcon = appliedIcon = AppIcons.current();
            heroView.set(previewIcon);
            animateTint(AppIcons.tint(AppIcons.accent(getContext(), previewIcon)));
            updateButton(true);
            refreshCells();
            BulletinFactory.of(this).createSimpleBulletin(R.raw.info,
                    FloatingDockConfig.tr("Ярлык сброшен", "Shortcut reset")).show();
        });
    }

    private void applyCustom() {
        final Context context = getParentActivity().getApplicationContext();
        final boolean saved = !customDirty;
        runCustomTask(() -> {
            if (saved && CustomAppIcon.stillApplied(context)) return null;
            CharSequence label = context.getApplicationInfo().loadLabel(context.getPackageManager());
            return CustomAppIcon.apply(context, label);
        }, result -> {
            if (result == null) {
                finishFragment();
            } else if (result == CustomAppIcon.Result.FAILED) {
                showChangeError();
            } else {
                customDirty = false;
                updateButton(true);
                BulletinFactory.of(this).createSimpleBulletin(R.raw.info, result == CustomAppIcon.Result.UPDATED
                        ? FloatingDockConfig.tr("Ярлык обновлён", "Shortcut updated")
                        : FloatingDockConfig.tr("Подтвердите добавление ярлыка на рабочий стол", "Confirm adding the home screen shortcut")).show();
            }
        });
    }

    private void showChangeError() {
        BulletinFactory.of(this).createSimpleBulletin(R.raw.error,
                FloatingDockConfig.tr("Не удалось сменить иконку", "Couldn’t change the icon")).show();
    }

    private void setChanging(boolean busy) {
        changing = busy;
        button.setEnabled(!busy);
        resetButton.setEnabled(!busy);
        button.setLoading(busy);
    }

    private boolean finishChange(View source) {
        if (source != button || isFinished || isFinishing() || getParentActivity() == null) return false;
        setChanging(false);
        return true;
    }

    private <T> void runCustomTask(Utilities.Callback0Return<T> task, Utilities.Callback<T> done) {
        if (changing || button == null || isFinished || isFinishing()) return;
        final View source = button;
        setChanging(true);
        if (!Utilities.globalQueue.postRunnable(() -> {
            try {
                T value = task.run();
                AndroidUtilities.runOnUIThread(() -> {
                    if (finishChange(source)) done.run(value);
                });
            } catch (RuntimeException e) {
                FileLog.e(e);
                AndroidUtilities.runOnUIThread(() -> {
                    if (finishChange(source)) showChangeError();
                });
            }
        }) && finishChange(source)) showChangeError();
    }

    private void apply() {
        if (changing || isFinished || isFinishing() || getParentActivity() == null) return;
        if (customSelected) {
            applyCustom();
            return;
        }
        if (previewIcon == null) {
            return;
        }
        if (previewIcon != appliedIcon && AppIcons.locked(previewIcon)) {
            showDialog(new PremiumFeatureBottomSheet(this, PremiumPreviewFragment.PREMIUM_FEATURE_APPLICATION_ICONS, true));
            return;
        }
        final LauncherIcon selected = previewIcon;
        final boolean keep = selected == appliedIcon && !CustomAppIcon.hasSelection(getParentActivity());
        final View source = button;
        setChanging(true);
        AppIcons.apply(selected, success -> {
            if (!finishChange(source)) return;
            appliedIcon = success ? selected : AppIcons.current();
            updateButton(true);
            if (!success) {
                showChangeError();
            } else if (keep) {
                finishFragment();
            } else {
                Bulletin.make(this, new AppIconBulletinLayout(getContext(), appliedIcon, getResourceProvider()), Bulletin.DURATION_SHORT).show();
            }
        });
    }

    private void updateButton(boolean animated) {
        updateHeroNeighbors();
        if (button != null) {
            if (customSelected) {
                button.setText(customDirty ? FloatingDockConfig.tr("Создать ярлык", "Create shortcut")
                        : FloatingDockConfig.tr("Оставить ярлык", "Keep shortcut"), animated);
            } else {
                boolean keep = previewIcon == appliedIcon && !CustomAppIcon.hasSelection(getContext());
                button.setText(getString(keep ? R.string.AppIconsKeep : R.string.AppIconsSelect), animated);
            }
        }
        if (resetButton != null) {
            resetButton.setVisibility(customSelected ? View.VISIBLE : View.GONE);
        }
    }

    private int baseColor() {
        int gray = getThemedColor(Theme.key_windowBackgroundGray);
        return tint == 0 ? gray : ColorUtils.blendARGB(gray, tint, 0.25f);
    }

    private int topColor() {
        return tint == 0 ? baseColor() : ColorUtils.blendARGB(baseColor(), tint, 0.7f);
    }

    private void animateTint(int to) {
        cancelTintAnimation();
        if (tint == to) {
            return;
        }
        int from = tint;
        if (from == 0 || to == 0) {
            tint = to;
            invalidateTop();
            updateStatusBar();
            return;
        }
        tintAnimator = ValueAnimator.ofFloat(0f, 1f).setDuration(280);
        tintAnimator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
        tintAnimator.addUpdateListener(a -> {
            tint = ColorUtils.blendARGB(from, to, (float) a.getAnimatedValue());
            invalidateTop();
        });
        tintAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                tint = to;
                updateStatusBar();
            }
        });
        tintAnimator.start();
    }

    private void invalidateTop() {
        contentView.invalidate();
        if (glassSource != null) {
            glassSource.setColor(topColor());
            actionBar.invalidate();
        }
    }

    private void updateStatusBar() {
        if (getParentActivity() != null) {
            AndroidUtilities.setLightStatusBar(getParentActivity().getWindow(), isLightStatusBar());
        }
    }

    private void updateButtonFade() {
        int color = getThemedColor(Theme.key_windowBackgroundWhite);
        buttonContainer.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{ColorUtils.setAlphaComponent(color, 0), color, color}));
    }

    private void updateListPadding() {
        if (listView == null) {
            return;
        }
        int side = AndroidUtilities.dp(8);
        int top = AndroidUtilities.dp(4);
        int bottom = AndroidUtilities.dp(4);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) listView.getLayoutParams();
        int margin = bottomInset + AndroidUtilities.dp(82);
        if (lp.bottomMargin != margin) {
            lp.bottomMargin = margin;
            listView.setLayoutParams(lp);
        }
        if (listView.getPaddingTop() != top || listView.getPaddingBottom() != bottom || listView.getPaddingLeft() != side) {
            // список стоял в самом начале (или ещё не разложен): после смены отступа
            // возвращаем его к началу, иначе он открывается прокрученным «с середины»
            final boolean empty = listView.getChildCount() == 0;
            final boolean wasAtTop = isListAtTop();
            listView.setPadding(side, top, side, bottom);
            if (empty) {
                layoutManager.scrollToPositionWithOffset(currentPreviewPosition(), 0);
            } else if (wasAtTop) {
                layoutManager.scrollToPositionWithOffset(0, 0);
            }
        }
    }

    private boolean isListAtTop() {
        if (listView.getChildCount() == 0) {
            return true;
        }
        for (int i = 0; i < listView.getChildCount(); i++) {
            View child = listView.getChildAt(i);
            if (listView.getChildAdapterPosition(child) == 0) {
                return child.getTop() >= listView.getPaddingTop() - AndroidUtilities.dp(1);
            }
        }
        return false;
    }

    private int collapseRange() {
        return Math.max(0, heroHeight - ActionBar.getCurrentActionBarHeight() - AndroidUtilities.statusBarHeight);
    }

    private void updateCollapse() {
        if (listView == null || heroView == null) {
            return;
        }
        int scrolled = listView.getChildCount() > 0 ? Integer.MAX_VALUE / 2 : 0;
        for (int i = 0; i < listView.getChildCount(); i++) {
            View child = listView.getChildAt(i);
            if (listView.getChildAdapterPosition(child) == 0) {
                scrolled = listView.getPaddingTop() - child.getTop();
                break;
            }
        }
        scrolled = Math.max(0, scrolled);
        int range = collapseRange();
        float newCollapse = range <= 0 ? 0f : Math.min(1f, scrolled / (float) range);
        float newFade = Math.min(1f, scrolled / (float) AndroidUtilities.dp(16));
        if (Math.abs(newCollapse - collapse) > 0.0005f || Math.abs(newFade - topFade) > 0.0005f) {
            collapse = newCollapse;
            topFade = newFade;
            heroView.setCollapse(collapse);
            contentView.invalidate();
        }
    }

    private int spanCount(int width) {
        float available = width - AndroidUtilities.dp(8) * 2;
        int count = Math.max(3, Math.min(8, Math.round(available / AndroidUtilities.dp(100))));
        return count < 8 && available / count > AndroidUtilities.dp(112) ? count + 1 : count;
    }

    private class ContentView extends FrameLayout {

        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint panelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path panelPath = new Path();
        private final float[] radii = new float[8];
        private int glowColor;
        private float glowCy, glowCx;
        private int glowWidth;
        private GradientDrawable topFadeDrawable;
        private int topFadeColor;

        ContentView(Context context) {
            super(context);
            setWillNotDraw(false);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int width = MeasureSpec.getSize(widthMeasureSpec);
            int height = MeasureSpec.getSize(heightMeasureSpec);
            boolean wide = width > height && width >= AndroidUtilities.dp(560);
            int header = AndroidUtilities.statusBarHeight + ActionBar.getCurrentActionBarHeight();
            int bottomMargin = bottomInset + AndroidUtilities.dp(82);
            int listHeight = AndroidUtilities.dp(136);
            int heroWidth = wide ? width / 2 : width;
            FrameLayout.LayoutParams heroParams = (FrameLayout.LayoutParams) heroView.getLayoutParams();
            heroParams.width = wide ? heroWidth : LayoutHelper.MATCH_PARENT;
            heroParams.gravity = Gravity.TOP | Gravity.LEFT;
            FrameLayout.LayoutParams listParams = (FrameLayout.LayoutParams) listView.getLayoutParams();
            listParams.width = wide ? width - heroWidth : LayoutHelper.MATCH_PARENT;
            listParams.height = listHeight;
            listParams.bottomMargin = bottomMargin;
            listParams.gravity = Gravity.BOTTOM | Gravity.RIGHT;
            int topPadding = header + AndroidUtilities.dp(wide ? 8 : 24);
            int bottomPadding = AndroidUtilities.dp(wide ? 8 : 16);
            heroView.setPadding(0, topPadding, 0, bottomPadding);
            int available = height - bottomMargin - (wide ? 0 : listHeight) - topPadding
                    - bottomPadding - heroView.getTextBlockHeight();
            int widthLimit = (int) ((heroWidth - AndroidUtilities.dp(44)) / 2.24f);
            int previewSize = Math.min(available, widthLimit);
            heroView.setPreviewSizeDp(Math.max(32, Math.min(AppIconHeroView.PREVIEW_DP, (int) (previewSize / AndroidUtilities.density))));
            buttonContainer.setPadding(0, 0, 0, bottomInset);

            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            int measuredHeroHeight = heroView.getMeasuredHeight();
            if (measuredHeroHeight > 0 && measuredHeroHeight != heroHeight) {
                heroHeight = measuredHeroHeight;
                AndroidUtilities.runOnUIThread(AppIconsActivity.this::updateListPadding);
            }
        }

        @Override
        protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
            super.onLayout(changed, left, top, right, bottom);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            canvas.drawColor(baseColor());
            if (tint == 0 || collapse >= 1f || heroHeight <= 0) {
                return;
            }
            float cy = heroView.previewCenterY();
            float cx = heroView.getLeft() + heroView.getWidth() * .5f;
            if (glowColor != tint || glowWidth != getWidth() || glowCy != cy || glowCx != cx) {
                glowColor = tint;
                glowWidth = getWidth();
                glowCy = cy;
                glowCx = cx;
                float radius = Math.max(heroView.getWidth(), heroHeight) * 0.9f;
                glowPaint.setShader(new RadialGradient(cx, cy, radius,
                        new int[]{ColorUtils.setAlphaComponent(tint, 200), ColorUtils.setAlphaComponent(tint, 0)},
                        new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            }
            glowPaint.setAlpha((int) ((1f - collapse) * 255));
            canvas.drawRect(0, 0, getWidth(), getHeight(), glowPaint);
        }

        @Override
        protected boolean drawChild(Canvas canvas, View child, long drawingTime) {
            if (child != listView) {
                return super.drawChild(canvas, child, drawingTime);
            }
            float radius = AndroidUtilities.dp(20);
            radii[0] = radii[1] = radii[2] = radii[3] = radius;
            float top = listView.getY();
            AndroidUtilities.rectTmp.set(child.getLeft(), top, child.getRight(), getHeight());
            panelPath.rewind();
            panelPath.addRoundRect(AndroidUtilities.rectTmp, radii, Path.Direction.CW);
            int white = getThemedColor(Theme.key_windowBackgroundWhite);
            panelPaint.setColor(white);
            canvas.drawPath(panelPath, panelPaint);
            canvas.save();
            canvas.clipPath(panelPath);
            boolean result = super.drawChild(canvas, child, drawingTime);
            if (topFade > 0f) {
                if (topFadeDrawable == null || topFadeColor != white) {
                    topFadeColor = white;
                    topFadeDrawable = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                            new int[]{white, ColorUtils.setAlphaComponent(white, 0)});
                }
                topFadeDrawable.setBounds(child.getLeft(), (int) top, child.getRight(), (int) top + AndroidUtilities.dp(24));
                topFadeDrawable.setAlpha((int) (topFade * 255));
                topFadeDrawable.draw(canvas);
            }
            canvas.restore();
            return result;
        }
    }

    private class Adapter extends RecyclerListView.SelectionAdapter {

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return true;
        }

        @Override
        public int getItemCount() {
            return icons.size() + 1;
        }

        @Override
        public int getItemViewType(int position) {
            return position == 0 ? TYPE_CUSTOM : 0;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == TYPE_CUSTOM) {
                CustomCell custom = new CustomCell(parent.getContext());
                custom.setLayoutParams(new RecyclerView.LayoutParams(AndroidUtilities.dp(96), ViewGroup.LayoutParams.WRAP_CONTENT));
                return new RecyclerListView.Holder(custom);
            }
            AppIconCell cell = new AppIconCell(parent.getContext(), getResourceProvider());
            cell.setLayoutParams(new RecyclerView.LayoutParams(AndroidUtilities.dp(96), ViewGroup.LayoutParams.WRAP_CONTENT));
            return new RecyclerListView.Holder(cell);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            if (holder.itemView instanceof CustomCell) {
                ((CustomCell) holder.itemView).bind();
                return;
            }
            LauncherIcon icon = icons.get(position - 1);
            ((AppIconCell) holder.itemView).set(icon, !customSelected && icon == previewIcon, false);
        }
    }

    /** Первая ячейка: выбор своего изображения; по размеру и отступам как остальные иконки. */
    private class CustomCell extends LinearLayout {

        private final FrameLayout box;
        private final ImageView image;
        private final View plus;
        private final Paint selectionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        CustomCell(Context context) {
            super(context);
            setWillNotDraw(false);
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER_HORIZONTAL);
            setPadding(AndroidUtilities.dp(4), AndroidUtilities.dp(10), AndroidUtilities.dp(4), AndroidUtilities.dp(12));
            box = new FrameLayout(context);
            // внутри контейнера 68dp кружок отступает на 5dp, как у остальных иконок
            final FrameLayout circleBox = new FrameLayout(context);
            final GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(getThemedColor(Theme.key_windowBackgroundGray));
            circleBox.setBackground(circle);
            circleBox.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override
                public void getOutline(View view, android.graphics.Outline outline) {
                    outline.setOval(0, 0, view.getWidth(), view.getHeight());
                }
            });
            circleBox.setClipToOutline(true);
            image = new ImageView(context);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            circleBox.addView(image, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
            // плюс рисуется линиями ровно по центру кружка (у символа «+» шрифт смещает его вверх)
            final int plusColor = getThemedColor(Theme.key_featuredStickers_addButton);
            plus = new View(context) {
                private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

                @Override
                protected void onDraw(Canvas canvas) {
                    final float cx = getWidth() / 2f, cy = getHeight() / 2f;
                    final float half = Math.min(getWidth(), getHeight()) * 0.2f;
                    paint.setColor(plusColor);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    paint.setStrokeWidth(AndroidUtilities.dp(3.5f));
                    canvas.drawLine(cx - half, cy, cx + half, cy, paint);
                    canvas.drawLine(cx, cy - half, cx, cy + half, paint);
                }
            };
            circleBox.addView(plus, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
            box.addView(circleBox, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.CENTER, 5, 5, 5, 5));
            addView(box, LayoutHelper.createLinear(68, 68, Gravity.CENTER_HORIZONTAL));
            final TextView title = new TextView(context);
            title.setGravity(Gravity.CENTER);
            title.setMaxLines(2);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            title.setLineSpacing(0, 0.95f);
            title.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
            title.setText(FloatingDockConfig.tr("Ярлык\nиз фото", "Photo\nshortcut"));
            addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                    Gravity.CENTER_HORIZONTAL, 0, 8, 0, 0));
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            final int size = Math.max(AndroidUtilities.dp(40), Math.min(AndroidUtilities.dp(68),
                    MeasureSpec.getSize(widthMeasureSpec) - getPaddingLeft() - getPaddingRight()));
            final LayoutParams params = (LayoutParams) box.getLayoutParams();
            if (params.width != size) {
                params.width = params.height = size;
            }
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (!customSelected) {
                return;
            }
            selectionPaint.setColor(ColorUtils.blendARGB(getThemedColor(Theme.key_windowBackgroundWhite),
                    getThemedColor(Theme.key_featuredStickers_addButton), 0.07f));
            AndroidUtilities.rectTmp.set(AndroidUtilities.dp(2), AndroidUtilities.dp(2),
                    getWidth() - AndroidUtilities.dp(2), getHeight() - AndroidUtilities.dp(2));
            canvas.drawRoundRect(AndroidUtilities.rectTmp, AndroidUtilities.dp(16), AndroidUtilities.dp(16), selectionPaint);
        }

        void bind() {
            final Bitmap bitmap = CustomAppIcon.load(getContext());
            image.setImageBitmap(bitmap);
            plus.setVisibility(bitmap == null ? VISIBLE : GONE);
            invalidate();
        }
    }
}
