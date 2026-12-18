package tw.nekomimi.nekogram.helpers;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Build;
import android.util.SparseIntArray;

import androidx.core.graphics.ColorUtils;
import androidx.viewpager.widget.ViewPager;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BottomPagesView;

import java.util.Arrays;

import xyz.nextalone.nagram.NaConfig;

/**
 * Новый дизайн входа. Цвета всегда берутся из Monet (Material 3 роли через MonetHelper),
 * независимо от активной темы; светлая/тёмная версия выбирается по текущей теме.
 * На Android < 12 системных палитр нет, поэтому остаются цвета активной темы.
 *
 * Пока открыт LoginActivity (setActive(true)), Theme.getColor() подменяет ключи экрана входа
 * на Monet-роли (см. overrideColor и хук в Theme.getColor), так что перекрашиваются все
 * 20 экранов входа, поля, клавиатура и диалоги без правки каждого места.
 */
public class LoginTheme {

    public static boolean isEnabled() {
        try {
            return NaConfig.INSTANCE.getNewLoginDesign().Bool();
        } catch (Throwable e) {
            return true;
        }
    }

    // ---- роли ----
    private static final int SURFACE = 0, ON_SURFACE = 1, ON_SURFACE_VARIANT = 2, PRIMARY = 3, ON_PRIMARY = 4,
            CONTAINER_HIGH = 5, OUTLINE_VARIANT = 6, ERROR = 7, PRIMARY_PRESSED = 8, SELECTOR = 9,
            LINK_SELECT = 10, CONTAINER = 11, ROLE_COUNT = 12;

    private static final String[] ROLE_NAMES = {
            "surface", "on_surface", "on_surface_variant", "primary", "on_primary",
            "surface_container_high", "outline_variant", "error"
    };

    private static final int[] cache = new int[ROLE_COUNT];
    private static final boolean[] cached = new boolean[ROLE_COUNT];
    private static boolean cacheDark;
    private static volatile boolean active;
    private static SparseIntArray keyRole;

