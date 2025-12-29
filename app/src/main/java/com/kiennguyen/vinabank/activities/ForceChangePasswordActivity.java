package com.kiennguyen.vinabank.activities;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.R;

import java.util.HashMap;
import java.util.Map;

public class ForceChangePasswordActivity extends AppCompatActivity {

    private TextInputLayout tilNewPassword, tilConfirmPassword;
    private TextInputEditText etNewPassword, etConfirmPassword;
    private Button btnSubmit;
    private String tempPassword;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_force_change_password);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        initViews();
        setupListeners();
        
        tempPassword = getIntent().getStringExtra("temp_password");
    }

    private void initViews() {
        tilNewPassword = findViewById(R.id.tilNewPassword);
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword);
        etNewPassword = findViewById(R.id.etNewPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnSubmit = findViewById(R.id.btnSubmit);
    }

    private void setupListeners() {
        btnSubmit.setOnClickListener(v -> updatePassword());
    }

    private void updatePassword() {
        String newPass = etNewPassword.getText().toString().trim();
        String confirmPass = etConfirmPassword.getText().toString().trim();

        if (TextUtils.isEmpty(newPass) || newPass.length() < 6) {
            tilNewPassword.setError("Mật khẩu phải có ít nhất 6 ký tự");
            return;
        }

        if (!newPass.equals(confirmPass)) {
            tilConfirmPassword.setError("Mật khẩu xác nhận không khớp");
            return;
        }

        if (tempPassword != null && newPass.equals(tempPassword)) {
            tilNewPassword.setError("Mật khẩu mới không được trùng với mật khẩu tạm thời");
            return;
        }

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("Đang cập nhật mật khẩu...");
        pd.show();

        user.updatePassword(newPass)
                .addOnSuccessListener(aVoid -> {
                    // Update Firestore flag
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("requiresPasswordChange", false);
                    
                    db.collection("users").document(user.getUid())
                            .update(updates)
                            .addOnSuccessListener(aVoid2 -> {
                                pd.dismiss();
                                // Send security notification
                                com.kiennguyen.vinabank.utils.NotificationHelper.sendSecurityNotification(
                                        user.getUid(),
                                        "Đổi mật khẩu thành công",
                                        "Mật khẩu tài khoản của bạn đã được thay đổi thành công."
                                );
                                Toast.makeText(this, "Mật khẩu đã được cập nhật!", Toast.LENGTH_SHORT).show();
                                
                                // Redirect based on verification status
                                db.collection("users").document(user.getUid()).get()
                                    .addOnSuccessListener(doc -> {
                                        boolean isVerified = doc.contains("isVerified") && Boolean.TRUE.equals(doc.getBoolean("isVerified"));
                                        Intent intent;
                                        if (isVerified) {
                                            intent = new Intent(this, CustomerMainActivity.class);
                                        } else {
                                            intent = new Intent(this, EKycActivity.class);
                                        }
                                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                        startActivity(intent);
                                        finish();
                                    });
                            })
                            .addOnFailureListener(e -> {
                                pd.dismiss();
                                Toast.makeText(this, "Lỗi cập nhật dữ liệu: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    pd.dismiss();
                    Toast.makeText(this, "Lỗi xác thực: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
