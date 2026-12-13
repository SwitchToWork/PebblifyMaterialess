package app.exteraless.settingslist;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.Components.UItem;

import java.util.ArrayList;

import app.exteraless.appearance.FloatingDockConfig;
import app.exteraless.features.BuiltInFeatures;
import app.exteraless.updater.GitHubUpdater;

/**
 * Главный экран настроек в стиле Material 3 Expressive: заголовок, карточка профиля
 * (аватар в волнистой рамке, «Аккаунты» и карандаш), постоянная строка «Обновления», квадратные
 * плитки 1:1 (materialless, exteraless, ayugram, «Плагины») и карточка «О приложении». Включается переключателем в настройках materialless
 * ({@link app.exteraless.features.BuiltInFeatures#expressiveSettings()}).
 * Все блоки отдаются в список как кастомные элементы фиксированной высоты (dp).
 */
public final class ExpressiveSettings {

    public interface ColorSource {
        int get(int key);
    }

    public interface Actions {
        void openAvatarMenu();

        void showAccounts(View anchor);

        void editProfile();

        void openMaterialless();

        void openExteraless();

        void openAyugram();

        void openPlugins();

        void openUpdate();

        void openAbout();

        boolean aboutLongPress();
    }

    private static final int H_CARD = 156;
    private static final int H_BANNER = 96;
    private static final int H_ABOUT = 116;

    private final Context context;
    private final ColorSource colors;
    private final int titleHeightDp;

    public final FrameLayout titleBlock;
    public final FrameLayout profileBlock;
    public final FrameLayout bannerBlock;
    /** Ряды квадратных плиток: в каждом по две. */
    public final FrameLayout tilesBlock;
    public final FrameLayout tilesBlock2;
    public final FrameLayout aboutBlock;

    public final AvatarDrawable avatarDrawable = new AvatarDrawable();
    public final BackupImageView avatarView;

    private final TextView titleText;

    private final FrameLayout cardSurface;
    private final TextView nameView;
    private final TextView subView;
    private final FrameLayout cameraButton;
    private final ImageView cameraIcon;
    private final LinearLayout accountsButton;
    private final ImageView accountsIcon;
    private final TextView accountsText;
    private final FrameLayout editButton;
    private final ImageView editIcon;

    private final LinearLayout bannerSurface;
    private final Badge bannerBadge;
    private final TextView bannerTitle;
    private final TextView bannerSub;

    private final TextView bannerAction;
    private boolean bannerHasRelease;

    private final Tile tileMl;
    private final Tile tileExtra;
    private final Tile tileAyu;
    private final Tile tilePlugins;
    private final FrameLayout[] slots = new FrameLayout[4];
    private int contentWidthPx;
    private int topSpacePx;

    private final LinearLayout aboutSurface;
    private final Badge aboutBadge;
    private final TextView aboutTitle;
    private final TextView aboutSub;
    private final FrameLayout chevronButton;
    private final ImageView chevronIcon;

    private static String tr(String ru, String en) {
        return FloatingDockConfig.tr(ru, en);
    }

