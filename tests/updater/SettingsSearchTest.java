import java.util.*;

public class SettingsSearchTest {
    static class TextUtils { static boolean isEmpty(String value) { return value == null || value.isEmpty(); } }
    static final Map<String, String> values = new HashMap<>();
    static final Map<String, String> SEARCH_TITLE_ALIASES = new HashMap<>();
    static class LocaleController {
        static int getStringResId(String key) { return values.containsKey(key) ? 1 : 0; }
    }
    static String getString(String key) { return values.getOrDefault(key, "LOC_ERR:" + key); }
    static class BaseNekoSettingsActivity {
        String custom;
        String getSearchRowTitle(String key) { return custom; }
        String getSearchPrefix() { return "OEAppearance"; }
    }

    // PRODUCTION_TITLES

    static void expect(String actual, String expected) {
        if (!Objects.equals(actual, expected)) throw new AssertionError("Expected " + expected + ", got " + actual);
    }
    public static void main(String[] args) {
        BaseNekoSettingsActivity screen = new BaseNekoSettingsActivity();
        values.put("OEAppearanceFloatingDock", "Floating Dock");
        expect(rowTitle(screen, "floatingDock"), "Floating Dock");
        SEARCH_TITLE_ALIASES.put("OEAppearance:md3Styles", "OEAppearanceMaterialDesign3");
        values.put("OEAppearanceMaterialDesign3", "Material Design 3");
        expect(rowTitle(screen, "md3Styles"), "Material Design 3");
        values.put("DirectTitle", "Direct localized value");
        expect(rowTitle(screen, "DirectTitle"), "Direct localized value");
        expect(rowTitle(screen, "missing"), null);
        screen.custom = "Custom row title";
        expect(rowTitle(screen, "missing"), "Custom row title");
        System.out.println("Settings search titles: all checks passed");
    }
}
