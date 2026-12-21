package app.exteraless.gifts;

import android.content.Context;
import android.view.View;

import org.json.JSONObject;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;
import org.telegram.ui.Gifts.GiftSheet;

import static org.telegram.messenger.AndroidUtilities.dp;

public final class VisualGiftProfileCard extends GiftSheet.GiftCell {
    private final int account;
    private JSONObject gift;
    private Runnable cancelArtwork;

    private VisualGiftProfileCard(Context context, int account, Theme.ResourcesProvider colors) {
        super(context, account, colors);
        this.account = account;
    }

    private void bind(JSONObject gift) {
        cancelArtwork();
        this.gift = gift;
        setDecorationArtwork(null, MateriallessGifts.icon(gift.optString("icon", "🎁"), dp(40)), "materialless");
        setContentDescription(gift.optString("title") + " · materialless");
        if (isAttachedToWindow()) loadArtwork();
    }

    private void loadArtwork() {
        if (gift == null) return;
        JSONObject current = gift;
        cancelArtwork = MateriallessGifts.loadArtwork(account, current, artwork -> {
            if (gift == current && artwork != null && isAttachedToWindow()) {
                setDecorationArtwork(artwork, null, "materialless");
            }
        });
    }

    private void cancelArtwork() {
        if (cancelArtwork != null) {
            cancelArtwork.run();
            cancelArtwork = null;
        }
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        loadArtwork();
    }

    @Override protected void onDetachedFromWindow() {
        cancelArtwork();
        super.onDetachedFromWindow();
    }

    public static final class Factory extends UItem.UItemFactory<VisualGiftProfileCard> {
        static { setup(new Factory()); }

        @Override public VisualGiftProfileCard createView(Context context, RecyclerListView listView, int account,
                                                         int classGuid, Theme.ResourcesProvider colors) {
            return new VisualGiftProfileCard(context, account, colors);
        }

        @Override public void bindView(View view, UItem item, boolean divider, UniversalAdapter adapter, UniversalRecyclerView listView) {
            ((VisualGiftProfileCard) view).bind((JSONObject) item.object);
        }

        public static UItem item(JSONObject gift) {
            UItem item = UItem.ofFactory(Factory.class).setSpanCount(1);
            item.object = gift;
            return item;
        }
    }
}
