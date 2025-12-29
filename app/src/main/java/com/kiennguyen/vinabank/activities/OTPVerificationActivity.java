package com.kiennguyen.vinabank.activities;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.databinding.ActivityOtpverificationBinding;
import com.kiennguyen.vinabank.viewmodels.TransferViewModel;

public class OTPVerificationActivity extends AppCompatActivity {
    
    private ActivityOtpverificationBinding binding;
    private TransferViewModel viewModel;
    private CountDownTimer countDownTimer;
    private com.kiennguyen.vinabank.utils.EmailService emailService;
    
    private String fromAccountId;
    private String toAccountNumber;
    private double amount;
    private String description;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOtpverificationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        viewModel = new ViewModelProvider(this).get(TransferViewModel.class);
        emailService = new com.kiennguyen.vinabank.utils.EmailService();
        
        getIntentData();
        setupUI();
        observeViewModel();
        generateAndSendOTP();
        startCountdownTimer();
    }
    
    private void getIntentData() {
        Intent intent = getIntent();
        fromAccountId = intent.getStringExtra("from_account_id");
        toAccountNumber = intent.getStringExtra("to_account_number");
        amount = intent.getDoubleExtra("amount", 0);
        description = intent.getStringExtra("description");
        
        // Hiển thị thông tin giao dịch
        binding.tvTransactionInfo.setText(
            String.format("Chuyển %,d VND đến tài khoản %s", (long) amount, toAccountNumber)
        );
    }
    
    private void setupUI() {
        binding.btnBack.setOnClickListener(v -> finish());
        
        binding.btnVerify.setOnClickListener(v -> {
            String otp = binding.etOtp.getText().toString();
            if (validateOTP(otp)) {
                verifyOTP(otp);
            }
        });
        
        binding.btnResendOtp.setOnClickListener(v -> {
            generateAndSendOTP();
            startCountdownTimer();
            binding.btnResendOtp.setEnabled(false);
        });
    }
    
    private void observeViewModel() {
        viewModel.getOtpVerificationResult().observe(this, result -> {
            binding.progressBar.setVisibility(View.GONE);
            binding.btnVerify.setEnabled(true);
            
            if (result != null) {
                if (result) {
                    // OTP đúng, thực hiện giao dịch
                    executeTransaction();
                } else {
                    Toast.makeText(this, "Mã OTP không chính xác", Toast.LENGTH_SHORT).show();
                }
            }
        });
        
        viewModel.getTransferResult().observe(this, result -> {
            if (result != null) {
                if (result) {
                    Intent intent = new Intent(this, TransactionSuccessActivity.class);
                    intent.putExtra("amount", amount);
                    // Since we don't have the from_account_number easily here (it's accountId), 
                    // we could pass it or just show "Tài khoản của tôi"
                    intent.putExtra("from_account", "Tài khoản thanh toán"); 
                    intent.putExtra("to_account", toAccountNumber);
                    intent.putExtra("description", description);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    startActivity(intent);
                    finish();
                } else {
                    Toast.makeText(this, "Giao dịch thất bại!", Toast.LENGTH_SHORT).show();
                    binding.btnVerify.setEnabled(true);
                }
            }
        });
    }
    
    private void generateAndSendOTP() {
        String email = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getEmail();
        if (email == null) {
            Toast.makeText(this, "Lỗi: Không tìm thấy email người dùng", Toast.LENGTH_SHORT).show();
            return;
        }

        int otpValue = (int) (Math.random() * 900000) + 100000;
        String otp = String.valueOf(otpValue);
        viewModel.setGeneratedOTP(otp);
        
        emailService.sendOtpEmail(email, otp, new com.kiennguyen.vinabank.utils.EmailService.EmailCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(OTPVerificationActivity.this, "Mã OTP đã được gửi tới email của bạn", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(String error) {
                // Fallback for demo
                Toast.makeText(OTPVerificationActivity.this, "Gửi email thất bại. Demo OTP: " + otp, Toast.LENGTH_LONG).show();
            }
        });
    }
    
    private void startCountdownTimer() {
        countDownTimer = new CountDownTimer(120000, 1000) { // 2 phút
            public void onTick(long millisUntilFinished) {
                long seconds = millisUntilFinished / 1000;
                binding.tvCountdown.setText(
                    String.format("Gửi lại mã sau %02d:%02d", seconds / 60, seconds % 60)
                );
            }
            
            public void onFinish() {
                binding.tvCountdown.setText("Mã OTP đã hết hạn");
                binding.btnResendOtp.setEnabled(true);
            }
        }.start();
    }
    
    private boolean validateOTP(String otp) {
        if (TextUtils.isEmpty(otp) || otp.length() != 6) {
            binding.etOtp.setError("Mã OTP phải có 6 chữ số");
            return false;
        }
        return true;
    }
    
    private void verifyOTP(String otp) {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnVerify.setEnabled(false);
        viewModel.verifyOTP(otp);
    }
    
    private void executeTransaction() {
        viewModel.executeTransaction(fromAccountId, toAccountNumber, amount, description);
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        if (emailService != null) {
            emailService.shutdown();
        }
    }
}