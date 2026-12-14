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
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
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

    private void actions(int width) {
        int[][] cases = {
                {KEY_JOIN, KEY_DISCUSS, KEY_REPORT, KEY_SHARE},
                {KEY_NOTIFICATION, KEY_DISCUSS, KEY_STREAM, KEY_LEAVE},
                {KEY_NOTIFICATION, KEY_GIFT, KEY_SHARE, KEY_REPORT},
                {KEY_NOTIFICATION, KEY_STORY, KEY_VOICE_CHAT},
                {KEY_MESSAGE, KEY_NOTIFICATION, KEY_SHARE, KEY_STOP},
                {KEY_EDIT_INFO, KEY_SET_PHOTO, KEY_SETTINGS, KEY_EDIT_USERNAME},
                {KEY_MESSAGE, KEY_NOTIFICATION}
        };
        for (int i=0;i<cases.length;i++) {
            List<Integer> clicks = new ArrayList<>();
            ExpressiveProfile p = new ExpressiveProfile(context, null, false, i < 4, i == 6, (key, view) -> clicks.add(key));
            int mask = 0;
            for (int key : cases[i]) mask |= 1 << key;
            p.bind(mask, false, false);
            p.bind(mask, true, true);
            layout(p.primary, width, dp(74));
            checkText(p.primary);
            LinearLayout grid = new LinearLayout(context);
            p.bindTiles(grid);
            layout(grid, width, 0);
            checkText(grid);
            for (int j=0;j<p.primary.getChildCount();j++) p.primary.getChildAt(j).performClick();
            for (int j=0;j<grid.getChildCount();j++) {
                ViewGroup pair = (ViewGroup)grid.getChildAt(j);
                for (int k=0;k<pair.getChildCount();k++) pair.getChildAt(k).performClick();
            }
            check(clicks.size() == cases[i].length, "duplicate action " + clicks);
            for (int key : cases[i]) check(clicks.contains(key), "lost action " + key);
        }
    }

    private int settings(int width, String id, boolean large) throws Exception {
        BuiltInFeatures.large = large;
        List<String> actions = new ArrayList<>();
        ExpressiveSettings s = new ExpressiveSettings(context, new ExpressiveSettings.Actions(){
            public void openAvatarMenu(){actions.add("photo");} public void showAccounts(View v){actions.add("accounts");}
            public void editProfile(){actions.add("edit");} public void openMaterialless(){actions.add("client");}
            public void openPlugins(){actions.add("plugins");} public void openUpdate(){actions.add("update");}
            public void openAbout(){actions.add("about");} public boolean aboutLongPress(){return true;}
        }, key -> Theme.getColor(key,null));
        s.setTexts("Мария Соколова", "@maria", "1.7.4 (1324)");
        ArrayList<UItem> items = new ArrayList<>();
        s.addTo(items);
        LinearLayout page = new LinearLayout(context);
        page.setOrientation(LinearLayout.VERTICAL);
        for (UItem item : items) if (item.view != s.titleBlock) page.addView(item.view, -1, -2);
        layout(page, width, 0);
        checkText(page);
        check(s.tilesBlock.getHeight() >= dp(large ? 184 : 126), "tile size " + s.tilesBlock.getHeight());
        ViewGroup pair = (ViewGroup)s.tilesBlock.getChildAt(0);
        if (width <= dp(320) && context.getResources().getConfiguration().fontScale >= 1.5f) {
            check(pair.getChildAt(0).getBottom() < pair.getChildAt(1).getTop(), "narrow screen needs full-width tiles");
        }
        for (int j=0;j<2;j++) ((ViewGroup)pair.getChildAt(j)).getChildAt(0).performClick();
        s.bannerBlock.getChildAt(0).performClick();
        s.aboutBlock.getChildAt(0).performClick();
        check(actions.equals(List.of("client", "plugins", "update", "about")), "settings actions");
        save(page, "cards-" + (large ? "large-" : "compact-") + id, dp(1200));
        return page.getHeight();
    }

    private void fonts() throws Exception {
        for (int i=0;i<InterfaceFonts.CUSTOM;i++) {
            check(InterfaceFonts.sample(i,false)!=null && InterfaceFonts.sample(i,true)!=null, "font " + i);
        }
        InterfaceFonts.Preview imported;
        try (InputStream in = context.getAssets().open("fonts/mw_bold.ttf")) {imported=InterfaceFonts.prepare(in);}
        check(InterfaceFonts.selected()==InterfaceFonts.DEFAULT,"preview changed active font");
        check(InterfaceFonts.apply(InterfaceFonts.CUSTOM,imported),"apply import");
        imported.discard();
        check(InterfaceFonts.resolve(AndroidUtilities.TYPEFACE_ROBOTO_REGULAR)==imported.face,"custom regular");
        check(InterfaceFonts.resolve(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM).isBold(),"custom bold");
        check(InterfaceFonts.resolve(AndroidUtilities.TYPEFACE_RITALIC).isItalic(),"custom italic");
        check(InterfaceFonts.resolve(AndroidUtilities.TYPEFACE_ROBOTO_MONO)==null,"code face changed");
        for (byte[] data : new byte[][]{new byte[0],new byte[64],new byte[]{0,1,0,0,0,10,0,0,0,0,0,0},new byte[InterfaceFonts.MAX_BYTES+1]}) {
            try {InterfaceFonts.prepare(new ByteArrayInputStream(data));throw new AssertionError("bad font accepted");}
            catch (IOException expected) {check(InterfaceFonts.local()==imported.face,"lost font after invalid file");}
        }
        try (InputStream in = context.getAssets().open("fonts/rregular.ttf")) {
            InterfaceFonts.Preview other = InterfaceFonts.prepare(in);
            other.discard();
            check(!InterfaceFonts.apply(InterfaceFonts.CUSTOM, other), "applied discarded file");
        }
        check(InterfaceFonts.local()==imported.face,"lost font after cancellation");
        check(InterfaceFonts.apply(InterfaceFonts.DEFAULT,null)&&InterfaceFonts.resolve(AndroidUtilities.TYPEFACE_ROBOTO_REGULAR)==null,"reset font");
        check(new java.io.File(context.getNoBackupFilesDir(),"interface-fonts").list().length==1,"orphan font");
    }

    private void touch(View v, int action, float x) {
        MotionEvent event=MotionEvent.obtain(10,20,action,x,v.getHeight()/2f,0);
        try {check(v.onTouchEvent(event), "gesture not handled");} finally {event.recycle();}
    }

    private void sliders(int width, String id) throws Exception {
        LinearLayout parent=new LinearLayout(context);
        parent.setOrientation(LinearLayout.VERTICAL);
        SlideChooseView choose = new SlideChooseView(context);
        ArrayList<Integer> values = new ArrayList<>();
        choose.setOptions(1,"A","B","C","D","E");
        choose.setCallback(values::add);
        parent.addView(choose,-1,-2);
        WavySeekBar wave=new WavySeekBar(context);
        wave.setColors(Theme.getColor(2,null),Theme.getColor(6,null));
        wave.setProgress(.5f);
        wave.setPlaying(true);
        ArrayList<Boolean> committed=new ArrayList<>();
        wave.setDelegate(new WavySeekBar.Delegate(){
            public void onSeekStart(){} public void onSeekMove(float progress){}
            public void onSeekEnd(float value,boolean commit){committed.add(commit);}
        });
        parent.addView(wave,-1,dp(52));
        layout(parent,width,0);
        float start=LocaleController.isRTL?width-dp(25):dp(25),end=width-start;
        touch(choose,MotionEvent.ACTION_DOWN,start);touch(choose,MotionEvent.ACTION_UP,start);
        touch(choose,MotionEvent.ACTION_DOWN,start);touch(choose,MotionEvent.ACTION_MOVE,end);touch(choose,MotionEvent.ACTION_UP,end);
        touch(choose,MotionEvent.ACTION_DOWN,start);touch(choose,MotionEvent.ACTION_CANCEL,start);
        check(values.equals(List.of(0,4)),"selector repeated or missed a stop: "+values);
        touch(wave,MotionEvent.ACTION_DOWN,dp(3));touch(wave,MotionEvent.ACTION_CANCEL,dp(3));
        check(!wave.isDragging()&&wave.getProgress()==.5f,"cancel committed seek");
        touch(wave,MotionEvent.ACTION_DOWN,dp(3));touch(wave,MotionEvent.ACTION_UP,width-dp(3));
        check(wave.getProgress()==1,"final position lost");
        touch(wave,MotionEvent.ACTION_DOWN,dp(3));wave.setEnabled(false);
        check(!wave.isDragging() && committed.equals(List.of(false,true,false)),"disabled during drag");
        check(!wave.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD,null),"disabled accessibility seek");
        wave.setEnabled(true);wave.setProgress(.62f);
        touch(choose,MotionEvent.ACTION_DOWN,width/2f);touch(choose,MotionEvent.ACTION_UP,width/2f);
        save(parent,"sliders-"+id,dp(148));
    }

    private void preview(int width,String id) throws Exception {
        int original = InterfaceFonts.selected();
        MaterialFontsActivity screen = new MaterialFontsActivity();
        View frame = screen.createView(context);
        LinearLayout content=(LinearLayout)screen.getScrollViewForSimpleGlass().getChildAt(0);
        TextView sample = (TextView)((ViewGroup)content.getChildAt(0)).getChildAt(1);
        content.getChildAt(1+InterfaceFonts.SERIF).performClick();
        layout(frame,width,dp(800));
        check(sample.getTypeface()==Typeface.SERIF && InterfaceFonts.selected()==original,"preview applied early");
        checkText(content);
        save(frame,"fonts-"+id,dp(800));
        content.getChildAt(1+InterfaceFonts.CONDENSED).performClick();
        content.getChildAt(content.getChildCount()-1).performClick();
        check(screen.isFinished && InterfaceFonts.selected()==InterfaceFonts.CONDENSED,"apply button");
        screen.onFragmentDestroy();
        InterfaceFonts.apply(original,null);
    }

    private void motion(int width, String id) throws Exception {
        LiteMode.saver=true;check(!MaterialMotion.expressive(),"power saving");LiteMode.saver=false;
        BuiltInFeatures.animated=false;check(!MaterialMotion.enabled(),"disable motion");BuiltInFeatures.animated=true;
        MessagesController.animated=false;check(!MaterialMotion.enabled(),"Telegram animations");MessagesController.animated=true;
        ScrollMotion scroll = new ScrollMotion();
        View list = new View(context);list.layout(0,0,width,dp(500));
        View row = new View(context);row.layout(0,dp(470),width,dp(530));
        scroll.attached(row);scroll.scroll(dp(10),dp(500));
        check(scroll.row(list,row)>0 && scroll.chat(list)>0,"forward scroll");
        scroll.detached(row);check(scroll.row(list,row)==0,"detached row");
        scroll.scroll(-dp(10),dp(500));scroll.attached(row);row.layout(0,-dp(10),width,dp(50));
        check(scroll.row(list,row)<0 && scroll.chat(list)<0,"reverse scroll");
        row.setTranslationX(12);check(scroll.row(list,row)==0 && row.getTranslationX()==12,"swipe");
        scroll.clear();check(scroll.chat(list)==0,"stop scroll");
        boolean rtl=LocaleController.isRTL;
        float start=Material3SwitchHelper.thumbCenterX(dp(48),0), end=Material3SwitchHelper.thumbCenterX(dp(48),1);
        check(rtl ? start>end : start<end,"switch direction");
        int track=Material3SwitchHelper.unselectedTrackColor(2,null),thumb=Material3SwitchHelper.unselectedThumbColor(2,null);
        check(ColorUtils.calculateContrast(thumb,track)>=3,"unselected switch contrast");
        SelectionGarland lights=new SelectionGarland();
        Bitmap a=Bitmap.createBitmap(width,dp(18),Bitmap.Config.ARGB_8888), b=a.copy(Bitmap.Config.ARGB_8888,true);
        lights.render(new Canvas(a),width,0,1,0);lights.render(new Canvas(b),width,0,1,1300);
        check(!a.sameAs(b),"bulb colors stuck");
        lights.render(new Canvas(b),width,0,1,6500);
        a.recycle();b.recycle();
        View controls=new View(context){
            @Override protected void onDraw(Canvas canvas){
                lights.render(canvas,getWidth(),0,1,1200);
                Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(dp(3));p.setColor(Theme.getColor(2,null));
                M3CircularProgress progress=new M3CircularProgress();progress.setTrackColor(0x557888aa);
                for(int i=0;i<3;i++){
                    int x=width/2+dp(68)*(i-1);
                    if(i>0)progress.setWavyValues(dp(14),dp(2),0);
                    progress.draw(canvas,new RectF(x-dp(21),dp(32),x+dp(21),dp(74)),-90,i==2?360:240,p);
                }
            }
        };
        layout(controls,width,dp(86));save(controls,"motion-"+id,dp(86));
    }

    private void render(boolean dark, boolean russian, boolean rtl, int width, float scale) throws Exception {
        String id = (dark ? "dark" : "light") + "-" + width;
        Configuration config = new Configuration(getTargetContext().getResources().getConfiguration());
        config.fontScale = scale;
        config.setLocale(rtl ? new Locale("ar") : russian ? new Locale("ru") : Locale.ENGLISH);
        config.densityDpi = 320;
        config.screenWidthDp = width;
        context = new ContextThemeWrapper(getTargetContext().createConfigurationContext(config), android.R.style.Theme_Material_Light_NoActionBar);
        AndroidUtilities.density = context.getResources().getDisplayMetrics().density;
        FloatingDockConfig.ru = russian;
        Theme.dark = dark;
        LocaleController.isRTL = rtl;
        sheet(dp(width - 24), dp(772), id);
        profile(dp(width), dp(800), id, true);
        profile(dp(width), dp(800), id, false);
        about(dp(width), dp(800), id);
        actions(dp(width));
        check(settings(dp(width), id, false) < settings(dp(width), id, true),"card height did not change");
        motion(dp(width),id);
        sliders(dp(width),id);
        preview(dp(width),id);
    }

    @Override public void onCreate(Bundle args) { start(); }
    @Override public void onStart() {
        runOnMainSync(() -> {
            try {
                ApplicationLoader.applicationContext=getTargetContext();
                render(true, true, false, 384, 1f);
                render(false, false, false, 411, 1f);
                render(true, true, false, 320, 1.6f);
                render(false, false, true, 360, 1.25f);
                fonts();
                settings(dp(720), "tablet", true);
                settings(dp(640), "landscape", false);
            } catch(Throwable t) { error = android.util.Log.getStackTraceString(t); }
        });
        Bundle result = new Bundle();
        result.putString("stream", error == null ? passed + " Android expressive checks passed\n" : error);
        finish(error == null ? -1 : 0, result);
    }
}
