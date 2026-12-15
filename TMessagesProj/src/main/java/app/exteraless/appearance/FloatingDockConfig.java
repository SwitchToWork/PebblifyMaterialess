package app.exteraless.appearance;

import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.LocaleController;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

import tw.nekomimi.nekogram.NekoConfig;

/**
 * Настройки Floating Dock. Порт словарей DEFAULTS / NUMBER_LIMITS / BUTTONS / PRESETS
 * из плагина floating_dock 3.2.1 один в один. Значения лежат в тех же SharedPreferences,
 * что и остальные настройки панели (NekoConfig.getPreferences()), с префиксом OEFD_.
 */
public final class FloatingDockConfig {

    private FloatingDockConfig() {
    }

    private static final String PREFIX = "OEFD_";

    // ---------------------------------------------------------------- кнопки
    public static final class Button {
        public final String key;
        public final String icon;
        public final String ru;
        public final String en;
        public final boolean enabledByDefault;

        Button(String key, String icon, String ru, String en, boolean enabledByDefault) {
            this.key = key;
            this.icon = icon;
            this.ru = ru;
            this.en = en;
            this.enabledByDefault = enabledByDefault;
        }
    }

    public static final LinkedHashMap<String, Button> BUTTONS = new LinkedHashMap<>();

    static {
        put("chats", FloatingDockIcons.ICON_CHATS, "Чаты", "Chats", true);
        put("compose", FloatingDockIcons.ICON_COMPOSE, "Новое сообщение", "New message", true);
        put("story", FloatingDockIcons.ICON_STORY, "Добавить историю", "Add a story", true);
        put("contacts", FloatingDockIcons.ICON_CONTACTS, "Контакты", "Contacts", true);
        put("calls", FloatingDockIcons.ICON_CALLS, "Звонки", "Calls", false);
        put("saved", FloatingDockIcons.ICON_SAVED, "Избранное", "Saved", false);
        put("archive", FloatingDockIcons.ICON_ARCHIVE, "Архив", "Archive", false);
        put("search", FloatingDockIcons.ICON_SEARCH, "Поиск", "Search", false);
        put("settings", FloatingDockIcons.ICON_SETTINGS, "Настройки", "Settings", true);
        put("profile", FloatingDockIcons.ICON_PROFILE, "Профиль", "Profile", true);
        put("plugins", FloatingDockIcons.ICON_PLUGINS, "Плагины", "Plugins", false);
        // Добавлено относительно плагина: в форке есть вкладка «Лента» (INDEX_FEED).
        put("feed", FloatingDockIcons.ICON_FEED, "Лента", "Feed", false);
    }

    private static void put(String key, String icon, String ru, String en, boolean def) {
        BUTTONS.put(key, new Button(key, icon, ru, en, def));
    }

    /** Кнопки, которые никогда не разворачиваются с подписью (просто иконка-действие). */
    public static final List<String> NO_LABEL_KEYS = Collections.unmodifiableList(
            Arrays.asList("saved", "compose", "story", "search", "plugins", "archive"));

    public static final List<String> DEFAULT_ORDER = Collections.unmodifiableList(Arrays.asList(
            "chats", "compose", "story", "contacts", "calls", "saved", "archive", "search",
            "settings", "profile", "plugins", "feed"));

    public static final List<String> DEFAULT_KEYS = Collections.unmodifiableList(
            Arrays.asList("chats", "contacts", "settings", "profile"));

    public static final class Preset {
        public final String ru;
        public final String en;
        public final List<String> keys;

        Preset(String ru, String en, String... keys) {
            this.ru = ru;
            this.en = en;
            this.keys = Collections.unmodifiableList(Arrays.asList(keys));
        }
    }

    public static final Preset[] PRESETS = {
            new Preset("Всё под рукой", "Within reach", "chats", "compose", "story", "settings", "profile"),
            new Preset("Классика", "Classic", "chats", "contacts", "settings", "profile"),
            new Preset("Минимум", "Minimal", "chats", "settings", "profile"),
            new Preset("Избранное", "Saved", "chats", "saved", "settings", "profile"),
            new Preset("Общение", "Social", "chats", "contacts", "calls", "settings", "profile"),
            new Preset("Быстрый доступ", "Quick", "chats", "search", "saved", "archive", "profile"),
            new Preset("Максимум", "Full", "chats", "compose", "story", "contacts", "calls", "saved",
                    "archive", "search", "settings", "profile"),
    };

