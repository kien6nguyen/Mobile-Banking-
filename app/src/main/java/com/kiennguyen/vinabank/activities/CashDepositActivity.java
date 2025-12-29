package com.kiennguyen.vinabank.activities;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import android.app.ProgressDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.models.Transaction;
import com.kiennguyen.vinabank.models.TransactionType;

import java.util.Date;
import java.util.UUID;

public class CashDepositActivity extends AppCompatActivity {

    private TextInputEditText etIdentifier, etAmount;
    private Button btnCheck, btnConfirmDeposit;
    private LinearLayout layoutResult;
    private TextView tvCustomerName, tvAccountNumber;

    private FirebaseFirestore db;
    private BankAccount targetAccount;
    private String customerName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cash_deposit);

        initViews();
        db = FirebaseFirestore.getInstance();

        btnCheck.setOnClickListener(v -> checkAccount());
        btnConfirmDeposit.setOnClickListener(v -> confirmDeposit());
    }

    private void initViews() {
        etIdentifier = findViewById(R.id.etIdentifier);
        etAmount = findViewById(R.id.etAmount);
        btnCheck = findViewById(R.id.btnCheck);
        btnConfirmDeposit = findViewById(R.id.btnConfirmDeposit);
        layoutResult = findViewById(R.id.layoutResult);
        tvCustomerName = findViewById(R.id.tvCustomerName);
        tvAccountNumber = findViewById(R.id.tvAccountNumber);
    }

    private void checkAccount() {
        String id = etIdentifier.getText().toString().trim();
        if (TextUtils.isEmpty(id)) {
            etIdentifier.setError("Nhập thông tin");
            return;
        }

        ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("Đang tìm kiếm...");
        pd.show();

        // 1. Try Account Number
        db.collection("accounts").whereEqualTo("accountNumber", id).get()
                .addOnSuccessListener(accountSnap -> {
                    if (!accountSnap.isEmpty()) {
                        targetAccount = accountSnap.getDocuments().get(0).toObject(BankAccount.class);
                        loadCustomerName(targetAccount.getUserId(), pd);
                    } else {
                        // 2. Try Email
                        db.collection("users").whereEqualTo("email", id).get()
                                .addOnSuccessListener(userSnap -> {
                                    if (!userSnap.isEmpty()) {
                                        String userId = userSnap.getDocuments().get(0).getId();
                                        customerName = userSnap.getDocuments().get(0).getString("fullName");
                                        findCheckingAccount(userId, pd);
                                    } else {
                                        // 3. Try Phone
                                        db.collection("users").whereEqualTo("phoneNumber", id).get()
                                                .addOnSuccessListener(phoneSnap -> {
                                                    if (!phoneSnap.isEmpty()) {
                                                        String phoneUserId = phoneSnap.getDocuments().get(0).getId();
                                                        customerName = phoneSnap.getDocuments().get(0).getString("fullName");
                                                        findCheckingAccount(phoneUserId, pd);
                                                    } else {
                                                        pd.dismiss();
                                                        Toast.makeText(this, "Không tìm thấy khách hàng/tài khoản.", Toast.LENGTH_SHORT).show();
                                                        layoutResult.setVisibility(View.GONE);
                                                    }
                                                });
                                    }
                                });
                    }
                });
    }

    private void findCheckingAccount(String userId, ProgressDialog pd) {
        db.collection("accounts")
                .whereEqualTo("userId", userId)
                .whereEqualTo("accountType", "CHECKING")
                .get()
                .addOnSuccessListener(snap -> {
                    if (!snap.isEmpty()) {
                        targetAccount = snap.getDocuments().get(0).toObject(BankAccount.class);
                        showResult(pd);
                    } else {
                        pd.dismiss();
                        Toast.makeText(this, "Khách hàng này chưa có Tài khoản Thanh toán.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void loadCustomerName(String userId, ProgressDialog pd) {
        db.collection("users").document(userId).get().addOnSuccessListener(doc -> {
           if (doc.exists()) {
               customerName = doc.getString("fullName");
               showResult(pd);
           }
        });
    }

    private void showResult(ProgressDialog pd) {
        pd.dismiss();
        layoutResult.setVisibility(View.VISIBLE);
        tvCustomerName.setText("Khách hàng: " + customerName);
        tvAccountNumber.setText("TK: " + targetAccount.getAccountNumber() + " (" + targetAccount.getAccountType() + ")");
    }

    private void confirmDeposit() {
        String amountStr = etAmount.getText().toString();
        if (TextUtils.isEmpty(amountStr)) {
            etAmount.setError("Nhập số tiền");
            return;
        }
        double amount = Double.parseDouble(amountStr);
        if (amount <= 0) {
            etAmount.setError("Số tiền không hợp lệ");
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Xác nhận nạp tiền")
                .setMessage("Nạp " + String.format("%,.0f VND", amount) + " vào TK " + targetAccount.getAccountNumber() + "?")
                .setPositiveButton("Xác nhận", (dialog, which) -> executeDeposit(amount))
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void executeDeposit(double amount) {
        ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("Đang thực hiện giao dịch...");
        pd.show();

        double newBalance = targetAccount.getBalance() + amount;
        
        // 1. Create Transaction
        Transaction trans = new Transaction();
        trans.setTransactionId(UUID.randomUUID().toString());
        trans.setToAccountId(targetAccount.getAccountId()); 
        trans.setToUserId(targetAccount.getUserId());
        trans.setFromUserId("SYSTEM_CASH");
        trans.setAmount(amount);
        trans.setTransactionType(TransactionType.DEPOSIT);
        trans.setTimestamp(new Date());
        trans.setDescription("Nộp tiền mặt tại quầy");
        trans.setPaymentGatewayReference("CASH-" + System.currentTimeMillis()); 

        // Batch Write
        com.google.firebase.firestore.WriteBatch batch = db.batch();
        batch.update(db.collection("accounts").document(targetAccount.getAccountId()), "balance", newBalance);
        batch.set(db.collection("transactions").document(trans.getTransactionId()), trans);

        batch.commit().addOnSuccessListener(aVoid -> {
            pd.dismiss();
            Toast.makeText(this, "Giao dịch thành công!", Toast.LENGTH_LONG).show();
            // Reset UI or Finish
            finish();
        }).addOnFailureListener(e -> {
            pd.dismiss();
            Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }
}
