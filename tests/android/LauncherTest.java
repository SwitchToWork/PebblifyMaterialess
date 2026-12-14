import android.app.Activity;
import android.app.Instrumentation;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Bundle;
import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import app.materialless.launchertest.LauncherIconController.LauncherIcon;

class ApplicationLoader {static Context applicationContext;}
class FileLog {static void e(Throwable error) {throw new AssertionError(error);}}
class Utilities {
    static final Utilities globalQueue = new Utilities();
    static volatile CountDownLatch delivered;
    boolean postRunnable(Runnable job) {
        new Thread(() -> {job.run(); delivered.countDown();}).start();
        return true;
    }
}

public class LauncherTest extends Instrumentation {
    int checked;
    private void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
        checked++;
    }

    private void launcher(Context context, LauncherIcon expected) {
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.getPackageName());
        var matches = context.getPackageManager().queryIntentActivities(main, 0);
        check(matches.size() == 1 && matches.get(0).activityInfo.name.equals(expected.getComponentName(context).getClassName()),
                "unexpected launcher entries for " + expected + " " + matches);
    }

    private void confirm(Context context, String request) throws Exception {
        Utilities.delivered = new CountDownLatch(1);
        Intent intent = new Intent(context, CustomAppIcon.PinResultReceiver.class).setAction(request);
        PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_ONE_SHOT).send();
        check(Utilities.delivered.await(5, TimeUnit.SECONDS), "confirmation timed out");
    }

    private void runChecks() throws Exception {
        Context context = getTargetContext();
        ApplicationLoader.applicationContext = context;
        launcher(context, LauncherIcon.MATERIALLESS_LIGHT);
        for (LauncherIcon icon : LauncherIcon.values()) {
            LauncherIconController.setIcon(icon);
            launcher(context, icon);
        }
        LauncherIconController.setIcon(LauncherIcon.MATERIALLESS_LIGHT);
        launcher(context, LauncherIcon.MATERIALLESS_LIGHT);

        Bitmap source = Bitmap.createBitmap(800, 400, Bitmap.Config.ARGB_8888);
        source.eraseColor(Color.BLUE);
        Paint paint = new Paint();
        paint.setColor(Color.GREEN);
        new Canvas(source).drawRect(200, 0, 600, 400, paint);
        File image = new File(context.getCacheDir(), "picture.png");
        try (FileOutputStream out = new FileOutputStream(image)) {
            check(source.compress(Bitmap.CompressFormat.PNG, 100, out), "fixture PNG failed");
        }
        check(CustomAppIcon.save(context, Uri.fromFile(image)), "failed to save PNG");
        Bitmap square = CustomAppIcon.load(context);
        check(square.getWidth() == 512 && square.getHeight() == 512, "incorrect dimensions");
        check(square.getPixel(0, 0) == Color.GREEN && square.getPixel(511, 511) == Color.GREEN, "not centered");
        try (FileOutputStream out = new FileOutputStream(image)) {out.write(42);}
        check(!CustomAppIcon.save(context, Uri.fromFile(image)), "accepted broken image");
        check(CustomAppIcon.load(context).sameAs(square), "lost previous PNG");

        // Simulate the launcher's approval through Android's actual PendingIntent delivery.
        context.getSharedPreferences("custom_app_icon", Context.MODE_PRIVATE).edit().putString("pending_pin", "new").apply();
        confirm(context, "old");
        check(!CustomAppIcon.isApplied(context), "old request selected");
        confirm(context, "new");
        check(CustomAppIcon.isApplied(context), "confirmation missing");
        check(!CustomAppIcon.stillApplied(context), "shortcut is absent on this test launcher");
        CustomAppIcon.reset(context);
        check(!CustomAppIcon.exists(context), "reset did not remove PNG");
        confirm(context, "late");
        check(!CustomAppIcon.isApplied(context), "late confirmation restored selection");
    }

    @Override public void onCreate(Bundle args) {start();}
    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            runChecks();
            result.putString("stream", checked + " Android launcher checks passed\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable e) {
            result.putString("stream", checked + " checks before failure\n" + android.util.Log.getStackTraceString(e));
            finish(Activity.RESULT_CANCELED, result);
        }
    }
}
