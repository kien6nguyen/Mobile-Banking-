package com.kiennguyen.vinabank.activities;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import com.kiennguyen.vinabank.R;

public class BankOfficerActivity extends AppCompatActivity {

    private androidx.cardview.widget.CardView btnManageAccounts, btnManageRates, btnCashDeposit, btnViewCustomers, btnLoanApprovals, btnReports;
    private android.widget.ImageButton btnLogout;
    private android.widget.TextView tvTodayTransactions, tvPendingRequests, tvStaffName;
    private com.google.firebase.firestore.FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bank_officer);

        db = com.google.firebase.firestore.FirebaseFirestore.getInstance();
        initViews();
        setupListeners();
        fetchStatistics();
    }

    private void initViews() {
        btnManageAccounts = findViewById(R.id.btnManageAccounts);
        btnManageRates = findViewById(R.id.btnManageRates);
        btnCashDeposit = findViewById(R.id.btnCashDeposit);
        btnViewCustomers = findViewById(R.id.btnViewCustomers);
        btnLoanApprovals = findViewById(R.id.btnLoanApprovals);
        btnReports = findViewById(R.id.btnReports);
        btnLogout = findViewById(R.id.btnLogout);
        tvTodayTransactions = findViewById(R.id.tvTodayTransactions);
        tvPendingRequests = findViewById(R.id.tvPendingRequests);
        tvStaffName = findViewById(R.id.tvStaffName);

        // Set staff name if available
        com.google.firebase.auth.FirebaseUser user = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            String name = user.getDisplayName();
            if (name == null || name.isEmpty()) {
                String email = user.getEmail();
                if (email != null) name = email.split("@")[0];
                else name = "Staff";
            }
            tvStaffName.setText("Xin chào,\n" + name);
        }
    }

    private void setupListeners() {
        btnLogout.setOnClickListener(v -> {
            com.google.firebase.auth.FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });

        btnManageAccounts.setOnClickListener(v -> {
            showAccountManagementChoice();
        });

        btnManageRates.setOnClickListener(v -> {
            startActivity(new Intent(BankOfficerActivity.this, ManageRatesActivity.class));
        });

        btnCashDeposit.setOnClickListener(v -> {
             startActivity(new Intent(BankOfficerActivity.this, CashDepositActivity.class));
        });

        btnViewCustomers.setOnClickListener(v -> {
            Intent intent = new Intent(this, ManageCustomersActivity.class);
            startActivity(intent);
        });

        btnLoanApprovals.setOnClickListener(v -> {
            startActivity(new Intent(BankOfficerActivity.this, LoanApprovalListActivity.class));
        });

        btnReports.setOnClickListener(v -> {
            startActivity(new Intent(BankOfficerActivity.this, ReportActivity.class));
        });
    }

    private void showAccountManagementChoice() {
        String[] options = {"Đăng ký khách hàng mới", "Mở thêm tài khoản (Tiết kiệm/Vay)"};
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Quản lý Khách hàng")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        // Register new customer
                        Intent intent = new Intent(this, RegisterActivity.class);
                        intent.putExtra("isStaffLed", true);
                        startActivity(intent);
                    } else {
                        // Create bank account for existing user
                        Intent intent = new Intent(this, CreateCustomerAccountActivity.class);
                        startActivity(intent);
                    }
                })
                .show();
    }

    private void fetchStatistics() {
        if (db == null) return;

        // Today's Transactions
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        java.util.Date startOfDay = cal.getTime();

        db.collection("transactions")
                .whereGreaterThanOrEqualTo("createdAt", startOfDay)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (tvTodayTransactions != null) {
                        tvTodayTransactions.setText(String.valueOf(queryDocumentSnapshots.size()));
                    }
                });

        // Pending Loan Requests
        db.collection("loan_requests")
                .whereEqualTo("status", "PENDING")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (tvPendingRequests != null) {
                        tvPendingRequests.setText(String.valueOf(queryDocumentSnapshots.size()));
                    }
                });
    }
}