    public ExpressiveSettings(Context context, Actions actions, ColorSource colors) {
        this.context = context;
        this.colors = colors;

        final int actionBarDp = Math.round(ActionBar.getCurrentActionBarHeight() / AndroidUtilities.density);
        titleHeightDp = actionBarDp + 10;

        // ------------------------------------------------------------ заголовок
        titleBlock = new FrameLayout(context);
        // заголовок «Настройки» живёт в верхней панели, здесь только отступ под подложку
        titleText = text(32, true, 1);
        titleText.setText(LocaleController.getString(R.string.Settings));

        // ------------------------------------------------------------ карточка профиля
        profileBlock = new FrameLayout(context);
        cardSurface = new FrameLayout(context);
        profileBlock.addView(cardSurface, fl(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.TOP, dp(12), dp(4), dp(12), dp(4)));

        avatarView = new CookieAvatarView(context);
        cardSurface.addView(avatarView, fl(dp(112), dp(112), Gravity.LEFT | Gravity.CENTER_VERTICAL, dp(18), 0, 0, 0));
        avatarView.setOnClickListener(v -> actions.openAvatarMenu());
        ScaleStateListAnimator.apply(avatarView);

        cameraButton = new FrameLayout(context);
        cameraIcon = icon(R.drawable.filled_premium_camera);
        cameraButton.addView(cameraIcon, fl(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER, 0, 0, 0, 0));
        cardSurface.addView(cameraButton, fl(dp(40), dp(40), Gravity.LEFT | Gravity.BOTTOM, dp(92), 0, 0, dp(10)));
        cameraButton.setOnClickListener(v -> actions.openAvatarMenu());
        ScaleStateListAnimator.apply(cameraButton);

        final LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        cardSurface.addView(column, fl(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.TOP | Gravity.LEFT, dp(146), dp(14), dp(16), dp(14)));

        nameView = text(24, true, 1);
        column.addView(nameView, ll(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 0));
        subView = text(15, false, 1);
        column.addView(subView, ll(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, dp(2), 0, 0));

        column.addView(new View(context), ll(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f, 0, 0, 0, 0));

        final LinearLayout buttons = new LinearLayout(context);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        column.addView(buttons, ll(ViewGroup.LayoutParams.MATCH_PARENT, dp(44), 0, 0, 0, 0, 0));

        accountsButton = new LinearLayout(context);
        accountsButton.setOrientation(LinearLayout.HORIZONTAL);
        accountsButton.setGravity(Gravity.CENTER);
        accountsButton.setPadding(dp(10), 0, dp(10), 0);
        accountsIcon = icon(R.drawable.msg_openprofile);
        accountsButton.addView(accountsIcon, ll(dp(22), dp(22), 0, 0, 0, dp(6), 0));
        accountsText = text(15, true, 1);
        accountsText.setText(tr("Аккаунты", "Accounts"));
        accountsButton.addView(accountsText, ll(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 0));
        buttons.addView(accountsButton, ll(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f, 0, 0, 0, 0));
        accountsButton.setOnClickListener(v -> actions.showAccounts(v));
        ScaleStateListAnimator.apply(accountsButton);

        editButton = new FrameLayout(context);
        editIcon = icon(R.drawable.msg_edit);
        editButton.addView(editIcon, fl(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER, 0, 0, 0, 0));
        buttons.addView(editButton, ll(dp(44), ViewGroup.LayoutParams.MATCH_PARENT, 0, dp(4), 0, 0, 0));
        editButton.setOnClickListener(v -> actions.editProfile());
        ScaleStateListAnimator.apply(editButton);

        // ------------------------------------------------------------ баннер обновления
        bannerBlock = new FrameLayout(context);
        bannerSurface = new LinearLayout(context);
        bannerSurface.setOrientation(LinearLayout.HORIZONTAL);
        bannerSurface.setGravity(Gravity.CENTER_VERTICAL);
        bannerSurface.setPadding(dp(16), dp(12), dp(16), dp(12));
        bannerBlock.addView(bannerSurface, fl(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.TOP, dp(12), dp(4), dp(12), dp(4)));
        bannerBadge = new Badge(R.drawable.msg_download, 12, 0.07f);
        bannerSurface.addView(bannerBadge.view, ll(dp(60), dp(60), 0, 0, 0, dp(16), 0));
        final LinearLayout bannerColumn = new LinearLayout(context);
        bannerColumn.setOrientation(LinearLayout.VERTICAL);
        bannerSurface.addView(bannerColumn, ll(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f, 0, 0, 0, 0));
        bannerTitle = text(19, true, 1);
        bannerColumn.addView(bannerTitle, ll(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 0));
        bannerSub = text(15, false, 2);
        bannerSub.setText(tr("Нажмите, чтобы посмотреть изменения", "Tap to see what’s new"));
        bannerColumn.addView(bannerSub, ll(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, dp(2), 0, 0));
        bannerAction = text(16, true, 1);
        bannerAction.setText(tr("Открыть", "Open"));
        bannerAction.setPadding(dp(8), dp(8), dp(4), dp(8));
        bannerSurface.addView(bannerAction, ll(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, dp(8), 0, 0, 0));
        bannerSurface.setOnClickListener(v -> actions.openUpdate());
        ScaleStateListAnimator.apply(bannerSurface);

        // ------------------------------------------------------------ плитки (квадратные 1:1)
        tileMl = new Tile(R.drawable.ml_tile_materialless, 12, 0.07f, "materialless",
                tr("Dock, уведомления, функции", "Dock, notifications, features"), actions::openMaterialless);
        tileExtra = new Tile(R.drawable.ml_tile_exteraless, 4, 0.12f, "exteraless",
                tr("Родные настройки exteraless", "Native exteraless settings"), actions::openExteraless);
        tileAyu = new Tile(R.drawable.ml_tile_ayu_settings, 8, 0.08f, "ayugram",
                tr("Настройки Ayumoments", "Ayumoments settings"), actions::openAyugram);
        tilePlugins = new Tile(R.drawable.msg_plugins, 6, 0.10f, tr("Плагины", "Plugins"),
                tr("Оформление, безопасность и т.д.", "Appearance, security, etc."), actions::openPlugins);

        tilesBlock = new FrameLayout(context);
        tilesBlock2 = new FrameLayout(context);
        buildRow(tilesBlock, 0);
        buildRow(tilesBlock2, 2);

        // ------------------------------------------------------------ «О приложении»
        aboutBlock = new FrameLayout(context);
        aboutSurface = new LinearLayout(context);
        aboutSurface.setOrientation(LinearLayout.HORIZONTAL);
        aboutSurface.setGravity(Gravity.CENTER_VERTICAL);
        aboutSurface.setPadding(dp(20), dp(12), dp(16), dp(12));
        aboutBlock.addView(aboutSurface, fl(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.TOP, dp(12), dp(4), dp(12), dp(12)));
        aboutBadge = new Badge(R.drawable.msg_info, 8, 0.06f);
        aboutSurface.addView(aboutBadge.view, ll(dp(60), dp(60), 0, 0, 0, dp(16), 0));
        final LinearLayout aboutColumn = new LinearLayout(context);
        aboutColumn.setOrientation(LinearLayout.VERTICAL);
        aboutSurface.addView(aboutColumn, ll(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f, 0, 0, 0, 0));
        aboutTitle = text(22, true, 1);
        aboutTitle.setText(tr("О приложении", "About"));
        aboutColumn.addView(aboutTitle, ll(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 0));
        aboutSub = text(15, false, 2);
        aboutColumn.addView(aboutSub, ll(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, dp(2), 0, 0));
        chevronButton = new FrameLayout(context);
        chevronIcon = icon(R.drawable.msg_arrowright);
        chevronButton.addView(chevronIcon, fl(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER, 0, 0, 0, 0));
        aboutSurface.addView(chevronButton, ll(dp(48), dp(48), 0, dp(8), 0, 0, 0));
        aboutSurface.setOnClickListener(v -> actions.openAbout());
        aboutSurface.setOnLongClickListener(v -> actions.aboutLongPress());
        ScaleStateListAnimator.apply(aboutSurface);

        applyColors();
    }

