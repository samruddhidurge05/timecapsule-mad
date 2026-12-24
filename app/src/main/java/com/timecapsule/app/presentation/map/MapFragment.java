package com.timecapsule.app.presentation.map;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.timecapsule.app.R;
import com.timecapsule.app.databinding.FragmentMapBinding;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.domain.model.Memory;
import com.timecapsule.app.domain.model.Result;
import com.timecapsule.app.location.LocationHelper;
import com.timecapsule.app.presentation.discover.MemoryCardAdapter;
import com.timecapsule.app.presentation.memory.MemoryDetailActivity;
import com.timecapsule.app.utils.GeoUtils;
import java.util.ArrayList;
import java.util.List;
import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Overlay;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

public class MapFragment extends Fragment {
    private static final GeoPoint MUMBAI_DEFAULT = new GeoPoint(19.2300, 72.8500);
    private FragmentMapBinding binding;
    private MapView mapView;
    private MyLocationNewOverlay myLocationOverlay;
    private LocationHelper locationHelper;
    private MemoryCardAdapter listAdapter;
    private boolean isListView = false;
    private final List<Overlay> markerOverlays = new ArrayList<>();
    private Memory selectedMemory;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Context appContext = requireContext().getApplicationContext();
        Configuration.getInstance().load(appContext, appContext.getSharedPreferences("osmdroid", Context.MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(appContext.getPackageName());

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

        setupOsmMap();

        binding.btnToggleMapList.setOnClickListener(v -> toggleViewMode());
        binding.btnRecenterMap.setOnClickListener(v -> centerOnUserAndLoad());
        binding.btnOpenFromMap.setOnClickListener(v -> {
            if (selectedMemory != null) openMemory(selectedMemory);
        });
    }

    private void setupOsmMap() {
        mapView = binding.osmMapView;
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.getController().setZoom(11.5);
        mapView.getController().setCenter(MUMBAI_DEFAULT);

        MapEventsOverlay eventsOverlay = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                if (binding != null) {
                    binding.cardMapPreview.setVisibility(View.GONE);
                }
                return false;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                return false;
            }
        });
        mapView.getOverlays().add(eventsOverlay);

        myLocationOverlay = new MyLocationNewOverlay(new GpsMyLocationProvider(requireContext()), mapView);
        mapView.getOverlays().add(myLocationOverlay);

        centerOnUserAndLoad();
    }

    private void toggleViewMode() {
        isListView = !isListView;
        binding.rvMapListFallback.setVisibility(isListView ? View.VISIBLE : View.GONE);
        binding.btnToggleMapList.setText(isListView ? "Map View" : "List View");
        if (isListView) binding.cardMapPreview.setVisibility(View.GONE);
    }

    private void centerOnUserAndLoad() {
        if (myLocationOverlay != null && locationHelper.hasLocationPermission()) {
            myLocationOverlay.enableMyLocation();
        }
        if (locationHelper.hasLocationPermission() && locationHelper.isLocationEnabled()) {
            locationHelper.fetchCurrentLocation(new LocationHelper.LocationCallback() {
                @Override
                public void onLocationResult(Location location) {
                    if (!isAdded()) return;
                    GeoPoint pos = new GeoPoint(location.getLatitude(), location.getLongitude());
                    if (mapView != null) {
                        mapView.getController().animateTo(pos, 13.5, 600L);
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
        if (mapView != null) {
            mapView.getController().setZoom(11.5);
            mapView.getController().setCenter(MUMBAI_DEFAULT);
        }
        loadMemories(MUMBAI_DEFAULT.getLatitude(), MUMBAI_DEFAULT.getLongitude());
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
        if (mapView == null || !isAdded()) return;
        mapView.getOverlays().removeAll(markerOverlays);
        markerOverlays.clear();

        int unlockedColor = ContextCompat.getColor(requireContext(), R.color.tc_deep_forest_green);
        int sealedColor = ContextCompat.getColor(requireContext(), R.color.tc_muted_terracotta);

        for (Memory m : memories) {
            Marker marker = new Marker(mapView);
            marker.setPosition(new GeoPoint(m.getLatitude(), m.getLongitude()));
            marker.setTitle(m.getTitle());
            marker.setSubDescription(m.getLocationName());
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);

            Drawable pin = createTintedPin(m.isUnlocked() ? unlockedColor : sealedColor);
            if (pin != null) {
                marker.setIcon(pin);
            }

            marker.setOnMarkerClickListener((clickedMarker, view) -> {
                showPreview(m);
                return true;
            });

            markerOverlays.add(marker);
            mapView.getOverlays().add(marker);
        }
        mapView.invalidate();
    }

    @Nullable
    private Drawable createTintedPin(int color) {
        Drawable base = ContextCompat.getDrawable(requireContext(), R.drawable.ic_location_pin);
        if (base == null) return null;
        Drawable wrapped = DrawableCompat.wrap(base.mutate());
        DrawableCompat.setTint(wrapped, color);
        return wrapped;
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
    public void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (myLocationOverlay != null) {
            myLocationOverlay.disableMyLocation();
            myLocationOverlay = null;
        }
        if (mapView != null) {
            mapView.onDetach();
            mapView = null;
        }
        markerOverlays.clear();
        binding = null;
    }
}
