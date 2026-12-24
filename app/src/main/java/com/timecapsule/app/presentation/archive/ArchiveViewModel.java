package com.timecapsule.app.presentation.archive;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;
import com.timecapsule.app.data.repository.DraftRepository;
import com.timecapsule.app.data.repository.MemoryRepository;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.domain.model.Memory;
import com.timecapsule.app.domain.model.MemoryDraft;
import com.timecapsule.app.domain.model.Result;
import java.util.List;

public class ArchiveViewModel extends ViewModel {
    private final MemoryRepository memoryRepository;
    private final DraftRepository draftRepository;

    public ArchiveViewModel() {
        ServiceLocator locator = ServiceLocator.getInstance();
        this.memoryRepository = locator.getMemoryRepository();
        this.draftRepository = locator.getDraftRepository();
    }

    public LiveData<Result<List<Memory>>> loadCreated() {
        return memoryRepository.fetchCreatedMemories();
    }

    public LiveData<Result<List<Memory>>> loadSaved() {
        return memoryRepository.fetchMemoriesFromCollection(MemoryRepository.COL_SAVED_MEMORIES);
    }

    public LiveData<Result<List<Memory>>> loadUnlocked() {
        return memoryRepository.fetchMemoriesFromCollection(MemoryRepository.COL_MEMORY_UNLOCKS);
    }

    public LiveData<List<MemoryDraft>> loadDrafts() {
        return draftRepository.loadDrafts();
    }

    public LiveData<Result<Memory>> retryDraft(MemoryDraft draft, String creatorName) {
        return draftRepository.retryDraftUpload(draft, creatorName);
    }

    public void deleteDraft(long localId, Runnable onDeleted) {
        draftRepository.deleteDraft(localId, onDeleted);
    }
}
