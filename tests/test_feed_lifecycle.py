"""Exercise production feed loading state without a network or Telegram login."""
import shutil
import subprocess
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "TMessagesProj/src/main/java"


def test_backfill_rejects_results_from_canceled_rounds(tmp_path):
    if not shutil.which("javac"):
        pytest.skip("JDK required")
    stubs = {
        "org/telegram/messenger/AndroidUtilities.java": """package org.telegram.messenger;
public class AndroidUtilities {public static final java.util.ArrayList<Runnable> tasks=new java.util.ArrayList<>();
public static void runOnUIThread(Runnable task,long delay){tasks.add(task);}}""",
        "org/telegram/messenger/MessagesController.java": """package org.telegram.messenger;
public class MessagesController {public static int lastGuid;
public static MessagesController getInstance(int account){return new MessagesController();}
public void loadMessages(long dialog,long a,boolean b,int count,int max,int c,boolean d,int e,int guid,
int f,int g,int h,long i,int j,int index,boolean k){lastGuid=guid;}}""",
        "org/telegram/tgnet/ConnectionsManager.java": """package org.telegram.tgnet;
public class ConnectionsManager {static int next;public static int generateClassGuid(){return ++next;}
public static ConnectionsManager getInstance(int account){return new ConnectionsManager();}public void cancelRequestsForGuid(int guid){}}""",
        "org/telegram/tgnet/TLRPC.java": """package org.telegram.tgnet;
public class TLRPC {public static class InputPeer {public long channel_id,chat_id;}
public static class TL_messages_getHistory {public InputPeer peer;}}""",
    }
    files = []
    for name, source in stubs.items():
        path = tmp_path / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(source, encoding="utf-8")
        files.append(path)
    subprocess.run(["javac", "-encoding", "UTF-8", "-d", str(tmp_path),
                    *(str(path) for path in files),
                    str(JAVA / "app/exteraless/feed/FeedBackfillCoordinator.java"),
                    str(ROOT / "tests/feed/BackfillRoundTest.java")], check=True)
    subprocess.run(["java", "-cp", str(tmp_path), "app.exteraless.feed.BackfillRoundTest"], check=True)


def test_request_destination_stays_ambiguous_after_mixed_channels(tmp_path):
    if not shutil.which("javac"):
        pytest.skip("JDK required")
    stubs = {
        "org/telegram/tgnet/TLObject.java": "package org.telegram.tgnet;public class TLObject {}",
        "org/telegram/tgnet/TLRPC.java": """package org.telegram.tgnet;public class TLRPC {
public static class InputPeer {public long dialog;public InputPeer(long id){dialog=id;}}
public static class InputChannel {public long channel_id;}
public static class TL_inputInvoiceMessage {}
public static class Request extends TLObject {public InputPeer peer=new InputPeer(-99);public java.util.ArrayList<Integer> id=new java.util.ArrayList<>();}
public static class ScalarRequest extends TLObject {public InputPeer peer=new InputPeer(-99);public int msg_id=100,top_msg_id=200,reply_msg_id=300;}}""",
        "org/telegram/messenger/DialogObject.java": """package org.telegram.messenger;public class DialogObject {
public static long getPeerDialogId(org.telegram.tgnet.TLRPC.InputPeer peer){return peer.dialog;}}""",
        "org/telegram/messenger/MessagesController.java": """package org.telegram.messenger;public class MessagesController {
public static MessagesController getInstance(int account){return new MessagesController();}
public org.telegram.tgnet.TLRPC.InputPeer getInputPeer(long dialog){return new org.telegram.tgnet.TLRPC.InputPeer(dialog);}
public org.telegram.tgnet.TLRPC.InputChannel getInputChannel(long channel){return null;}}""",
        "app/exteraless/feed/FeedController.java": """package app.exteraless.feed;public class FeedController {
public static FeedController peekInstance(int account){return new FeedController();}public boolean hasNoSyntheticIds(){return false;}
public long resolveRealDialogId(int id){return id==100||id==300?-10:id==200?-20:0;}
public int resolveRealMessageId(long dialog,int id){return id/100;}}""",
    }
    files = []
    for name, source in stubs.items():
        path = tmp_path / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(source, encoding="utf-8")
        files.append(path)
    subprocess.run(["javac", "-encoding", "UTF-8", "-d", str(tmp_path),
                    *(str(path) for path in files),
                    str(JAVA / "app/exteraless/feed/FeedRequestNormalizer.java"),
                    str(ROOT / "tests/feed/RequestDialogTest.java")], check=True)
    subprocess.run(["java", "-cp", str(tmp_path), "RequestDialogTest"], check=True)
