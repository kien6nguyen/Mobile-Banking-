package com.kiennguyen.vinabank.activities;

import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.R;

import java.util.Locale;

public class BankRatesActivity extends AppCompatActivity {

    private TextView tvRate1M, tvRate3M, tvRate6M, tvRate12M, tvLoanRate;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bank_rates);

        db = FirebaseFirestore.getInstance();
        initViews();
        fetchRates();
    }

    private void initViews() {
        tvRate1M = findViewById(R.id.tvRate1M);
        tvRate3M = findViewById(R.id.tvRate3M);
        tvRate6M = findViewById(R.id.tvRate6M);
        tvRate12M = findViewById(R.id.tvRate12M);
        tvLoanRate = findViewById(R.id.tvLoanRate);

        ImageButton btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());
    }

    private void fetchRates() {
        // Fetch Savings Rates
        db.collection("app_settings").document("savings_rates")
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        updateSavingsUI(doc.getDouble("1M"), doc.getDouble("3M"), 
                                       doc.getDouble("6M"), doc.getDouble("12M"));
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Lỗi tải lãi suất tiết kiệm", Toast.LENGTH_SHORT).show());

        // Fetch Loan Rates
        db.collection("app_settings").document("loan_rates")
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Double rate = doc.getDouble("default_rate");
                        if (rate != null) {
                            tvLoanRate.setText(String.format(Locale.getDefault(), "%.1f%%", rate));
                        }
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Lỗi tải lãi suất cho vay", Toast.LENGTH_SHORT).show());
    }

    private void updateSavingsUI(Double r1, Double r3, Double r6, Double r12) {
        if (r1 != null) tvRate1M.setText(String.format(Locale.getDefault(), "%.1f%%", r1));
        if (r3 != null) tvRate3M.setText(String.format(Locale.getDefault(), "%.1f%%", r3));
        if (r6 != null) tvRate6M.setText(String.format(Locale.getDefault(), "%.1f%%", r6));
        if (r12 != null) tvRate12M.setText(String.format(Locale.getDefault(), "%.1f%%", r12));
    }
}