    // ---------------------------------------------------------------- значения по умолчанию
    public static final int DEF_W = 334, DEF_H = 66, DEF_BOTTOM = 10, DEF_ELEV = 6;

    private static final LinkedHashMap<String, Object> DEFAULTS = new LinkedHashMap<>();
    private static final HashMap<String, int[]> LIMITS = new HashMap<>();
    public static final List<String> COLOR_KEYS = Collections.unmodifiableList(Arrays.asList(
            "bar_color", "accent_color", "indicator_color", "inactive_color", "border_color",
            "search_background", "search_icon_color"));

    static {
        DEFAULTS.put("width_dp", DEF_W);
        DEFAULTS.put("height_dp", DEF_H);
        DEFAULTS.put("bottom_offset", DEF_BOTTOM);
        DEFAULTS.put("elevation", DEF_ELEV);
        DEFAULTS.put("bar_color", "");
        DEFAULTS.put("accent_color", "");
        DEFAULTS.put("tint", 0);
        DEFAULTS.put("show_labels", true);
        DEFAULTS.put("order", "chats,contacts,settings,profile");
        DEFAULTS.put("icon_size", 24);
        DEFAULTS.put("label_size", 12);
        DEFAULTS.put("bar_radius", 0);
        DEFAULTS.put("indicator_radius", 0);
        DEFAULTS.put("bar_opacity", 100);
        DEFAULTS.put("border_width", 0);
        DEFAULTS.put("border_color", "");
        DEFAULTS.put("indicator_color", "");
        DEFAULTS.put("inactive_color", "");
        DEFAULTS.put("auto_contrast", true);
        DEFAULTS.put("icon_source", 0);
        DEFAULTS.put("show_badges", true);
        DEFAULTS.put("animations", true);
        DEFAULTS.put("animation_ms", 320);
        DEFAULTS.put("animation_curve", 0);
        DEFAULTS.put("haptic", false);
        DEFAULTS.put("long_press", 0);
        DEFAULTS.put("style_preset", 0);
        DEFAULTS.put("search_placement", 1);
        DEFAULTS.put("search_size", 52);
        DEFAULTS.put("search_gap", 10);
        DEFAULTS.put("search_shape", 0);
        DEFAULTS.put("search_radius", 16);
        DEFAULTS.put("search_color_mode", 0);
        DEFAULTS.put("search_background", "");
        DEFAULTS.put("search_icon_color", "");
        DEFAULTS.put("search_chats_only", false);
        for (Button b : BUTTONS.values()) {
            DEFAULTS.put("btn_" + b.key, b.enabledByDefault);
            DEFAULTS.put("label_" + b.key, "");
        }

        LIMITS.put("width_dp", new int[]{0, 2000});
        LIMITS.put("height_dp", new int[]{0, 160});
        LIMITS.put("bottom_offset", new int[]{0, 120});
        LIMITS.put("elevation", new int[]{0, 32});
        LIMITS.put("icon_size", new int[]{18, 32});
        LIMITS.put("label_size", new int[]{10, 16});
        LIMITS.put("bar_radius", new int[]{0, 48});
        LIMITS.put("indicator_radius", new int[]{0, 40});
        LIMITS.put("bar_opacity", new int[]{50, 100});
        LIMITS.put("border_width", new int[]{0, 3});
        LIMITS.put("tint", new int[]{0, 60});
        LIMITS.put("animation_ms", new int[]{0, 800});
        LIMITS.put("icon_source", new int[]{0, 1});
        LIMITS.put("animation_curve", new int[]{0, 2});
        LIMITS.put("long_press", new int[]{0, 3});
        LIMITS.put("style_preset", new int[]{0, 4});
        LIMITS.put("search_placement", new int[]{0, 2});
        LIMITS.put("search_size", new int[]{44, 64});
        LIMITS.put("search_gap", new int[]{4, 24});
        LIMITS.put("search_shape", new int[]{0, FloatingDockIcons.SEARCH_SHAPES.length - 1});
        LIMITS.put("search_radius", new int[]{0, 40});
        LIMITS.put("search_color_mode", new int[]{0, 2});
    }

