import static app.materialless.expressivetest.AndroidUtilities.dp;
import static app.materialless.expressivetest.ProfileActionsView.*;
import android.app.Instrumentation;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.core.graphics.ColorUtils;
import java.io.OutputStream;
import java.util.*;

public class ExpressiveTest extends Instrumentation {
    private int passed;
    private Context context;
    private String error;
    private ExpressiveAbout about;
    private LinearLayout listView;
    // INSETS

    private void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        passed++;
    }

    private void layout(View v, int width, int height) {
        v.setLayoutDirection(LocaleController.isRTL ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        v.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, height == 0 ? View.MeasureSpec.UNSPECIFIED : View.MeasureSpec.EXACTLY));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
    }

    private void save(View view, String name, int height) throws Exception {
        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), Math.min(view.getHeight(), height), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Theme.getColor(1, null));
        view.draw(canvas);
        try (OutputStream out = context.openFileOutput(name + ".png", 0)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        bitmap.recycle();
    }

    private void checkText(View view) {
        if (view.getVisibility() != View.VISIBLE) return;
        if (view instanceof TextView t && t.length() > 0) {
            check(t.getLayout() != null && t.getLayout().getHeight() <= t.getHeight() + 1, "clipped " + t.getText());
        } else if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) checkText(group.getChildAt(i));
        }
    }

    private void sheet(int width, int height, String id) throws Exception {
        String notes = FloatingDockConfig.tr("**Добавлено**\n- **Бейджи в групповых чатах** Справа от имени отправителя, до трёх. В личных чатах остаются в шапке.\n- **Выдача бейджей** Пункт «Выдать бейдж» в меню сообщения и в меню профиля. Только у владельца.\n- [Список изменений](https://example.org)\n**Исправлено**\n- Порядок бейджей: Бейджи больше не меняются местами после обновления.\n- Меню профиля: Пункты меню больше не обрезаются.",
                "**Added**\n- **Group badges** Up to three badges next to the sender’s name.\n- **Give a badge** Available to the owner in the message and profile menus.\n- [Release notes](https://example.org)\n**Fixed**\n- Badge order: Badges keep their order.\n- Profile menu: All items fit.");
        ExpressiveChangelog sheet = new ExpressiveChangelog(context, null, List.of("1.7.5", "1.7.4", "1.7.3", "1.7.2", "1.7.1"),
                List.of(notes, "- Short", notes, notes, notes), 0, () -> {});
        layout(sheet, width, height);
        checkText(sheet);
        View done = sheet.getChildAt(2);
        ScrollView scroll = (ScrollView)sheet.getChildAt(1);
        check(done.getBottom() <= height && done.getHeight() >= dp(48) && done.getTop() > scroll.getBottom(), "acknowledgement outside screen");
        save(sheet, "changelog-" + id, height);
        LinearLayout content = (LinearLayout)scroll.getChildAt(0);
        View stamp = ((LinearLayout)content.getChildAt(0)).getChildAt(0);
        Bitmap rendered = Bitmap.createBitmap(stamp.getWidth(), stamp.getHeight(), Bitmap.Config.ARGB_8888);
        stamp.draw(new Canvas(rendered));
        int ink = 0;
        for (int x = dp(13); x < dp(63); x++) for (int y = dp(27); y < dp(49); y++) {
            if (ColorUtils.calculateLuminance(rendered.getPixel(x,y)) < .15) ink++;
        }
        rendered.recycle();
        check(ink > dp(20), "missing version digits: " + ink);
        LinearLayout tabs = (LinearLayout)((HorizontalScrollView)content.getChildAt(1)).getChildAt(0);
        LinearLayout sections = (LinearLayout)content.getChildAt(2);
        LinearLayout rows = (LinearLayout)sections.getChildAt(1);
        check(rows.getChildCount() == 3 && rows.getChildAt(2).performClick(), "missing expandable row");
        layout(sheet, width, height);
        check(rows.getChildCount() == 4, "expand");
        scroll.scrollTo(0, dp(86));
        int offset = scroll.getScrollY();
        float y = sections.getTop() - offset + dp(6);
        float start = LocaleController.isRTL ? dp(18) : width - dp(54);
        for (int action : new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}) {
            MotionEvent e = MotionEvent.obtain(0, 50, action, action == 0 ? start : width - dp(36) - start, y, 0);
            scroll.dispatchTouchEvent(e);
            e.recycle();
        }
        layout(sheet, width, height);
        check(tabs.getChildAt(1).isSelected() && scroll.getScrollY() == 0, "page swipe");
        tabs.getChildAt(0).performClick();
        layout(sheet, width, height);
        rows = (LinearLayout)sections.getChildAt(1);
        check(rows.getChildCount() == 4 && scroll.getScrollY() == offset, "restore page and scroll");
        rows.getChildAt(3).performClick();
        check(rows.getChildCount() == 3, "collapse");
        done.performClick();
        check(!done.isEnabled(), "double acknowledgement");
    }

    private void profile(int width, int height, String id, boolean group) throws Exception {
        List<Integer> clicks = new ArrayList<>();
        ExpressiveProfile profile = new ExpressiveProfile(context, null, group, (key, anchor) -> clicks.add(key));
        ExpressiveStyle palette = profile.colors;
        check(ColorUtils.calculateContrast(palette.text, palette.hero) >= 4.5 &&
                ColorUtils.calculateContrast(palette.secondary, palette.hero) >= 4.5, "title contrast");
        int mask = 1 << KEY_MESSAGE | 1 << KEY_NOTIFICATION;
        mask |= group ? 1 << KEY_VOICE_CHAT | 1 << KEY_STORY | 1 << KEY_LEAVE : 1 << KEY_CALL | 1 << KEY_VIDEO;
        profile.bind(mask, true, false);
        int bar = dp(56), bottom = bar + dp(208);
        profile.position(bar, bottom, false, 1);
        LinearLayout page = new LinearLayout(context);
        page.setOrientation(LinearLayout.VERTICAL);
        FrameLayout header = new FrameLayout(context) {
            @Override public void onDraw(Canvas canvas) {
                canvas.save();
                profile.clipHeader(canvas, width, bar, bottom);
                profile.drawHeader(canvas, width, bar, bottom);
                canvas.restore();
            }
        };
        header.setWillNotDraw(false);
        page.addView(header, -1, bottom);
        int avatar = ExpressiveProfile.avatarSize(width);
        FrameLayout.LayoutParams photo = new FrameLayout.LayoutParams(avatar, avatar, Gravity.START);
        photo.setMarginStart(dp(32));
        photo.topMargin = bar + (dp(144) - avatar) / 2;
        header.addView(ExpressiveStyle.badge(context, R.drawable.msg_openprofile, palette.pastel(-30), 8, 20), photo);
        int titleWidth = ExpressiveProfile.titleWidth(width);
        FrameLayout.LayoutParams position = new FrameLayout.LayoutParams(titleWidth, -2, Gravity.START);
        position.setMarginStart(ExpressiveProfile.titleStart(width));
        position.topMargin = bar + dp(50);
        TextView name = ExpressiveStyle.label(context, group ? "materialless" : "Alexandra Topolskaya", 19, palette.text, true);
        name.setSingleLine(); name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        header.addView(name, position);
        header.addView(profile.primary, -1, dp(74));
        LinearLayout grid = new LinearLayout(context);
        profile.bindTiles(grid);
        page.addView(grid, -1, -2);
        if (group) page.addView(profile.addMember(context), -1, -2);
        layout(page, width, 0);
        checkText(page);
        check(profile.primary.getVisibility() == View.VISIBLE && profile.primary.getChildCount() == 2, "primary controls");
        check(profile.primary.getClipBounds() == null || profile.primary.getClipBounds().width() == width, "pre-layout clip");
        save(page, (group ? "group-" : "profile-") + id, height);
        for (int i=0; i<2; i++) profile.primary.getChildAt(i).performClick();
        for (int i=0; i<grid.getChildCount(); i++) {
            LinearLayout pair = (LinearLayout)grid.getChildAt(i);
            check(pair.getHeight() >= dp(90), "tile collapsed");
            for (int j=0; j<pair.getChildCount(); j++) pair.getChildAt(j).performClick();
        }
        int observed = 0;
        for (int key : clicks) observed |= 1 << key;
        check(observed == mask && clicks.size() == Integer.bitCount(mask), "missing or duplicate action " + clicks);
        profile.position(bar, bottom, true, 1);
        check(!profile.primary.isShown() && profile.primary.getVisibility() != View.VISIBLE, "gallery");
        profile.position(bar, bar + dp(12), false, 1);
        check(profile.primary.getVisibility() != View.VISIBLE, "collapsed");
        profile.position(bar, bottom, false, 1);
        profile.bind(1 << KEY_JOIN | 1 << KEY_REPORT, false, false);
        profile.bindTiles(grid);
        check(profile.primary.getChildCount() == 1 && grid.getChildCount() == 1, "restricted actions");
        FrameLayout detail = new FrameLayout(context);
        profile.decorateDetail(detail, R.drawable.msg_info, 40);
        profile.decorateDetail(detail, R.drawable.msg_link, 60);
        layout(detail, width, dp(60));
        View icon = detail.getChildAt(0);
        check(detail.getChildCount() == 1 && icon.getLeft() >= 0 && icon.getRight() <= width, "recycled detail");
    }

    private void about(int width, int height, String id) throws Exception {
        listView = new LinearLayout(context);
        listView.setOrientation(LinearLayout.VERTICAL);
        about = null;
        onInsets(0, dp(44), 0, dp(25));
        check(listView.getPaddingTop() == 0, "classic top gap");
        about = new ExpressiveAbout(context, url -> {}, key -> Theme.getColor(key, null));
        about.setVersions("v1.7.4", "234", "1.4.6.5", "1324");
        ArrayList<UItem> items = new ArrayList<>();
        about.addTo(items);
        for (UItem i:items) listView.addView(i.view, -1, -2);
        onInsets(dp(2), dp(44), dp(4), dp(25));
        onInsets(dp(2), dp(20), dp(4), dp(25));
        layout(listView, width, 0);
        ViewGroup first = (ViewGroup)listView.getChildAt(0);
        check(first.getTop() + first.getChildAt(0).getTop() <= dp(13) && first.getHeight() > dp(130), "About title or gap");
        check(listView.getPaddingLeft() == dp(2) && listView.getPaddingBottom() == dp(25), "lost edge insets");
        checkText(listView);
        save(listView, "about-" + id, height);
    }

    private void render(boolean dark, boolean russian, boolean rtl, int width, float scale) throws Exception {
        String id = (dark ? "dark" : "light") + "-" + width;
        Configuration config = new Configuration(getTargetContext().getResources().getConfiguration());
        config.fontScale = scale;
        config.setLocale(rtl ? new Locale("ar") : russian ? new Locale("ru") : Locale.ENGLISH);
        config.densityDpi = 320;
        context = new ContextThemeWrapper(getTargetContext().createConfigurationContext(config), android.R.style.Theme_Material_Light_NoActionBar);
        AndroidUtilities.density = context.getResources().getDisplayMetrics().density;
        FloatingDockConfig.ru = russian;
        Theme.dark = dark;
        LocaleController.isRTL = rtl;
        sheet(dp(width - 24), dp(772), id);
        profile(dp(width), dp(800), id, true);
        profile(dp(width), dp(800), id, false);
        about(dp(width), dp(800), id);
    }

    @Override public void onCreate(Bundle args) { start(); }
    @Override public void onStart() {
        runOnMainSync(() -> {
            try {
                render(true, true, false, 384, 1f);
                render(false, false, false, 411, 1f);
                render(true, true, false, 320, 1.6f);
                render(false, false, true, 360, 1.25f);
            } catch(Throwable t) { error = android.util.Log.getStackTraceString(t); }
        });
        Bundle result = new Bundle();
        result.putString("stream", error == null ? passed + " Android expressive checks passed\n" : error);
        finish(error == null ? -1 : 0, result);
    }
}
