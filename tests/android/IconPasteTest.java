import java.io.*;
import java.nio.file.Files;
import java.util.*;

/** Real temporary files with a controllable clipboard provider and serial background queue. */
public class IconPasteTest {
    static class Utilities extends ArrayDeque<Runnable> {
        static final Utilities globalQueue=new Utilities();
        void postRunnable(Runnable job){add(job);}
        void drain(){worker=true;while(!isEmpty())remove().run();worker=false;}
    }
    static boolean worker,readOnUi;
    static class AndroidUtilities {static void runOnUIThread(Runnable job){job.run();}}
    static class FileLog {static void e(Object... args){}}
    static class Uri {String value;Uri(String text){value=text;}}
    static class ClipData {
        Uri value;
        int getItemCount(){return 1;}
        ClipData getItemAt(int i){return this;}
        Uri getUri(){return value;}
    }
    static class ClipboardManager {
        ClipData data=new ClipData();
        ClipData getPrimaryClip(){return data;}
    }
    static class Context {
        static final int CLIPBOARD_SERVICE=1;
        ClipboardManager clipboard=new ClipboardManager();
        Object getSystemService(int id){return clipboard;}
        Context getContentResolver(){return this;}
        File getCacheDir(){return new File(".");}
        Resources getResources(){return new Resources("window");}
        String getType(Uri uri){return uri.value.equals("svg")?"image/svg+xml":"image/png";}
        InputStream openInputStream(Uri uri){
            if(!worker)readOnUi=true;
            return switch(uri.value){
                case "null" -> null;
                case "broken" -> new InputStream(){public int read()throws IOException{throw new IOException("read");}};
                case "oversize" -> new ByteArrayInputStream(new byte[1025]);
                default -> new ByteArrayInputStream(uri.value.getBytes());
            };
        }
    }
    static class ApplicationLoader {static Context applicationContext=new Context(){
        Resources getResources(){return new Resources("app");}
    };}
    static class Drawable {String source;Drawable(String s){source=s;}}
    static class Resources {
        String origin;Resources(String s){origin=s;}
        Drawable getDrawable(int id){return new Drawable(origin);}
    }
    static class IconPack {}
    static class IconPackStorage {
        static final long MAX_SINGLE_FILE_SIZE=1024;
        static IconPack findPackById(String pack){return new IconPack();}
    }
    static class IconPackManager {
        static List<String> saved=new ArrayList<>();
        static IconPackManager getInstance(){return new IconPackManager();}
        Drawable getPackIconDrawable(IconPack pack,int id){return edited?new Drawable("edited"):null;}
        boolean saveCustomIcon(String pack,int id,File file){
            try{
                if(file.isFile())saved.add(id+":"+Files.readString(file.toPath())+file.getName().substring(file.getName().lastIndexOf('.')));
                return file.isFile();
            }catch(IOException e){throw new AssertionError(e);}
        }
    }
    static class R {static class string {static int IconPickerClipboardEmpty,IconPackErrorStorage;}}
    static class BulletinFactory {
        static BulletinFactory of(Object container,Object provider){return new BulletinFactory();}
        BulletinFactory createErrorBulletin(String s){return this;}
        void show(){errors++;}
    }
    static boolean edited;
    static int errors,success;
    final Context context=new Context();
    final String packId="pack";
    final int resId;
    IconPasteTest(int id){resId=id;}
    Context getContext(){return context;}
    Object getContainer(){return this;}
    String getString(int id){return "error";}
    boolean isShowing(){return true;}
    void finish(boolean ok){if(ok)success++;else errors++;}
    void paste(String s){context.clipboard.data.value=new Uri(s);pasteFromClipboard();}
    // SHEET
    public static void main(String[] args){
        String scenario=args[0];IconPasteTest a=new IconPasteTest(1);
        switch(scenario){
            case "preview" -> {
                assert a.currentDrawable().source.equals("window"):"current preview bypassed icon resources";
                edited=true;assert a.currentDrawable().source.equals("edited"):"wrong pack shown for replacement";
            }
            case "double" -> {
                a.paste("first");new IconPasteTest(2).paste("second");Utilities.globalQueue.drain();
                assert IconPackManager.saved.equals(List.of("1:first.png","2:second.png")):IconPackManager.saved;
                assert success==2&&errors==0;
            }
            case "svg" -> {
                a.paste("svg");Utilities.globalQueue.drain();assert IconPackManager.saved.equals(List.of("1:svg.svg"));
            }
            case "worker" -> {
                a.paste("source");Utilities.globalQueue.drain();assert success==1&&!readOnUi:"provider read on UI thread";
            }
            case "broken", "oversize", "null", "empty" -> {
                a.paste(scenario.equals("empty")?"":scenario);Utilities.globalQueue.drain();
                assert IconPackManager.saved.isEmpty()&&errors==1:"failed paste must report failure and preserve the previous icon";
            }
            default -> throw new AssertionError(scenario);
        }
        assert new File(".").list().length==0:"clipboard temp file leaked";
    }
}
