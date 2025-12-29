package com.kiennguyen.vinabank.activities;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.models.AccountType;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.viewmodels.AccountViewModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SavingsDetailsActivity extends AppCompatActivity {

    private TextView tvBalance, tvInterestRate, tvTerm, tvAccountNumber, tvMaturityDate, tvProjectedInterest;
    private Button btnWithdraw;
    private ImageButton btnBack;

    private AccountViewModel viewModel;
    private String accountId;
    private BankAccount currentAccount;
    private BankAccount defaultChecking;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_savings_details);

        accountId = getIntent().getStringExtra("account_id");
        if (accountId == null) {
            finish();
            return;
        }

        initViews();
        setupViewModel();
    }

    private void initViews() {
        tvBalance = findViewById(R.id.tvBalance);
        tvInterestRate = findViewById(R.id.tvInterestRate);
        tvTerm = findViewById(R.id.tvTerm);
        tvAccountNumber = findViewById(R.id.tvAccountNumber);
        tvMaturityDate = findViewById(R.id.tvMaturityDate);
        tvProjectedInterest = findViewById(R.id.tvProjectedInterest);
        btnWithdraw = findViewById(R.id.btnWithdraw);
        btnBack = findViewById(R.id.btnBack);
        
        btnBack.setOnClickListener(v -> finish());
        btnWithdraw.setOnClickListener(v -> handleWithdraw());
    }

    private void setupViewModel() {
        viewModel = new ViewModelProvider(this).get(AccountViewModel.class);

        viewModel.loadAccount(accountId);
        viewModel.getCurrentAccount().observe(this, account -> {
            if (account != null) {
                currentAccount = account;
                updateUI();
                loadCheckingAccount(account.getUserId());
            }
        });
        
        checkUserRole();
    }
    
    private void checkUserRole() {
        String userId = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getUid();
        com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("users").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String type = documentSnapshot.getString("userType");
                        if (com.kiennguyen.vinabank.models.UserType.BANK_OFFICER.name().equals(type)) {
                            findViewById(R.id.btnEditRate).setVisibility(android.view.View.VISIBLE);
                        }
                    }
                });
    }

    private void loadCheckingAccount(String userId) {
        viewModel.getUserAccounts().observe(this, accounts -> {
            if (accounts != null) {
                for (BankAccount acc : accounts) {
                    if (acc.getAccountType() == AccountType.CHECKING) {
                        defaultChecking = acc;
                        break;
                    }
                }
            }
        });
        viewModel.loadUserAccounts(userId);
    }

    private void updateUI() {
        tvBalance.setText(String.format("%,.0f VND", currentAccount.getBalance()));
        tvAccountNumber.setText(currentAccount.getAccountNumber());

        double rate = currentAccount.getInterestRate() != null ? currentAccount.getInterestRate() : 0.0;
        tvInterestRate.setText(rate + "%/năm");

        int term = currentAccount.getTermMonths() != null ? currentAccount.getTermMonths() : 0;
        tvTerm.setText(term + " tháng");

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        Date maturity = currentAccount.getMaturityDate();
        if (maturity != null) {
            tvMaturityDate.setText(sdf.format(maturity));
        } else {
            tvMaturityDate.setText("N/A");
        }

        double projected = currentAccount.getBalance() * (rate / 100) * (term > 0 ? term / 12.0 : 0);
        tvProjectedInterest.setText(String.format("%,.0f VND", projected));
    }
    
    private void showEditRateDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Sửa Lãi suất");

        final android.widget.EditText input = new android.widget.EditText(this);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setText(String.valueOf(currentAccount.getInterestRate() != null ? currentAccount.getInterestRate() : 0));
        builder.setView(input);

        builder.setPositiveButton("Lưu", (dialog, which) -> {
            String newRateStr = input.getText().toString();
            if (!android.text.TextUtils.isEmpty(newRateStr)) {
                double newRate = Double.parseDouble(newRateStr);
                viewModel.updateInterestRate(accountId, newRate);
                Toast.makeText(this, "Đang cập nhật...", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Hủy", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    private void handleWithdraw() {
        if (defaultChecking == null) {
            Toast.makeText(this, "Không tìm thấy Tài khoản Thanh toán để nhận tiền.", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean isEarly = currentAccount.getMaturityDate() != null && new Date().before(currentAccount.getMaturityDate());

        String title = "Xác nhận Tất toán";
        String msg = isEarly 
            ? "CẢNH BÁO: Sổ chưa đến ngày đáo hạn. Nếu tất toán bây giờ, bạn chỉ nhận được lãi suất không kỳ hạn (0.1%/năm).\n\n"
            : "Xác nhận tất toán sổ tiết kiệm và nhận gốc lãi?\n\n";
        
        msg += "Số tiền gốc: " + String.format("%,.0f VND", currentAccount.getBalance()) + "\n"
            + "Nhận về tài khoản: " + defaultChecking.getAccountNumber();

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(msg)
                .setPositiveButton("TẤT TOÁN NGAY", (dialog, which) -> processWithdraw())
                .setNegativeButton("HỦY", null)
                .show();
    }

    private void processWithdraw() {
        double amount = currentAccount.getBalance();
        
        // 1. Chuyển tiền về tài khoản thanh toán
        viewModel.deposit(defaultChecking.getAccountId(), amount);

        // 2. Vô hiệu hóa/Xóa sổ tiết kiệm
        viewModel.deactivateAccount(currentAccount.getAccountId());

        Toast.makeText(this, "Tất toán thành công! Tiền đã được chuyển về tài khoản thanh toán.", Toast.LENGTH_LONG).show();
        finish();
    }

    // Removed handleDeposit and showDepositDialog as requested
}
