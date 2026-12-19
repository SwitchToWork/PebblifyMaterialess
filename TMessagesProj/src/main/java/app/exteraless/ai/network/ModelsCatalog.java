package app.exteraless.ai.network;

import android.text.TextUtils;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.Utilities;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import app.exteraless.ai.data.ModelInfo;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import tw.nekomimi.nekogram.utils.HttpClient;

public final class ModelsCatalog {

    private static final String CATALOG_URL = "https://models.dev/api.json";

    private static volatile Map<String, ModelInfo> catalog;
    private static ArrayList<Utilities.Callback<Boolean>> waiting;
    private static OkHttpClient httpClient;

    private ModelsCatalog() {
    }

    public static ModelInfo get(String modelId) {
        Map<String, ModelInfo> loaded = catalog;
        if (loaded == null || TextUtils.isEmpty(modelId)) {
            return null;
        }
        String key = normalize(modelId);
        ModelInfo info = loaded.get(key);
        if (info != null) {
            return info;
        }
        int slash = key.lastIndexOf('/');
        return slash < 0 ? null : loaded.get(key.substring(slash + 1));
    }

    public static boolean supportsReasoning(String modelId) {
        ModelInfo info = get(modelId);
        return info != null && info.isReasoning();
    }

    public static void load(Utilities.Callback<Boolean> callback) {
        synchronized (ModelsCatalog.class) {
            if (catalog != null) {
                if (callback != null) AndroidUtilities.runOnUIThread(() -> callback.run(true));
                return;
            }
            boolean start = waiting == null;
            if (start) waiting = new ArrayList<>();
            if (callback != null) waiting.add(callback);
            if (!start) return;
        }
        try {
            client().newCall(new Request.Builder().url(CATALOG_URL).get().build()).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    finish(null);
                }

                @Override
                public void onResponse(Call call, Response response) {
                    Map<String, ModelInfo> result = null;
                    try (Response closeable = response) {
                        ResponseBody body = closeable.body();
                        if (closeable.isSuccessful() && body != null) {
                            result = parse(new JSONObject(body.string()));
                        }
                    } catch (Exception e) {
                        FileLog.e("ModelsCatalog", e);
                    }
                    finish(result);
                }
            });
        } catch (RuntimeException e) {
            FileLog.e("ModelsCatalog", e);
            finish(null);
        }
    }

    private static void finish(Map<String, ModelInfo> result) {
        // Publish on the UI thread so a picker sort cannot switch catalogs mid-comparison.
        AndroidUtilities.runOnUIThread(() -> {
            boolean ok = result != null && !result.isEmpty();
            ArrayList<Utilities.Callback<Boolean>> callbacks;
            synchronized (ModelsCatalog.class) {
                if (ok) catalog = result;
                callbacks = waiting;
                waiting = null;
            }
            for (Utilities.Callback<Boolean> callback : callbacks) {
                callback.run(ok);
            }
        });
    }

    private static Map<String, ModelInfo> parse(JSONObject root) {
        HashMap<String, ModelInfo> parsed = new HashMap<>();
        for (Iterator<String> providers = root.keys(); providers.hasNext(); ) {
            String providerId = providers.next();
            JSONObject provider = root.optJSONObject(providerId);
            JSONObject models = provider == null ? null : provider.optJSONObject("models");
            if (models == null) {
                continue;
            }
            for (Iterator<String> ids = models.keys(); ids.hasNext(); ) {
                String id = ids.next();
                JSONObject model = models.optJSONObject(id);
                if (model == null || id.trim().isEmpty()) {
                    continue;
                }
                String name = model.isNull("name") ? id : model.optString("name", id);
                boolean reasoning = model.optBoolean("reasoning", false);
                JSONObject limit = model.optJSONObject("limit");
                long context = limit == null ? 0 : limit.optLong("context", 0);
                ModelInfo info = new ModelInfo(id, name, reasoning, context);
                parsed.put(normalize(id), info);
                parsed.putIfAbsent(normalize(providerId) + "/" + normalize(id), info);
            }
        }
        return parsed;
    }

    private static String normalize(String id) {
        return id.trim().toLowerCase(Locale.ROOT);
    }

    private static synchronized OkHttpClient client() {
        if (httpClient == null) {
            httpClient = HttpClient.INSTANCE.getInstance().newBuilder()
                    .callTimeout(60, TimeUnit.SECONDS)
                    .connectTimeout(20, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    .build();
        }
        return httpClient;
    }
}
