package app.materialless.inlinetest;

import android.animation.TimeInterpolator;
import android.view.View;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.Consumer;

class ChatsConfig {
    static class Setting {
        boolean value = true;
        boolean Bool() { return value; }
        int Int() { return 0; }
        String String() { return "auto"; }
    }
    static Setting inlineMathResult = new Setting(), inlineMathCurrency = new Setting(), inlineMathCalcmula = new Setting(),
        inlineMathMeasureSystem = new Setting(), inlineMathTargetCurrency = new Setting(), inlineMathCalculator = new Setting(),
        inlineMathUnits = new Setting(), inlineMathGrouping = new Setting(), inlineMathDegrees = new Setting(), inlineMathTimeZones = new Setting();
    static void ensureLoaded() {}
}
class UserConfig {
    static int selectedAccount;
    static UserConfig[] users = { new UserConfig(1001), new UserConfig(2002) };
    static UserConfig getInstance(int account) { return users[account]; }
    static boolean isValidAccount(int account) { return account >= 0 && account < users.length && users[account].id != 0; }
    long id;
    UserConfig(long id) { this.id = id; }
    long getClientUserId() { return id; }
}
class TLObject {}
class TLRPC {
    static class User extends TLObject { String username = "calcmulabot"; boolean bot = true; }
    static class TL_contacts_resolveUsername extends TLObject { String username; }
    static class TL_contacts_resolvedPeer extends TLObject {
        List<User> users = List.of(new User()); List<Object> chats = List.of();
    }
    static class TL_messages_getInlineBotResults extends TLObject { Object bot, peer; String query, offset; }
    static class TL_inputPeerSelf {}
    static class BotInlineResult { String title; }
    static class messages_BotResults extends TLObject {
        List<BotInlineResult> results = new ArrayList<>(); int cache_time = 60;
        messages_BotResults(String title) { BotInlineResult r = new BotInlineResult(); r.title = title; results.add(r); }
    }
}
class MessagesController {
    static boolean resolve;
    static MessagesController getInstance(int account) { return new MessagesController(account); }
    float starsUsdSellRate1000;
    MessagesController(int account) { starsUsdSellRate1000 = 1000 * (1 + account); }
    TLObject getUserOrChat(String name) { return resolve ? null : new TLRPC.User(); }
    TLRPC.User getInputUser(TLRPC.User u) { return u; }
    void putUsers(List<TLRPC.User> users, boolean cached) {}
    void putChats(List<Object> chats, boolean cached) {}
}
class ConnectionsManager {
    interface Callback { void run(TLObject response, Object error); }
    static final List<Callback> pending = new ArrayList<>();
    static final List<String> requests = new ArrayList<>();
    final int account;
    ConnectionsManager(int account) { this.account = account; }
    static ConnectionsManager getInstance(int account) { return new ConnectionsManager(account); }
    int sendRequest(TLObject req, Callback callback) {
        requests.add(account + ":" + (req instanceof TLRPC.TL_messages_getInlineBotResults q ? q.query : "resolve"));
        pending.add(callback);
        return requests.size();
    }
    static void finish(String title) {
        pending.remove(0).run(title == null ? null : new TLRPC.messages_BotResults(title), title == null ? new Object() : null);
    }
}
class ExchangeRates {
    static class State { BigDecimal getUsdRate(String code) { return code.equals("USD") ? BigDecimal.ONE : BigDecimal.valueOf(2); } }
    static State value;
    static boolean isSupportedCurrency(String code) { return Set.of("USD", "EUR").contains(code); }
    static State getCached() { return value; }
    static String resolveTargetCurrency(String selection, int account) { return account == 0 ? "USD" : "EUR"; }
    static List<Consumer<State>> waiting = new ArrayList<>();
    static void fetch(Consumer<State> callback) { waiting.add(callback); }
    static void complete() {
        value = new State();
        var callbacks = new ArrayList<>(waiting);
        waiting.clear();
        for (var cb : callbacks) cb.accept(value);
    }
}
class PillCurrencies { static String AUTO = "auto"; }
class AndroidUtilities {
    static List<Runnable> deferred = new ArrayList<>();
    static void runOnUIThread(Runnable r) { deferred.add(r); }
    static void runOnUIThread(Runnable r,long delay) {}
    static void cancelRunOnUIThread(Runnable r) { deferred.remove(r); }
    static void drain() { while (!deferred.isEmpty()) deferred.remove(0).run(); }
    static boolean isAccessibilityScreenReaderEnabled() { return false; }
    static void makeAccessibilityAnnouncement(String value) {}
    static float lerp(float a, float b, float t) { return a + t * (b - a); }
    static float cascade(float t, int index, int count, float wave) { return t; }
}
class AnimatedFloat {
    AnimatedFloat(View v, int delay, int duration, TimeInterpolator easing) {}
    float set(float value, boolean... force) { return value; }
}
class CubicBezierInterpolator { static TimeInterpolator EASE_BOTH = t -> t, EASE_OUT_BACK = t -> t, EASE_OUT_QUINT = t -> t; }
class ColorUtils { static int blendARGB(int a, int b, float t) {return a;} }
class MathUtils { static float clamp(float n,float min,float max){return Math.max(min,Math.min(n,max));} }
class MaterialMotion { static boolean motion; static boolean enabled() { return motion; } }
class FileLog { static void e(Throwable t) { throw new AssertionError(t); } }
class AnimatedEmojiSpan {}
class QuoteSpan {}
class TextStyleSpan { boolean isSpoiler(){ return true; } }
class LocaleController {
    static LocaleController getInstance(){ return new LocaleController(); }
    Locale getCurrentLocale(){ return Locale.US; }
    Locale getSystemDefaultLocale(){ return Locale.US; }
    static String formatString(int id, String s){ return s; }
}
class R { static class string { static int OEChatsInlineMathAnnouncement; } }
