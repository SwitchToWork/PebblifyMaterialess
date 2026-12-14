package app.exteraless.updater;

import static app.exteraless.appearance.FloatingDockConfig.tr;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;

import java.util.List;

import app.exteraless.features.BuiltInFeatures;

/** The regular settings stack owns the header, back gesture and system insets. */
final class ChangelogActivity extends BaseFragment {
    private final List<String> versions, bodies;
    private final int start;

    ChangelogActivity(List<String> versions, List<String> bodies, int start) {
        this.versions = versions;
        this.bodies = bodies;
        this.start = start;
    }

    @Override public View createView(Context context) {
        actionBar.setTitle(tr("Лог изменений", "Changelog"));
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        if (BuiltInFeatures.expressiveSettings()) {
            actionBar.setCenterTitleAndGlass(true);
            actionBar.doNotDrawCenterGlass = true;
            actionBar.setupGlass(getBaseSimpleGlass().factoryColor,
                    BlurredBackgroundProviderImpl.simpleActionBar(getResourceProvider()));
            getBaseSimpleGlass().applyMaterialHeader(actionBar, getResourceProvider());
        }
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) { if (id == -1) finishFragment(); }
        });
        FrameLayout frame = new FrameLayout(context);
        frame.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundGray));
        fragmentView = frame;
        frame.addView(new ExpressiveChangelog(context, getResourceProvider(), versions, bodies, start,
                this::finishFragment), -1, -1);
        onInsets(mSystemInsets.left, mSystemInsets.top, mSystemInsets.right, mSystemInsets.bottom);
        return frame;
    }

    @Override public boolean isSupportEdgeToEdge() { return true; }

    @Override public void onInsets(int left, int top, int right, int bottom) {
        if (fragmentView != null) fragmentView.setPadding(left, 0, right, bottom);
    }

    @Override public boolean isSwipeBackEnabled(MotionEvent event) {
        return event == null || event.getX() <= org.telegram.messenger.AndroidUtilities.dp(24);
    }
}
