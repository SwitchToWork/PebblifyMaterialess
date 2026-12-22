package app.exteraless.appearance;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Build;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.ui.ActionBar.Theme;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

import tw.nekomimi.nekogram.NekoConfig;
import tw.nekomimi.nekogram.helpers.TypefaceHelper;

/** A downloaded face is private to this device. A preview never replaces the active face. */
public final class InterfaceFonts {
    public static final int DEFAULT = 0, ROBOTO = 1, CONDENSED = 2, SERIF = 3, SYSTEM = 4, CUSTOM = 5;
    public static final int LAST_CUSTOM = CUSTOM + 2;
    private static final BundledFont[] BUNDLED_FONTS = BundledFont.values();
    public static final int LAST_FAMILY = LAST_CUSTOM + BUNDLED_FONTS.length;
    public static final int MAX_BYTES = 16 * 1024 * 1024;
    private static final String FAMILY = "family", FILE = "local_face", WEIGHT = "weight_";
    public static final int REGULAR = 0, SEMIBOLD = 1, BOLD = 2;
    private static volatile int current = -1;
    private static volatile Typeface imported;
    private InterfaceFonts() {}

    // Family IDs are persisted. Append new entries to preserve existing selections.
    public enum BundledFont {
        INTER("Inter", true),
        RUBIK("Rubik", true),
        GOLOS_TEXT("Golos Text", false),
        MANROPE("Manrope", false),
        MONTSERRAT("Montserrat", true),
        NUNITO("Nunito", true),
        OPEN_SANS("Open Sans", true),
        RALEWAY("Raleway", true),
        EXO2("Exo 2", true),
        COMFORTAA("Comfortaa", false),
        JETBRAINS_MONO("JetBrains Mono", true);

        public final String label;
        private final boolean hasItalic;
        private final String assetDirectory;

        BundledFont(String label, boolean hasItalic) {
            this.label = label;
            this.hasItalic = hasItalic;
            assetDirectory = "fonts/interface/" + name().toLowerCase(Locale.ROOT).replace("_", "") + "/";
        }

        public int id() {
            return LAST_CUSTOM + 1 + ordinal();
        }

        private Typeface face(String path, int weight) {
            boolean italic = isItalic(path);
            int styleWeight = styleWeight(path, weight);
            final String asset = switch (styleWeight) {
                case BOLD -> "extrabold";
                case SEMIBOLD -> italic && hasItalic ? "semibold-italic" : "semibold";
                default -> italic && hasItalic ? "italic" : "regular";
            };
            try {
                Typeface face = Typeface.createFromAsset(ApplicationLoader.applicationContext.getAssets(),
                        assetDirectory + asset + ".ttf");
                return italic && !asset.endsWith("italic") ? Typeface.create(face, face.getStyle() | Typeface.ITALIC) : face;
            } catch (RuntimeException e) {
                FileLog.e(e);
                return null;
            }
        }
    }

    public static boolean isLocalFamily(int family) {
        return family >= CUSTOM && family <= LAST_CUSTOM;
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("materialless_fonts", Context.MODE_PRIVATE);
    }

    public static int selected() {
        return app.exteraless.features.BuiltInFeatures.redesignsEnabled() ? savedSelection() : DEFAULT;
    }

    private static int savedSelection() {
        if (current < 0 && ApplicationLoader.applicationContext != null) {
            int value = prefs().getInt(FAMILY, DEFAULT);
            current = value >= DEFAULT && value <= LAST_FAMILY ? value : DEFAULT;
        }
        return Math.max(0, current);
    }

    public static int weight(int family) {
        if (ApplicationLoader.applicationContext == null) return REGULAR;
        return Math.max(REGULAR, Math.min(BOLD, prefs().getInt(WEIGHT + family, REGULAR)));
    }

    private static boolean isItalic(String path) {
        return path.equals(AndroidUtilities.TYPEFACE_RITALIC) || path.equals(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM_ITALIC);
    }

