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
    static class LinearLayout extends View {
        final List<View> rows = new ArrayList<>();
        int getChildCount() { return rows.size(); }
        View getChildAt(int i) { return rows.get(i); }
    }
    static class ScrollView extends LinearLayout {}
    static class ActionBarPopupWindow {
        static class ActionBarPopupWindowLayout extends View {
            boolean hasOnlyExpressiveActions() { return true; }
            static boolean isMenuSpacer(View row) { return PopupSurfaceTest.isMenuSpacer(row); }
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

    void expect(boolean expected) {
        if (hasOnlyExpressiveActions() != expected) throw new AssertionError("Unexpected popup backing");
    }

    public static void main(String[] args) {
        PopupSurfaceTest menu = new PopupSurfaceTest();
        menu.expect(false);
        menu.items.add(new GapView());
        menu.expect(false);
        ActionBarMenuSubItem action = new ActionBarMenuSubItem();
        menu.items.add(action);
        menu.expect(true);
        View spacer = new View();
        spacer.objectTag = 1;
        menu.items.add(spacer);
        menu.expect(true);
        spacer.clickable = true;
        menu.expect(false);
        spacer.clickable = false;
        View custom = new View();
        menu.items.add(custom);
        menu.expect(false);
        custom.visibility = 8;
        menu.expect(true);
        action.plated = false;
        menu.expect(false);
        action.plated = true;
        LinearLayout rows = new LinearLayout();
        rows.rows.add(new GapView());
        rows.rows.add(spacer);
        rows.rows.add(action);
        ScrollView scroll = new ScrollView();
        scroll.rows.add(rows);
        if (!hasSegmentedActions(scroll)) throw new AssertionError("Nested segmented page retains backing");
        rows.rows.add(new View());
        if (hasSegmentedActions(scroll)) throw new AssertionError("Custom nested content loses backing");
        if (anchorPivot(32, 10, 0, 1, 200) != 22) throw new AssertionError("Left anchor");
        if (anchorPivot(250, 10, 0, 1, 200) != 200) throw new AssertionError("Right anchor clamping");
        if (anchorPivot(120, 110, 200, .55f, 200) != 100) throw new AssertionError("Animated pivot correction");
        if (anchorPivot(10, 20, 0, 1, 100) != 0) throw new AssertionError("Above popup");
        BuiltInFeatures.expressive = false;
        menu.expect(false);
    }
}
