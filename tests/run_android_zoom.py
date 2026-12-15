"""Run the camera zoom control with real Android input and drawing, without a camera device."""
import re
import sys
import tempfile
import zipfile
from pathlib import Path

from java_source import java_block
from run_android_formatting import GRADLE, between, run_instrumentation, source

PACKAGE = 'app.materialless.zoomtest'


def generate(out):
    for name in ['CameraZoomSliderView', 'InstantCameraZoomSlider']:
        code = source('app/exteraless/camera/' + name + '.java')
        code = re.sub(r'^(package |import (org\.telegram|app\.exteraless|androidx\.(?:camera|lifecycle)|android\.hardware)\.).*$', '', code, flags=re.M)
        code = re.sub(r'app\.exteraless\.(?:chats|appearance)\.', '', code).replace('    private ', '    ')
        (out / (name + '.java')).write_text('package ' + PACKAGE + ';\n' + code, 'utf8')
    camera = source('org/telegram/ui/Components/InstantCameraView.java')
    switch = between(camera, 'switchCameraButton.setOnClickListener(v -> {', 'flashButton = new FlashViews.')
    methods = ('void installCameraSwitch(){' + switch + '}\n'
               + java_block(camera, 'private void cancelCameraFlip()')
               + java_block(camera, 'private boolean checkPointerIds(')
               + between(camera, 'private static final double ZOOM_STEP_BASE', 'public interface Delegate {')
               + between(camera, 'private float getCurrentZoom()', 'public void setUseFrontCamera('))
    methods = re.sub(r'app\.exteraless\.(?:chats|camera|appearance)\.', '', methods).replace('private ', '')
    adapters = Path(__file__).with_name('android').joinpath('ZoomAdapters.java').read_text('utf-8')
    (out / 'ZoomAdapters.java').write_text(adapters.replace('// CONTROLS', methods), 'utf8')
    (out / 'ZoomTest.java').write_text('''package app.materialless.zoomtest;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import java.io.*;
import java.util.*;
import static app.materialless.zoomtest.AndroidUtilities.dp;

class MaterialMotion {static boolean motion;static boolean enabled(){return motion;}}
class AndroidUtilities {
    static float density;
    static int dp(float v){return (int)Math.ceil(density*v);}
    static Typeface bold(){return Typeface.DEFAULT_BOLD;}
    static void runOnUIThread(Runnable r){r.run();}
}
class CubicBezierInterpolator extends android.view.animation.PathInterpolator {
    static final CubicBezierInterpolator DEFAULT=new CubicBezierInterpolator(.25f,.1f,.25f,1f);
    static final CubicBezierInterpolator EASE_OUT_QUINT=new CubicBezierInterpolator(.23f,1f,.32f,1f);
    CubicBezierInterpolator(float a,float b,float c,float d){super(a,b,c,d);}
}
public class ZoomTest extends Instrumentation {
    public static class Host extends Activity {}
    static class Zoom extends CameraZoomSliderView {
        Zoom(Context c){super(c);}
        public boolean drawPillBackground(Canvas c,RectF r,float radius){return false;}
    }
    int count;
    List<String> failures=new ArrayList<>();
    String error;
    void check(boolean ok,String name){if(!ok)failures.add(name);else count++;}
    void touch(CameraZoomSliderView v,int action,float x){
        MotionEvent event=MotionEvent.obtain(0,action==MotionEvent.ACTION_DOWN?0:12,action,x,v.compactBounds.centerY(),0);
        v.onTouchEvent(event);event.recycle();
    }
    void sessions(Host host){
        MaterialMotion.motion=false;
        InstantCameraZoomSlider v=new InstantCameraZoomSlider(host,null);
        host.setContentView(v);
        v.setOpenAlpha(1f);
        v.bindSession(new CameraSession(true),0f);
        check(v.appearAnimator==null&&v.getAlpha()==1f,"appearance ignored reduced motion");
        check(Arrays.equals(v.toggleStops,new float[]{1f,2f}),"Camera1 front used rear stops");
        v.bindSession(new CameraSession(false),0f);
        check(Arrays.equals(v.toggleStops,new float[]{1f,2f,5f}),"Camera1 rear stops");
        v.measure(View.MeasureSpec.makeMeasureSpec(dp(240),View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(dp(120),View.MeasureSpec.EXACTLY));
        v.layout(0,0,dp(240),dp(120));
        v.applyZoom(5f);v.beginPinchZoomGesture();
        check(!v.zoomFlushScheduled,"pending zoom overrides pinch");v.endPinchZoomGesture();
        CameraXSession session=new CameraXSession();v.bindSession(session);
        v.setCameraXZoomRatio(2f);v.setCameraXZoomRatio(Float.NaN);v.setCameraXZoomRatio(Float.POSITIVE_INFINITY);
        check(session.ratio==2f&&v.getZoom()==2f,"invalid CameraX ratio forwarded");
        v.applyZoom(5f);v.beginCameraSwitch();v.flushPendingZoom();
        check(session.ratio==2f&&!v.zoomFlushScheduled,"pending zoom reached next lens");
        v.bindSession(session);
        check(v.isEnabled()&&v.zoomAnimator==null&&!v.widthSpring.isRunning(),"switch did not settle");
        v.unbindSession();
        check(v.getVisibility()==View.GONE&&session.camera.state.observer==null,"unbind left observer or slider");
        CameraControls controls=new CameraControls(host,v);
        controls.useRatioZoom=true;controls.useCameraX=true;controls.cameraXSession=session;
        session.ratio=1f;v.bindSession(session);controls.adjustZoom(true);
        check(session.ratio>1f&&controls.volumeZoomAnimator==null,"volume key ignored reduced motion");
        controls.cancelZoomAnimations();controls.pinchScale=3f;session.ratio=3f;controls.lockedZoom=0f;controls.hasLockedZoom=false;
        controls.finishZoom();
        check(controls.finishZoomTransition==null&&session.ratio==1f,"pinch return ignored reduced motion");
        controls.cancelZoomAnimations();session.ratio=.5f;v.setZoom(.5f);controls.onZoomSliderChanged(.5f,true);
        controls.pinchScale=3f;session.ratio=3f;controls.finishZoom();
        if(controls.finishZoomTransition!=null)controls.finishZoomTransition.end();
        check(session.ratio==.5f,"explicit wide-angle selection lost after pinch");
        v.unbindSession();session.ratio=1f;controls.applyLockedZoomToCamera();
        check(session.ratio==.5f&&v.getZoom()==.5f,"explicit selection lost on rebind");
        controls.isInPinchToZoomTouchMode=true;controls.maybePinchToZoomTouchMode=true;
        controls.resetZoomOnCameraSwitch();
        check(!controls.isInPinchToZoomTouchMode&&!controls.maybePinchToZoomTouchMode,"pinch survived switch");
        MotionEvent.PointerProperties[] props=new MotionEvent.PointerProperties[3];
        MotionEvent.PointerCoords[] coords=new MotionEvent.PointerCoords[3];
        for(int i=0;i<3;i++){props[i]=new MotionEvent.PointerProperties();props[i].id=i;coords[i]=new MotionEvent.PointerCoords();}
        for(int up=0;up<3;up++){
            MotionEvent e=MotionEvent.obtain(0,10,MotionEvent.ACTION_POINTER_UP|(up<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),3,props,coords,0,0,1,1,0,0,0,0);
            check(controls.checkPointerIds(e)==(up!=2),"wrong pinch pointer "+up);e.recycle();
        }
        controls.applyLockedZoomToCamera();
        check(session.ratio==1f&&v.getZoom()==1f,"new camera retained previous selection");
        v.unbindSession();MaterialMotion.motion=true;v.bindSession(new Camera2Session());
        check(v.appearAnimator!=null,"appearance animation missing");
        v.unbindSession();
        controls.installCameraSwitch();controls.bothCameras=true;
        MaterialMotion.motion=false;controls.switchCameraButton.performClick();
        check(controls.swaps==1&&!controls.flipAnimationInProgress,"reduced motion deferred camera swap");
        MaterialMotion.motion=true;controls.swaps=0;controls.switchCameraButton.performClick();
        android.animation.ValueAnimator first=controls.cameraFlipAnimator;
        controls.switchCameraButton.performClick();
        check(first!=null&&first==controls.cameraFlipAnimator,"multiple simultaneous flips");
        controls.cameraThread=null;
        if(first!=null)first.end();
        check(controls.swaps==0&&!controls.flipAnimationInProgress,"late swap after camera shutdown");
        controls.cameraThread=new Object();controls.switchCameraButton.performClick();
        controls.cancelCameraFlip();
        check(controls.swaps==0&&!controls.flipAnimationInProgress&&controls.cameraFlipAnimator==null&&controls.cameraContainer.getRotationY()==0f,"cancelled swap");
        controls.switchCameraButton.performClick();controls.cameraFlipAnimator.end();
        check(controls.swaps==1&&!controls.flipAnimationInProgress,"successful dual camera swap");
        controls.bothCameras=false;controls.swaps=0;
        controls.switchCameraButton.performClick();
        if(controls.cameraFlipAnimator!=null)controls.cameraFlipAnimator.end();
        check(controls.swaps==1&&!controls.flipAnimationInProgress,"sequential swap count");
    }
    void run(Host host)throws Exception{
        AndroidUtilities.density=host.getResources().getDisplayMetrics().density;
        Zoom v=new Zoom(host);host.setContentView(v);
        float[] stops={.5f,1f,2f,3f,5f};
        for(int width:new int[]{200,240,320,411}){
            v.setZoomConfiguration(.5f,5f,stops,stops,5f,false);
            v.measure(View.MeasureSpec.makeMeasureSpec(dp(width),View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(dp(120),View.MeasureSpec.EXACTLY));
            v.layout(0,0,dp(width),dp(120));
            Bitmap bitmap=Bitmap.createBitmap(dp(width),dp(120),Bitmap.Config.ARGB_8888);
            bitmap.eraseColor(0xff4d5f74);v.draw(new Canvas(bitmap));
            try(OutputStream output=getTargetContext().openFileOutput("zoom-"+width+".png",0)){bitmap.compress(Bitmap.CompressFormat.PNG,100,output);}
            check(v.compactBounds.contains(v.selectorBounds),"selector outside "+width+" "+v.selectorBounds+" vs "+v.compactBounds);
            for(int i=0;i<stops.length;i++){
                float x=v.compactBounds.left+(i+.5f)*v.compactBounds.width()/stops.length;
                check(v.findToggleIndexAt(x)==i,"touch at "+width+" index "+i);
                touch(v,0,x);touch(v,1,x);v.draw(new Canvas(bitmap));
                check(v.getZoom()==stops[i]&&Math.abs(v.selectorBounds.centerX()-x)<1f,"wrong selection at "+width+" index "+i);
            }
            bitmap.recycle();
        }
        v.setZoom(1f,false);v.setExpanded(true,true);
        check(v.expandedProgress==1f&&!v.widthSpring.isRunning(),"reduced motion ignored");
        v.setExpanded(true,false);
        float x=v.rulerBounds.centerX();
        touch(v,0,x);touch(v,2,x-dp(16));float mid=v.getZoom();touch(v,1,x-dp(48));
        check(v.getZoom()>mid,"lost last drag coordinate");
        v.setZoom(1f);touch(v,0,x);touch(v,1,x-dp(32));
        check(v.getZoom()>1f,"fast drag interpreted as opposite ruler tap");
        v.setExpanded(false,false);
        x=v.compactBounds.centerX();
        touch(v,0,x);touch(v,3,x);v.longPressRunnable.run();
        check(!v.expanded&&!v.dragging&&!v.isPressed(),"cancel leaked a gesture");
        touch(v,0,x);v.setZoomConfiguration(1f,4f,new float[]{1f,2f},new float[]{1f,2f,4f},1f,false);
        v.longPressRunnable.run();check(!v.dragging&&!v.isPressed(),"old gesture reached next lens");
        touch(v,3,x);v.setExpanded(false,false);
        v.setEnabled(false);
        check(!v.performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK,null)&&!v.expanded,"disabled slider opened");
        check(!v.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD,null)&&v.getZoom()==1f,"disabled zoom changed");
        v.setEnabled(true);v.setZoom(1f,false);
        Bundle args=new Bundle();args.putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,Float.NaN);
        check(!v.performAccessibilityAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(),args)&&v.getZoom()==1f,"nonfinite progress");
        args.putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,3.5f);
        check(v.performAccessibilityAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(),args)&&v.getZoom()==3.5f,"valid progress rejected");
        v.setZoom(2f,false);v.setZoom(Float.NaN,false);check(v.getZoom()==2f,"invalid zoom");
        v.setZoomConfiguration(1f,8f,stops,stops,Float.NaN,false);
        check(v.getZoom()==2f&&v.getMaximumZoom()==4f,"invalid configuration accepted");
        MaterialMotion.motion=true;
        v.setZoomConfiguration(.5f,5f,stops,stops,1f,false);v.selectToggle(4);
        check(v.zoomAnimator!=null,"enabled animation missing");
        v.setZoomConfiguration(1f,4f,stops,stops,1f,false);
        check(v.zoomAnimator==null,"previous lens animation alive");
        v.selectToggle(1);v.zoomAnimator.end();
        check(v.getZoom()==2f&&v.zoomAnimator==null,"animation did not reach target");
        sessions(host);
        if(!failures.isEmpty())throw new AssertionError(failures.toString());
    }
    public void onCreate(Bundle args){start();}
    public void onStart(){
        Host host=(Host)startActivitySync(new Intent(getTargetContext(),Host.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        runOnMainSync(()->{try{run(host);}catch(Throwable t){error=android.util.Log.getStackTraceString(t);}finally{host.finish();}});
        Bundle result=new Bundle();result.putString("stream",error==null?count+" Android zoom checks passed":error);finish(error==null?-1:0,result);
    }
}
''', 'utf8')


if __name__ == '__main__':
    with tempfile.TemporaryDirectory() as temp:
        spring = next((GRADLE / 'caches/modules-2/files-2.1/androidx.dynamicanimation/dynamicanimation').glob('*/*/*.aar'))
        jar = Path(temp) / 'spring.jar'
        with zipfile.ZipFile(spring) as aar:
            jar.write_bytes(aar.read('classes.jar'))
        modules = GRADLE / 'caches/modules-2/files-2.1'
        collection = next((modules / 'androidx.collection/collection-jvm').glob('*/*/collection-jvm-*.jar'))
        stdlib = next((modules / 'org.jetbrains.kotlin/kotlin-stdlib').glob('*/*/kotlin-stdlib-*.jar'))
        run_instrumentation(sys.argv[1], PACKAGE, 'ZoomTest', 'zoom', generate, [jar,collection,stdlib], screenshots=Path(sys.argv[2]),
                            components='<activity android:name=".ZoomTest$Host" android:theme="@android:style/Theme.Material.NoActionBar"/>')
