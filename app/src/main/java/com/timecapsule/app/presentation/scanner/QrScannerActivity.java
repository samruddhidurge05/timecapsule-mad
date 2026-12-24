package com.timecapsule.app.presentation.scanner;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;
import com.timecapsule.app.databinding.ActivityQrScannerBinding;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.domain.model.Result;
import com.timecapsule.app.presentation.memory.MemoryDetailActivity;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class QrScannerActivity extends AppCompatActivity {
    private ActivityQrScannerBinding binding;
    private ExecutorService cameraExecutor;
    private Camera camera;
    private boolean torchOn = false;
    private volatile boolean isProcessingQr = false;

    private final ActivityResultLauncher<String> cameraPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) startCamera();
                else {
                    Toast.makeText(this, "Camera permission is needed to scan QR seals.", Toast.LENGTH_LONG).show();
                    finish();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityQrScannerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        cameraExecutor = Executors.newSingleThreadExecutor();

        binding.btnCloseScanner.setOnClickListener(v -> finish());
        binding.btnToggleFlash.setOnClickListener(v -> {
            if (camera != null && camera.getCameraInfo().hasFlashUnit()) {
                torchOn = !torchOn;
                camera.getCameraControl().enableTorch(torchOn);
            } else {
                Toast.makeText(this, "Flashlight not available on this device.", Toast.LENGTH_SHORT).show();
            }
        });

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            cameraPermLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                ProcessCameraProvider provider = future.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(binding.previewViewQr.getSurfaceProvider());

                BarcodeScannerOptions options = new BarcodeScannerOptions.Builder()
                        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                        .build();
                BarcodeScanner scanner = BarcodeScanning.getClient(options);

                ImageAnalysis analysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                analysis.setAnalyzer(cameraExecutor, imageProxy -> processImage(scanner, imageProxy));

                provider.unbindAll();
                camera = provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis);
            } catch (Exception e) {
                Toast.makeText(this, "Camera error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    @SuppressLint("UnsafeOptInUsageError")
    private void processImage(BarcodeScanner scanner, @NonNull ImageProxy imageProxy) {
        if (isProcessingQr || imageProxy.getImage() == null) {
            imageProxy.close();
            return;
        }
        InputImage image = InputImage.fromMediaImage(imageProxy.getImage(), imageProxy.getImageInfo().getRotationDegrees());
        scanner.process(image)
                .addOnSuccessListener(barcodes -> {
                    for (Barcode barcode : barcodes) {
                        String raw = barcode.getRawValue();
                        if (raw != null && !raw.isEmpty() && !isProcessingQr) {
                            isProcessingQr = true;
                            runOnUiThread(() -> validateQrWithBackend(raw));
                            break;
                        }
                    }
                })
                .addOnCompleteListener(task -> imageProxy.close());
    }

    private void validateQrWithBackend(String payload) {
        binding.progressQrValidate.setVisibility(View.VISIBLE);
        binding.tvScannerStatus.setText("Verifying capsule seal…");
        ServiceLocator.getInstance().getMemoryRepository().unlockByQr(payload).observe(this, res -> {
            if (res.status == Result.Status.SUCCESS && res.data != null) {
                binding.progressQrValidate.setVisibility(View.GONE);
                Intent intent = new Intent(this, MemoryDetailActivity.class);
                intent.putExtra(MemoryDetailActivity.EXTRA_MEMORY_ID, res.data);
                startActivity(intent);
                finish();
            } else if (res.status == Result.Status.ERROR) {
                binding.progressQrValidate.setVisibility(View.GONE);
                binding.tvScannerStatus.setText(res.message);
                Toast.makeText(this, res.message, Toast.LENGTH_LONG).show();
                binding.previewViewQr.postDelayed(() -> isProcessingQr = false, 2000);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraExecutor != null) cameraExecutor.shutdown();
    }
}
