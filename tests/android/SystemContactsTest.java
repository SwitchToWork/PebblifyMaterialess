import java.sql.*;
import java.util.*;
import java.util.function.BiConsumer;

/** The extracted app methods share a real in-memory SQLite database and controlled queues. */
public class SystemContactsTest {
    static final String TYPE = "APPLICATION_PACKAGE";
    static final String MIME = "vnd.android.cursor.item/vnd." + TYPE + ".android.";
    static final long OWNER = 5_000_000_017L, PEER = 9_000_000_008L;
    static final Queue main = new Queue(), storageQueue = new Queue();
    static final AccountManager manager = new AccountManager();
    static final ContentResolver book = new ContentResolver();
    static final UserConfig[] profiles = {new UserConfig(), new UserConfig(), new UserConfig()};
    static final ConnectionsManager[] network = {new ConnectionsManager(), new ConnectionsManager(), new ConnectionsManager()};
    static final SharedPreferences[] prefs = {new SharedPreferences(), new SharedPreferences(), new SharedPreferences()};
    static final MessagesStorage cache = new MessagesStorage();
    static final TLRPC.User peer = new TLRPC.User(PEER, "Sam", "West");
    static Connection db;
    static boolean disabled, locked, localDialog;
    static int order = 1, finished, switched = -1, closed = -1;