    // ---------------------------------------------------------------- элементы списка
    /** Ширина списка в пикселях, если она не равна ширине экрана (планшет, разделённый экран). */
    public void setContentWidthPx(int px) {
        contentWidthPx = px;
    }

    /** Отступ над карточкой профиля в пикселях: экран считает его по низу подложки и отступу списка. */
    public void setTopSpacePx(int px) {
        topSpacePx = px;
    }

    public void addTo(ArrayList<UItem> items) {
        final int topDp = topSpacePx > 0 ? Math.max(4, Math.round(topSpacePx / AndroidUtilities.density)) : titleHeightDp;
        items.add(UItem.asCustomShadow(titleBlock, topDp));
        items.add(UItem.asCustomShadow(profileBlock, H_CARD));

        // строка обновлений есть всегда: при новом релизе она заметнее и пишет версию
        final GitHubUpdater.Release release = GitHubUpdater.available();
        bannerHasRelease = release != null;
        if (release != null) {
            bannerTitle.setText(tr("Доступна версия ", "Version ") + release.displayVersion() + tr("", " available"));
            bannerSub.setText(tr("Нажмите, чтобы обновить", "Tap to update"));
            bannerSub.setVisibility(View.VISIBLE);
        } else {
            bannerTitle.setText(tr("Обновления", "Updates"));
            bannerSub.setVisibility(View.GONE);
        }
        applyBannerColors();
        items.add(UItem.asCustomShadow(bannerBlock, H_BANNER));

        // плитки: порядок materialless, exteraless, ayugram, «Плагины»; выключенные клиенты не показываем
        final ArrayList<Tile> visible = new ArrayList<>();
        visible.add(tileMl);
        if (BuiltInFeatures.separateExteralessSettings()) {
            visible.add(tileExtra);
        }
        if (BuiltInFeatures.separateAyuSettings()) {
            visible.add(tileAyu);
        }
        visible.add(tilePlugins);
        for (Tile tile : new Tile[]{tileMl, tileExtra, tileAyu, tilePlugins}) {
            if (tile.view.getParent() instanceof ViewGroup) {
                ((ViewGroup) tile.view.getParent()).removeView(tile.view);
            }
        }
        for (int i = 0; i < slots.length; i++) {
            slots[i].removeAllViews();
            if (i < visible.size()) {
                slots[i].addView(visible.get(i).view, fl(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER, 0, 0, 0, 0));
            }
        }
        final int rowDp = tileRowDp();
        items.add(UItem.asCustomShadow(tilesBlock, rowDp));
        if (visible.size() > 2) {
            items.add(UItem.asCustomShadow(tilesBlock2, rowDp));
        }
        items.add(UItem.asCustomShadow(aboutBlock, H_ABOUT));
    }

