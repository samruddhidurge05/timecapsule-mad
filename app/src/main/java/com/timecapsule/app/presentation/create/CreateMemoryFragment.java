package com.timecapsule.app.presentation.create;

import android.Manifest;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.timecapsule.app.R;
import com.timecapsule.app.databinding.FragmentCreateMemoryBinding;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.domain.model.Memory;
import com.timecapsule.app.domain.model.MemoryCategory;
import com.timecapsule.app.domain.model.MemoryDraft;
import com.timecapsule.app.domain.model.Result;
import com.timecapsule.app.location.LocationHelper;
import com.timecapsule.app.utils.NetworkUtils;
import com.timecapsule.app.utils.ValidationUtils;
import java.io.File;
import java.util.Locale;

public class CreateMemoryFragment extends Fragment {
    private FragmentCreateMemoryBinding binding;
    private CreateMemoryViewModel viewModel;
    private LocationHelper locationHelper;

    private Uri selectedImageUri;
    private Uri pendingCameraUri;
    private double capturedLat = 0.0;
    private double capturedLon = 0.0;
    private String creatorDisplayName = "Explorer";

    private final ActivityResultLauncher<PickVisualMediaRequest> pickMedia =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    selectedImageUri = uri;
                    binding.ivSelectedPhoto.setImageURI(uri);
                    binding.ivSelectedPhoto.setVisibility(View.VISIBLE);
                }
            });

    private final ActivityResultLauncher<Uri> takePicture =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && pendingCameraUri != null) {
                    selectedImageUri = pendingCameraUri;
                    binding.ivSelectedPhoto.setImageURI(pendingCameraUri);
                    binding.ivSelectedPhoto.setVisibility(View.VISIBLE);
                }
            });

    private final ActivityResultLauncher<String> cameraPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) launchCamera();
                else Toast.makeText(requireContext(), "Camera permission is required to capture a photograph.", Toast.LENGTH_SHORT).show();
            });

    private final ActivityResultLauncher<String[]> locationPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), res -> fetchCurrentGps());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCreateMemoryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(CreateMemoryViewModel.class);
        locationHelper = ServiceLocator.getInstance().getLocationHelper();

        loadCreatorName();
        setupCategorySpinner();
        setupListeners();
    }

    private void loadCreatorName() {
        ServiceLocator.getInstance().getAuthRepository().fetchCurrentUserProfile().observe(getViewLifecycleOwner(), res -> {
            if (res.status == Result.Status.SUCCESS && res.data != null) {
                creatorDisplayName = res.data.isAnonymousDisplay()
                        ? "Anonymous Explorer"
                        : res.data.getDisplayName();
            }
        });
    }

    private void setupCategorySpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                MemoryCategory.displayNames()
        );
        binding.spinnerCategory.setAdapter(adapter);
    }

    private void setupListeners() {
        binding.btnGalleryPhoto.setOnClickListener(v -> pickMedia.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()
        ));

        binding.btnCameraPhoto.setOnClickListener(v -> cameraPermLauncher.launch(Manifest.permission.CAMERA));

        binding.btnUseCurrentGps.setOnClickListener(v -> {
            if (!locationHelper.hasLocationPermission()) {
                locationPermLauncher.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                });
            } else {
                fetchCurrentGps();
            }
        });

        binding.sliderRadius.addOnChangeListener((slider, value, fromUser) ->
                binding.tvRadiusLabel.setText(String.format(Locale.getDefault(), "Unlock Radius: %d m", (int) value)));

        binding.rgUnlockMethod.setOnCheckedChangeListener((group, checkedId) -> {
            boolean isGps = checkedId == R.id.rbUnlockGps;
            binding.tvRadiusLabel.setVisibility(isGps ? View.VISIBLE : View.GONE);
            binding.sliderRadius.setVisibility(isGps ? View.VISIBLE : View.GONE);
        });

        binding.btnSaveDraft.setOnClickListener(v -> saveLocalDraft());
        binding.btnPublishMemory.setOnClickListener(v -> publishMemory());
    }

    private void launchCamera() {
        try {
            File cacheDir = new File(requireContext().getCacheDir(), "camera");
            if (!cacheDir.exists()) cacheDir.mkdirs();
            File photoFile = File.createTempFile("capsule_", ".jpg", cacheDir);
            pendingCameraUri = FileProvider.getUriForFile(
                    requireContext(),
                    requireContext().getPackageName() + ".fileprovider",
                    photoFile
            );
            takePicture.launch(pendingCameraUri);
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Unable to open camera: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void fetchCurrentGps() {
        binding.tvSelectedCoords.setText("Capturing GPS coordinates…");
        locationHelper.fetchCurrentLocation(new LocationHelper.LocationCallback() {
            @Override
            public void onLocationResult(Location location) {
                if (!isAdded()) return;
                capturedLat = location.getLatitude();
                capturedLon = location.getLongitude();
                binding.tvSelectedCoords.setText(String.format(Locale.getDefault(),
                        "Coordinates: %.5f, %.5f (±%dm)", capturedLat, capturedLon, Math.round(location.getAccuracy())));
            }

            @Override
            public void onLocationError(String errorMessage) {
                if (!isAdded()) return;
                binding.tvSelectedCoords.setText("GPS error: " + errorMessage);
            }
        });
    }

    private void saveLocalDraft() {
        MemoryDraft draft = buildDraftFromForm();
        draft.setUploadStatus(MemoryDraft.STATUS_DRAFT);
        viewModel.saveDraft(draft, () -> {
            if (isAdded()) {
                requireActivity().runOnUiThread(() ->
                        Toast.makeText(requireContext(), "Draft saved locally in SQLite.", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private MemoryDraft buildDraftFromForm() {
        MemoryDraft draft = new MemoryDraft();
        draft.setTitle(textOf(binding.etMemoryTitle));
        draft.setMessage(textOf(binding.etMemoryMessage));
        draft.setCategory((String) binding.spinnerCategory.getSelectedItem());
        draft.setLocationName(textOf(binding.etPlaceName));
        draft.setLatitude(capturedLat);
        draft.setLongitude(capturedLon);
        draft.setVisibility(binding.rbPublic.isChecked() ? Memory.VISIBILITY_PUBLIC : Memory.VISIBILITY_PRIVATE);
        draft.setUnlockType(binding.rbUnlockGps.isChecked() ? Memory.UNLOCK_GPS : Memory.UNLOCK_QR);
        draft.setUnlockRadius((int) binding.sliderRadius.getValue());
        draft.setLocalImageUri(selectedImageUri != null ? selectedImageUri.toString() : "");
        return draft;
    }

    private void publishMemory() {
        String title = textOf(binding.etMemoryTitle);
        String message = textOf(binding.etMemoryMessage);
        String placeName = textOf(binding.etPlaceName);
        String category = (String) binding.spinnerCategory.getSelectedItem();
        String visibility = binding.rbPublic.isChecked() ? Memory.VISIBILITY_PUBLIC : Memory.VISIBILITY_PRIVATE;
        String unlockType = binding.rbUnlockGps.isChecked() ? Memory.UNLOCK_GPS : Memory.UNLOCK_QR;
        int radius = (int) binding.sliderRadius.getValue();

        String validationError = ValidationUtils.validateMemoryInput(
                title, message, placeName, capturedLat, capturedLon, radius);
        if (validationError != null) {
            Toast.makeText(requireContext(), validationError, Toast.LENGTH_LONG).show();
            return;
        }

        if (!NetworkUtils.isOnline(requireContext())) {
            MemoryDraft offlineDraft = buildDraftFromForm();
            offlineDraft.setUploadStatus(MemoryDraft.STATUS_PENDING);
            offlineDraft.setErrorMessage("Offline when submitted");
            viewModel.saveDraft(offlineDraft, () -> {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() ->
                            Toast.makeText(requireContext(), "You are offline. Saved to Pending Drafts in Archive.", Toast.LENGTH_LONG).show());
                }
            });
            return;
        }

        setLoading(true);
        viewModel.publishMemory(
                title, message, category, placeName, capturedLat, capturedLon,
                visibility, unlockType, radius, creatorDisplayName, selectedImageUri
        ).observe(getViewLifecycleOwner(), res -> {
            if (res.status == Result.Status.LOADING) {
                setLoading(true);
            } else if (res.status == Result.Status.SUCCESS) {
                setLoading(false);
                clearForm();
                Toast.makeText(requireContext(), "Capsule sealed & published!", Toast.LENGTH_LONG).show();
            } else if (res.status == Result.Status.ERROR) {
                setLoading(false);
                Toast.makeText(requireContext(), res.message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.progressCreate.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnPublishMemory.setEnabled(!loading);
        binding.btnSaveDraft.setEnabled(!loading);
    }

    private void clearForm() {
        binding.etMemoryTitle.setText("");
        binding.etMemoryMessage.setText("");
        binding.etPlaceName.setText("");
        binding.ivSelectedPhoto.setVisibility(View.GONE);
        selectedImageUri = null;
        capturedLat = 0.0;
        capturedLon = 0.0;
        binding.tvSelectedCoords.setText("Coordinates: Not captured");
    }

    private String textOf(com.google.android.material.textfield.TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
