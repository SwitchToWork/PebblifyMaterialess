package app.exteraless.gifts;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Gifts.GiftSheet;

import app.exteraless.premium.SharedLocalPremium;
import app.exteraless.settingslist.ExpressiveStyle;

import static org.telegram.messenger.AndroidUtilities.dp;

public final class VisualGiftHistory {
    private static final long REFRESH_MS = 15_000;

    private final ChatActivity chat;
    private final int account;
    private final long peer;
    private final long user;
    private final Runnable tick;
    private JSONArray events;
    private boolean running;
    private boolean loading;

    public VisualGiftHistory(ChatActivity chat, long user, long peer, Runnable changed) {
        this.chat = chat;
        this.account = chat.getCurrentAccount();
        this.peer = peer;
        this.user = user;
        tick = new Runnable() {
            @Override public void run() {
                if (!running || !SharedLocalPremium.hasGiftSession(account)) return;
                if (!loading) {
                    loading = true;
                    SharedLocalPremium.requestGifts(account, "/v1/gifts/chat/" + peer, null, true, (result, error) -> {
                        loading = false;
                        if (!running || chat.getUserConfig().getClientUserId() != user) return;
                        JSONArray received = result == null ? null : result.optJSONArray("gifts");
                        if (received == null && "unauthorized".equals(error)) {
                            events = null;
                            changed.run();
                        } else if (received != null && latestId(received) != latestId(events)) {
                            events = received;
                            changed.run();
                        }
                    });
                }
                AndroidUtilities.runOnUIThread(this, REFRESH_MS);
            }
        };
    }

    public void start() {
        running = true;
        AndroidUtilities.cancelRunOnUIThread(tick);
        tick.run();
    }

    public void stop() {
        running = false;
        AndroidUtilities.cancelRunOnUIThread(tick);
    }

    public boolean hasEvents() {
        return latestId(events) > 0;
    }

    private static long latestId(JSONArray list) {
        JSONObject latest = list == null ? null : list.optJSONObject(0);
        return latest == null ? 0 : latest.optLong("delivery_id");
    }

    public Row newRow(Context context, Theme.ResourcesProvider colors) {
        return new Row(context, colors);
    }

    public final class Row extends LinearLayout {
        private final Theme.ResourcesProvider colors;
        private Runnable cancelArtwork;
        private long boundId;

        Row(Context context, Theme.ResourcesProvider colors) {
            super(context);
            this.colors = colors;
            setOrientation(VERTICAL);
            setPadding(dp(16), dp(6), dp(16), dp(6));
        }

        public void bind() {
            cancelArtwork();
            removeAllViews();
            boundId = latestId(events);
            if (boundId == 0) return;
            JSONObject latest = events.optJSONObject(0);
            cancelArtwork = addCard(this, colors, latest, () -> openHistory(colors));
            if (isAttachedToWindow()) playNewGift();
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (cancelArtwork == null) bind();
            playNewGift();
        }

        @Override protected void onDetachedFromWindow() {
            cancelArtwork();
            super.onDetachedFromWindow();
        }

        private void cancelArtwork() {
            if (cancelArtwork != null) {
                cancelArtwork.run();
                cancelArtwork = null;
            }
        }

        private void playNewGift() {
            if (!running || boundId == 0 || !isShown()) return;
            SharedPreferences prefs = MessagesController.getMainSettings(account);
            String key = "materialless_gift_seen_" + user + "_" + peer;
            if (prefs.getLong(key, 0) >= boundId) return;
            prefs.edit().putLong(key, boundId).apply();
            setAlpha(0f);
            setScaleX(.88f);
            setScaleY(.88f);
            animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(320).start();
            chat.startFireworks();
        }
    }

    private Runnable addCard(LinearLayout parent, Theme.ResourcesProvider colors, JSONObject gift, Runnable open) {
        Context context = parent.getContext();
        boolean own = gift.optLong("sender_id") == user;
        int gravity = own ? Gravity.RIGHT : Gravity.LEFT;
        GiftSheet.GiftCell card = new GiftSheet.GiftCell(context, account, colors);
        CharSequence title = gift.optString("title");
        card.setDecorationArtwork(null, MateriallessGifts.icon(gift.optString("icon", "🎁"), dp(46)), title);
        parent.addView(card, LayoutHelper.createLinear(154, 138, gravity));
        ExpressiveStyle style = new ExpressiveStyle(colors);
        String time = LocaleController.formatDateAudio(gift.optLong("sent_at"), true);
        String direction = own ? VisualGiftSheet.tr("Вы подарили", "Gift sent") : VisualGiftSheet.tr("Вам подарили", "Gift received");
        TextView caption = ExpressiveStyle.label(context, direction + " · materialless · " + time, 12, style.text, true);
        caption.setPadding(dp(10), 0, dp(10), 0);
        caption.setGravity(Gravity.CENTER);
        caption.setBackground(ExpressiveStyle.shape(style.surface, 12, 12));
        parent.addView(caption, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 24, gravity, 0, 3, 0, 4));
        if (open != null) {
            card.setOnClickListener(v -> open.run());
            caption.setOnClickListener(v -> open.run());
        }
        return MateriallessGifts.loadArtwork(account, gift, artwork -> {
            if (artwork != null) card.setDecorationArtwork(artwork, null, title);
        });
    }

    private void openHistory(Theme.ResourcesProvider colors) {
        Context context = chat.getContext();
        if (context == null || !hasEvents()) return;
        ArrayList<Runnable> cancellers = new ArrayList<>();
        BottomSheet sheet = new BottomSheet(context, false, colors) {
            @Override public void dismiss() {
                for (Runnable cancel : cancellers) cancel.run();
                super.dismiss();
            }
        };
        LinearLayout items = new LinearLayout(context);
        items.setOrientation(LinearLayout.VERTICAL);
        items.setPadding(dp(16), dp(8), dp(16), dp(16));
        for (int i = events.length() - 1; i >= 0; i--) {
            JSONObject gift = events.optJSONObject(i);
            if (gift != null) cancellers.add(addCard(items, colors, gift, null));
        }
        ScrollView scroll = new ScrollView(context);
        scroll.addView(items);
        sheet.setTitle(VisualGiftSheet.tr("Подарки в чате", "Gifts in this chat"));
        sheet.setCustomView(scroll);
        chat.showDialog(sheet);
    }

}
