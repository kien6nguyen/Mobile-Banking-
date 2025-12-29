package com.kiennguyen.vinabank.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.HashMap;
import java.util.Map;

import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.models.AccountType;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.repositories.AccountRepository;

public class ManageRatesActivity extends AppCompatActivity {

    private EditText etAccountNumber, etNewRate;
    private EditText etGlobalLoanRate, etRate1M, etRate3M, etRate6M, etRate12M;
    private Button btnFindAccount, btnUpdateRate, btnUpdateGlobalLoan, btnUpdateGlobalSavings;
    private LinearLayout layoutAccountInfo;
    private TextView tvCurrentRate;

    private AccountRepository accountRepository;
    private BankAccount currentAccount;
    private com.google.firebase.firestore.FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_rates);

        accountRepository = new AccountRepository();
        db = com.google.firebase.firestore.FirebaseFirestore.getInstance();
        
        initViews();
        setupListeners();
        fetchGlobalRates();
    }

    private void initViews() {
        // Global
        etGlobalLoanRate = findViewById(R.id.etGlobalLoanRate);
        etRate1M = findViewById(R.id.etRate1M);
        etRate3M = findViewById(R.id.etRate3M);
        etRate6M = findViewById(R.id.etRate6M);
        etRate12M = findViewById(R.id.etRate12M);
        btnUpdateGlobalLoan = findViewById(R.id.btnUpdateGlobalLoan);
        btnUpdateGlobalSavings = findViewById(R.id.btnUpdateGlobalSavings);

        // Individual
        etAccountNumber = findViewById(R.id.etAccountNumber);
        etNewRate = findViewById(R.id.etNewRate);
        btnFindAccount = findViewById(R.id.btnFindAccount);
        btnUpdateRate = findViewById(R.id.btnUpdateRate);
        layoutAccountInfo = findViewById(R.id.layoutAccountInfo);
        tvCurrentRate = findViewById(R.id.tvCurrentRate);
    }

    private void setupListeners() {
        btnFindAccount.setOnClickListener(v -> findAccount());
        btnUpdateRate.setOnClickListener(v -> updateRate());
        btnUpdateGlobalLoan.setOnClickListener(v -> updateGlobalLoanRate());
        btnUpdateGlobalSavings.setOnClickListener(v -> updateGlobalSavingsRates());
    }

    private void fetchGlobalRates() {
        // Loan Rate
        db.collection("app_settings").document("loan_rates")
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Double rate = doc.getDouble("default_rate");
                        if (rate != null) {
                            etGlobalLoanRate.setText(String.valueOf(rate));
                        } else {
                            etGlobalLoanRate.setText("12.0");
                        }
                    } else {
                        etGlobalLoanRate.setText("12.0");
                    }
                });

        // Savings Rates
        db.collection("app_settings").document("savings_rates")
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        etRate1M.setText(String.valueOf(doc.get("1M")));
                        etRate3M.setText(String.valueOf(doc.get("3M")));
                        etRate6M.setText(String.valueOf(doc.get("6M")));
                        etRate12M.setText(String.valueOf(doc.get("12M")));
                    }
                });
    }

    private void updateGlobalLoanRate() {
        String rateStr = etGlobalLoanRate.getText().toString();
        if (TextUtils.isEmpty(rateStr)) return;
        
        double rate = Double.parseDouble(rateStr);
        Map<String, Object> data = new HashMap<>();
        data.put("default_rate", rate);
        data.put("updatedAt", new java.util.Date());

        db.collection("app_settings").document("loan_rates")
                .set(data)
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Đã cập cập lãi suất vay hệ thống!", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void updateGlobalSavingsRates() {
        Map<String, Object> data = new HashMap<>();
        try {
            data.put("1M", Double.parseDouble(etRate1M.getText().toString()));
            data.put("3M", Double.parseDouble(etRate3M.getText().toString()));
            data.put("6M", Double.parseDouble(etRate6M.getText().toString()));
            data.put("12M", Double.parseDouble(etRate12M.getText().toString()));
            data.put("updatedAt", new java.util.Date());
        } catch (Exception e) {
            Toast.makeText(this, "Vui lòng nhập đầy đủ các kỳ hạn!", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("app_settings").document("savings_rates")
                .set(data)
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Đã cập nhật lãi suất tiết kiệm hệ thống!", Toast.LENGTH_SHORT).show());
    }

    private void findAccount() {
        String accountNumber = etAccountNumber.getText().toString().trim();
        if (TextUtils.isEmpty(accountNumber)) {
            etAccountNumber.setError("Nhập số tài khoản");
            return;
        }

        accountRepository.getAccountByAccountNumber(accountNumber, new AccountRepository.AccountCallback() {
            @Override
            public void onSuccess(BankAccount account) {
                currentAccount = account;
                layoutAccountInfo.setVisibility(View.VISIBLE);
                String rateText = (account.getInterestRate() != null) ? String.valueOf(account.getInterestRate()) : "0";
                tvCurrentRate.setText("Lãi suất hiện tại: " + rateText + "%");
            }

            @Override
            public void onFailure(String error) {
                Toast.makeText(ManageRatesActivity.this, "Không tìm thấy tài khoản", Toast.LENGTH_SHORT).show();
                layoutAccountInfo.setVisibility(View.GONE);
            }
        });
    }

    private void updateRate() {
        if (currentAccount == null) return;

        String newRateStr = etNewRate.getText().toString().trim();
        if (TextUtils.isEmpty(newRateStr)) {
            etNewRate.setError("Nhập lãi suất mới");
            return;
        }

        double newRate = Double.parseDouble(newRateStr);
        accountRepository.updateInterestRate(currentAccount.getAccountId(), newRate, new AccountRepository.AccountCallback() {
            @Override
            public void onSuccess(BankAccount account) {
                Toast.makeText(ManageRatesActivity.this, "Cập nhật thành công!", Toast.LENGTH_SHORT).show();
                tvCurrentRate.setText("Lãi suất hiện tại: " + newRate + "%");
                etNewRate.setText("");
            }

            @Override
            public void onFailure(String error) {
                Toast.makeText(ManageRatesActivity.this, "Lỗi cập nhật: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
