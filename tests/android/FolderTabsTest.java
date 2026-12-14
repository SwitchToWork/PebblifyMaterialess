import java.util.*;
import java.util.function.BiConsumer;

class FolderTabsTest {
    static class UserConfig {
        static int selectedAccount;
        static UserConfig[] slots = {new UserConfig(), new UserConfig()};
        static UserConfig getInstance(int account) { return slots[account]; }
        long owner = 123;
        long getClientUserId() { return owner; }
    }
    static class NekoConfig {
        static NekoConfig hideAllTab = new NekoConfig();
        boolean hidden;
        boolean Bool() { return hidden; }
    }
    static class TLRPC { static class TL_messages_updateDialogFiltersOrder { List<Integer> order = new ArrayList<>(); } }
    static class MessagesController {
        static class DialogFilter {
            final int id;
            int localId;
            String emoticon;
            boolean locked;
            int order;
            DialogFilter(int id, int order) { this.id = id; this.order = order; this.localId = id + 500; }
            boolean isDefault() { return id == 0; }
        }
        static final MessagesController[] controllers = {new MessagesController(), new MessagesController()};
        static MessagesController getInstance(int account) { return controllers[account]; }
        final ArrayList<DialogFilter> dialogFilters = new ArrayList<>();
        ArrayList<DialogFilter> frozenDialogFilters;
        ArrayList<DialogFilter> getDialogFilters() { return frozenDialogFilters == null ? dialogFilters : frozenDialogFilters; }
        boolean locked;
        void lockFiltersInternal() { locked = true; }
        void set(int... ids) {
            dialogFilters.clear();
            for (int id : ids) dialogFilters.add(new DialogFilter(id, dialogFilters.size()));
        }
        List<Integer> ids() {return dialogFilters.stream().map(f -> f.id).toList();}
    }
    static class MessagesStorage {
        static int saved = -1;
        int account;
        static MessagesStorage getInstance(int account) { var db = new MessagesStorage(); db.account = account; return db; }
        void saveDialogFiltersOrder() { saved = account; }
    }
    static class ConnectionsManager {
        static int sent = -1;
        static List<Integer> order;
        int account;
        static ConnectionsManager getInstance(int account) { var cm = new ConnectionsManager(); cm.account = account; return cm; }
        void sendRequest(TLRPC.TL_messages_updateDialogFiltersOrder req, BiConsumer<Object, Object> cb) { sent = account; order = req.order; }
    }
    static class IntMap extends HashMap<Integer, Integer> {
        int get(int key, int def) { return getOrDefault(key, def); }
    }
    static class Page { int selectedType; }
    static class FolderIconHelper { static int getTabPadding() {return 0;} }
    static int dp(int value) { return value; }
    static class LocaleController { static String getString(int id) {return "All";} }
    static class R {static class string {static int FilterAllChats;} }
    static class StartupFolder {
        static int index;
        static int targetIndex(int account, List<MessagesController.DialogFilter> filters) { return index; }
    }
    boolean startupFolderApplied = true;
    boolean isMainFolderList() {return true;}
    void updateFilterTabsVisibility(boolean animated) {}
    void rebuild() {
        boolean animated = false;
        var filters = getMessagesController().getDialogFilters();
        // REBUILD
    }
    final Page[] viewPages = {new Page(), new Page()};
    final int currentAccount = 0;
    final FilterTabsView filterTabsView = new FilterTabsView();
    MessagesController getMessagesController() { return MessagesController.getInstance(currentAccount); }
    void updateFilterTabs(boolean force, boolean animated) {}
    // OPEN
    // REORDER

