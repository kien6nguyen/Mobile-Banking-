package com.kiennguyen.vinabank.activities;

import androidx.appcompat.app.AppCompatActivity;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.databinding.ActivityRegisterBinding;
import com.kiennguyen.vinabank.models.User;
import com.kiennguyen.vinabank.models.UserType;

import java.util.Date;

public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private String currentOtp; // Temporary OTP storage
    private boolean isStaffLed = false;
    private String generatedPassword = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        
        // Disable app verification for development (fixes reCAPTCHA error)
        auth.getFirebaseAuthSettings().setAppVerificationDisabledForTesting(true);

        setupUI();
        checkStaffLedMode();
    }

    private void checkStaffLedMode() {
        isStaffLed = getIntent().getBooleanExtra("isStaffLed", false);
        if (isStaffLed) {
            // Hide password fields - they will be auto-generated
            binding.etPassword.setText("AUTO_GENERATED");
            binding.etConfirmPassword.setText("AUTO_GENERATED");
            
            // Actually hiding from user view
            View tilPassword = (View) binding.etPassword.getParent().getParent();
            View tilConfirm = (View) binding.etConfirmPassword.getParent().getParent();
            tilPassword.setVisibility(View.GONE);
            tilConfirm.setVisibility(View.GONE);
            
            // Update title/hint for staff
            binding.btnRegister.setText("Tiếp tục (Tạo mật khẩu tự động)");
            
            // Generate a random 8-char password
            generatedPassword = generateRandomPassword(8);
            binding.etPassword.setText(generatedPassword);
            binding.etConfirmPassword.setText(generatedPassword);
        }
    }

    private String generateRandomPassword(int length) {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder();
        java.util.Random random = new java.util.Random();
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private void setupUI() {
        binding.btnBack.setOnClickListener(v -> finish());

        binding.btnRegister.setOnClickListener(v -> {
            if (validateForm()) {
                generateAndSendOtp();
            }
        });

        binding.tvLogin.setOnClickListener(v -> {
            finish();
        });

        // OTP Confirmation
        binding.btnConfirmOtp.setOnClickListener(v -> {
            String inputOtp = binding.etOtpRegister.getText().toString().trim();
            if (TextUtils.isEmpty(inputOtp)) {
                binding.etOtpRegister.setError("Vui lòng nhập OTP");
                return;
            }
            if (inputOtp.equals(currentOtp)) {
                // Correct OTP -> Proceed to Register logic
                registerUser();
            } else {
                binding.etOtpRegister.setError("Mã OTP không chính xác");
            }
        });

        // Cancel OTP
        binding.tvCancelRegister.setOnClickListener(v -> {
            binding.layoutOtpVerification.setVisibility(View.GONE);
            binding.scrollViewRegister.setVisibility(View.VISIBLE);
        });
    }

    private void generateAndSendOtp() {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Đang gửi mã OTP đến email của bạn...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        String email = binding.etEmail.getText().toString();
        
        // Generate random 6-digit OTP
        int randomPin = (int) (Math.random() * 900000) + 100000;
        currentOtp = String.valueOf(randomPin);

        // SEND REAL EMAIL VIA EmailService
        com.kiennguyen.vinabank.utils.EmailService emailService = new com.kiennguyen.vinabank.utils.EmailService();
        
        emailService.sendOtpEmail(email, currentOtp, new com.kiennguyen.vinabank.utils.EmailService.EmailCallback() {
            @Override
            public void onSuccess() {
                progressDialog.dismiss();
                Toast.makeText(RegisterActivity.this, 
                    "Mã OTP đã được gửi tới " + email, 
                    Toast.LENGTH_LONG).show();
                    
                // Switch UI to OTP verification overlay
                binding.scrollViewRegister.setVisibility(View.GONE);
                binding.layoutOtpVerification.setVisibility(View.VISIBLE);
                binding.tvOtpMessage.setText("Mã OTP đã được gửi đến " + email);
            }

            @Override
            public void onFailure(String error) {
                progressDialog.dismiss();
                Toast.makeText(RegisterActivity.this, 
                    "Lỗi gửi email: " + error + "\nOTP test: " + currentOtp, 
                    Toast.LENGTH_LONG).show();
                    
                // Still show OTP screen for testing even if email fails
                binding.scrollViewRegister.setVisibility(View.GONE);
                binding.layoutOtpVerification.setVisibility(View.VISIBLE);
                binding.tvOtpMessage.setText("Lỗi gửi email. OTP test: " + currentOtp);
            }
        });
    }

    private boolean validateForm() {
        String email = binding.etEmail.getText().toString();
        String password = binding.etPassword.getText().toString();
        String confirmPassword = binding.etConfirmPassword.getText().toString();
        String fullName = binding.etFullName.getText().toString();
        String phone = binding.etPhone.getText().toString();

        // fullName validation skipped - will be updated during eKYC

        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.setError("Email không hợp lệ");
            return false;
        }

        if (TextUtils.isEmpty(phone) || phone.length() < 10) {
            binding.etPhone.setError("Số điện thoại không hợp lệ");
            return false;
        }

        if (TextUtils.isEmpty(password) || password.length() < 6) {
            binding.etPassword.setError("Mật khẩu phải có ít nhất 6 ký tự");
            return false;
        }

        if (!password.equals(confirmPassword)) {
            binding.etConfirmPassword.setError("Mật khẩu xác nhận không khớp");
            return false;
        }

        return true;
    }

    private void registerUser() {
        String email = binding.etEmail.getText().toString();
        String password = binding.etPassword.getText().toString();
        String phone = binding.etPhone.getText().toString();

        // Chuyển hướng sang eKYC để hoàn tất định danh trước khi tạo tài khoản
        Intent intent = new Intent(this, EKycActivity.class);
        intent.putExtra("email", email);
        intent.putExtra("password", password);
        intent.putExtra("phone", phone);
        intent.putExtra("isStaffLed", isStaffLed);
        startActivity(intent);
    }
}