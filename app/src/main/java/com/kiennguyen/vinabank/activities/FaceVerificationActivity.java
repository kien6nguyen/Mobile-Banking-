package com.kiennguyen.vinabank.activities;

import android.Manifest;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.BuildConfig;
import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.models.BiometricData;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class FaceVerificationActivity extends AppCompatActivity {

    private static final String TAG = "FaceVerification";
    private static final int CAMERA_PERMISSION_CODE = 100;
    private static final int CAMERA_REQUEST_CODE = 101;
    
    // Cloudinary configuration (same as ProfileActivity)
    private static final String CLOUD_NAME = BuildConfig.CLOUDINARY_CLOUD_NAME;
    private static final String EKYC_UPLOAD_PRESET = "vn_bank_ekyc"; // Use secure preset for face data

    private ImageView ivFacePreview;
    private Button btnCaptureFace;
    private Button btnVerify;
    private TextView tvInstructions;
    private ProgressBar progressBar;

    private Bitmap capturedFaceBitmap;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_face_verification);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        
        // Initialize Cloudinary (same as ProfileActivity)
        try {
            Map<String, Object> config = new HashMap<>();
            config.put("cloud_name", CLOUD_NAME);
            config.put("secure", true);
            MediaManager.init(this, config);
        } catch (IllegalStateException e) {
            // Already initialized
            Log.d(TAG, "Cloudinary already initialized");
        }

        // Initialize views
        initViews();
        setupListeners();
    }

    private void initViews() {
        ivFacePreview = findViewById(R.id.ivFacePreview);
        btnCaptureFace = findViewById(R.id.btnCaptureFace);
        btnVerify = findViewById(R.id.btnVerify);
        tvInstructions = findViewById(R.id.tvInstructions);
        progressBar = findViewById(R.id.progressBar);

        btnVerify.setEnabled(false);
    }

    private void setupListeners() {
        btnCaptureFace.setOnClickListener(v -> checkCameraPermission());
        
        btnVerify.setOnClickListener(v -> uploadAndVerifyFace());
    }

    private void checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA},
                    CAMERA_PERMISSION_CODE);
        } else {
            openCamera();
        }
    }

    private void openCamera() {
        Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (cameraIntent.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(cameraIntent, CAMERA_REQUEST_CODE);
        } else {
            Toast.makeText(this, "Không thể mở camera", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(this, "Cần cấp quyền camera để sử dụng tính năng này",
                        Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == CAMERA_REQUEST_CODE && resultCode == RESULT_OK) {
            if (data != null && data.getExtras() != null) {
                capturedFaceBitmap = (Bitmap) data.getExtras().get("data");
                ivFacePreview.setImageBitmap(capturedFaceBitmap);
                btnVerify.setEnabled(true);
                tvInstructions.setText("Ảnh đã chụp. Nhấn 'Xác thực' để tiếp tục.");
            }
        }
    }

    private void uploadAndVerifyFace() {
        if (capturedFaceBitmap == null) {
            Toast.makeText(this, "Vui lòng chụp ảnh khuôn mặt", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (mAuth.getCurrentUser() == null) {
            Toast.makeText(this, "Lỗi: Chưa đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show progress dialog
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Đang tải ảnh lên... 0%");
        progressDialog.setCancelable(false);
        progressDialog.show();

        btnVerify.setEnabled(false);

        // Convert bitmap to byte array with compression
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        capturedFaceBitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos);
        byte[] imageData = baos.toByteArray();
        
        Log.d(TAG, "Image size: " + imageData.length + " bytes");

        // Get user ID for file naming
        String userId = mAuth.getCurrentUser().getUid();
        String timestamp = String.valueOf(System.currentTimeMillis());
        String publicId = "face_" + userId + "_" + timestamp;

        // Upload to Cloudinary
        MediaManager.get().upload(imageData)
                .unsigned(EKYC_UPLOAD_PRESET)
                .option("folder", "face_verification")
                .option("public_id", publicId)
                .option("resource_type", "image")
                .callback(new UploadCallback() {
                    @Override
                    public void onStart(String requestId) {
                        Log.d(TAG, "Upload started with request ID: " + requestId);
                    }

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) {
                        int percentage = (int) ((bytes * 100) / totalBytes);
                        runOnUiThread(() -> {
                            progressDialog.setMessage("Đang tải ảnh lên... " + percentage + "%");
                        });
                        Log.d(TAG, "Upload progress: " + percentage + "%");
                    }

                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        String downloadUrl = (String) resultData.get("secure_url");
                        Log.d(TAG, "Upload successful. URL: " + downloadUrl);
                        
                        runOnUiThread(() -> {
                            progressDialog.setMessage("Đang lưu dữ liệu...");
                            saveBiometricData(downloadUrl);
                            progressDialog.dismiss();
                        });
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo errorInfo) {
                        Log.e(TAG, "Upload error: " + errorInfo.getDescription());
                        runOnUiThread(() -> {
                            progressDialog.dismiss();
                            btnVerify.setEnabled(true);
                            
                            String errorMessage = getReadableErrorMessage(errorInfo);
                            Toast.makeText(FaceVerificationActivity.this,
                                    "Lỗi tải ảnh lên: " + errorMessage,
                                    Toast.LENGTH_LONG).show();
                        });
                    }

                    @Override
                    public void onReschedule(String requestId, ErrorInfo errorInfo) {
                        Log.d(TAG, "Upload rescheduled: " + requestId);
                    }
                })
                .dispatch();
    }
    
    /**
     * Convert technical error messages to user-friendly Vietnamese
     */
    private String getReadableErrorMessage(ErrorInfo errorInfo) {
        String description = errorInfo.getDescription();
        
        if (description.toLowerCase().contains("invalid upload preset")) {
            return "Cấu hình upload không hợp lệ. Vui lòng liên hệ hỗ trợ.";
        } else if (description.toLowerCase().contains("unauthorized")) {
            return "Không có quyền truy cập. Vui lòng đăng nhập lại.";
        } else if (description.toLowerCase().contains("network")) {
            return "Lỗi mạng. Vui lòng kiểm tra kết nối internet.";
        } else if (description.toLowerCase().contains("timeout")) {
            return "Hết thời gian chờ. Vui lòng thử lại.";
        } else if (description.toLowerCase().contains("file too large")) {
            return "Ảnh quá lớn. Vui lòng chụp lại.";
        } else {
            return description;
        }
    }

    private void saveBiometricData(String imageUrl) {
        String userId = mAuth.getCurrentUser().getUid();
        String biometricId = UUID.randomUUID().toString();

        BiometricData biometricData = new BiometricData(
                biometricId,
                userId,
                imageUrl,
                generateFaceHash(imageUrl), // In real app, use ML Kit face detection
                true,
                new Date(),
                new Date(),
                1
        );

        db.collection("biometric_data")
                .document(biometricId)
                .set(biometricData)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(FaceVerificationActivity.this,
                            "Xác thực khuôn mặt thành công!",
                            Toast.LENGTH_SHORT).show();
                    
                    // Also update user document with face verification status
                    updateUserFaceVerificationStatus(imageUrl);
                    
                    // Return success result
                    Intent resultIntent = new Intent();
                    resultIntent.putExtra("biometric_id", biometricId);
                    resultIntent.putExtra("verified", true);
                    resultIntent.putExtra("face_image_url", imageUrl);
                    setResult(RESULT_OK, resultIntent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Save biometric data failed", e);
                    btnVerify.setEnabled(true);
                    Toast.makeText(FaceVerificationActivity.this,
                            "Lưu dữ liệu thất bại: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }
    
    /**
     * Update user document with face verification status
     */
    private void updateUserFaceVerificationStatus(String faceImageUrl) {
        String userId = mAuth.getCurrentUser().getUid();
        
        Map<String, Object> updates = new HashMap<>();
        updates.put("faceVerified", true);
        updates.put("faceImageUrl", faceImageUrl);
        updates.put("faceVerifiedAt", new Date());
        
        db.collection("users").document(userId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "User face verification status updated");
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Failed to update user document", e);
                    // Don't show error to user as biometric data is already saved
                });
    }

    private String generateFaceHash(String imageUrl) {
        // In a real implementation, use Firebase ML Kit to:
        // 1. Detect face in the image
        // 2. Extract face features
        // 3. Generate a hash/signature
        // For now, return a simple hash
        return String.valueOf(imageUrl.hashCode());
    }
}