    class FilterTabsView {
        class Tab {
            int id, filterId;
            boolean isDefault, isLocked;
            int getWidth(boolean count) { return 1; }
            Tab(int position, int fid) { id = position; filterId = fid; isDefault = fid == 0; }
        }
        final ArrayList<Tab> tabs = new ArrayList<>();
        final IntMap positionToId = new IntMap(), idToPosition = new IntMap(), positionToStableId = new IntMap();
        final IntMap positionToWidth = new IntMap(), positionToX = new IntMap(), positionToCount = new IntMap();
        final FilterTabsView listView = this;
        final FolderTabsTest delegate = FolderTabsTest.this;
        final Adapter adapter = new Adapter();
        final Object itemAnimator = new Object();
        boolean showAllChatsTab, orderChanged, editingForwardAnimation, isEditing;
        long editingOwner;
        int allTabsWidth, currentPosition, previousPosition, selectedTabId, previousId, scrolled = -1;
        void invalidate() {}
        void invalidateViews() {}
        void setItemAnimator(Object animator) {}
        void updateTabsWidths() {}
        void scrollToTab(Tab tab, int position) {
            assert tabs.get(position) == tab;
            scrolled = tab.filterId;
        }
        void selectLastTab() { scrolled = tabs.get(tabs.size() - 1).filterId; }
        void addFolderTab(int index, MessagesController.DialogFilter filter) {
            addTab(new Tab(index, filter.id), filter.localId, false, filter.locked);
        }
        void addTab(int index, int stable, Object... args) { addTab(new Tab(index, 0), stable, true, false); }
        void toggleAllTabs(boolean show) {
            showAllChatsTab = show;
            removeTabs();
            for (var filter : getMessagesController().getDialogFilters()) {
                if (filter.isDefault() && !show) continue;
                int pos = tabs.size();
                tabs.add(new Tab(filter.order, filter.id));
                positionToStableId.put(pos, filter.isDefault() ? 0 : filter.localId);
                positionToId.put(pos, filter.order);
                idToPosition.put(filter.order, pos);
            }
        }
        // VIEW
        class Adapter {
            void notifyDataSetChanged() {}
            void notifyItemMoved(int a, int b) {}
            // ADAPTER
        }
    }

    void exercise(String scenario) {
        var active = getMessagesController();
        var other = MessagesController.getInstance(1);
        other.set(0, 70, 80, 90);
        active.set(0, 10, 20, 30);
        var view = filterTabsView;
        view.setIsEditing(true);
        boolean restore = scenario.startsWith("restore-");
        if (restore) active.set(10, 20, 0, 30);
        if (scenario.equals("default-in-middle")) active.set(10, 0, 20, 30);
        if (scenario.equals("default-absent")) active.set(10, 20, 30);
        NekoConfig.hideAllTab.hidden = !restore && !scenario.equals("open-visible");
        view.toggleAllTabs(!NekoConfig.hideAllTab.hidden || scenario.equals("temporarily-visible"));
        view.currentPosition = 0;
        view.previousPosition = 1;
        viewPages[0].selectedType = view.selectedTabId = view.tabs.get(0).id;
        viewPages[1].selectedType = view.previousId = view.tabs.get(1).id;
        if (scenario.startsWith("rebuild-")) {
            view.setIsEditing(false);
            view.selectTabWithStableId(520);
            viewPages[0].selectedType = view.getCurrentTabId();
            int expected = 20;
            switch (scenario) {
                case "rebuild-remove-before" -> active.set(0, 20, 30);
                case "rebuild-reorder" -> active.set(20, 0, 10, 30);
                case "rebuild-new-objects" -> {
                    active.set(0, 30, 10, 20);
                    for (var filter : active.dialogFilters) filter.localId += 1000;
                }
                case "rebuild-removed" -> { active.set(0, 10); expected = 10; }
                case "rebuild-hidden" -> active.set(0, 10, 20, 30);
                case "rebuild-startup", "rebuild-hidden-startup" -> {
                    startupFolderApplied = false;
                    StartupFolder.index = 3;
                    expected = 30;
                    view.showAllChatsTab = scenario.equals("rebuild-startup");
                }
            }
            rebuild();
            assert view.selectedTabId == viewPages[0].selectedType;
            assert view.getTab(view.currentPosition).filterId == expected : view.getTab(view.currentPosition).filterId;
            assert active.dialogFilters.get(view.selectedTabId).id == expected;
            return;
        }
        if (restore) {
            if (scenario.equals("restore-other-account")) UserConfig.selectedAccount = 1;
            view.adapter.moveElementToStart(2);
            assert active.ids().equals(List.of(0, 10, 20, 30)) : active.ids();
            assert other.ids().equals(List.of(0, 70, 80, 90));
            if (scenario.equals("restore-default")) assert view.tabs.get(0).isDefault;
            if (scenario.equals("restore-selected")) assert view.currentPosition == 1 && view.selectedTabId == 1 && viewPages[0].selectedType == 1;
            if (scenario.equals("restore-previous")) assert view.previousPosition == 2 && view.previousId == 2 && viewPages[1].selectedType == 2;
            return;
        }
        if (scenario.startsWith("open-")) {
            int id = scenario.equals("open-default") ? 0 : scenario.equals("open-already-selected") ? 10 : 20;
            scrollToFolder(id);
            assert view.scrolled == (id == 10 ? -1 : id) : view.scrolled;
            return;
        }
        if (scenario.equals("reset-stable")) {
            view.removeTabs();
            assert view.getStableId(1) == -1;
            return;
        }
        if (scenario.equals("list-shrank")) active.set(0, 10);
        if (scenario.equals("folder-replaced")) active.set(0, 40, 20, 30);
        if (scenario.equals("undo")) active.frozenDialogFilters = new ArrayList<>(active.dialogFilters);
        if (scenario.equals("owner-replaced")) UserConfig.slots[0].owner++;
        if (scenario.equals("switch-account")) UserConfig.selectedAccount = 1;
        int first = scenario.equals("temporarily-visible") ? 1 : 0;
        int last = scenario.equals("default-absent") || first == 1 ? view.tabs.size() - 1 : 1;
        List<Integer> before = active.ids();
        view.adapter.swapElements(first, last);
        if (scenario.equals("owner-before-save")) {
            UserConfig.slots[0].owner++;
            active.set(0, 15, 25);
            view.setIsEditing(false);
            assert ConnectionsManager.sent == -1 && MessagesStorage.saved == -1;
            return;
        }
        if (scenario.equals("save-after-switch")) UserConfig.selectedAccount = 1;
        view.setIsEditing(false);
        if (List.of("list-shrank", "folder-replaced", "undo", "owner-replaced").contains(scenario)) {
            assert active.ids().equals(before) && MessagesStorage.saved == -1 && ConnectionsManager.sent == -1;
            return;
        }
        List<Integer> expected = switch (scenario) {
            case "default-in-middle" -> List.of(20, 0, 10, 30);
            case "default-absent" -> List.of(30, 20, 10);
            case "temporarily-visible" -> List.of(0, 30, 20, 10);
            default -> List.of(0, 20, 10, 30);
        };
        assert active.ids().equals(expected) : active.ids();
        assert other.ids().equals(List.of(0, 70, 80, 90)) : other.ids();
        assert MessagesStorage.saved == 0 && ConnectionsManager.sent == 0 && active.locked && !other.locked;
        assert ConnectionsManager.order.equals(expected) : ConnectionsManager.order;
        assert view.selectedTabId == viewPages[0].selectedType;
        for (int i = 0; i < view.tabs.size(); i++) {
            var tab = view.tabs.get(i);
            assert active.dialogFilters.get(tab.id).id == tab.filterId;
            assert view.getStableId(i) == (tab.isDefault ? 0 : tab.filterId + 500);
        }
    }
    static int cases;

