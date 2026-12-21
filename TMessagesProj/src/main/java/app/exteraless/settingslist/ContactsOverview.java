package app.exteraless.settingslist;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;


public final class ContactsOverview extends LinearLayout {
    private final Theme.ResourcesProvider resourcesProvider;
    private final Runnable addContact;
    private final Runnable inviteFriends;
    private final Runnable openCalls;
    private boolean bound;
    private int boundBackground, boundAccent;

    public ContactsOverview(Context context, Theme.ResourcesProvider resourcesProvider,
                            Runnable addContact, Runnable inviteFriends, Runnable openCalls) {
        super(context);
        this.resourcesProvider = resourcesProvider;
        this.addContact = addContact;
        this.inviteFriends = inviteFriends;
        this.openCalls = openCalls;
        setOrientation(VERTICAL);
        setLayoutDirection(LocaleController.isRTL ? LAYOUT_DIRECTION_RTL : LAYOUT_DIRECTION_LTR);
        setPadding(dp(12), dp(10), dp(12), dp(8));
    }

    public void bind() {
        int background = Theme.getColor(Theme.key_windowBackgroundGray, resourcesProvider);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider);
        if (bound && boundBackground == background && boundAccent == accent) return;
        bound = true;
        boundBackground = background;
        boundAccent = accent;
        removeAllViews();
        LinearLayout actions = new LinearLayout(getContext());
        actions.setGravity(Gravity.TOP);
        addView(actions, LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        ExpressiveStyle colors = new ExpressiveStyle(resourcesProvider);
        addAction(actions, colors, R.drawable.msg_contact_add, R.string.NewContactAlertButton, 0, true, addContact);
        addAction(actions, colors, R.drawable.settings_invite, R.string.InviteFriends, 55, false, inviteFriends);
        addAction(actions, colors, R.drawable.msg_calls, R.string.RecentCalls, -45, false, openCalls);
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