    private static int styleWeight(String path, int weight) {
        int base = path.equals(AndroidUtilities.TYPEFACE_ROBOTO_EXTRA_BOLD) ? BOLD
                : path.equals(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM) || path.equals(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM_ITALIC) ? SEMIBOLD : REGULAR;
        return Math.min(BOLD, base + weight);
    }

    private static File directory() {
        return new File(ApplicationLoader.applicationContext.getNoBackupFilesDir(), "interface-fonts");
    }

    private static String key(int family) {
        return family == CUSTOM ? FILE : FILE + (family - CUSTOM);
    }

    private static File stored(int family) {
        if (!isLocalFamily(family)) return null;
        String name = prefs().getString(key(family), "");
        return name != null && name.matches("face-\\d+\\.font") ? new File(directory(), name) : null;
    }

    public static final class Preview {
        private final File file;
        public final Typeface face;

        private Preview(File file, Typeface face) {
            this.file = file;
            this.face = face;
        }

        public void discard() {
            for (int family = CUSTOM; family <= LAST_CUSTOM; family++) {
                if (file.equals(stored(family))) return;
            }
            file.delete();
        }
    }

    private static Typeface load(File file) throws IOException {
        if (file == null || !file.isFile() || file.length() < 12 || file.length() > MAX_BYTES) throw new IOException("Missing font");
        try (DataInputStream in = new DataInputStream(new java.io.FileInputStream(file))) {
            int signature = in.readInt();
            if (signature != 0x00010000 && signature != 0x4f54544f && signature != 0x74727565) throw new IOException("Expected TTF or OTF");
            int tables = in.readUnsignedShort();
            if (tables == 0 || 12L + 16L * tables > file.length()) throw new IOException("Incomplete font");
        }
        Typeface face = Build.VERSION.SDK_INT >= 26 ? new Typeface.Builder(file).build() : Typeface.createFromFile(file);
        if (face == null || face == Typeface.DEFAULT) throw new IOException("Invalid font");
        return face;
    }

    public static Preview prepare(InputStream input) throws IOException {
        if (input == null) throw new IOException("No font selected");
        File dir = directory();
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot store font");
        File file = File.createTempFile("face-", ".font", dir);
        boolean valid = false;
        try {
            try (FileOutputStream out = new FileOutputStream(file)) {
                byte[] buffer = new byte[32768];
                int total = 0;
                for (int n; (n = input.read(buffer)) != -1;) {
                    if (n == 0 || (total += n) > MAX_BYTES) throw new IOException("Invalid font size");
                    out.write(buffer, 0, n);
                }
            }
            Preview preview = new Preview(file, load(file));
            valid = true;
            return preview;
        } finally {
            if (!valid) file.delete();
        }
    }

    public static boolean hasSavedFont(int family) {
        File file = stored(family);
        return file != null && file.isFile();
    }

    public static Typeface local() {
        int family = selected();
        return local(isLocalFamily(family) ? family : CUSTOM);
    }

    public static synchronized Typeface local(int family) {
        if (family == selected() && imported != null) return imported;
        File file = stored(family);
        if (file == null) return null;
        try {
            Typeface face = load(file);
            if (family == selected()) imported = face;
            return face;
        } catch (IOException | RuntimeException e) {
            FileLog.e(e);
            return null;
        }
    }

    public static synchronized boolean delete(int family) {
        if (!isLocalFamily(family)) return false;
        File file = stored(family);
        if (file == null) return false;
        boolean active = savedSelection() == family;
        SharedPreferences.Editor edit = prefs().edit().remove(key(family)).remove(WEIGHT + family);
        if (active) edit.putInt(FAMILY, DEFAULT);
        if (!edit.commit()) return false;
        file.delete();
        if (active) {
            imported = null;
            current = DEFAULT;
            AndroidUtilities.clearTypefaceCache();
            Theme.refreshInterfaceFonts();
        }
        return true;
    }