    static void checkOrders(int[] ids, int start) {
        if (start < ids.length) {
            for (int i = start; i < ids.length; i++) {
                int item = ids[i]; ids[i] = ids[start]; ids[start] = item;
                checkOrders(ids, start + 1);
                ids[start] = ids[i]; ids[i] = item;
            }
            return;
        }
        for (boolean show : new boolean[]{true, false}) {
            List<Integer> visible = Arrays.stream(ids).filter(id -> show || id != 0).boxed().toList();
            for (int selected = 0; selected < visible.size(); ++selected) {
                for (int from = 0; from < visible.size(); ++from) {
                    for (int to = 0; to < visible.size(); ++to) {
                        if (from == to) continue;
                        var test = new FolderTabsTest();
                        var controller = test.getMessagesController();
                        controller.set(ids);
                        var view = test.filterTabsView;
                        view.toggleAllTabs(show);
                        view.setIsEditing(true);
                        int expected = visible.get(selected);
                        view.currentPosition = selected;
                        view.selectedTabId = test.viewPages[0].selectedType = view.tabs.get(selected).id;
                        List<Integer> order = new ArrayList<>(controller.ids());
                        Collections.swap(order, order.indexOf(visible.get(from)), order.indexOf(visible.get(to)));
                        UserConfig.selectedAccount = 1;
                        ConnectionsManager.order = null;
                        view.adapter.swapElements(from, to);
                        view.setIsEditing(false);
                        assert order.equals(ConnectionsManager.order) && order.equals(controller.ids()) : order;
                        assert view.getCurrentFilterId() == expected && order.get(test.viewPages[0].selectedType) == expected;
                        test.rebuild();
                        assert view.getCurrentFilterId() == expected && order.get(test.viewPages[0].selectedType) == expected;
                        view.setIsEditing(true);
                        view.adapter.swapElements(to, from);
                        view.setIsEditing(false);
                        assert Arrays.equals(ids, ConnectionsManager.order.stream().mapToInt(Integer::intValue).toArray());
                        cases++;
                    }
                }
            }
        }
    }

    public static void main(String[] args) {
        if (args[0].equals("permutations")) {
            checkOrders(new int[]{0, 5, 101, 32}, 0);
            assert cases == 1584 : cases;
        } else new FolderTabsTest().exercise(args[0]);
    }
}
