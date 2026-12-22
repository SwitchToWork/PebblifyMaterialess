import java.util.ArrayList;
import java.util.List;

public class SavedDockTransitionTest {
    static class View {
        static final int VISIBLE = 0, GONE = 8;
        int visibility = VISIBLE;
        void setVisibility(int value) { visibility = value; }
        void setTranslationY(float value) {}
        void setAlpha(float value) {}
    }

    static class Pager {
        float getPositionAnimated() { return 0f; }
    }

    static class MainTabsUiHelper {
        static boolean isFloatingDock() { return true; }
    }

    static class FloatingDockConfig {
        static List<String> enabledKeys() { return List.of("chats", "saved", "settings"); }
    }

    static class NaConfig {
        static final NaConfig INSTANCE = new NaConfig();
        boolean hidden;
        NaConfig getHideBottomNavigationBar() { return this; }
        boolean Bool() { return hidden; }
    }

    static class MathUtils {
        static float clamp(float value, float min, float max) { return Math.max(min, Math.min(max, value)); }
    }

    static class AndroidUtilities {
        static float getNavigationBarThirdButtonsFactor(int from, float to, int height) { return 1f; }
    }

    static class Animator {
        float getFloatValue() { return 1f; }
    }

    final Pager viewPager = new Pager();
    final View fadeView = new View();
    final Animator animatorTabsVisible = new Animator();
    int navigationBarHeight;
    boolean tabletLayout;
    int getPositionProfile() { return 3; }
    int dp(int value) { return value; }

    // PRODUCTION_DOCK

    public static void main(String[] args) {
        SavedDockTransitionTest screen = new SavedDockTransitionTest();
        if (!screen.dockPagerKeys().equals(List.of("chats", "settings"))) {
            throw new AssertionError("Saved Messages must open above the pager");
        }
        screen.checkUi_fadeView();
        if (screen.fadeView.visibility != View.VISIBLE) {
            throw new AssertionError("The bottom fade must stay with the underlying page");
        }
        NaConfig.INSTANCE.hidden = true;
        screen.checkUi_fadeView();
        if (screen.fadeView.visibility != View.GONE) {
            throw new AssertionError("The dock must respect its visibility preference");
        }
    }
}
