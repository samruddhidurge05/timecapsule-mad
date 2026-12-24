package com.timecapsule.app.presentation.splash;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import androidx.appcompat.app.AppCompatActivity;
import com.timecapsule.app.R;
import com.timecapsule.app.databinding.ActivitySplashBinding;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.presentation.auth.AuthActivity;
import com.timecapsule.app.presentation.main.MainActivity;
import com.timecapsule.app.presentation.onboarding.OnboardingActivity;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {
    private static final long SPLASH_DELAY_MS = 1100L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivitySplashBinding binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        Animation pulse = AnimationUtils.loadAnimation(this, R.anim.capsule_pulse);
        binding.ivSplashLogo.startAnimation(pulse);

        new Handler(Looper.getMainLooper()).postDelayed(this::routeNext, SPLASH_DELAY_MS);
    }

    private void routeNext() {
        ServiceLocator locator = ServiceLocator.getInstance();
        Intent next;
        if (!locator.getPrefsManager().isOnboardingDone()) {
            next = new Intent(this, OnboardingActivity.class);
        } else if (locator.getAuthRepository().getCurrentUser() == null) {
            next = new Intent(this, AuthActivity.class);
        } else {
            next = new Intent(this, MainActivity.class);
        }
        startActivity(next);
        finish();
    }
}
