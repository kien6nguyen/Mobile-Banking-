package com.kiennguyen.vinabank.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class UserDetailsActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private View layoutFullName, layoutEmail, layoutPhone, layoutMemberSince, 
                 layoutIdNumber, layoutDob, layoutGender, layoutNationality, 
                 layoutHometown, layoutAddress, layoutIssueDate, layoutIssuePlace;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_details);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        initViews();
        setupLabels();
        loadUserData();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        layoutFullName = findViewById(R.id.layout_full_name);
        layoutEmail = findViewById(R.id.layout_email);
        layoutPhone = findViewById(R.id.layout_phone);
        layoutMemberSince = findViewById(R.id.layout_member_since);
        layoutIdNumber = findViewById(R.id.layout_id_number);
        layoutDob = findViewById(R.id.layout_dob);
        layoutGender = findViewById(R.id.layout_gender);
        layoutNationality = findViewById(R.id.layout_nationality);
        layoutHometown = findViewById(R.id.layout_hometown);
        layoutAddress = findViewById(R.id.layout_address);
        layoutIssueDate = findViewById(R.id.layout_issue_date);
        layoutIssuePlace = findViewById(R.id.layout_issue_place);

        btnBack.setOnClickListener(v -> finish());
    }

    private void setupLabels() {
        ((TextView)layoutFullName.findViewById(R.id.tvLabel)).setText("Họ và tên");
        ((TextView)layoutEmail.findViewById(R.id.tvLabel)).setText("Email");
        ((TextView)layoutPhone.findViewById(R.id.tvLabel)).setText("Số điện thoại");
        ((TextView)layoutMemberSince.findViewById(R.id.tvLabel)).setText("Thành viên từ");
        ((TextView)layoutIdNumber.findViewById(R.id.tvLabel)).setText("Số CCCD");
        ((TextView)layoutDob.findViewById(R.id.tvLabel)).setText("Ngày sinh");
        ((TextView)layoutGender.findViewById(R.id.tvLabel)).setText("Giới tính");
        ((TextView)layoutNationality.findViewById(R.id.tvLabel)).setText("Quốc tịch");
        ((TextView)layoutHometown.findViewById(R.id.tvLabel)).setText("Quê quán");
        ((TextView)layoutAddress.findViewById(R.id.tvLabel)).setText("Địa chỉ thường trú");
        ((TextView)layoutIssueDate.findViewById(R.id.tvLabel)).setText("Ngày cấp");
        ((TextView)layoutIssuePlace.findViewById(R.id.tvLabel)).setText("Nơi cấp");
    }

    private void loadUserData() {
        if (auth.getCurrentUser() != null) {
            String userId = auth.getCurrentUser().getUid();
            String email = auth.getCurrentUser().getEmail();

            ((TextView)layoutEmail.findViewById(R.id.tvValue)).setText(email);

            db.collection("users").document(userId).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String fullName = documentSnapshot.getString("fullName");
                            String phone = documentSnapshot.getString("phoneNumber");
                            Date createdAt = documentSnapshot.getDate("createdAt");

                            if (fullName != null) ((TextView)layoutFullName.findViewById(R.id.tvValue)).setText(fullName);
                            if (phone != null) ((TextView)layoutPhone.findViewById(R.id.tvValue)).setText(phone);
                            if (createdAt != null) {
                                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                                ((TextView)layoutMemberSince.findViewById(R.id.tvValue)).setText(sdf.format(createdAt));
                            }

                            // Load eKYC Data
                            String idNumber = documentSnapshot.getString("idNumber");
                            String dobStr = documentSnapshot.getString("dateOfBirthStr");
                            String address = documentSnapshot.getString("address");
                            String gender = documentSnapshot.getString("gender");
                            String nationality = documentSnapshot.getString("nationality");
                            String hometown = documentSnapshot.getString("hometown");
                            String issueDate = documentSnapshot.getString("issueDate");
                            String issuePlace = documentSnapshot.getString("issuePlace");

                            if (idNumber != null) ((TextView)layoutIdNumber.findViewById(R.id.tvValue)).setText(idNumber);
                            if (dobStr != null) ((TextView)layoutDob.findViewById(R.id.tvValue)).setText(dobStr);
                            if (address != null) ((TextView)layoutAddress.findViewById(R.id.tvValue)).setText(address);
                            if (gender != null) ((TextView)layoutGender.findViewById(R.id.tvValue)).setText(gender);
                            if (nationality != null) ((TextView)layoutNationality.findViewById(R.id.tvValue)).setText(nationality);
                            if (hometown != null) ((TextView)layoutHometown.findViewById(R.id.tvValue)).setText(hometown);
                            if (issueDate != null) ((TextView)layoutIssueDate.findViewById(R.id.tvValue)).setText(issueDate);
                            if (issuePlace != null) ((TextView)layoutIssuePlace.findViewById(R.id.tvValue)).setText(issuePlace);
                        }
                    })
                    .addOnFailureListener(e -> Toast.makeText(this, "Lỗi tải thông tin: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        }
    }
}
