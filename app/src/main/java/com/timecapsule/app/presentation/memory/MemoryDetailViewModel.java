package com.timecapsule.app.presentation.memory;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;
import com.timecapsule.app.data.repository.MemoryRepository;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.domain.model.Memory;
import com.timecapsule.app.domain.model.MemoryContent;
import com.timecapsule.app.domain.model.Result;

public class MemoryDetailViewModel extends ViewModel {
    private final MemoryRepository memoryRepository;

    public MemoryDetailViewModel() {
        this.memoryRepository = ServiceLocator.getInstance().getMemoryRepository();
    }

    public LiveData<Result<Memory>> loadMemory(String memoryId) {
        return memoryRepository.fetchMemoryById(memoryId);
    }

    public LiveData<Result<MemoryContent>> loadContent(String memoryId) {
        return memoryRepository.fetchAuthorizedMemoryContent(memoryId);
    }

    public LiveData<Result<MemoryContent>> unlockByGps(String memoryId, double lat, double lon, float accuracy) {
        return memoryRepository.unlockByGps(memoryId, lat, lon, accuracy);
    }

    public LiveData<Result<Boolean>> toggleSave(String memoryId, boolean currentlySaved) {
        return memoryRepository.toggleSaveMemory(memoryId, currentlySaved);
    }

    public LiveData<Result<Void>> updateMemory(String memoryId, String title, String message, String visibility) {
        return memoryRepository.updateOwnMemory(memoryId, title, message, visibility);
    }

    public LiveData<Result<Void>> deleteMemory(String memoryId) {
        return memoryRepository.deleteOwnMemory(memoryId);
    }

    public LiveData<Result<Void>> reportMemory(String memoryId, String reason) {
        return memoryRepository.reportMemory(memoryId, reason);
    }
}
