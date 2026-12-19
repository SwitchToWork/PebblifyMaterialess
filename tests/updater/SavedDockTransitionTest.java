import java.util.Arrays;
import java.util.List;

public class SavedDockTransitionTest {
    static class View {
        static final int VISIBLE = 0, GONE = 8;
        int visibility = VISIBLE;
        float translationX, translationY, alpha;
        int getVisibility() { return visibility; }
        void setVisibility(int value) { visibility = value; }
        float getTranslationX() { return translationX; }
        void setTranslationX(float value) { translationX = value; }
        void setTranslationY(float value) { translationY = value; }
        void setAlpha(float value) { alpha = value; }
    }

    static class Pager {
        final View[] pages = {new View(), null};
        int current, next;
        float position;
        View[] getViewPages() { return pages; }
        int getCurrentPosition() { return current; }
        int getNextPosition() { return next; }
        float getPositionAnimated() { return position; }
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
    final View tabsViewWrapper = new View(), fadeView = new View();
    final Animator animatorTabsVisible = new Animator();
    int navigationBarHeight;
    boolean tabletLayout;
    boolean floating = true;
    boolean usesDockPager() { return floating; }
    List<String> dockPagerKeys() { return Arrays.asList("chats", "saved", "settings", "profile"); }
    int getPositionProfile() { return 3; }
    int dp(int value) { return value; }

    // PRODUCTION_DOCK

    void checkLayout(boolean visible, float translation) {
        updateDockPagePosition();
        checkUi_fadeView();
        int visibility = visible ? View.VISIBLE : View.GONE;
        if (tabsViewWrapper.visibility != visibility || fadeView.visibility != visibility) {
            throw new AssertionError("The dock and its fade must have matching visibility");
        }
        if (visible && (tabsViewWrapper.translationX != translation || fadeView.translationX != translation)) {
            throw new AssertionError("Dock or fade did not move with the non-Saved page");
        }
    }

    public static void main(String[] args) {
        SavedDockTransitionTest screen = new SavedDockTransitionTest();
        Pager pager = screen.viewPager;
        screen.checkLayout(true, 0);
        pager.next = 1;
        pager.pages[1] = new View();
        pager.pages[0].translationX = -120;
        pager.pages[1].translationX = 240;
        screen.checkLayout(true, -120); // Entering Saved: the old page carries the dock.
        pager.current = 1;
        pager.pages[0] = pager.pages[1];
        pager.pages[0].translationX = 0;
        pager.pages[1] = null;
        screen.checkLayout(false, 0); // Nothing dims the composer when Saved fills the screen.
        pager.next = 0;
        pager.pages[1] = new View();
        pager.pages[1].translationX = -250;
        screen.checkLayout(true, -250); // Dock returns as the incoming page becomes visible.
        pager.pages[1] = null;
        screen.checkLayout(false, 0); // Canceled swipe.
        pager.current = 0;
        pager.pages[0].translationX = 0;
        screen.checkLayout(true, 0);
        pager.next = 2;
        pager.pages[1] = new View();
        pager.pages[0].translationX = -100;
        screen.checkLayout(true, 0); // Other tabs retain the stationary dock.
        NaConfig.INSTANCE.hidden = true;
        screen.checkLayout(false, 0);
        System.out.println("Saved dock transition: all checks passed");
    }
}
