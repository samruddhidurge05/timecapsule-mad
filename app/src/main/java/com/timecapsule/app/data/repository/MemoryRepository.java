package com.timecapsule.app.data.repository;

import android.content.Context;
import android.net.Uri;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.timecapsule.app.data.remote.SupabaseClient;
import com.timecapsule.app.domain.model.Memory;
import com.timecapsule.app.domain.model.MemoryContent;
import com.timecapsule.app.domain.model.MemoryTrail;
import com.timecapsule.app.domain.model.Result;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class MemoryRepository {
    public static final String COL_MEMORY_UNLOCKS = "memory_unlocks";
    public static final String COL_SAVED_MEMORIES = "saved_memories";

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final MediaType JPEG = MediaType.get("image/jpeg");

    private final Context appContext;
    private final SupabaseClient client;
    private final AuthRepository authRepository;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public MemoryRepository(Context context, SupabaseClient client, AuthRepository authRepository) {
        this.appContext = context.getApplicationContext();
        this.client = client;
        this.authRepository = authRepository;
    }

    public LiveData<Result<List<Memory>>> fetchNearbyPublicMemories(double userLat, double userLon, double radiusMeters) {
        MutableLiveData<Result<List<Memory>>> liveData = new MutableLiveData<>(Result.loading());
        if (!authRepository.isLoggedIn()) {
            liveData.setValue(Result.error("Please sign in to discover nearby memories."));
            return liveData;
        }
        executor.execute(() -> {
            try {
                JsonObject params = new JsonObject();
                params.addProperty("user_lat", userLat);
                params.addProperty("user_lon", userLon);
                params.addProperty("radius_meters", radiusMeters);

                Request req = new Request.Builder()
                        .url(client.getBaseUrl() + "/rest/v1/rpc/nearby_memories")
                        .post(RequestBody.create(params.toString(), JSON))
                        .build();

                try (Response res = client.getHttpClient().newCall(req).execute()) {
                    String body = res.body() != null ? res.body().string() : "[]";
                    if (!res.isSuccessful()) {
                        liveData.postValue(Result.error(parseRpcError(body, "Failed to load nearby memories.")));
                        return;
                    }
                    Type listType = new TypeToken<List<Memory>>() {}.getType();
                    List<Memory> list = client.getGson().fromJson(body, listType);
                    liveData.postValue(Result.success(list != null ? list : new ArrayList<>()));
                }
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage() != null ? e.getMessage() : "Network error."));
            }
        });
        return liveData;
    }

    public LiveData<Result<List<Memory>>> fetchRecentPublicMemories(double userLat, double userLon, boolean hasLocation) {
        MutableLiveData<Result<List<Memory>>> liveData = new MutableLiveData<>(Result.loading());
        String uid = authRepository.getCurrentUserId();
        if (uid == null) {
            liveData.setValue(Result.error("Not signed in."));
            return liveData;
        }
        executor.execute(() -> {
            try {
                Request req = new Request.Builder()
                        .url(client.getBaseUrl() + "/rest/v1/memories?visibility=eq.PUBLIC&is_active=eq.true&order=created_at.desc&limit=30")
                        .get()
                        .build();
                try (Response res = client.getHttpClient().newCall(req).execute()) {
                    String body = res.body() != null ? res.body().string() : "[]";
                    if (!res.isSuccessful()) {
                        liveData.postValue(Result.error("Failed to load memories."));
                        return;
                    }
                    Type listType = new TypeToken<List<Memory>>() {}.getType();
                    List<Memory> list = client.getGson().fromJson(body, listType);
                    if (list == null) list = new ArrayList<>();
                    enrichUnlockAndSaveState(uid, list);
                    liveData.postValue(Result.success(list));
                }
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage()));
            }
        });
        return liveData;
    }

    private void enrichUnlockAndSaveState(String uid, List<Memory> memories) throws IOException {
        Set<String> unlockedIds = fetchMemoryIdSet(COL_MEMORY_UNLOCKS, uid);
        Set<String> savedIds = fetchMemoryIdSet(COL_SAVED_MEMORIES, uid);
        for (Memory m : memories) {
            m.setUnlocked(uid.equals(m.getCreatorId()) || unlockedIds.contains(m.getMemoryId()));
            m.setSaved(savedIds.contains(m.getMemoryId()));
        }
    }

    private Set<String> fetchMemoryIdSet(String table, String uid) throws IOException {
        Set<String> set = new HashSet<>();
        Request req = new Request.Builder()
                .url(client.getBaseUrl() + "/rest/v1/" + table + "?user_id=eq." + uid + "&select=memory_id")
                .get()
                .build();
        try (Response res = client.getHttpClient().newCall(req).execute()) {
            if (res.isSuccessful() && res.body() != null) {
                JsonArray arr = JsonParser.parseString(res.body().string()).getAsJsonArray();
                for (JsonElement el : arr) {
                    JsonObject obj = el.getAsJsonObject();
                    if (obj.has("memory_id") && !obj.get("memory_id").isJsonNull()) {
                        set.add(obj.get("memory_id").getAsString());
                    }
                }
            }
        }
        return set;
    }

    public LiveData<Result<Memory>> createMemory(
            String title,
            String message,
            String category,
            String locationName,
            double latitude,
            double longitude,
            String visibility,
            String unlockType,
            int unlockRadius,
            String creatorDisplayName,
            Uri imageUri
    ) {
        MutableLiveData<Result<Memory>> liveData = new MutableLiveData<>(Result.loading());
        String uid = authRepository.getCurrentUserId();
        if (uid == null) {
            liveData.setValue(Result.error("Authentication required."));
            return liveData;
        }

        executor.execute(() -> {
            try {
                String memoryId = UUID.randomUUID().toString();
                String coverPath = "";

                if (imageUri != null) {
                    coverPath = uid + "/" + memoryId + "/cover.jpg";
                    byte[] imageBytes = readBytesFromUri(imageUri);
                    Request uploadReq = new Request.Builder()
                            .url(client.getBaseUrl() + "/storage/v1/object/memory-photos/" + coverPath)
                            .header("Content-Type", "image/jpeg")
                            .post(RequestBody.create(imageBytes, JPEG))
                            .build();
                    try (Response uploadRes = client.getHttpClient().newCall(uploadReq).execute()) {
                        if (!uploadRes.isSuccessful()) {
                            liveData.postValue(Result.error("Photograph upload failed: " + SupabaseClient.extractErrorMessage(uploadRes)));
                            return;
                        }
                    }
                }

                Memory memory = new Memory();
                memory.setMemoryId(memoryId);
                memory.setCreatorId(uid);
                memory.setCreatorDisplayName(creatorDisplayName);
                memory.setTitle(title.trim());
                memory.setCategory(category);
                memory.setLocationName(locationName.trim());
                memory.setLatitude(latitude);
                memory.setLongitude(longitude);
                memory.setVisibility(visibility);
                memory.setUnlockType(unlockType);
                memory.setUnlockRadius(unlockRadius);
                memory.setCoverImagePath(coverPath);
                memory.setIsActive(true);
                memory.setIsDemoData(false);

                JsonObject memJson = new JsonObject();
                memJson.addProperty("memory_id", memoryId);
                memJson.addProperty("creator_id", uid);
                memJson.addProperty("creator_display_name", creatorDisplayName);
                memJson.addProperty("title", title.trim());
                memJson.addProperty("category", category);
                memJson.addProperty("location_name", locationName.trim());
                memJson.addProperty("latitude", latitude);
                memJson.addProperty("longitude", longitude);
                memJson.addProperty("visibility", visibility);
                memJson.addProperty("unlock_type", unlockType);
                memJson.addProperty("unlock_radius", unlockRadius);
                memJson.addProperty("cover_image_path", coverPath);
                memJson.addProperty("is_active", true);
                memJson.addProperty("is_demo_data", false);

                Request memReq = new Request.Builder()
                        .url(client.getBaseUrl() + "/rest/v1/memories")
                        .header("Prefer", "return=minimal")
                        .post(RequestBody.create(memJson.toString(), JSON))
                        .build();

                try (Response memRes = client.getHttpClient().newCall(memReq).execute()) {
                    if (!memRes.isSuccessful()) {
                        liveData.postValue(Result.error("Failed to publish memory: " + SupabaseClient.extractErrorMessage(memRes)));
                        return;
                    }
                }

                JsonObject contentJson = new JsonObject();
                contentJson.addProperty("memory_id", memoryId);
                contentJson.addProperty("message", message.trim());
                JsonArray imgArr = new JsonArray();
                if (!coverPath.isEmpty()) imgArr.add(coverPath);
                contentJson.add("image_paths", imgArr);
                contentJson.addProperty("additional_content", "");

                Request contentReq = new Request.Builder()
                        .url(client.getBaseUrl() + "/rest/v1/memory_content")
                        .header("Prefer", "return=minimal")
                        .post(RequestBody.create(contentJson.toString(), JSON))
                        .build();

                try (Response contentRes = client.getHttpClient().newCall(contentReq).execute()) {
                    if (!contentRes.isSuccessful()) {
                        liveData.postValue(Result.error("Failed to save story content."));
                        return;
                    }
                }

                memory.setUnlocked(true);
                liveData.postValue(Result.success(memory));
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage() != null ? e.getMessage() : "Upload failed."));
            }
        });

        return liveData;
    }

    private byte[] readBytesFromUri(Uri uri) throws IOException {
        try (InputStream is = appContext.getContentResolver().openInputStream(uri);
             ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            if (is == null) throw new IOException("Cannot read selected image.");
            byte[] data = new byte[8192];
            int nRead;
            while ((nRead = is.read(data, 0, data.length)) != -1) {
                buffer.write(data, 0, nRead);
            }
            return buffer.toByteArray();
        }
    }

    public LiveData<Result<Memory>> fetchMemoryById(String memoryId) {
        MutableLiveData<Result<Memory>> liveData = new MutableLiveData<>(Result.loading());
        String uid = authRepository.getCurrentUserId();
        if (uid == null) {
            liveData.setValue(Result.error("Not signed in."));
            return liveData;
        }
        executor.execute(() -> {
            try {
                Request req = new Request.Builder()
                        .url(client.getBaseUrl() + "/rest/v1/memories?memory_id=eq." + memoryId + "&select=*")
                        .get()
                        .build();
                try (Response res = client.getHttpClient().newCall(req).execute()) {
                    String body = res.body() != null ? res.body().string() : "[]";
                    JsonArray arr = JsonParser.parseString(body).getAsJsonArray();
                    if (arr.size() == 0) {
                        liveData.postValue(Result.error("Memory not found."));
                        return;
                    }
                    Memory m = client.getGson().fromJson(arr.get(0), Memory.class);
                    List<Memory> single = new ArrayList<>();
                    single.add(m);
                    enrichUnlockAndSaveState(uid, single);
                    liveData.postValue(Result.success(m));
                }
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage()));
            }
        });
        return liveData;
    }

    public LiveData<Result<MemoryContent>> fetchAuthorizedMemoryContent(String memoryId) {
        MutableLiveData<Result<MemoryContent>> liveData = new MutableLiveData<>(Result.loading());
        executor.execute(() -> {
            try {
                Request req = new Request.Builder()
                        .url(client.getBaseUrl() + "/rest/v1/memory_content?memory_id=eq." + memoryId + "&select=*")
                        .get()
                        .build();
                try (Response res = client.getHttpClient().newCall(req).execute()) {
                    String body = res.body() != null ? res.body().string() : "[]";
                    if (!res.isSuccessful()) {
                        liveData.postValue(Result.error("Access denied or locked."));
                        return;
                    }
                    JsonArray arr = JsonParser.parseString(body).getAsJsonArray();
                    if (arr.size() == 0) {
                        liveData.postValue(Result.error("Memory content unavailable or still locked."));
                        return;
                    }
                    MemoryContent content = client.getGson().fromJson(arr.get(0), MemoryContent.class);
                    liveData.postValue(Result.success(content));
                }
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage()));
            }
        });
        return liveData;
    }

    public LiveData<Result<MemoryContent>> unlockByGps(String memoryId, double latitude, double longitude, float accuracyMeters) {
        MutableLiveData<Result<MemoryContent>> liveData = new MutableLiveData<>(Result.loading());
        executor.execute(() -> {
            try {
                JsonObject params = new JsonObject();
                params.addProperty("p_memory_id", memoryId);
                params.addProperty("p_lat", latitude);
                params.addProperty("p_lon", longitude);
                params.addProperty("p_accuracy", (double) accuracyMeters);

                Request req = new Request.Builder()
                        .url(client.getBaseUrl() + "/rest/v1/rpc/unlock_memory_by_gps")
                        .post(RequestBody.create(params.toString(), JSON))
                        .build();
                try (Response res = client.getHttpClient().newCall(req).execute()) {
                    String body = res.body() != null ? res.body().string() : "";
                    if (!res.isSuccessful()) {
                        liveData.postValue(Result.error(parseRpcError(body, "GPS unlock failed.")));
                        return;
                    }
                    MemoryContent content = client.getGson().fromJson(body, MemoryContent.class);
                    liveData.postValue(Result.success(content));
                }
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage()));
            }
        });
        return liveData;
    }

    public LiveData<Result<String>> generateQrPayload(String memoryId) {
        MutableLiveData<Result<String>> liveData = new MutableLiveData<>(Result.loading());
        executor.execute(() -> {
            try {
                JsonObject params = new JsonObject();
                params.addProperty("p_memory_id", memoryId);
                Request req = new Request.Builder()
                        .url(client.getBaseUrl() + "/rest/v1/rpc/generate_qr_token")
                        .post(RequestBody.create(params.toString(), JSON))
                        .build();
                try (Response res = client.getHttpClient().newCall(req).execute()) {
                    String body = res.body() != null ? res.body().string() : "";
                    if (!res.isSuccessful()) {
                        liveData.postValue(Result.error(parseRpcError(body, "Failed to generate QR seal.")));
                        return;
                    }
                    JsonObject obj = JsonParser.parseString(body).getAsJsonObject();
                    liveData.postValue(Result.success(obj.get("qr_payload").getAsString()));
                }
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage()));
            }
        });
        return liveData;
    }

    public LiveData<Result<String>> unlockByQr(String qrPayload) {
        MutableLiveData<Result<String>> liveData = new MutableLiveData<>(Result.loading());
        executor.execute(() -> {
            try {
                JsonObject params = new JsonObject();
                params.addProperty("p_qr_payload", qrPayload);
                Request req = new Request.Builder()
                        .url(client.getBaseUrl() + "/rest/v1/rpc/unlock_memory_by_qr")
                        .post(RequestBody.create(params.toString(), JSON))
                        .build();
                try (Response res = client.getHttpClient().newCall(req).execute()) {
                    String body = res.body() != null ? res.body().string() : "";
                    if (!res.isSuccessful()) {
                        liveData.postValue(Result.error(parseRpcError(body, "Invalid or unauthorized QR seal.")));
                        return;
                    }
                    JsonObject obj = JsonParser.parseString(body).getAsJsonObject();
                    liveData.postValue(Result.success(obj.get("memory_id").getAsString()));
                }
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage()));
            }
        });
        return liveData;
    }

    public LiveData<Result<Boolean>> toggleSaveMemory(String memoryId, boolean currentlySaved) {
        MutableLiveData<Result<Boolean>> liveData = new MutableLiveData<>(Result.loading());
        String uid = authRepository.getCurrentUserId();
        if (uid == null) {
            liveData.setValue(Result.error("Not signed in."));
            return liveData;
        }
        String saveId = uid + "_" + memoryId;
        executor.execute(() -> {
            try {
                Request req;
                if (currentlySaved) {
                    req = new Request.Builder()
                            .url(client.getBaseUrl() + "/rest/v1/saved_memories?save_id=eq." + saveId)
                            .delete()
                            .build();
                } else {
                    JsonObject obj = new JsonObject();
                    obj.addProperty("save_id", saveId);
                    obj.addProperty("user_id", uid);
                    obj.addProperty("memory_id", memoryId);
                    req = new Request.Builder()
                            .url(client.getBaseUrl() + "/rest/v1/saved_memories")
                            .header("Prefer", "return=minimal")
                            .post(RequestBody.create(obj.toString(), JSON))
                            .build();
                }
                try (Response res = client.getHttpClient().newCall(req).execute()) {
                    if (res.isSuccessful()) {
                        liveData.postValue(Result.success(!currentlySaved));
                    } else {
                        liveData.postValue(Result.error("Could not update saved state."));
                    }
                }
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage()));
            }
        });
        return liveData;
    }

    public LiveData<Result<Void>> updateOwnMemory(String memoryId, String newTitle, String newMessage, String newVisibility) {
        MutableLiveData<Result<Void>> liveData = new MutableLiveData<>(Result.loading());
        executor.execute(() -> {
            try {
                JsonObject memUpdates = new JsonObject();
                memUpdates.addProperty("title", newTitle.trim());
                memUpdates.addProperty("visibility", newVisibility);
                Request memReq = new Request.Builder()
                        .url(client.getBaseUrl() + "/rest/v1/memories?memory_id=eq." + memoryId)
                        .patch(RequestBody.create(memUpdates.toString(), JSON))
                        .build();
                try (Response res = client.getHttpClient().newCall(memReq).execute()) {
                    if (!res.isSuccessful()) {
                        liveData.postValue(Result.error("Failed to update memory."));
                        return;
                    }
                }

                JsonObject contentUpdates = new JsonObject();
                contentUpdates.addProperty("message", newMessage.trim());
                Request contentReq = new Request.Builder()
                        .url(client.getBaseUrl() + "/rest/v1/memory_content?memory_id=eq." + memoryId)
                        .patch(RequestBody.create(contentUpdates.toString(), JSON))
                        .build();
                try (Response res = client.getHttpClient().newCall(contentReq).execute()) {
                    if (res.isSuccessful()) liveData.postValue(Result.success(null));
                    else liveData.postValue(Result.error("Failed to update story."));
                }
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage()));
            }
        });
        return liveData;
    }

    public LiveData<Result<Void>> deleteOwnMemory(String memoryId) {
        MutableLiveData<Result<Void>> liveData = new MutableLiveData<>(Result.loading());
        executor.execute(() -> {
            try {
                Request req = new Request.Builder()
                        .url(client.getBaseUrl() + "/rest/v1/memories?memory_id=eq." + memoryId)
                        .delete()
                        .build();
                try (Response res = client.getHttpClient().newCall(req).execute()) {
                    if (res.isSuccessful()) liveData.postValue(Result.success(null));
                    else liveData.postValue(Result.error("Failed to delete memory."));
                }
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage()));
            }
        });
        return liveData;
    }

    public LiveData<Result<Void>> reportMemory(String memoryId, String reason) {
        MutableLiveData<Result<Void>> liveData = new MutableLiveData<>(Result.loading());
        String uid = authRepository.getCurrentUserId();
        if (uid == null) {
            liveData.setValue(Result.error("Not signed in."));
            return liveData;
        }
        executor.execute(() -> {
            try {
                JsonObject obj = new JsonObject();
                obj.addProperty("memory_id", memoryId);
                obj.addProperty("reporter_id", uid);
                obj.addProperty("reason", reason.trim());
                obj.addProperty("status", "PENDING");
                Request req = new Request.Builder()
                        .url(client.getBaseUrl() + "/rest/v1/reports")
                        .header("Prefer", "return=minimal")
                        .post(RequestBody.create(obj.toString(), JSON))
                        .build();
                try (Response res = client.getHttpClient().newCall(req).execute()) {
                    if (res.isSuccessful()) liveData.postValue(Result.success(null));
                    else liveData.postValue(Result.error("Report failed."));
                }
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage()));
            }
        });
        return liveData;
    }

    public LiveData<Result<List<Memory>>> fetchCreatedMemories() {
        MutableLiveData<Result<List<Memory>>> liveData = new MutableLiveData<>(Result.loading());
        String uid = authRepository.getCurrentUserId();
        if (uid == null) {
            liveData.setValue(Result.error("Not signed in."));
            return liveData;
        }
        executor.execute(() -> {
            try {
                Request req = new Request.Builder()
                        .url(client.getBaseUrl() + "/rest/v1/memories?creator_id=eq." + uid + "&is_active=eq.true&order=created_at.desc")
                        .get()
                        .build();
                try (Response res = client.getHttpClient().newCall(req).execute()) {
                    String body = res.body() != null ? res.body().string() : "[]";
                    Type listType = new TypeToken<List<Memory>>() {}.getType();
                    List<Memory> list = client.getGson().fromJson(body, listType);
                    if (list == null) list = new ArrayList<>();
                    for (Memory m : list) m.setUnlocked(true);
                    liveData.postValue(Result.success(list));
                }
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage()));
            }
        });
        return liveData;
    }

    public LiveData<Result<List<Memory>>> fetchMemoriesFromCollection(String tableName) {
        MutableLiveData<Result<List<Memory>>> liveData = new MutableLiveData<>(Result.loading());
        String uid = authRepository.getCurrentUserId();
        if (uid == null) {
            liveData.setValue(Result.error("Not signed in."));
            return liveData;
        }
        executor.execute(() -> {
            try {
                Set<String> ids = fetchMemoryIdSet(tableName, uid);
                if (ids.isEmpty()) {
                    liveData.postValue(Result.success(new ArrayList<>()));
                    return;
                }
                List<Memory> result = fetchMemoriesByIdListSync(new ArrayList<>(ids));
                enrichUnlockAndSaveState(uid, result);
                liveData.postValue(Result.success(result));
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage()));
            }
        });
        return liveData;
    }

    public LiveData<Result<List<MemoryTrail>>> fetchTrails() {
        MutableLiveData<Result<List<MemoryTrail>>> liveData = new MutableLiveData<>(Result.loading());
        executor.execute(() -> {
            try {
                Request req = new Request.Builder()
                        .url(client.getBaseUrl() + "/rest/v1/memory_trails?is_active=eq.true&select=*")
                        .get()
                        .build();
                try (Response res = client.getHttpClient().newCall(req).execute()) {
                    String body = res.body() != null ? res.body().string() : "[]";
                    Type listType = new TypeToken<List<MemoryTrail>>() {}.getType();
                    List<MemoryTrail> trails = client.getGson().fromJson(body, listType);
                    liveData.postValue(Result.success(trails != null ? trails : new ArrayList<>()));
                }
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage()));
            }
        });
        return liveData;
    }

    public LiveData<Result<List<Memory>>> fetchMemoriesByIds(List<String> memoryIds) {
        MutableLiveData<Result<List<Memory>>> liveData = new MutableLiveData<>(Result.loading());
        String uid = authRepository.getCurrentUserId();
        if (uid == null || memoryIds == null || memoryIds.isEmpty()) {
            liveData.setValue(Result.success(new ArrayList<>()));
            return liveData;
        }
        executor.execute(() -> {
            try {
                List<Memory> result = fetchMemoriesByIdListSync(memoryIds);
                enrichUnlockAndSaveState(uid, result);
                liveData.postValue(Result.success(result));
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage()));
            }
        });
        return liveData;
    }

    private List<Memory> fetchMemoriesByIdListSync(List<String> ids) throws IOException {
        if (ids.isEmpty()) return new ArrayList<>();
        String joined = String.join(",", ids);
        Request req = new Request.Builder()
                .url(client.getBaseUrl() + "/rest/v1/memories?memory_id=in.(" + joined + ")&is_active=eq.true")
                .get()
                .build();
        try (Response res = client.getHttpClient().newCall(req).execute()) {
            String body = res.body() != null ? res.body().string() : "[]";
            Type listType = new TypeToken<List<Memory>>() {}.getType();
            List<Memory> list = client.getGson().fromJson(body, listType);
            return list != null ? list : new ArrayList<>();
        }
    }

    public String getPublicPhotoUrl(String path) {
        return client.getPublicPhotoUrl(path);
    }

    private String parseRpcError(String body, String fallback) {
        try {
            JsonObject obj = JsonParser.parseString(body).getAsJsonObject();
            if (obj.has("message")) return obj.get("message").getAsString();
            if (obj.has("hint") && !obj.get("hint").isJsonNull()) return obj.get("hint").getAsString();
        } catch (Exception ignored) {
        }
        return fallback;
    }
}
