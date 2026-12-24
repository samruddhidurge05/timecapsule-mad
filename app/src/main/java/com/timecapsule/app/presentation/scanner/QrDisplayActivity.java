package com.timecapsule.app.presentation.scanner;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.timecapsule.app.databinding.ActivityQrDisplayBinding;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.domain.model.Result;
import com.timecapsule.app.qr.QrGenerator;

public class QrDisplayActivity extends AppCompatActivity {
    public static final String EXTRA_MEMORY_ID = "extra_memory_id";
    public static final String EXTRA_MEMORY_TITLE = "extra_memory_title";

    private ActivityQrDisplayBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityQrDisplayBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        String memoryId = getIntent().getStringExtra(EXTRA_MEMORY_ID);
        String title = getIntent().getStringExtra(EXTRA_MEMORY_TITLE);
        binding.tvQrMemoryTitle.setText(title != null ? title : "");
        binding.btnCloseQrDisplay.setOnClickListener(v -> finish());

        if (memoryId == null || memoryId.isEmpty()) {
            finish();
            return;
        }

        ServiceLocator.getInstance().getMemoryRepository().generateQrPayload(memoryId).observe(this, res -> {
            binding.progressQrGen.setVisibility(res.status == Result.Status.LOADING ? View.VISIBLE : View.GONE);
            if (res.status == Result.Status.SUCCESS && res.data != null) {
                try {
                    Bitmap qr = QrGenerator.generateQrBitmap(res.data, 640);
                    binding.ivQrBitmap.setImageBitmap(qr);
                    binding.ivQrBitmap.setVisibility(View.VISIBLE);
                } catch (Exception e) {
                    Toast.makeText(this, "QR render failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            } else if (res.status == Result.Status.ERROR) {
                Toast.makeText(this, res.message, Toast.LENGTH_LONG).show();
            }
        });
    }
}