    static class Queue extends ArrayDeque<Runnable> {
        boolean postRunnable(Runnable task) { return add(task); }
        void drain() { while (!isEmpty()) remove().run(); }
    }
    static void drain() {
        for (int i = 0; i < 10; i++) {
            Utilities.globalQueue.drain(); main.drain(); Utilities.phoneBookQueue.drain(); storageQueue.drain();
            if (Utilities.globalQueue.isEmpty() && main.isEmpty() && Utilities.phoneBookQueue.isEmpty()) return;
        }
        throw new AssertionError("queues did not settle");
    }
    static class Utilities {
        static final Queue globalQueue = new Queue(), phoneBookQueue = new Queue();
        // PARSE
    }
    static class AndroidUtilities { static void runOnUIThread(Runnable task) { main.add(task); } }
    static class BuildConfig { static final String APPLICATION_ID = TYPE; }
    static class Build { static class VERSION { static int SDK_INT = 37; } }
    static class NekoConfig {
        static final NekoConfig disableSystemAccount = new NekoConfig(), nameOrder = new NekoConfig();
        boolean Bool() { return disabled; }
        int Int() { return order; }
    }
    static class PasscodeHelper { static boolean isAccountHidden(int i) { return profiles[i].hidden; } }
    static class MessageHelper { static String zalgoFilter(String s) { return s; } }
    static class TextUtils {
        static boolean isEmpty(String s) { return s == null || s.isEmpty(); }
        static boolean equals(String a, String b) { return Objects.equals(a, b); }
        static String join(String sep, List<?> list) { return String.join(sep, list.stream().map(Object::toString).toList()); }
    }
    static class FileLog {
        static void e(Throwable error, boolean... flags) {
            if (!(error instanceof ExpectedFailure)) throw new AssertionError(error);
        }
        static void d(String message) {}
    }
    static class ExpectedFailure extends RuntimeException {}
    static class R { static class string { static int ContactShortcutMessage, ContactShortcutVoiceCall, ContactShortcutVideoCall, DeletedFromYourContacts; } }
    static class LocaleController { static String formatString(String key, int id, Object value) { return key; } }
    static class Bulletin { static int TYPE_ERROR; }
    static class NotificationCenter {
        static final int closeChats = 1, contactsDidLoad = 2, updateInterfaces = 3, showBulletin = 4;
        int slot;
        static NotificationCenter getInstance(int i) { var c = new NotificationCenter(); c.slot = i; return c; }
        static NotificationCenter getGlobalInstance() { return getInstance(0); }
        void postNotificationName(int what, Object... args) { if (what == closeChats) closed = slot; }
    }
    static class TLRPC {
        static class User {
            long id; String first_name, last_name, phone = "00778"; boolean contact = true;
            User(long id, String first, String last) { this.id = id; first_name = first; last_name = last; }
        }
        static class TL_contact { long user_id; boolean mutual; }
        static class InputUser {}
        static class Updates {}
        static class TL_contacts_deleteContacts { final List<InputUser> id = new ArrayList<>(); }
    }
    static class UserConfig {
        static final int MAX_ACCOUNT_COUNT = 3;
        TLRPC.User user;
        boolean hidden, loaded = true;
        static UserConfig getInstance(int i) { return profiles[i]; }
        boolean isClientActivated() { return user != null; }
        boolean isConfigLoaded() { return loaded; }
        long getClientUserId() { return user == null ? 0 : user.id; }
        TLRPC.User getCurrentUser() { return user; }
    }
    static class ConnectionsManager {
        boolean test;
        BiConsumer<Object, Object> callback;
        static ConnectionsManager getInstance(int i) { return network[i]; }
        boolean isTestBackend() { return test; }
        void sendRequest(Object req, BiConsumer<Object, Object> cb) { callback = cb; }
        void finish(boolean ok) { callback.accept(new TLRPC.Updates(), ok ? null : new Object()); }
    }
    static class MessagesController {
        static int UPDATE_MASK_NAME;
        static SharedPreferences getMainSettings(int i) { return prefs[i]; }
        TLRPC.User getUser(long id) { return id == PEER ? peer : new TLRPC.User(id, "Another", "Peer"); }
        TLRPC.InputUser getInputUser(Object id) { return new TLRPC.InputUser(); }
        void processUpdates(TLRPC.Updates updates, boolean state) {}
        MessagesController getStoriesController() { return this; }
        void removeContact(long id) {}
    }
    static class SharedPreferences {
        boolean updated = true;
        boolean getBoolean(String key, boolean fallback) { return updated; }
        SharedPreferences edit() { return this; }
        SharedPreferences putBoolean(String key, boolean value) { updated = value; return this; }
        boolean commit() { return true; }
        void apply() {}
    }
    static class ApplicationLoader { static Context applicationContext = new Context(); }
    static class Context {
        ContentResolver getContentResolver() { return book; }
        UserManager getSystemService(Class<UserManager> type) { return new UserManager(); }
    }
    static class UserManager { boolean isUserUnlocked() { return !locked; } }
    static class Bundle extends HashMap<String,String> { void putString(String key, String value) { put(key, value); } }
    static class Account {
        final String name, type;
        Account(String name, String type) {
            if (TextUtils.isEmpty(name)) throw new IllegalArgumentException();
            this.name = name; this.type = type;
        }
        public int hashCode() { return Objects.hash(name, type); }
        public boolean equals(Object o) { return o instanceof Account a && name.equals(a.name) && type.equals(a.type); }
    }
    static class AccountManager {
        final Map<Account, Bundle> data = new LinkedHashMap<>();
        boolean deny, fail, dropMetadata;
        static AccountManager get(Context context) { return manager; }
        Account[] getAccountsByType(String type) { return data.keySet().stream().filter(a -> a.type.equals(type)).toArray(Account[]::new); }
        String getUserData(Account a, String key) { return data.getOrDefault(a, new Bundle()).get(key); }
        void setUserData(Account a, String key, String value) { if (!dropMetadata) data.get(a).put(key, value); }
        boolean addAccountExplicitly(Account a, String password, Bundle bundle) {
            if (fail) throw new ExpectedFailure();
            return !deny && data.putIfAbsent(a, bundle == null ? new Bundle() : bundle) == null;
        }
        boolean removeAccountExplicitly(Account a) {
            if (data.remove(a) == null) return false;
            execute("DELETE FROM raw WHERE account_name=? AND account_type=?", a.name, a.type);
            return true;
        }
        void removeAccount(Account a, Object cb, Object handler) { removeAccountExplicitly(a); }
        Account legacy(String name) { Account a = new Account(name, TYPE); data.put(a, new Bundle()); return a; }
        boolean has(String name) { return data.containsKey(new Account(name, TYPE)); }
        String first() { return data.keySet().iterator().next().name; }
    }

