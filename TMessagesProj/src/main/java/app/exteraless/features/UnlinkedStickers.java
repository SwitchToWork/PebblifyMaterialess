package app.exteraless.features;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.LaunchActivity;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.GZIPOutputStream;

/**
 * Стикеры без привязки к паку: бывший плагин unlinked_stickers (@itNotMax).
 * Стикер отправляется как собственный загруженный документ, без ссылки на набор.
 * Включается переключателем в настройках materialless.
 */
public final class UnlinkedStickers {

    private static final long TGS_MAX_SIZE = 65536;

    /** id документов, которые надо отправить как есть, со стикерпаком. */
    private static final Set<Long> bypassIds = new HashSet<>();
    private static final HashMap<Long, Long> downloadTimes = new HashMap<>();
    private static final HashMap<Long, Long> notifyTimes = new HashMap<>();

    private UnlinkedStickers() {
    }

    public static boolean enabled() {
        return BuiltInFeatures.unlinkedStickers();
    }

    /** Кнопка «Отправить со стикерпаком»: следующая отправка этого документа идёт без изменений. */
    public static void markBypass(long documentId) {
        bypassIds.add(documentId);
        // если отправка не дошла до sendMessage, не держим метку вечно
        AndroidUtilities.runOnUIThread(() -> bypassIds.remove(documentId), 4000);
    }

    /**
     * Вызывается в начале SendMessagesHelper.sendMessage(SendMessageParams).
     * Возвращает true, если отправку надо отменить (стикер ещё скачивается или не удалось обезличить).
     */
    public static boolean intercept(int account, SendMessagesHelper.SendMessageParams params) {
        if (!enabled() || params == null || params.document == null) {
            return false;
        }
        try {
            TLRPC.TL_document document = params.document;
            if (DialogObject.isEncryptedDialog(params.peer)) {
                return false;
            }
            if (bypassIds.remove(document.id)) {
                return false;
            }
            TLRPC.TL_documentAttributeSticker stickerAttr = getStickerAttribute(document);
            if (stickerAttr == null || !looksLikeSticker(document)) {
                return false;
            }
            if (isAlreadyAnonymousUpload(document, params, stickerAttr)) {
                stripRuntimePackHints(params);
                return false;
            }
            File localFile = findExistingStickerFile(account, document);
            if (localFile == null) {
                requestDownloadIfNeeded(account, document, params.parentObject);
                notifyOnce(document.id, "Стикер скачивается, нажми на него ещё раз после загрузки");
                return true;
            }
            try {
                TLRPC.TL_document anonymous = cloneDocumentForUpload(document, localFile);
                params.document = anonymous;
                params.path = anonymous.localPath;
                stripRuntimePackHints(params);
                return false;
            } catch (Throwable e) {
                FileLog.e(e);
                notifyOnce(document.id, "Не удалось обезличить стикер. Отправка отменена.");
                return true;
            }
        } catch (Throwable e) {
            FileLog.e(e);
            return false;
        }
    }

    /**
     * Вызывается в начале MediaDataController.addRecentSticker.
     * Обезличенные стикеры из сообщений не попадают в «Недавние».
     */
    public static boolean skipRecent(int type, Object parentObject, TLRPC.Document document, boolean remove) {
        if (!enabled() || type != 0 || remove || document == null) {
            return false;
        }
        TLRPC.TL_documentAttributeSticker attr = getStickerAttribute(document);
        if (attr == null) {
            return false;
        }
        if (attr.stickerset == null || attr.stickerset instanceof TLRPC.TL_inputStickerSetEmpty) {
            return parentObject instanceof MessageObject;
        }
        return false;
    }

    private static boolean looksLikeSticker(TLRPC.Document document) {
        try {
            return MessageObject.isStickerDocument(document)
                    || MessageObject.isAnimatedStickerDocument(document, true)
                    || MessageObject.isVideoSticker(document);
        } catch (Throwable e) {
            String mime = document.mime_type == null ? "" : document.mime_type;
            return mime.equals("image/webp") || mime.equals("application/x-tgsticker") || mime.equals("video/webm");
        }
    }

