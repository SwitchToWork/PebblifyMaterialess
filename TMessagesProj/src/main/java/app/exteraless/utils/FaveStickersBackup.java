package app.exteraless.utils;

import android.util.Base64;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.json.JSONException;
import org.json.JSONObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.SerializedData;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;

import tw.nekomimi.nekogram.NekoConfig;

public final class FaveStickersBackup {

    public static final String KEY = "exteralessFaveStickers";

    private FaveStickersBackup() {
    }

    public static JSONObject export() throws JSONException {
        if (!NekoConfig.unlimitedFavedStickers.Bool()) {
            return null;
        }
        JSONObject result = new JSONObject();
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            UserConfig config = UserConfig.getInstance(a);
            if (!config.isClientActivated()) {
                continue;
            }
            String encoded = encode(new ArrayList<>(MediaDataController.getInstance(a).getRecentStickersNoCopy(MediaDataController.TYPE_FAVE)));
            if (encoded != null) {
                result.put(String.valueOf(config.getClientUserId()), encoded);
            }
        }
        return result.length() == 0 ? null : result;
    }

    public static void restore(JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            return;
        }
        JsonObject json = element.getAsJsonObject();
        boolean enabled = false;
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            UserConfig config = UserConfig.getInstance(a);
            if (!config.isClientActivated()) {
                continue;
            }
            JsonElement value = json.get(String.valueOf(config.getClientUserId()));
            if (value == null || !value.isJsonPrimitive()) {
                continue;
            }
            ArrayList<TLRPC.Document> documents = decode(value.getAsString());
            if (documents.isEmpty()) {
                continue;
            }
            if (!enabled) {
                NekoConfig.unlimitedFavedStickers.setConfigBool(true);
                enabled = true;
            }
            MediaDataController.getInstance(a).importFaveStickers(documents);
        }
    }

    private static String encode(ArrayList<TLRPC.Document> documents) {
        ArrayList<TLRPC.Document> valid = new ArrayList<>();
        int size = 4;
        for (TLRPC.Document document : documents) {
            if (document instanceof TLRPC.TL_document) {
                valid.add(document);
                size += document.getObjectSize();
            }
        }
        if (valid.isEmpty()) {
            return null;
        }
        SerializedData data = new SerializedData(size);
        try {
            data.writeInt32(valid.size());
            for (TLRPC.Document document : valid) {
                document.serializeToStream(data);
            }
            return Base64.encodeToString(data.toByteArray(), Base64.NO_WRAP);
        } finally {
            data.cleanup();
        }
    }

    private static ArrayList<TLRPC.Document> decode(String value) {
        ArrayList<TLRPC.Document> documents = new ArrayList<>();
        SerializedData data = null;
        try {
            data = new SerializedData(Base64.decode(value, Base64.NO_WRAP));
            if (data.remaining() < Integer.BYTES) return documents;
            int count = data.readInt32(true);
            // Every saved document contains at least a constructor and a 64-bit id.
            // Bound the loop by the actual payload, including for unlimited favorites.
            if (count <= 0 || count > data.remaining() / (Integer.BYTES + Long.BYTES)) return documents;
            for (int i = 0; i < count; i++) {
                int before = data.remaining();
                TLRPC.Document document = TLRPC.Document.TLdeserialize(data, data.readInt32(true), true);
                if (!(document instanceof TLRPC.TL_document) || before - data.remaining() < Integer.BYTES + Long.BYTES) {
                    throw new IllegalArgumentException("Incomplete sticker document");
                }
                documents.add(document);
            }
            if (data.remaining() != 0) documents.clear();
        } catch (Exception e) {
            documents.clear();
            FileLog.e("FaveStickersBackup: cannot decode", e);
        } finally {
            if (data != null) {
                data.cleanup();
            }
        }
        return documents;
    }
}
