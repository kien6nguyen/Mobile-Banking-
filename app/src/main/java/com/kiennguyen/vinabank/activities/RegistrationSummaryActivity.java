package com.kiennguyen.vinabank.activities;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.R;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class RegistrationSummaryActivity extends AppCompatActivity {

    private TextView tvName, tvId, tvDob, tvAddress, tvEmail, tvPhone;
    private TextView tvGender, tvNationality, tvHometown, tvIssueDate, tvIssuePlace;
    private Button btnConfirm, btnRetake;
    
    private String email, password, phone, name, idNumber, dob, address, urlFront, urlBack;
    private String gender, nationality, hometown, issueDate, issuePlace;
    private boolean isStaffLed = false;
    
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registration_summary);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        initData();
        initViews();
        displayData();
        setupListeners();
    }

    private void initData() {
        Intent intent = getIntent();
        email = intent.getStringExtra("email");
        password = intent.getStringExtra("password");
        phone = intent.getStringExtra("phone");
        name = intent.getStringExtra("name");
        idNumber = intent.getStringExtra("idNumber");
        dob = intent.getStringExtra("dob");
        address = intent.getStringExtra("address");
        gender = intent.getStringExtra("gender");
        nationality = intent.getStringExtra("nationality");
        hometown = intent.getStringExtra("hometown");
        issueDate = intent.getStringExtra("issueDate");
        issuePlace = intent.getStringExtra("issuePlace");
        urlFront = intent.getStringExtra("urlFront");
        urlBack = intent.getStringExtra("urlBack");
        isStaffLed = intent.getBooleanExtra("isStaffLed", false);
    }

    private void initViews() {
        tvName = findViewById(R.id.tvSummaryName);
        tvId = findViewById(R.id.tvSummaryId);
        tvDob = findViewById(R.id.tvSummaryDob);
        tvAddress = findViewById(R.id.tvSummaryAddress);
        tvGender = findViewById(R.id.tvSummaryGender);
        tvNationality = findViewById(R.id.tvSummaryNationality);
        tvHometown = findViewById(R.id.tvSummaryHometown);
        tvIssueDate = findViewById(R.id.tvSummaryIssueDate);
        tvIssuePlace = findViewById(R.id.tvSummaryIssuePlace);
        tvEmail = findViewById(R.id.tvSummaryEmail);
        tvPhone = findViewById(R.id.tvSummaryPhone);
        btnConfirm = findViewById(R.id.btnFinalConfirm);
        btnRetake = findViewById(R.id.btnRetakeEkyc);
    }

    private void displayData() {
        tvName.setText(name != null ? com.kiennguyen.vinabank.utils.StringUtils.formatToTitleCase(name) : "Chưa nhận diện được");
        tvId.setText(idNumber != null ? idNumber : "---");
        tvDob.setText(dob != null ? dob : "---");
        tvGender.setText(gender != null ? gender : "---");
        tvNationality.setText(nationality != null ? nationality : "---");
        tvHometown.setText(hometown != null ? hometown : "---");
        tvAddress.setText(address != null ? address : "---");
        tvIssueDate.setText(issueDate != null ? issueDate : "---");
        tvIssuePlace.setText(issuePlace != null ? issuePlace : "---");
        tvEmail.setText(email);
        tvPhone.setText(phone);
    }

    private void setupListeners() {
        btnRetake.setOnClickListener(v -> finish()); // Go back to EKycActivity

        btnConfirm.setOnClickListener(v -> {
            createAccount();
        });
    }

    private void createAccount() {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Đang khởi tạo tài khoản ngân hàng...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        if (isStaffLed) {
            // Use secondary Firebase App to create user without signing out the staff member
            try {
                com.google.firebase.FirebaseOptions options = com.google.firebase.FirebaseApp.getInstance().getOptions();
                com.google.firebase.FirebaseApp secondaryApp;
                try {
                    secondaryApp = com.google.firebase.FirebaseApp.getInstance("SecondaryApp");
                } catch (IllegalStateException e) {
                    secondaryApp = com.google.firebase.FirebaseApp.initializeApp(this, options, "SecondaryApp");
                }
                
                FirebaseAuth secondaryAuth = FirebaseAuth.getInstance(secondaryApp);
                secondaryAuth.createUserWithEmailAndPassword(email, password)
                        .addOnCompleteListener(this, task -> {
                            if (task.isSuccessful()) {
                                String userId = task.getResult().getUser().getUid();
                                saveProfileAndAccount(userId, progressDialog);
                                // Sign out from secondary app to be clean
                                secondaryAuth.signOut();
                            } else {
                                progressDialog.dismiss();
                                Toast.makeText(this, "Lỗi: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                            }
                        });
            } catch (Exception e) {
                progressDialog.dismiss();
                Toast.makeText(this, "Lỗi hệ thống: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        } else {
            // 1. Create Auth User (Standard flow)
            mAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, task -> {
                        if (task.isSuccessful()) {
                            String userId = mAuth.getCurrentUser().getUid();
                            saveProfileAndAccount(userId, progressDialog);
                        } else {
                            progressDialog.dismiss();
                            Toast.makeText(this, "Lỗi: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
        }
    }


    private void saveProfileAndAccount(String userId, ProgressDialog progressDialog) {
        // 2. Prepare Profile
        Map<String, Object> user = new HashMap<>();
        user.put("userId", userId);
        user.put("email", email);
        user.put("phoneNumber", phone);
        user.put("fullName", name);
        user.put("idCardFrontUrl", urlFront);
        user.put("idCardBackUrl", urlBack);
        user.put("idNumber", idNumber);
        user.put("dateOfBirthStr", dob);
        user.put("address", address);
        user.put("gender", gender);
        user.put("nationality", nationality);
        user.put("hometown", hometown);
        user.put("issueDate", issueDate);
        user.put("issuePlace", issuePlace);
        user.put("faceVerified", true);
        user.put("isVerified", true);
        user.put("userType", "CUSTOMER");
        user.put("createdAt", new Date());
        user.put("updatedAt", new Date());
        user.put("requiresPasswordChange", isStaffLed);

        if (isStaffLed) {
            sendCredentialsEmail();
        }

        // 3. Prepare Bank Account
        Map<String, Object> account = new HashMap<>();
        account.put("accountId", UUID.randomUUID().toString());
        account.put("userId", userId);
        account.put("accountNumber", "1900" + System.currentTimeMillis());
        account.put("accountType", "CHECKING");
        account.put("balance", 50000.0); // Khuyến mãi 50k cho user mới
        account.put("currency", "VND");
        account.put("active", true);
        account.put("createdAt", new Date());

        // Batch write or sequential
        db.collection("users").document(userId).set(user)
                .addOnSuccessListener(aVoid -> {
                    db.collection("accounts").document((String)account.get("accountId")).set(account)
                            .addOnSuccessListener(aVoid2 -> {
                                progressDialog.dismiss();
                                // Send welcome notification
                                com.kiennguyen.vinabank.utils.NotificationHelper.sendNotification(
                                        userId,
                                        "Chào mừng bạn đến với VinaBank",
                                        "Tài khoản của bạn đã được kích hoạt thành công. Hãy khám phá các tiện ích tuyệt vời từ VinaBank!",
                                        "SYSTEM",
                                        null,
                                        null
                                );
                                Toast.makeText(this, "Đã khởi tạo tài khoản thành công!", Toast.LENGTH_LONG).show();
                                
                                Intent intent;
                                if (isStaffLed) {
                                    intent = new Intent(this, BankOfficerActivity.class);
                                } else {
                                    intent = new Intent(this, CustomerMainActivity.class);
                                }
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(intent);
                                finish();
                            })
                            .addOnFailureListener(e -> {
                                progressDialog.dismiss();
                                Toast.makeText(this, "Lỗi tạo tài khoản số: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    Toast.makeText(this, "Lỗi lưu hồ sơ: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void sendCredentialsEmail() {
        com.kiennguyen.vinabank.utils.EmailService emailService = new com.kiennguyen.vinabank.utils.EmailService();
        String subject = "Chào mừng bạn đến với VinaBank - Thông tin tài khoản";
        String body = "Chào " + name + ",\n\n" +
                "Tài khoản ngân hàng số của bạn đã được khởi tạo bởi nhân viên ngân hàng.\n" +
                "Email đăng nhập: " + email + "\n" +
                "Mật khẩu tạm thời: " + password + "\n\n" +
                "Vì lý do bảo mật, bạn sẽ được yêu cầu đổi mật khẩu trong lần đăng nhập đầu tiên.\n\n" +
                "Trân trọng,\nVinaBank Team";
        
        emailService.sendEmail(email, subject, body, new com.kiennguyen.vinabank.utils.EmailService.EmailCallback() {
            @Override
            public void onSuccess() {
                // Email sent
                emailService.shutdown();
            }

            @Override
            public void onFailure(String error) {
                // Ignore for demo, or log
                emailService.shutdown();
            }
        });
    }
}
