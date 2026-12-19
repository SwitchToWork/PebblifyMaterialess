package app.materialless.camera2test;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CaptureRequest;
import android.os.*;
import android.view.Surface;
import android.view.TextureView;
import java.io.File;
import java.util.ArrayList;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

class ApplicationLoader { static Context applicationContext; }
class Utilities {
    interface Callback<T> { void run(T value); }
    static float clamp(float value, float max, float min) { return Math.min(Math.max(value, min), max); }
}
class ChatsConfig {
    static final ChatsConfig extendedFramesPerSecond = new ChatsConfig(), cameraStabilization = new ChatsConfig();
    boolean Bool() { return false; }
}
class AndroidUtilities {
    static final Handler main = new Handler(Looper.getMainLooper());
    static void runOnUIThread(Runnable r) { main.post(r); }
}
class FileLog {
    static volatile String last = "";
    static void d(String text) { last = text; }
    static void e(String text) { last = text; }
    static void e(Throwable e) { last = e.toString(); }
    static void e(String text, Throwable e) { last = text + " " + e; }
}

public class Camera2Test extends Instrumentation {
    public static class Host extends Activity implements TextureView.SurfaceTextureListener {
        final CountDownLatch ready = new CountDownLatch(1);
        volatile CountDownLatch frames;
        SurfaceTexture texture;
        @Override public void onCreate(Bundle b) {
            super.onCreate(b);
            TextureView view = new TextureView(this);
            view.setSurfaceTextureListener(this);
            setContentView(view);
        }
        public void onSurfaceTextureAvailable(SurfaceTexture t, int w, int h) { texture = t; ready.countDown(); }
        public void onSurfaceTextureSizeChanged(SurfaceTexture t, int w, int h) {}
        public boolean onSurfaceTextureDestroyed(SurfaceTexture t) { return true; }
        public void onSurfaceTextureUpdated(SurfaceTexture t) { if (frames != null) frames.countDown(); }
    }

    final ArrayList<String> failures = new ArrayList<>();
    final StringBuilder report = new StringBuilder();
    int checks;
    void check(boolean condition, String label) { if (condition) checks++; else failures.add(label); }
    void await(CountDownLatch latch, String step) throws Exception {
        if (!latch.await(5, TimeUnit.SECONDS)) throw new AssertionError(step + " timed out " + FileLog.last);
    }
    void lens(Host host, boolean front) throws Exception {
        String label = front ? "front " : "rear ";
        Camera2Session session = Camera2Session.create(front, 480, 360);
        if (session == null) throw new AssertionError(label + FileLog.last);
        CountDownLatch ready = new CountDownLatch(1), closed = new CountDownLatch(1), saved = new CountDownLatch(1);
        File photo = new File(host.getCacheDir(), label.trim() + ".jpg");
        float min = session.getMinZoom(), max = session.getMaxZoom(), ratio = Math.min(2f, max);
        Surface surface = null;
        try {
            runOnMainSync(() -> {
                session.setZoom(min);
                session.whenDone(ready::countDown);
                session.open(host.texture);
            });
            await(ready, label + "open");
            surface = session.previewSurface();
            check(session.isInitiated() && surface.isValid(), label + "not ready");
            check(session.getZoom() == min && session.isFront() == front, label + "initial zoom or facing");
            int before = session.submissions;
            runOnMainSync(() -> session.setZoom(ratio));
            int submitted = session.submissions - before;
            check(submitted == 1, label + "zoom sent " + submitted + " requests");
            host.frames = new CountDownLatch(2);
            await(host.frames, label + "preview");
            CaptureRequest preview = session.previewRequest;
            Float previewRatio = preview.get(CaptureRequest.CONTROL_ZOOM_RATIO);
            check(previewRatio != null ? previewRatio == ratio : preview.get(CaptureRequest.SCALER_CROP_REGION) != null,
                    label + "missing zoom on preview");
            runOnMainSync(() -> {
                if (!session.takePicture(photo, orientation -> saved.countDown())) failures.add(label + "capture rejected");
            });
            await(saved, label + "capture");
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(photo.getPath(), opts);
            check(opts.outWidth > 0 && opts.outHeight > 0 && "image/jpeg".equals(opts.outMimeType), label + "invalid JPEG");
            Float stillRatio = session.stillRequest.get(CaptureRequest.CONTROL_ZOOM_RATIO);
            check(Objects.equals(previewRatio, stillRatio) && Objects.equals(preview.get(CaptureRequest.SCALER_CROP_REGION),
                    session.stillRequest.get(CaptureRequest.SCALER_CROP_REGION)), label + "JPEG zoom differs from preview");
            report.append(label).append(min).append("..").append(max).append(" requests=").append(submitted)
                    .append(" preview=").append(previewRatio).append(" JPEG=").append(stillRatio)
                    .append(" ").append(opts.outWidth).append("x").append(opts.outHeight).append("\n");
            before = session.submissions;
            runOnMainSync(() -> { session.setZoom(Float.NaN); session.setZoom(Float.POSITIVE_INFINITY); });
            check(session.getZoom() == ratio && before == session.submissions, label + "invalid zoom accepted");
        } finally {
            session.destroy(front, closed::countDown);
            await(closed, label + "close");
            photo.delete();
        }
        check(!session.isInitiated() && !surface.isValid(), label + "preview surface not released");
    }
    @Override public void onCreate(Bundle args) { start(); }
    @Override public void onStart() {
        ApplicationLoader.applicationContext = getTargetContext();
        Host host = (Host) startActivitySync(new Intent(getTargetContext(), Host.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try {
            await(host.ready, "TextureView");
            lens(host, false);
            lens(host, true);
        } catch (Throwable t) {
            failures.add(android.util.Log.getStackTraceString(t));
        } finally {
            runOnMainSync(host::finish);
        }
        Bundle result = new Bundle();
        report.append(failures.isEmpty() ? checks + " Android camera2 checks passed" : failures.toString());
        result.putString("stream", report.toString());
        finish(failures.isEmpty() ? -1 : 0, result);
    }
}