    /** Готовые стили внешнего вида: индекс 1..4 в style_preset. */
    public static final class AppearancePreset {
        public final String ru;
        public final String en;
        public final Map<String, Object> values;

        AppearancePreset(String ru, String en, Object... kv) {
            this.ru = ru;
            this.en = en;
            LinkedHashMap<String, Object> m = new LinkedHashMap<>();
            for (int i = 0; i < kv.length; i += 2) {
                m.put((String) kv[i], kv[i + 1]);
            }
            this.values = m;
        }
    }

    public static final AppearancePreset[] APPEARANCE_PRESETS = {
            new AppearancePreset("Классика", "Classic"),
            new AppearancePreset("Компактный", "Compact", "width_dp", 300, "height_dp", 56, "icon_size", 22,
                    "label_size", 11, "bottom_offset", 8, "elevation", 3),
            new AppearancePreset("Воздушный", "Airy", "width_dp", 0, "height_dp", 72, "bar_radius", 24,
                    "indicator_radius", 20, "label_size", 13, "elevation", 8),
            new AppearancePreset("Минимализм", "Minimal", "width_dp", 280, "height_dp", 56, "show_labels", false,
                    "animation_ms", 220, "elevation", 2),
    };

    // ---------------------------------------------------------------- язык
    public static boolean isRu() {
        try {
            return "ru".equals(LocaleController.getInstance().currentLocale.getLanguage());
        } catch (Throwable ignore) {
            return "ru".equals(Locale.getDefault().getLanguage());
        }
    }

    public static String tr(String ru, String en) {
        return isRu() ? ru : en;
    }

    // ---------------------------------------------------------------- хранилище
    private static final CopyOnWriteArrayList<Runnable> LISTENERS = new CopyOnWriteArrayList<>();

    public static void addChangeListener(Runnable r) {
        if (r != null && !LISTENERS.contains(r)) {
            LISTENERS.add(r);
        }
    }

    public static void removeChangeListener(Runnable r) {
        LISTENERS.remove(r);
    }

    private static void notifyChanged() {
        for (Runnable r : LISTENERS) {
            try {
                r.run();
            } catch (Throwable ignore) {
            }
        }
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext == null ? null : NekoConfig.getPreferences();
    }

    public static Object defaultValue(String key) {
        return DEFAULTS.get(key);
    }

    public static boolean has(String key) {
        return DEFAULTS.containsKey(key);
    }

    public static boolean bool(String key) {
        boolean def = (Boolean) DEFAULTS.get(key);
        SharedPreferences p = prefs();
        if (p == null) {
            return def;
        }
        try {
            return p.getBoolean(PREFIX + key, def);
        } catch (ClassCastException e) {
            return def;
        }
    }

    public static String str(String key) {
        String def = (String) DEFAULTS.get(key);
        SharedPreferences p = prefs();
        if (p == null) {
            return def;
        }
        try {
            String v = p.getString(PREFIX + key, def);
            return v == null ? def : v;
        } catch (ClassCastException e) {
            return def;
        }
    }

    /** Число, всегда зажатое в допустимые пределы (как number() в плагине). */
    public static int num(String key) {
        int[] lim = LIMITS.get(key);
        int def = (Integer) DEFAULTS.get(key);
        SharedPreferences p = prefs();
        int v = def;
        if (p != null) {
            try {
                v = p.getInt(PREFIX + key, def);
            } catch (ClassCastException e) {
                try {
                    v = (int) Float.parseFloat(p.getString(PREFIX + key, String.valueOf(def)).trim().replace(',', '.'));
                } catch (Throwable ignore) {
                    v = def;
                }
            }
        }
        return lim == null ? v : Math.max(lim[0], Math.min(lim[1], v));
    }

    public static int[] limits(String key) {
        return LIMITS.get(key);
    }

    public static void set(String key, Object value) {
        setInternal(key, value, true);
    }

