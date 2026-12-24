package com.timecapsule.app.data.repository;

import android.net.Uri;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.firebase.geofire.GeoFireUtils;
import com.firebase.geofire.GeoLocation;
import com.firebase.geofire.GeoQueryBounds;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.functions.FirebaseFunctions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.timecapsule.app.data.remote.FirebaseDataSource;
import com.timecapsule.app.domain.model.Memory;
import com.timecapsule.app.domain.model.MemoryContent;
import com.timecapsule.app.domain.model.MemoryTrail;
import com.timecapsule.app.domain.model.Result;
import com.timecapsule.app.utils.GeoUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class MemoryRepository {
    public static final String COL_MEMORIES = "memories";
    public static final String COL_MEMORY_CONTENT = "memoryContent";
    public static final String COL_MEMORY_UNLOCKS = "memoryUnlocks";
    public static final String COL_SAVED_MEMORIES = "savedMemories";
    public static final String COL_MEMORY_TRAILS = "memoryTrails";
    public static final String COL_REPORTS = "reports";

    private final FirebaseFirestore db;
    private final FirebaseStorage storage;
    private final FirebaseFunctions functions;
    private final AuthRepository authRepository;

    public MemoryRepository(FirebaseDataSource dataSource, AuthRepository authRepository) {
        this.db = dataSource.getFirestore();
        this.storage = dataSource.getStorage();
        this.functions = dataSource.getFunctions();
        this.authRepository = authRepository;
    }

    public LiveData<Result<List<Memory>>> fetchNearbyPublicMemories(double userLat, double userLon, double radiusMeters) {
        MutableLiveData<Result<List<Memory>>> liveData = new MutableLiveData<>(Result.loading());
        String uid = authRepository.getCurrentUserId();
        if (uid == null) {
            liveData.setValue(Result.error("Please sign in to discover nearby memories."));
            return liveData;
        }

        GeoLocation center = new GeoLocation(userLat, userLon);
        List<GeoQueryBounds> bounds = GeoFireUtils.getGeoHashQueryBounds(center, radiusMeters);
        List<Task<QuerySnapshot>> tasks = new ArrayList<>();

        for (GeoQueryBounds b : bounds) {
            Query q = db.collection(COL_MEMORIES)
                    .whereEqualTo("visibility", Memory.VISIBILITY_PUBLIC)
                    .whereEqualTo("isActive", true)
                    .orderBy("geohash")
                    .startAt(b.startHash)
                    .endAt(b.endHash);
            tasks.add(q.get());
        }

        Tasks.whenAllComplete(tasks).addOnCompleteListener(allTask -> {
            Map<String, Memory> deduped = new HashMap<>();
            for (Task<QuerySnapshot> t : tasks) {
                if (t.isSuccessful() && t.getResult() != null) {
                    for (DocumentSnapshot doc : t.getResult().getDocuments()) {
                        Memory m = doc.toObject(Memory.class);
                        if (m != null) {
                            double dist = GeoUtils.haversineDistanceMeters(userLat, userLon, m.getLatitude(), m.getLongitude());
                            if (dist <= radiusMeters) {
                                m.setDistanceMeters(dist);
                                deduped.put(m.getMemoryId(), m);
                            }
                        }
                    }
                }
            }

            List<Memory> list = new ArrayList<>(deduped.values());
            Collections.sort(list, (a, b) -> Double.compare(a.getDistanceMeters(), b.getDistanceMeters()));
            enrichUserStateAndEmit(uid, list, liveData);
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

        db.collection(COL_MEMORIES)
                .whereEqualTo("visibility", Memory.VISIBILITY_PUBLIC)
                .whereEqualTo("isActive", true)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .get()
                .addOnSuccessListener(snap -> {
                    List<Memory> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        Memory m = doc.toObject(Memory.class);
                        if (m != null) {
                            if (hasLocation) {
                                m.setDistanceMeters(GeoUtils.haversineDistanceMeters(userLat, userLon, m.getLatitude(), m.getLongitude()));
                            }
                            list.add(m);
                        }
                    }
                    enrichUserStateAndEmit(uid, list, liveData);
                })
                .addOnFailureListener(e -> liveData.setValue(
                        Result.error(e.getMessage() != null ? e.getMessage() : "Failed to load memories.")
                ));
        return liveData;
    }

    private void enrichUserStateAndEmit(String uid, List<Memory> memories, MutableLiveData<Result<List<Memory>>> liveData) {
        Task<QuerySnapshot> unlocksTask = db.collection(COL_MEMORY_UNLOCKS).whereEqualTo("userId", uid).get();
        Task<QuerySnapshot> savedTask = db.collection(COL_SAVED_MEMORIES).whereEqualTo("userId", uid).get();

        Tasks.whenAllComplete(unlocksTask, savedTask).addOnCompleteListener(done -> {
            Set<String> unlockedIds = new HashSet<>();
            if (unlocksTask.isSuccessful() && unlocksTask.getResult() != null) {
                for (DocumentSnapshot d : unlocksTask.getResult().getDocuments()) {
                    String mid = d.getString("memoryId");
                    if (mid != null) unlockedIds.add(mid);
                }
            }
            Set<String> savedIds = new HashSet<>();
            if (savedTask.isSuccessful() && savedTask.getResult() != null) {
                for (DocumentSnapshot d : savedTask.getResult().getDocuments()) {
                    String mid = d.getString("memoryId");
                    if (mid != null) savedIds.add(mid);
                }
            }

            for (Memory m : memories) {
                boolean isCreator = uid.equals(m.getCreatorId());
                m.setUnlocked(isCreator || unlockedIds.contains(m.getMemoryId()));
                m.setSaved(savedIds.contains(m.getMemoryId()));
            }
            liveData.setValue(Result.success(memories));
        });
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

        String memoryId = UUID.randomUUID().toString();
        if (imageUri != null) {
            String storagePath = "memories/" + uid + "/" + memoryId + "/cover.jpg";
            StorageReference ref = storage.getReference().child(storagePath);
            ref.putFile(imageUri)
                    .addOnSuccessListener(taskSnapshot -> writeMemoryDocuments(
                            liveData, memoryId, uid, creatorDisplayName, title, message, category,
                            locationName, latitude, longitude, visibility, unlockType, unlockRadius, storagePath
                    ))
                    .addOnFailureListener(e -> liveData.setValue(
                            Result.error("Photograph upload failed: " + (e.getMessage() != null ? e.getMessage() : "Network error"))
                    ));
        } else {
            writeMemoryDocuments(
                    liveData, memoryId, uid, creatorDisplayName, title, message, category,
                    locationName, latitude, longitude, visibility, unlockType, unlockRadius, ""
            );
        }
        return liveData;
    }

    private void writeMemoryDocuments(
            MutableLiveData<Result<Memory>> liveData,
            String memoryId,
            String uid,
            String creatorDisplayName,
            String title,
            String message,
            String category,
            String locationName,
            double latitude,
            double longitude,
            String visibility,
            String unlockType,
            int unlockRadius,
            String coverImagePath
    ) {
        Timestamp now = Timestamp.now();
        Memory memory = new Memory();
        memory.setMemoryId(memoryId);
        memory.setCreatorId(uid);
        memory.setCreatorDisplayName(creatorDisplayName);
        memory.setTitle(title.trim());
        memory.setCategory(category);
        memory.setLocationName(locationName.trim());
        memory.setLatitude(latitude);
        memory.setLongitude(longitude);
        memory.setGeohash(GeoUtils.encodeGeohash(latitude, longitude));
        memory.setVisibility(visibility);
        memory.setUnlockType(unlockType);
        memory.setUnlockRadius(unlockRadius);
        memory.setCoverImagePath(coverImagePath);
        memory.setCreatedAt(now);
        memory.setUpdatedAt(now);
        memory.setIsActive(true);
        memory.setIsDemoData(false);
        memory.setUnlocked(true);

        List<String> imagePaths = new ArrayList<>();
        if (coverImagePath != null && !coverImagePath.isEmpty()) {
            imagePaths.add(coverImagePath);
        }
        MemoryContent content = new MemoryContent(message.trim(), imagePaths, "");

        WriteBatch batch = db.batch();
        batch.set(db.collection(COL_MEMORIES).document(memoryId), memory);
        batch.set(db.collection(COL_MEMORY_CONTENT).document(memoryId), content);

        batch.commit()
                .addOnSuccessListener(unused -> liveData.setValue(Result.success(memory)))
                .addOnFailureListener(e -> liveData.setValue(
                        Result.error("Failed to save capsule: " + (e.getMessage() != null ? e.getMessage() : "Unknown error"))
                ));
    }

    public LiveData<Result<Memory>> fetchMemoryById(String memoryId) {
        MutableLiveData<Result<Memory>> liveData = new MutableLiveData<>(Result.loading());
        String uid = authRepository.getCurrentUserId();
        if (uid == null) {
            liveData.setValue(Result.error("Not signed in."));
            return liveData;
        }
        db.collection(COL_MEMORIES).document(memoryId).get()
                .addOnSuccessListener(doc -> {
                    Memory m = doc.toObject(Memory.class);
                    if (m == null) {
                        liveData.setValue(Result.error("Memory not found."));
                        return;
                    }
                    enrichUserStateAndEmitSingle(uid, m, liveData);
                })
                .addOnFailureListener(e -> liveData.setValue(
                        Result.error(e.getMessage() != null ? e.getMessage() : "Failed to load memory.")
                ));
        return liveData;
    }

    private void enrichUserStateAndEmitSingle(String uid, Memory m, MutableLiveData<Result<Memory>> liveData) {
        String key = uid + "_" + m.getMemoryId();
        Task<DocumentSnapshot> unlockDoc = db.collection(COL_MEMORY_UNLOCKS).document(key).get();
        Task<DocumentSnapshot> savedDoc = db.collection(COL_SAVED_MEMORIES).document(key).get();
        Tasks.whenAllComplete(unlockDoc, savedDoc).addOnCompleteListener(done -> {
            boolean unlocked = uid.equals(m.getCreatorId())
                    || (unlockDoc.isSuccessful() && unlockDoc.getResult() != null && unlockDoc.getResult().exists());
            boolean saved = savedDoc.isSuccessful() && savedDoc.getResult() != null && savedDoc.getResult().exists();
            m.setUnlocked(unlocked);
            m.setSaved(saved);
            liveData.setValue(Result.success(m));
        });
    }

    public LiveData<Result<MemoryContent>> fetchAuthorizedMemoryContent(String memoryId) {
        MutableLiveData<Result<MemoryContent>> liveData = new MutableLiveData<>(Result.loading());
        db.collection(COL_MEMORY_CONTENT).document(memoryId).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        liveData.setValue(Result.success(doc.toObject(MemoryContent.class)));
                    } else {
                        liveData.setValue(Result.error("Memory content unavailable."));
                    }
                })
                .addOnFailureListener(e -> liveData.setValue(
                        Result.error("Access denied or locked: " + e.getMessage())
                ));
        return liveData;
    }

    public LiveData<Result<MemoryContent>> unlockByGps(String memoryId, double latitude, double longitude, float accuracyMeters) {
        MutableLiveData<Result<MemoryContent>> liveData = new MutableLiveData<>(Result.loading());
        Map<String, Object> data = new HashMap<>();
        data.put("memoryId", memoryId);
        data.put("latitude", latitude);
        data.put("longitude", longitude);
        data.put("accuracyMeters", (double) accuracyMeters);

        functions.getHttpsCallable("unlockMemoryByGps")
                .call(data)
                .addOnSuccessListener(res -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> body = (Map<String, Object>) res.getData();
                    MemoryContent content = parseContentFromFunction(body);
                    liveData.setValue(Result.success(content));
                })
                .addOnFailureListener(e -> liveData.setValue(
                        Result.error(e.getMessage() != null ? e.getMessage() : "GPS unlock failed.")
                ));
        return liveData;
    }

    public LiveData<Result<String>> generateQrPayload(String memoryId) {
        MutableLiveData<Result<String>> liveData = new MutableLiveData<>(Result.loading());
        Map<String, Object> data = new HashMap<>();
        data.put("memoryId", memoryId);

        functions.getHttpsCallable("generateQrToken")
                .call(data)
                .addOnSuccessListener(res -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> body = (Map<String, Object>) res.getData();
                    String payload = body != null ? (String) body.get("qrPayload") : null;
                    if (payload != null) {
                        liveData.setValue(Result.success(payload));
                    } else {
                        liveData.setValue(Result.error("Empty QR payload returned."));
                    }
                })
                .addOnFailureListener(e -> liveData.setValue(
                        Result.error(e.getMessage() != null ? e.getMessage() : "Failed to generate QR seal.")
                ));
        return liveData;
    }

    public LiveData<Result<String>> unlockByQr(String qrPayload) {
        MutableLiveData<Result<String>> liveData = new MutableLiveData<>(Result.loading());
        Map<String, Object> data = new HashMap<>();
        data.put("qrPayload", qrPayload);

        functions.getHttpsCallable("unlockMemoryByQr")
                .call(data)
                .addOnSuccessListener(res -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> body = (Map<String, Object>) res.getData();
                    String memoryId = body != null ? (String) body.get("memoryId") : null;
                    if (memoryId != null) {
                        liveData.setValue(Result.success(memoryId));
                    } else {
                        liveData.setValue(Result.error("Invalid QR response."));
                    }
                })
                .addOnFailureListener(e -> liveData.setValue(
                        Result.error(e.getMessage() != null ? e.getMessage() : "Invalid or unauthorized QR code.")
                ));
        return liveData;
    }

    @SuppressWarnings("unchecked")
    private MemoryContent parseContentFromFunction(Map<String, Object> body) {
        MemoryContent content = new MemoryContent();
        if (body == null) return content;
        Object rawContent = body.get("content");
        if (rawContent instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) rawContent;
            content.setMessage((String) map.get("message"));
            Object imgs = map.get("imagePaths");
            if (imgs instanceof List) {
                content.setImagePaths((List<String>) imgs);
            }
            content.setAdditionalContent((String) map.get("additionalContent"));
        }
        return content;
    }

    public LiveData<Result<Boolean>> toggleSaveMemory(String memoryId, boolean currentlySaved) {
        MutableLiveData<Result<Boolean>> liveData = new MutableLiveData<>(Result.loading());
        String uid = authRepository.getCurrentUserId();
        if (uid == null) {
            liveData.setValue(Result.error("Not signed in."));
            return liveData;
        }
        String docId = uid + "_" + memoryId;
        if (currentlySaved) {
            db.collection(COL_SAVED_MEMORIES).document(docId).delete()
                    .addOnSuccessListener(unused -> liveData.setValue(Result.success(false)))
                    .addOnFailureListener(e -> liveData.setValue(Result.error(e.getMessage())));
        } else {
            Map<String, Object> save = new HashMap<>();
            save.put("userId", uid);
            save.put("memoryId", memoryId);
            save.put("savedAt", Timestamp.now());
            db.collection(COL_SAVED_MEMORIES).document(docId).set(save)
                    .addOnSuccessListener(unused -> liveData.setValue(Result.success(true)))
                    .addOnFailureListener(e -> liveData.setValue(Result.error(e.getMessage())));
        }
        return liveData;
    }

    public LiveData<Result<Void>> updateOwnMemory(String memoryId, String newTitle, String newMessage, String newVisibility) {
        MutableLiveData<Result<Void>> liveData = new MutableLiveData<>(Result.loading());
        WriteBatch batch = db.batch();
        Map<String, Object> memUpdates = new HashMap<>();
        memUpdates.put("title", newTitle.trim());
        memUpdates.put("visibility", newVisibility);
        memUpdates.put("updatedAt", Timestamp.now());
        batch.update(db.collection(COL_MEMORIES).document(memoryId), memUpdates);

        Map<String, Object> contentUpdates = new HashMap<>();
        contentUpdates.put("message", newMessage.trim());
        batch.update(db.collection(COL_MEMORY_CONTENT).document(memoryId), contentUpdates);

        batch.commit()
                .addOnSuccessListener(unused -> liveData.setValue(Result.success(null)))
                .addOnFailureListener(e -> liveData.setValue(Result.error(e.getMessage())));
        return liveData;
    }

    public LiveData<Result<Void>> deleteOwnMemory(String memoryId) {
        MutableLiveData<Result<Void>> liveData = new MutableLiveData<>(Result.loading());
        WriteBatch batch = db.batch();
        batch.delete(db.collection(COL_MEMORY_CONTENT).document(memoryId));
        batch.delete(db.collection(COL_MEMORIES).document(memoryId));
        batch.commit()
                .addOnSuccessListener(unused -> liveData.setValue(Result.success(null)))
                .addOnFailureListener(e -> liveData.setValue(Result.error(e.getMessage())));
        return liveData;
    }

    public LiveData<Result<Void>> reportMemory(String memoryId, String reason) {
        MutableLiveData<Result<Void>> liveData = new MutableLiveData<>(Result.loading());
        String uid = authRepository.getCurrentUserId();
        if (uid == null) {
            liveData.setValue(Result.error("Not signed in."));
            return liveData;
        }
        String reportId = UUID.randomUUID().toString();
        Map<String, Object> report = new HashMap<>();
        report.put("reportId", reportId);
        report.put("memoryId", memoryId);
        report.put("reporterId", uid);
        report.put("reason", reason.trim());
        report.put("createdAt", Timestamp.now());
        report.put("status", "PENDING");
        db.collection(COL_REPORTS).document(reportId).set(report)
                .addOnSuccessListener(unused -> liveData.setValue(Result.success(null)))
                .addOnFailureListener(e -> liveData.setValue(Result.error(e.getMessage())));
        return liveData;
    }

    public LiveData<Result<List<Memory>>> fetchCreatedMemories() {
        MutableLiveData<Result<List<Memory>>> liveData = new MutableLiveData<>(Result.loading());
        String uid = authRepository.getCurrentUserId();
        if (uid == null) {
            liveData.setValue(Result.error("Not signed in."));
            return liveData;
        }
        db.collection(COL_MEMORIES)
                .whereEqualTo("creatorId", uid)
                .whereEqualTo("isActive", true)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    List<Memory> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        Memory m = d.toObject(Memory.class);
                        if (m != null) {
                            m.setUnlocked(true);
                            list.add(m);
                        }
                    }
                    liveData.setValue(Result.success(list));
                })
                .addOnFailureListener(e -> liveData.setValue(Result.error(e.getMessage())));
        return liveData;
    }

    public LiveData<Result<List<Memory>>> fetchMemoriesFromCollection(String collectionName) {
        MutableLiveData<Result<List<Memory>>> liveData = new MutableLiveData<>(Result.loading());
        String uid = authRepository.getCurrentUserId();
        if (uid == null) {
            liveData.setValue(Result.error("Not signed in."));
            return liveData;
        }
        db.collection(collectionName)
                .whereEqualTo("userId", uid)
                .get()
                .addOnSuccessListener(snap -> {
                    List<Task<DocumentSnapshot>> memoryTasks = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        String mid = d.getString("memoryId");
                        if (mid != null) {
                            memoryTasks.add(db.collection(COL_MEMORIES).document(mid).get());
                        }
                    }
                    if (memoryTasks.isEmpty()) {
                        liveData.setValue(Result.success(new ArrayList<>()));
                        return;
                    }
                    Tasks.whenAllComplete(memoryTasks).addOnCompleteListener(done -> {
                        List<Memory> result = new ArrayList<>();
                        for (Task<DocumentSnapshot> t : memoryTasks) {
                            if (t.isSuccessful() && t.getResult() != null && t.getResult().exists()) {
                                Memory m = t.getResult().toObject(Memory.class);
                                if (m != null && m.getIsActive()) {
                                    result.add(m);
                                }
                            }
                        }
                        enrichUserStateAndEmit(uid, result, liveData);
                    });
                })
                .addOnFailureListener(e -> liveData.setValue(Result.error(e.getMessage())));
        return liveData;
    }

    public LiveData<Result<List<MemoryTrail>>> fetchTrails() {
        MutableLiveData<Result<List<MemoryTrail>>> liveData = new MutableLiveData<>(Result.loading());
        db.collection(COL_MEMORY_TRAILS)
                .whereEqualTo("isActive", true)
                .get()
                .addOnSuccessListener(snap -> {
                    List<MemoryTrail> trails = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        MemoryTrail t = d.toObject(MemoryTrail.class);
                        if (t != null) trails.add(t);
                    }
                    liveData.setValue(Result.success(trails));
                })
                .addOnFailureListener(e -> liveData.setValue(Result.error(e.getMessage())));
        return liveData;
    }

    public LiveData<Result<List<Memory>>> fetchMemoriesByIds(List<String> memoryIds) {
        MutableLiveData<Result<List<Memory>>> liveData = new MutableLiveData<>(Result.loading());
        String uid = authRepository.getCurrentUserId();
        if (uid == null || memoryIds == null || memoryIds.isEmpty()) {
            liveData.setValue(Result.success(new ArrayList<>()));
            return liveData;
        }
        List<Task<DocumentSnapshot>> tasks = new ArrayList<>();
        for (String id : memoryIds) {
            tasks.add(db.collection(COL_MEMORIES).document(id).get());
        }
        Tasks.whenAllComplete(tasks).addOnCompleteListener(done -> {
            List<Memory> list = new ArrayList<>();
            for (Task<DocumentSnapshot> t : tasks) {
                if (t.isSuccessful() && t.getResult() != null && t.getResult().exists()) {
                    Memory m = t.getResult().toObject(Memory.class);
                    if (m != null && m.getIsActive()) list.add(m);
                }
            }
            enrichUserStateAndEmit(uid, list, liveData);
        });
        return liveData;
    }

    public StorageReference getStorageReference(String path) {
        return storage.getReference().child(path);
    }
}
