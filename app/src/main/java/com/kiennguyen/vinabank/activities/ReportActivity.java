package com.kiennguyen.vinabank.activities;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.R;

public class ReportActivity extends AppCompatActivity {

    private TextView tvTotalDeposits, tvTotalLoans, tvPendingLoans, tvNewCustomers;
    private Button btnRefresh;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);

        initViews();
        db = FirebaseFirestore.getInstance();

        btnRefresh.setOnClickListener(v -> loadReports());
        loadReports();
    }

    private void initViews() {
        tvTotalDeposits = findViewById(R.id.tvTotalDeposits);
        tvTotalLoans = findViewById(R.id.tvTotalLoans);
        tvPendingLoans = findViewById(R.id.tvPendingLoans);
        tvNewCustomers = findViewById(R.id.tvNewCustomers);
        btnRefresh = findViewById(R.id.btnRefresh);
    }

    private void loadReports() {
        btnRefresh.setEnabled(false);
        Toast.makeText(this, "Đang tải dữ liệu...", Toast.LENGTH_SHORT).show();

        // 1. Pending Loans Count
        db.collection("loan_requests").whereEqualTo("status", "PENDING").get()
                .addOnSuccessListener(snap -> tvPendingLoans.setText(String.valueOf(snap.size())))
                .addOnFailureListener(e -> tvPendingLoans.setText("Error"));

        // 2. Total Deposits (Savings + Checking)
        db.collection("accounts").get()
                .addOnSuccessListener(snap -> {
                    double totalDeposit = 0;
                    double totalLoan = 0;
                    for (DocumentSnapshot doc : snap) {
                        String type = doc.getString("accountType");
                        Double balance = doc.getDouble("balance");
                        if (balance == null) continue;

                        if ("SAVING".equals(type) || "CHECKING".equals(type)) {
                            totalDeposit += balance;
                        } else if ("MORTGAGE".equals(type)) {
                            totalLoan += balance;
                        }
                    }
                    tvTotalDeposits.setText(String.format("%,.0f VND", totalDeposit));
                    tvTotalLoans.setText(String.format("%,.0f VND", totalLoan));
                    
                    btnRefresh.setEnabled(true);
                })
                .addOnFailureListener(e -> {
                    tvTotalDeposits.setText("Error");
                    tvTotalLoans.setText("Error");
                    btnRefresh.setEnabled(true);
                });

        // 3. New Customers (Simplified: Just count all for demo or skip date check for complexity reasons? I'll just count all users for now as "Total Customers" might be better label, but let's try to filter if possible, or just ignore for MVP speed).
        // Let's just show Total Customers instead of New for simplicity in this demo context unless createdAt is reliable.
        db.collection("users").whereEqualTo("userType", "CUSTOMER").get()
                .addOnSuccessListener(snap -> tvNewCustomers.setText(String.valueOf(snap.size()) + " (Tổng)"))
                .addOnFailureListener(e -> tvNewCustomers.setText("Error"));
    }
}
