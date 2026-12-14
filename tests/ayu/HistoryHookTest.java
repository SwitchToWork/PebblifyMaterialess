import java.util.*;

public class HistoryHookTest {
    static class Queue {
        final ArrayDeque<Runnable> tasks = new ArrayDeque<>();
        void postRunnable(Runnable action) { tasks.add(action); }
        void drain() { while (!tasks.isEmpty()) tasks.remove().run(); }
    }
    static class AndroidUtilities {
        static final Queue ui = new Queue();
        static void runOnUIThread(Runnable action) { ui.postRunnable(action); }
    }
    static class UserConfig {
        static int selectedAccount;
        static final UserConfig[] instances = {new UserConfig(), new UserConfig()};
        long clientUserId = 100;
        static UserConfig getInstance(int account) { return instances[account]; }
        long getClientUserId() { return clientUserId; }
    }
    static class MessageReplyHeader { int reply_to_msg_id; }
    static class TLRPC {
        static class TL_message { int id = 7; long grouped_id; MessageReplyHeader reply_to; TL_message replyMessage; }
        static class User { long id; }
        static class Chat { long id; }
    }
    static class LongSparseArray<T> {
        final Map<Long, T> values = new LinkedHashMap<>();
        void put(long key, T value) { values.put(key, value); }
        T get(long key) { return values.get(key); }
        boolean containsKey(long key) { return values.containsKey(key); }
        int size() { return values.size(); }
        long keyAt(int index) { return new ArrayList<>(values.keySet()).get(index); }
    }
    static class SparseArray<T> {
        final Map<Integer, T> values = new HashMap<>();
        SparseArray(int size) {}
        void put(int key, T value) { values.put(key, value); }
        T get(int key) { return values.get(key); }
    }
    static class MessageObject {
        final TLRPC.TL_message messageOwner = new TLRPC.TL_message();
        MessageObject replyMessageObject;
        int getId() { return messageOwner.id; }
    }
    static class MessagesStorage {
        static final MessagesStorage[] instances = {new MessagesStorage(), new MessagesStorage()};
        final Queue queue = new Queue();
        static MessagesStorage getInstance(int account) { return instances[account]; }
        Queue getStorageQueue() { return queue; }
        static void addUsersAndChatsFromMessage(TLRPC.TL_message message, ArrayList<Long> users, ArrayList<Long> chats, Object ignored) {}
        void getUsersInternal(ArrayList<Long> ids, ArrayList<TLRPC.User> users) {}
        void getChatsInternal(String ids, ArrayList<TLRPC.Chat> chats) {}
    }
    static class MessagesController {
        static MessagesController getInstance(int account) { return new MessagesController(); }
        TLRPC.User getUser(long id) { return null; }
        TLRPC.Chat getChat(long id) { return null; }
    }
    static class NotificationCenter {
        static final int didReceiveNewMessages = 1, replyMessagesDidLoad = 2;
        static final NotificationCenter[] instances = {new NotificationCenter(), new NotificationCenter()};
        int events;
        static NotificationCenter getInstance(int account) { return instances[account]; }
        void postNotificationName(int event, Object... args) { events++; }
    }
    static class DeletedMessageFull { static class Message { int messageId = 7; } final Message message = new Message(); }
    static class AyuMessagesController {
        static final AyuMessagesController instance = new AyuMessagesController();
        long queriedOwner;
        static AyuMessagesController getInstance() { return instance; }
        List<DeletedMessageFull> getMessages(long owner, long dialog, long start, long end, int limit) {
            queriedOwner = owner;
            return Arrays.asList(new DeletedMessageFull());
        }
        List<DeletedMessageFull> getThreadMessages(long owner, long dialog, long thread, long start, long end, int limit) { return getMessages(owner, dialog, start, end, limit); }
        List<DeletedMessageFull> getTopicMessages(long owner, long dialog, long topic, long start, long end, int limit) { return getMessages(owner, dialog, start, end, limit); }
        List<DeletedMessageFull> getMessagesGroupedIn(long owner, long dialog, List<Long> ids) { return Collections.emptyList(); }
        List<DeletedMessageFull> getMessagesByIds(long owner, long dialog, List<Integer> ids) { return Collections.emptyList(); }
    }
    static class FileLog { static void e(Exception error) { throw new AssertionError(error); } }
    static class TextUtils { static String join(String delimiter, List<?> values) { return values.toString(); } }
    static boolean hasContent(DeletedMessageFull message) { return true; }
    static TLRPC.TL_message map(DeletedMessageFull message, int account) { return new TLRPC.TL_message(); }
    static MessageObject createMessageObject(int account, TLRPC.TL_message message, LongSparseArray<TLRPC.User> users,
                                             LongSparseArray<TLRPC.Chat> chats, MessagesController controller) { return new MessageObject(); }
    static int doHook_compareMessages(MessageObject first, MessageObject second) { return Integer.compare(first.getId(), second.getId()); }
    // PRODUCTION_HOOK
    public static void main(String[] args) {
        doHookAsync(0, 1, 100, 42, 50, 0, 0, false, 0, false);
        if (args[0].equals("owner-before-query")) UserConfig.getInstance(0).clientUserId = 300;
        if (args[0].equals("switched")) UserConfig.selectedAccount = 1;
        MessagesStorage.getInstance(0).queue.drain();
        if (args[0].equals("owner-before-ui")) UserConfig.getInstance(0).clientUserId = 300;
        AndroidUtilities.ui.drain();
        boolean changed = args[0].startsWith("owner-");
        if (AyuMessagesController.instance.queriedOwner != (args[0].equals("owner-before-query") ? 0 : 100))
            throw new AssertionError("Queued history hook queried the replacement owner");
        if (NotificationCenter.getInstance(0).events != (changed ? 0 : 2) || NotificationCenter.getInstance(1).events != 0)
            throw new AssertionError("History hook delivered stale owner data or lost the source account");
    }
}
