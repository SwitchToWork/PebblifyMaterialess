import java.util.*;

public class QuickStickerLifecycleTest {
    static class Handler {final List<Runnable> queue=new ArrayList<>();void removeCallbacks(Runnable task){queue.remove(task);}}
    static class Parent {boolean intercepted=true;void requestDisallowInterceptTouchEvent(boolean value){intercepted=value;}}
    static class View {final Parent parent=new Parent();Parent getParent(){return parent;}}
    static class Animator {void removeAllUpdateListeners(){}void cancel(){}}
    static class Group {void removeAllViews(){}void removeView(Object view){}}
    static class Fan {Animator anim=new Animator();Group overlay=new Group(),decor=new Group();View source=new View();List<Object> cards=new ArrayList<>(),live=new ArrayList<>();}
    static final Handler handler=new Handler();
    static Runnable pending;
    static Fan fan;
    // PRODUCTION_CANCEL
    // PRODUCTION_CLOSE
    public static void main(String[] args) {
        pending=()->{throw new AssertionError("Sticker fan reopened after chat pause");};handler.queue.add(pending);
        close();
        if(pending!=null||!handler.queue.isEmpty())throw new AssertionError("Closing chat did not cancel pending sticker hold");
        Fan previous=new Fan();fan=previous;close();
        if(previous.source.parent.intercepted)throw new AssertionError("Sticker fan left parent touch interception disabled");
        if(fan!=null)throw new AssertionError("Sticker fan remains active");
        close();
        System.out.println("Quick sticker lifecycle: all checks passed");
    }
}
