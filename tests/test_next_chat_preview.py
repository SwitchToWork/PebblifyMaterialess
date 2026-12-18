"""Regression coverage for the account used by pull-to-next navigation."""
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

from java_source import java_block

DRAWABLE = Path(__file__).resolve().parents[1] / "TMessagesProj/src/main/java/org/telegram/ui/ChatPullingDownDrawable.java"


@unittest.skipUnless(shutil.which("java"), "JDK required")
class NextChatPreviewTest(unittest.TestCase):
    def test_preview_selects_unread_channel_within_its_account(self):
        selector = java_block(DRAWABLE.read_text(), "static TLRPC.Dialog getNextUnreadDialog(int account,")
        harness = """
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

class NextChatPreviewTest {
    static class TLRPC {
        static class Chat {
            final boolean megagroup;
            final String restriction_reason;
            Chat(boolean megagroup, String restrictionReason) {
                this.megagroup = megagroup;
                restriction_reason = restrictionReason;
            }
        }
        static class Dialog {
            final long id;
            final int unread_count;
            Dialog(long id, int unreadCount) { this.id = id; unread_count = unreadCount; }
        }
    }

    static class DialogObject {
        static boolean isChannel(TLRPC.Dialog dialog) { return dialog.id < 0; }
    }

    static class MessagesController {
        record DialogFilter(int id, ArrayList<TLRPC.Dialog> dialogs) {}
        final Map<Long, TLRPC.Chat> chats = new LinkedHashMap<>();
        final Folders dialogsByFolder = new Folders();
        final Map<Integer, DialogFilter> dialogFiltersById = new LinkedHashMap<>();
        final ArrayList<DialogFilter> dialogFilters = new ArrayList<>();
        TLRPC.Chat getChat(long id) { return chats.get(id); }
        ArrayList<TLRPC.Dialog> getDialogs(int id) { return dialogsByFolder.rows.get(id); }
        boolean isPromoDialog(long id, boolean unused) { return id == -99; }
        String getRestrictionReason(String restriction) { return restriction; }
    }

    static class Folders {
        final Map<Integer, ArrayList<TLRPC.Dialog>> rows = new LinkedHashMap<>();
        int size() { return rows.size(); }
        int keyAt(int index) { return new ArrayList<>(rows.keySet()).get(index); }
    }

    static class AccountInstance {
        static final MessagesController[] accounts = {new MessagesController(), new MessagesController()};
        static AccountInstance getInstance(int account) { return new AccountInstance(account); }
        final int index;
        AccountInstance(int index) { this.index = index; }
        MessagesController getMessagesController() { return accounts[index]; }
    }

    // SELECTOR

    public static void main(String[] args) {
        MessagesController a = AccountInstance.accounts[0];
        MessagesController b = AccountInstance.accounts[1];
        TLRPC.Dialog foreign = new TLRPC.Dialog(-10, 5);
        TLRPC.Dialog current = new TLRPC.Dialog(-9, 3);
        TLRPC.Dialog next = new TLRPC.Dialog(-11, 4);
        TLRPC.Dialog read = new TLRPC.Dialog(-12, 0);
        TLRPC.Dialog group = new TLRPC.Dialog(-13, 1);
        TLRPC.Dialog restricted = new TLRPC.Dialog(-14, 1);
        a.chats.put(10L, new TLRPC.Chat(false, null));
        a.dialogsByFolder.rows.put(0, new ArrayList<>(List.of(foreign)));
        for (long id : new long[]{9, 11, 12}) b.chats.put(id, new TLRPC.Chat(false, null));
        b.chats.put(13L, new TLRPC.Chat(true, null));
        b.chats.put(14L, new TLRPC.Chat(false, "restricted"));
        b.dialogsByFolder.rows.put(0, new ArrayList<>(List.of(current, read, group, restricted)));
        b.dialogsByFolder.rows.put(1, new ArrayList<>(List.of(next)));
        int[] params = new int[3];
        assert getNextUnreadDialog(0, -9, 0, 0, true, params) == foreign;
        assert getNextUnreadDialog(1, -9, 0, 0, true, params) == next;
        assert params[0] == 1 && params[1] == 1 && params[2] == 0;
        assert getNextUnreadDialog(1, -9, 0, 0, false, params) == null;
        assert getNextUnreadDialog(1, -11, 1, 0, true, params) == current;
    }
}
"""
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "NextChatPreviewTest.java"
            path.write_text(harness.replace("// SELECTOR", selector))
            subprocess.run(["java", "-ea", str(path)], check=True)
