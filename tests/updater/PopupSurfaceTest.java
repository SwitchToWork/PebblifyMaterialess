import java.util.ArrayList;
import java.util.List;

public class PopupSurfaceTest {
    static final int VISIBLE = 0;
    static class R { static class id { static final int object_tag = 1; } }
    static class View {
        int visibility = VISIBLE;
        boolean clickable;
        Object objectTag;
        int getVisibility() { return visibility; }
        Object getTag(int tag) { return objectTag; }
        boolean isClickable() { return clickable; }
    }
    static class GapView extends View {}
    static class ActionBarMenuItem { static class ColoredGapView extends View {} }
    interface ExpressiveMenuContent { boolean hasExpressiveMenuSurface(); }
    static class IconStrip extends View implements ExpressiveMenuContent {
        public boolean hasExpressiveMenuSurface() { return true; }
    }
    static class LinearLayout extends View {
        final List<View> rows = new ArrayList<>();
        int getChildCount() { return rows.size(); }
        View getChildAt(int i) { return rows.get(i); }
    }
    static class ScrollView extends LinearLayout {}
    static class ActionBarPopupWindow {
        static class ActionBarPopupWindowLayout extends View {
            boolean segmented = true;
            PopupSwipeBackLayout swipeBack;
            boolean hasOnlyExpressiveActions() { return segmented; }
            boolean hasExpressiveActions() { return segmented; }
            PopupSwipeBackLayout getSwipeBack() { return swipeBack; }
            static boolean isMenuSpacer(View row) { return PopupSurfaceTest.isMenuSpacer(row); }
            static boolean hasExpressiveSurface(View row) { return PopupSurfaceTest.hasExpressiveSurface(row); }
        }
    }
    static class ActionBarMenuSubItem extends View {
        boolean plated = true;
        boolean hasExpressiveMenuSurface() { return plated; }
    }
    static class BuiltInFeatures {
        static boolean expressive = true;
        static boolean expressiveSettings() { return expressive; }
    }
    final List<View> items = new ArrayList<>();
    int getItemsCount() { return items.size(); }
    View getItemAt(int i) { return items.get(i); }
    // PRODUCTION_PREDICATE
    // PRODUCTION_NESTED
    // PRODUCTION_PIVOT
    static class PopupSwipeBackLayout {
        float transitionProgress;
        boolean segmented;
        boolean hasSegmentedForeground() { return segmented; }
    }
    static class Utilities { static float clamp01(float x) { return Math.max(0, Math.min(1, x)); } }
    static float lerp(float from, float to, float t) { return from + (to - from) * t; }
    ActionBarPopupWindow.ActionBarPopupWindowLayout content = new ActionBarPopupWindow.ActionBarPopupWindowLayout();
    // PRODUCTION_OVERLAY

    void expect(boolean only, boolean any) {
        if (hasOnlyExpressiveActions() != only || hasExpressiveActions() != any)
            throw new AssertionError("Unexpected popup backing");
    }

    public static void main(String[] args) {
        PopupSurfaceTest menu = new PopupSurfaceTest();
        menu.expect(false, false);
        menu.items.add(new GapView());
        menu.items.add(new ActionBarMenuItem.ColoredGapView());
        menu.expect(false, false);
        ActionBarMenuSubItem action = new ActionBarMenuSubItem();
        menu.items.add(action);
        menu.expect(true, true);
        View spacer = new View();
        spacer.objectTag = 1;
        menu.items.add(spacer);
        menu.expect(true, true);
        spacer.clickable = true;
        menu.expect(false, true);
        spacer.clickable = false;
        View custom = new View();
        menu.items.add(custom);
        menu.expect(false, true);
        custom.visibility = 8;
        menu.expect(true, true);
        action.plated = false;
        menu.expect(false, false);
        menu.items.add(new IconStrip());
        menu.expect(false, true);
        action.plated = true;
        menu.expect(true, true);
        LinearLayout rows = new LinearLayout();
        rows.rows.add(new GapView());
        rows.rows.add(spacer);
        rows.rows.add(action);
        ScrollView scroll = new ScrollView();
        scroll.rows.add(rows);
        if (!hasSegmentedActions(scroll)) throw new AssertionError("Nested segmented page retains backing");
        rows.rows.add(new View());
        if (hasSegmentedActions(scroll)) throw new AssertionError("Custom nested content loses backing");
        if (anchorPivot(32, 10, 0, 1) != 22) throw new AssertionError("Left anchor");
        if (anchorPivot(250, 10, 0, 1) != 240) throw new AssertionError("Anchor outside the right edge");
        if (anchorPivot(120, 110, 200, .55f) != 100) throw new AssertionError("Animated pivot correction");
        if (anchorPivot(10, 20, 0, 1) != -10) throw new AssertionError("Anchor above the popup");
        if (menu.menuBackingAlpha(0f) != 1f || menu.menuBackingAlpha(1f) != 0f)
            throw new AssertionError("Glass fades as the segmented overlay opens");
        if (menu.menuBackingAlpha(.5f) <= 0f || menu.menuBackingAlpha(.5f) >= 1f)
            throw new AssertionError("Backing fades during expansion");
        menu.content.swipeBack = new PopupSwipeBackLayout();
        menu.content.swipeBack.transitionProgress = .5f;
        if (menu.menuBackingAlpha(1f) != .5f) throw new AssertionError("Mixed nested page fades in its surface");
        menu.content.swipeBack.transitionProgress = 1f;
        if (menu.menuBackingAlpha(1f) != 1f) throw new AssertionError("Custom nested page keeps its surface");
        menu.content.swipeBack.segmented = true;
        if (menu.menuBackingAlpha(1f) != 0f) throw new AssertionError("Segmented nested page has no backing");
        BuiltInFeatures.expressive = false;
        menu.expect(false, false);
    }
}
