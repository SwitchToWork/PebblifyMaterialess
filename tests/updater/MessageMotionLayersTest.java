public class MessageMotionLayersTest {
    static class View {
        View parent;
        int invalidations;
        Object getParent() { return parent; }
        void invalidate() { invalidations++; }
    }
    static class ChatMessageCell extends View {}

    // PRODUCTION_INVALIDATE

    public static void main(String[] args) {
        View list = new View();
        ChatMessageCell cell = new ChatMessageCell();
        cell.parent = list;
        invalidateMessageLayers(cell);
        if (cell.invalidations != 1 || list.invalidations != 1) {
            throw new AssertionError("Message and parent-rendered layers must redraw together");
        }
        View preview = new View();
        preview.parent = list;
        invalidateMessageLayers(preview);
        if (preview.invalidations != 1 || list.invalidations != 1) {
            throw new AssertionError("Ordinary preview should only invalidate itself");
        }
        cell.parent = null;
        invalidateMessageLayers(cell);
        if (cell.invalidations != 2) throw new AssertionError("Detached cell did not redraw");
    }
}
