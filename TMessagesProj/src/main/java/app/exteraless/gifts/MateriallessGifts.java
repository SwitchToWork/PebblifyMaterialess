package app.exteraless.gifts;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.SystemClock;
import android.util.LruCache;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.Stars.StarsController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.function.Consumer;

import app.exteraless.premium.SharedLocalPremium;

public final class MateriallessGifts {
    private static final long CACHE_MS = 60_000;
    private static final LruCache<Long, Entry> profiles = new LruCache<>(128);
    private static final LruCache<String, TL_stars.TL_starGiftUnique> originals = new LruCache<>(32);
    private static final HashMap<String, ArrayList<Consumer<TL_stars.TL_starGiftUnique>>> pending = new HashMap<>();

    private MateriallessGifts() {}

    private static final class Entry {
        final JSONObject badge;
        final long until = SystemClock.elapsedRealtime() + CACHE_MS;
        Entry(JSONObject badge) { this.badge = badge; }
    }

    public static void loadBadge(int account, long userId, Runnable onUpdated) {
        Entry before = profiles.get(userId);
        if (before != null && before.until > SystemClock.elapsedRealtime()) return;
        SharedLocalPremium.requestGifts(account, "/v1/gifts/users/" + userId + "?badge=1", null, false, (result, error) -> {
            if (result == null) {
                if (before == null) profiles.put(userId, new Entry(null));
                return;
            }
            profiles.put(userId, new Entry(result.optJSONObject("badge")));
            onUpdated.run();
        });
    }

    public static JSONObject badge(long userId) {
        Entry entry = profiles.get(userId);
        return entry == null ? null : entry.badge;
    }

    public static void updateBadge(long userId, JSONObject badge) {
        profiles.put(userId, new Entry(badge));
    }

    static void invalidate(long userId) {
        profiles.remove(userId);
    }

    public static String sourceSlug(JSONObject gift) {
        return gift == null || gift.isNull("source_slug") ? "" : gift.optString("source_slug");
    }

    private static TLRPC.Document cachedModel(String slug) {
        TL_stars.TL_starGiftUnique gift = originals.get(slug);
        return gift == null ? null : gift.getDocument();
    }

    public static boolean hasArtwork(JSONObject gift) {
        return !sourceSlug(gift).isEmpty() || baseArtworkId(gift) != 0;
    }

    public static String artworkKey(JSONObject gift) {
        long base = baseArtworkId(gift);
        return base == 0 ? sourceSlug(gift) : "base:" + base;
    }

    private static long baseArtworkId(JSONObject gift) {
        if (gift == null || gift.isNull("telegram_gift_id")) return 0;
        try {
            return Long.parseLong(gift.optString("telegram_gift_id"));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    public static TLRPC.Document cachedArtwork(int account, JSONObject gift) {
        long base = baseArtworkId(gift);
        if (base == 0) return cachedModel(sourceSlug(gift));
        TL_stars.StarGift artwork = StarsController.getInstance(account).getStarGift(base);
        return artwork == null ? null : artwork.getDocument();
    }

    static Runnable loadArtwork(int account, JSONObject decoration, Consumer<TL_stars.StarGift> callback) {
        long base = baseArtworkId(decoration);
        if (base != 0) {
            Runnable cancel = StarsController.getInstance(account).getStarGift(base, callback::accept);
            AndroidUtilities.runOnUIThread(cancel, 15_000);
            return () -> {
                AndroidUtilities.cancelRunOnUIThread(cancel);
                cancel.run();
            };
        }
        loadOriginal(account, sourceSlug(decoration), callback::accept);
        return () -> {};
    }

    public static Runnable loadArtworkDocument(int account, JSONObject decoration, Consumer<TLRPC.Document> callback) {
        return loadArtwork(account, decoration, gift -> callback.accept(gift == null ? null : gift.getDocument()));
    }

    static String parseSource(String source) {
        String text = source.trim();
        if (text.matches("[A-Za-z0-9-]{2,96}")) return text;
        Uri uri = Uri.parse(text.contains("://") ? text : "https://" + text);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || !("t.me".equalsIgnoreCase(uri.getHost()) ||
                "telegram.me".equalsIgnoreCase(uri.getHost()))) return "";
        var path = uri.getPathSegments();
        return path.size() == 2 && "nft".equals(path.get(0)) && path.get(1).matches("[A-Za-z0-9-]{2,96}")
                ? path.get(1) : "";
    }

    // The cached object is used only for its public appearance; ownership and actions use live Telegram data.
    static void loadOriginal(int account, String slug, Consumer<TL_stars.TL_starGiftUnique> callback) {
        if (!slug.matches("[A-Za-z0-9-]{2,96}")) {
            callback.accept(null);
            return;
        }
        TL_stars.TL_starGiftUnique cached = originals.get(slug);
        if (cached != null) {
            callback.accept(cached);
            return;
        }
        String requestKey = account + ":" + slug;
        ArrayList<Consumer<TL_stars.TL_starGiftUnique>> waiting = pending.get(requestKey);
        if (waiting != null) {
            waiting.add(callback);
            return;
        }
        waiting = new ArrayList<>();
        waiting.add(callback);
        pending.put(requestKey, waiting);
        TL_stars.getUniqueStarGift request = new TL_stars.getUniqueStarGift();
        request.slug = slug;
        ConnectionsManager.getInstance(account).sendRequest(request, (result, error) -> AndroidUtilities.runOnUIThread(() -> {
            TL_stars.TL_starGiftUnique original = result instanceof TL_stars.TL_payments_uniqueStarGift response &&
                    response.gift instanceof TL_stars.TL_starGiftUnique gift && gift.getDocument() != null ? gift : null;
            if (original != null) originals.put(slug, original);
            for (Consumer<TL_stars.TL_starGiftUnique> listener : pending.remove(requestKey)) listener.accept(original);
        }));
    }

    public static Drawable icon(CharSequence text, int size) {
        return new Drawable() {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
            @Override public int getIntrinsicWidth() { return size; }
            @Override public int getIntrinsicHeight() { return size; }
            @Override public void draw(Canvas canvas) {
                paint.setTextSize(getBounds().height() * .82f);
                paint.setTextAlign(Paint.Align.CENTER);
                Paint.FontMetrics metrics = paint.getFontMetrics();
                canvas.drawText(text.toString(), getBounds().exactCenterX(),
                        getBounds().exactCenterY() - (metrics.ascent + metrics.descent) / 2f, paint);
            }
            @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); invalidateSelf(); }
            @Override public void setColorFilter(ColorFilter filter) {}
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };
    }
}
