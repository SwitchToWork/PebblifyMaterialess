package app.exteraless.pillstack.pills;

import android.annotation.SuppressLint;
import android.content.Context;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;

import java.util.Locale;

import app.exteraless.pillstack.AppTime;
import app.exteraless.pillstack.PillType;

@SuppressLint("ViewConstructor")
public final class TimeInAppPill extends TelemetryPill {
    public TimeInAppPill(Context context, Theme.ResourcesProvider provider) {
        super(context, provider, R.drawable.msg_autodelete);
    }

    @Override public int getPillId() { return PillType.TIME_IN_APP.id; }
    @Override public long getRefreshInterval() { return 1000L; }

    @Override protected String measureText() {
        long seconds = AppTime.INSTANCE.today() / 1000;
        return String.format(Locale.getDefault(), "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }
}
