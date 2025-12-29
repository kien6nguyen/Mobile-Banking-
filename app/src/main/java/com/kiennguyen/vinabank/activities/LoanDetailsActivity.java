package com.kiennguyen.vinabank.activities;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import android.content.DialogInterface;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.models.UserType;
import com.kiennguyen.vinabank.viewmodels.AccountViewModel;
import com.kiennguyen.vinabank.viewmodels.TransferViewModel;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

import com.kiennguyen.vinabank.models.Transaction;
import com.kiennguyen.vinabank.models.TransactionStatus;
import com.kiennguyen.vinabank.models.TransactionType;

public class LoanDetailsActivity extends AppCompatActivity {

    private TextView tvLoanAmount, tvInterestRate, tvTerm, tvAccountNumber, tvNextDueDate, tvMonthlyPayment;
    private Button btnPayLoan, btnEditRate, btnPayOffEarly;
    private ImageButton btnBack;

    private AccountViewModel viewModel;
    private TransferViewModel transferViewModel;
    private String accountId;
    private BankAccount currentAccount;
    private BankAccount checkingAccount; // For payment source

    private View layoutConfirmation;
    private TextView tvConfirmType, tvConfirmSource, tvConfirmTotal, tvConfirmDate;
    private Button btnConfirmPayment, btnCancelConfirmation;
    
