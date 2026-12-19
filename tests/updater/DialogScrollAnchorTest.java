import java.util.ArrayList;
import java.util.List;

public class DialogScrollAnchorTest {
    static class android {
        static class graphics {
            static class Rect { int top, bottom; }
        }
    }
    static class View {
        final int position, top, bottom;
        View(int position, int top, int bottom) {
            this.position = position;
            this.top = top;
            this.bottom = bottom;
        }
        int getTop() { return top; }
        int getMeasuredHeight() { return bottom - top; }
    }
    static class RecyclerView {
        static final int NO_POSITION = -1, SCROLL_STATE_IDLE = 0;
    }
    static class LinearLayoutManager {
        int position = -1, offset;
        void getDecoratedBoundsWithMargins(View view, android.graphics.Rect bounds) {
            bounds.top = view.top;
            bounds.bottom = view.bottom;
        }
        void scrollToPositionWithOffset(int position, int offset) {
            this.position = position;
            this.offset = offset;
        }
    }
    static class ListView {
        int scrollState;
        final List<View> children = new ArrayList<>();
        final LinearLayoutManager manager = new LinearLayoutManager();
        int getScrollState() { return scrollState; }
        int getChildCount() { return children.size(); }
        View getChildAt(int i) { return children.get(i); }
        int getChildAdapterPosition(View child) { return child.position; }
        int getPaddingTop() { return 100; }
        LinearLayoutManager getLayoutManager() { return manager; }
    }
    static class DiffUtil {
        static class DiffResult {
            final int[] positions;
            DiffResult(int... positions) { this.positions = positions; }
            int convertOldPositionToNew(int oldPosition) { return positions[oldPosition]; }
        }
    }
    static final int DIALOGS_TYPE_DEFAULT = 0, ARCHIVE_ITEM_STATE_HIDDEN = 0;
    int dialogsType, archivePullViewState;
    float scrollYOffset;
    boolean hasStories, hiddenArchive;
    boolean hasHiddenArchive() { return hiddenArchive; }
    final ListView listView = new ListView();

    // PRODUCTION_CAPTURE

    void check(int position, int offset, DiffUtil.DiffResult diff) {
        Runnable restore = captureScrollPosition.apply(diff);
        if (restore == null) throw new AssertionError("Missing anchor");
        restore.run();
        if (listView.manager.position != position || listView.manager.offset != offset) {
            throw new AssertionError("Wrong scroll position: " + listView.manager.position + ", " + listView.manager.offset);
        }
    }
    public static void main(String[] args) {
        DialogScrollAnchorTest page = new DialogScrollAnchorTest();
        page.listView.children.add(new View(2, 80, 148));
        page.listView.children.add(new View(3, 148, 216));
        page.check(3, -20, new DiffUtil.DiffResult(0, 1, 3, 2));
        page.check(2, 48, new DiffUtil.DiffResult(0, 1, -1, 2));

        page.listView.children.clear();
        page.listView.children.add(new View(0, 100, 168));
        page.check(0, 0, new DiffUtil.DiffResult(1, 0, 2));
        page.hiddenArchive = true;
        page.listView.children.clear();
        page.listView.children.add(new View(1, 100, 168));
        page.check(1, 0, new DiffUtil.DiffResult(0, 2, 1));
        page.listView.scrollState = 1;
        if (page.captureScrollPosition.apply(new DiffUtil.DiffResult(0, 2, 1)) != null) {
            throw new AssertionError("Should not interrupt active scrolling");
        }
    }
}
