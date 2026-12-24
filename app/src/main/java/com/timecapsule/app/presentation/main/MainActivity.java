package com.timecapsule.app.presentation.main;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;
import com.timecapsule.app.R;
import com.timecapsule.app.databinding.ActivityMainBinding;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.presentation.auth.AuthActivity;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private NavController navController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (ServiceLocator.getInstance().getAuthRepository().getCurrentUser() == null) {
            startActivity(new Intent(this, AuthActivity.class));
            finish();
            return;
        }

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHostFragment);
        if (navHost != null) {
            navController = navHost.getNavController();
            NavigationUI.setupWithNavController(binding.bottomNav, navController);
        }

        binding.fabCreateMemory.setOnClickListener(v -> {
            if (navController != null) {
                navController.navigate(R.id.createMemoryFragment);
            }
        });
    }
}
