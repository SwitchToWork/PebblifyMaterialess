import java.util.*;

class PreviewParent {protected void onDetachedFromWindow(){}}

public class DoubleTapAnimationTest extends PreviewParent {
    @interface SuppressLint {String value();}
    static class Animator {}
    static class AnimatorListenerAdapter {public void onAnimationEnd(Animator animation){}}
    static class ValueAnimator extends Animator {
        static final List<ValueAnimator> created=new ArrayList<>();
        interface UpdateListener {void update(ValueAnimator animator);}
        final List<AnimatorListenerAdapter> listeners=new ArrayList<>();
        int starts;boolean canceled;float value;
        static ValueAnimator ofFloat(float... values){ValueAnimator animator=new ValueAnimator();created.add(animator);return animator;}
        ValueAnimator setDuration(long value){return this;}
        void setStartDelay(long delay){}void setInterpolator(Object interpolator){}
        void addUpdateListener(UpdateListener listener){}
        void addListener(AnimatorListenerAdapter listener){listeners.add(listener);}
        void removeAllListeners(){listeners.clear();}void removeAllUpdateListeners(){}
        void start(){starts++;}void setFloatValues(float... values){}Float getAnimatedValue(){return value;}
        void cancel(){canceled=true;end();}
        void end(){for(AnimatorListenerAdapter listener:new ArrayList<>(listeners))listener.onAnimationEnd(this);}
    }
    static class Easings {static final Object easeInOutQuad=new Object();}
    static class HapticFeedbackConstants {static final int KEYBOARD_TAP=1,FLAG_IGNORE_GLOBAL_SETTING=2;}
    static class Parent {protected void onDetachedFromWindow(){}}
    // PRODUCTION_FIELDS
    int haptics;
    static int incomingAction(){return 2;}static int outgoingAction(){return 3;}static int iconFor(int action){return action;}
    void invalidate(){}void performHapticFeedback(int kind,int flags){haptics++;}
    // PRODUCTION_ANIMATIONS
    public static void main(String[] args){
        DoubleTapAnimationTest cell=new DoubleTapAnimationTest();cell.updateIcons(0,true);
        List<ValueAnimator> first=new ArrayList<>(ValueAnimator.created);
        for(ValueAnimator animation:first)animation.end();
        for(int index=0;index<first.size();index++)if(first.get(index).starts!=(index%5==0||index%5==2?1:2))throw new AssertionError("One preview row restarted another row's animation");
        cell.updateIcons(1,true);
        for(int index=0;index<5;index++)if(!first.get(index).canceled)throw new AssertionError("A replaced preview animation kept running");
        cell.updateIcons(0,false);
        for(ValueAnimator animation:ValueAnimator.created)if(!animation.canceled)throw new AssertionError("Immediate update retained an old animation");
        for(float progress:cell.circleProgress)if(progress!=0)throw new AssertionError("Immediate update left a visible ring");
        cell.updateIcons(0,true);cell.onDetachedFromWindow();
        for(ValueAnimator animation:ValueAnimator.created)if(!animation.canceled)throw new AssertionError("Detached preview retained an animation");
        System.out.println("Double-tap preview animation isolation: all checks passed");
    }
}