    /** Высота ряда в dp: плитка квадратная, поэтому равна её ширине плюс вертикальные отступы. */
    private int tileRowDp() {
        final int width = contentWidthPx > 0 ? contentWidthPx : AndroidUtilities.displaySize.x;
        final int tilePx = (width - dp(8) * 2 - dp(4) * 4) / 2;
        return Math.round((tilePx + dp(4) * 2) / AndroidUtilities.density);
    }

    private void buildRow(FrameLayout block, int firstSlot) {
        final LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        block.addView(row, fl(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.TOP, dp(8), dp(4), dp(8), dp(4)));
        for (int i = 0; i < 2; i++) {
            final FrameLayout slot = new FrameLayout(context);
            slots[firstSlot + i] = slot;
            row.addView(slot, ll(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f, dp(4), 0, dp(4), 0));
        }
    }

    public void setTexts(CharSequence name, CharSequence subtitle, String version) {
        nameView.setText(name);
        subView.setText(subtitle);
        aboutSub.setText(version);
    }

    // ---------------------------------------------------------------- цвета
    public void applyColors() {
        final boolean dark = Theme.isCurrentThemeDark();
        final int bg = colors.get(Theme.key_windowBackgroundGray);
        final int surface = colors.get(Theme.key_windowBackgroundWhite);
        final int text = colors.get(Theme.key_windowBackgroundWhiteBlackText);
        final int textVar = colors.get(Theme.key_windowBackgroundWhiteGrayText);
        final int primary = colors.get(Theme.getActiveTheme().isMonetNight()
                ? Theme.key_featuredStickers_unread : Theme.key_featuredStickers_addButton);
        final int tertiary = rotate(primary, 55f);

        titleText.setTextColor(text);

        // карточка профиля
        final int cardBg = blend(bg, primary, dark ? 0.45f : 0.22f);
        final int onCard = on(cardBg);
        final int buttonBg = dark ? blend(primary, 0xFFFFFFFF, 0.28f) : primary;
        final int onButton = on(buttonBg);
        cardSurface.setBackground(round(cardBg, 32));
        nameView.setTextColor(onCard);
        subView.setTextColor(onCard);
        // «разрезная» кнопка как на референсе: внешние углы круглые, внутренние маленькие
        accountsButton.setBackground(round(buttonBg, 22, 22, 6, 6));
        accountsText.setTextColor(onButton);
        tint(accountsIcon, onButton);
        editButton.setBackground(round(buttonBg, 6, 6, 22, 22));
        tint(editIcon, onButton);
        cameraButton.setBackground(round(buttonBg, 20));
        tint(cameraIcon, onButton);

        // строка обновлений
        applyBannerColors();

        // плитки
        final int[] bases = {primary, tertiary, rotate(primary, -55f), rotate(primary, 110f)};
        final Tile[] all = {tileMl, tileExtra, tileAyu, tilePlugins};
        for (int i = 0; i < all.length; i++) {
            final int badgeColor = blend(surface, bases[i], dark ? 0.50f : 0.28f);
            all[i].view.setBackground(round(surface, 28));
            all[i].badge.setColors(badgeColor, on(badgeColor));
            all[i].title.setTextColor(text);
            all[i].sub.setTextColor(textVar);
        }

        // «О приложении»
        final int aboutBadgeColor = blend(surface, primary, dark ? 0.35f : 0.20f);
        aboutSurface.setBackground(round(surface, 28));
        aboutBadge.setColors(aboutBadgeColor, on(aboutBadgeColor));
        aboutTitle.setTextColor(text);
        aboutSub.setTextColor(textVar);
        chevronButton.setBackground(round(blend(surface, text, 0.08f), 24));
        tint(chevronIcon, text);
    }

