public class InputPlateBlurTest {
    static class View {}
    static class ChatActivityEnterView extends View {int getWidth(){return 900;}int getHeight(){return 120;}}
    static class Canvas {void save(){}void clipPath(Path path){}void drawPaint(Paint paint){}void restore(){}}
    static class RectF {RectF(int l,int t,int r,int b){}}
    static class Path {enum Direction {CW}void addRoundRect(RectF rect,float[] radii,Direction direction){}}
    static class Paint {void setColor(int color){}}
    static class Drawable {int draws;void setBounds(int l,int t,int r,int b){}void draw(Canvas canvas){draws++;}}
    static class Glass extends Drawable {void setRadius(int radius){}void setShadowAlpha(float alpha){}}
    static class BlurredBackgroundDrawableViewFactory {final Glass glass=new Glass();Glass create(View view,Object colors){return glass;}}
    static class State {boolean plateInDraw=true;Drawable plateDrawable=new Drawable();int plateTopInset,plateExtra,plateArgb;float[] plateRadii=new float[8];Glass plateGlass;BlurredBackgroundDrawableViewFactory glassFactory=new BlurredBackgroundDrawableViewFactory();}
    static class BuiltInFeatures {static boolean blur=true;static boolean inputPlateBlur(){return blur;}}
    static class FileLog {static void e(Throwable error){throw new AssertionError(error);}}
    static final boolean BLUR=true;
    static boolean blurFailed;
    static final Object PLATE_GLASS_COLORS=new Object();
    static final java.util.Map<ChatActivityEnterView,State> STATES=new java.util.HashMap<>();
    static boolean enabled(){return true;}
    static Object field(Object view,String name){return null;}
    // PRODUCTION_DRAW
    public static void main(String[] args){
        ChatActivityEnterView view=new ChatActivityEnterView();State state=new State();STATES.put(view,state);
        drawPlate(view,new Canvas());
        if(state.glassFactory.glass.draws!=1)throw new AssertionError("Enabled input blur did not draw");
        BuiltInFeatures.blur=false;
        drawPlate(view,new Canvas());
        if(state.glassFactory.glass.draws!=1||state.plateDrawable.draws!=1)throw new AssertionError("Disabled input blur still draws the glass");
        BuiltInFeatures.blur=true;
        drawPlate(view,new Canvas());
        if(state.glassFactory.glass.draws!=2)throw new AssertionError("Input blur did not resume");
        System.out.println("Input plate blur setting: all checks passed");
    }
}
