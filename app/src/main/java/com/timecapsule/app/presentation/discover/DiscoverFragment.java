package com.timecapsule.app.presentation.discover;

import android.Manifest;
import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.chip.Chip;
import com.timecapsule.app.databinding.FragmentDiscoverBinding;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.domain.model.Memory;
import com.timecapsule.app.domain.model.MemoryCategory;
import com.timecapsule.app.domain.model.Result;
import com.timecapsule.app.location.LocationHelper;
import com.timecapsule.app.presentation.archive.TrailDetailActivity;
import com.timecapsule.app.presentation.memory.MemoryDetailActivity;
import com.timecapsule.app.presentation.scanner.QrScannerActivity;
import java.util.ArrayList;

public class DiscoverFragment extends Fragment {
    private FragmentDiscoverBinding binding;
    private DiscoverViewModel viewModel;
    private MemoryCardAdapter memoryAdapter;
    private TrailCardAdapter trailAdapter;
    private LocationHelper locationHelper;

    private final ActivityResultLauncher<String[]> locationPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> refreshDiscovery());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDiscoverBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(DiscoverViewModel.class);
        locationHelper = ServiceLocator.getInstance().getLocationHelper();

        setupGreeting();
        setupCategoryChips();
        setupRecyclerViews();
        setupListeners();
        observeData();

        refreshDiscovery();
        viewModel.loadTrails();
    }

    private void setupGreeting() {
        ServiceLocator.getInstance().getAuthRepository().fetchCurrentUserProfile().observe(getViewLifecycleOwner(), res -> {
            if (res.status == Result.Status.SUCCESS && res.data != null) {
                binding.tvGreeting.setText("Welcome back, " + res.data.getDisplayName());
            }
        });
    }

    private void setupCategoryChips() {
        binding.chipGroupCategories.removeAllViews();
        addChip("All", true);
        for (MemoryCategory cat : MemoryCategory.values()) {
            addChip(cat.getDisplayName(), false);
        }
    }

    private void addChip(String label, boolean checked) {
        Chip chip = new Chip(requireContext());
        chip.setText(label);
        chip.setCheckable(true);
        chip.setChecked(checked);
        chip.setOnClickListener(v -> viewModel.setCategoryFilter(label));
        binding.chipGroupCategories.addView(chip);
    }

    private void setupRecyclerViews() {
        memoryAdapter = new MemoryCardAdapter(this::openMemoryDetail);
        binding.rvNearbyMemories.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvNearbyMemories.setAdapter(memoryAdapter);

        trailAdapter = new TrailCardAdapter(trail -> {
            Intent intent = new Intent(requireContext(), TrailDetailActivity.class);
            intent.putExtra(TrailDetailActivity.EXTRA_TRAIL_TITLE, trail.getTitle());
            intent.putExtra(TrailDetailActivity.EXTRA_TRAIL_DESC, trail.getDescription());
            intent.putStringArrayListExtra(TrailDetailActivity.EXTRA_MEMORY_IDS,
                    trail.getMemoryIds() != null ? new ArrayList<>(trail.getMemoryIds()) : new ArrayList<>());
            startActivity(intent);
        });
        binding.rvTrails.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.rvTrails.setAdapter(trailAdapter);
    }

    private void setupListeners() {
        binding.swipeDiscover.setOnRefreshListener(this::refreshDiscovery);
        binding.btnGrantLocation.setOnClickListener(v -> locationPermLauncher.launch(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        }));
        binding.btnScanQrTop.setOnClickListener(v -> startActivity(new Intent(requireContext(), QrScannerActivity.class)));

        binding.etSearchMemories.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.setSearchQuery(s != null ? s.toString() : "");
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void observeData() {
        viewModel.getTrails().observe(getViewLifecycleOwner(), trailAdapter::submitList);
        viewModel.getFilteredMemories().observe(getViewLifecycleOwner(), res -> {
            binding.swipeDiscover.setRefreshing(false);
            binding.progressDiscover.setVisibility(res.status == Result.Status.LOADING ? View.VISIBLE : View.GONE);
            if (res.status == Result.Status.SUCCESS) {
                boolean empty = res.data == null || res.data.isEmpty();
                binding.tvDiscoverEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
                memoryAdapter.submitList(res.data);
            } else if (res.status == Result.Status.ERROR) {
                Toast.makeText(requireContext(), res.message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void refreshDiscovery() {
        if (!locationHelper.hasLocationPermission()) {
            binding.cardLocationPermission.setVisibility(View.VISIBLE);
            binding.tvLocationStatus.setText("Location permission needed");
            viewModel.loadRecentWithoutLocation();
            return;
        }
        binding.cardLocationPermission.setVisibility(View.GONE);
        if (!locationHelper.isLocationEnabled()) {
            binding.tvLocationStatus.setText("GPS turned off — showing recent");
            viewModel.loadRecentWithoutLocation();
            return;
        }
        binding.tvLocationStatus.setText("Locating nearby stories…");
        locationHelper.fetchCurrentLocation(new LocationHelper.LocationCallback() {
            @Override
            public void onLocationResult(Location location) {
                if (!isAdded()) return;
                binding.tvLocationStatus.setText(String.format("Near %.4f, %.4f", location.getLatitude(), location.getLongitude()));
                viewModel.loadNearby(location.getLatitude(), location.getLongitude());
            }

            @Override
            public void onLocationError(String errorMessage) {
                if (!isAdded()) return;
                binding.tvLocationStatus.setText("GPS unavailable — showing recent");
                viewModel.loadRecentWithoutLocation();
            }
        });
    }

    private void openMemoryDetail(Memory memory) {
        Intent intent = new Intent(requireContext(), MemoryDetailActivity.class);
        intent.putExtra(MemoryDetailActivity.EXTRA_MEMORY_ID, memory.getMemoryId());
        intent.putExtra(MemoryDetailActivity.EXTRA_DISTANCE_METERS, memory.getDistanceMeters());
        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
