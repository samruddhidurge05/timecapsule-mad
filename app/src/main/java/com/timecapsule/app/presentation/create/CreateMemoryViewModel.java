package com.timecapsule.app.presentation.create;

import android.net.Uri;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;
import com.timecapsule.app.data.repository.DraftRepository;
import com.timecapsule.app.data.repository.MemoryRepository;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.domain.model.Memory;
import com.timecapsule.app.domain.model.MemoryDraft;
import com.timecapsule.app.domain.model.Result;

public class CreateMemoryViewModel extends ViewModel {
    private final MemoryRepository memoryRepository;
    private final DraftRepository draftRepository;

    public CreateMemoryViewModel() {
        ServiceLocator locator = ServiceLocator.getInstance();
        this.memoryRepository = locator.getMemoryRepository();
        this.draftRepository = locator.getDraftRepository();
    }

    public LiveData<Result<Memory>> publishMemory(
            String title,
            String message,
            String category,
            String placeName,
            double latitude,
            double longitude,
            String visibility,
            String unlockType,
            int unlockRadius,
            String creatorDisplayName,
            Uri imageUri
    ) {
        return memoryRepository.createMemory(
                title, message, category, placeName,
                latitude, longitude, visibility, unlockType,
                unlockRadius, creatorDisplayName, imageUri
        );
    }

    public void saveDraft(MemoryDraft draft, Runnable onSaved) {
        draftRepository.saveDraft(draft, onSaved);
    }
}
