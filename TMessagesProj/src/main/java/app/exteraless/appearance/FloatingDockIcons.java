package app.exteraless.appearance;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.PathShape;

import org.telegram.ui.LaunchActivity;

import app.exteraless.icons.IconPackManager;
import tw.nekomimi.nekogram.ui.icons.IconsResources;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Иконки Material (viewport 24x24), SVG-парсер и формы кнопки поиска. Порт build_path() плагина. */
public final class FloatingDockIcons {

    private FloatingDockIcons() {
    }

    public static final String ICON_CHATS = "M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2z";
    public static final String ICON_CONTACTS = "M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2"
            + "c0-2.66-5.33-4-8-4z";
    public static final String ICON_CALLS = "M6.62 10.79c1.44 2.83 3.76 5.14 6.59 6.59l2.2-2.2c.27-.27.67-.36 1.02-.24 1.12.37 2.33.57 3.57.57"
            + ".55 0 1 .45 1 1V20c0 .55-.45 1-1 1-9.39 0-17-7.61-17-17 0-.55.45-1 1-1h3.5c.55 0 1 .45 1 1 0 1.25.2 "
            + "2.45.57 3.57.11.35.03.74-.25 1.02l-2.2 2.2z";
    public static final String ICON_SETTINGS = "M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58c.18-.14.23-.41.12-.61l-1.92-3.32"
            + "c-.12-.22-.37-.29-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54c-.04-.24-.24-.41-.48-.41h-3.84"
            + "c-.24 0-.43.17-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96c-.22-.08-.47 0-.59.22L2.74 8.87"
            + "c-.12.21-.08.47.12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58c-.18.14-.23.41-.12.61"
            + "l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84"
            + "c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32"
            + "c.12-.22.07-.47-.12-.61l-2.01-1.58zM12 15.6c-1.98 0-3.6-1.62-3.6-3.6s1.62-3.6 3.6-3.6 3.6 1.62 "
            + "3.6 3.6-1.62 3.6-3.6 3.6z";
    public static final String ICON_PROFILE = "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 3c1.66 0 3 1.34 3 3s-1.34 3"
            + "-3 3-3-1.34-3-3 1.34-3 3-3zm0 14.2c-2.5 0-4.71-1.28-6-3.22.03-1.99 4-3.08 6-3.08 1.99 0 5.97 1.09 "
            + "6 3.08-1.29 1.94-3.5 3.22-6 3.22z";
    public static final String ICON_SAVED = "M17 3H7c-1.1 0-1.99.9-1.99 2L5 21l7-3 7 3V5c0-1.1-.9-2-2-2z";
    public static final String ICON_ARCHIVE = "M20.54 5.23l-1.39-1.68C18.88 3.21 18.47 3 18 3H6c-.47 0-.88.21-1.16.55L3.46 5.23C3.17 5.57 3 6.02 "
            + "3 6.5V19c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V6.5c0-.48-.17-.93-.46-1.27zM12 17.5L6.5 12H10v-2h4v2h3.5"
            + "L12 17.5zM5.12 5l.81-1h12l.94 1H5.12z";
    public static final String ICON_HANDLE = "M3 15h18v-2H3v2zm0 4h18v-2H3v2zm0-8h18V9H3v2zm0-6v2h18V5H3z";
    public static final String ICON_PLUGINS = "M20.5 11H19V7c0-1.1-.9-2-2-2h-4V3.5C13 2.12 11.88 1 10.5 1S8 2.12 8 3.5V5H4c-1.1 0-1.99.9-1.99 2v3.8H3.5"
            + "c1.49 0 2.7 1.21 2.7 2.7s-1.21 2.7-2.7 2.7H2V20c0 1.1.9 2 2 2h3.8v-1.5c0-1.49 1.21-2.7 2.7-2.7 1.49 0 "
            + "2.7 1.21 2.7 2.7V22H17c1.1 0 2-.9 2-2v-4h1.5c1.38 0 2.5-1.12 2.5-2.5S21.88 11 20.5 11z";
    public static final String ICON_SEARCH = "M15.5 14h-.79l-.28-.27C15.41 12.59 16 11.11 16 9.5 16 5.91 13.09 3 9.5 3S3 5.91 3 9.5 5.91 16 "
            + "9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 "
            + "5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z";
    public static final String ICON_COMPOSE = "M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04c.39-.39.39-1.02 0-1.41l-2.34-2.34c-.39-.39-1.02-.39-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z";
    public static final String ICON_STORY = "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8zm1-13h-2v4H7v2h4v4h2v-4h4v-2h-4V7z";
    /** Нет в плагине: вкладка «Лента» из форка. */
    public static final String ICON_FEED = "M4 5h16v3H4zM4 10.5h16v3H4zM4 16h10v3H4z";

