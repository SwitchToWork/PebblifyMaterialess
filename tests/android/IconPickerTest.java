import java.io.*;
import java.nio.file.Files;
import java.util.*;

/** Two independent host windows and a deterministic worker queue for the real picker logic. */
public class IconPickerTest {
    static class Looper {
        static boolean main=true;
        static int myLooper(){return main?1:0;}
        static int getMainLooper(){return 1;}
    }
    static class AndroidUtilities {
        static final Queue<Runnable> pending=new ArrayDeque<>();
        static void runOnUIThread(Runnable action){pending.add(action);}
        static void drain(){while(!pending.isEmpty())pending.remove().run();}
    }
    static class FileLog {static void e(Object... args){}}
    static class ViewGroup {
        List<IconPickerView> children=new ArrayList<>();
        void removeView(IconPickerView v){children.remove(v);v.parent=null;}
    }
    static class FrameLayout extends ViewGroup {
        static class LayoutParams {static final int MATCH_PARENT=-1;LayoutParams(int w,int h){}}
        void addView(IconPickerView v,LayoutParams p){children.add(v);v.parent=this;}
    }
    static class LaunchActivity {
        static LaunchActivity instance;
        FrameLayout container=new FrameLayout();
        boolean destroyed;
        LaunchActivity(){instance=this;}
        FrameLayout getMainContainerFrameLayout(){return container;}
        boolean isFinishing(){return false;}
        boolean isDestroyed(){return destroyed;}
    }
    static class IconPickerView {
        final LaunchActivity owner;
        ViewGroup parent;
        int saves,updates;
        static boolean fail;
        IconPickerView(LaunchActivity a){owner=a;}
        LaunchActivity getContext(){return owner;}
        Object getParent(){return parent;}
        void saveConfig(){saves++;}
        void updateItems(){updates++;}
        void showFab(){if(fail)throw new IllegalStateException();}
        void dismiss(Runnable done){done.run();}
        boolean onBackPressed(boolean invoked){return true;}
    }
    static class IconObserver {static void clear(){} static void setSuspended(boolean b){}}
    static class IconPacksConfig {
        static boolean editing=true;
        static boolean isEditing(){return editing;}
        static void setEditingPackId(String s){editing=s!=null;}
    }
    // CONTROLLER
    static void run(String scenario){
        LaunchActivity a=new LaunchActivity();
        IconPickerView.fail=scenario.equals("failed-show");
        IconPickerController.setActive(a,true);
        if(IconPickerView.fail){
            assert a.container.children.isEmpty()&&!IconPickerController.isActive():"invisible picker left in window";
            return;
        }
        IconPickerView first=a.container.children.get(0);
        IconPickerController.setActive(a,true);
        assert a.container.children.size()==1;
        switch(scenario){
            case "recreate" -> {
                LaunchActivity b=new LaunchActivity();IconPickerController.setActive(b,true);
                assert a.container.children.isEmpty()&&first.saves==1:"old window still owns the picker";
                assert b.container.children.size()==1;
                IconPickerController.setActive(a,false);
                assert b.container.children.size()==1:"stale hide dismissed new window";
            }
            case "destroy" -> {
                IconPickerController.onDestroy();
                LaunchActivity b=new LaunchActivity();IconPickerController.setActive(b,true);
                a.destroyed=true;
                // DESTROY
                assert b.container.children.size()==1&&IconPickerController.isActive():"stale destroy dismissed new window";
                IconPickerController.onDestroy();assert b.container.children.isEmpty();
            }
            case "late-update" -> {
                Looper.main=false;IconPickerController.invalidateIcons();Looper.main=true;
                IconPickerController.onDestroy();AndroidUtilities.drain();
                assert first.updates==0:"closed window refreshed";
            }
            case "late-show" -> {
                IconPickerController.onDestroy();Looper.main=false;IconPickerController.setActive(a,true);Looper.main=true;
                LaunchActivity b=new LaunchActivity();IconPickerController.setActive(b,true);AndroidUtilities.drain();
                assert b.container.children.size()==1&&a.container.children.isEmpty();
            }
            case "finish" -> {
                LaunchActivity.instance=null;IconPickerController.finishEditing();
                assert !IconPickerController.isActive()&&a.container.children.isEmpty()&&!IconPacksConfig.editing;
            }
            default -> throw new AssertionError(scenario);
        }
    }
    public static void main(String[] args){run(args[0]);}
}
