import java.util.*;
import java.util.function.Consumer;

public class ShareDestinationTest {
    static final long KEY=-103, DIRECT=1024;
    int currentAccount=3, timestamp; boolean showSendersName;
    Object parentFragment,storyItem;
    String[] sendingText={"link"};
    static boolean comment;static int recipients,parts;
    static class Comment {String getText(){return comment?"comment":"";}int length(){return getText().length();}}
    Comment commentTextView=new Comment();
    ArrayList<MessageObject> sendingMessageObjects;
    ShareDestinationTest timestampCheckbox,switchView,delegate,frameLayout2=this;
    int currentTab;
    Object getTag(){return this;} Object getContext(){return this;} boolean isChecked(){return false;}
    void didShare(){} void dismiss(){} void onSend(Object a,int b,Object c,boolean d){}
    static class TLRPC {
        static class MessageEntity{} static class Dialog{}
        static class TL_forumTopic {long from_id=DIRECT; Object topicStartMessage=new Object();}
    }
    static class MessageObject {boolean isTopicMainMessage;MessageObject(int n,Object msg,boolean a,boolean b){}}
    static class Dialogs extends LinkedHashMap<Long,TLRPC.Dialog> {
        long keyAt(int i){return KEY-i;} TLRPC.Dialog valueAt(int i){return get(keyAt(i));}
    }
    Dialogs selectedDialogs=new Dialogs();
    Map<TLRPC.Dialog,TLRPC.TL_forumTopic> selectedDialogTopics=new HashMap<>();
    static class AlertsCreator {
        static boolean checkSlowMode(Object o,int n,long key,boolean comment){return false;}
        static void ensurePaidMessagesMultiConfirmation(int n,ArrayList<Long> ids,int count,Consumer<Map<Long,Long>> callback){
            assert count==parts+(comment?1:0):"confirmation count per recipient "+count;
            assert ids.size()==recipients;callback.accept(Map.of(KEY,7L,KEY-1,9L));
        }
        static void showSendMediaAlert(int n,Object p,Object o){}
    }
    static class NekoConfig {
        static NekoConfig sendCommentAfterForward=new NekoConfig();boolean enabled;
        boolean Bool(){return enabled;}
    }
    static class DialogObject {
        static long getMessagesStarsPrice(boolean b){return 0;}
        static long getPeerDialogId(long id){return id;}
    }
    static class MessagesController {
        static MessagesController getInstance(int n){return new MessagesController();}
        long getSendPaidMessagesStars(long id){return 7;}boolean isUserContactBlocked(long id){return false;}
        boolean isMonoForum(long id){return topic.equals("direct");}
    }
    static class MediaDataController {
        static MediaDataController getInstance(int n){return new MediaDataController();}
        ArrayList<TLRPC.MessageEntity> getEntities(CharSequence[] text,boolean a){return new ArrayList<>();}
    }
    static String topic;
    static List<String> sent=new ArrayList<>();
    static class SendMessagesHelper {
        static SendMessagesHelper getInstance(int n){assert n==3;return new SendMessagesHelper();}
        static class SendMessageParams {
            long payStars,monoForumPeer,dialog;Object sendingStory,reply;String text;boolean notify;
            static SendMessageParams of(String text,long key,Object a,Object reply,Object c,boolean d,Object e,Object f,Object g,boolean notify,int h,int i,Object j,boolean k){
                SendMessageParams p=new SendMessageParams();p.dialog=key;p.text=text;p.reply=reply;p.notify=notify;return p;
            }
        }
        // SHORT_FORWARD
        int sendMessage(ArrayList<MessageObject> m,long key,boolean sender,boolean hide,boolean sound,int date,int period,MessageObject reply,int time,long price,long peer,Object s){
            record("message",key,peer,reply,sound,price);return 0;
        }
        void sendMessage(SendMessageParams p){record(p.sendingStory!=null?"story":p.text,p.dialog,p.monoForumPeer,p.reply,p.notify,p.payStars);}
        void record(String part,long key,long peer,Object reply,boolean sound,long price){
            assert key==KEY-sent.size()/(comment?2:1) && !sound && price==(key==KEY?7:9) : part+" wrong dialog, sound or price "+price;
            assert (reply!=null)==topic.equals("group") : part+" wrong topic";
            assert peer==(topic.equals("direct")?DIRECT:0):part+" lost destination "+peer;
            sent.add(part);
        }
    }
    // SEND
    public static void main(String[] args){
        ShareDestinationTest t=new ShareDestinationTest();
        String kind=args[0];boolean after=Boolean.parseBoolean(args[1]);topic=args[2];
        NekoConfig.sendCommentAfterForward.enabled=after;
        comment=!args[3].equals("no-comment");recipients=args[3].equals("multiple")?2:1;
        parts=kind.equals("message")&&recipients>1?2:1;
        for(int i=0;i<recipients;i++){
            t.selectedDialogs.put(KEY-i,new TLRPC.Dialog());
            if(!topic.equals("plain"))t.selectedDialogTopics.put(t.selectedDialogs.get(KEY-i),new TLRPC.TL_forumTopic());
        }
        if(kind.equals("message")){t.sendingMessageObjects=new ArrayList<>();for(int i=0;i<parts;i++)t.sendingMessageObjects.add(new MessageObject(3,null,false,false));}
        if(kind.equals("story"))t.storyItem=new Object();
        t.sendInternal(false);
        List<String> expected=new ArrayList<>();
        for(int i=0;i<recipients;i++)expected.addAll(!comment?List.of(kind):after?List.of(kind,"comment"):List.of("comment",kind));
        assert sent.equals(expected):sent;
    }
}
