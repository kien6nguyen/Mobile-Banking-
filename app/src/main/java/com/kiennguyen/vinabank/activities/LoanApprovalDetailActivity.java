package com.kiennguyen.vinabank.activities;

import androidx.appcompat.app.AppCompatActivity;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.models.AccountType;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.models.LoanRequest;

import java.util.Date;
import java.util.UUID;

public class LoanApprovalDetailActivity extends AppCompatActivity {

    private TextView tvCustomerName, tvCustomerScore, tvLoanAmount, tvIncome, tvTerm, tvPurpose;
    private Button btnApprove, btnReject;

    private FirebaseFirestore db;
    private String requestId;
    private LoanRequest currentRequest;
    private String customerName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_loan_approval_detail);

        requestId = getIntent().getStringExtra("request_id");
        if (requestId == null) {
            finish();
            return;
        }

        initViews();
        db = FirebaseFirestore.getInstance();
        loadRequestDetails();
        
        btnApprove.setOnClickListener(v -> confirmApprove());
        btnReject.setOnClickListener(v -> confirmReject());
    }

    private void initViews() {
        tvCustomerName = findViewById(R.id.tvCustomerName);
        tvCustomerScore = findViewById(R.id.tvCustomerScore); // Placeholder
        tvLoanAmount = findViewById(R.id.tvLoanAmount);
        tvIncome = findViewById(R.id.tvIncome);
        tvTerm = findViewById(R.id.tvTerm);
        tvPurpose = findViewById(R.id.tvPurpose);
        btnApprove = findViewById(R.id.btnApprove);
        btnReject = findViewById(R.id.btnReject);
    }

    private void loadRequestDetails() {
        db.collection("loan_requests").document(requestId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        currentRequest = documentSnapshot.toObject(LoanRequest.class);
                        currentRequest.setId(documentSnapshot.getId());
                        displayDetails();
                    } else {
                        Toast.makeText(this, "Không tìm thấy hồ sơ.", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
    }

    private void displayDetails() {
        tvLoanAmount.setText(String.format("%,.0f VND", currentRequest.getAmount()));
        tvIncome.setText(String.format("%,.0f VND", currentRequest.getIncome()));
        tvTerm.setText(currentRequest.getTermMonths() + " tháng");
        tvPurpose.setText(currentRequest.getPurpose());

        // Load Customer Name
        db.collection("users").document(currentRequest.getUserId()).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        customerName = doc.getString("fullName");
                        tvCustomerName.setText("Tên: " + customerName);
                        // Mock Credit Score
                        tvCustomerScore.setText("Điểm tín dụng (Giả lập): " + (currentRequest.getIncome() > 10000000 ? "Tốt (750)" : "Khá (650)"));
                    }
                });
    }

    private void confirmApprove() {
        new AlertDialog.Builder(this)
                .setTitle("Xác nhận duyệt")
                .setMessage("Bạn có chắc chắn muốn duyệt khoản vay này? Tiền sẽ được giải ngân vào tài khoản thanh toán của khách hàng.")
                .setPositiveButton("Duyệt", (dialog, which) -> executeApproval())
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void confirmReject() {
        new AlertDialog.Builder(this)
                .setTitle("Xác nhận từ chối")
                .setMessage("Bạn có chắc chắn muốn từ chối khoản vay này?")
                .setPositiveButton("Từ chối", (dialog, which) -> executeRejection())
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void executeApproval() {
        // 1. Find Customer's Checking Account
        db.collection("accounts")
                .whereEqualTo("userId", currentRequest.getUserId())
                .whereEqualTo("accountType", "CHECKING")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        DocumentSnapshot checkingDoc = querySnapshot.getDocuments().get(0);
                        BankAccount checkingAccount = checkingDoc.toObject(BankAccount.class);
                        
                        // Perform Batch Write
                        com.google.firebase.firestore.WriteBatch batch = db.batch();

                        // A. Create Loan Account
                        BankAccount loanAccount = new BankAccount();
                        String loanId = UUID.randomUUID().toString();
                        loanAccount.setAccountId(loanId);
                        loanAccount.setUserId(currentRequest.getUserId());
                        loanAccount.setAccountNumber("LN" + System.currentTimeMillis());
                        loanAccount.setAccountType(AccountType.MORTGAGE);
                        loanAccount.setBalance(currentRequest.getAmount()); // Outstanding Debt
                        loanAccount.setCurrency("VND");
                        loanAccount.setActive(true);
                        loanAccount.setCreatedAt(new Date());
                        loanAccount.setTermMonths(currentRequest.getTermMonths());
                        loanAccount.setInterestRate(12.0); // Default Loan Rate 12%
                        
                        // Calculated Monthly Payment (Amortization or Simple? Simple for now: Interest + Principal/Term)
                        double monthlyPrincipal = currentRequest.getAmount() / currentRequest.getTermMonths();
                        double monthlyInterest = currentRequest.getAmount() * (12.0 / 100) / 12;
                        loanAccount.setMonthlyPayment(monthlyPrincipal + monthlyInterest);

                        // Maturity Date
                        java.util.Calendar cal = java.util.Calendar.getInstance();
                        cal.add(java.util.Calendar.MONTH, currentRequest.getTermMonths());
                        loanAccount.setMaturityDate(cal.getTime());

                        batch.set(db.collection("accounts").document(loanId), loanAccount);

                        // B. Disburse to Checking
                        double newCheckingBalance = checkingAccount.getBalance() + currentRequest.getAmount();
                        batch.update(checkingDoc.getReference(), "balance", newCheckingBalance);

                        // C. Update Request Status
                        batch.update(db.collection("loan_requests").document(requestId), "status", "APPROVED");

                        // Execute
                        batch.commit().addOnSuccessListener(aVoid -> {
                            // Send notification to customer
                            com.kiennguyen.vinabank.utils.NotificationHelper.sendNotification(
                                    currentRequest.getUserId(),
                                    "Khoản vay đã được duyệt",
                                    String.format("Khoản vay %,.0f VND của bạn đã được duyệt và giải ngân vào tài khoản thanh toán.", currentRequest.getAmount()),
                                    "SYSTEM",
                                    requestId,
                                    null
                            );
                            
                            // Send transaction notification for disbursement
                            com.kiennguyen.vinabank.utils.NotificationHelper.sendTransactionNotification(
                                    currentRequest.getUserId(),
                                    currentRequest.getAmount(),
                                    "LOAN_DISBURSEMENT",
                                    true,
                                    "Giải ngân khoản vay " + requestId
                            );

                            Toast.makeText(this, "Duyệt thành công! Đã giải ngân.", Toast.LENGTH_LONG).show();
                            finish();
                        }).addOnFailureListener(e -> {
                            Toast.makeText(this, "Lỗi thực hiện: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        });

                    } else {
                        Toast.makeText(this, "Khách hàng không có tài khoản thanh toán để giải ngân.", Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void executeRejection() {
        db.collection("loan_requests").document(requestId)
                .update("status", "REJECTED")
                .addOnSuccessListener(aVoid -> {
                    // Send notification to customer
                    com.kiennguyen.vinabank.utils.NotificationHelper.sendNotification(
                            currentRequest.getUserId(),
                            "Hồ sơ vay bị từ chối",
                            "Rất tiếc, hồ sơ đăng ký vay của bạn đã bị từ chối sau khi xem xét.",
                            "SYSTEM",
                            requestId,
                            null
                    );
                    Toast.makeText(this, "Đã từ chối hồ sơ.", Toast.LENGTH_SHORT).show();
                    finish();
                });
    }
}
