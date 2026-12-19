package app.exteraless.appicons;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.LauncherIconController.LauncherIcon;

public class AppIconCell extends FrameLayout {
    static final int SIZE_DP = 50;
    private static final int ICON_DP = 42;

    private final Theme.ResourcesProvider resourcesProvider;
    private final IconPreviewView preview;
    private final Paint selectionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public AppIconCell(Context context, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        this.resourcesProvider = resourcesProvider;
        setWillNotDraw(false);
        preview = new IconPreviewView(context, 0, app.exteraless.features.BuiltInFeatures.redesignsEnabled());
        addView(preview, LayoutHelper.createFrame(ICON_DP, ICON_DP, Gravity.CENTER));
        ScaleStateListAnimator.apply(this, 0.05f, 1.2f);
    }

    public LauncherIcon getIcon() {
        return preview.getIcon();
    }

    public void set(LauncherIcon icon, boolean selected) {
        preview.setIcon(icon, false);
        setContentDescription(AppIcons.title(icon));
        setSelected(selected);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (isSelected()) {
            drawSelection(canvas, getWidth(), getHeight(), resourcesProvider, selectionPaint);
        }
    }

    static void drawSelection(Canvas canvas, int width, int height, Theme.ResourcesProvider provider, Paint paint) {
        float half = AndroidUtilities.dp(SIZE_DP / 2f - 1f);
        float radius = AndroidUtilities.dp(12);
        float x = width / 2f;
        float y = height / 2f;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(AndroidUtilities.dp(2));
        paint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, provider));
        canvas.drawRoundRect(x - half, y - half, x + half, y + half, radius, radius, paint);
    }
}
