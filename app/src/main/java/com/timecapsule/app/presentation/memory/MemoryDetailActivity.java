package com.timecapsule.app.presentation.memory;

import android.Manifest;
import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.bumptech.glide.Glide;
import com.timecapsule.app.R;
import com.timecapsule.app.databinding.ActivityMemoryDetailBinding;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.domain.model.Memory;
import com.timecapsule.app.domain.model.MemoryContent;
import com.timecapsule.app.domain.model.Result;
import com.timecapsule.app.location.LocationHelper;
import com.timecapsule.app.presentation.scanner.QrDisplayActivity;
import com.timecapsule.app.presentation.scanner.QrScannerActivity;
import com.timecapsule.app.utils.GeoUtils;
import com.timecapsule.app.utils.NotificationHelper;
import java.text.SimpleDateFormat;
import java.util.Locale;

public class MemoryDetailActivity extends AppCompatActivity {
    public static final String EXTRA_MEMORY_ID = "extra_memory_id";
    public static final String EXTRA_DISTANCE_METERS = "extra_distance_meters";

    private ActivityMemoryDetailBinding binding;
    private MemoryDetailViewModel viewModel;
    private LocationHelper locationHelper;
    private String memoryId;
    private double distanceMeters = -1;
    private Memory currentMemory;
    private MemoryContent currentContent;

