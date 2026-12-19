import java.util.*;
import java.util.function.BiConsumer;

public class PlayerPagesTest {
    static final List<String> failures = new ArrayList<>();
    static int checks;
    static void check(boolean ok, String label) {
        checks++;
        if (!ok) failures.add(label);
    }
    static class SharedConfig { static boolean shuffleMusic, playOrderReversed; }
    static class UserConfig { static int selectedAccount; }
    static class Utilities { static Random random = new Random(1); }
    static class AndroidUtilities { static void runOnUIThread(Runnable task) { task.run(); } }
    static class DialogObject { static boolean isEncryptedDialog(long id) { return false; } }
    static class ReactionsLayoutInBubble { static class VisibleReaction {} }
    static class FiltersView { static class MediaFilterData { Object filter = new Object(); } }
    static class TLObject {
        int offset_id, offset_rate, limit, flags, folder_id, min_date, max_date;
        String q;
        Object filter, peer, offset_peer, community;
    }
    static class TLRPC {
        static class TL_inputMessagesFilterEmpty {}
        static class TL_messages_search extends TLObject {}
        static class TL_messages_searchGlobal extends TLObject {}
        static class Peer { long channel_id, chat_id, user_id; }
        static class Message {
            final Peer peer_id = new Peer();
            long grouped_id, dialog_id;
            int id;
            boolean music = true;
            Message(long did, int mid) {
                id = mid;
                dialog_id = did;
                if (did < 0) peer_id.channel_id = -did;
                else peer_id.user_id = did;
            }
        }
        static class messages_Messages extends TLObject {
            List<Message> messages = new ArrayList<>();
            Object users, chats;
            int next_rate = 31, count = 100;
            messages_Messages(Message... items) { messages.addAll(Arrays.asList(items)); }
        }
    }
    static class MessageObject {
        int currentAccount = 1;
        boolean scheduled;
        boolean mediaExists = true;
        float audioProgress, forceSeekTo;
        int audioProgressSec, audioProgressMs;
        long eventId;
        TLRPC.Message messageOwner;
        MessageObject(long did, int id) { messageOwner = new TLRPC.Message(did, id); }
        MessageObject(int account, TLRPC.Message message, boolean a, boolean b) {
            currentAccount = account;
            messageOwner = message;
        }
        long getDialogId() { return messageOwner.dialog_id; }
        int getId() { return messageOwner.id; }
        boolean isMusic() { return messageOwner.music; }
        boolean isVoiceOnce() { return false; }
        void resetPlayingProgress() {}
    }
    static class AccountInstance {
        static AccountInstance getInstance(int account) { return new AccountInstance(); }
        MessagesController getMessagesController() { return MessagesController.getInstance(1); }
        MediaDataController getMediaDataController() { return MediaDataController.getInstance(1); }
    }
    static class MessagesController {
        static class SavedMusicList { void load() {} }
        static MessagesController getInstance(int account) { return new MessagesController(); }
        Long getInputPeer(long id) { return id; }
        Long getInputChannel(long id) { return id; }
        void putUsers(Object users, boolean cache) {}
        void putChats(Object chats, boolean cache) {}
    }
    static class MessagesStorage {
        static MessagesStorage getInstance(int account) { return new MessagesStorage(); }
        void putUsersAndChats(Object users, Object chats, boolean a, boolean b) {}
    }
    static class MediaDataController {
        static final int MEDIA_MUSIC = 4;
        static final MediaDataController instance = new MediaDataController();
        static MediaDataController getInstance(int account) { return instance; }
        int offset, guid, min, max, requests;
        long dialog, topic;
        void loadMusic(long did, long topicId, long first, long last, int... token) {
            min = (int) first;
            max = (int) last;
            guid = token.length == 0 ? 0 : token[0];
        }
        void loadMedia(long did, int count, int id, int minId, int type, long topicId, int cache, int token, int index, Object tag, String query) {
            requests++;
            dialog = did;
            topic = topicId;
            offset = id;
            guid = token;
        }
    }
    static class ConnectionsManager {
        static final int ConnectionStateWaitingForNetwork = 1;
        static int lastAccount;
        int getConnectionState() { return 0; }
        static int guid;
        static int generateClassGuid() { return ++guid; }
        static final ConnectionsManager instance = new ConnectionsManager();
        static ConnectionsManager getInstance(int account) { lastAccount = account; return instance; }
        TLObject request;
        int calls;
        BiConsumer<TLObject, Object> result;
        int sendRequest(TLObject req, BiConsumer<TLObject, Object> callback) {
            calls++;
            request = req;
            result = callback;
            return calls;
        }
    }
    static class NotificationCenter {
        static final int musicDidLoad = 1, mediaDidLoad = 2, moreMusicDidLoad = 3;
        static NotificationCenter getInstance(int account) { return new NotificationCenter(); }
        void postNotificationName(int event, Object... args) {}
    }
    static class MediaController {
        static final MediaController instance = new MediaController();
        static MediaController getInstance() { return instance; }
        boolean playMusicAgain;
        SavedMusicPlaylistState savedMusicPlaylistState;
        PlaylistGlobalSearchParams playlistGlobalSearchParams;
        MessageObject playingMessageObject;
        // FIELDS
        // METHODS
        boolean playMessage(MessageObject mo) { playingMessageObject = mo; return true; }
        void pauseMessage(MessageObject mo, boolean byUser) {}
        MessageObject getPlayingMessageObject() { return playingMessageObject; }
        void deliver(int id, int account, Object... args) {
            // EVENTS
        }
    }
    static class RecyclerView { static final int NO_POSITION = -1; }
    final int account = 1;
    int first, last;
    final PlayerPagesTest layoutManager = this, adapter = this;
    int getItemCount() { return 30; }
    int findFirstVisibleItemPosition() { return first; }
    int findLastVisibleItemPosition() { return last; }
    boolean direct() { return SharedConfig.playOrderReversed; }
    // SCROLL
    static MediaController.PlaylistGlobalSearchParams search(long currentSearchDialogId) {
        String currentDataQuery = "concert";
        long currentSearchMinDate = 1700000000000L, currentSearchMaxDate = 1700300000000L, currentSearchCommunityId = currentSearchDialogId == 0 ? 56 : 0;
        boolean endReached = false, currentIncludeFolder = true;
        int nextSearchRate = 29, totalCount = 100;
        FiltersView.MediaFilterData currentSearchFilter = new FiltersView.MediaFilterData();
        // PARAMS
        return params;
    }
    static ArrayList<MessageObject> tracks(MessageObject... items) { return new ArrayList<>(Arrays.asList(items)); }
    static void testSearch(long did) {
        MediaController mc = new MediaController();
        ConnectionsManager net = ConnectionsManager.instance;
        MessageObject playing = new MessageObject(-99, 930);
        MessageObject oldest = new MessageObject(did == 0 ? -22 : did, 48);
        var params = search(did);
        mc.setPlaylist(tracks(playing, oldest), playing, 0, params);
        mc.loadMoreMusic();
        check(params.maxDate == 1700300000000L, "picker lost upper date " + did);
        check(did == 0 ? net.request instanceof TLRPC.TL_messages_searchGlobal && Objects.equals(net.request.community, 56L)
                : net.request instanceof TLRPC.TL_messages_search && Objects.equals(net.request.peer, did), "search scope " + did);
        check(net.request.min_date == 1700000000 && net.request.max_date == 1700300000, "bad dates " + did);
        check(net.request.offset_id == 48, "wrong initial cursor " + did);
        if (did == 0) check(Objects.equals(net.request.offset_peer, -22L) && net.request.offset_rate == 29, "global cursor");
        int calls = net.calls;
        mc.loadMoreMusic();
        check(net.calls == calls, "parallel duplicate " + did);
        net.result.accept(null, new Object());
        mc.loadMoreMusic();
        check(net.calls == calls + 1, "retry stuck " + did);
        TLRPC.Message other = new TLRPC.Message(did == 0 ? -88 : did, did == 0 ? 48 : 35);
        TLRPC.Message ignored = new TLRPC.Message(-99, 29);
        ignored.music = false;
        net.result.accept(new TLRPC.messages_Messages(oldest.messageOwner, other, ignored), null);
        check(mc.playlist.size() == 3 && mc.playlist.get(0).messageOwner == other, "page entries " + did);
        check(mc.playlist.get(mc.currentPlaylistNum) == playing, "current track shifted " + did);
        mc.movePlaylistItem(0, 2);
        mc.loadMoreMusic();
        check(net.request.offset_id == 29, "reorder moved cursor " + did);
        net.result.accept(new TLRPC.messages_Messages(), null);
        calls = net.calls;
        mc.loadMoreMusic();
        check(params.endReached && net.calls == calls, "empty page did not finish " + did);
    }
    static void testSwitch() {
        MediaController mc = new MediaController();
        ConnectionsManager net = ConnectionsManager.instance;
        MessageObject a = new MessageObject(-99, 33), b = new MessageObject(-99, 22);
        mc.setPlaylist(tracks(a), a, 0, search(0));
        mc.loadMoreMusic();
        var stale = net.result;
        mc.setPlaylist(tracks(b), b, 0, search(0));
        mc.loadMoreMusic();
        stale.accept(new TLRPC.messages_Messages(a.messageOwner), null);
        check(mc.loadingPlaylist && mc.playlist.equals(tracks(b)), "old reply changed new queue");
        mc.deliver(NotificationCenter.musicDidLoad, 0, -99L, tracks(a), tracks(), 0L, 0);
        check(mc.playlist.equals(tracks(b)), "foreign account updated queue");
        net.result.accept(new TLRPC.messages_Messages(), null);
        check(!mc.loadingPlaylist, "active reply ignored");
    }
    static void testMerge() {
        MediaController mc = new MediaController();
        MediaDataController data = MediaDataController.instance;
        MessageObject a = new MessageObject(-99, 49), b = new MessageObject(-22, 320);
        mc.setPlaylist(tracks(a,b), a, -22, true, null, 81L);
        check(data.min == 49 && data.max == 49, "mixed dialog bounds");
        int initial = data.guid;
        mc.deliver(NotificationCenter.musicDidLoad, 1, -99L, tracks(a), tracks(), 81L, initial);
        check(mc.playlist.size() == 2, "duplicate from disk");
        mc.loadMoreMusic();
        check(data.dialog == -99 && data.topic == 81 && data.offset == 49, "primary cursor");
        mc.deliver(NotificationCenter.mediaDidLoad, 1, -99L, 0, tracks(), data.guid, 4, true);
        mc.loadMoreMusic();
        check(data.dialog == -22 && data.topic == 0 && data.offset == 320, "migrated cursor");
        mc.deliver(NotificationCenter.mediaDidLoad, 1, -22L, 1, tracks(new MessageObject(-22, 49)), data.guid, 4, false);
        check(mc.playlist.size() == 3 && mc.playlist.get(0).getDialogId() == -22 && mc.playlist.get(0).getId() == 49, "same ID in different groups");
        mc.loadMoreMusic();
        check(data.dialog == -22 && data.offset == 49, "migrated next page");
        mc.deliver(NotificationCenter.mediaDidLoad, 1, -22L, 0, tracks(), data.guid, 4, true);
        int requests = data.requests;
        mc.loadMoreMusic();
        check(data.requests == requests, "requested exhausted media");
    }
    static void testSelection() {
        MediaController mc = new MediaController();
        MessageObject a = new MessageObject(-99, 1), b = new MessageObject(-99, 2);
        mc.setPlaylist(tracks(a,b), a, 0, false, null);
        try {
            mc.playMessageAtIndex(-1);
            mc.playMessageAtIndex(2);
            check(mc.playingMessageObject == a, "invalid position changed playback");
        } catch (IndexOutOfBoundsException e) { failures.add("invalid index crashed"); }
        MessageObject copy = new MessageObject(-99, 2);
        mc.setPlaylist(tracks(a,b), copy, 0, false, null);
        check(mc.playlist.equals(tracks(a,copy)), "reloaded current removed neighbors");
        SharedConfig.shuffleMusic = true;
        mc.setPlaylist(tracks(a,b), a, 0, false, null);
        mc.setPlaylist(tracks(a,b), a, 0, false, null);
        check(mc.shuffledPlaylist.get(mc.currentPlaylistNum) == a, "reselect switched shuffled position");
        mc.playMessageAtIndex(1);
        check(mc.shuffledPlaylist.get(mc.currentPlaylistNum) == b && mc.playingMessageObject == b, "shuffled click");
        SharedConfig.shuffleMusic = false;
        mc.traversePlaylist(mc.playlist, 1);
        check(ConnectionsManager.lastAccount == 1, "offline state from wrong account");
        mc.clearPlaylist();
        check(mc.traversePlaylist(mc.playlist, 1), "empty queue has no next item");
        for (boolean reverse : new boolean[]{true,false}) {
            SharedConfig.playOrderReversed = reverse;
            PlayerPagesTest ui = new PlayerPagesTest();
            int before = ConnectionsManager.instance.calls;
            MediaController.instance.setPlaylist(tracks(a,b), new MessageObject(-99, 5), 0, search(0));
            MediaController.instance.setPlaylist(tracks(a,b), a, 0, search(0));
            ui.first = reverse ? 0 : 21;
            ui.last = reverse ? 8 : 29;
            ui.onScrolled(null, 0, 10);
            check(ConnectionsManager.instance.calls == before + 1, "wrong load edge " + reverse);
        }
    }
    static void testInterrupted() {
        MediaController mc = new MediaController();
        MediaDataController data = MediaDataController.instance;
        MessageObject a = new MessageObject(-99, 12), b = new MessageObject(-99, 18);
        MessageObject voice = new MessageObject(-77, 25);
        voice.messageOwner.music = false;
        voice.currentAccount = 2;
        mc.setPlaylist(tracks(a,b), a, 0);
        int first = data.guid;
        mc.setPlaylist(tracks(a,b), b, 0);
        mc.deliver(NotificationCenter.musicDidLoad, 1, -99L, tracks(new MessageObject(-99, 11)), tracks(), 0L, first);
        check(mc.loadingPlaylist && mc.playlist.size() == 2, "stale cache after changing track");
        mc.saveMusicPlaylistStateIfNeeded();
        mc.playingMessageObject = voice;
        mc.deliver(NotificationCenter.musicDidLoad, 1, -99L, tracks(new MessageObject(-99, 10)), tracks(), 0L, data.guid);
        check(!mc.loadingPlaylist && mc.playlist.size() == 3 && mc.playingMessageObject == voice, "voice interrupted initial cache");
        check(mc.restoreMusicPlaylistState() && mc.playingMessageObject == b, "restore after cache");
        mc.loadMoreMusic();
        int failed = data.guid;
        mc.onMusicPageFailed(2, failed);
        check(mc.loadingPlaylist, "foreign failure");
        mc.onMusicPageFailed(1, failed);
        mc.loadMoreMusic();
        check(mc.loadingPlaylist && data.guid != failed, "media retry");
        mc.onMusicPageFailed(1, failed);
        check(mc.loadingPlaylist, "old retry canceled new page");
        mc.saveMusicPlaylistStateIfNeeded();
        mc.playingMessageObject = voice;
        mc.deliver(NotificationCenter.mediaDidLoad, 1, -99L, 1, tracks(new MessageObject(-99, 9)), data.guid, 4, false);
        check(!mc.loadingPlaylist && mc.playlist.size() == 4 && mc.playingMessageObject == voice, "voice interrupted page");
        check(mc.restoreMusicPlaylistState() && mc.playingMessageObject == b, "restore after page");
        mc.saveMusicPlaylistStateIfNeeded();
        MessageObject other = new MessageObject(-99, 18);
        other.currentAccount = 2;
        mc.playlist.set(mc.currentPlaylistNum, other);
        check(!mc.restoreMusicPlaylistState(), "restored another account");
    }
    public static void main(String[] args) {
        testSearch(0);
        testSearch(-99);
        testSwitch();
        testMerge();
        testSelection();
        testInterrupted();
        if (!failures.isEmpty()) throw new AssertionError(failures);
        System.out.println(checks + " queue checks passed");
    }
}