    /** Строка «Обновления»: обычная плашка, а при новом релизе яркая, с версией. */
    private void applyBannerColors() {
        final boolean dark = Theme.isCurrentThemeDark();
        final int bg = colors.get(Theme.key_windowBackgroundGray);
        final int surface = colors.get(Theme.key_windowBackgroundWhite);
        final int text = colors.get(Theme.key_windowBackgroundWhiteBlackText);
        final int textVar = colors.get(Theme.key_windowBackgroundWhiteGrayText);
        final int primary = colors.get(Theme.getActiveTheme().isMonetNight()
                ? Theme.key_featuredStickers_unread : Theme.key_featuredStickers_addButton);
        final int tertiary = rotate(primary, 55f);
        if (bannerHasRelease) {
            final int bannerBg = blend(bg, tertiary, dark ? 0.42f : 0.20f);
            final int badgeColor = dark ? blend(tertiary, 0xFFFFFFFF, 0.38f) : tertiary;
            bannerSurface.setBackground(round(bannerBg, 28));
            bannerTitle.setTextColor(on(bannerBg));
            bannerSub.setTextColor(on(bannerBg));
            bannerAction.setTextColor(on(bannerBg));
            bannerBadge.setColors(badgeColor, on(badgeColor));
        } else {
            final int badgeColor = blend(surface, primary, dark ? 0.35f : 0.20f);
            bannerSurface.setBackground(round(surface, 28));
            bannerTitle.setTextColor(text);
            bannerSub.setTextColor(textVar);
            bannerAction.setTextColor(dark ? blend(primary, 0xFFFFFFFF, 0.45f) : primary);
            bannerBadge.setColors(badgeColor, on(badgeColor));
        }
    }

    /** Квадратная плитка: значок-«печенька», название и подпись. */
    private final class Tile {
        final LinearLayout view;
        final Badge badge;
        final TextView title;
        final TextView sub;

        Tile(int iconRes, int lobes, float amp, String name, String subtitle, Runnable click) {
            view = new LinearLayout(context);
            view.setOrientation(LinearLayout.VERTICAL);
            view.setPadding(dp(16), dp(14), dp(16), dp(14));
            badge = new Badge(iconRes, lobes, amp);
            view.addView(badge.view, ll(dp(52), dp(52), 0, 0, 0, 0, 0));
            view.addView(new View(context), ll(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f, 0, 0, 0, 0));
            title = text(19, true, 1);
            title.setText(name);
            view.addView(title, ll(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 0));
            sub = text(14, false, 3);
            sub.setText(subtitle);
            view.addView(sub, ll(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, dp(2), 0, 0));
            view.setOnClickListener(v -> click.run());
            ScaleStateListAnimator.apply(view);
        }
    }

    private static int blend(int a, int b, float t) {
        return ColorUtils.blendARGB(a, b, t);
    }

    private static int on(int color) {
        return ColorUtils.calculateLuminance(color) > 0.5 ? 0xFF10151C : 0xFFFFFFFF;
    }

    private static int rotate(int color, float degrees) {
        final float[] hsl = new float[3];
        ColorUtils.colorToHSL(color, hsl);
        hsl[0] = (hsl[0] + degrees) % 360f;
        if (hsl[0] < 0) {
            hsl[0] += 360f;
        }
        return ColorUtils.HSLToColor(hsl);
    }

