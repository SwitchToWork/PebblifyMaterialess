import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;

public class UnlinkedStickerFileTest {
    static final long TGS_MAX_SIZE=65536;
    static class TLRPC {
        static class Document {String mime_type,localPath;long size,id,access_hash;int flags,date,dc_id;byte[] file_reference;}
        static class TL_document extends Document {}
        static class TL_documentAttributeSticker {}
    }
    static class FileLoader {static final int MEDIA_DIR_CACHE=4;static File cache;static File getDirectory(int type){return cache;}}
    static class SendMessagesHelper {static class SendMessageParams {TLRPC.TL_document document;long peer;String path;Object parentObject;}}
    static class DialogObject {static boolean isEncryptedDialog(long peer){return false;}}
    static class FileLog {static void e(Throwable error){throw new AssertionError(error);}}
    static final Set<Long> bypassIds=new HashSet<>();
    static boolean enabled(){return true;}
    static TLRPC.TL_documentAttributeSticker getStickerAttribute(TLRPC.Document document){return new TLRPC.TL_documentAttributeSticker();}
    static boolean looksLikeSticker(TLRPC.Document document){return true;}
    static boolean isAlreadyAnonymousUpload(TLRPC.Document document,SendMessagesHelper.SendMessageParams params,TLRPC.TL_documentAttributeSticker attr){return false;}
    static File findExistingStickerFile(int account,TLRPC.Document document){return new File(document.localPath);}
    static void requestDownloadIfNeeded(int account,TLRPC.Document document,Object parent){}
    static void notifyOnce(long id,String text){throw new AssertionError(text);}
    static void stripRuntimePackHints(SendMessagesHelper.SendMessageParams params){}
    static void copySafeThumbs(TLRPC.Document source,TLRPC.Document target){}
    static void copyAttributesWithoutPack(TLRPC.Document source,TLRPC.Document target){}
    static void ensureStickerMimeAndName(TLRPC.TL_document document,File file){}
    // PRODUCTION_INTERCEPT
    // PRODUCTION_CLONE
    // PRODUCTION_COMPRESS
    public static void main(String[] args)throws Exception {
        File directory=Files.createTempDirectory("unlinked-sticker-").toFile();FileLoader.cache=directory;
        try {
            byte[] raw=("{\"layers\":["+"{} ,".repeat(2000)+"{}]}").getBytes(StandardCharsets.UTF_8);
            File source=new File(directory,"cached.tgs");Files.write(source.toPath(),raw);
            TLRPC.TL_document document=new TLRPC.TL_document();document.mime_type="application/x-tgsticker";document.localPath=source.getAbsolutePath();document.size=raw.length;
            SendMessagesHelper.SendMessageParams params=new SendMessagesHelper.SendMessageParams();params.document=document;
            if(intercept(0,params))throw new AssertionError("Valid sticker upload was canceled");
            if(!Arrays.equals(raw,Files.readAllBytes(source.toPath())))throw new AssertionError("Preparing an anonymous upload overwrote the cached TGS file");
            File upload=new File(params.path);
            if(upload.equals(source)||!params.path.equals(params.document.localPath)||params.document.size!=upload.length())throw new AssertionError("Upload path or size does not describe the prepared TGS");
            try(GZIPInputStream input=new GZIPInputStream(new FileInputStream(upload))){
                if(!Arrays.equals(raw,input.readAllBytes()))throw new AssertionError("Compressed upload changed the animation content");
            }
            document.localPath=upload.getAbsolutePath();params.document=document;params.path=null;
            if(intercept(0,params)||!params.path.equals(upload.getAbsolutePath()))throw new AssertionError("Already compressed TGS must reuse its file");
            File empty=new File(directory,"empty.tgs");Files.write(empty.toPath(),new byte[0]);
            document.localPath=empty.getAbsolutePath();params.document=document;
            if(intercept(0,params)||!params.path.equals(empty.getAbsolutePath()))throw new AssertionError("Empty compression fallback changed its path");
        } finally {
            for(File file:Objects.requireNonNull(directory.listFiles()))Files.deleteIfExists(file.toPath());
            Files.delete(directory.toPath());
        }
        System.out.println("Anonymous TGS upload keeps cached files: all checks passed");
    }
}
