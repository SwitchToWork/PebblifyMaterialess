public class SettingsSegmentBoundsTest {
    static class View {
        float getX() { return 14; }
        int getWidth() { return 150; }
    }
    static class JoinToSendSettingsView extends View {
        int getBottomInfoMargin() { return 12; }
    }
    static class RectF {
        float left, top, right, bottom;
        void set(float l, float t, float r, float b) {
            left = l; top = t; right = r; bottom = b;
        }
    }
    static class LegacyDecoration { int padding = 12; }
    LegacyDecoration sectionsItemDecoration;
    Object bitmapSectionsItemDecoration = new Object();
    boolean materialSettings = true;
    int sectionPadding = 12;
    int getPaddingLeft() { return 3; }
    int getPaddingRight() { return 5; }
    int getWidth() { return 360; }
    float top(View child) { return 20; }
    float bottom(View child) { return 80; }
    float sectionsEdgeTop() { return 0; }
    float sectionsEdgeBottom() { return 300; }
    // PRODUCTION_BOUNDS

    public static void main(String[] args) {
        SettingsSegmentBoundsTest list = new SettingsSegmentBoundsTest();
        RectF rect = new RectF();
        if (!list.setSegmentedSectionRect(new View(), rect) || rect.left != 15 || rect.right != 343) {
            throw new AssertionError("Bitmap decoration must use full section width");
        }
        list.bitmapSectionsItemDecoration = null;
        list.sectionsItemDecoration = new LegacyDecoration();
        if (!list.setSegmentedSectionRect(new JoinToSendSettingsView(), rect)
                || rect.left != 15 || rect.right != 343 || rect.bottom != 68) {
            throw new AssertionError("Legacy decoration must use the same padding and preserve bottom info");
        }
        list.materialSettings = false;
        if (!list.setSegmentedSectionRect(new View(), rect) || rect.left != 14 || rect.right != 164) {
            throw new AssertionError("Regular rows must preserve their bounds");
        }
        list.sectionsItemDecoration = null;
        if (list.setSegmentedSectionRect(new View(), rect)) {
            throw new AssertionError("A list without sections must be skipped");
        }
        System.out.println("Settings segment bounds: all checks passed");
    }
}
