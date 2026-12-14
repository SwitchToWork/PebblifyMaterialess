import java.util.*;

public class LinkedEmojiBoundsTest {
    static class TLRPC {
        static class MessageEntity {int offset,length;String url;}
        static class TL_messageEntityTextUrl extends MessageEntity {}
        static class TL_messageEntityCustomEmoji extends MessageEntity {long document_id;boolean local;}
    }
    static class Emoji {
        static class EmojiSpanRange {}
        static ArrayList<EmojiSpanRange> parseEmojis(String text,int[] count){
            ArrayList<EmojiSpanRange> result=new ArrayList<>();
            if("😀".equals(text)){count[0]=1;result.add(new EmojiSpanRange());}
            return result;
        }
    }
    static class FileLog {static void e(Throwable error){}}
    static final String PREFIX="tg://emoji?id=";
    static boolean isLink(TLRPC.MessageEntity entity){return entity instanceof TLRPC.TL_messageEntityTextUrl&&entity.url!=null&&entity.url.startsWith(PREFIX);}
    // PRODUCTION_PARSE
    static TLRPC.MessageEntity link(int offset,int length){
        TLRPC.MessageEntity entity=new TLRPC.TL_messageEntityTextUrl();entity.offset=offset;entity.length=length;entity.url=PREFIX+123;return entity;
    }
    public static void main(String[] args){
        for(int[] range:new int[][]{{Integer.MAX_VALUE,2},{1,Integer.MAX_VALUE},{-1,2},{0,0},{0,3},{3,1}}){
            TLRPC.MessageEntity original=link(range[0],range[1]);ArrayList<TLRPC.MessageEntity> entities=new ArrayList<>(Collections.singletonList(original));
            if(parse("😀",entities)||entities.get(0)!=original)throw new AssertionError("Malformed emoji range was changed");
        }
        ArrayList<TLRPC.MessageEntity> valid=new ArrayList<>(Collections.singletonList(link(1,2)));
        if(!parse("x😀",valid)||!(valid.get(0) instanceof TLRPC.TL_messageEntityCustomEmoji))throw new AssertionError("Valid emoji link was not converted");
        System.out.println("Linked emoji range validation: all checks passed");
    }
}