    private static GradientDrawable round(int color, float radiusDp) {
        final GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    /** Скругление по углам: слева-сверху/снизу и справа-сверху/снизу заданы отдельно (в dp). */
    private static GradientDrawable round(int color, float leftDp, float leftDp2, float rightDp, float rightDp2) {
        final GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        final float tl = dp(leftDp), bl = dp(leftDp2), tr = dp(rightDp), br = dp(rightDp2);
        d.setCornerRadii(new float[]{tl, tl, tr, tr, br, br, bl, bl});
        return d;
    }

    private static void tint(ImageView view, int color) {
        view.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
    }

    // ---------------------------------------------------------------- построение вьюх
    private static int dp(float value) {
        return AndroidUtilities.dp(value);
    }

    private static FrameLayout.LayoutParams fl(int w, int h, int gravity, int l, int t, int r, int b) {
        final FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, h, gravity);
        lp.setMargins(l, t, r, b);
        return lp;
    }

    private static LinearLayout.LayoutParams ll(int w, int h, float weight, int l, int t, int r, int b) {
        final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, h, weight);
        lp.setMargins(l, t, r, b);
        return lp;
    }

    private TextView text(float sp, boolean bold, int lines) {
        final TextView v = new TextView(context);
        v.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sp);
        v.setTypeface(bold ? AndroidUtilities.bold() : AndroidUtilities.regular());
        v.setMaxLines(lines);
        v.setEllipsize(TextUtils.TruncateAt.END);
        v.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        return v;
    }

    private ImageView icon(int res) {
        final ImageView v = new ImageView(context);
        v.setImageResource(res);
        v.setScaleType(ImageView.ScaleType.CENTER);
        return v;
    }

    /** Значок в «печеньке» (волнистой фигуре) с иконкой по центру. */
    private final class Badge {
        final FrameLayout view;
        final CookieDrawable shape;
        final ImageView icon;

        Badge(int iconRes, int lobes, float amp) {
            view = new FrameLayout(context);
            shape = new CookieDrawable(lobes, amp);
            view.setBackground(shape);
            icon = ExpressiveSettings.this.icon(iconRes);
            view.addView(icon, fl(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER, 0, 0, 0, 0));
        }

        void setColors(int background, int iconColor) {
            shape.setColor(background);
            tint(icon, iconColor);
        }
    }

    // ---------------------------------------------------------------- фигуры
    public static void cookie(Path path, float cx, float cy, float r, int lobes, float amp) {
        path.reset();
        final int steps = 240;
        for (int i = 0; i <= steps; i++) {
            final double t = 2 * Math.PI * i / steps;
            final float rr = (float) (r * (1 - amp + amp * Math.cos(lobes * t)));
            final float x = cx + (float) (rr * Math.cos(t));
            final float y = cy + (float) (rr * Math.sin(t));
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.close();
    }

    private static final class CookieDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final int lobes;
        private final float amp;

        CookieDrawable(int lobes, float amp) {
            this.lobes = lobes;
            this.amp = amp;
        }

        void setColor(int color) {
            paint.setColor(color);
            invalidateSelf();
        }

        @Override
        protected void onBoundsChange(@NonNull Rect bounds) {
            cookie(path, bounds.exactCenterX(), bounds.exactCenterY(), Math.min(bounds.width(), bounds.height()) / 2f, lobes, amp);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            canvas.drawPath(path, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** Аватар в волнистой рамке: белый контур и изображение, обрезанное по такой же фигуре. */
    private static final class CookieAvatarView extends BackupImageView {
        private final Path outer = new Path();
        private final Path inner = new Path();
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);

        CookieAvatarView(Context context) {
            super(context);
            ring.setColor(0xFFFFFFFF);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            final float r = Math.min(w, h) / 2f;
            cookie(outer, w / 2f, h / 2f, r, 9, 0.05f);
            cookie(inner, w / 2f, h / 2f, r - dp(3), 9, 0.05f);
        }

        @Override
        public void draw(Canvas canvas) {
            canvas.drawPath(outer, ring);
            canvas.save();
            canvas.clipPath(inner);
            super.draw(canvas);
            canvas.restore();
        }
    }
}
