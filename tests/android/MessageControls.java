import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import java.util.ArrayList;

class ChatActivity {
    RecyclerView list;
    ChatActivity(Context context){list=new RecyclerView(context);}
    RecyclerView getChatListView(){return list;}
}
class RecyclerView extends FrameLayout {
    static final int SCROLL_STATE_IDLE=0;
    int state;
    final ArrayList<OnChildAttachStateChangeListener> listeners=new ArrayList<>();
    RecyclerView(Context c){super(c);}
    int getScrollState(){return state;}
    interface OnChildAttachStateChangeListener {
        void onChildViewAttachedToWindow(View v);
        void onChildViewDetachedFromWindow(View v);
    }
    void addOnChildAttachStateChangeListener(OnChildAttachStateChangeListener l){listeners.add(l);}
    void removeOnChildAttachStateChangeListener(OnChildAttachStateChangeListener l){listeners.remove(l);}
    ChatMessageCell insert(){
        ChatMessageCell cell=new ChatMessageCell(getContext());addView(cell,200,50);
        for(var listener:listeners)listener.onChildViewAttachedToWindow(cell);
        return cell;
    }
    void frame(){
        measure(MeasureSpec.makeMeasureSpec(400,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(600,MeasureSpec.EXACTLY));
        layout(0,0,400,600);getViewTreeObserver().dispatchOnPreDraw();
    }
}
class ChatActivityEnterView {int transitions;void startMessageTransition(){transitions++;}}
class MessageObject {
    int currentAccount;TLRPC.Document document;
    TLRPC.Document getDocument(){return document;}
    static String getArtworkUrl(TLRPC.Document document,boolean small){return null;}
    boolean voice,out;
    boolean isVoice(){return voice;}
    boolean isOutOwner(){return out;}
}
class ChatMessageCell extends View {
    final MessageObject message=new MessageObject();
    final android.util.Property<View,Float> ANIMATION_OFFSET_X=View.TRANSLATION_X;
    boolean ignoreAlpha;
    ChatMessageCell(Context c){super(c);}
    MessageObject getMessageObject(){return message;}
    ChatMessageCell getTransitionParams(){return this;}
    Object getCurrentMessagesGroup(){return null;}
    int getBackgroundDrawableLeft(){return 0;}
    int getBackgroundDrawableRight(){return getWidth();}
    int getBackgroundDrawableBottom(){return getHeight();}
    boolean drawBackgroundInParent(){return false;}
    void setAnimationOffsetX(float offset){setTranslationX(offset);}
}
