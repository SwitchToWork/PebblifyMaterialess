import android.app.*;
import android.content.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import static app.materialless.docktest.AndroidUtilities.dp;

class AndroidUtilities {
    static float density;
    static int dp(float n){return (int)Math.ceil(n*density);}
    static Typeface bold(){return Typeface.DEFAULT_BOLD;}
}
class ApplicationLoader {static Context applicationContext;}
class LaunchActivity extends Activity {static LaunchActivity instance;}
class LocaleController {
    static final LocaleController locale=new LocaleController();
    Locale currentLocale=new Locale("ru");
    static LocaleController getInstance(){return locale;}
    static String getString(String key){return key.equals("IconPickerFinish")?"Готово":key;}
    static String formatPluralString(String key,int n){return n+" иконок";}
}
class NekoConfig {
    static SharedPreferences getPreferences(){return ApplicationLoader.applicationContext.getSharedPreferences("dock",0);}
}
class MaterialMotion {static boolean enabled(){return false;}}
class MainTabsUiHelper {static boolean isFloatingDock(){return true;}}
class FileLog {static void e(Object... args){throw new AssertionError(Arrays.toString(args));}}
class IconPickerController {static void finishEditing(){}}
class IconPacksConfig {static String currentEditingPackId(){return "test";}}
class IconPack {String getName(){return "Иконки для чатов";}}
class IconPackStorage {static IconPack findPackById(String id){return new IconPack();}}
class IconObserver {static void setSuspended(boolean b){}static Set<Integer> getUsedIcons(){return Collections.emptySet();}}
class ReplaceIconBottomSheet {ReplaceIconBottomSheet(Context c,String id,int res,Runnable f){}void show(){}}
class ScaleStateListAnimator {static void apply(View v){}}
class CubicBezierInterpolator {
    static final android.view.animation.Interpolator EASE_OUT_QUINT=x->x,EASE_OUT_BACK=x->x;
}
class LayoutHelper {
    static final int WRAP_CONTENT=-2,MATCH_PARENT=-1;
    static FrameLayout.LayoutParams createFrame(int w,int h){return createFrame(w,h,0);}
    static FrameLayout.LayoutParams createFrame(int w,int h,int gravity){return createFrame(w,h,gravity,0,0,0,0);}
    static FrameLayout.LayoutParams createFrame(int w,int h,int gravity,float l,float t,float r,float b){
        var p=new FrameLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h),gravity);p.setMargins(dp(l),dp(t),dp(r),dp(b));return p;
    }
}
class GridLayoutManager {GridLayoutManager(Context c,int n){}}
class RecyclerView extends FrameLayout {
    RecyclerView(Context c){super(c);}
    static class ViewHolder {View itemView;ViewHolder(View v){itemView=v;}}
}
class RecyclerListView extends RecyclerView {
    RecyclerListView(Context c){super(c);}
    static class Holder extends ViewHolder {Holder(View v){super(v);}}
    abstract static class SelectionAdapter {
        abstract boolean isEnabled(ViewHolder v);
        abstract ViewHolder onCreateViewHolder(ViewGroup p,int type);
        abstract void onBindViewHolder(ViewHolder h,int p);
        abstract int getItemCount();
        void notifyDataSetChanged(){}
    }
    void setLayoutManager(GridLayoutManager g){}void setAdapter(SelectionAdapter a){}
    interface Listener{void tap(View v,int p);}void setOnItemClickListener(Listener l){}
}
class NaConfig {static int pack;static final NaConfig INSTANCE=new NaConfig();NaConfig getIconReplacements(){return this;}int Int(){return pack;}}
class SolarIcons {static class Companion {static int getConversion(int id){return id==R.drawable.msg_reset?R.drawable.msg_edit:id;}}}
class IconPackManager {
    static final IconPackManager manager=new IconPackManager();
    static IconPackManager getInstance(){return manager;}
    static Drawable lastIcon;
    static int target;
    static boolean isBlacklisted(String s){return false;}
    String getResourceName(int id){return "test";}
    Drawable getDrawable(IconsResources r,int id,int dpi,Resources.Theme theme){
        if(id!=target)return null;
        Drawable stock=r.getOriginalDrawableForDensity(id,dpi,theme);
        Bitmap b=Bitmap.createBitmap(stock.getIntrinsicWidth(),stock.getIntrinsicHeight(),Bitmap.Config.ARGB_8888);
        b.setDensity(r.getDisplayMetrics().densityDpi);
        return lastIcon=new BitmapDrawable(r,b);
    }
}
class Theme {
    interface ResourcesProvider {}
    static boolean dark;
    static boolean isCurrentThemeDark(){return dark;}
    static final int key_dialogBackground=1,key_dialogTextBlack=2,key_dialogTextGray2=5,
        key_featuredStickers_buttonText=1,key_featuredStickers_addButton=4,key_featuredStickers_addButtonPressed=4;
    static int getColor(int key){return getColor(key,null);}
    static Drawable createSimpleSelectorRoundRectDrawable(int r,int c,int pressed){return FloatingDockStyle.pill(c,r);}
    static Drawable createSimpleSelectorCircleDrawable(int s,int c,int pressed){return FloatingDockStyle.pill(c,s/2);}
    static final int key_windowBackgroundWhite=1,key_windowBackgroundWhiteBlackText=2,key_windowBackgroundGray=3,
        key_windowBackgroundWhiteBlueText=4,key_glass_tabSelectedText=4,key_glass_tabUnselected=5,key_glass_tabSelected=4,
        key_chats_unreadCounter=4,key_chats_unreadCounterText=2;
    static int getColor(int key, ResourcesProvider rp){
        return switch(key){
            case 1 -> dark?0xff241e1b:0xfffffbff;
            case 2 -> dark?0xffffeee2:0xff1b1a24;
            case 3 -> dark?0xff14110f:0xffeeedf6;
            case 5 -> dark?0xffd2c5bd:0xff555466;
            default -> dark?0xffffab7a:0xff5551ad;
        };
    }
}
public class DockEditorTest extends Instrumentation {
    public static class Host extends Activity {}
    int passed;
    String error;
    List<String> failures=new ArrayList<>();
    void check(boolean ok,String name){if(ok)passed++;else failures.add(name);}
    void layout(View root,int w,int h){
        root.measure(View.MeasureSpec.makeMeasureSpec(dp(w),View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(dp(h),View.MeasureSpec.EXACTLY));
        root.layout(0,0,root.getMeasuredWidth(),root.getMeasuredHeight());
    }
    void save(View root,String name)throws Exception{
        Bitmap bitmap=Bitmap.createBitmap(root.getWidth(),root.getHeight(),Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bitmap));
        try(OutputStream out=getTargetContext().openFileOutput(name+".png",0)){bitmap.compress(Bitmap.CompressFormat.PNG,100,out);}
        bitmap.recycle();
    }
    void presets(){
        for(int placement=0;placement<=2;placement++)for(var preset:FloatingDockConfig.PRESETS){
            FloatingDockConfig.set("search_placement",placement);
            List<String> preview=FloatingDockConfig.saveButtons(preset.keys);
            String scenario=preset.en+" placement="+placement;
            check(preview.equals(preset.keys)&&preview.equals(FloatingDockConfig.enabledKeys()),"preset changed on reopen "+scenario);
            if(placement==2&&!preset.keys.contains("search"))check(FloatingDockConfig.num("search_placement")==2,"hidden search restored");
            var saved=FloatingDockConfig.parseJson(FloatingDockConfig.exportJson());
            FloatingDockConfig.resetAll();FloatingDockConfig.apply(saved);
            check(FloatingDockConfig.enabledKeys().equals(preview),"restore "+scenario);
        }
        FloatingDockConfig.set("label_chats","1234567890123456789012345678901🌿");
        String label=FloatingDockConfig.label("chats");
        check(!Character.isHighSurrogate(label.charAt(label.length()-1)),"split emoji");
    }
    void icons(Host host){
        Context ctx=new ContextWrapper(host){
            final IconsResources resources=new IconsResources(host.getResources());
            @Override public Resources getResources(){return resources;}
        };
        IconPackManager.target=R.drawable.menu_chats;
        Drawable icon=FloatingDockIcons.stockIcon(ctx,"chats",Color.BLACK,false);
        check(icon!=null&&icon==IconPackManager.lastIcon,"same-size replacement ignored");
        FloatingDockConfig.set("icon_source",1);
        check(FloatingDockIcons.stockIcon(ctx,"chats",Color.BLACK,true)==null,"material override");
        IconPackManager.target=R.drawable.ic_ab_back;IconPackManager.lastIcon=null;
        var editor=new FloatingDockEditor(ctx,null);editor.loadColors();editor.buildUi();
        check(IconPackManager.lastIcon!=null,"back icon skipped resources");
        for(int start:new int[]{0,1}){
            var resources=new IconsResources(host.getResources());
            for(int selected:new int[]{start,1-start,start}){
                NaConfig.pack=selected;
                Bitmap actual=((BitmapDrawable)resources.getDrawable(R.drawable.msg_reset)).getBitmap();
                Bitmap expected=((BitmapDrawable)host.getDrawable(selected==1?R.drawable.msg_edit:R.drawable.msg_reset)).getBitmap();
                check(actual.sameAs(expected),"stale base icon "+start+" -> "+selected);
            }
        }
        NaConfig.pack=0;
    }
    void picker(Host host){
        FrameLayout content=new FrameLayout(host);host.setContentView(content);
        var picker=new IconPickerView(host);content.addView(picker);picker.showFab();layout(picker,411,780);
        View panel=picker.getChildAt(0),fab=picker.getChildAt(1);
        check(fab.getAlpha()==1&&fab.getScaleX()==1,"picker initially invisible without motion");
        float x=fab.getX(),y=fab.getY();
        for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE,MotionEvent.ACTION_CANCEL}){
            MotionEvent e=MotionEvent.obtain(1,2,action,action==MotionEvent.ACTION_DOWN?dp(16):-dp(110),dp(10),0);
            fab.dispatchTouchEvent(e);e.recycle();
        }
        check(x==fab.getX()&&y==fab.getY()&&panel.getVisibility()==View.GONE,"cancel moved the editor");
        layout(picker,290,245);
        check(fab.getX()>=0&&fab.getY()>=0&&fab.getX()+fab.getWidth()<=picker.getWidth()&&fab.getY()+fab.getHeight()<=picker.getHeight(),"button outside resized window");
        check(fab.performClick()&&picker.onBackPressed(false)&&panel.getVisibility()==View.VISIBLE,"accessible open");
        picker.showIconList(true);layout(picker,290,245);
        check(panel.getTop()>=0&&panel.getBottom()<=picker.getHeight(),"editor title cut off in landscape");
        check(picker.onBackPressed(true)&&panel.getVisibility()==View.GONE&&!picker.onBackPressed(false),"back did not close immediately");
        int[] ended={0};picker.dismiss(()->ended[0]++);check(ended[0]==1,"delayed dismiss with motion off");
        content.removeView(picker);
    }
    void screen(Host host,int width,int height,float fontScale,boolean dark)throws Exception{
        Theme.dark=dark;
        Configuration config=new Configuration(host.getResources().getConfiguration());
        config.fontScale=fontScale;config.screenWidthDp=width;config.screenHeightDp=height;
        Context ctx=new ContextThemeWrapper(host.createConfigurationContext(config),android.R.style.Theme_Material_Light_NoActionBar);
        FloatingDockConfig.resetAll();FloatingDockConfig.set("icon_source",1);
        var editor=new FloatingDockEditor(ctx,null);editor.loadColors();editor.dialog=new Dialog(host);
        editor.sel=new ArrayList<>(FloatingDockConfig.enabledKeys());
        View root=editor.buildUi();editor.render();layout(root,width,height);
        String key=width+(dark?"-dark":"-light");save(root,"editor-"+key);
        check(editor.rows.size()==editor.sel.size(),"row count");
        ViewGroup grid=(ViewGroup)editor.cardMain.getChildAt(1);
        check(grid.getChildAt(0).isSelected(),"selected tab not exposed");
        ViewGroup cell=(ViewGroup)grid.getChildAt(1);
        TextView name=(TextView)cell.getChildAt(1);
        check(name.getLayout()!=null&&name.getLayout().getLineWidth(0)<=name.getWidth()+1,"clipped chip "+key);
        int n=editor.rows.size();String first=editor.sel.get(0);
        for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE,MotionEvent.ACTION_CANCEL}){
            MotionEvent event=MotionEvent.obtain(1,2,action,0,action==MotionEvent.ACTION_DOWN?0:dp(125),0);
            editor.onHandle(editor.rows.get(0).getChildAt(2),0,event);event.recycle();
        }
        check(first.equals(editor.sel.get(0))&&editor.sel.size()==n,"cancel changed order");
        editor.move(0,n-1);
        check(first.equals(FloatingDockConfig.enabledKeys().get(n-1)),"tap reorder not persisted");
        editor.render();layout(root,width,height);
        for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE,MotionEvent.ACTION_UP}){
            MotionEvent event=MotionEvent.obtain(1,2,action,0,action==MotionEvent.ACTION_DOWN?dp(700):0,0);
            editor.onHandle(editor.rows.get(n-1).getChildAt(2),n-1,event);event.recycle();
        }
        check(first.equals(FloatingDockConfig.enabledKeys().get(0)),"drag reorder not persisted");
        editor.shapeDialog=new Dialog(host);
        View shapes=editor.buildShapes(width);editor.refreshShapes();layout(shapes,width,height);save(shapes,"shapes-"+key);
        check(editor.shapeCells.size()==FloatingDockIcons.SEARCH_SHAPES.length,"shape count");
        for(int i=0;i<editor.shapeCells.size();i++){
            editor.shapeCells.get(i).performClick();
            check(editor.shapeCells.get(i).isSelected()&&i==FloatingDockConfig.num("search_shape"),"shape "+i);
        }
        View section=editor.shapeCells.get(0);boolean scrollable=false;
        while(section.getParent() instanceof View parent){
            if(parent instanceof ScrollView&&parent.getHeight()>dp(80))scrollable=true;
            section=parent;
        }
        check(scrollable,"shape picker inaccessible "+key);
    }
    @Override public void onCreate(Bundle args){start();}
    @Override public void onStart(){
        Host host=(Host)startActivitySync(new Intent(getTargetContext(),Host.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        runOnMainSync(()->{try{
            ApplicationLoader.applicationContext=getTargetContext();AndroidUtilities.density=host.getResources().getDisplayMetrics().density;
            presets();icons(host);picker(host);screen(host,320,660,1.6f,true);screen(host,411,800,1f,false);screen(host,480,270,1.5f,true);
            if(!failures.isEmpty())throw new AssertionError(failures.toString());
        }catch(Throwable t){error=android.util.Log.getStackTraceString(t);}finally{host.finish();}});
        Bundle result=new Bundle();result.putString("stream",error==null?passed+" Android dock checks passed\n":error);finish(error==null?-1:0,result);
    }
}