    // ---------------------------------------------------------------- имена drawable стока
    // exteraGram подменяет их выбранным паком иконок на уровне Resources, поэтому, получая
    // drawable по имени, мы автоматически берём иконку из пака, а без пака — стоковую.
    private static final HashMap<String, String[]> ICON_RES = new HashMap<>();
    private static final HashMap<String, String[]> ICON_RES_ACTIVE = new HashMap<>();

    static {
        ICON_RES.put("chats", new String[]{"tabs_chats_24", "msg_discussion", "menu_chats", "msg_chats"});
        ICON_RES.put("compose", new String[]{"filled_fab_compose_32", "msg_edit"});
        ICON_RES.put("story", new String[]{"outline_fab_story_24", "msg_stories"});
        ICON_RES.put("contacts", new String[]{"tabs_contacts_24", "msg_contacts", "menu_contacts"});
        ICON_RES.put("calls", new String[]{"tabs_calls_24", "msg_calls", "menu_calls"});
        ICON_RES.put("saved", new String[]{"msg_saved", "menu_saved", "msg_fave"});
        ICON_RES.put("archive", new String[]{"msg_archive", "menu_archive"});
        ICON_RES.put("search", new String[]{"outline_header_search", "msg_search", "ic_ab_search"});
        ICON_RES.put("settings", new String[]{"tabs_settings_24", "msg_settings", "msg_settings_old", "menu_settings"});
        ICON_RES.put("profile", new String[]{"tabs_profile_24", "msg_openprofile", "menu_profile", "msg_user"});
        ICON_RES.put("plugins", new String[]{"msg_plugins", "menu_plugins", "ic_plugins", "msg_extension"});
        ICON_RES.put("feed", new String[]{"msg_channel", "menu_feed"});
        // заливные варианты для выбранной вкладки (если есть в стоке/паке)
        ICON_RES_ACTIVE.put("chats", new String[]{"tabs_chats_active_24"});
        ICON_RES_ACTIVE.put("contacts", new String[]{"tabs_contact_active_24", "tabs_contacts_active_24"});
        ICON_RES_ACTIVE.put("calls", new String[]{"tabs_calls_active_24"});
        ICON_RES_ACTIVE.put("settings", new String[]{"tabs_settings_active_24"});
        ICON_RES_ACTIVE.put("profile", new String[]{"tabs_profile_active_24"});
    }

    // ---------------------------------------------------------------- SVG path
    private static final Pattern TOK = Pattern.compile("[A-Za-z]|[-+]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?");

    private static int argc(char up) {
        switch (up) {
            case 'M':
            case 'L':
                return 2;
            case 'H':
            case 'V':
                return 1;
            case 'C':
                return 6;
            case 'S':
                return 4;
            default:
                return 0;
        }
    }

