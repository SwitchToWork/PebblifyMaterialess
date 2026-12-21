import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;
import android.widget.ImageView;
import java.util.ArrayList;

// Local previews stand in for network documents and the image loader. The tab strip,
// its click listeners, layout, locks, selection and observer lifecycle run on Android.
class UserConfig {
    static int selectedAccount;
    static UserConfig getInstance(int account){return new UserConfig();}
    boolean isPremium(){return false;}
}
class NekoConfig {
    static NekoConfig disableTrending=new NekoConfig();
    static boolean hide;
    boolean Bool(){return hide;}
}
class TLRPC {
    static class StickerSet {long id,thumb_document_id;String title;}
    static class Document {long id;}
}
class EmojiView {
    static class EmojiPack {
        int resId;boolean installed=true,free,enabledForNonPremium,featured,forGroup;
        Long thumbDocumentId;Object needLoadSet;
        TLRPC.StickerSet set=new TLRPC.StickerSet();
        ArrayList<TLRPC.Document> documents=new ArrayList<>();
        EmojiPack(long id){set.id=id;set.title="Pack "+id;thumbDocumentId=id+100;}
    }
}
class MediaDataController {
    static int TYPE_EMOJIPACKS;
    static MediaDataController getInstance(int account){return new MediaDataController();}
    boolean areStickersLoaded(int type){return true;}
    void getStickerSet(Object set,boolean force){}
}
class SelectAnimatedEmojiDialog {
    static int TYPE_AVATAR_CONSTRUCTOR=1,TYPE_TOPIC_ICON=2,TYPE_CHAT_REACTIONS=3,TYPE_FOLDER_ICON=4,
            TYPE_SET_REPLY_ICON=5,TYPE_SET_REPLY_ICON_BOTTOM=6,TYPE_REACTIONS=7;
}
class LocaleController {static boolean isRTL; static String getString(int key){return "Title";}}
class MessageObject {
    static boolean isFreeEmoji(TLRPC.Document d){return false;}
    static String findAnimatedEmojiEmoticon(TLRPC.Document d,Object fallback){return null;}
}
class ColorUtils {
    static int blendARGB(int a,int b,float f){return (int)new android.animation.ArgbEvaluator().evaluate(f,a,b);}
    static int setAlphaComponent(int c,int a){return c&0xffffff|a<<24;}
}
class AnimatedFloat { AnimatedFloat(View v,int ms,Object i){} float set(float v){return v;} }
class HwEmojis {static boolean grab(View v){return false;}static boolean isHwEnabledOrPreparing(){return false;}}
class ImageLocation {static Object getForStickerSet(Object s){return s;}}
class ImageReceiver {
    Drawable getDrawable(){return null;}
    ImageReceiver getAnimation(){return null;} ImageReceiver getLottieAnimation(){return null;}
    void seekTo(int n,boolean force){} void startAnimation(){} void stop(){} void setCurrentFrame(int i){}
}
class BackupImageView extends ImageView {
    BackupImageView(Context c){super(c);}
    boolean applyAttach;
    ImageReceiver receiver=new ImageReceiver();
    ImageReceiver getImageReceiver(){return receiver;}
    void setImage(Object s,String k,Object d,Object p,Object pack){setImageDrawable(new ColorDrawable(Color.GREEN));}
    void clearImage(){}
    public void onAttachedToWindow(){} public void onDetachedFromWindow(){}
}
class AnimatedEmojiDrawable extends ColorDrawable {
    static int CACHE_TYPE_TAB_STRIP;
    int observers;
    static AnimatedEmojiDrawable make(int a,int t,Object d){return new AnimatedEmojiDrawable();}
    static TLRPC.Document findDocument(int account,long id){return null;}
    ImageReceiver getImageReceiver(){return null;}
    boolean canOverrideColor(){return false;}
    void addView(View v){observers++;} void removeView(View v){observers--;}
}
class PremiumLockIconView extends ImageView {
    static int TYPE_STICKERS_PREMIUM_LOCKED;
    PremiumLockIconView(Context c,int type,Object provider){super(c);}
    ImageReceiver receiver;
    boolean done(){return false;} void setImageReceiver(ImageReceiver r){receiver=r;} void setColor(int c){}
    ImageReceiver getImageReceiver(){return receiver;} void resetColor(){}
}
class RLottieDrawable extends ColorDrawable {
    RLottieDrawable(int id,int w,int h,boolean b,Object o){}
    void setMasterParent(View v){} void setAllowDecodeSingleFrame(boolean b){}
    boolean isRunning(){return false;} void setProgress(float f){} void start(){}
}
