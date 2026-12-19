import java.util.*;

public class DeletedDialogsLifecycleTest {
    static class Config {boolean value=true;boolean Bool(){return value;}}
    static class NaConfig {
        static final NaConfig INSTANCE=new NaConfig();final Config enabled=new Config(),privateChats=new Config();
        Config getEnableSaveDeletedMessages(){return enabled;}Config getSaveDeletedInPrivateChats(){return privateChats;}
    }
    static class UserConfig {
        static final long[] users={100,200};static final int MAX_ACCOUNT_COUNT=2;
        final int account;UserConfig(int account){this.account=account;}
        static UserConfig getInstance(int account){return new UserConfig(account);}long getClientUserId(){return users[account];}
    }
    static class Queue {final List<Runnable> tasks=new ArrayList<>();void postRunnable(Runnable task){tasks.add(task);}void drain(){while(!tasks.isEmpty())tasks.remove(0).run();}}
    static class Utilities {static final Queue globalQueue=new Queue();}
    static class AndroidUtilities {static final Queue ui=new Queue();static void runOnUIThread(Runnable task){ui.postRunnable(task);}}
    static class FileLog {static void e(Exception error){throw new AssertionError(error);}}
    static class TLRPC {static class Message{}static class User{}static class Dialog{}}
    static class DeletedDialog {long userId=100,dialogId=42;}
    static class DeletedDialogDao {int calls;List<DeletedDialog> getAll(long user){calls++;DeletedDialog dialog=new DeletedDialog();dialog.userId=user;return Arrays.asList(dialog);}}
    static class AyuData {static final DeletedDialogDao dao=new DeletedDialogDao();static boolean available=true;static DeletedDialogDao getDeletedDialogDao(){return available?dao:null;}}
    static class MessagesStorage {static MessagesStorage getInstance(int account){return new MessagesStorage();}Queue getStorageQueue(){return AndroidUtilities.ui;}void getUsersInternal(ArrayList<Long> ids,ArrayList<TLRPC.User> users){}}
    static class MessagesController {static MessagesController getInstance(int account){return new MessagesController();}void putUsers(ArrayList<TLRPC.User> users,boolean cache){}TLRPC.User getUser(long id){return new TLRPC.User();}void sortDialogs(Object params){}}
    static class NotificationCenter {static final int dialogsNeedReload=1;static NotificationCenter getInstance(int account){return new NotificationCenter();}void postNotificationName(int id){}}
    // PRODUCTION_STATE
    static int applied;
    static TLRPC.Message loadLastMessage(int account,long user,long dialog){return new TLRPC.Message();}
    static boolean isEnabledFor(int account,long dialog){return NaConfig.INSTANCE.enabled.Bool()&&NaConfig.INSTANCE.privateChats.Bool();}
    static boolean apply(int account,DeletedDialog deletedDialog,TLRPC.Message message){
        // PRODUCTION_APPLY_GUARD
        applied++;return true;
    }
    // PRODUCTION_RESTORE
    public static void main(String[] args){
        NaConfig.INSTANCE.enabled.value=false;restore(0);NaConfig.INSTANCE.enabled.value=true;restore(0);
        if(Utilities.globalQueue.tasks.size()!=1)throw new AssertionError("Enabling saved dialogs did not retry restoration");
        Utilities.globalQueue.drain();AndroidUtilities.ui.drain();
        if(applied!=1)throw new AssertionError("Initial owner did not restore saved dialogs");
        UserConfig.users[0]=300;restore(0);
        if(Utilities.globalQueue.tasks.size()!=1)throw new AssertionError("A reused account slot did not restore its new owner's dialogs");
        Utilities.globalQueue.drain();UserConfig.users[0]=400;AndroidUtilities.ui.drain();
        if(applied!=1)throw new AssertionError("Deferred restoration applied the previous owner's saved dialog");
        UserConfig.users[1]=0;restore(1);UserConfig.users[1]=500;restore(1);
        if(Utilities.globalQueue.tasks.size()!=1)throw new AssertionError("Restoration before login blocked the later owner");
        Utilities.globalQueue.drain();AndroidUtilities.ui.drain();
        if(applied!=2)throw new AssertionError("Logged-in owner failed to restore saved dialogs");
        UserConfig.users[0]=600;AyuData.available=false;restore(0);Utilities.globalQueue.drain();AndroidUtilities.ui.drain();
        AyuData.available=true;restore(0);Utilities.globalQueue.drain();AndroidUtilities.ui.drain();
        if(applied!=3)throw new AssertionError("Unavailable database permanently blocked restoration");
        UserConfig.users[0]=700;restore(0);Utilities.globalQueue.drain();NaConfig.INSTANCE.enabled.value=false;AndroidUtilities.ui.drain();
        NaConfig.INSTANCE.enabled.value=true;restore(0);Utilities.globalQueue.drain();AndroidUtilities.ui.drain();
        if(applied!=4)throw new AssertionError("Disabling a pending restore blocked the next attempt");
        System.out.println("Deleted dialog restoration lifecycle: all checks passed");
    }
}
