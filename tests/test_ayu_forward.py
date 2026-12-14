"""Exercise the production forward loader across dialog and account lifecycles."""
import shutil
import subprocess
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "TMessagesProj/src/main/java"


@pytest.fixture(scope="module")
def forward_classes(tmp_path_factory):
    if not shutil.which("javac"):
        pytest.skip("JDK required")
    output = tmp_path_factory.mktemp("ayu-forward")
    stubs = {
        "android/text/TextUtils.java": """package android.text;
public class TextUtils {public static boolean isEmpty(CharSequence s){return s==null||s.length()==0;}}""",
        "org/telegram/messenger/UserConfig.java": """package org.telegram.messenger;
public class UserConfig {
    public static int selectedAccount;
    public static final long[] users={100,200};
    final int account;
    UserConfig(int account){this.account=account;}
    public static UserConfig getInstance(int account){return new UserConfig(account);}
    public long getClientUserId(){return users[account];}
}""",
        "org/telegram/messenger/AndroidUtilities.java": """package org.telegram.messenger;
public class AndroidUtilities {public static int getPhotoSize(){return 100;}}""",
        "org/telegram/messenger/LocaleController.java": """package org.telegram.messenger;
public class LocaleController {
    public static String getString(int id){return "text";}
    public static String formatString(int id,Object...args){return java.util.Arrays.toString(args);}
}""",
        "org/telegram/messenger/R.java": """package org.telegram.messenger;
public class R {public static class string {
    public static int OEAyuForwardLoadingMedia=1,OEAyuForwardLoadingCount=2,Cancel=3,OEAyuForwardLoadFailed=4;
}}""",
        "org/telegram/messenger/MessageObject.java": """package org.telegram.messenger;
import org.telegram.tgnet.TLRPC;
public class MessageObject {
    public Object messageOwner=new Object(),photoThumbsObject=new Object();
    public java.util.ArrayList<TLRPC.PhotoSize> photoThumbs=new java.util.ArrayList<>();
    public final String name;
    public boolean exists;
    public final TLRPC.Document document;
    public MessageObject(String name){this.name=name;document=new TLRPC.Document(name);}
    public String getFileName(){return name;}
    public TLRPC.Document getDocument(){return document;}
    public boolean isSticker(){return false;} public boolean isAnimatedSticker(){return false;}
    public boolean isAnimatedEmoji(){return false;} public boolean isPhoto(){return false;}
    public boolean isVideo(){return true;} public boolean isRoundVideo(){return false;}
}""",
        "org/telegram/messenger/ImageLocation.java": """package org.telegram.messenger;
public class ImageLocation {public static ImageLocation getForObject(Object size,Object parent){return new ImageLocation();}}""",
        "org/telegram/tgnet/TLRPC.java": """package org.telegram.tgnet;
public class TLRPC {
    public static class Document {public final String name;public Document(String name){this.name=name;}}
    public static class PhotoSize {}
}""",
        "org/telegram/messenger/NotificationCenter.java": """package org.telegram.messenger;
import java.util.*;
public class NotificationCenter {
    public interface NotificationCenterDelegate {void didReceivedNotification(int id,int account,Object...args);}
    public static final int fileLoaded=1,fileLoadFailed=2,fileLoadProgressChanged=3,appDidLogout=4;
    static final NotificationCenter[] instances={new NotificationCenter(0),new NotificationCenter(1)};
    final int account;
    final Map<Integer,Set<NotificationCenterDelegate>> observers=new HashMap<>();
    NotificationCenter(int account){this.account=account;}
    public static NotificationCenter getInstance(int account){return instances[account];}
    public void addObserver(NotificationCenterDelegate delegate,int id){observers.computeIfAbsent(id,k->new HashSet<>()).add(delegate);}
    public void removeObserver(NotificationCenterDelegate delegate,int id){if(observers.containsKey(id))observers.get(id).remove(delegate);}
    public void post(int id,Object...args){deliverAs(account,id,args);}
    public void deliverAs(int source,int id,Object...args){
        for(NotificationCenterDelegate delegate:new ArrayList<>(observers.getOrDefault(id,Collections.emptySet())))
            delegate.didReceivedNotification(id,source,args);
    }
    public int subscriptions(){return observers.values().stream().mapToInt(Set::size).sum();}
}""",
        "org/telegram/messenger/FileLoader.java": """package org.telegram.messenger;
import org.telegram.tgnet.TLRPC;
public class FileLoader {
    public static final int PRIORITY_HIGH=1;
    static final FileLoader[] instances={new FileLoader(0),new FileLoader(1)};
    final int account;
    public int loads,cancels;
    public boolean eventOnCancel;
    FileLoader(int account){this.account=account;}
    public static FileLoader getInstance(int account){return instances[account];}
    public void loadFile(TLRPC.Document document,Object parent,int priority,int cache){loads++;}
    public void loadFile(ImageLocation image,Object parent,String ext,int priority,int cache){loads++;}
    public static TLRPC.PhotoSize getClosestPhotoSizeWithSize(java.util.ArrayList<TLRPC.PhotoSize> sizes,int size){return sizes.isEmpty()?null:sizes.get(0);}
    public void cancelLoadFile(TLRPC.Document document){cancels++;if(eventOnCancel)NotificationCenter.getInstance(account).post(NotificationCenter.fileLoaded,document.name);}
    public void cancelLoadFile(TLRPC.PhotoSize size){cancels++;}
}""",
        "org/telegram/ui/ActionBar/AlertDialog.java": """package org.telegram.ui.ActionBar;
public class AlertDialog {
    public static final int ALERT_TYPE_LOADING=1;
    public interface Click {void run(AlertDialog dialog,int which);}
    public interface Dismiss {void onDismiss(AlertDialog dialog);}
    public static AlertDialog last;
    public boolean showing;
    public Click negative;
    public Dismiss dismiss;
    public AlertDialog(Object context,int type,Object provider){last=this;}
    public void setTitle(String text){} public void setMessage(String text){} public void setProgress(int progress){}
    public void setNegativeButton(String text,Click action){negative=action;}
    public void show(){showing=true;}
    public void dismiss(){boolean wasShowing=showing;showing=false;if(wasShowing&&dismiss!=null)dismiss.onDismiss(this);}
}""",
        "org/telegram/ui/ActionBar/BaseFragment.java": """package org.telegram.ui.ActionBar;
public class BaseFragment {
    public int account;
    public boolean isFinished,hasActivity=true,canShow=true;
    public AlertDialog visibleDialog;
    public Runnable afterDismiss;
    public int getCurrentAccount(){return account;}
    public Object getParentActivity(){return hasActivity?this:null;}
    public Object getResourceProvider(){return null;}
    public AlertDialog showDialog(AlertDialog dialog,AlertDialog.Dismiss onDismiss){
        if(!canShow)return null;
        if(visibleDialog!=null)visibleDialog.dismiss();
        visibleDialog=dialog;
        dialog.dismiss=d->{onDismiss.onDismiss(d);if(afterDismiss!=null)afterDismiss.run();if(visibleDialog==d)visibleDialog=null;};
        dialog.show();return dialog;
    }
    public void onPause(){if(visibleDialog!=null)visibleDialog.dismiss();}
}""",
        "org/telegram/ui/Components/BulletinFactory.java": """package org.telegram.ui.Components;
public class BulletinFactory {
    public static int errors;
    public static BulletinFactory of(Object fragment){return new BulletinFactory();}
    public BulletinFactory createErrorBulletin(String text){return this;}
    public void show(){errors++;}
}""",
        "tw/nekomimi/nekogram/helpers/MessageHelper.java": """package tw.nekomimi.nekogram.helpers;
import org.telegram.messenger.MessageObject;
public class MessageHelper {
    public static boolean isWebPageMessage(MessageObject message){return false;}
    public static String getPathToMessage(MessageObject message,int account){return message.exists?"file":"";}
}""",
    }
    files = []
    for name, content in stubs.items():
        path = output / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content, encoding="utf-8")
        files.append(path)
    subprocess.run(["javac", "-encoding", "UTF-8", "-d", str(output),
                    *(str(path) for path in files),
                    str(JAVA / "com/radolyn/ayugram/messages/AyuForwardLoader.java"),
                    str(ROOT / "tests/ayu/ForwardLoaderTest.java")], check=True)
    return output


@pytest.mark.parametrize("scenario", [
    "active", "selected-account", "existing", "empty", "finished-start", "no-activity",
    "show-rejected", "logged-out", "dismiss", "cancel", "pause", "finished-end",
    "owner-change", "fragment-account", "foreign-event", "logout", "failure",
    "owner-on-dismiss", "cancel-event", "empty-finished", "null-fragment",
])
def test_forward_loader_cannot_send_after_losing_its_screen_or_owner(forward_classes, scenario):
    subprocess.run(["java", "-cp", str(forward_classes), "ForwardLoaderTest", scenario], check=True)