    private static TLRPC.TL_documentAttributeSticker getStickerAttribute(TLRPC.Document document) {
        if (document == null || document.attributes == null) {
            return null;
        }
        for (int i = 0; i < document.attributes.size(); i++) {
            TLRPC.DocumentAttribute attr = document.attributes.get(i);
            if (attr instanceof TLRPC.TL_documentAttributeSticker) {
                return (TLRPC.TL_documentAttributeSticker) attr;
            }
        }
        return null;
    }

    private static boolean isAlreadyAnonymousUpload(TLRPC.Document document, SendMessagesHelper.SendMessageParams params,
                                                    TLRPC.TL_documentAttributeSticker attr) {
        if (document.access_hash != 0) {
            return false;
        }
        if (params.path == null || params.path.isEmpty()) {
            return false;
        }
        return attr.stickerset == null || attr.stickerset instanceof TLRPC.TL_inputStickerSetEmpty;
    }

    private static File findExistingStickerFile(int account, TLRPC.Document document) {
        FileLoader loader = FileLoader.getInstance(account);
        File[] candidates = new File[3];
        try {
            candidates[0] = loader.getPathToAttach(document, false);
        } catch (Throwable ignore) {
        }
        try {
            candidates[1] = loader.getPathToAttach(document, true);
        } catch (Throwable ignore) {
        }
        if (document.localPath != null && !document.localPath.isEmpty()) {
            candidates[2] = new File(document.localPath);
        }
        for (File file : candidates) {
            try {
                if (file != null && file.exists() && file.length() > 0) {
                    return file;
                }
            } catch (Throwable ignore) {
            }
        }
        return null;
    }

