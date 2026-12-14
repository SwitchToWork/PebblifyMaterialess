import java.util.*;

public class HistoryScreenTest {
    static class UserConfig {
        static int selectedAccount;
        static final UserConfig[] users = {new UserConfig(), new UserConfig()};
        long clientUserId = 100;
        static UserConfig getInstance(int account) { return users[account]; }
        long getClientUserId() { return clientUserId; }
    }
    static class Queue {
        final ArrayDeque<Runnable> pending = new ArrayDeque<>();
        void postRunnable(Runnable action) { pending.add(action); }
        void drain() { while (!pending.isEmpty()) pending.remove().run(); }
        void clear() { pending.clear(); }
    }
    static class Utilities { static final Queue globalQueue = new Queue(); }
    static class AndroidUtilities {
        static final Queue ui = new Queue();
        static void runOnUIThread(Runnable action) { ui.postRunnable(action); }
        static void cancelRunOnUIThread(Runnable action) { ui.pending.remove(action); }
    }
    static class NotificationCenter {
        static final int voiceTranscriptionUpdate = 1;
        static final NotificationCenter[] centers = {new NotificationCenter(), new NotificationCenter()};
        final Map<Object, Set<Integer>> observers = new HashMap<>();
        static NotificationCenter getInstance(int account) { return centers[account]; }
        void addObserver(Object observer, int id) { observers.computeIfAbsent(observer, key -> new HashSet<>()).add(id); }
        void removeObserver(Object observer, int id) {
            Set<Integer> events = observers.get(observer);
            if (events != null) { events.remove(id); if (events.isEmpty()) observers.remove(observer); }
        }
    }
    static class AyuConstants {
        static final int MESSAGE_EDITED_NOTIFICATION = 2, MESSAGES_DELETED_NOTIFICATION = 3,
                DELETED_MEDIA_LOADED_NOTIFICATION = 4, DOCUMENT_TYPE_FILE = 1, DOCUMENT_TYPE_STORY = 2, DOCUMENT_TYPE_PHOTO = 3;
    }
    static class FileLog { static void e(Exception error) { throw new AssertionError(error); } }
    static class Message { long dialog_id = 42; int id = 7, messageId = 7; }
    static class MessageObject { int currentAccount; final Message messageOwner = new Message(); }
    static class DialogObject { static boolean isEncryptedDialog(long dialog) { return false; } }
    static class EditedMessage { int documentType; }
    static class DeletedMessageFull { Message message = new Message(); }
    static class AyuMessagesController {
        static final AyuMessagesController instance = new AyuMessagesController();
        static final java.io.File attachmentsPath = new java.io.File("unused-test-attachments");
        static AyuMessagesController getInstance() { return instance; }
        List<EditedMessage> getRevisions(long user, long dialog, int id) { return new ArrayList<>(Arrays.asList(new EditedMessage())); }
        List<DeletedMessageFull> getLatestMessages(long user, long dialog, int limit) { return new ArrayList<>(Arrays.asList(new DeletedMessageFull())); }
    }
    static class Widget {
        void dismiss() {} void cancel() {} void setAdapter(Object adapter) {} void setOnItemClickListener(Object listener) {}
        void setActionBarMenuItemSearchListener(Object listener) {} void removeCallbacks(Runnable action) {}
        void removeOnScrollListener(Object listener) {} void scrollToPosition(int position) {}
    }
    static class RecyclerListView { interface OnItemClickListener {} }
    static class TextUtils { static boolean isEmpty(String text) { return text == null || text.isEmpty(); } }
    static class SparseArray<T> { final Map<Integer, T> data = new HashMap<>(); void clear() { data.clear(); } void put(int key, T value) { data.put(key, value); } }
    static class Base {
        int currentAccount = UserConfig.selectedAccount;
        boolean isFinished;
        int applied;
        UserConfig getUserConfig() { return UserConfig.getInstance(currentAccount); }
        int getCurrentAccount() { return currentAccount; }
        void setCurrentAccount(int account) { currentAccount = account; }
        boolean onFragmentCreate() { return true; }
        void onFragmentDestroy() { isFinished = true; }
        void applySearchFilter() { applied++; }
        void updateVisibleMessageCells() {}
    }
    static class History extends Base {
        // HISTORY_FIELDS
        final MessageObject messageObject;
        List<EditedMessage> messages = new ArrayList<>();
        String[] cachedAttachmentFileNames;
        final ArrayList<MessageObject> allMessageObjects = new ArrayList<>();
        Widget scrimPopupWindow, listView, searchItem;
        Runnable showEmptyViewRunnable;
        String searchQuery = "";
        MessageObject createMessageObject(EditedMessage edited, int account, String[] attachments) { return new MessageObject(); }
        // HISTORY_CONSTRUCTOR
        // HISTORY_METHODS
    }
    static class Deleted extends Base {
        // DELETED_FIELDS
        final ArrayList<DeletedMessageFull> deletedMessages = new ArrayList<>();
        final SparseArray<DeletedMessageFull> messageIdMap = new SparseArray<>();
        Widget scrimPopupWindow, floatingDateAnimation, listView, searchItem;
        Runnable showEmptyViewRunnable;
        final Runnable updateFloatingDateRunnable = () -> {};
        final Object listScrollListener = new Object();
        static boolean hasContent(DeletedMessageFull message) { return true; }
        // DELETED_CONSTRUCTOR
        // DELETED_METHODS
    }
    public static void main(String[] args) {
        boolean history = args[0].equals("history");
        if (args[1].equals("source-account")) UserConfig.selectedAccount = 1;
        Base screen = history ? new History(new MessageObject()) : new Deleted(0, 42);
        Utilities.globalQueue.clear();
        if (args[1].equals("source-account")) {
            if (screen.currentAccount != 0) throw new AssertionError("History screen was constructed for the selected account instead of the source");
            return;
        }
        screen.onFragmentCreate();
        if (args[1].equals("subscriptions")) {
            UserConfig.selectedAccount = 1;
            screen.onFragmentDestroy();
            if (NotificationCenter.getInstance(0).observers.containsKey(screen))
                throw new AssertionError("Closing history after account switch leaked source subscriptions");
            return;
        }
        if (history) ((History) screen).loadHistoryAsync(); else ((Deleted) screen).reloadDeletedMessages(null);
        if (args[1].equals("superseded")) {
            if (history) ((History) screen).loadHistoryAsync(); else ((Deleted) screen).reloadDeletedMessages(null);
        }
        Utilities.globalQueue.drain();
        if (args[1].equals("closed")) screen.onFragmentDestroy();
        else if (args[1].equals("owner")) UserConfig.getInstance(0).clientUserId = 300;
        else if (args[1].equals("switched")) UserConfig.selectedAccount = 1;
        AndroidUtilities.ui.drain();
        int expected = args[1].equals("closed") || args[1].equals("owner") ? 0 : 1;
        if (screen.applied != expected) throw new AssertionError("History result crossed lifecycle, owner or generation, or a valid result was lost");
        if (!history && expected == 1 && ((Deleted) screen).loading) throw new AssertionError("Completed reload blocked pagination");
    }
}
