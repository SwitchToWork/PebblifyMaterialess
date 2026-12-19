import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.StateSet;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;
import static app.materialless.materialtest.AndroidUtilities.dp;
import static app.materialless.materialtest.MaterialTest.layout;

class LayoutHelper {
    static final int WRAP_CONTENT=-2,MATCH_PARENT=-1;
    static int size(int n){return n<0?n:dp(n);}
    static FrameLayout.LayoutParams createFrame(int w,int h,int gravity){return createFrame(w,h,gravity,0,0,0,0);}
    static FrameLayout.LayoutParams createFrame(int w,int h,int gravity,int l,int t,int r,int b){
        var p=new FrameLayout.LayoutParams(size(w),size(h),gravity);p.setMargins(dp(l),dp(t),dp(r),dp(b));return p;
    }
    static LinearLayout.LayoutParams createLinear(int w,int h,int gravity){return createLinear(w,h,gravity,0,0,0,0);}
    static LinearLayout.LayoutParams createLinear(int w,int h,int gravity,int l,int t,int r,int b){
        var p=new LinearLayout.LayoutParams(size(w),size(h));p.gravity=gravity;p.setMargins(dp(l),dp(t),dp(r),dp(b));return p;
    }
}
class AnimatedTextView extends TextView {
    boolean animated;
    AnimatedTextView(Context c,boolean a,boolean b,boolean d){super(c);}
    void setAnimationProperties(float f,int a,int b,Object i){}
    void setAllowCancel(boolean b){} void cancelAnimation(){animated=false;}
    void setText(CharSequence text,boolean animate){animated=animate;setText(text);}
    AnimatedTextView getDrawable(){return this;} float getCurrentWidth(){return getWidth();}
}
// Keep Telegram's touch handling, progress conversion and measurement, omitting drawing and timestamps.
class SeekBarView extends View {
    static final int SLIDER_STYLE_MD3=2;
    int selectorWidth=dp(32),thumbSize=dp(24),thumbX,thumbDX,effectiveStyle,separatorsCount,lastTimestampLabelWidth;
    int[] pressedState={android.R.attr.state_pressed};
    float progressToSet=-100,minProgress,transitionProgress,transitionThumbX;
    boolean twoSided,reportChanges,pressed,pressedDelayed;
    Drawable hoverDrawable;
    SeekBarViewDelegate delegate;
    View textViewSwitcher;
    SeekBarView(Context c,boolean percents,Object provider){super(c);textViewSwitcher=new View(c);}
    void updateModernState(){} int getTimestampLabelWidth(){return 0;}
    // PRODUCTION_TOUCH
}
class SimpleTextView extends TextView {
    SimpleTextView(Context c){super(c);}
    int getTextStartX(){return (int)getX();}
}
class Preview extends FrameLayout {
    final Preview actionBar=this;
    SimpleTextView current,other,movingTitle;
    ViewTreeObserver.OnPreDrawListener pendingPosition;
    Preview(Context c){super(c);current=new SimpleTextView(c);addView(current);}
    public boolean isAttachedToWindow(){return true;}
    SimpleTextView getTitleTextView(){return current;}
    SimpleTextView getTitleTextView2(){return other;}
    void frame(int position){current.layout(position,0,position+dp(68),dp(32));getViewTreeObserver().dispatchOnPreDraw();}
    // PRODUCTION_PREVIEW
}
class MaterialControls {
    static void touch(SeekBarView bar,int action,float fraction){
        MotionEvent event=MotionEvent.obtain(0,1,action,bar.getWidth()*fraction,bar.getHeight()/2f,0);
        bar.dispatchTouchEvent(event);event.recycle();
    }
    static void tap(SeekBarView bar,float fraction){
        touch(bar,MotionEvent.ACTION_DOWN,fraction);touch(bar,MotionEvent.ACTION_UP,fraction);
    }
    static void run(MaterialTest test,Context c){
        for(boolean motion:new boolean[]{true,false})for(int style:new int[]{0,SeekBarView.SLIDER_STYLE_MD3}){
            MaterialMotion.motion=motion;
            int[] ticks={0};
            ArrayList<Integer> values=new ArrayList<>();
            AvatarCornersSeekBar corners=new AvatarCornersSeekBar(c,values::add,4,24,"Радиус","Мин","Макс"){
                public boolean performHapticFeedback(int type){ticks[0]++;return true;}
            };
            corners.setValueSuffix("dp");
            corners.setValue(-8);layout(corners,dp(320),dp(112));
            SeekBarView bar=corners.seekBarView;bar.effectiveStyle=style;
            test.check(bar.getProgress()==0 && "Мин".contentEquals(corners.getTextForHeader()),"low value clamped");
            corners.setValue(72);corners.setProgress(.5f);
            test.check(ticks[0]==0&&values.isEmpty()&&"14 dp".contentEquals(corners.getTextForHeader()),"haptic or callback during bind");
            tap(bar,1);tap(bar,1);tap(bar,0);
            test.check(ticks[0]==2&&values.equals(java.util.List.of(24,4)),"repeated endpoint "+values+" ticks="+ticks[0]);
            touch(bar,MotionEvent.ACTION_DOWN,.01f);touch(bar,MotionEvent.ACTION_MOVE,.25f);
            touch(bar,MotionEvent.ACTION_MOVE,.55f);int size=values.size();
            touch(bar,MotionEvent.ACTION_CANCEL,1f);
            test.check(size==3&&values.size()==size&&!bar.pressed&&!bar.captured,"cancelled drag delivered extra value");
            int[] altTicks={0};
            AltSeekbar alt=new AltSeekbar(c,null,10,20,"Размер","Меньше","Больше"){
                public boolean useExactEndpointHaptic(){return true;}
                public boolean performHapticFeedback(int type){altTicks[0]++;return true;}
            };
            alt.setProgress(70);layout(alt,dp(320),dp(112));
            test.check(alt.seekBarView.getProgress()==1&&altTicks[0]==0&&!alt.headerValue.animated,"alt binding");
            alt.setProgress(15);alt.seekBarView.effectiveStyle=style;
            alt.seekBarView.delegate.onSeekBarDrag(false,.98f);
            test.check(altTicks[0]==0 && alt.headerValue.animated==motion,"rounded value or motion setting");
            alt.seekBarView.delegate.onSeekBarDrag(false,1);
            alt.seekBarView.delegate.onSeekBarDrag(true,1);
            test.check(altTicks[0]==1,"exact endpoint repeated or missed");
            tap(alt.seekBarView,0);tap(alt.seekBarView,0);
            test.check(altTicks[0]==2 && "МЕНЬШЕ".contentEquals(alt.headerValue.getText()),"left endpoint feedback");
        }
        Preview p=new Preview(c);p.frame(10);
        AppearanceConfig.center=true;MaterialMotion.motion=true;
        p.updateCentered(true);p.updateCentered(true);p.frame(140);
        test.check(p.current.getTextStartX()==10 && p.pendingPosition==null,"double translation on repeated request");
        p.current.setTranslationX(-50);
        AppearanceConfig.center=false;p.updateCentered(true);p.frame(10);
        test.check(p.current.getTextStartX()==90,"title jumped on reversal");
        p.updateCentered(true);MaterialMotion.motion=false;p.updateCentered(true);p.frame(25);
        test.check(p.current.getTranslationX()==0&&p.movingTitle==null&&p.pendingPosition==null,"motion left running");
        MaterialMotion.motion=true;p.updateCentered(true);SimpleTextView old=p.current;p.current=new SimpleTextView(c);p.frame(115);
        test.check(old.getTranslationX()==0&&p.current.getTranslationX()==0&&p.movingTitle==null,"stale preview callback");
        p.other=old;p.updateCentered(true);test.check(p.pendingPosition==null,"two simultaneous title animations");
        MaterialMotion.motion=false;
    }
}