    private static void setInternal(String key, Object value, boolean notify) {
        Object def = DEFAULTS.get(key);
        SharedPreferences p = prefs();
        if (def == null || p == null) {
            return;
        }
        SharedPreferences.Editor e = p.edit();
        if (def instanceof Boolean) {
            e.putBoolean(PREFIX + key, toBool(value, (Boolean) def));
        } else if (def instanceof Integer) {
            int[] lim = LIMITS.get(key);
            int v = toInt(value, (Integer) def);
            if (lim != null) {
                v = Math.max(lim[0], Math.min(lim[1], v));
            }
            e.putInt(PREFIX + key, v);
        } else {
            String s = value == null ? "" : String.valueOf(value);
            e.putString(PREFIX + key, key.startsWith("label_") ? limitLabel(s) : (s.length() > 256 ? s.substring(0, 256) : s));
        }
        e.apply();
        if (notify) {
            notifyChanged();
        }
    }

    private static String limitLabel(String s) {
        String t = s.trim().replaceAll("\\s+", " ");
        if (t.length() <= 32) return t;
        return t.substring(0, Character.isHighSurrogate(t.charAt(31)) ? 31 : 32);
    }

    public static int toInt(Object value, int def) {
        try {
            String text = String.valueOf(value).trim().replace(',', '.');
            if (text.isEmpty()) {
                return def;
            }
            return (int) Double.parseDouble(text);
        } catch (Throwable e) {
            return def;
        }
    }

