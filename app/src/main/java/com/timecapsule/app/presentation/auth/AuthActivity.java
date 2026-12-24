package com.timecapsule.app.presentation.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.timecapsule.app.R;
import com.timecapsule.app.data.repository.AuthRepository;
import com.timecapsule.app.databinding.ActivityAuthBinding;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.domain.model.Result;
import com.timecapsule.app.presentation.main.MainActivity;
import com.timecapsule.app.utils.ValidationUtils;

public class AuthActivity extends AppCompatActivity {
    private ActivityAuthBinding binding;
    private AuthRepository authRepository;
    private boolean isRegisterMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        authRepository = ServiceLocator.getInstance().getAuthRepository();

        if (authRepository.getCurrentUser() != null) {
            navigateToMain();
            return;
        }

        binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnToggleAuthMode.setOnClickListener(v -> toggleMode());
        binding.btnAuthSubmit.setOnClickListener(v -> submitAuth());
        binding.btnForgotPassword.setOnClickListener(v -> handleForgotPassword());
    }

    private void toggleMode() {
        isRegisterMode = !isRegisterMode;
        binding.tvAuthError.setVisibility(View.GONE);
        if (isRegisterMode) {
            binding.tvAuthTitle.setText(R.string.auth_register_title);
            binding.tvAuthSubtitle.setText(R.string.auth_register_subtitle);
            binding.tilDisplayName.setVisibility(View.VISIBLE);
            binding.btnForgotPassword.setVisibility(View.GONE);
            binding.btnAuthSubmit.setText(R.string.btn_create_account);
            binding.btnToggleAuthMode.setText(R.string.btn_switch_to_login);
        } else {
            binding.tvAuthTitle.setText(R.string.auth_welcome_title);
            binding.tvAuthSubtitle.setText(R.string.auth_welcome_subtitle);
            binding.tilDisplayName.setVisibility(View.GONE);
            binding.btnForgotPassword.setVisibility(View.VISIBLE);
            binding.btnAuthSubmit.setText(R.string.btn_sign_in);
            binding.btnToggleAuthMode.setText(R.string.btn_switch_to_register);
        }
    }

    private void submitAuth() {
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
        String password = binding.etPassword.getText() != null ? binding.etPassword.getText().toString() : "";
        String displayName = binding.etDisplayName.getText() != null ? binding.etDisplayName.getText().toString().trim() : "";

        if (isRegisterMode && !ValidationUtils.isValidDisplayName(displayName)) {
            showError("Display name must be 2 to 40 characters.");
            return;
        }
        if (!ValidationUtils.isValidEmail(email)) {
            showError("Please enter a valid email address.");
            return;
        }
        if (!ValidationUtils.isValidPassword(password)) {
            showError("Password must be at least 6 characters.");
            return;
        }

        binding.tvAuthError.setVisibility(View.GONE);
        if (isRegisterMode) {
            boolean anonDefault = ServiceLocator.getInstance().getPrefsManager().isAnonymousDefault();
            authRepository.register(displayName, email, password, anonDefault).observe(this, res -> {
                handleAuthResult(res.status, res.message);
            });
        } else {
            authRepository.login(email, password).observe(this, res -> {
                handleAuthResult(res.status, res.message);
            });
        }
    }

    private void handleAuthResult(Result.Status status, String message) {
        binding.progressAuth.setVisibility(status == Result.Status.LOADING ? View.VISIBLE : View.GONE);
        binding.btnAuthSubmit.setEnabled(status != Result.Status.LOADING);
        if (status == Result.Status.SUCCESS) {
            navigateToMain();
        } else if (status == Result.Status.ERROR && message != null) {
            showError(message);
        }
    }

    private void handleForgotPassword() {
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
        if (!ValidationUtils.isValidEmail(email)) {
            showError("Enter your email address above first to receive a reset link.");
            return;
        }
        authRepository.sendPasswordReset(email).observe(this, res -> {
            if (res.status == Result.Status.SUCCESS) {
                Toast.makeText(this, R.string.msg_reset_sent, Toast.LENGTH_LONG).show();
            } else if (res.status == Result.Status.ERROR && res.message != null) {
                showError(res.message);
            }
        });
    }

    private void showError(String msg) {
        binding.tvAuthError.setText(msg);
        binding.tvAuthError.setVisibility(View.VISIBLE);
    }

    private void navigateToMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
