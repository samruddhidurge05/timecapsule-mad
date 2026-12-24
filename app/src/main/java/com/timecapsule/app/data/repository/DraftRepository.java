package com.timecapsule.app.data.repository;

import android.net.Uri;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.timecapsule.app.data.local.DraftDao;
import com.timecapsule.app.domain.model.Memory;
import com.timecapsule.app.domain.model.MemoryDraft;
import com.timecapsule.app.domain.model.Result;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DraftRepository {
    private final DraftDao draftDao;
    private final MemoryRepository memoryRepository;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();

    public DraftRepository(DraftDao draftDao, MemoryRepository memoryRepository) {
        this.draftDao = draftDao;
        this.memoryRepository = memoryRepository;
    }

    public LiveData<List<MemoryDraft>> loadDrafts() {
        MutableLiveData<List<MemoryDraft>> liveData = new MutableLiveData<>();
        ioExecutor.execute(() -> liveData.postValue(draftDao.getAllDrafts()));
        return liveData;
    }

    public void saveDraft(MemoryDraft draft, Runnable onSaved) {
        ioExecutor.execute(() -> {
            draftDao.insertOrUpdate(draft);
            if (onSaved != null) onSaved.run();
        });
    }

    public void deleteDraft(long localId, Runnable onDeleted) {
        ioExecutor.execute(() -> {
            draftDao.delete(localId);
            if (onDeleted != null) onDeleted.run();
        });
    }

    public LiveData<Result<Memory>> retryDraftUpload(MemoryDraft draft, String creatorDisplayName) {
        ioExecutor.execute(() -> draftDao.updateStatus(draft.getLocalId(), MemoryDraft.STATUS_PENDING, null));
        Uri imageUri = draft.getLocalImageUri() != null && !draft.getLocalImageUri().isEmpty()
                ? Uri.parse(draft.getLocalImageUri())
                : null;
        LiveData<Result<Memory>> uploadLiveData = memoryRepository.createMemory(
                draft.getTitle(),
                draft.getMessage(),
                draft.getCategory(),
                draft.getLocationName(),
                draft.getLatitude(),
                draft.getLongitude(),
                draft.getVisibility(),
                draft.getUnlockType(),
                draft.getUnlockRadius(),
                creatorDisplayName,
                imageUri
        );
        uploadLiveData.observeForever(res -> {
            if (res.status == Result.Status.SUCCESS) {
                ioExecutor.execute(() -> draftDao.updateStatus(draft.getLocalId(), MemoryDraft.STATUS_COMPLETED, null));
            } else if (res.status == Result.Status.ERROR) {
                ioExecutor.execute(() -> draftDao.updateStatus(draft.getLocalId(), MemoryDraft.STATUS_FAILED, res.message));
            }
        });
        return uploadLiveData;
    }
}
