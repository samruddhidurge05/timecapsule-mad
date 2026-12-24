package com.timecapsule.app.presentation.profile;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.timecapsule.app.databinding.FragmentProfileBinding;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.domain.model.Result;
import com.timecapsule.app.presentation.auth.AuthActivity;
import com.timecapsule.app.utils.NetworkUtils;

public class ProfileFragment extends Fragment {
    private FragmentProfileBinding binding;
    private ProfileViewModel viewModel;
    private boolean suppressSwitchCallback = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);

        loadProfile();
        loadCounts();
        updateStatuses();

        binding.switchAnonymousDisplay.setOnCheckedChangeListener((btn, isChecked) -> {
            if (suppressSwitchCallback) return;
            ServiceLocator.getInstance().getPrefsManager().setAnonymousDefault(isChecked);
            viewModel.updateAnonymousDisplay(isChecked).observe(getViewLifecycleOwner(), res -> {
                if (res.status == Result.Status.ERROR) {
                    Toast.makeText(requireContext(), res.message, Toast.LENGTH_SHORT).show();
                }
            });
        });

        binding.btnLogout.setOnClickListener(v -> {
            viewModel.logout();
            Intent intent = new Intent(requireContext(), AuthActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
    }

    private void loadProfile() {
        viewModel.fetchProfile().observe(getViewLifecycleOwner(), res -> {
            if (res.status == Result.Status.SUCCESS && res.data != null) {
                binding.tvProfileName.setText(res.data.getDisplayName());
                binding.tvProfileEmail.setText(res.data.getEmail());
                suppressSwitchCallback = true;
                binding.switchAnonymousDisplay.setChecked(res.data.isAnonymousDisplay());
                suppressSwitchCallback = false;
            }
        });
    }

    private void loadCounts() {
        viewModel.fetchCreated().observe(getViewLifecycleOwner(), res -> {
            if (res.status == Result.Status.SUCCESS && res.data != null) {
                binding.tvProfileCreatedCount.setText(res.data.size() + " Created");
            }
        });
        viewModel.fetchUnlocked().observe(getViewLifecycleOwner(), res -> {
            if (res.status == Result.Status.SUCCESS && res.data != null) {
                binding.tvProfileUnlockedCount.setText(res.data.size() + " Unlocked");
            }
        });
    }

    private void updateStatuses() {
        boolean hasLoc = ServiceLocator.getInstance().getLocationHelper().hasLocationPermission();
        boolean hasCam = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
        binding.tvPermissionStatus.setText("Location: " + (hasLoc ? "Granted" : "Denied")
                + "  •  Camera: " + (hasCam ? "Granted" : "Denied"));
        binding.tvNetworkStatus.setText("Connection: " + (NetworkUtils.isOnline(requireContext()) ? "Online" : "Offline"));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