    public static Typeface resolve(String path) {
        if (!app.exteraless.features.BuiltInFeatures.redesignsEnabled()) return null;
        int family = selected();
        int weight = weight(family);
        if (family == DEFAULT && weight == REGULAR) return null;
        return switch (path) {
            case AndroidUtilities.TYPEFACE_ROBOTO_REGULAR, AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM,
                 AndroidUtilities.TYPEFACE_ROBOTO_EXTRA_BOLD, AndroidUtilities.TYPEFACE_RITALIC,
                 AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM_ITALIC -> face(family, path, weight, null);
            default -> null;
        };
    }

    public static Typeface sample(int family, boolean bold) {
        return sample(family, weight(family), bold, null);
    }

    public static Typeface sample(int family, int weight, boolean bold, Preview preview) {
        String path = bold ? AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM : AndroidUtilities.TYPEFACE_ROBOTO_REGULAR;
        return face(family, path, weight, preview != null ? preview.face : null);
    }

    private static Typeface face(int family, String path, int weight, Typeface preview) {
        if (family > LAST_CUSTOM && family <= LAST_FAMILY) {
            return BUNDLED_FONTS[family - LAST_CUSTOM - 1].face(path, weight);
        }
        boolean italic = isItalic(path);
        if (family == DEFAULT && NekoConfig.typeface.Bool()) {
            Typeface base = TypefaceHelper.createTypeface(path);
            return weight == REGULAR ? base : weighted(base, styleWeight(path, weight), italic);
        }
        if (family == DEFAULT || family == ROBOTO) {
            String asset = switch (styleWeight(path, weight)) {
                case BOLD -> AndroidUtilities.TYPEFACE_ROBOTO_EXTRA_BOLD;
                case SEMIBOLD -> italic ? AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM_ITALIC : AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM;
                default -> italic ? AndroidUtilities.TYPEFACE_RITALIC : AndroidUtilities.TYPEFACE_ROBOTO_REGULAR;
            };
            Typeface base = Typeface.createFromAsset(ApplicationLoader.applicationContext.getAssets(), asset);
            return italic && !isItalic(asset) ? Typeface.create(base, base.getStyle() | Typeface.ITALIC) : base;
        }
        Typeface base = switch (family) {
            case CONDENSED -> Typeface.create("sans-serif-condensed", Typeface.NORMAL);
            case SERIF -> Typeface.SERIF;
            case SYSTEM -> Typeface.DEFAULT;
            case CUSTOM, CUSTOM + 1, LAST_CUSTOM -> preview != null ? preview : local(family);
            default -> null;
        };
        if (base == null || weight == REGULAR && path.equals(AndroidUtilities.TYPEFACE_ROBOTO_REGULAR)) return base;
        return weighted(base, styleWeight(path, weight), italic);
    }

    private static Typeface weighted(Typeface base, int weight, boolean italic) {
        if (base == null) return null;
        int value = switch (weight) {
            case BOLD -> 800;
            case SEMIBOLD -> 650;
            default -> 400;
        };
        return Build.VERSION.SDK_INT >= 28 ? Typeface.create(base, value, italic)
                : Typeface.create(base, (italic ? Typeface.ITALIC : 0) | (weight > REGULAR ? Typeface.BOLD : 0));
    }

    public static boolean apply(int family, Preview preview) {
        return apply(family, weight(family), preview);
    }

    public static synchronized boolean apply(int family, int weight, Preview preview) {
        if (family < DEFAULT || family > LAST_FAMILY || weight < REGULAR || weight > BOLD ||
                (preview != null && !isLocalFamily(family))) return false;
        if (family > LAST_CUSTOM && sample(family, weight, false, null) == null) return false;
        SharedPreferences.Editor edit = prefs().edit().putInt(FAMILY, family).putInt(WEIGHT + family, weight);
        Typeface next = null;
        if (isLocalFamily(family)) {
            File previous = stored(family);
            if (preview != null) {
                if (!preview.file.isFile() || (previous != null && previous.isFile())) return false;
                edit.putString(key(family), preview.file.getName());
                next = preview.face;
            } else {
                next = local(family);
                if (next == null) return false;
            }
        }
        if (!edit.commit()) return false;
        current = family;
        imported = next;
        AndroidUtilities.clearTypefaceCache();
        Theme.refreshInterfaceFonts();
        return true;
    }
}
