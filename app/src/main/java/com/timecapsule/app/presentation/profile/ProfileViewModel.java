package com.timecapsule.app.presentation.profile;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;
import com.timecapsule.app.data.repository.AuthRepository;
import com.timecapsule.app.data.repository.MemoryRepository;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.domain.model.Memory;
import com.timecapsule.app.domain.model.Result;
import com.timecapsule.app.domain.model.UserProfile;
import java.util.List;

public class ProfileViewModel extends ViewModel {
    private final AuthRepository authRepository;
    private final MemoryRepository memoryRepository;

    public ProfileViewModel() {
        ServiceLocator locator = ServiceLocator.getInstance();
        this.authRepository = locator.getAuthRepository();
        this.memoryRepository = locator.getMemoryRepository();
    }

    public LiveData<Result<UserProfile>> fetchProfile() {
        return authRepository.fetchCurrentUserProfile();
    }

    public LiveData<Result<Void>> updateAnonymousDisplay(boolean anonymous) {
        return authRepository.updateAnonymousPreference(anonymous);
    }

    public LiveData<Result<List<Memory>>> fetchCreated() {
        return memoryRepository.fetchCreatedMemories();
    }

    public LiveData<Result<List<Memory>>> fetchUnlocked() {
        return memoryRepository.fetchMemoriesFromCollection(MemoryRepository.COL_MEMORY_UNLOCKS);
    }

    public void logout() {
        authRepository.logout();
    }
}
