import java.util.ArrayList;
import java.util.List;

public class PopupSurfaceTest {
    static final int VISIBLE = 0;
    static class View {
        int visibility = VISIBLE;
        int getVisibility() { return visibility; }
    }
    static class GapView extends View {}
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
        View custom = new View();
        menu.items.add(custom);
        menu.expect(false);
        custom.visibility = 8;
        menu.expect(true);
        action.plated = false;
        menu.expect(false);
        action.plated = true;
        BuiltInFeatures.expressive = false;
        menu.expect(false);
    }
}