    /** Минимальный парсер SVG path (M L H V C S Z, абсолютные и относительные). */
    public static Path buildPath(String d) {
        Path path = new Path();
        ArrayList<String> toks = new ArrayList<>();
        Matcher m = TOK.matcher(d == null ? "" : d);
        while (m.find()) {
            toks.add(m.group());
        }
        int i = 0, n = toks.size();
        char cmd = 0;
        float x = 0, y = 0, sx = 0, sy = 0;
        boolean hasLast = false;
        float lcx = 0, lcy = 0;
        while (i < n) {
            String t = toks.get(i);
            if (Character.isLetter(t.charAt(0)) && t.length() == 1) {
                cmd = t.charAt(0);
                i++;
                if (cmd == 'Z' || cmd == 'z') {
                    path.close();
                    x = sx;
                    y = sy;
                    hasLast = false;
                    continue;
                }
            }
            if (cmd == 0) {
                break; // путь без начальной команды — не роняем UI
            }
            char up = Character.toUpperCase(cmd);
            boolean rel = Character.isLowerCase(cmd);
            int k = argc(up);
            if (k == 0 || i + k > n) {
                break; // неизвестная команда или обрезанные координаты
            }
            float[] a = new float[k];
            boolean bad = false;
            for (int j = 0; j < k; j++) {
                try {
                    a[j] = Float.parseFloat(toks.get(i + j));
                } catch (NumberFormatException e) {
                    bad = true;
                    break;
                }
                if (Float.isNaN(a[j]) || Float.isInfinite(a[j])) {
                    bad = true;
                    break;
                }
            }
            if (bad) {
                break;
            }
            i += k;
            switch (up) {
                case 'M': {
                    float nx = rel ? x + a[0] : a[0];
                    float ny = rel ? y + a[1] : a[1];
                    path.moveTo(nx, ny);
                    x = sx = nx;
                    y = sy = ny;
                    cmd = rel ? 'l' : 'L';
                    hasLast = false;
                    break;
                }
                case 'L': {
                    float nx = rel ? x + a[0] : a[0];
                    float ny = rel ? y + a[1] : a[1];
                    path.lineTo(nx, ny);
                    x = nx;
                    y = ny;
                    hasLast = false;
                    break;
                }
                case 'H':
                    x = rel ? x + a[0] : a[0];
                    path.lineTo(x, y);
                    hasLast = false;
                    break;
                case 'V':
                    y = rel ? y + a[0] : a[0];
                    path.lineTo(x, y);
                    hasLast = false;
                    break;
                case 'C': {
                    float c1x, c1y, c2x, c2y, nx, ny;
                    if (rel) {
                        c1x = x + a[0];
                        c1y = y + a[1];
                        c2x = x + a[2];
                        c2y = y + a[3];
                        nx = x + a[4];
                        ny = y + a[5];
                    } else {
                        c1x = a[0];
                        c1y = a[1];
                        c2x = a[2];
                        c2y = a[3];
                        nx = a[4];
                        ny = a[5];
                    }
                    path.cubicTo(c1x, c1y, c2x, c2y, nx, ny);
                    lcx = c2x;
                    lcy = c2y;
                    hasLast = true;
                    x = nx;
                    y = ny;
                    break;
                }
                case 'S': {
                    float c1x, c1y, c2x, c2y, nx, ny;
                    if (!hasLast) {
                        c1x = x;
                        c1y = y;
                    } else {
                        c1x = 2 * x - lcx;
                        c1y = 2 * y - lcy;
                    }
                    if (rel) {
                        c2x = x + a[0];
                        c2y = y + a[1];
                        nx = x + a[2];
                        ny = y + a[3];
                    } else {
                        c2x = a[0];
                        c2y = a[1];
                        nx = a[2];
                        ny = a[3];
                    }
                    path.cubicTo(c1x, c1y, c2x, c2y, nx, ny);
                    lcx = c2x;
                    lcy = c2y;
                    hasLast = true;
                    x = nx;
                    y = ny;
                    break;
                }
                default:
                    break;
            }
        }
        path.setFillType(Path.FillType.EVEN_ODD);
        return path;
    }

    /** Векторная иконка Material заданного цвета и размера (px). */
    public static Drawable makeIcon(String pathData, int color, int px) {
        ShapeDrawable d = new ShapeDrawable(new PathShape(buildPath(pathData), 24f, 24f));
        d.setIntrinsicWidth(px);
        d.setIntrinsicHeight(px);
        d.getPaint().setAntiAlias(true);
        d.getPaint().setColor(color | 0xFF000000);
        return d;
    }