    static class LongSparseArray<T> extends LinkedHashMap<Long, T> {
        int indexOfKey(long key) { return containsKey(key) ? 0 : -1; }
        long keyAt(int i) { return new ArrayList<>(keySet()).get(i); }
        T valueAt(int i) { return new ArrayList<>(values()).get(i); }
    }
    static class Uri {
        final String table;
        final Map<String,String> params = new HashMap<>();
        Uri(String table) { this.table = table; }
        Uri buildUpon() { return new Uri(table); }
        Uri appendQueryParameter(String key, String value) { params.put(key, value); return this; }
        Uri build() { return this; }
        String getLastPathSegment() { return table; }
    }
    static class BaseColumns { static final String _ID = "_id"; }
    static class ContactsContract {
        static final String AUTHORITY = "com.android.contacts", CALLER_IS_SYNCADAPTER = "sync_adapter";
        static class RawContacts extends BaseColumns {
            static final Uri CONTENT_URI = new Uri("raw");
            static final String ACCOUNT_NAME = "account_name", ACCOUNT_TYPE = "account_type", SYNC1 = "sync1", SYNC2 = "sync2", DELETED = "deleted";
        }
        static class Data {
            static final Uri CONTENT_URI = new Uri("data");
            static final String RAW_CONTACT_ID = "raw_contact_id", MIMETYPE = "mimetype", DATA1 = "data1", DATA2 = "data2", DATA3 = "data3", DATA4 = "data4", DATA5 = "data5";
        }
        static class CommonDataKinds {
            static class StructuredName extends Data { static final String GIVEN_NAME = DATA2, FAMILY_NAME = DATA3, CONTENT_ITEM_TYPE = "name"; }
        }
    }
    static class ContentProviderResult { Uri uri; }
    static class ContentProviderOperation {
        final Map<String, Object> values = new LinkedHashMap<>();
        Uri uri; String selection; String[] args; int back = -1;
        static Builder newInsert(Uri uri) { return new Builder(uri); }
        static Builder newDelete(Uri uri) { return new Builder(uri); }
        static class Builder {
            final ContentProviderOperation op = new ContentProviderOperation();
            Builder(Uri uri) { op.uri = uri; }
            Builder withValue(String key, Object value) { op.values.put(key, value); return this; }
            Builder withSelection(String sql, String[] args) { op.selection = sql; op.args = args; return this; }
            Builder withValueBackReference(String key, int index) { op.back = index; return this; }
            ContentProviderOperation build() { return op; }
        }
    }
    static class ContentResolver {
        boolean failBatch, failQuery;
        Runnable afterQuery;
        Cursor query(Uri uri, String[] columns, String where, String[] args, String order) {
            if (failQuery) return null;
            Cursor cursor = select("SELECT " + String.join(",", columns) + " FROM " + uri.table + " WHERE " + where
                    + (order == null ? "" : " ORDER BY " + order), (Object[]) args);
            if (afterQuery != null) afterQuery.run();
            return cursor;
        }
        int delete(Uri uri, String where, String[] args) {
            List<Object> values = new ArrayList<>();
            if (args != null) Collections.addAll(values, args);
            for (String key : List.of("account_name", "account_type")) {
                if (uri.params.containsKey(key)) { where += " AND " + key + "=?"; values.add(uri.params.get(key)); }
            }
            return execute("DELETE FROM " + uri.table + " WHERE " + where, values.toArray());
        }
        ContentProviderResult[] applyBatch(String authority, ArrayList<ContentProviderOperation> ops) throws Exception {
            assert ops.size() <= 500 && ContactsContract.AUTHORITY.equals(authority);
            ContentProviderResult[] result = new ContentProviderResult[ops.size()];
            db.setAutoCommit(false);
            try {
                int i = 0;
                for (var op : ops) {
                    result[i] = new ContentProviderResult();
                    if (op.selection != null) delete(op.uri, op.selection, op.args);
                    else {
                        if (failBatch) throw new ExpectedFailure();
                        if (op.back >= 0) op.values.put("raw_contact_id", result[op.back].uri.table);
                        execute("INSERT INTO " + op.uri.table + " (" + String.join(",", op.values.keySet()) + ") VALUES ("
                                + String.join(",", Collections.nCopies(op.values.size(), "?")) + ")", op.values.values().toArray());
                        result[i].uri = new Uri("" + number("SELECT last_insert_rowid()"));
                    }
                    i++;
                }
                db.commit();
                return result;
            } finally { db.rollback(); db.setAutoCommit(true); }
        }
    }
    static PreparedStatement prepare(String sql, Object... args) throws SQLException {
        PreparedStatement statement = db.prepareStatement(sql);
        if (args != null) for (int i = 0; i < args.length; i++) statement.setObject(i + 1, args[i]);
        return statement;
    }
    static int execute(String sql, Object... args) {
        try (var statement = prepare(sql, args)) { return statement.executeUpdate(); }
        catch (SQLException e) { throw new AssertionError(sql, e); }
    }
    static SQLiteCursor select(String sql, Object... args) {
        try (var statement = prepare(sql, args); var result = statement.executeQuery()) {
            SQLiteCursor cursor = new SQLiteCursor();
            var meta = result.getMetaData();
            for (int i = 1; i <= meta.getColumnCount(); i++) cursor.columns.add(meta.getColumnLabel(i));
            while (result.next()) {
                Object[] row = new Object[cursor.columns.size()];
                for (int i = 0; i < row.length; i++) row[i] = result.getObject(i + 1);
                cursor.rows.add(row);
            }
            return cursor;
        } catch (SQLException e) { throw new AssertionError(sql, e); }
    }
    static long number(String sql, Object... args) {
        Cursor cursor = select(sql, args);
        if (!cursor.moveToFirst()) throw new AssertionError(sql);
        return cursor.getLong(0);
    }
    static class Cursor implements AutoCloseable {
        final List<String> columns = new ArrayList<>();
        final List<Object[]> rows = new ArrayList<>();
        int pos = -1;
        int getColumnIndex(String key) { return columns.indexOf(key); }
        boolean moveToNext() { return ++pos < rows.size(); }
        boolean moveToFirst() { pos = 0; return !rows.isEmpty(); }
        String getString(int i) { return Objects.toString(rows.get(pos)[i], null); }
        long getLong(int i) { String s = getString(i); return s == null ? 0 : Long.parseLong(s); }
        int getInt(int i) { return (int) getLong(i); }
        public void close() {}
    }
    static class SQLiteCursor extends Cursor {
        boolean next() { return moveToNext(); }
        int intValue(int i) { return getInt(i); }
        long longValue(int i) { return getLong(i); }
        void dispose() {}
    }
    static class SQLitePreparedStatement {
        final String sql;
        final ArrayList<Object> args = new ArrayList<>();
        SQLitePreparedStatement(String sql) { this.sql = sql; }
        void requery() { args.clear(); }
        void bindString(int i, String s) { args.add(i - 1, s); }
        void bindLong(int i, long v) { args.add(i - 1, v); }
        void bindInteger(int i, int v) { args.add(i - 1, v); }
        void step() { execute(sql, args.toArray()); }
        SQLitePreparedStatement stepThis() { step(); return this; }
        void dispose() {}
    }
    static class MessagesStorage {
        final MessagesStorage database = this;
        static MessagesStorage getInstance(int i) { return cache; }
        boolean containsLocalDialog(long id) { return localDialog; }
        void checkSQLException(Exception e) { throw new AssertionError(e); }
        void putCachedPhoneBook(Map<?,?> map, boolean migrate, boolean delete) {}
        void getUsersInternal(List<Long> ids, List<TLRPC.User> users) {}
        SQLiteCursor queryFinalized(String sql) { return select(sql); }
        SQLitePreparedStatement executeFast(String sql) { return new SQLitePreparedStatement(sql); }
        void beginTransaction() {}
        void commitTransaction() {}
        ContactsController getContactsController() { return a; }
        UserConfig getUserConfig() { return profiles[0]; }
        // STORAGE
    }
    // ACCOUNT_HELPER
    static class ContactsController {
        static final ContactsController[] Instance = new ContactsController[3];
        final int currentAccount;
        int reads, reloads, completedRequestsCount;
        boolean ignoreChanges, migratingContacts, contactsSyncInProgress, contactsLoaded, loadingContacts, contactsBookLoaded, doneLoadingContacts;
        final Object observerLock = new Object();
        String lastContactsVersions;
        final ArrayList<TLRPC.TL_contact> contacts = new ArrayList<>();
        final Map<Long, TLRPC.TL_contact> contactsDict = new HashMap<>();
        static class Contact { ArrayList<String> shortPhones = new ArrayList<>(); ArrayList<Integer> phoneDeleted = new ArrayList<>(); }
        final Map<String, Contact> contactsBookSPhones = new HashMap<>();
        final List<Object> contactsBook = new ArrayList<>(), phoneBookContacts = new ArrayList<>(), usersSectionsDict = new ArrayList<>(),
                usersMutualSectionsDict = new ArrayList<>(), sortedUsersSectionsArray = new ArrayList<>(), phoneBookSectionsDict = new ArrayList<>(),
                phoneBookSectionsArray = new ArrayList<>(), phoneBookByShortPhones = new ArrayList<>(), delayedContactsUpdate = new ArrayList<>(),
                sortedUsersMutualSectionsArray = new ArrayList<>(), contactsByPhone = new ArrayList<>(), contactsByShortPhone = new ArrayList<>();
        ContactsController(int i) { currentAccount = i; Instance[i] = this; }
        static ContactsController getInstance(int i) { return Instance[i]; }
        UserConfig getUserConfig() { return profiles[currentAccount]; }
        ConnectionsManager getConnectionsManager() { return network[currentAccount]; }
        MessagesController getMessagesController() { return new MessagesController(); }
        NotificationCenter getNotificationCenter() { return NotificationCenter.getInstance(currentAccount); }
        MessagesStorage getMessagesStorage() { return cache; }
        boolean hasContactsPermission() { return true; }
        boolean hasContactsWritePermission() { return true; }
        void readContacts() { reads++; }
        void loadContacts(boolean fromCache, long hash) { reloads++; }
        void processLoadedContacts(List<TLRPC.TL_contact> items, List<TLRPC.User> users, int from) { contacts.addAll(items); }
        void resetImportedContacts() {}
        void buildContactsSectionsArrays(boolean sort) {}
        void add(long id) {
            TLRPC.TL_contact contact = new TLRPC.TL_contact(); contact.user_id = id; contact.mutual = true;
            contacts.add(contact); contactsDict.put(id, contact);
        }
        // CONTROLLER
    }
    static ContactsController a = new ContactsController(0), b = new ContactsController(1);
    static void switchToAccount(int slot, boolean reset) { switched = slot; }
    static void route(String name, String type, String kind, long uid, int expected) {
        execute("INSERT INTO raw(account_name,account_type,sync2) VALUES(?,?,?)", name, type, uid);
        Cursor cursor = select("SELECT last_insert_rowid() raw_contact_id, ? mimetype, ? data4", MIME + kind, uid);
        int[] intentAccount = {0};
        long push_user_id = 0;
        boolean audioCallUser = false, videoCallUser = false;
        // ROUTE
        assert switched == expected && closed == expected : "switched=" + switched + ", closed=" + closed;
        assert push_user_id == (expected < 0 ? 0 : uid);
        assert audioCallUser == (expected >= 0 && kind.equals("call"));
        assert videoCallUser == (expected >= 0 && kind.equals("call.video"));
    }
    static void init(ContactsController... controllers) {
        for (var c : controllers) c.checkAppAccount();
        drain();
    }
    static void insert(String name, long id) { execute("INSERT INTO raw(account_type,account_name,sync2) VALUES(?,?,?)", TYPE, name, id); }
    static long rows(String name) { return number("SELECT COUNT(*) FROM raw WHERE account_name=? AND sync2=?", name, PEER); }
    static void replaceOwner() { profiles[0].user = new TLRPC.User(91, "New", "Owner"); }
    static void verify(String scenario) {
        profiles[0].user = new TLRPC.User(17, "Alex", "Lee");
        profiles[1].user = new TLRPC.User(OWNER, "Jo", "Kim");
        switch (scenario) {
            case "same-name", "test-server" -> {
                boolean test = scenario.equals("test-server");
                profiles[1].user = new TLRPC.User(test ? 17 : OWNER, "Alex", "Lee"); network[1].test = test;
                init(a, b);
                assert manager.data.size() == 2;
                assert a.addContactToPhoneBook(peer, true) > 0 && b.addContactToPhoneBook(peer, true) > 0;
                assert number("SELECT COUNT(DISTINCT account_name) FROM raw") == 2;
                Cursor cursor = select("SELECT account_name FROM raw ORDER BY _id");
                assert cursor.moveToNext(); String first = cursor.getString(0);
                assert cursor.moveToNext(); String second = cursor.getString(0);
                init(b, a);
                route(first, TYPE, "profile", PEER, 0); route(second, TYPE, "profile", PEER, 1);
            }
            case "rename", "name-order", "rename-restart" -> {
                init(a); String original = manager.first(); insert(original, PEER);
                if (scenario.equals("name-order")) order = 2;
                else profiles[0].user.first_name = "Renamed";
                if (scenario.equals("rename-restart")) a = new ContactsController(0);
                init(a);
                assert manager.data.size() == 1 && rows(original) == 1;
                route(original, TYPE, "profile", PEER, 0);
            }
            case "empty-name" -> { profiles[0].user.first_name = profiles[0].user.last_name = null; init(a); assert manager.data.size() == 1; }
            case "legacy-number", "legacy-reverse" -> {
                String old = scenario.equals("legacy-number") ? "" + OWNER : "Kim Jo";
                manager.legacy(old); insert(old, PEER); init(b);
                assert manager.has(old) && manager.data.size() == 1 && rows(old) == 1;
                profiles[1].user.first_name = "Later"; init(b); route(old, TYPE, "profile", PEER, 1);
            }
            case "legacy-conflict" -> {
                profiles[1].user = new TLRPC.User(OWNER, "Alex", "Lee"); manager.legacy("Alex Lee");
                init(a, b); a.addContactToPhoneBook(peer, true); b.addContactToPhoneBook(peer, true);
                assert rows("Alex Lee") == 0 && number("SELECT COUNT(DISTINCT account_name) FROM raw") == 2;
                profiles[1].user = null; b.deleteUnknownAppAccounts(); drain(); route("Alex Lee", TYPE, "profile", PEER, -1);
            }
            case "create-error", "create-denied" -> {
                manager.fail = scenario.equals("create-error"); manager.deny = true; init(a);
                assert a.reads == 1 && a.addContactToPhoneBook(peer, true) == -1 && number("SELECT COUNT(*) FROM raw") == 0;
            }
            case "locked", "incomplete" -> {
                locked = scenario.equals("locked"); profiles[2].loaded = locked; manager.legacy("Other"); init(a);
                assert manager.has("Other") && manager.data.size() == 1 && a.reads == 1;
            }
            case "disabled", "hidden" -> {
                disabled = scenario.equals("disabled"); profiles[0].hidden = !disabled; manager.legacy("Alex Lee"); init(a);
                assert a.reads == 1 && a.addContactToPhoneBook(peer, false) < 0 && manager.data.isEmpty();
            }
            case "disable-both", "reenable" -> {
                init(a, b); b.add(PEER); b.contactsLoaded = true;
                disabled = true; a.deleteUnknownAppAccounts(); drain();
                assert manager.data.isEmpty() && b.addContactToPhoneBook(peer, false) < 0;
                if (scenario.equals("reenable")) { disabled = false; init(a,b); assert rows("Jo Kim") == 1; }
            }
            case "logout" -> {
                init(a,b); profiles[0].user = null; a.deleteUnknownAppAccounts(); drain();
                assert manager.data.size() == 1 && manager.has("Jo Kim") && b.addContactToPhoneBook(peer, false) > 0;
            }
            case "route-long", "route-name", "route-audio", "route-video", "route-local" -> {
                String name = scenario.equals("route-name") ? "Jo Kim" : "" + OWNER;
                String kind = scenario.equals("route-video") ? "call.video" : scenario.equals("route-audio") ? "call" : "profile";
                localDialog = scenario.equals("route-local"); manager.legacy(name); route(name, TYPE, kind, PEER, 1);
            }
            case "route-numeric-name" -> { profiles[1].user.first_name = "Jo 17"; init(b); route(manager.first(), TYPE, "profile", PEER, 1); }
            case "route-ambiguous", "route-logged-out", "route-hidden", "route-disabled", "route-foreign", "route-missing", "route-zero", "route-wrong-kind" -> {
                String name = "Jo Kim";
                if (!scenario.equals("route-missing")) manager.legacy(name);
                if (scenario.equals("route-ambiguous")) profiles[0].user = new TLRPC.User(17, "Jo", "Kim");
                if (scenario.equals("route-logged-out")) profiles[1].user = null;
                profiles[1].hidden = scenario.equals("route-hidden"); disabled = scenario.equals("route-disabled"); localDialog = true;
                route(name, scenario.equals("route-foreign") ? "other" : TYPE, scenario.equals("route-wrong-kind") ? "other" : "call",
                        scenario.equals("route-zero") ? 0 : PEER, -1);
            }
            case "delete-disabled", "delete-numeric", "delete-named", "delete-stale", "delete-ui-stale", "delete-error" -> {
                disabled = scenario.equals("delete-disabled"); boolean numeric = scenario.equals("delete-numeric");
                String own = numeric ? "17" : "Alex Lee", other = numeric ? "" + OWNER : "Jo Kim";
                if (numeric) { manager.legacy(own); manager.legacy(other); }
                init(a,b); a.add(PEER); a.contactsBook.add("keep until success");
                if (!disabled) { insert(own, PEER); insert(other, PEER); }
                a.deleteAllContacts(() -> finished++);
                if (scenario.equals("delete-stale")) replaceOwner();
                network[0].finish(!scenario.equals("delete-error"));
                if (scenario.equals("delete-ui-stale")) replaceOwner();
                drain(); assert finished == 1;
                if (scenario.endsWith("stale") || scenario.endsWith("error")) {
                    assert a.reloads == 0 && a.contacts.size() == 1 && !a.contactsBook.isEmpty() && rows(own) == 1;
                } else {
                    assert a.reloads == 1 && a.contacts.isEmpty() && a.contactsBook.isEmpty();
                    if (disabled) assert manager.data.isEmpty();
                    else assert rows(own) == 0 && rows(other) == 1 && manager.has(other) && manager.data.size() == 2;
                }
            }
            case "shared-peer", "duplicates", "batch-duplicates" -> {
                init(a,b); a.add(PEER); insert("Jo Kim", PEER);
                if (scenario.equals("duplicates")) { insert("Alex Lee", PEER); insert("Alex Lee", PEER); }
                if (scenario.equals("batch-duplicates")) { for (int i = 1; i < 120; i++) a.add(i); a.add(PEER); }
                a.performWriteContactsToPhoneBook(); drain();
                assert rows("Jo Kim") == 1 && rows("Alex Lee") == 1;
                if (!scenario.equals("duplicates")) assert number("SELECT COUNT(*) FROM data WHERE data4=?", PEER) == 3;
            }
            case "failed-replace" -> {
                init(a); insert("Alex Lee", PEER); book.failBatch = true;
                assert a.addContactToPhoneBook(peer, true) < 0 && !a.ignoreChanges && rows("Alex Lee") == 1;
            }
            case "failed-migration", "migration-retry" -> {
                init(a); a.add(PEER); insert("Alex Lee", PEER); prefs[0].updated = false;
                book.failBatch = scenario.equals("failed-migration"); book.failQuery = !book.failBatch;
                a.performWriteContactsToPhoneBook(); drain(); assert !prefs[0].updated && rows("Alex Lee") == 1;
                book.failBatch = book.failQuery = false; a.performWriteContactsToPhoneBook(); drain();
                assert prefs[0].updated && rows("Alex Lee") == 1 && number("SELECT COUNT(*) FROM data WHERE data4=?", PEER) == 3;
            }
            case "late-write", "write-switch", "write-disabled" -> {
                init(a); a.add(PEER);
                if (scenario.equals("write-switch")) book.afterQuery = SystemContactsTest::replaceOwner;
                a.performWriteContactsToPhoneBook();
                if (scenario.equals("late-write")) replaceOwner();
                if (scenario.equals("write-disabled")) disabled = true;
                drain(); assert number("SELECT COUNT(*) FROM raw") == 0;
            }
            case "single-delete", "single-stale", "single-queued" -> {
                init(a,b); insert("Alex Lee", PEER); insert("Jo Kim", PEER); a.add(PEER);
                execute("INSERT INTO user_phones_v7 VALUES('a','+00778','00778',0)");
                a.deleteContact(new ArrayList<>(List.of(peer)), false);
                if (scenario.equals("single-stale")) replaceOwner();
                network[0].finish(true);
                if (scenario.equals("single-queued")) replaceOwner();
                drain(); assert rows("Jo Kim") == 1;
                if (scenario.equals("single-delete")) assert rows("Alex Lee") == 0 && number("SELECT deleted FROM user_phones_v7") == 1;
                else assert rows("Alex Lee") == 1 && a.contacts.size() == 1;
            }
            case "cache-long" -> {
                a.add(PEER); a.add((int) PEER); cache.putContacts(a.contacts, true); a.contacts.clear(); cache.getContacts(); drain();
                assert a.contacts.size() == 2 && a.contacts.stream().anyMatch(c -> c.user_id == PEER && c.mutual);
            }
            case "cache-mixed", "cache-deletes", "cache-leading-zero" -> {
                execute("INSERT INTO user_phones_v7 VALUES('a','+00778','00778',1),('b','+778','778',0),('c','+123','123',1)");
                boolean deletes = scenario.equals("cache-deletes"), zeros = scenario.equals("cache-leading-zero");
                cache.applyPhoneBookUpdates(deletes ? "" : zeros ? "00778" : "123", zeros ? "" : "778"); drain();
                assert number("SELECT deleted FROM user_phones_v7 WHERE key='a'") == (zeros ? 0 : 1);
                assert number("SELECT deleted FROM user_phones_v7 WHERE key='b'") == (zeros ? 0 : 1);
                assert number("SELECT deleted FROM user_phones_v7 WHERE key='c'") == (deletes || zeros ? 1 : 0);
            }
            default -> throw new AssertionError(scenario);
        }
    }
    public static void main(String[] args) throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            db = connection;
            // SCHEMA
            execute("PRAGMA foreign_keys=ON");
            execute("CREATE TABLE raw(_id INTEGER PRIMARY KEY AUTOINCREMENT,account_name TEXT,account_type TEXT,sync1 TEXT,sync2 INTEGER,deleted INTEGER DEFAULT 0)");
            execute("CREATE TABLE data(raw_contact_id INTEGER REFERENCES raw(_id) ON DELETE CASCADE,mimetype TEXT,data1 TEXT,data2 TEXT,data3 TEXT,data4 INTEGER,data5 TEXT)");
            verify(args[0]);
        }
    }
}
