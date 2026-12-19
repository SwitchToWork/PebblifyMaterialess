package app.exteraless.textanimation;

import android.util.Log;
import java.util.HashSet;

final class AnimLog {
    private static final HashSet<String> reportedErrors = new HashSet<>();
    static volatile boolean debugLogging = false;

    private AnimLog() {
    }

    static void report(String str, Throwable th) {
        if (debugLogging || reportedErrors.add(str)) {
            log(str + " error: " + String.valueOf(th));
        }
    }

    static void log(String str) {
        try {
            Log.d("TextAnimationCore", String.valueOf(str));
        } catch (Throwable th) {
        }
    }
}
