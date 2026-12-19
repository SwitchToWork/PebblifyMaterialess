package app.exteraless.contacts;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.content.ContentResolver;
import android.database.Cursor;
import android.os.Bundle;
import android.os.UserManager;
import android.provider.ContactsContract;
import android.text.TextUtils;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;

import java.util.HashSet;

import tw.nekomimi.nekogram.NekoConfig;
import tw.nekomimi.nekogram.helpers.PasscodeHelper;

/** Android account names are labels. Only the stored Telegram owner survives a rename. */
public final class SystemContacts {
    private static final String OWNER = "materialless.contactOwner";
    private static final String AMBIGUOUS = "ambiguous";
    public static final String MIME = "vnd.android.cursor.item/vnd." + BuildConfig.APPLICATION_ID + ".android.";

    private SystemContacts() {}

    public static long owner(int slot) {
        long id = UserConfig.getInstance(slot).getClientUserId();
        return id != 0 && ConnectionsManager.getInstance(slot).isTestBackend() ? -id : id;
    }

    public static boolean enabled(int slot) {
        return !NekoConfig.disableSystemAccount.Bool() && !PasscodeHelper.isAccountHidden(slot);
    }

    private static boolean ready() {
        UserManager users = ApplicationLoader.applicationContext.getSystemService(UserManager.class);
        if (users == null || !users.isUserUnlocked()) return false;
        for (int i = 0; i < UserConfig.MAX_ACCOUNT_COUNT; i++) {
            if (!UserConfig.getInstance(i).isConfigLoaded()) return false;
        }
        return true;
    }

    // Old builds used both decimal IDs and display names. Count hidden profiles too, so
    // hiding one of two namesakes can never transfer its contacts to the visible one.
    private static int findOwner(String key, String name) {
        int result = -1;
        for (int i = 0; i < UserConfig.MAX_ACCOUNT_COUNT; i++) {
            TLRPC.User user = UserConfig.getInstance(i).getCurrentUser();
            if (user == null) continue;
            boolean matches = key != null ? key.equals(Long.toString(owner(i)))
                    : name.equals(Long.toString(user.id))
                    || name.equals(ContactsController.formatName(user.first_name, user.last_name))
                    || name.equals(ContactsController.formatName(user.last_name, user.first_name));
            if (matches) {
                if (result != -1) return -2;
                result = i;
            }
        }
        return result;
    }

    /** Android 17 omits account columns from Data. The raw row also ties the peer to this account. */
    public static int resolve(Cursor action, long peer) {
        int id = action.getColumnIndex(ContactsContract.Data.RAW_CONTACT_ID);
        if (id < 0 || peer <= 0 || NekoConfig.disableSystemAccount.Bool()) return -1;
        ContentResolver resolver = ApplicationLoader.applicationContext.getContentResolver();
        try (Cursor raw = resolver.query(ContactsContract.RawContacts.CONTENT_URI,
                new String[]{ContactsContract.RawContacts.ACCOUNT_NAME, ContactsContract.RawContacts.ACCOUNT_TYPE},
                ContactsContract.RawContacts._ID + "=? AND " + ContactsContract.RawContacts.SYNC2 + "=? AND "
                        + ContactsContract.RawContacts.DELETED + "=0",
                new String[]{Long.toString(action.getLong(id)), Long.toString(peer)}, null)) {
            if (raw != null && raw.moveToFirst()) return resolve(raw.getString(0), raw.getString(1));
        } catch (Exception e) {
            FileLog.e(e);
        }
        return -1;
    }

    public static int resolve(String name, String type) {
        if (!BuildConfig.APPLICATION_ID.equals(type) || TextUtils.isEmpty(name) || NekoConfig.disableSystemAccount.Bool()) return -1;
        try {
            if (!ready()) return -1;
            AccountManager manager = AccountManager.get(ApplicationLoader.applicationContext);
            for (Account account : manager.getAccountsByType(type)) {
                if (!account.name.equals(name)) continue;
                int slot = findOwner(manager.getUserData(account, OWNER), name);
                return slot >= 0 && enabled(slot) ? slot : -1;
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        return -1;
    }

    /** Called on the global queue. A slot of -1 only removes obsolete accounts. */
    public static Account reconcile(int slot) {
        try {
            if (!ready()) return null;
            AccountManager manager = AccountManager.get(ApplicationLoader.applicationContext);
            Account[] accounts = manager.getAccountsByType(BuildConfig.APPLICATION_ID);
            HashSet<String> names = new HashSet<>();
            Account selected = null;
            for (Account account : accounts) {
                names.add(account.name);
                if (NekoConfig.disableSystemAccount.Bool()) {
                    manager.removeAccountExplicitly(account);
                    continue;
                }
                String key = manager.getUserData(account, OWNER);
                if (AMBIGUOUS.equals(key)) continue;
                int match = findOwner(key, account.name);
                if (match == -2) {
                    // Keep unassigned rows separate even after one namesake signs out.
                    if (key == null) manager.setUserData(account, OWNER, AMBIGUOUS);
                    continue;
                }
                if (match < 0 || !enabled(match)) {
                    manager.removeAccountExplicitly(account);
                    continue;
                }
                if (key == null) {
                    key = Long.toString(owner(match));
                    manager.setUserData(account, OWNER, key);
                    if (!key.equals(manager.getUserData(account, OWNER))) return null;
                }
                if (match == slot) selected = account;
            }
            if (slot < 0 || !enabled(slot)) return null;
            TLRPC.User user = UserConfig.getInstance(slot).getCurrentUser();
            if (user == null || selected != null) return selected;
            String base = ContactsController.formatName(user.first_name, user.last_name);
            if (TextUtils.isEmpty(base)) base = Long.toString(user.id);
            String name = base;
            for (int suffix = 2; names.contains(name); suffix++) name = base + " (" + suffix + ")";
            Account account = new Account(name, BuildConfig.APPLICATION_ID);
            Bundle data = new Bundle();
            data.putString(OWNER, Long.toString(owner(slot)));
            return manager.addAccountExplicitly(account, "", data) ? account : null;
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }
}
