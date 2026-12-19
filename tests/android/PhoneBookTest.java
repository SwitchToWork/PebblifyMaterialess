import android.accounts.Account;
import android.accounts.AccountManager;
import android.app.Activity;
import android.app.Instrumentation;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.BaseColumns;
import android.provider.ContactsContract;
import android.provider.ContactsContract.Data;
import android.provider.ContactsContract.RawContacts;
import android.text.TextUtils;
import android.util.LongSparseArray;
import java.util.*;

class ApplicationLoader { static Context applicationContext; }
class BuildConfig { static final String APPLICATION_ID = "APPLICATION_PACKAGE"; }
class BuildVars { static boolean LOGS_ENABLED = false; }
class FileLog {
    static void e(Throwable e, boolean... args) { throw new AssertionError(e); }
    static void d(String message) {}
}
class Utilities {
    static final Utilities globalQueue = new Utilities(), phoneBookQueue = new Utilities();
    boolean postRunnable(Runnable r) { r.run(); return true; }
}
class AndroidUtilities { static void runOnUIThread(Runnable r) { r.run(); } }
class MessageHelper { static String zalgoFilter(String s) { return s; } }
class LocaleController { static String formatString(String key, int id, Object value) { return key; } }
class R { static class string { static int ContactShortcutMessage, ContactShortcutVoiceCall, ContactShortcutVideoCall; } }
class NekoConfig {
    static final NekoConfig disableSystemAccount = new NekoConfig(), nameOrder = new NekoConfig();
    static boolean disabled;
    boolean Bool() { return disabled; }
    int Int() { return 1; }
}
class PasscodeHelper {
    static int hidden = -1;
    static boolean isAccountHidden(int i) { return i == hidden; }
}
class TLRPC {
    static class User {
        long id; String first_name, last_name = "Test", phone = "";
        User(long id, String first) { this.id = id; first_name = first; }
    }
    static class TL_contact { long user_id; }
}
class UserConfig {
    static final int MAX_ACCOUNT_COUNT = 2;
    static final UserConfig[] profiles = {new UserConfig(21), new UserConfig(5_000_000_017L)};
    TLRPC.User user;
    UserConfig(long id) { user = new TLRPC.User(id, "Materialless"); }
    static UserConfig getInstance(int i) { return profiles[i]; }
    boolean isConfigLoaded() { return true; }
    long getClientUserId() { return user == null ? 0 : user.id; }
    TLRPC.User getCurrentUser() { return user; }
}
class ConnectionsManager {
    static ConnectionsManager getInstance(int i) { return new ConnectionsManager(); }
    boolean isTestBackend() { return false; }
}
class MessagesController {
    static SharedPreferences getMainSettings(int i) { return ApplicationLoader.applicationContext.getSharedPreferences("prefs" + i, 0); }
    TLRPC.User getUser(long id) { return new TLRPC.User(id, "Sample"); }
}
class ContactsController {
    static final ContactsController[] Instance = new ContactsController[2];
    final int currentAccount;
    final Object observerLock = new Object();
    final ArrayList<TLRPC.TL_contact> contacts = new ArrayList<>();
    boolean contactsLoaded, ignoreChanges;
    ContactsController(int slot) { currentAccount = slot; Instance[slot] = this; }
    boolean hasContactsPermission() { return true; }
    boolean hasContactsWritePermission() { return true; }
    MessagesController getMessagesController() { return new MessagesController(); }
    void readContacts() {}
    Account account() { return currentSystemAccount(); }
    void write(long id) {
        TLRPC.TL_contact item = new TLRPC.TL_contact(); item.user_id = id; contacts.add(item);
        performWriteContactsToPhoneBook();
    }
    void clear() { deleteContactFromPhoneBook(account(), null); }
    static void queryPhones(ContentResolver resolver) {
        phoneAccountTypes(resolver);
        try (Cursor cursor = resolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, projectionPhones,
                Data.RAW_CONTACT_ID + "=?", new String[]{"-1"}, null)) {
            if (cursor == null || cursor.getCount() != 0) throw new AssertionError("phone query failed");
        }
    }
    // CONTROLLER
}

