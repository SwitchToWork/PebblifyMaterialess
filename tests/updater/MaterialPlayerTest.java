import java.util.*;

public class MaterialPlayerTest {
    static class TLRPC { static class Document {long id;Document(long id){this.id=id;}} }
    static class MessageObject {
        int currentAccount, id;
        long eventId;
        boolean isRepostPreview;
        TLRPC.Document document;
        MessageObject(int account, int message, long doc) {
            currentAccount=account;id=message;
            document=doc==0?null:new TLRPC.Document(doc);
        }
        int getId(){return id;}
        long getDialogId(){return -9000000000L;}
        TLRPC.Document getDocument(){return document;}
        boolean isMusic(){return true;}
    }
    static class SharedConfig {static boolean shuffleMusic,playOrderReversed=true;}
    static class TextUtils {static boolean equals(String a,String b){return Objects.equals(a,b);}}
    static class MediaController {
        static final MediaController instance=new MediaController();
        static MediaController getInstance(){return instance;}
        MessageObject playingMessageObject, selected;
        Object audioPlayer=new Object(), videoPlayer;
        boolean downloadingCurrentMessage;
        // MEDIA
        Object currentSavedMusicList;
        final ArrayList<MessageObject> list=new ArrayList<>();
        ArrayList<MessageObject> getPlaylist(){return list;}
        MessageObject getPlayingMessageObject(){return playingMessageObject;}
        boolean isMessagePaused(){return false;}
        void playMessage(MessageObject mo){selected=mo;}
        void pauseMessage(MessageObject mo){selected=mo;}
        void findMessageInPlaylistAndPlay(MessageObject mo){selected=mo;}
        boolean movePlaylistItem(int from,int to){list.add(to,list.remove(from));return true;}
    }
    static class PlayerArt {
        // ART
        static Bitmap fileCover(MessageObject mo){return null;}
        static boolean needsArtwork(MessageObject mo){return true;}
        static ImageLocation thumbLocation(MessageObject mo){return null;}
        static ImageLocation fullLocation(MessageObject mo){return null;}
        static final List<java.util.function.IntConsumer> seeds=new ArrayList<>();
        static void requestSeed(MessageObject mo,Bitmap b,int fallback,java.util.function.IntConsumer cb){seeds.add(cb);}
    }
    static class Bitmap {}
    static class BitmapDrawable {BitmapDrawable(Object res, Bitmap bitmap){}}
    static class ImageLocation {static ImageLocation getForPath(String s){return new ImageLocation();}}
    static class PlayerArtwork {
        static String url;
        static String cached(MessageObject mo){return url;}
        static final List<java.util.function.Consumer<String>> requests=new ArrayList<>();
        static void fetch(MessageObject mo,java.util.function.Consumer<String> cb){requests.add(cb);}
    }
    static class Cover {
        String currentKey;
        MessageObject message, displayed, tinted;
        int fallbackSeed;
        interface Listener {void onSeed(MessageObject mo, int value);}
        Listener listener=(mo,v)->tinted=mo;
        Object getResources(){return null;}
        void setImageDrawable(Object d){displayed=null;}
        void setImageBitmap(Bitmap b){}
        void setImage(Object... args){displayed=(MessageObject)args[args.length-1];}
        // COVER
    }
    final int account=1;
    final ArrayList<MessageObject> items=new ArrayList<>();
    final MaterialPlayerTest adapter=this;
    int getItemCount(){return items.size();}
    void notifyItemMoved(int a,int b){}
    void notifyDataSetChanged(){}
    boolean closed;
    void dismiss(){closed=true;}
    void updateSubtitle(){}
    // QUEUE
    public static void main(String[] args){
        MediaController mc=MediaController.getInstance();
        MaterialPlayerTest queue=new MaterialPlayerTest();
        List<String> failures=new ArrayList<>();
        for(long doc:new long[]{0,789}){
            MessageObject a=new MessageObject(0,27,doc),b=new MessageObject(1,27,doc);
            mc.playingMessageObject=b;
            if(PlayerArt.isPlaying(a))failures.add("foreign cover "+doc);
            if(mc.isPlayingMessage(a)||mc.isSamePlayingMessage(a))failures.add("foreign playback "+doc);
            a.eventId=b.eventId=5;
            if(mc.isPlayingMessage(a))failures.add("foreign event "+doc);
            a.eventId=b.eventId=0;
            if(PlayerArt.key(a).equals(PlayerArt.key(b)))failures.add("foreign seed "+doc);
            MessageObject copy=new MessageObject(1,27,doc);
            mc.list.clear(); mc.list.add(a);mc.list.add(copy);
            queue.syncItems(true);
            if(currentItem()!=copy)failures.add("wrong account highlighted "+doc);
            if(queue.indexOfPlaying()!=1)failures.add("reloaded track not scrolled into view "+doc);
            if(!mc.isPlayingMessage(copy))failures.add("reloaded message lost");
            b.eventId=4;copy.eventId=5;
            if(mc.isPlayingMessage(copy))failures.add("different events");
            if(doc==0 && PlayerArt.key(copy).equals(PlayerArt.key(b)))failures.add("event cover");
            b.eventId=copy.eventId=0;
            Cover cover=new Cover();
            cover.setMessage(b);
            cover.onBitmap(new Bitmap());
            cover.setMessage(copy);
            PlayerArt.seeds.remove(0).accept(23);
            if(cover.message!=copy || cover.tinted!=copy)failures.add("same key kept stale owner "+doc);
            PlayerArtwork.url="cover";
            for(var callback:List.copyOf(PlayerArtwork.requests))callback.accept(PlayerArtwork.url);
            if(cover.displayed!=copy)failures.add("cover updated obsolete object "+doc);
            PlayerArtwork.requests.clear();PlayerArtwork.url=null;
            cover.onBitmap(new Bitmap());cover.setMessage(null);cover.tinted=null;
            PlayerArt.seeds.remove(0).accept(24);
            if(cover.tinted!=null||cover.displayed!=null)failures.add("cover rebounded after reset");
        }
        MessageObject first=new MessageObject(1,1,1),second=new MessageObject(1,2,2),third=new MessageObject(1,3,3);
        mc.playingMessageObject=second;
        for(boolean reverse:new boolean[]{false,true}) {
            SharedConfig.playOrderReversed=reverse;
            mc.list.clear();mc.list.addAll(List.of(first,second,third));queue.syncItems(true);
            if(!queue.moveItem(0,2))failures.add("valid move rejected");
            List<MessageObject> expected=new ArrayList<>(mc.list);
            if(!reverse)Collections.reverse(expected);
            if(!expected.equals(queue.items))failures.add("queue out of sync");
            Collections.swap(mc.list,0,2);
            List<MessageObject> before=new ArrayList<>(mc.list);
            if(queue.moveItem(0,2)||!mc.list.equals(before))failures.add("moved stale track");
            mc.selected=null;queue.onItemClick(0);
            if(mc.selected!=null||!queue.items.containsAll(before))failures.add("stale click");
            queue.onItemClick(0);
            if(mc.selected!=queue.itemAt(0))failures.add("valid click");
        }
        mc.playingMessageObject=new MessageObject(0,2,2);
        mc.selected=null; queue.onItemClick(0);
        if(!queue.closed||mc.selected!=null||queue.moveItem(0,2))failures.add("inactive queue still controls playback");
        if(!failures.isEmpty())throw new AssertionError(failures);
    }
}
