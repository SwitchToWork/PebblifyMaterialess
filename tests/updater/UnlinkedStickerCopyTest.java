import java.io.File;

public class UnlinkedStickerCopyTest {
    static class TLRPC {
        static class Document {String mime_type;java.util.ArrayList<DocumentAttribute> attributes=new java.util.ArrayList<>();}
        static class TL_document extends Document {}
        static class DocumentAttribute {String file_name,alt;int flags;boolean mask;Object mask_coords,stickerset;}
        static class TL_documentAttributeSticker extends DocumentAttribute {}
        static class TL_documentAttributeFilename extends DocumentAttribute {}
        static class TL_inputStickerSetEmpty {}
    }
    // PRODUCTION_ATTRIBUTES
    public static void main(String[] args) {
        for(String mime:new String[]{"application/x-tgsticker","video/webm"}) {
            TLRPC.TL_document source=new TLRPC.TL_document();source.mime_type=mime;
            TLRPC.TL_documentAttributeFilename filename=new TLRPC.TL_documentAttributeFilename();filename.file_name="original-name";
            TLRPC.TL_documentAttributeSticker sticker=new TLRPC.TL_documentAttributeSticker();sticker.stickerset=new Object();
            source.attributes.add(filename);source.attributes.add(sticker);
            TLRPC.TL_document anonymous=new TLRPC.TL_document();anonymous.mime_type=mime;
            copyAttributesWithoutPack(source,anonymous);
            ensureStickerMimeAndName(anonymous,new File("cache"));
            if(!"original-name".equals(filename.file_name))throw new AssertionError("Anonymous upload changed the cached source filename");
            if(anonymous.attributes.get(0)==filename||anonymous.attributes.get(1)==sticker)throw new AssertionError("Mutable upload attributes share the cached source");
            if(sticker.stickerset instanceof TLRPC.TL_inputStickerSetEmpty)throw new AssertionError("Source lost its sticker set");
            if(!(anonymous.attributes.get(1).stickerset instanceof TLRPC.TL_inputStickerSetEmpty))throw new AssertionError("Upload retained its sticker set");
        }
        System.out.println("Anonymous sticker metadata copy: all checks passed");
    }
}