public class PhoneBookTest extends Instrumentation {
    int checked;
    ContentResolver resolver;
    static final long PEER = 9_000_000_008L;
    void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
        checked++;
    }
    int rows(Account account, boolean service) {
        try (Cursor cursor = resolver.query(RawContacts.CONTENT_URI, new String[]{RawContacts._ID},
                "account_type=? AND account_name=? AND deleted=0 AND sync2 " + (service ? "IS NULL" : "IS NOT NULL"),
                new String[]{account.type, account.name}, null)) { return cursor.getCount(); }
    }
    void checkActions(long raw, int slot) {
        HashSet<String> kinds = new HashSet<>();
        try (Cursor rows = resolver.query(Data.CONTENT_URI, null, "raw_contact_id=?", new String[]{Long.toString(raw)}, null)) {
            while (rows.moveToNext()) {
                String kind = rows.getString(rows.getColumnIndexOrThrow(Data.MIMETYPE));
                if (!kind.startsWith(SystemContacts.MIME)) continue;
                long id = rows.getLong(rows.getColumnIndexOrThrow(Data._ID));
                Uri uri = ContentUris.withAppendedId(Data.CONTENT_URI, id);
                try (Cursor action = resolver.query(uri, null, null, null, null)) {
                    check(action.moveToFirst(), "missing action");
                    check(action.getLong(action.getColumnIndexOrThrow(Data.DATA4)) == PEER, "lost 64-bit peer");
                    check(SystemContacts.resolve(action, PEER) == slot, "wrong owner for " + kind);
                    check(SystemContacts.resolve(action, PEER + 1) == -1, "unexpected peer for " + kind);
                    Intent intent = new Intent(Intent.ACTION_VIEW, uri).setPackage(BuildConfig.APPLICATION_ID);
                    var targets = getTargetContext().getPackageManager().queryIntentActivities(intent, 0);
                    String expected = kind.endsWith("profile") ? ".LaunchActivity" : ".CallsActivity";
                    check(targets.size() == 1 && targets.get(0).activityInfo.name.endsWith(expected), "no target for " + kind);
                }
                kinds.add(kind.substring(SystemContacts.MIME.length()));
            }
        }
        check(kinds.equals(Set.of("profile", "call", "call.video")), "unexpected actions " + kinds);
    }
    void runChecks() {
        Context context = ApplicationLoader.applicationContext = getTargetContext();
        resolver = context.getContentResolver();
        AccountManager am = AccountManager.get(context);
        String type = BuildConfig.APPLICATION_ID;
        check(am.getAccountsByType(type).length == 0, "test account type already in use");
        ContactsController a = new ContactsController(0), b = new ContactsController(1);
        try {
            a.checkAppAccount(); b.checkAppAccount();
            Account one = a.account(), two = b.account();
            check(one != null && two != null && !one.equals(two), "namesakes shared an account");
            check(am.getAccountsByType(type).length == 2, "missing Android account");
            TLRPC.User peer = new TLRPC.User(PEER, "Sample");
            long first = a.addContactToPhoneBook(peer, true);
            check(first > 0, "missing raw contact id");
            ContactsController.queryPhones(resolver);
            checkActions(first, 0);
            b.write(PEER); b.write(PEER);
            check(rows(one, false) == 1 && rows(two, false) == 1, "one contact per owner");
            long second = b.addContactToPhoneBook(peer, true);
            check(second > 0 && rows(two, false) == 1, "failed to replace row");
            UserConfig.profiles[1].user.first_name = "Renamed";
            b.checkAppAccount();
            check(two.equals(b.account()), "lost account on rename");
            checkActions(second, 1);
            a.createOrUpdateConnectionServiceContact(PEER, "Test", "Caller");
            a.createOrUpdateConnectionServiceContact(PEER + 1, "Second", "Caller");
            check(rows(one, true) == 1 && rows(two, true) == 0, "wrong call contact");
            a.clear();
            check(rows(one, false) == 0 && rows(two, false) == 1 && rows(one, true) == 1, "wrong clear scope");
            a.deleteConnectionServiceContact();
            check(rows(one, true) == 0, "call contact left behind");
            PasscodeHelper.hidden = 1; b.checkAppAccount();
            check(b.account() == null && SystemContacts.resolve(two.name, type) < 0, "hidden account");
            check(am.getAccountsByType(type).length == 1, "hidden account visible to Android");
            NekoConfig.disabled = true; a.deleteUnknownAppAccounts();
            check(am.getAccountsByType(type).length == 0, "disabled integration");
            NekoConfig.disabled = false; PasscodeHelper.hidden = -1;
            Account legacy = new Account("5000000017", type);
            check(am.addAccountExplicitly(legacy, "", null), "legacy account");
            b.checkAppAccount();
            check(legacy.equals(b.account()), "lost legacy account");
            UserConfig.profiles[1].user.first_name = "New name";
            check(SystemContacts.resolve(legacy.name, type) == 1, "lost migrated owner");
        } finally {
            for (Account account : am.getAccountsByType(type)) {
                resolver.delete(RawContacts.CONTENT_URI.buildUpon().appendQueryParameter(ContactsContract.CALLER_IS_SYNCADAPTER, "true").build(),
                        "account_type=? AND account_name=?", new String[]{type, account.name});
                am.removeAccountExplicitly(account);
            }
        }
    }
    @Override public void onCreate(Bundle args) { start(); }
    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            runChecks();
            result.putString("stream", checked + " Android contacts checks passed\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable e) {
            result.putString("stream", checked + " checks before failure\n" + android.util.Log.getStackTraceString(e));
            finish(Activity.RESULT_CANCELED, result);
        }
    }
}
