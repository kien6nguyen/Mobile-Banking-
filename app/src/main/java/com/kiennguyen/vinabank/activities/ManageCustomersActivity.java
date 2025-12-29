package com.kiennguyen.vinabank.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.models.User;

public class ManageCustomersActivity extends AppCompatActivity {

    private EditText etSearch;
    private Button btnSearch, btnResetPin;
    private CardView cardUserResult;
    private TextView tvUserName, tvUserEmail, tvPinStatus, tvNoResult;
    private ProgressBar progressBar;
    
    private FirebaseFirestore db;
    private User foundUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_customers);

        db = FirebaseFirestore.getInstance();

        initViews();
        setupListeners();
    }

    private void initViews() {
        etSearch = findViewById(R.id.etSearch);
        btnSearch = findViewById(R.id.btnSearch);
        btnResetPin = findViewById(R.id.btnResetPin);
        cardUserResult = findViewById(R.id.cardUserResult);
        tvUserName = findViewById(R.id.tvUserName);
        tvUserEmail = findViewById(R.id.tvUserEmail);
        tvPinStatus = findViewById(R.id.tvPinStatus);
        tvNoResult = findViewById(R.id.tvNoResult);
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupListeners() {
        btnSearch.setOnClickListener(v -> searchCustomer());
        
        btnResetPin.setOnClickListener(v -> {
            if (foundUser != null) {
                showResetPinConfirmation();
            }
        });
    }

    private void searchCustomer() {
        String query = etSearch.getText().toString().trim();
        if (query.isEmpty()) {
            etSearch.setError("Vui lòng nhập email hoặc số điện thoại");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        cardUserResult.setVisibility(View.GONE);
        tvNoResult.setVisibility(View.GONE);

        // Try searching by email first
        db.collection("users")
                .whereEqualTo("email", query)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        handleFoundUser(queryDocumentSnapshots.getDocuments().get(0));
                    } else {
                        // Try searching by phone number
                        db.collection("users")
                                .whereEqualTo("phoneNumber", query)
                                .get()
                                .addOnSuccessListener(snapshots -> {
                                    progressBar.setVisibility(View.GONE);
                                    if (!snapshots.isEmpty()) {
                                        handleFoundUser(snapshots.getDocuments().get(0));
                                    } else {
                                        tvNoResult.setVisibility(View.VISIBLE);
                                    }
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void handleFoundUser(DocumentSnapshot doc) {
        progressBar.setVisibility(View.GONE);
        foundUser = doc.toObject(User.class);
        if (foundUser != null) {
            foundUser.setUserId(doc.getId());
            cardUserResult.setVisibility(View.VISIBLE);
            tvUserName.setText(foundUser.getFullName());
            tvUserEmail.setText(foundUser.getEmail());
            
            boolean hasPin = foundUser.getTransactionPin() != null && !foundUser.getTransactionPin().isEmpty();
            tvPinStatus.setText(hasPin ? "Trạng thái mã PIN: Đã thiết lập" : "Trạng thái mã PIN: Chưa thiết lập");
            tvPinStatus.setTextColor(hasPin ? 0xFF4CAF50 : 0xFFD32F2F);
            
            btnResetPin.setEnabled(hasPin);
        }
    }

    private void showResetPinConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Xác nhận Reset mã PIN")
                .setMessage("Bạn có chắc chắn muốn hủy mã PIN của khách hàng " + foundUser.getFullName() + "?\n\nSau khi reset, khách hàng có thể tự thiết lập mã PIN mới.")
                .setPositiveButton("Reset ngay", (dialog, which) -> resetPin())
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void resetPin() {
        progressBar.setVisibility(View.VISIBLE);
        db.collection("users").document(foundUser.getUserId())
                .update("transactionPin", null)
                .addOnSuccessListener(aVoid -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Đã reset mã PIN thành công", Toast.LENGTH_SHORT).show();
                    tvPinStatus.setText("Trạng thái mã PIN: Chưa thiết lập");
                    tvPinStatus.setTextColor(0xFFD32F2F);
                    btnResetPin.setEnabled(false);
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
