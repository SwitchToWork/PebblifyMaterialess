import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.*;

public class UpdaterDownloadTest {
    static int bodySize = 3;
    static long declaredSize = 3;
    static class Activity {
        final File cache;
        Activity(File cache) { this.cache = cache; }
        File getCacheDir() { return cache; }
    }
    static class Release { String apkName = "update.apk", apkUrl = "https://example.test/update.apk"; long apkSize = 3; }
    interface DownloadListener { void onProgress(long done, long total); void onFinished(boolean ok, boolean canceled); }
    static class Request {
        static class Builder {
            Builder url(String url) { return this; }
            Builder header(String key, String value) { return this; }
            Request build() { return new Request(); }
        }
    }
    static class ResponseBody {
        long contentLength() { return declaredSize; }
        InputStream byteStream() { return new ByteArrayInputStream(new byte[bodySize]); }
    }
    static class Response implements AutoCloseable {
        ResponseBody body() { return new ResponseBody(); }
        boolean isSuccessful() { return true; }
        int code() { return 200; }
        public void close() {}
    }
    static class Call {
        volatile boolean canceled;
        Response execute() { return new Response(); }
        boolean isCanceled() { return canceled; }
        void cancel() { canceled = true; }
    }
    static class Client { Call newCall(Request request) { return new Call(); } }
    static Client client() { return new Client(); }
    static class AndroidUtilities {
        static final BlockingQueue<Runnable> callbacks = new LinkedBlockingQueue<>();
        static void runOnUIThread(Runnable action) { callbacks.add(action); }
    }
    static class LocaleController { static String getString(int id) { return "download failed"; } }
    static class R { static class string { static int OEUpdateDownloadFailed; } }
    static class FileLog { static void e(String text, Throwable error) {} }
    static volatile Call download;
    static long downloadDone, downloadTotal;
    static int installed;
    static void notifyChanged() {}
    static void bulletin(String text, boolean error) {}
    static File extractApk(File zip, File dir) { return zip; }
    static void install(Activity activity, File apk) { installed++; }

    // PRODUCTION_DOWNLOAD

    static class Listener implements DownloadListener {
        boolean finished, success, canceled;
        public void onProgress(long done, long total) {}
        public void onFinished(boolean success, boolean canceled) {
            this.finished = true;
            this.success = success;
            this.canceled = canceled;
        }
    }

    static void check(boolean cancelAtCompletion) throws Exception {
        File cache = Files.createTempDirectory("updater-download-").toFile();
        installed = 0;
        Listener listener = new Listener();
        try {
            download(new Activity(cache), new Release(), listener);
            Runnable progress = AndroidUtilities.callbacks.poll(5, TimeUnit.SECONDS);
            Runnable completion = AndroidUtilities.callbacks.poll(5, TimeUnit.SECONDS);
            if (progress == null || completion == null) throw new AssertionError("Download callback missing");
            progress.run();
            if (cancelAtCompletion) download.cancel();
            completion.run();
            if (!listener.finished) throw new AssertionError("Listener was not notified");
            if (cancelAtCompletion) {
                if (installed != 0 || listener.success || !listener.canceled)
                    throw new AssertionError("Canceled download must not open the APK installer");
                if (new File(cache, "updates/update.apk").exists()) throw new AssertionError("Canceled APK left in cache");
            } else if (installed != 1 || !listener.success || listener.canceled) {
                throw new AssertionError("Successful download was not installed exactly once");
            }
            if (download != null) throw new AssertionError("Download remains busy after completion");
        } finally {
            new File(cache, "updates/update.apk").delete();
            new File(cache, "updates").delete();
            cache.delete();
        }
    }

    static void rejectIncomplete(int received, long declared) throws Exception {
        File cache = Files.createTempDirectory("updater-incomplete-").toFile();
        bodySize=received;declaredSize=declared;installed=0;
        Listener listener=new Listener();
        try {
            download(new Activity(cache),new Release(),listener);
            long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
            while(!listener.finished&&System.nanoTime()<deadline){
                Runnable callback=AndroidUtilities.callbacks.poll(1,TimeUnit.SECONDS);
                if(callback!=null)callback.run();
            }
            if(!listener.finished)throw new AssertionError("Incomplete download callback missing");
            if(listener.success||installed!=0)throw new AssertionError("Incomplete APK opened the installer: "+received+"/"+declared);
            if(new File(cache,"updates/update.apk").exists())throw new AssertionError("Incomplete APK left in cache");
            if(download!=null)throw new AssertionError("Incomplete download remains busy");
        } finally {
            bodySize=3;declaredSize=3;
            new File(cache,"updates/update.apk").delete();new File(cache,"updates").delete();cache.delete();
        }
    }

    public static void main(String[] args) throws Exception {
        check(true);
        check(false);
        rejectIncomplete(0,3);
        rejectIncomplete(2,3);
        rejectIncomplete(2,2);
        rejectIncomplete(4,4);
        rejectIncomplete(2,-1);
        System.out.println("Download cancellation: all checks passed");
    }
}
