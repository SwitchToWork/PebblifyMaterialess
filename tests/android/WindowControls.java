import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import java.util.concurrent.CountDownLatch;
import static app.materialless.expressivetest.AndroidUtilities.dp;

public class WindowControls extends Activity {
    LinearLayout root;
    ScrollSlidingTextTabStrip tabs;
    PlayerStyleEditor editor;
    ScrollView scroll;
    int selected, frames, endings;
    boolean unlockedAtEnd;
    float last;
    CountDownLatch finished;
    FrameLayout pills;
    StarRatingView level;
    ProfileMusicView song;
    int levelClicks;
    View lightsView;
    SelectionGarland lights=new SelectionGarland();
    CountDownLatch lightsAnimated=new CountDownLatch(3);

    void addLevel(){
        pills=new FrameLayout(this);song=new ProfileMusicView(this,null);
        ProfileBalanceView balance=new ProfileBalanceView(this,null);
        song.setTrailingView(balance);song.setMaterialStyle(new ExpressiveStyle(null));
        song.setText("Fjord"," — Лунный свет");balance.setBalance(1234500000000L);
        song.setLevelVisible(true);song.updatePosition(dp(4),dp(48));
        pills.addView(song,-1,-2);pills.addView(balance,-1,-2);
        level=new StarRatingView(this);level.setOnClickListener(v->levelClicks++);
        level.set(new TL_stars.Tl_starsRating());level.setVisibility(true);
        pills.addView(level,dp(44),dp(44));root.addView(pills,-1,dp(48));
    }

    void addLights(){
        lightsView=new View(this){
            @Override protected void onDraw(android.graphics.Canvas c){
                lights.draw(this,c,0,1f);
                if(hasWindowFocus())lightsAnimated.countDown();
            }
        };
        root.addView(lightsView,-1,dp(30));
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        AndroidUtilities.density = getResources().getDisplayMetrics().density;
        LocaleController.isRTL = false;
        BuiltInFeatures.animated = true;
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        setContentView(root);
        scroll = new ScrollView(this);
        editor = new PlayerStyleEditor(this, new PlayerColors(), () -> {});
        scroll.addView(editor, new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, dp(195)));
    }

    void addTabs(boolean material) {
        tabs = new ScrollSlidingTextTabStrip(this);
        tabs.setUseMinimalWidth(true);
        tabs.setPadding(0,dp(7),0,dp(7));
        tabs.setBlurredBackground(new BlurredBackgroundDrawable());
        if (material) tabs.setMaterialProfile();
        tabs.setDelegate(new ScrollSlidingTextTabStrip.ScrollSlidingTabStripDelegate() {
            public void onPageSelected(int page,boolean forward) {selected = page;}
            public void onPageScrolled(float progress) {
                frames++;
                last = progress;
                if (progress == 1f) {
                    endings++;
                    unlockedAtEnd = tabs.isEnabled() && !tabs.isAnimatingIndicator();
                    finished.countDown();
                }
            }
        });
        tabs.addTextTab(1,"Медиа");
        tabs.addTextTab(2,"Голосовые");
        tabs.addTextTab(3,"Музыка");
        tabs.finishAddingTabs();
        root.addView(tabs,new LinearLayout.LayoutParams(-1,dp(50)));
    }

    void select(int index) {
        finished = new CountDownLatch(1);
        unlockedAtEnd = false;
        endings = 0;
        frames = 0;
        last = -1;
        tabs.getTabsContainer().getChildAt(index).performClick();
    }

    boolean editorSelected(int index) {
        return ((ViewGroup) editor.getChildAt(0)).getChildAt(index).isSelected()
                && editor.getChildAt(index + 1).getVisibility() == View.VISIBLE;
    }
}

class ConfigItem {
    static final int configTypeBool=1,configTypeInt=2,configTypeString=3;
    int type, value;
    Object defaultValue;
    boolean flag;
    String text = "";
    boolean Bool(){return flag;}
    int Int(){return value;}
    String String(){return text;}
    void setConfigBool(boolean v){flag=v;}
    void setConfigInt(int v){value=v;}
    void setConfigString(String v){text=v;}
}
class PlayerOptions {
    // PLAYER_OPTIONS
    static void ensureLoaded(){}
    static ConfigItem[] playerStyleItems(){return new ConfigItem[0];}
}
class PlayerColors {
    int surfaceHigh=0xffeeeeee, surfaceContainer=0xffdddddd, secondaryContainer=0xffd4d3ff,
        onSurface=0xff111122, onSurfaceVariant=0xff424252, onSecondaryContainer=0xff171749,
        primary=0xff454575, outlineVariant=0xff686868;
    int ripple(){return 0x11555577;}
}
class PlayerMiniView extends View {
    static final int HEIGHT_DP=56;
    PlayerMiniView(Context context){super(context);}
    static PlayerMiniView preview(Context context){return new PlayerMiniView(context);}
    static void styleChanged(){}
    void applyStyle(boolean animate){}
}