    private double currentAmountToPay = 0;
    private boolean isEarlySettlement = false;
    private ActivityResultLauncher<Intent> pinLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_loan_details);

        accountId = getIntent().getStringExtra("account_id");
        if (accountId == null) {
            finish();
            return;
        }

        initViews();
        setupLaunchers();
        setupViewModel();
        checkUserRole();
    }

    private void initViews() {
        tvLoanAmount = findViewById(R.id.tvLoanAmount);
        tvInterestRate = findViewById(R.id.tvInterestRate);
        tvTerm = findViewById(R.id.tvTerm);
        tvAccountNumber = findViewById(R.id.tvAccountNumber);
        tvNextDueDate = findViewById(R.id.tvNextDueDate);
        tvMonthlyPayment = findViewById(R.id.tvMonthlyPayment);
        btnPayLoan = findViewById(R.id.btnPayLoan);
        btnEditRate = findViewById(R.id.btnEditRate);
        btnPayOffEarly = findViewById(R.id.btnPayOffEarly);
        btnBack = findViewById(R.id.btnBack);

        layoutConfirmation = findViewById(R.id.layoutConfirmation);
        tvConfirmType = findViewById(R.id.tvConfirmType);
        tvConfirmSource = findViewById(R.id.tvConfirmSource);
        tvConfirmTotal = findViewById(R.id.tvConfirmTotal);
        tvConfirmDate = findViewById(R.id.tvConfirmDate);
        btnConfirmPayment = findViewById(R.id.btnConfirmPayment);
        btnCancelConfirmation = findViewById(R.id.btnCancelConfirmation);

        btnBack.setOnClickListener(v -> finish());
        btnPayLoan.setOnClickListener(v -> handlePayLoan());
        btnPayOffEarly.setOnClickListener(v -> handlePayOffEarly());
        btnEditRate.setOnClickListener(v -> showEditRateDialog());
        
        btnConfirmPayment.setOnClickListener(v -> confirmPayment());
        btnCancelConfirmation.setOnClickListener(v -> {
            showConfirmation(false);
        });
    }

    private void setupLaunchers() {
        pinLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        executeFinalPayment();
                    }
                }
        );
    }

    private void setupViewModel() {
        viewModel = new ViewModelProvider(this).get(AccountViewModel.class);
        transferViewModel = new ViewModelProvider(this).get(TransferViewModel.class);

        viewModel.loadAccount(accountId);
        viewModel.getCurrentAccount().observe(this, account -> {
            if (account != null) {
                currentAccount = account;
                updateUI();
            }
        });

        // Find a source checking account to pay from
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        viewModel.getUserAccounts().observe(this, accounts -> {
            if (accounts != null) {
                for (BankAccount acc : accounts) {
                    if (acc.getAccountType() == com.kiennguyen.vinabank.models.AccountType.CHECKING) {
                        checkingAccount = acc;
                        break;
                    }
                }
            }
        });
        viewModel.loadUserAccounts(userId);
        
        viewModel.getErrorMessage().observe(this, error -> {
           if (error != null) Toast.makeText(this, error, Toast.LENGTH_SHORT).show(); 
        });

        transferViewModel.getTransferResult().observe(this, success -> {
            if (success != null && success) {
                showSuccessScreen();
            }
        });
    }

    private void checkUserRole() {
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        FirebaseFirestore.getInstance().collection("users").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String type = documentSnapshot.getString("userType");
                        if (UserType.BANK_OFFICER.name().equals(type)) {
                            btnEditRate.setVisibility(View.VISIBLE);
                        }
                    }
                });
    }

    private void updateUI() {
        tvLoanAmount.setText(String.format("%,.0f VND", currentAccount.getBalance()));
        tvAccountNumber.setText(currentAccount.getAccountNumber());

        double rate = currentAccount.getInterestRate() != null ? currentAccount.getInterestRate() : 0.0;
        tvInterestRate.setText(rate + "%/năm");

        int term = currentAccount.getTermMonths() != null ? currentAccount.getTermMonths() : 0;
        tvTerm.setText(term + " tháng");

        Date nextDue = currentAccount.getNextDueDate();
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        
        if (nextDue != null) {
            tvNextDueDate.setText(sdf.format(nextDue));
        } else {
            tvNextDueDate.setText("N/A");
        }

        // Monthly Payment calculation
        double monthly = 0;
        if (currentAccount.getMonthlyPayment() != null && currentAccount.getMonthlyPayment() > 0) {
            monthly = currentAccount.getMonthlyPayment();
        } else if (term > 0) {
             double principalPart = currentAccount.getBalance() / term;
             double interestPart = currentAccount.getBalance() * (rate / 100) / 12;
             monthly = principalPart + interestPart;
        } else if (currentAccount.getBalance() > 0) {
            // Fallback: 5% of balance if term is missing
            monthly = currentAccount.getBalance() * 0.05;
        }

        currentAmountToPay = monthly;
        tvMonthlyPayment.setText(String.format("%,.0f VND", monthly));
    }

    private void handlePayLoan() {
        if (checkingAccount == null) {
            Toast.makeText(this, "Không tìm thấy tài khoản thanh toán để trả nợ!", Toast.LENGTH_SHORT).show();
            return;
        }

        Date now = new Date();
        Date nextDue = currentAccount.getNextDueDate();
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

        if (nextDue != null && now.before(nextDue)) {
            new AlertDialog.Builder(this)
                    .setTitle("Chưa đến kỳ hạn")
                    .setMessage("Khoản vay này chưa đến kỳ hạn thanh toán tiếp theo.\n\nNgày đến hạn: " + sdf.format(nextDue) + "\n\nBạn chỉ có thể thanh toán khi đã đến hoặc quá hạn.")
                    .setPositiveButton("Đã hiểu", null)
                    .show();
            return;
        }

        isEarlySettlement = false;
        showConfirmation(true);
    }

    private void handlePayOffEarly() {
        if (checkingAccount == null) {
            Toast.makeText(this, "Không tìm thấy tài khoản thanh toán!", Toast.LENGTH_SHORT).show();
            return;
        }

        isEarlySettlement = true;
        showConfirmation(true);
    }

    private void showConfirmation(boolean show) {
        if (show) {
            layoutConfirmation.setVisibility(View.VISIBLE);
            // Hide other cards if needed, or just scroll to it
            findViewById(R.id.btnPayLoan).setVisibility(View.GONE);
            findViewById(R.id.btnPayOffEarly).setVisibility(View.GONE);
            
            tvConfirmType.setText(isEarlySettlement ? "Tất toán sớm (Phí 2%)" : "Thanh toán kỳ hiện tại");
            tvConfirmSource.setText(checkingAccount.getAccountNumber());
            
            SimpleDateFormat sdfDate = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            tvConfirmDate.setText(sdfDate.format(new Date()));

            double total;
            if (isEarlySettlement) {
                double balance = currentAccount.getBalance();
                double fee = balance * 0.02;
                total = balance + fee;
            } else {
                total = currentAmountToPay;
            }
            tvConfirmTotal.setText(String.format("%,.0f VND", total));
            
            // Scroll to bottom
            findViewById(R.id.scrollViewLoan).post(() -> {
                ((androidx.core.widget.NestedScrollView)findViewById(R.id.scrollViewLoan)).fullScroll(View.FOCUS_DOWN);
            });
        } else {
            layoutConfirmation.setVisibility(View.GONE);
            findViewById(R.id.btnPayLoan).setVisibility(View.VISIBLE);
            findViewById(R.id.btnPayOffEarly).setVisibility(View.VISIBLE);
        }
    }

    private void confirmPayment() {
        Intent intent = new Intent(this, PinVerificationActivity.class);
        
        double total;
        if (isEarlySettlement) {
            double balance = currentAccount.getBalance();
            double fee = balance * 0.02;
            total = balance + fee;
        } else {
            total = currentAmountToPay;
        }
        
        intent.putExtra("amount", total);
        pinLauncher.launch(intent);
    }

    private void executeFinalPayment() {
        double total;
        String desc;
        if (isEarlySettlement) {
            double balance = currentAccount.getBalance();
            double fee = balance * 0.02;
            total = balance + fee;
            desc = "Tất toán sớm khoản vay " + currentAccount.getAccountNumber();
        } else {
            total = currentAmountToPay;
            desc = "Thanh toán kỳ khoản vay " + currentAccount.getAccountNumber();
        }

        if (checkingAccount.getBalance() < total) {
            Toast.makeText(this, "Số dư tài khoản nguồn không đủ!", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Đang xử lý giao dịch...", Toast.LENGTH_SHORT).show();
        performLoanPayment(total, desc);
    }

    private void performLoanPayment(double amount, String description) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        
        // 1. Get Borrower Name
        db.collection("users").document(currentAccount.getUserId()).get().addOnSuccessListener(userDoc -> {
            String fullName = userDoc.getString("fullName");
            
            db.runTransaction(transaction -> {
                // Read latest balances
                double latestCheckingBalance = transaction.get(db.collection("accounts").document(checkingAccount.getAccountId())).getDouble("balance");
                double latestLoanBalance = transaction.get(db.collection("accounts").document(currentAccount.getAccountId())).getDouble("balance");
                
                if (latestCheckingBalance < amount) {
                    throw new RuntimeException("Insufficient balance");
                }

                // 2. Update Checking Account
                transaction.update(db.collection("accounts").document(checkingAccount.getAccountId()), "balance", latestCheckingBalance - amount);
                
                // 3. Update Loan Account
                if (isEarlySettlement) {
                    // Prepayment fee is kept by bank, only 'balance' part reduces debt. 
                    // But usually, total is deducted and loan balance becomes 0.
                    transaction.update(db.collection("accounts").document(currentAccount.getAccountId()), "balance", 0.0);
                    transaction.update(db.collection("accounts").document(currentAccount.getAccountId()), "active", false);
                } else {
                    // For monthly: portion of amount is interest, but here we simplify: amount reduces balance
                    // In real banking, it would be principal reduction.
                    double newLoanBalance = Math.max(0, latestLoanBalance - amount);
                    transaction.update(db.collection("accounts").document(currentAccount.getAccountId()), "balance", newLoanBalance);
                    
                    // Update next due date if exists
                    Date currentDue = currentAccount.getNextDueDate();
                    if (currentDue != null) {
                        Calendar cal = Calendar.getInstance();
                        cal.setTime(currentDue);
                        cal.add(Calendar.MONTH, 1);
                        transaction.update(db.collection("accounts").document(currentAccount.getAccountId()), "nextDueDate", cal.getTime());
                    }
                }

                // 4. Create Transaction Record
                Transaction record = new Transaction();
                record.setTransactionId(UUID.randomUUID().toString());
                record.setFromAccountId(checkingAccount.getAccountId());
                record.setToAccountId(currentAccount.getAccountId());
                record.setFromUserId(checkingAccount.getUserId());
                record.setToUserId("SYSTEM"); // Loan payment goes to bank
                record.setFromAccountNumber(checkingAccount.getAccountNumber());
                record.setToAccountNumber(currentAccount.getAccountNumber());
                record.setFromAccountName(fullName);
                record.setToAccountName("Thanh toán vay - VinaBank");
                record.setAmount(amount);
                record.setCurrency("VND");
                record.setDescription(description);
                record.setTransactionType(TransactionType.BILL_PAYMENT);
                record.setStatus(TransactionStatus.COMPLETED);
                record.setCreatedAt(new Date());
                record.setCompletedAt(new Date());

                transaction.set(db.collection("transactions").document(record.getTransactionId()), record);
                
                return null;
            }).addOnSuccessListener(aVoid -> {
                showSuccessScreen();
            }).addOnFailureListener(e -> {
                Toast.makeText(this, "Lỗi giao dịch: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void showSuccessScreen() {
        Intent intent = new Intent(this, TransactionSuccessActivity.class);
        double total = isEarlySettlement ? currentAccount.getBalance() + (currentAccount.getBalance() * 0.02) : currentAmountToPay;
        intent.putExtra("amount", total);
        intent.putExtra("description", isEarlySettlement ? "Tất toán sớm khoản vay" : "Thanh toán kỳ khoản vay");
        intent.putExtra("transaction_id", "LOAN-" + System.currentTimeMillis());
        intent.putExtra("from_account", checkingAccount.getAccountNumber());
        intent.putExtra("to_account", currentAccount.getAccountNumber());
        startActivity(intent);
        finish();
    }

    private void showEditRateDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Sửa Lãi suất");

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setText(String.valueOf(currentAccount.getInterestRate()));
        builder.setView(input);

        builder.setPositiveButton("Lưu", (dialog, which) -> {
            String newRateStr = input.getText().toString();
            if (!TextUtils.isEmpty(newRateStr)) {
                double newRate = Double.parseDouble(newRateStr);
                viewModel.updateInterestRate(accountId, newRate);
                Toast.makeText(this, "Đang cập nhật...", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Hủy", (dialog, which) -> dialog.cancel());

        builder.show();
    }
}
