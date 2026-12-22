package app.exteraless.badges;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;

/**
 * Настройки бейджей materialless.
 *
 * Бейджи лежат в публичном JSON, но он подписан ключом владельца: подделать или изменить файл
 * нельзя, клиенты просто выбросят данные с неверной подписью. Читать файл может кто угодно (бейджи
 * и так видны всем в профиле), писать в него можно только с приватным ключом.
 */
public final class BadgesConfig {

    public static final String DATA_URL = "https://raw.githubusercontent.com/bodyaga1/materialless-badges/main/badges.json";

    /** Verification key for the official badge catalogue. */
    public static final String OWNER_PUBLIC_KEY = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEercGP/xx4zF2BIZuZh+GhRvWyUGrYItLkSjvxa23QhQ7NQ0+Ydy8VeeUiIcfTDL9NkeW+n50RcmHILyJGkELDQ==";

    /** Интервал проверки по умолчанию, пока в списке нет интервала владельца. */
    public static final long REFRESH_INTERVAL_MS = 6L * 60 * 60 * 1000;

    /** Границы интервала автообновления, минуты (0 = только при запуске приложения). */
    public static final int MIN_AUTO_MINUTES = 1;
    public static final int MAX_AUTO_MINUTES = 24 * 60;
    public static final int DEFAULT_AUTO_MINUTES = 15;

    private static final String PREFS = "materialless_badges";

    private static final String KEY_PRIVATE = "owner_private_key";
    private static final String KEY_PUBLIC = "owner_public_key";
    private static final String KEY_REPO = "gh_repo";
    private static final String KEY_PATH = "gh_path";
    private static final String KEY_BRANCH = "gh_branch";
    private static final String KEY_TOKEN = "gh_token";
    private static final String KEY_CACHE = "cache_json";
    private static final String KEY_FETCHED_AT = "fetched_at";
    private static final String KEY_AUTO_MINUTES = "auto_minutes";
    private static final String KEY_REMOTE_MINUTES = "remote_auto_minutes";
    private static final String KEY_ETAG = "etag";

    private static volatile Boolean officialSigningKey;

    private BadgesConfig() {
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String get(String key, String def) {
        return prefs().getString(key, def);
    }

    public static void set(String key, String value) {
        SharedPreferences.Editor e = prefs().edit();
        if (value == null || value.isEmpty()) {
            e.remove(key);
        } else {
            e.putString(key, value);
        }
        e.apply();
    }

    public static String privateKey() {
        return get(KEY_PRIVATE, "");
    }

    public static String localPublicKey() {
        return get(KEY_PUBLIC, "");
    }

    public static synchronized void setKeys(String publicKeyB64, String privateKeyB64) {
        prefs().edit().putString(KEY_PUBLIC, publicKeyB64).putString(KEY_PRIVATE, privateKeyB64).apply();
        officialSigningKey = null;
    }

    public static synchronized boolean hasOfficialSigningKey() {
        if (officialSigningKey != null) return officialSigningKey;
        if (!OWNER_PUBLIC_KEY.equals(localPublicKey().trim()) || !isOwner()) {
            officialSigningKey = false;
            return false;
        }
        try {
            String challenge = "materialless:badge-owner-device";
            officialSigningKey = BadgesCrypto.verify(OWNER_PUBLIC_KEY, challenge, BadgesCrypto.sign(privateKey(), challenge));
        } catch (Exception ignored) {
            officialSigningKey = false;
        }
        return officialSigningKey;
    }

    public static boolean isOwner() {
        return !privateKey().isEmpty();
    }

    public static boolean canPublishClientAccess() {
        return hasOfficialSigningKey() && !token().isEmpty()
                && isOfficialCatalog(repo(), branch(), path());
    }

    static boolean isOfficialCatalog(String repo, String branch, String path) {
        return DATA_URL.equals("https://raw.githubusercontent.com/" + repo.toLowerCase(java.util.Locale.ROOT)
                + "/" + branch + "/" + path);
    }

    public static String repo() {
        return get(KEY_REPO, "");
    }

    public static void setRepo(String v) {
        set(KEY_REPO, v);
    }

    public static String path() {
        return get(KEY_PATH, "badges.json");
    }

    public static void setPath(String v) {
        set(KEY_PATH, v);
    }

    public static String branch() {
        return get(KEY_BRANCH, "main");
    }

    public static void setBranch(String v) {
        set(KEY_BRANCH, v);
    }

    public static String token() {
        return get(KEY_TOKEN, "");
    }

    public static void setToken(String v) {
        set(KEY_TOKEN, v);
    }

    public static String cachedJson() {
        return get(KEY_CACHE, "");
    }

    public static void setCachedJson(String json) {
        set(KEY_CACHE, json);
    }

    /** Интервал, который владелец выбрал и который уходит в badges.json при публикации. */
    public static int autoMinutes() {
        return prefs().getInt(KEY_AUTO_MINUTES, DEFAULT_AUTO_MINUTES);
    }

    public static void setAutoMinutes(int minutes) {
        prefs().edit().putInt(KEY_AUTO_MINUTES, clampMinutes(minutes)).apply();
    }

    /** Интервал, прочитанный из последнего проверенного badges.json; -1, если его там не было. */
    public static int remoteAutoMinutes() {
        return prefs().getInt(KEY_REMOTE_MINUTES, -1);
    }

    public static void setRemoteAutoMinutes(int minutes) {
        prefs().edit().putInt(KEY_REMOTE_MINUTES, minutes < 0 ? -1 : clampMinutes(minutes)).apply();
    }

    private static int clampMinutes(int minutes) {
        return minutes <= 0 ? 0 : Math.max(MIN_AUTO_MINUTES, Math.min(MAX_AUTO_MINUTES, minutes));
    }

    /** @return период проверки в миллисекундах; 0 — проверять только при запуске. */
    public static long refreshIntervalMs() {
        int minutes = remoteAutoMinutes();
        if (minutes < 0) {
            return isOwner() ? autoMinutes() * 60_000L : REFRESH_INTERVAL_MS;
        }
        return minutes * 60_000L;
    }

    public static String etag() {
        return get(KEY_ETAG, "");
    }

    public static void setEtag(String etag) {
        set(KEY_ETAG, etag);
    }

    public static long fetchedAt() {
        return prefs().getLong(KEY_FETCHED_AT, 0);
    }

    public static void setFetchedAt(long time) {
        prefs().edit().putLong(KEY_FETCHED_AT, time).apply();
    }

    static void saveCache(String json, long time, String etag, int minutes) {
        prefs().edit().putString(KEY_CACHE, json).putLong(KEY_FETCHED_AT, time)
                .putString(KEY_ETAG, etag).putInt(KEY_REMOTE_MINUTES, minutes < 0 ? -1 : clampMinutes(minutes)).apply();
    }
}