    // ---------------------------------------------------------------- формы поиска
    public static final class SearchShape {
        public final String id;
        public final String ru;
        public final String en;
        /** Контур во viewport 100x100 или null для простых скруглённых форм. */
        public final String path;

        SearchShape(String id, String ru, String en, String path) {
            this.id = id;
            this.ru = ru;
            this.en = en;
            this.path = path;
        }
    }

    /** Замкнутый плавный контур в viewport 100x100, без зависимости от MaterialShapes. */
    static String petalPath(int lobes, double depth, double phase) {
        int count = lobes * 8;
        double[][] points = new double[count][2];
        for (int i = 0; i < count; i++) {
            double angle = 2.0 * Math.PI * i / count;
            double radius = 1.0 - depth + depth * Math.cos(lobes * angle + phase);
            points[i][0] = radius * Math.cos(angle);
            points[i][1] = radius * Math.sin(angle);
        }
        double[][][] segments = new double[count][4][2];
        double extent = 0;
        for (int i = 0; i < count; i++) {
            double[] point = points[i];
            double[] previous = points[(i - 1 + count) % count];
            double[] following = points[(i + 1) % count];
            double[] after = points[(i + 2) % count];
            segments[i][0] = point;
            segments[i][1] = new double[]{point[0] + (following[0] - previous[0]) / 6.0,
                    point[1] + (following[1] - previous[1]) / 6.0};
            segments[i][2] = new double[]{following[0] - (after[0] - point[0]) / 6.0,
                    following[1] - (after[1] - point[1]) / 6.0};
            segments[i][3] = following;
            for (double[] p : segments[i]) {
                extent = Math.max(extent, Math.max(Math.abs(p[0]), Math.abs(p[1])));
            }
        }
        StringBuilder sb = new StringBuilder("M").append(xy(points[0], extent));
        for (int i = 0; i < count; i++) {
            sb.append('C');
            for (int j = 1; j < 4; j++) {
                if (j > 1) {
                    sb.append(' ');
                }
                sb.append(xy(segments[i][j], extent));
            }
        }
        return sb.append('Z').toString();
    }

    private static String xy(double[] p, double extent) {
        return String.format(Locale.US, "%.4f %.4f", 50 + p[0] * 49 / extent, 50 + p[1] * 49 / extent);
    }

    // Позиции 0–4 сохраняются для совместимости настроек 3.0.x. Новые формы добавляются в конец.
    public static final SearchShape[] SEARCH_SHAPES = {
            new SearchShape("circle", "Круг", "Circle", null),
            new SearchShape("rounded_square", "Скруглённый квадрат", "Rounded square", null),
            new SearchShape("square", "Квадрат", "Square", null),
            new SearchShape("dock", "Как у панели", "Match the dock", null),
            new SearchShape("custom", "Свой радиус", "Custom corners", null),
            new SearchShape("squircle", "Сквиркл", "Squircle", "M50 1C88 1 99 12 99 50C99 88 88 99 50 99C12 99 1 88 1 50C1 12 12 1 50 1Z"),
            new SearchShape("diamond", "Мягкий ромб", "Soft diamond", "M42 5C47 1 53 1 58 5L95 42C99 47 99 53 95 58L58 95C53 99 47 99 42 95L5 58C1 53 1 47 5 42Z"),
            new SearchShape("clover", "Клевер", "Clover", petalPath(4, 0.18, Math.PI)),
            new SearchShape("cookie", "Печенье", "Cookie", petalPath(6, 0.075, 0.0)),
            new SearchShape("flower", "Цветок", "Flower", petalPath(8, 0.12, 0.0)),
            new SearchShape("sunny", "Солнце", "Sunny", petalPath(12, 0.07, 0.0)),
            new SearchShape("arch", "Арка", "Arch", "M1 50C1 21 19 1 50 1C81 1 99 21 99 50L99 86C99 94 94 99 86 99H14C6 99 1 94 1 86Z"),
            new SearchShape("heart", "Сердце", "Heart", "M50 23C23 1 1 9 1 33C1 57 27 80 44 96C48 100 52 100 56 96C73 80 99 57 99 33C99 9 77 1 50 23Z"),
            new SearchShape("pebble", "Камешек", "Pebble", "M67 1C87 1 99 15 99 38C99 65 80 94 51 98C23 99 1 85 1 61C1 33 31 1 67 1Z"),
    };

