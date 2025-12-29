package com.kiennguyen.vinabank.activities;

import android.Manifest;
import android.app.ProgressDialog;
import android.graphics.Bitmap;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.kiennguyen.vinabank.utils.ImageUtils;
import com.kiennguyen.vinabank.utils.BiometricAuthHelper;
import android.content.SharedPreferences;
import androidx.appcompat.widget.SwitchCompat;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.kiennguyen.vinabank.models.AccountType;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.kiennguyen.vinabank.BuildConfig;
import com.kiennguyen.vinabank.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;

public class ProfileActivity extends AppCompatActivity {

    private CircleImageView ivProfilePicture;
    private TextView tvUserName;
    private TextView tvUserEmail;
    private ImageButton btnBack;
    private LinearLayout btnLogout;
    private LinearLayout btnMyQR;
    private LinearLayout btnSecurity, btnNotificationsSettings, btnTerms, btnPrivacy;
    private LinearLayout btnChangePassword;
    private View btnViewDetails;

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private static final String CLOUD_NAME = BuildConfig.CLOUDINARY_CLOUD_NAME;
    private static final String UPLOAD_PRESET = "app_avatar_upload";

    private ActivityResultLauncher<Intent> galleryLauncher;
    private ActivityResultLauncher<Intent> cameraLauncher;
    private ActivityResultLauncher<String> cameraPermissionLauncher;
    private Uri tempImageUri;

    private SharedPreferences preferences;
    private static final String PREFS_NAME = "VinaBank_Settings";
    private static final String KEY_BIOMETRIC = "biometric_enabled";
    private static final String KEY_PIN = "pin_enabled";
    private static final String KEY_PUSH_NOTIF = "push_notifications";
    private static final String KEY_EMAIL_NOTIF = "email_notifications";
    private BiometricAuthHelper biometricAuthHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        // Initialize Cloudinary
        try {
            Map<String, Object> config = new HashMap<>();
            config.put("cloud_name", CLOUD_NAME);
            config.put("secure", true);
            MediaManager.init(this, config);
        } catch (IllegalStateException e) {
            // Already initialized
        }

        preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        biometricAuthHelper = new BiometricAuthHelper(this);