    public static boolean toBool(Object value, boolean def) {
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value == null) {
            return def;
        }
        String t = String.valueOf(value).trim().toLowerCase(Locale.ROOT);
        switch (t) {
            case "1": case "true": case "yes": case "on": case "да": case "вкл":
                return true;
            case "0": case "false": case "no": case "off": case "нет": case "выкл":
                return false;
            default:
                return def;
        }
    }

    /** Подпись кнопки: своя, иначе стандартная на языке интерфейса. */
    public static String label(String key) {
        String custom = limitLabel(str("label_" + key));
        if (!custom.isEmpty()) {
            return custom;
        }
        Button b = BUTTONS.get(key);
        return b == null ? key : (isRu() ? b.ru : b.en);
    }

    // ---------------------------------------------------------------- порядок кнопок
    public static List<String> normalizeKeys(List<String> keys) {
        ArrayList<String> result = new ArrayList<>();
        if (keys != null) {
            for (String k : keys) {
                if (BUTTONS.containsKey(k) && !result.contains(k)) {
                    result.add(k);
                }
            }
        }
        if (result.isEmpty()) {
            return new ArrayList<>(DEFAULT_KEYS);
        }
        for (String k : DEFAULT_KEYS) {
            if (result.size() >= 2) {
                break;
            }
            if (!result.contains(k)) {
                result.add(k);
            }
        }
        return result;
    }

    public static List<String> splitKeys(String raw) {
        ArrayList<String> out = new ArrayList<>();
        for (String t : raw.toLowerCase(Locale.ROOT).split("[,\\s]+")) {
            if (!t.isEmpty()) {
                out.add(t);
            }
        }
        return out;
    }

    public static List<String> enabledKeys() {
        ArrayList<String> order = new ArrayList<>();
        for (String t : splitKeys(str("order"))) {
            if (BUTTONS.containsKey(t) && !order.contains(t)) {
                order.add(t);
            }
        }
        for (String k : DEFAULT_ORDER) {
            if (!order.contains(k)) {
                order.add(k);
            }
        }
        ArrayList<String> keys = new ArrayList<>();
        for (String k : order) {
            if (bool("btn_" + k)) {
                keys.add(k);
            }
        }
        if (num("search_placement") != 0) {
            keys.remove("search");
        } else if (!keys.contains("search")) {
            keys.add("search");
        }
        return normalizeKeys(keys);
    }

    /** Сохраняет выбранные кнопки и их порядок. */
    public static List<String> saveButtons(List<String> keys) {
        List<String> norm = normalizeKeys(keys);
        SharedPreferences preferences = prefs();
        if (preferences != null) {
            SharedPreferences.Editor editor = preferences.edit();
            for (String k : DEFAULT_ORDER) {
                editor.putBoolean(PREFIX + "btn_" + k, norm.contains(k));
            }
            // A preset explicitly containing search puts it in the dock. Otherwise
            // preserve a hidden or separate button and move an inline one outside.
            int placement = num("search_placement");
            editor.putInt(PREFIX + "search_placement", norm.contains("search") ? 0 : placement == 0 ? 1 : placement);
            editor.putString(PREFIX + "order", join(norm)).apply();
        }
        notifyChanged();
        return norm;
    }

    public static String join(List<String> keys) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < keys.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(keys.get(i));
        }
        return sb.toString();
    }

    /** Убирает выключенные кнопки из поля порядка и дописывает включённые. */
    public static void syncOrder() {
        String raw = str("order").trim();
        String fresh = join(enabledKeys());
        if (!fresh.equals(raw)) {
            setInternal("order", fresh, false);
        }
    }

    private static int forceToken;

    /** Принудительно пересобрать панель («Пересоздать панель»). */
    public static void requestRebuild() {
        forceToken++;
        notifyChanged();
    }

    /** Подпись всех настроек: меняется — панель надо пересобрать. */
    public static String signature() {
        StringBuilder sb = new StringBuilder().append(forceToken).append('#');
        for (Map.Entry<String, Object> e : DEFAULTS.entrySet()) {
            String k = e.getKey();
            Object def = e.getValue();
            sb.append(def instanceof Boolean ? String.valueOf(bool(k))
                    : def instanceof Integer ? String.valueOf(num(k)) : str(k).trim()).append('|');
        }
        return sb.toString();
    }

    // ---------------------------------------------------------------- цвета
    private static final Pattern HEX = Pattern.compile("[0-9a-f]{6}|[0-9a-f]{8}");

    /** HEX (#RGB / #RRGGBB / #AARRGGBB, альфа отбрасывается) -> 0xFFRRGGBB или null. */
    public static Integer parseHex(String s) {
        String t = s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
        if (t.startsWith("0x")) {
            t = t.substring(2);
        }
        if (t.startsWith("#")) {
            t = t.substring(1);
        }
        if (t.length() == 3) {
            StringBuilder sb = new StringBuilder();
            for (char c : t.toCharArray()) {
                sb.append(c).append(c);
            }
            t = sb.toString();
        }
        if (!HEX.matcher(t).matches()) {
            return null;
        }
        if (t.length() == 8) {
            t = t.substring(2);
        }
        try {
            return 0xFF000000 | Integer.parseInt(t, 16);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- импорт / экспорт
    public static String exportJson() {
        try {
            JSONObject values = new JSONObject();
            for (Map.Entry<String, Object> e : DEFAULTS.entrySet()) {
                String k = e.getKey();
                Object def = e.getValue();
                if (k.equals("order")) {
                    values.put(k, join(enabledKeys()));
                } else if (def instanceof Boolean) {
                    values.put(k, bool(k));
                } else if (def instanceof Integer) {
                    values.put(k, num(k));
                } else {
                    values.put(k, str(k));
                }
            }
            JSONObject root = new JSONObject();
            root.put("plugin", "floating_dock");
            root.put("schema", 1);
            root.put("settings", values);
            return root.toString(2);
        } catch (JSONException e) {
            return "{}";
        }
    }

    /** Разбирает и проверяет конфигурацию; бросает IllegalArgumentException при ошибке. */
    public static Map<String, Object> parseJson(String text) {
        if (text == null || text.length() > 16000) {
            throw new IllegalArgumentException("configuration is too large");
        }
        try {
            JSONObject root = new JSONObject(text);
            if (!"floating_dock".equals(root.optString("plugin")) || root.optInt("schema", -1) != 1) {
                throw new IllegalArgumentException("not a Floating Dock configuration (schema 1)");
            }
            JSONObject settings = root.optJSONObject("settings");
            if (settings == null) {
                throw new IllegalArgumentException("settings must be an object");
            }
            LinkedHashMap<String, Object> raw = new LinkedHashMap<>();
            java.util.Iterator<String> it = settings.keys();
            while (it.hasNext()) {
                String k = it.next();
                raw.put(k, settings.get(k));
            }
            return clean(raw);
        } catch (JSONException e) {
            throw new IllegalArgumentException(e.getMessage());
        }
    }

    public static Map<String, Object> clean(Map<String, Object> values) {
        LinkedHashMap<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> e : values.entrySet()) {
            String key = e.getKey();
            Object value = e.getValue();
            Object def = DEFAULTS.get(key);
            if (def == null) {
                continue;
            }
            if (def instanceof Boolean) {
                String t = String.valueOf(value).trim().toLowerCase(Locale.ROOT);
                if (!Arrays.asList("true", "false", "1", "0", "yes", "no", "on", "off", "да", "нет", "вкл", "выкл").contains(t)) {
                    throw new IllegalArgumentException("invalid switch: " + key);
                }
                result.put(key, toBool(value, (Boolean) def));
            } else if (LIMITS.containsKey(key)) {
                double numeric;
                try {
                    numeric = Double.parseDouble(String.valueOf(value).trim().replace(',', '.'));
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("invalid number: " + key);
                }
                if (Double.isNaN(numeric) || Double.isInfinite(numeric)) {
                    throw new IllegalArgumentException("invalid number: " + key);
                }
                int[] lim = LIMITS.get(key);
                result.put(key, Math.max(lim[0], Math.min(lim[1], (int) numeric)));
            } else if (COLOR_KEYS.contains(key)) {
                if (!(value instanceof String) || (!((String) value).trim().isEmpty() && parseHex((String) value) == null)) {
                    throw new IllegalArgumentException("invalid HEX: " + key);
                }
                result.put(key, ((String) value).trim());
            } else if (value instanceof String) {
                String s = (String) value;
                result.put(key, key.startsWith("label_") ? limitLabel(s) : (s.length() > 256 ? s.substring(0, 256) : s));
            } else {
                throw new IllegalArgumentException("invalid text: " + key);
            }
        }
        if (result.isEmpty()) {
            throw new IllegalArgumentException("no supported settings");
        }
        if (result.containsKey("order")) {
            List<String> keys = normalizeKeys(splitKeys((String) result.get("order")));
            ArrayList<String> filtered = new ArrayList<>();
            for (String k : keys) {
                Object flag = result.get("btn_" + k);
                if (flag == null || (Boolean) flag) {
                    filtered.add(k);
                }
            }
            keys = normalizeKeys(filtered);
            result.put("order", join(keys));
            for (String k : DEFAULT_ORDER) {
                result.put("btn_" + k, keys.contains(k));
            }
        }
        return result;
    }

    public static void apply(Map<String, Object> values) {
        for (Map.Entry<String, Object> e : values.entrySet()) {
            setInternal(e.getKey(), e.getValue(), false);
        }
        notifyChanged();
    }

    public static void resetAll() {
        apply(new LinkedHashMap<>(DEFAULTS));
    }

    /** Применяет готовый стиль (1..N): сбрасывает внешний вид, не трогая кнопки, поиск, жесты. */
    public static void applyAppearancePreset(int index) {
        if (index < 1 || index > APPEARANCE_PRESETS.length) {
            return;
        }
        List<String> excluded = Arrays.asList("order", "haptic", "long_press", "show_badges");
        LinkedHashMap<String, Object> settings = new LinkedHashMap<>();
        for (Map.Entry<String, Object> e : DEFAULTS.entrySet()) {
            String k = e.getKey();
            if (k.startsWith("btn_") || k.startsWith("label_") || k.startsWith("search_") || excluded.contains(k)) {
                continue;
            }
            settings.put(k, e.getValue());
        }
        settings.putAll(APPEARANCE_PRESETS[index - 1].values);
        settings.put("style_preset", index);
        apply(settings);
    }

    // ---------------------------------------------------------------- режим
    /** Док включён, если включён режим в «Оформлении» и панель не скрыта. */
    public static boolean isEnabled() {
        return MainTabsUiHelper.isFloatingDock();
    }

    /** Высота капсулы в dp (0 в настройке — как у штатного бара). */
    public static int heightDp(int stockHeightDp) {
        int h = num("height_dp");
        return h < 40 ? stockHeightDp : h;
    }
}