    private static void requestDownloadIfNeeded(int account, TLRPC.Document document, Object parentObject) {
        try {
            long now = System.currentTimeMillis();
            Long last = downloadTimes.get(document.id);
            if (last != null && now - last < 2000) {
                return;
            }
            downloadTimes.put(document.id, now);
            FileLoader.getInstance(account).loadFile(document, parentObject, FileLoader.PRIORITY_HIGH, 0);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    private static TLRPC.TL_document cloneDocumentForUpload(TLRPC.Document source, File localFile) {
        TLRPC.TL_document doc = new TLRPC.TL_document();
        doc.flags = 0;
        doc.id = 0;
        doc.access_hash = 0;
        doc.file_reference = new byte[0];
        doc.date = (int) (System.currentTimeMillis() / 1000);
        doc.mime_type = source.mime_type == null ? "" : source.mime_type;
        doc.dc_id = 0;

        copySafeThumbs(source, doc);
        copyAttributesWithoutPack(source, doc);

        String name = localFile.getName().toLowerCase();
        if (name.endsWith(".tgs") || "application/x-tgsticker".equals(doc.mime_type)) {
            doc.mime_type = "application/x-tgsticker";
            localFile = compressTgs(localFile);
        } else if (name.endsWith(".webm") || "video/webm".equals(doc.mime_type)) {
            doc.mime_type = "video/webm";
        }
        doc.size = localFile.length();
        doc.localPath = localFile.getAbsolutePath();
        ensureStickerMimeAndName(doc, localFile);
        return doc;
    }

    private static void copySafeThumbs(TLRPC.Document source, TLRPC.Document target) {
        boolean copied = false;
        try {
            if (source.thumbs != null) {
                for (int i = 0; i < source.thumbs.size(); i++) {
                    TLRPC.PhotoSize thumb = source.thumbs.get(i);
                    if (thumb instanceof TLRPC.TL_photoStrippedSize) {
                        target.thumbs.add(thumb);
                        copied = true;
                    }
                }
            }
        } catch (Throwable e) {
            copied = false;
        }
        if (copied) {
            target.flags |= 1;
        }
    }

    private static void copyAttributesWithoutPack(TLRPC.Document source, TLRPC.Document target) {
        if (source.attributes == null) {
            return;
        }
        boolean hasFilename = false;
        for (int i = 0; i < source.attributes.size(); i++) {
            TLRPC.DocumentAttribute attr = source.attributes.get(i);
            if (attr instanceof TLRPC.TL_documentAttributeSticker) {
                target.attributes.add(anonymousStickerAttribute((TLRPC.TL_documentAttributeSticker) attr));
            } else if (attr instanceof TLRPC.TL_documentAttributeFilename) {
                hasFilename = true;
                TLRPC.TL_documentAttributeFilename filename = new TLRPC.TL_documentAttributeFilename();
                filename.file_name = attr.file_name;
                target.attributes.add(filename);
            } else {
                target.attributes.add(attr);
            }
        }
        if (!hasFilename) {
            TLRPC.TL_documentAttributeFilename filename = new TLRPC.TL_documentAttributeFilename();
            filename.file_name = defaultFileName(source.mime_type);
            target.attributes.add(filename);
        }
    }

    private static TLRPC.TL_documentAttributeSticker anonymousStickerAttribute(TLRPC.TL_documentAttributeSticker source) {
        TLRPC.TL_documentAttributeSticker attr = new TLRPC.TL_documentAttributeSticker();
        attr.flags = source.flags;
        attr.alt = source.alt == null ? "" : source.alt;
        attr.mask = source.mask;
        attr.mask_coords = source.mask_coords;
        attr.stickerset = new TLRPC.TL_inputStickerSetEmpty();
        return attr;
    }

    private static String defaultFileName(String mime) {
        if ("application/x-tgsticker".equals(mime)) {
            return "sticker.tgs";
        }
        if ("video/webm".equals(mime)) {
            return "sticker.webm";
        }
        return "sticker.webp";
    }

    private static void ensureStickerMimeAndName(TLRPC.Document doc, File localFile) {
        String mime = doc.mime_type == null ? "" : doc.mime_type;
        String lower = localFile.getName().toLowerCase();
        String fileName = null;
        if (mime.equals("application/x-tgsticker") || lower.endsWith(".tgs")) {
            doc.mime_type = "application/x-tgsticker";
            fileName = "sticker.tgs";
        } else if (mime.equals("video/webm") || lower.endsWith(".webm")) {
            doc.mime_type = "video/webm";
            fileName = "sticker.webm";
        }
        if (fileName == null || doc.attributes == null) {
            return;
        }
        for (int i = 0; i < doc.attributes.size(); i++) {
            TLRPC.DocumentAttribute attr = doc.attributes.get(i);
            if (attr instanceof TLRPC.TL_documentAttributeFilename) {
                attr.file_name = fileName;
                break;
            }
        }
    }

    /** Сжимает несжатый TGS в отдельный файл, сохраняя исходник в кэше. */
    private static File compressTgs(File file) {
        File upload = null;
        try {
            long size = file.length();
            if (size <= 0) {
                return file;
            }
            try (FileInputStream in = new FileInputStream(file)) {
                if (in.read() == 0x1f && in.read() == 0x8b) {
                    return file;
                }
            }
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            try (FileInputStream in = new FileInputStream(file);
                 GZIPOutputStream gz = new GZIPOutputStream(bos) {
                {
                    def.setLevel(9);
                }
            }) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = in.read(buffer)) != -1) {
                    gz.write(buffer, 0, count);
                    if (bos.size() > TGS_MAX_SIZE) {
                        return file;
                    }
                }
            }
            byte[] comp = bos.toByteArray();
            if (comp.length >= size || comp.length > TGS_MAX_SIZE) {
                return file;
            }
            upload = File.createTempFile("unlinked_", ".tgs", FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE));
            try (FileOutputStream out = new FileOutputStream(upload)) {
                out.write(comp);
            }
            return upload;
        } catch (Throwable e) {
            if (upload != null) {
                upload.delete();
            }
            return file;
        }
    }

    private static void stripRuntimePackHints(SendMessagesHelper.SendMessageParams params) {
        params.updateStickersOrder = false;
        params.parentObject = null;
        if (params.params != null) {
            params.params.remove("query");
        }
    }

    private static void notifyOnce(long docId, String text) {
        long now = System.currentTimeMillis();
        Long last = notifyTimes.get(docId);
        if (last != null && now - last < 1500) {
            return;
        }
        notifyTimes.put(docId, now);
        AndroidUtilities.runOnUIThread(() -> {
            try {
                BaseFragment fragment = LaunchActivity.getSafeLastFragment();
                if (fragment != null && BulletinFactory.canShowBulletin(fragment)) {
                    BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, text).show();
                }
            } catch (Throwable e) {
                FileLog.e(e);
            }
        });
    }
}