    private static boolean monetAvailable() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;
    }

    public static boolean isActive() {
        return active;
    }

    public static void setActive(boolean value) {
        active = value && monetAvailable();
        invalidate();
    }

    /** Сбросить кэш цветов (смена темы / системной палитры). */
    public static synchronized void invalidate() {
        Arrays.fill(cached, false);
    }

    private static synchronized int compute(int role) {
        boolean dark = Theme.isCurrentThemeDark();
        if (dark != cacheDark) {
            Arrays.fill(cached, false);
            cacheDark = dark;
        }
        if (cached[role]) {
            return cache[role];
        }
        int c;
        switch (role) {
            case PRIMARY_PRESSED:
                c = ColorUtils.blendARGB(compute(PRIMARY), compute(ON_PRIMARY), 0.16f);
                break;
            case SELECTOR:
                c = ColorUtils.setAlphaComponent(compute(ON_SURFACE), 0x1f);
                break;
            case LINK_SELECT:
                c = ColorUtils.setAlphaComponent(compute(PRIMARY), 0x33);
                break;
            case CONTAINER:
                c = monet("surface_container", dark);
                break;
            default:
                c = monet(ROLE_NAMES[role], dark);
        }
        cache[role] = c;
        cached[role] = true;
        return c;
    }

    private static int monet(String name, boolean dark) {
        Integer c = MonetHelper.getColorOrNull(name + (dark ? "_dark" : "_light"));
        return c != null ? c : 0;
    }

    private static void initKeys() {
        SparseIntArray m = new SparseIntArray();
        m.put(Theme.key_windowBackgroundWhite, SURFACE);
        m.put(Theme.key_dialogBackground, CONTAINER_HIGH);
        m.put(Theme.key_windowBackgroundGray, SURFACE);
        m.put(Theme.key_actionBarDefault, SURFACE);
        m.put(Theme.key_actionBarDefaultTitle, ON_SURFACE);
        m.put(Theme.key_actionBarDefaultIcon, ON_SURFACE);
        m.put(Theme.key_dialogButton, PRIMARY);
        m.put(Theme.key_windowBackgroundWhiteBlackText, ON_SURFACE);
        m.put(Theme.key_dialogTextBlack, ON_SURFACE);
        m.put(Theme.key_windowBackgroundWhiteGrayText, ON_SURFACE_VARIANT);
        m.put(Theme.key_windowBackgroundWhiteGrayText6, ON_SURFACE_VARIANT);
        m.put(Theme.key_windowBackgroundWhiteHintText, ON_SURFACE_VARIANT);
        m.put(Theme.key_dialogTextGray2, ON_SURFACE_VARIANT);
        m.put(Theme.key_windowBackgroundWhiteValueText, PRIMARY);
        m.put(Theme.key_windowBackgroundWhiteBlueText4, PRIMARY);
        m.put(Theme.key_windowBackgroundWhiteBlueText2, PRIMARY);
        m.put(Theme.key_windowBackgroundWhiteLinkText, PRIMARY);
        m.put(Theme.key_windowBackgroundWhiteInputFieldActivated, PRIMARY);
        m.put(Theme.key_chats_actionBackground, PRIMARY);
        m.put(Theme.key_featuredStickers_addButton, PRIMARY);
        m.put(Theme.key_changephoneinfo_image2, PRIMARY);
        m.put(Theme.key_checkbox, PRIMARY);
        m.put(Theme.key_checkboxSquareBackground, PRIMARY);
        m.put(Theme.key_chats_actionIcon, ON_PRIMARY);
        m.put(Theme.key_featuredStickers_buttonText, ON_PRIMARY);
        m.put(Theme.key_checkboxSquareCheck, ON_PRIMARY);
        m.put(Theme.key_chats_actionPressedBackground, PRIMARY_PRESSED);
        m.put(Theme.key_featuredStickers_addButtonPressed, PRIMARY_PRESSED);
        m.put(Theme.key_windowBackgroundWhiteInputField, OUTLINE_VARIANT);
        m.put(Theme.key_checkboxSquareUnchecked, OUTLINE_VARIANT);
        m.put(Theme.key_listSelector, SELECTOR);
        m.put(Theme.key_chat_linkSelectBackground, LINK_SELECT);
        m.put(Theme.key_text_RedRegular, ERROR);
        m.put(Theme.key_text_RedBold, ERROR);
        keyRole = m;
    }

    /**
     * Вызывается из Theme.getColor, пока открыт экран входа.
     * @return цвет Monet для ключа либо 0, если ключ не переопределяется.
     */
    public static int overrideColor(int key) {
        if (!active) {
            return 0;
        }
        if (keyRole == null) {
            initKeys();
        }
        int role = keyRole.get(key, -1);
        return role < 0 ? 0 : compute(role);
    }

    // ---- публичные цвета (для кода, который красит напрямую) ----
    private static int get(int role, int fallbackKey) {
        if (monetAvailable()) {
            int c = compute(role);
            if (c != 0) {
                return c;
            }
        }
        return Theme.getColor(fallbackKey);
    }

    public static int background() { return get(SURFACE, Theme.key_windowBackgroundWhite); }
    public static int onSurface() { return get(ON_SURFACE, Theme.key_windowBackgroundWhiteBlackText); }
    public static int onSurfaceVariant() { return get(ON_SURFACE_VARIANT, Theme.key_windowBackgroundWhiteGrayText6); }
    public static int containerHigh() { return get(CONTAINER_HIGH, Theme.key_dialogBackground); }
    public static int outlineVariant() { return get(OUTLINE_VARIANT, Theme.key_windowBackgroundWhiteInputField); }
    public static int primary() { return get(PRIMARY, Theme.key_featuredStickers_addButton); }
    public static int onPrimary() { return get(ON_PRIMARY, Theme.key_featuredStickers_buttonText); }
    public static int pressedOverlay(int base) { return ColorUtils.setAlphaComponent(base, 0x2e); }

    /** Точки пейджера: активная — «таблетка» основного цвета, остальные — круги. */
    public static class PagesView extends BottomPagesView {
        private final int count;
        private float pos;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        public PagesView(Context context, ViewPager pager, int count) {
            super(context, pager, count);
            this.count = count;
        }

        @Override
        public void setPageOffset(int position, float offset) {
            pos = position + offset;
            super.setPageOffset(position, offset);
            invalidate();
        }

        @Override
        public void setCurrentPage(int page) {
            if (Math.abs(pos - page) > 1f) {
                pos = page;
            }
            super.setCurrentPage(page);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float d = AndroidUtilities.dp(9);
            float gap = AndroidUtilities.dp(8);
            float pill = AndroidUtilities.dp(30);
            float total = (count - 1) * gap;
            float[] w = new float[count];
            for (int i = 0; i < count; i++) {
                float f = Math.max(0f, 1f - Math.abs(pos - i));
                w[i] = d + (pill - d) * f;
                total += w[i];
            }
            int inactive = outlineVariant();
            int activeColor = primary();
            float x = (getMeasuredWidth() - total) / 2f;
            float cy = getMeasuredHeight() / 2f;
            for (int i = 0; i < count; i++) {
                float f = Math.max(0f, 1f - Math.abs(pos - i));
                paint.setColor(ColorUtils.blendARGB(inactive, activeColor, f));
                rect.set(x, cy - d / 2f, x + w[i], cy + d / 2f);
                canvas.drawRoundRect(rect, d / 2f, d / 2f, paint);
                x += w[i] + gap;
            }
        }
    }
}
