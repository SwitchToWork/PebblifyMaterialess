package app.exteraless.pillstack;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.Components.ForegroundDetector;

import java.util.Calendar;

/** One local counter across all activities and accounts. Only completed intervals are persisted. */
public final class AppTime implements ForegroundDetector.Listener {
    public static final AppTime INSTANCE = new AppTime();
    private long started = -1;

    private AppTime() {}

    @Override public synchronized void onBecameForeground() {
        if (started < 0) started = SystemClock.elapsedRealtime();
    }

    @Override public synchronized void onBecameBackground() {
        if (started < 0) return;
        read(true);
        started = -1;
    }

    public synchronized long today() {
        return read(false);
    }

    private long read(boolean save) {
        SharedPreferences storage = ApplicationLoader.applicationContext.getSharedPreferences("pill_app_time", Context.MODE_PRIVATE);
        Calendar local = Calendar.getInstance();
        long now = local.getTimeInMillis();
        int day = local.get(Calendar.YEAR) * 1000 + local.get(Calendar.DAY_OF_YEAR);
        local.set(Calendar.HOUR_OF_DAY, 0);
        local.set(Calendar.MINUTE, 0);
        local.set(Calendar.SECOND, 0);
        local.set(Calendar.MILLISECOND, 0);
        long previous = day == storage.getInt("day", 0) ? storage.getLong("duration", 0) : 0;
        long elapsed = started < 0 ? 0 : SystemClock.elapsedRealtime() - started;
        long value = previous + Math.max(0, Math.min(elapsed, now - local.getTimeInMillis()));
        if (save) storage.edit().putInt("day", day).putLong("duration", value).apply();
        return value;
    }
}