        initViews();
        setupActivityResultLaunchers();
        setupListeners();
        loadUserData();
    }

    private void initViews() {
        ivProfilePicture = findViewById(R.id.ivProfilePicture);
        tvUserName = findViewById(R.id.tvUserName);
        tvUserEmail = findViewById(R.id.tvUserEmail);

        btnBack = findViewById(R.id.btnBack);
        btnViewDetails = findViewById(R.id.btnViewDetails);
        btnChangePassword = findViewById(R.id.btnChangePassword);
        btnLogout = findViewById(R.id.btnLogout);
        btnMyQR = findViewById(R.id.btnMyQR);
        btnSecurity = findViewById(R.id.btnSecurity);
        btnNotificationsSettings = findViewById(R.id.btnNotificationsSettings);
        btnTerms = findViewById(R.id.btnTerms);
        btnPrivacy = findViewById(R.id.btnPrivacy);
    }

    private void setupActivityResultLaunchers() {
        // Gallery launcher
        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Uri imageUri = result.getData().getData();
                        if (imageUri != null) {
                            uploadProfilePicture(imageUri);
                        }
                    }
                }
        );

        // Camera launcher
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && tempImageUri != null) {
                        uploadProfilePicture(tempImageUri);
                    }
                }
        );

        // Camera permission launcher
        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        openCamera();
                    } else {
                        Toast.makeText(this, "Cần quyền truy cập camera để chụp ảnh", Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> {
            finish();
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        });

        btnViewDetails.setOnClickListener(v -> {
            Intent intent = new Intent(this, UserDetailsActivity.class);
            startActivity(intent);
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        });

        btnChangePassword.setOnClickListener(v -> showChangePasswordDialog());

        btnLogout.setOnClickListener(v -> showLogoutDialog());

        btnMyQR.setOnClickListener(v -> showMyQRBottomSheet());

        // Profile picture click listener
        ivProfilePicture.setOnClickListener(v -> showProfilePictureOptions());

        // Security Settings
        btnSecurity.setOnClickListener(v -> showSecurityOptionsDialog());

        // Notifications Settings
        btnNotificationsSettings.setOnClickListener(v -> showNotificationOptionsDialog());

        // Terms and Privacy
        btnTerms.setOnClickListener(v -> showInfoDialog("Điều khoản sử dụng", 
                "1. Chấp nhận điều khoản\nBằng việc sử dụng ứng dụng này, bạn đồng ý với các điều khoản được nêu.\n\n2. Bảo mật tài khoản\nBạn có trách nhiệm bảo mật thông tin đăng nhập của mình."));
        
        btnPrivacy.setOnClickListener(v -> showInfoDialog("Chính sách bảo mật",
                "Chúng tôi cam kết bảo vệ quyền riêng tư của bạn. Dữ liệu được mã hóa và lưu trữ an toàn."));
    }

    private void showSecurityOptionsDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_security_settings, null);
        SwitchCompat switchBiometric = view.findViewById(R.id.switchBiometric);
        SwitchCompat switchPIN = view.findViewById(R.id.switchPIN);
        LinearLayout btnPinSetup = view.findViewById(R.id.btnPinSetup);

        switchBiometric.setChecked(preferences.getBoolean(KEY_BIOMETRIC, false));
        


        String userId = auth.getUid();
        final boolean[] pinStatus = {false}; // hasPin
        if (userId != null) {
            db.collection("users").document(userId).get().addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    String pin = documentSnapshot.getString("transactionPin");
                    pinStatus[0] = pin != null && !pin.isEmpty();
                    
                    if (pinStatus[0]) {
                        switchPIN.setAlpha(1.0f);
                        switchPIN.setChecked(preferences.getBoolean(KEY_PIN, false));
                    } else {
                        switchPIN.setAlpha(0.5f);
                        switchPIN.setChecked(false);
                        preferences.edit().putBoolean(KEY_PIN, false).apply();
                    }
                }
            });
        }

        switchBiometric.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                if (biometricAuthHelper.isBiometricAvailable()) {
                    String savedPassword = preferences.getString("saved_password_for_biometric", null);
                    if (savedPassword == null) {
                        Toast.makeText(this, "Vui lòng đăng nhập thủ công một lần để kích hoạt vân tay", Toast.LENGTH_LONG).show();
                        switchBiometric.setChecked(false);
                    } else {
                        preferences.edit().putBoolean(KEY_BIOMETRIC, true).apply();
                    }
                } else {
                    Toast.makeText(this, biometricAuthHelper.getBiometricStatusMessage(), Toast.LENGTH_SHORT).show();
                    switchBiometric.setChecked(false);
                }
            } else {
                preferences.edit().putBoolean(KEY_BIOMETRIC, false).apply();
            }
        });

        switchPIN.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked && !pinStatus[0]) {
                Toast.makeText(this, "Vui lòng thiết lập mã PIN trước khi bật xác thực giao dịch", Toast.LENGTH_SHORT).show();
                switchPIN.setChecked(false);
                return;
            }
            preferences.edit().putBoolean(KEY_PIN, isChecked).apply();
        });

        btnPinSetup.setOnClickListener(v -> {
            startActivity(new Intent(this, PinSetupActivity.class));
        });

        new AlertDialog.Builder(this)
                .setTitle("Cài đặt bảo mật")
                .setView(view)
                .setPositiveButton("Đóng", null)
                .show();
    }

    private void showNotificationOptionsDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_notification_settings, null);
        SwitchCompat switchPush = view.findViewById(R.id.switchPushNotifications);
        SwitchCompat switchEmail = view.findViewById(R.id.switchEmailNotifications);

        switchPush.setChecked(preferences.getBoolean(KEY_PUSH_NOTIF, true));
        switchEmail.setChecked(preferences.getBoolean(KEY_EMAIL_NOTIF, true));

        switchPush.setOnCheckedChangeListener((buttonView, isChecked) -> 
            preferences.edit().putBoolean(KEY_PUSH_NOTIF, isChecked).apply());
        
        switchEmail.setOnCheckedChangeListener((buttonView, isChecked) -> 
            preferences.edit().putBoolean(KEY_EMAIL_NOTIF, isChecked).apply());

        new AlertDialog.Builder(this)
                .setTitle("Cài đặt thông báo")
                .setView(view)
                .setPositiveButton("Đóng", null)
                .show();
    }

    private void showInfoDialog(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Đóng", null)
                .show();
    }

    private void loadUserData() {
        if (auth.getCurrentUser() != null) {
            String userId = auth.getCurrentUser().getUid();
            String email = auth.getCurrentUser().getEmail();

            tvUserEmail.setText(email);

            // Load user data from Firestore
            db.collection("users").document(userId).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String fullName = documentSnapshot.getString("fullName");
                            String profilePictureUrl = documentSnapshot.getString("profilePictureUrl");

                            if (fullName != null) {
                                tvUserName.setText(com.kiennguyen.vinabank.utils.StringUtils.formatToTitleCase(fullName));
                            }

                            // Load profile picture
                            if (profilePictureUrl != null && !profilePictureUrl.isEmpty()) {
                                Glide.with(this)
                                        .load(profilePictureUrl)
                                        .placeholder(R.drawable.ic_profile)
                                        .error(R.drawable.ic_profile)
                                        .into(ivProfilePicture);
                            }
                        }
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Lỗi tải thông tin: " + e.getMessage(), 
                                Toast.LENGTH_SHORT).show();
                    });
        }
    }

    private void showProfilePictureOptions() {
        String[] options = {"Chụp ảnh", "Chọn từ thư viện", "Xóa ảnh đại diện"};
        
        new AlertDialog.Builder(this)
                .setTitle("Ảnh đại diện")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0: // Camera
                            checkCameraPermissionAndOpen();
                            break;
                        case 1: // Gallery
                            openGallery();
                            break;
                        case 2: // Remove
                            removeProfilePicture();
                            break;
                    }
                })
                .show();
    }

    private void checkCameraPermissionAndOpen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) 
                == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void openCamera() {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.TITLE, "New Profile Picture");
        values.put(MediaStore.Images.Media.DESCRIPTION, "From Camera");
        tempImageUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);

        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        intent.putExtra(MediaStore.EXTRA_OUTPUT, tempImageUri);

        if (intent.resolveActivity(getPackageManager()) != null) {
            cameraLauncher.launch(intent);
        } else {
            Toast.makeText(this, "Không tìm thấy ứng dụng camera", Toast.LENGTH_SHORT).show();
        }
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        galleryLauncher.launch(intent);
    }

    private void uploadProfilePicture(Uri imageUri) {
        if (auth.getCurrentUser() == null) return;

        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Đang tải ảnh lên...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        String userId = auth.getCurrentUser().getUid();
        
        // Compress image
        byte[] imageData = ImageUtils.compressImage(this, imageUri, 800, 800, 80);
        
        if (imageData == null) {
            progressDialog.dismiss();
            Toast.makeText(this, "Lỗi xử lý ảnh", Toast.LENGTH_SHORT).show();
            return;
        }

        // Upload to Cloudinary
        MediaManager.get().upload(imageData)
                .unsigned(UPLOAD_PRESET)
                .option("folder", "profile_pictures")
                .option("public_id", userId)
                .callback(new UploadCallback() {
                    @Override
                    public void onStart(String requestId) {
                    }

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) {
                    }

                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        String downloadUrl = (String) resultData.get("secure_url");
                        
                        runOnUiThread(() -> {
                            // Update Firestore
                            Map<String, Object> updates = new HashMap<>();
                            updates.put("profilePictureUrl", downloadUrl);
                            
                            db.collection("users").document(userId)
                                    .update(updates)
                                    .addOnSuccessListener(aVoid -> {
                                        progressDialog.dismiss();
                                        
                                        // Load new image
                                        Glide.with(ProfileActivity.this)
                                                .load(downloadUrl)
                                                .placeholder(R.drawable.ic_profile)
                                                .into(ivProfilePicture);
                                        
                                        Toast.makeText(ProfileActivity.this, "Cập nhật ảnh đại diện thành công", 
                                                Toast.LENGTH_SHORT).show();
                                    })
                                    .addOnFailureListener(e -> {
                                        progressDialog.dismiss();
                                        Toast.makeText(ProfileActivity.this, "Lỗi cập nhật thông tin: " + e.getMessage(), 
                                                Toast.LENGTH_SHORT).show();
                                    });
                        });
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo errorInfo) {
                        runOnUiThread(() -> {
                            progressDialog.dismiss();
                            Toast.makeText(ProfileActivity.this, "Lỗi tải ảnh lên: " + errorInfo.getDescription(), 
                                    Toast.LENGTH_SHORT).show();
                        });
                    }

                    @Override
                    public void onReschedule(String requestId, ErrorInfo errorInfo) {
                    }
                })
                .dispatch();
    }

    private void removeProfilePicture() {
        if (auth.getCurrentUser() == null) return;

        new AlertDialog.Builder(this)
                .setTitle("Xóa ảnh đại diện")
                .setMessage("Bạn có chắc chắn muốn xóa ảnh đại diện?")
                .setPositiveButton("Xóa", (dialog, which) -> {
                    ProgressDialog progressDialog = new ProgressDialog(this);
                    progressDialog.setMessage("Đang xóa...");
                    progressDialog.show();

                    String userId = auth.getCurrentUser().getUid();
                    
                    // Remove from Firestore
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("profilePictureUrl", "");
                    
                    db.collection("users").document(userId)
                            .update(updates)
                            .addOnSuccessListener(aVoid -> {
                                progressDialog.dismiss();
                                ivProfilePicture.setImageResource(R.drawable.ic_profile);
                                Toast.makeText(this, "Đã xóa ảnh đại diện", 
                                        Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e -> {
                                progressDialog.dismiss();
                                Toast.makeText(this, "Lỗi: " + e.getMessage(), 
                                        Toast.LENGTH_SHORT).show();
                            });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Đăng xuất")
                .setMessage("Bạn có chắc chắn muốn đăng xuất?")
                .setPositiveButton("Đăng xuất", (dialog, which) -> {
                    auth.signOut();
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    overridePendingTransition(R.anim.fade_in_scale, R.anim.slide_out_right);
                    finish();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showChangePasswordDialog() {
        // Inflate custom dialog layout
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_change_password, null);
        
        TextInputLayout tilCurrentPassword = dialogView.findViewById(R.id.tilCurrentPassword);
        TextInputLayout tilNewPassword = dialogView.findViewById(R.id.tilNewPassword);
        TextInputLayout tilConfirmPassword = dialogView.findViewById(R.id.tilConfirmPassword);
        
        TextInputEditText etCurrentPassword = dialogView.findViewById(R.id.etCurrentPassword);
        TextInputEditText etNewPassword = dialogView.findViewById(R.id.etNewPassword);
        TextInputEditText etConfirmPassword = dialogView.findViewById(R.id.etConfirmPassword);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setPositiveButton("Đổi mật khẩu", null)
                .setNegativeButton("Hủy", null)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                // Clear previous errors
                tilCurrentPassword.setError(null);
                tilNewPassword.setError(null);
                tilConfirmPassword.setError(null);

                String currentPassword = etCurrentPassword.getText().toString().trim();
                String newPassword = etNewPassword.getText().toString().trim();
                String confirmPassword = etConfirmPassword.getText().toString().trim();

                // Validation
                if (TextUtils.isEmpty(currentPassword)) {
                    tilCurrentPassword.setError("Vui lòng nhập mật khẩu hiện tại");
                    etCurrentPassword.requestFocus();
                    return;
                }

                if (TextUtils.isEmpty(newPassword)) {
                    tilNewPassword.setError("Vui lòng nhập mật khẩu mới");
                    etNewPassword.requestFocus();
                    return;
                }

                if (newPassword.length() < 8) {
                    tilNewPassword.setError("Mật khẩu phải có ít nhất 8 ký tự");
                    etNewPassword.requestFocus();
                    return;
                }

                if (!isPasswordValid(newPassword)) {
                    tilNewPassword.setError("Mật khẩu phải bao gồm chữ hoa, chữ thường và số");
                    etNewPassword.requestFocus();
                    return;
                }

                if (TextUtils.isEmpty(confirmPassword)) {
                    tilConfirmPassword.setError("Vui lòng xác nhận mật khẩu mới");
                    etConfirmPassword.requestFocus();
                    return;
                }

                if (!newPassword.equals(confirmPassword)) {
                    tilConfirmPassword.setError("Mật khẩu xác nhận không khớp");
                    etConfirmPassword.requestFocus();
                    return;
                }

                if (currentPassword.equals(newPassword)) {
                    tilNewPassword.setError("Mật khẩu mới phải khác mật khẩu hiện tại");
                    etNewPassword.requestFocus();
                    return;
                }

                // All validations passed, proceed with password change
                changePassword(currentPassword, newPassword, dialog);
            });
        });

        dialog.show();
    }

    private boolean isPasswordValid(String password) {
        // Check if password contains at least one uppercase, one lowercase, and one digit
        boolean hasUppercase = !password.equals(password.toLowerCase());
        boolean hasLowercase = !password.equals(password.toUpperCase());
        boolean hasDigit = password.matches(".*\\d.*");
        
        return hasUppercase && hasLowercase && hasDigit;
    }

    private void changePassword(String currentPassword, String newPassword, AlertDialog dialog) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || user.getEmail() == null) {
            Toast.makeText(this, "Lỗi: Không tìm thấy thông tin người dùng", Toast.LENGTH_SHORT).show();
            return;
        }

        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Đang đổi mật khẩu...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        // Re-authenticate user with current password
        AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), currentPassword);
        
        user.reauthenticate(credential)
                .addOnSuccessListener(aVoid -> {
                    // Re-authentication successful, now update password
                    user.updatePassword(newPassword)
                            .addOnSuccessListener(aVoid1 -> {
                                progressDialog.dismiss();
                                dialog.dismiss();
                                
                                new AlertDialog.Builder(this)
                                        .setTitle("Thành công")
                                        .setMessage("Mật khẩu đã được thay đổi thành công!")
                                        .setPositiveButton("OK", null)
                                        .show();
                            })
                            .addOnFailureListener(e -> {
                                progressDialog.dismiss();
                                Toast.makeText(this, "Lỗi đổi mật khẩu: " + e.getMessage(), 
                                        Toast.LENGTH_LONG).show();
                            });
                })
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    
                    // Re-authentication failed - current password is incorrect
                    new AlertDialog.Builder(this)
                            .setTitle("Lỗi")
                            .setMessage("Mật khẩu hiện tại không đúng. Vui lòng thử lại.")
                            .setPositiveButton("OK", null)
                            .show();
                });
    }

    private void showMyQRBottomSheet() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme);
        View view = LayoutInflater.from(this).inflate(R.layout.layout_qr_bottom_sheet, null);
        
        ImageView ivQrCode = view.findViewById(R.id.ivQrCode);
        TextView tvQrAccountInfo = view.findViewById(R.id.tvQrAccountInfo);
        
        // Load default account to generate QR
        String userId = FirebaseAuth.getInstance().getUid();
        if (userId != null) {
            FirebaseFirestore.getInstance().collection("accounts")
                .whereEqualTo("userId", userId)
                .whereEqualTo("accountType", AccountType.CHECKING.name())
                .limit(1)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        String accNum = queryDocumentSnapshots.getDocuments().get(0).getString("accountNumber");
                        tvQrAccountInfo.setText("Số tài khoản: " + accNum);
                        
                        // Generate QR content
                        Bitmap qrBitmap = ImageUtils.generateQRCode(accNum, 512);
                        if (qrBitmap != null) {
                            ivQrCode.setImageBitmap(qrBitmap);
                        }
                    } else {
                        Toast.makeText(this, "Không tìm thấy tài khoản thanh toán", Toast.LENGTH_SHORT).show();
                    }
                });
        }

        view.findViewById(R.id.btnSaveQr).setOnClickListener(v -> {
            Toast.makeText(this, "Đã lưu mã QR vào thư viện", Toast.LENGTH_SHORT).show();
            bottomSheetDialog.dismiss();
        });

        bottomSheetDialog.setContentView(view);
        bottomSheetDialog.show();
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
    }
}
