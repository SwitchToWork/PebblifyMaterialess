import static app.materialless.expressivetest.AndroidUtilities.dp;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.FrameLayout;

class GlassFadeBlurredDrawable {
    // DOWNSAMPLED
}

/** The list begins below the bar. A scrolled row is kept above its viewport as in ProfileActivity. */
class HeaderCapture extends FrameLayout {
    final GlassCaptureSourceCanvas source = new GlassCaptureSourceCanvas();
    final ProfileHeader header;
    final View row;
    final int bar = dp(56);
    int captured;

    HeaderCapture(Context c) {
        super(c);
        setBackgroundColor(Color.BLACK);
        FrameLayout list=new FrameLayout(c);
        list.setClipChildren(false);
        LayoutParams lp=new LayoutParams(-1,bar*2);
        lp.topMargin=bar;
        addView(list,lp);
        row=new View(c);
        list.addView(row,-1,bar*3);
        row.setTranslationY(-bar);
        ViewGroupPartRenderer renderer=new ViewGroupPartRenderer(list,this,(canvas,v,time)->{
            int save=canvas.save();canvas.translate(v.getX(),v.getY());v.draw(canvas);canvas.restoreToCount(save);
            captured++;return true;
        });
        renderer.ignoreBlurCap=true;
        source.setRootView(this);
        source.setCapture(renderer);
        source.setAllowDownsample(true);
        header=new ProfileHeader(c);
        BlurredBackgroundDrawableViewFactory factory=new BlurredBackgroundDrawableViewFactory(){
            @Override BlurredBackgroundDrawable create(View view,Object colors){
                return new BlurredBackgroundDrawable(){
                    @Override boolean shouldHaveDisplayList(){return true;}
                    @Override public void draw(Canvas canvas){
                        Rect r=getBounds();
                        source.getSource(GlassCaptureSourceCanvas.SourceIndex.FROSTED_GLASS).draw(canvas,r.left,r.top,r.right,r.bottom);
                    }
                };
            }
        };
        header.setBackground(PlateStyle.header(header,factory,null));
        addView(header,-1,bar);
    }

    void capture(int color,Runnable submitted){
        row.setBackgroundColor(color);
        GlassPositionsArray positions=new GlassPositionsArray();
        positions.add(0,0,getWidth(),bar);
        source.setPositions(positions);source.invalidate();
        getViewTreeObserver().registerFrameCommitCallback(submitted);
        header.invalidate();
    }
}
