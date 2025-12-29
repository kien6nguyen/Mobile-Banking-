package com.kiennguyen.vinabank.activities;

import android.app.ProgressDialog;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import com.kiennguyen.vinabank.R;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.kiennguyen.vinabank.activities.PaymentWebViewActivity;
import com.kiennguyen.vinabank.models.Transaction;
import com.kiennguyen.vinabank.models.TransactionStatus;
import com.kiennguyen.vinabank.models.TransactionType;
import com.kiennguyen.vinabank.repositories.AccountRepository;
import com.kiennguyen.vinabank.repositories.TransactionRepository;
import com.kiennguyen.vinabank.services.PaymentService;
import com.kiennguyen.vinabank.services.VNPayService;

import java.util.Date;
import java.util.UUID;

public class DepositWithdrawActivity extends AppCompatActivity {

    private TextView tvTitle, tvAmountWords;
    private EditText etAmount;
    private RadioGroup rgPaymentMethod;
    private Button btnConfirm;
    private android.widget.ImageButton btnBack;

    private String accountId;
    private String operation; // "DEPOSIT" or "WITHDRAW"
    
    private AccountRepository accountRepository;
    private TransactionRepository transactionRepository;
    private VNPayService vnPayService;

    private ActivityResultLauncher<Intent> paymentLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_deposit_withdraw);

        // Initialize Payment Launcher
        paymentLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        String returnUrl = result.getData().getStringExtra(PaymentWebViewActivity.RESULT_RETURN_URL);
                        if (returnUrl != null) {
                            handlePaymentReturn(returnUrl);
                        }
                    } else {
                        Toast.makeText(this, "Giao dịch bị hủy", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        accountId = getIntent().getStringExtra("account_id");
        operation = getIntent().getStringExtra("operation");

        if (accountId == null || operation == null) {
            finish();
            return;
        }

        accountRepository = new AccountRepository();
        transactionRepository = new TransactionRepository();
        vnPayService = new VNPayService();

        initViews();
        setupUI();
        setupListeners();
    }

    private void initViews() {
        tvTitle = findViewById(R.id.tvTitle);
        etAmount = findViewById(R.id.etAmount);
        tvAmountWords = findViewById(R.id.tvAmountWords);
        rgPaymentMethod = findViewById(R.id.rgPaymentMethod);
        btnConfirm = findViewById(R.id.btnConfirm);
        btnBack = findViewById(R.id.btnBack);
    }

    private void setupUI() {
        if ("DEPOSIT".equals(operation)) {
            tvTitle.setText("Nạp Tiền vào Tài Khoản");
            btnConfirm.setText("Thanh toán & Nạp tiền");
        } else {
            tvTitle.setText("Rút Tiền từ Tài Khoản");
            btnConfirm.setText("Xác nhận Rút tiền");
            // Hide payment methods for withdraw, generally withdraw asks for bank info or ATM code
            // For simplicity in this project: "Withdraw to linked bank/wallet"
        }
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnConfirm.setOnClickListener(v -> processTransaction());

        // Amount Formatting & Words
        etAmount.addTextChangedListener(new android.text.TextWatcher() {
            private String current = "";
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!s.toString().equals(current)) {
                    etAmount.removeTextChangedListener(this);

                    String cleanString = s.toString().replaceAll("[^\\d]", "");
                    if (!cleanString.isEmpty()) {
                        double parsed = Double.parseDouble(cleanString);
                        String formatted = com.kiennguyen.vinabank.utils.CurrencyUtils.formatCurrencyPlain(parsed);

                        current = formatted;
                        etAmount.setText(formatted);
                        etAmount.setSelection(formatted.length());

                        tvAmountWords.setText(com.kiennguyen.vinabank.utils.CurrencyUtils.convertToVietnameseWords((long) parsed) + " đồng");
                    } else {
                        current = "";
                        etAmount.setText("");
                        tvAmountWords.setText("");
                    }

                    etAmount.addTextChangedListener(this);
                }
            }
            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });
    }

    private void processTransaction() {
        String amountStr = etAmount.getText().toString().replaceAll("[^\\d]", "");
        if (TextUtils.isEmpty(amountStr)) {
            etAmount.setError("Vui lòng nhập số tiền");
            return;
        }

        double amount = Double.parseDouble(amountStr);
        if (amount <= 0) {
            etAmount.setError("Số tiền phải lớn hơn 0");
            return;
        }

        if ("DEPOSIT".equals(operation)) {

            // Real Payment Gateway Flow
            initiateVNPayPayment(amount);
        } else {
            // Withdraw Flow
            performWithdrawal(amount);
        }
    }

    private void initiateVNPayPayment(double amount) {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Đang khởi tạo thanh toán VNPay...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        Transaction transaction = new Transaction();
        transaction.setTransactionId(UUID.randomUUID().toString());
        transaction.setAmount(amount);
        transaction.setDescription("Nap tien VinaBank");

        vnPayService.createPayment(transaction, new PaymentService.PaymentCallback() {
            @Override
            public void onPaymentUrlCreated(String paymentUrl) {
                progressDialog.dismiss();
                // Open WebView Activity with payment URL
                Intent intent = new Intent(DepositWithdrawActivity.this, PaymentWebViewActivity.class);
                intent.putExtra(PaymentWebViewActivity.EXTRA_PAYMENT_URL, paymentUrl);
                paymentLauncher.launch(intent);
            }

            @Override
            public void onPaymentSuccess(String transactionId, String paymentRef) {
                // Not used here
            }

            @Override
            public void onPaymentFailure(String error) {
                progressDialog.dismiss();
                Toast.makeText(DepositWithdrawActivity.this, "Lỗi khởi tạo: " + error, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onPaymentPending(String transactionId) {
                // Not used here
            }
        });
    }

    private void handlePaymentReturn(String returnUrl) {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Đang xác thực giao dịch...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        vnPayService.verifyPaymentFromUrl(returnUrl, new PaymentService.PaymentCallback() {
            @Override
            public void onPaymentSuccess(String transactionId, String paymentRef) {
                progressDialog.dismiss();
                String amountStr = etAmount.getText().toString().replaceAll("[^\\d]", "");
                performDeposit(Double.parseDouble(amountStr));
            }

            @Override
            public void onPaymentFailure(String errorMessage) {
                progressDialog.dismiss();
                new AlertDialog.Builder(DepositWithdrawActivity.this)
                        .setTitle("Giao dịch thất bại")
                        .setMessage(errorMessage)
                        .setPositiveButton("Đóng", null)
                        .show();
            }

            @Override
            public void onPaymentPending(String transactionId) {}
        });
    }



    private void performDeposit(double amount) {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Đang cập nhật số dư...");
        progressDialog.show();

        // 1. Update Balance
        accountRepository.getAccountById(accountId, new AccountRepository.AccountCallback() {
            @Override
            public void onSuccess(com.kiennguyen.vinabank.models.BankAccount account) {
                double newBalance = account.getBalance() + amount;
                
                // 2. Transact
                accountRepository.updateBalance(accountId, newBalance, new AccountRepository.AccountCallback() {
                    @Override
                    public void onSuccess(com.kiennguyen.vinabank.models.BankAccount updatedAccount) {
                        // 3. Save Transaction History
                        saveTransactionHistory(accountId, amount, TransactionType.DEPOSIT);
                        
                        // Send Notification
                        com.kiennguyen.vinabank.utils.NotificationHelper.sendTransactionNotification(
                                account.getUserId(), amount, "DEPOSIT", true, "Nạp tiền qua VNPay"
                        );
                        
                        progressDialog.dismiss();
                        showSuccessDialog("Nạp tiền thành công!\nSố dư mới: " + String.format("%,.0f VND", newBalance));
                    }

                    @Override
                    public void onFailure(String error) {
                        progressDialog.dismiss();
                        Toast.makeText(DepositWithdrawActivity.this, "Lỗi cập nhật: " + error, Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onFailure(String error) {
                progressDialog.dismiss();
                Toast.makeText(DepositWithdrawActivity.this, "Lỗi tìm tài khoản: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void performWithdrawal(double amount) {
        // Similar to Deposit but check balance first and subtract
         ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Đang xử lý rút tiền...");
        progressDialog.show();

        accountRepository.getAccountById(accountId, new AccountRepository.AccountCallback() {
            @Override
            public void onSuccess(com.kiennguyen.vinabank.models.BankAccount account) {
                if (account.getBalance() < amount) {
                    progressDialog.dismiss();
                    Toast.makeText(DepositWithdrawActivity.this, "Số dư không đủ!", Toast.LENGTH_LONG).show();
                    return;
                }

                double newBalance = account.getBalance() - amount;
                accountRepository.updateBalance(accountId, newBalance, new AccountRepository.AccountCallback() {
                    @Override
                    public void onSuccess(com.kiennguyen.vinabank.models.BankAccount updatedAccount) {
                        saveTransactionHistory(accountId, amount, TransactionType.WITHDRAWAL);
                        
                        // Send Notification
                        com.kiennguyen.vinabank.utils.NotificationHelper.sendTransactionNotification(
                                account.getUserId(), amount, "WITHDRAWAL", false, "Rút tiền mặt"
                        );
                        
                        progressDialog.dismiss();
                        showSuccessDialog("Rút tiền thành công!\nSố dư mới: " + String.format("%,.0f VND", newBalance));
                    }

                    @Override
                    public void onFailure(String error) {
                        progressDialog.dismiss();
                        Toast.makeText(DepositWithdrawActivity.this, "Lỗi: " + error, Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onFailure(String error) {
                progressDialog.dismiss();
                Toast.makeText(DepositWithdrawActivity.this, "Lỗi: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveTransactionHistory(String accountId, double amount, TransactionType type) {
        String userId = com.google.firebase.auth.FirebaseAuth.getInstance().getUid();
        Transaction transaction = new Transaction();
        transaction.setTransactionId(UUID.randomUUID().toString());
        
        if (type == TransactionType.DEPOSIT) {
            transaction.setFromAccountId("SYSTEM_VNPAY");
            transaction.setFromUserId("SYSTEM");
            transaction.setToAccountId(accountId);
            transaction.setToUserId(userId);
            transaction.setDescription("Nạp tiền qua VNPay");
        } else {
            transaction.setFromAccountId(accountId);
            transaction.setFromUserId(userId);
            transaction.setToAccountId("SYSTEM_WITHDRAW");
            transaction.setToUserId("SYSTEM");
            transaction.setDescription("Rút tiền mặt");
        }
        
        transaction.setAmount(amount);
        transaction.setTimestamp(new Date());
        transaction.setTransactionType(type);
        transaction.setStatus(TransactionStatus.COMPLETED);

        transactionRepository.createTransaction(transaction, new TransactionRepository.TransactionCallback() {
            @Override
            public void onSuccess(Transaction transaction) {
                // Logged
            }

            @Override
            public void onFailure(String error) {
                // Log fail
            }
        });
    }

    private void showSuccessDialog(String message) {
        new AlertDialog.Builder(this)
                .setTitle("Thành công")
                .setMessage(message)
                .setPositiveButton("OK", (dialog, which) -> finish())
                .setCancelable(false)
                .show();
    }
}