    private final ActivityResultLauncher<String[]> locationPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), res -> attemptGpsUnlock());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMemoryDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        memoryId = getIntent().getStringExtra(EXTRA_MEMORY_ID);
        distanceMeters = getIntent().getDoubleExtra(EXTRA_DISTANCE_METERS, -1);
        if (memoryId == null || memoryId.isEmpty()) {
            finish();
            return;
        }

        viewModel = new ViewModelProvider(this).get(MemoryDetailViewModel.class);
        locationHelper = ServiceLocator.getInstance().getLocationHelper();

        binding.btnBackDetail.setOnClickListener(v -> finish());
        binding.btnUnlockGps.setOnClickListener(v -> requestLocationAndUnlock());
        binding.btnUnlockQr.setOnClickListener(v -> startActivity(new Intent(this, QrScannerActivity.class)));
        binding.btnSaveCapsule.setOnClickListener(v -> toggleSave());
        binding.btnReportCapsule.setOnClickListener(v -> showReportDialog());
        binding.btnShowQrSeal.setOnClickListener(v -> {
            Intent i = new Intent(this, QrDisplayActivity.class);
            i.putExtra(QrDisplayActivity.EXTRA_MEMORY_ID, memoryId);
            i.putExtra(QrDisplayActivity.EXTRA_MEMORY_TITLE, currentMemory != null ? currentMemory.getTitle() : "");
            startActivity(i);
        });
        binding.btnEditMemory.setOnClickListener(v -> showEditDialog());
        binding.btnDeleteMemory.setOnClickListener(v -> confirmDelete());

        loadMemory();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (memoryId != null) {
            loadMemory();
        }
    }

    private void loadMemory() {
        viewModel.loadMemory(memoryId).observe(this, res -> {
            binding.progressDetail.setVisibility(res.status == Result.Status.LOADING ? View.VISIBLE : View.GONE);
            if (res.status == Result.Status.SUCCESS && res.data != null) {
                bindMemory(res.data);
            } else if (res.status == Result.Status.ERROR) {
                Toast.makeText(this, res.message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void bindMemory(Memory memory) {
        this.currentMemory = memory;
        binding.tvDetailCategory.setText(memory.getCategory());
        binding.tvDetailTitle.setText(memory.getTitle());
        binding.tvDetailLocation.setText(memory.getLocationName());
        binding.tvDetailMeta.setText(GeoUtils.formatDistance(distanceMeters) + " • " + memory.getVisibility());

        binding.btnSaveCapsule.setText(memory.isSaved() ? R.string.btn_saved_capsule : R.string.btn_save_capsule);
        binding.btnSaveCapsule.setIconResource(memory.isSaved() ? R.drawable.ic_bookmark_filled : R.drawable.ic_bookmark);

        String uid = ServiceLocator.getInstance().getAuthRepository().getCurrentUserId();
        boolean isCreator = uid != null && uid.equals(memory.getCreatorId());

        if (memory.isUnlocked() || isCreator) {
            binding.cardLockedState.setVisibility(View.GONE);
            binding.layoutCreatorActions.setVisibility(isCreator ? View.VISIBLE : View.GONE);
            binding.btnShowQrSeal.setVisibility(isCreator && memory.isQrUnlock() ? View.VISIBLE : View.GONE);
            loadAuthorizedContent();
        } else {
            binding.layoutUnlockedState.setVisibility(View.GONE);
            binding.cardLockedState.setVisibility(View.VISIBLE);
            if (memory.isQrUnlock()) {
                binding.tvUnlockRequirement.setText("Scan the physical QR Seal placed at " + memory.getLocationName() + " to unlock this story.");
                binding.btnUnlockGps.setVisibility(View.GONE);
                binding.btnUnlockQr.setVisibility(View.VISIBLE);
            } else {
                binding.tvUnlockRequirement.setText("Arrive within " + memory.getUnlockRadius() + "m of " + memory.getLocationName() + " to unlock via GPS.");
                binding.btnUnlockGps.setVisibility(View.VISIBLE);
                binding.btnUnlockQr.setVisibility(View.GONE);
            }
        }
    }

    private void loadAuthorizedContent() {
        viewModel.loadContent(memoryId).observe(this, res -> {
            if (res.status == Result.Status.SUCCESS && res.data != null) {
                revealUnlockedContent(res.data);
            } else if (res.status == Result.Status.ERROR) {
                Toast.makeText(this, res.message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void revealUnlockedContent(MemoryContent content) {
        this.currentContent = content;
        binding.cardLockedState.setVisibility(View.GONE);
        if (binding.layoutUnlockedState.getVisibility() != View.VISIBLE) {
            binding.layoutUnlockedState.setVisibility(View.VISIBLE);
            binding.layoutUnlockedState.startAnimation(AnimationUtils.loadAnimation(this, R.anim.unlock_reveal));
        }
        binding.tvUnlockedMessage.setText(content.getMessage());

        String creator = (currentMemory != null && currentMemory.getCreatorDisplayName() != null)
                ? currentMemory.getCreatorDisplayName()
                : "Anonymous Explorer";
        String dateStr = "";
        if (currentMemory != null && currentMemory.getCreatedAt() != null) {
            dateStr = " • " + new SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                    .format(currentMemory.getCreatedAt().toDate());
        }
        binding.tvUnlockedCreatorDate.setText("Preserved by " + creator + dateStr);

        if (content.getImagePaths() != null && !content.getImagePaths().isEmpty()) {
            String path = content.getImagePaths().get(0);
            if (path != null && !path.isEmpty()) {
                binding.ivUnlockedPhoto.setVisibility(View.VISIBLE);
                ServiceLocator.getInstance().getMemoryRepository()
                        .getStorageReference(path)
                        .getDownloadUrl()
                        .addOnSuccessListener(uri -> Glide.with(this).load(uri).into(binding.ivUnlockedPhoto))
                        .addOnFailureListener(e -> binding.ivUnlockedPhoto.setVisibility(View.GONE));
            }
        }
    }

    private void requestLocationAndUnlock() {
        if (!locationHelper.hasLocationPermission()) {
            locationPermLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        } else {
            attemptGpsUnlock();
        }
    }

    private void attemptGpsUnlock() {
        binding.progressDetail.setVisibility(View.VISIBLE);
        binding.btnUnlockGps.setEnabled(false);
        locationHelper.fetchCurrentLocation(new LocationHelper.LocationCallback() {
            @Override
            public void onLocationResult(Location location) {
                viewModel.unlockByGps(memoryId, location.getLatitude(), location.getLongitude(), location.getAccuracy())
                        .observe(MemoryDetailActivity.this, res -> {
                            binding.progressDetail.setVisibility(res.status == Result.Status.LOADING ? View.VISIBLE : View.GONE);
                            binding.btnUnlockGps.setEnabled(res.status != Result.Status.LOADING);
                            if (res.status == Result.Status.SUCCESS && res.data != null) {
                                revealUnlockedContent(res.data);
                                NotificationHelper.showCapsuleNotification(
                                        MemoryDetailActivity.this,
                                        memoryId.hashCode(),
                                        "Capsule Unlocked",
                                        currentMemory != null ? currentMemory.getTitle() : "Memory revealed"
                                );
                            } else if (res.status == Result.Status.ERROR) {
                                Toast.makeText(MemoryDetailActivity.this, res.message, Toast.LENGTH_LONG).show();
                            }
                        });
            }

            @Override
            public void onLocationError(String errorMessage) {
                binding.progressDetail.setVisibility(View.GONE);
                binding.btnUnlockGps.setEnabled(true);
                Toast.makeText(MemoryDetailActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void toggleSave() {
        if (currentMemory == null) return;
        viewModel.toggleSave(memoryId, currentMemory.isSaved()).observe(this, res -> {
            if (res.status == Result.Status.SUCCESS && res.data != null) {
                currentMemory.setSaved(res.data);
                binding.btnSaveCapsule.setText(res.data ? R.string.btn_saved_capsule : R.string.btn_save_capsule);
                binding.btnSaveCapsule.setIconResource(res.data ? R.drawable.ic_bookmark_filled : R.drawable.ic_bookmark);
            }
        });
    }

    private void showReportDialog() {
        EditText input = new EditText(this);
        input.setHint("Reason for reporting…");
        new AlertDialog.Builder(this)
                .setTitle("Report Capsule")
                .setView(input)
                .setPositiveButton("Submit", (d, w) -> {
                    String reason = input.getText().toString().trim();
                    if (reason.length() < 3) {
                        Toast.makeText(this, "Please enter a brief reason.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    viewModel.reportMemory(memoryId, reason).observe(this, res -> {
                        if (res.status == Result.Status.SUCCESS) {
                            Toast.makeText(this, "Report submitted. Thank you.", Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showEditDialog() {
        if (currentMemory == null || currentContent == null) return;
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 8);

        EditText etTitle = new EditText(this);
        etTitle.setText(currentMemory.getTitle());
        layout.addView(etTitle);

        EditText etMsg = new EditText(this);
        etMsg.setText(currentContent.getMessage());
        layout.addView(etMsg);

        new AlertDialog.Builder(this)
                .setTitle("Edit Capsule")
                .setView(layout)
                .setPositiveButton("Save", (d, w) -> {
                    viewModel.updateMemory(memoryId, etTitle.getText().toString(), etMsg.getText().toString(), currentMemory.getVisibility())
                            .observe(this, res -> {
                                if (res.status == Result.Status.SUCCESS) {
                                    Toast.makeText(this, "Capsule updated.", Toast.LENGTH_SHORT).show();
                                    loadMemory();
                                } else if (res.status == Result.Status.ERROR) {
                                    Toast.makeText(this, res.message, Toast.LENGTH_SHORT).show();
                                }
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Capsule")
                .setMessage("Are you sure you want to permanently remove this memory?")
                .setPositiveButton("Delete", (d, w) -> viewModel.deleteMemory(memoryId).observe(this, res -> {
                    if (res.status == Result.Status.SUCCESS) {
                        Toast.makeText(this, "Capsule deleted.", Toast.LENGTH_SHORT).show();
                        finish();
                    } else if (res.status == Result.Status.ERROR) {
                        Toast.makeText(this, res.message, Toast.LENGTH_SHORT).show();
                    }
                }))
                .setNegativeButton("Cancel", null)
                .show();
    }
}
