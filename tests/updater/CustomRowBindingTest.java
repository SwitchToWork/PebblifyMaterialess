public class CustomRowBindingTest {
    static final int VIEW_TYPE_CUSTOM = -1, VIEW_TYPE_CUSTOM_SHADOW = -4, VIEW_TYPE_FULLY_CUSTOM = -2;

    static class ViewGroup {
        static class LayoutParams {
            static final int MATCH_PARENT = -1, WRAP_CONTENT = -2;
            int width, height;
            LayoutParams(int width, int height) { this.width = width; this.height = height; }
        }
    }

    static class View {
        ViewGroup.LayoutParams params;
        ViewGroup.LayoutParams getLayoutParams() { return params; }
        void setLayoutParams(ViewGroup.LayoutParams value) { params = value; }
    }

    static class FrameLayout extends View {
        static class LayoutParams extends ViewGroup.LayoutParams {
            LayoutParams(int width, int height) { super(width, height); }
        }
        View child;
        int detachments;
        int getChildCount() { return child == null ? 0 : 1; }
        View getChildAt(int position) { return child; }
        void removeAllViews() { if (child != null) detachments++; child = null; }
        void addView(View view, LayoutParams params) { child = view; view.setLayoutParams(params); }
        void setClipChildren(boolean value) {}
        void setClipToPadding(boolean value) {}
    }

    static class Holder { View itemView; Holder(View view) { itemView = view; } }
    static class UItem { View view; int intValue; boolean checked; }
    static class AndroidUtilities { static void removeFromParent(View view) {} }
    static class LayoutHelper {
        static final int MATCH_PARENT = -1, WRAP_CONTENT = -2;
        static FrameLayout.LayoutParams createFrame(int width, int height) {
            return new FrameLayout.LayoutParams(width < 0 ? width : dp(width), height < 0 ? height : dp(height));
        }
    }
    static int dp(int value) { return value * 2; }

    static void bind(Holder holder, UItem item, int viewType) {
        // PRODUCTION_BINDING
    }

    static void expect(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        for (int type : new int[]{VIEW_TYPE_CUSTOM, VIEW_TYPE_CUSTOM_SHADOW}) {
            FrameLayout wrapper = new FrameLayout();
            Holder holder = new Holder(wrapper);
            UItem item = new UItem();
            item.view = new View();
            item.intValue = 12;
            bind(holder, item, type);
            expect(item.view.params.height == dp(12), "initial size");
            item.intValue = 96;
            bind(holder, item, type);
            expect(item.view.params.height == dp(96), "retained row must grow when the header inset/content changes");
            item.intValue = 8;
            bind(holder, item, type);
            expect(item.view.params.height == dp(8), "retained row must shrink after hiding content");
            item.intValue = LayoutHelper.WRAP_CONTENT;
            bind(holder, item, type);
            expect(item.view.params.height == LayoutHelper.WRAP_CONTENT, "wrap_content must remain a special value");
            expect(wrapper.child == item.view && wrapper.detachments == 0, "resizing must preserve the attached view and its state");
        }
        FrameLayout wrapper = new FrameLayout();
        UItem item = new UItem();
        item.view = new View();
        item.intValue = 80;
        bind(new Holder(wrapper), item, VIEW_TYPE_FULLY_CUSTOM);
        expect(item.view.params.width == LayoutHelper.WRAP_CONTENT, "fully custom items keep their own width");
        expect(item.view.params.height == LayoutHelper.WRAP_CONTENT, "fully custom items keep their own height");
        System.out.println("Custom row binding: all checks passed");
    }
}
