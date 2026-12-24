package com.timecapsule.app.presentation.map;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.timecapsule.app.R;
import com.timecapsule.app.databinding.FragmentMapBinding;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.domain.model.Memory;
import com.timecapsule.app.domain.model.Result;
import com.timecapsule.app.location.LocationHelper;
import com.timecapsule.app.presentation.discover.MemoryCardAdapter;
import com.timecapsule.app.presentation.memory.MemoryDetailActivity;
import com.timecapsule.app.utils.GeoUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MapFragment extends Fragment implements OnMapReadyCallback {
    private static final LatLng MUMBAI_DEFAULT = new LatLng(19.2300, 72.8500);
    private FragmentMapBinding binding;
    private GoogleMap googleMap;
    private LocationHelper locationHelper;
    private MemoryCardAdapter listAdapter;
    private boolean isListView = false;
    private final Map<Marker, Memory> markerMap = new HashMap<>();
    private Memory selectedMemory;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentMapBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        locationHelper = ServiceLocator.getInstance().getLocationHelper();

        listAdapter = new MemoryCardAdapter(this::openMemory);
        binding.rvMapListFallback.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvMapListFallback.setAdapter(listAdapter);

        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager()
                .findFragmentById(R.id.googleMapContainer);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        binding.btnToggleMapList.setOnClickListener(v -> toggleViewMode());
        binding.btnRecenterMap.setOnClickListener(v -> centerOnUserAndLoad());
        binding.btnOpenFromMap.setOnClickListener(v -> {
            if (selectedMemory != null) openMemory(selectedMemory);
        });
    }

    private void toggleViewMode() {
        isListView = !isListView;
        binding.rvMapListFallback.setVisibility(isListView ? View.VISIBLE : View.GONE);
        binding.btnToggleMapList.setText(isListView ? "Map View" : "List View");
        if (isListView) binding.cardMapPreview.setVisibility(View.GONE);
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        this.googleMap = map;
        googleMap.getUiSettings().setMyLocationButtonEnabled(false);
        googleMap.setOnMarkerClickListener(marker -> {
            Memory m = markerMap.get(marker);
            if (m != null) showPreview(m);
            return false;
        });
        googleMap.setOnMapClickListener(latLng -> binding.cardMapPreview.setVisibility(View.GONE));
        centerOnUserAndLoad();
    }

    @SuppressLint("MissingPermission")
    private void centerOnUserAndLoad() {
        if (googleMap != null && locationHelper.hasLocationPermission()) {
            googleMap.setMyLocationEnabled(true);
        }
        if (locationHelper.hasLocationPermission() && locationHelper.isLocationEnabled()) {
            locationHelper.fetchCurrentLocation(new LocationHelper.LocationCallback() {
                @Override
                public void onLocationResult(Location location) {
                    if (!isAdded()) return;
                    LatLng pos = new LatLng(location.getLatitude(), location.getLongitude());
                    if (googleMap != null) {
                        googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(pos, 13f));
                    }
                    loadMemories(location.getLatitude(), location.getLongitude());
                }

                @Override
                public void onLocationError(String errorMessage) {
                    if (!isAdded()) return;
                    fallbackToMumbaiCenter();
                }
            });
        } else {
            fallbackToMumbaiCenter();
        }
    }

    private void fallbackToMumbaiCenter() {
        if (googleMap != null) {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(MUMBAI_DEFAULT, 11.5f));
        }
        loadMemories(MUMBAI_DEFAULT.latitude, MUMBAI_DEFAULT.longitude);
    }

    private void loadMemories(double lat, double lon) {
        ServiceLocator.getInstance().getMemoryRepository()
                .fetchNearbyPublicMemories(lat, lon, 30000.0)
                .observe(getViewLifecycleOwner(), res -> {
                    if (res.status == Result.Status.SUCCESS && res.data != null) {
                        listAdapter.submitList(res.data);
                        renderMarkers(res.data);
                    }
                });
    }

    private void renderMarkers(List<Memory> memories) {
        if (googleMap == null) return;
        googleMap.clear();
        markerMap.clear();
        for (Memory m : memories) {
            float hue = m.isUnlocked()
                    ? BitmapDescriptorFactory.HUE_GREEN
                    : BitmapDescriptorFactory.HUE_ORANGE;
            Marker marker = googleMap.addMarker(new MarkerOptions()
                    .position(new LatLng(m.getLatitude(), m.getLongitude()))
                    .title(m.getTitle())
                    .snippet(m.getLocationName())
                    .icon(BitmapDescriptorFactory.defaultMarker(hue)));
            if (marker != null) {
                markerMap.put(marker, m);
            }
        }
    }

    private void showPreview(Memory memory) {
        this.selectedMemory = memory;
        binding.tvMapPreviewTitle.setText(memory.getTitle());
        String status = memory.isUnlocked() ? "Unlocked" : ("Sealed (" + memory.getUnlockType() + ")");
        binding.tvMapPreviewMeta.setText(memory.getLocationName() + " • "
                + GeoUtils.formatDistance(memory.getDistanceMeters()) + " • " + status);
        binding.cardMapPreview.setVisibility(View.VISIBLE);
    }

    private void openMemory(Memory memory) {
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
