package app.exteraless.gifts;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.util.LruCache;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.function.Consumer;

import app.exteraless.premium.SharedLocalPremium;

public final class MateriallessGifts {
    private static final long CACHE_MS = 60_000;
    private static final LruCache<Long, Entry> profiles = new LruCache<>(128);
    private static final LruCache<String, TLRPC.Document> models = new LruCache<>(32);
    private static final HashMap<String, ArrayList<Consumer<TLRPC.Document>>> pending = new HashMap<>();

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

    public static TLRPC.Document cachedModel(String slug) {
        return slug.isEmpty() ? null : models.get(slug);
    }

    public static void loadModel(int account, String slug, Consumer<TLRPC.Document> callback) {
        if (!slug.matches("[A-Za-z0-9-]{2,96}")) {
            callback.accept(null);
            return;
        }
        TLRPC.Document cached = cachedModel(slug);
        if (cached != null) {
            callback.accept(cached);
            return;
        }
        ArrayList<Consumer<TLRPC.Document>> waiting = pending.get(slug);
        if (waiting != null) {
            waiting.add(callback);
            return;
        }
        waiting = new ArrayList<>();
        waiting.add(callback);
        pending.put(slug, waiting);
        TL_stars.getUniqueStarGift request = new TL_stars.getUniqueStarGift();
        request.slug = slug;
        ConnectionsManager.getInstance(account).sendRequest(request, (result, error) -> AndroidUtilities.runOnUIThread(() -> {
            TLRPC.Document document = result instanceof TL_stars.TL_payments_uniqueStarGift gift && gift.gift != null
                    ? gift.gift.getDocument() : null;
            if (document != null) models.put(slug, document);
            for (Consumer<TLRPC.Document> listener : pending.remove(slug)) listener.accept(document);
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
