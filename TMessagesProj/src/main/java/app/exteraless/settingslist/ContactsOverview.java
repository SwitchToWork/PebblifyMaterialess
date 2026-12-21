package app.exteraless.settingslist;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;

import java.util.Map;
import java.util.function.Consumer;

public final class ContactsOverview extends LinearLayout {
    private final Theme.ResourcesProvider resourcesProvider;
    private final Runnable addContact;
    private final Runnable inviteFriends;
    private final Runnable openCalls;
    private final Consumer<String> openLetter;
    private HorizontalScrollView index;
    private Map<String, Integer> boundSections;
    private boolean boundByName;
    private int boundBackground, boundAccent;

    public ContactsOverview(Context context, Theme.ResourcesProvider resourcesProvider,
                            Runnable addContact, Runnable inviteFriends, Runnable openCalls, Consumer<String> openLetter) {
        super(context);
        this.resourcesProvider = resourcesProvider;
        this.addContact = addContact;
        this.inviteFriends = inviteFriends;
        this.openCalls = openCalls;
        this.openLetter = openLetter;
        setOrientation(VERTICAL);
        setLayoutDirection(LocaleController.isRTL ? LAYOUT_DIRECTION_RTL : LAYOUT_DIRECTION_LTR);
        setPadding(dp(12), dp(10), dp(12), dp(8));
    }

    public void bind(boolean sortedByName, Map<String, Integer> sections) {
        int background = Theme.getColor(Theme.key_windowBackgroundGray, resourcesProvider);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider);
        if (boundByName == sortedByName && boundBackground == background && boundAccent == accent && sections.equals(boundSections)) return;
        boundByName = sortedByName;
        boundBackground = background;
        boundAccent = accent;
        boundSections = sections;
        int previousScroll = index == null ? 0 : index.getScrollX();
        boolean restoreScroll = index != null;
        index = null;
        removeAllViews();
        Context context = getContext();
        ExpressiveStyle colors = new ExpressiveStyle(resourcesProvider);
        LinearLayout actions = new LinearLayout(context);
        actions.setGravity(Gravity.TOP);
        addView(actions, LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        addAction(actions, colors, R.drawable.msg_contact_add, R.string.NewContactAlertButton, 0, true, addContact);
        addAction(actions, colors, R.drawable.settings_invite, R.string.InviteFriends, 55, false, inviteFriends);
        addAction(actions, colors, R.drawable.msg_calls, R.string.RecentCalls, -45, false, openCalls);

        TextView heading = ExpressiveStyle.label(context,
                getString(sortedByName ? R.string.SortedByName : R.string.SortedByLastSeen), 15, colors.text, true);
        heading.setPadding(dp(6), 0, dp(6), 0);
        addView(heading, ExpressiveStyle.row(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, 0, 14));
        if (sections.isEmpty()) return;

        HorizontalScrollView strip = new HorizontalScrollView(context);
        index = strip;
        strip.setHorizontalScrollBarEnabled(false);
        LinearLayout letters = new LinearLayout(context);
        strip.addView(letters, new HorizontalScrollView.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        addView(strip, ExpressiveStyle.row(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, 0, 8));
        int hue = 0;
        for (Map.Entry<String, Integer> section : sections.entrySet()) {
            String letter = section.getKey();
            int fill = ExpressiveStyle.mix(colors.surface, colors.pastel(hue), colors.dark ? .23f : .52f);
            hue = (hue + 29) % 360;
            int ink = ExpressiveStyle.ink(fill);
            LinearLayout chip = new LinearLayout(context);
            chip.setOrientation(VERTICAL);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(10), dp(5), dp(10), dp(5));
            chip.setMinimumWidth(dp(46));
            chip.setMinimumHeight(dp(54));
            chip.setBackground(ExpressiveStyle.button(fill, 17, 0));
            addLabel(chip, letter, 17, ink, true);
            addLabel(chip, LocaleController.formatNumber(section.getValue(), ' '), 11, ink, false);
            chip.setOnClickListener(v -> openLetter.accept(letter));
            LayoutParams params = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            params.setMarginEnd(dp(6));
            letters.addView(chip, params);
        }
        if (restoreScroll) strip.post(() -> strip.scrollTo(previousScroll, 0));
    }

    public boolean isOverScrollableIndex(MotionEvent event) {
        if (index == null || (!index.canScrollHorizontally(-1) && !index.canScrollHorizontally(1))) return false;
        Rect bounds = new Rect();
        if (!index.getLocalVisibleRect(bounds)) return false;
        int[] location = new int[2];
        index.getLocationOnScreen(location);
        return bounds.contains((int) event.getRawX() - location[0], (int) event.getRawY() - location[1]);
    }

    private void addAction(LinearLayout row, ExpressiveStyle colors, int icon, int title,
                           float hue, boolean primary, Runnable click) {
        Context context = getContext();
        int badge = colors.pastel(hue);
        int fill = primary ? colors.hero : colors.surface;
        LinearLayout tile = new LinearLayout(context);
        tile.setOrientation(VERTICAL);
        tile.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        tile.setPadding(dp(6), dp(10), dp(6), dp(10));
        tile.setMinimumHeight(dp(94));
        tile.setBackground(ExpressiveStyle.button(fill, 23, 0));
        tile.addView(ExpressiveStyle.badge(context, icon, badge, 8, 9), dp(36), dp(36));
        TextView label = addLabel(tile, getString(title), 13, colors.text, true);
        label.setPadding(0, dp(7), 0, 0);
        tile.setContentDescription(getString(title));
        label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        tile.setOnClickListener(v -> click.run());
        LayoutParams params = new LayoutParams(0, LayoutParams.MATCH_PARENT, 1);
        if (row.getChildCount() != 0) params.setMarginStart(dp(6));
        row.addView(tile, params);
    }

    private TextView addLabel(LinearLayout parent, CharSequence text, int size, int color, boolean bold) {
        TextView label = ExpressiveStyle.label(getContext(), text, size, color, bold);
        label.setGravity(Gravity.CENTER);
        parent.addView(label, LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        return label;
    }
}
