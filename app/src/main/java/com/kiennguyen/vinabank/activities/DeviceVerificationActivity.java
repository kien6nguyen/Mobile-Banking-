package com.kiennguyen.vinabank.activities;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.models.UserType;

public class DeviceVerificationActivity extends AppCompatActivity {

    private EditText etOTP;
    private Button btnVerify;
    private TextView tvResendOTP;
    private String userTypeStr;
    private String email;
    private String currentOtp; // Store the generated OTP

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_device_verification);

        // Get data from Intent
        userTypeStr = getIntent().getStringExtra("user_type");
        email = getIntent().getStringExtra("email");

        etOTP = findViewById(R.id.etOTP);
        btnVerify = findViewById(R.id.btnVerify);
        tvResendOTP = findViewById(R.id.tvResendOTP);

        sendOtpToEmail(); // Send immediately on open

        btnVerify.setOnClickListener(v -> verifyOTP());
        tvResendOTP.setOnClickListener(v -> sendOtpToEmail());
    }

    private void sendOtpToEmail() {
        // Generate random 6-digit OTP
        int randomPin = (int) (Math.random() * 900000) + 100000;
        currentOtp = String.valueOf(randomPin);

        // SEND REAL EMAIL VIA EmailService
        com.kiennguyen.vinabank.utils.EmailService emailService = new com.kiennguyen.vinabank.utils.EmailService();
        
        emailService.sendOtpEmail(email, currentOtp, new com.kiennguyen.vinabank.utils.EmailService.EmailCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(DeviceVerificationActivity.this, 
                    "Mã OTP đã được gửi tới " + email, 
                    Toast.LENGTH_LONG).show();
            }

            @Override
            public void onFailure(String error) {
                Toast.makeText(DeviceVerificationActivity.this, 
                    "Lỗi gửi email: " + error + "\nOTP test: " + currentOtp, 
                    Toast.LENGTH_LONG).show();
            }
        });
    }

    private void verifyOTP() {
        String otp = etOTP.getText().toString().trim();

        if (TextUtils.isEmpty(otp)) {
            etOTP.setError("Vui lòng nhập mã OTP");
            return;
        }

        if (otp.equals(currentOtp)) {
            onVerificationSuccess();
        } else {
            etOTP.setError("Mã OTP không chính xác");
        }
    }

    private void onVerificationSuccess() {
        // Save verification state
        SharedPreferences preferences = getSharedPreferences("VinaBank_Settings", MODE_PRIVATE);
        preferences.edit().putBoolean("device_verified_" + email, true).apply();

        Toast.makeText(this, "Xác thực thiết bị thành công!", Toast.LENGTH_SHORT).show();

        // Navigate to Main Screen
        Intent intent;
        if (UserType.BANK_OFFICER.name().equals(userTypeStr)) {
            intent = new Intent(this, BankOfficerActivity.class);
        } else {
            intent = new Intent(this, CustomerMainActivity.class);
        }
        
        // Clear task stack so user cannot go back to Verification/Login
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
