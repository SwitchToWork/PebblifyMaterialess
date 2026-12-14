import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;

public class HistoryImportLifecycleTest {
    static class Queue {
        final ArrayDeque<Runnable> tasks=new ArrayDeque<>();
        void postRunnable(Runnable task){tasks.add(task);}
        void drain(){while(!tasks.isEmpty())tasks.remove().run();}
    }
    static class Activity {}
    static class Uri {}
    static class UserConfig {
        static int selectedAccount;
        static final long[] owners={100,200};
        final int account;
        UserConfig(int account){this.account=account;}
        static UserConfig getInstance(int account){return new UserConfig(account);}
        long getClientUserId(){return owners[account];}
    }
    static class AndroidUtilities {
        static File cache;
        static final Queue ui=new Queue();
        static File getCacheDir(){return cache;}
        static void runOnUIThread(Runnable task){ui.postRunnable(task);}
    }
    static class Utilities {static final Queue globalQueue=new Queue();}
    static class FileLog {static void e(Exception error){}}
    static class LocaleController {static String formatString(int id,Object...args){return "text";}}
    static String getString(int id){return "text";}
    static class R {
        static class raw {static int error=1,done=2;}
        static class string {static int OEAyuDatabaseImport=1,OEAyuDatabaseImportInfo=2,Import=3,OEAyuDatabaseImportFailed=4,OEAyuDatabaseImportDone=5;}
        static class drawable {static int msg_download=1;}
    }
    static class ApplicationLoader {
        static final ApplicationLoader applicationContext=new ApplicationLoader();
        int streams;
        boolean copyError,nullStream;
        ApplicationLoader getContentResolver(){return this;}
        InputStream openInputStream(Uri uri)throws IOException {
            streams++;
            if(copyError)throw new IOException("unavailable");
            return nullStream?null:new ByteArrayInputStream(new byte[]{1,2,3});
        }
    }
    static class Dialog {
        static Dialog last;
        boolean showing;
        Consumer<Dialog> onDismiss;
        Dialog(){last=this;}
        void show(){showing=true;}
        void dismiss(){boolean was=showing;showing=false;if(was&&onDismiss!=null)onDismiss.accept(this);}
    }
    static class BottomSheet extends Dialog {Runnable confirm;void accept(){confirm.run();dismiss();}}
    static class AlertDialog extends Dialog {
        static final int ALERT_TYPE_SPINNER=1;
        AlertDialog(Activity activity,int type,Object provider){}
        void setCanCancel(boolean value){}
    }
    static class Cell {
        Consumer<Object> click;
        void setOnClickListener(Consumer<Object> callback){click=callback;}
    }
    static class BottomBuilder {
        final BottomSheet sheet=new BottomSheet();
        final Cell cell=new Cell();
        BottomBuilder(Activity activity){}
        void addTitle(String title,String text){}
        Cell addItem(String text,int icon,boolean red,Object listener){return cell;}
        void addCancelItem(){}
        BottomSheet create(){sheet.confirm=()->cell.click.accept(cell);return sheet;}
        void dismiss(){sheet.dismiss();}
    }
    static class AlertUtil {
        static void showConfirm(Activity activity,String title,String text,int icon,String button,boolean red,Runnable action) {
            BottomSheet dialog=new BottomSheet();dialog.confirm=action;dialog.show();
        }
    }
    static class BaseFragment {
        int account;
        boolean isFinished,hasActivity=true,rejectConfirm,rejectProgress;
        final Activity activity=new Activity();
        Dialog visibleDialog;
        Activity getParentActivity(){return hasActivity?activity:null;}
        int getCurrentAccount(){return account;}
        Object getResourceProvider(){return null;}
        Dialog showDialog(Dialog dialog){return showDialog(dialog,null);}
        Dialog showDialog(Dialog dialog,Consumer<Dialog> dismissed) {
            if(dialog instanceof BottomSheet?rejectConfirm:rejectProgress)return null;
            if(visibleDialog!=null)visibleDialog.dismiss();
            visibleDialog=dialog;dialog.onDismiss=d->{if(dismissed!=null)dismissed.accept(d);if(visibleDialog==d)visibleDialog=null;};
            dialog.show();return dialog;
        }
        void pause(){if(visibleDialog!=null)visibleDialog.dismiss();isFinished=true;}
    }
    static class BulletinFactory {
        static int bulletins;
        static BulletinFactory of(Object fragment){return new BulletinFactory();}
        BulletinFactory createSimpleBulletin(int icon,String text){return this;}
        void show(){bulletins++;}
    }
    static int merges;
    static boolean mergeError;
    static int merge(File file)throws IOException {
        if(!file.isFile())throw new AssertionError("Import lost the selected file before merge");
        merges++;if(mergeError)throw new IOException("invalid database");return 1;
    }
    // PRODUCTION_UI
    static void check(boolean condition,String text){if(!condition)throw new AssertionError(text);}
    public static void main(String[] args)throws Exception {
        String scenario=args[0];
        AndroidUtilities.cache=new File(args[1],"cache");AndroidUtilities.cache.mkdirs();
        BaseFragment fragment=new BaseFragment();
        if(scenario.equals("no-activity"))fragment.hasActivity=false;
        if(scenario.equals("finished"))fragment.isFinished=true;
        fragment.rejectConfirm=scenario.equals("reject-confirm");
        fragment.rejectProgress=scenario.equals("reject-progress");
        ApplicationLoader.applicationContext.copyError=scenario.equals("copy-error");
        ApplicationLoader.applicationContext.nullStream=scenario.equals("null-stream");
        mergeError=scenario.equals("merge-error");
        if(scenario.equals("cached-cancel")) {
            File selected=new File(args[1],"selected.sqlite");Files.write(selected.toPath(),new byte[]{1});
            confirm(fragment,selected);Dialog.last.dismiss();
            check(selected.isFile(),"Cancel removed the user's source file");return;
        }
        importFromUri(scenario.equals("null-fragment")?null:fragment,new Uri());
        check(ApplicationLoader.applicationContext.streams==0,"URI staging opened the stream on the UI caller");
        if(scenario.equals("closed-before-copy"))fragment.isFinished=true;
        if(scenario.equals("owner-before-copy"))UserConfig.owners[0]=300;
        Utilities.globalQueue.drain();
        if(scenario.equals("owner-before-prompt"))UserConfig.owners[0]=300;
        AndroidUtilities.ui.drain();
        boolean rejected=Arrays.asList("no-activity","finished","null-fragment","closed-before-copy","owner-before-copy","owner-before-prompt","reject-confirm","copy-error","null-stream").contains(scenario);
        if(!rejected) {
            BottomSheet dialog=(BottomSheet)Dialog.last;
            if(scenario.equals("cancel"))dialog.dismiss();
            else if(scenario.equals("pause"))fragment.pause();
            else {
                if(scenario.equals("owner-after-prompt"))UserConfig.owners[0]=300;
                if(scenario.equals("lost-activity"))fragment.hasActivity=false;
                if(scenario.equals("fragment-account"))fragment.account=1;
                if(scenario.equals("selected-account"))UserConfig.selectedAccount=1;
                dialog.accept();
                if(scenario.equals("duplicate-confirm"))dialog.accept();
                if(scenario.equals("owner-before-merge"))UserConfig.owners[0]=300;
                if(scenario.equals("closed-before-merge"))fragment.pause();
                Utilities.globalQueue.drain();
                if(scenario.equals("closed-before-result"))fragment.isFinished=true;
                if(scenario.equals("owner-before-result"))UserConfig.owners[0]=300;
            }
        }
        AndroidUtilities.ui.drain();
        check(AndroidUtilities.cache.listFiles().length==0,"Canceled, unavailable or completed import retained a staged database");
        boolean imported=Arrays.asList("active","closed-before-result","closed-before-merge","owner-before-result","merge-error","selected-account","duplicate-confirm").contains(scenario);
        check(merges==(imported?1:0),"A stale screen imported data, or an accepted import did not run");
        int bulletins=Arrays.asList("active","merge-error","copy-error","null-stream","selected-account","duplicate-confirm").contains(scenario)?1:0;
        check(BulletinFactory.bulletins==bulletins,"Import reported its result to a stale screen or lost the active result");
        check(Dialog.last==null||!Dialog.last.showing,"Import retained a dialog after completion");
    }
}
