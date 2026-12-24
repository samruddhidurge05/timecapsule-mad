package com.timecapsule.app.presentation.discover;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.timecapsule.app.data.repository.MemoryRepository;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.domain.model.Memory;
import com.timecapsule.app.domain.model.MemoryTrail;
import com.timecapsule.app.domain.model.Result;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DiscoverViewModel extends ViewModel {
    private static final double DEFAULT_DISCOVERY_RADIUS_METERS = 25000.0; // 25 km for Mumbai metro discovery

    private final MemoryRepository memoryRepository;
    private final MediatorLiveData<Result<List<Memory>>> filteredMemories = new MediatorLiveData<>();
    private final MutableLiveData<List<MemoryTrail>> trails = new MutableLiveData<>(new ArrayList<>());

    private List<Memory> allLoadedMemories = new ArrayList<>();
    private String currentSearch = "";
    private String currentCategory = "All";

    public DiscoverViewModel() {
        this.memoryRepository = ServiceLocator.getInstance().getMemoryRepository();
    }

    public LiveData<Result<List<Memory>>> getFilteredMemories() {
        return filteredMemories;
    }

    public LiveData<List<MemoryTrail>> getTrails() {
        return trails;
    }

    public void loadNearby(double lat, double lon) {
        LiveData<Result<List<Memory>>> source = memoryRepository.fetchNearbyPublicMemories(lat, lon, DEFAULT_DISCOVERY_RADIUS_METERS);
        filteredMemories.addSource(source, res -> {
            if (res.status == Result.Status.SUCCESS && res.data != null) {
                allLoadedMemories = res.data;
                applyFilters();
                filteredMemories.removeSource(source);
            } else {
                filteredMemories.setValue(res);
                if (res.status == Result.Status.ERROR) {
                    filteredMemories.removeSource(source);
                }
            }
        });
    }

    public void loadRecentWithoutLocation() {
        LiveData<Result<List<Memory>>> source = memoryRepository.fetchRecentPublicMemories(0, 0, false);
        filteredMemories.addSource(source, res -> {
            if (res.status == Result.Status.SUCCESS && res.data != null) {
                allLoadedMemories = res.data;
                applyFilters();
                filteredMemories.removeSource(source);
            } else {
                filteredMemories.setValue(res);
                if (res.status == Result.Status.ERROR) {
                    filteredMemories.removeSource(source);
                }
            }
        });
    }

    public void loadTrails() {
        memoryRepository.fetchTrails().observeForever(res -> {
            if (res.status == Result.Status.SUCCESS && res.data != null) {
                trails.setValue(res.data);
            }
        });
    }

    public void setSearchQuery(String query) {
        this.currentSearch = query != null ? query.trim().toLowerCase(Locale.getDefault()) : "";
        applyFilters();
    }

    public void setCategoryFilter(String category) {
        this.currentCategory = category != null ? category : "All";
        applyFilters();
    }

    private void applyFilters() {
        List<Memory> out = new ArrayList<>();
        for (Memory m : allLoadedMemories) {
            boolean matchesCat = "All".equalsIgnoreCase(currentCategory)
                    || currentCategory.equalsIgnoreCase(m.getCategory());
            boolean matchesQuery = currentSearch.isEmpty()
                    || (m.getTitle() != null && m.getTitle().toLowerCase(Locale.getDefault()).contains(currentSearch))
                    || (m.getLocationName() != null && m.getLocationName().toLowerCase(Locale.getDefault()).contains(currentSearch));
            if (matchesCat && matchesQuery) {
                out.add(m);
            }
        }
        filteredMemories.setValue(Result.success(out));
    }
}