    public static String shapeLabel(int index) {
        SearchShape s = SEARCH_SHAPES[Math.max(0, Math.min(SEARCH_SHAPES.length - 1, index))];
        return FloatingDockConfig.tr(s.ru, s.en);
    }

    // ---------------------------------------------------------------- иконки пака / стока
    /**
     * Иконка из ресурсов приложения: пак exteraGram (если подменяет) или стоковая.
     * null — не нашли (или в настройках выбраны встроенные Material).
     */
    public static Drawable stockIcon(Context ctx, String key, int color, boolean selected) {
        if (FloatingDockConfig.num("icon_source") == 1) {
            return null;
        }
        try {
            LaunchActivity act = LaunchActivity.instance;
            Resources.Theme theme = ctx.getTheme();
            // у LaunchActivity Resources обёрнуты — именно они подменяют иконки паком
            Resources resW = act != null ? act.getResources() : ctx.getResources();
            String pkg = ctx.getPackageName();

            List<String> names = new ArrayList<>();
            if (selected && ICON_RES_ACTIVE.containsKey(key)) {
                names.addAll(Arrays.asList(ICON_RES_ACTIVE.get(key)));
            }
            if (ICON_RES.containsKey(key)) {
                names.addAll(Arrays.asList(ICON_RES.get(key)));
            }
            Drawable chosen = null;
            int fallback = 0;
            for (String name : names) {
                int rid = resW.getIdentifier(name, "drawable", pkg);
                if (rid == 0) {
                    continue;
                }
                if (fallback == 0) fallback = rid;
                if (!(resW instanceof IconsResources icons)) break;
                // Replacements are deliberately scaled to match the original drawable.
                chosen = IconPackManager.getInstance().getDrawable(icons, rid, 0, theme);
                if (chosen != null) break;
            }
            if (chosen == null && fallback != 0) chosen = resW.getDrawable(fallback, theme);
            if (chosen != null) {
                Drawable d = chosen.mutate();
                d.setColorFilter(new PorterDuffColorFilter(color | 0xFF000000, PorterDuff.Mode.SRC_IN));
                return d;
            }
        } catch (Throwable ignore) {
        }
        return null;
    }

    /** Иконка кнопки: из пака/стока, иначе встроенная Material. */
    public static Drawable icon(Context ctx, String key, int color, boolean selected, int px) {
        if (!FloatingDockConfig.BUTTONS.containsKey(key)) return stockIcon(ctx, key, color, selected);
        int family = FloatingDockConfig.num((selected ? "icon_active_" : "icon_normal_") + key);
        if (selected && family == 0) family = FloatingDockConfig.num("icon_normal_" + key);
        return iconSample(ctx, key, color, selected, px, family);
    }

    public static Drawable iconSample(Context ctx, String key, int color, boolean selected, int px, int family) {
        int source = FloatingDockConfig.num("icon_source");
        if (family == 0) family = source == 1 ? 2 : source == 2 ? 1 : source;
        String path = family == 1 ? FloatingDockCatalog.outline(key) : family == 3 ? FloatingDockCatalog.geometric(key) : null;
        if (path != null) return makeIcon(path, color, px);
        Drawable d = family == 0 ? stockIcon(ctx, key, color, selected) : null;
        if (d == null) {
            FloatingDockConfig.Button b = FloatingDockConfig.BUTTONS.get(key);
            d = makeIcon(b != null ? b.icon : ICON_SEARCH, color, px);
        }
        return d;
    }
}
