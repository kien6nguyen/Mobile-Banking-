package com.kiennguyen.vinabank.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.kiennguyen.vinabank.viewmodels.TransferViewModel;
import com.kiennguyen.vinabank.activities.OTPVerificationActivity;
import com.kiennguyen.vinabank.activities.TransactionHistoryActivity;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.cardview.widget.CardView;

import com.google.android.material.textfield.TextInputEditText;
import com.kiennguyen.vinabank.R;
import com.google.firebase.firestore.FirebaseFirestore;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.viewmodels.AccountViewModel;
import com.kiennguyen.vinabank.activities.PinVerificationActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class BillPaymentActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TextView tvTitle;
    private android.widget.AutoCompleteTextView spinnerProvider;
    private TextInputEditText etCustomerCode;
    private Button btnCheckBill;
    
    private View cardBillDetails;
    private TextView tvCustomerName, tvAddress, tvPeriod, tvAmount;
    
    private LinearLayout layoutPayment;
    private android.widget.AutoCompleteTextView spinnerSourceAccount;
    private TextView tvBalance;
    private Button btnPay;
    private ActivityResultLauncher<Intent> pinVerificationLauncher;
    private String savedPin;

    private String billType;
    private AccountViewModel accountViewModel;
    private List<BankAccount> userAccounts = new ArrayList<>();
    private BankAccount selectedAccount;
    private TransferViewModel transferViewModel;
    
    private double currentBillAmount = 0;
    private java.util.Map<String, BillSeed> billSeeds = new java.util.HashMap<>();

    private static class BillSeed {
        String name;
        String address;
        String period;
        double amount;
        boolean isPaid;

        BillSeed(String name, String address, String period, double amount, boolean isPaid) {
            this.name = name;
            this.address = address;
            this.period = period;
            this.amount = amount;
            this.isPaid = isPaid;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bill_payment);
        
        billType = getIntent().getStringExtra("bill_type");
        if (billType == null) billType = "ELECTRICITY";

        initViews();
        setupProviderSpinner();
        setupViewModels();
        setupLaunchers();
        setupListeners();
        seedBillData();
        loadUserPin();
    }

    private void seedBillData() {
        billSeeds.put("EVN123", new BillSeed("NGUYEN VAN AN", "123 Giải Phóng, Hai Bà Trưng, Hà Nội", "11/2025", 450000, false));
        billSeeds.put("EVN456", new BillSeed("TRAN THI BINH", "456 Lê Lợi, Quận 1, TP.HCM", "11/2025", 820000, true));
        billSeeds.put("WAT123", new BillSeed("LE VAN CUONG", "789 Cách Mạng Tháng 8, Tân Bình, TP.HCM", "Quý 4/2025", 150000, false));
        billSeeds.put("NET789", new BillSeed("PHAM MINH DUC", "12 Đội Cấn, Ba Đình, Hà Nội", "12/2025", 275000, false));
    }

    private void setupLaunchers() {
        pinVerificationLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        executeFinalPayment();
                    }
                }
        );
    }

    private void loadUserPin() {
        com.google.firebase.auth.FirebaseAuth auth = com.google.firebase.auth.FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            FirebaseFirestore.getInstance().collection("users").document(auth.getCurrentUser().getUid())
                    .get().addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            savedPin = doc.getString("transactionPin");
                        }
                    });
        }
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        tvTitle = findViewById(R.id.tvTitle);
        spinnerProvider = findViewById(R.id.spinnerProvider);
        etCustomerCode = findViewById(R.id.etCustomerCode);
        btnCheckBill = findViewById(R.id.btnCheckBill);
        
        cardBillDetails = findViewById(R.id.cardBillDetails);
        tvCustomerName = findViewById(R.id.tvCustomerName);
        tvAddress = findViewById(R.id.tvAddress);
        tvPeriod = findViewById(R.id.tvPeriod);
        tvAmount = findViewById(R.id.tvAmount);
        
        layoutPayment = findViewById(R.id.layoutPayment);
        spinnerSourceAccount = findViewById(R.id.spinnerSourceAccount);
        tvBalance = findViewById(R.id.tvBalance);
        btnPay = findViewById(R.id.btnPay);
        
        updateTitle();
    }

    private void updateTitle() {
        switch (billType) {
            case "ELECTRICITY": tvTitle.setText("Thanh Toán Tiền Điện"); break;
            case "WATER": tvTitle.setText("Thanh Toán Tiền Nước"); break;
            case "INTERNET": tvTitle.setText("Thanh Toán Internet"); break;
            default: tvTitle.setText("Thanh Toán Hóa Đơn"); break;
        }
    }

    private void setupProviderSpinner() {
        List<String> providers = new ArrayList<>();
        if ("ELECTRICITY".equals(billType)) {
            providers.add("EVN Hà Nội");
            providers.add("EVN TP.HCM");
            providers.add("EVN Miền Bắc");
        } else if ("WATER".equals(billType)) {
            providers.add("Nước sạch Hà Nội");
            providers.add("Sawaco TP.HCM");
            providers.add("Viwaco");
        } else {
            providers.add("Viettel Telecom");
            providers.add("VNPT");
            providers.add("FPT Telecom");
        }
        
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, providers);
        spinnerProvider.setAdapter(adapter);
        
        // Auto-select first provider for convenience
        if (!providers.isEmpty()) {
            spinnerProvider.setText(providers.get(0), false);
        }
    }

    private void setupViewModels() {
        accountViewModel = new ViewModelProvider(this).get(AccountViewModel.class);
        transferViewModel = new ViewModelProvider(this).get(TransferViewModel.class);
        
        com.google.firebase.auth.FirebaseAuth auth = com.google.firebase.auth.FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
             accountViewModel.loadUserAccounts(auth.getCurrentUser().getUid());
        }
        
        accountViewModel.getUserAccounts().observe(this, accounts -> {
            if (accounts != null && !accounts.isEmpty()) {
                userAccounts.clear();
                for (BankAccount acc : accounts) {
                    if (acc.getAccountType() == com.kiennguyen.vinabank.models.AccountType.CHECKING) {
                        userAccounts.add(acc);
                    }
                }
                
                if (!userAccounts.isEmpty()) {
                    selectedAccount = userAccounts.get(0);
                    tvBalance.setText("Tài khoản nguồn: " + selectedAccount.getAccountNumber() + " | Số dư: " + String.format("%,.0f VND", selectedAccount.getBalance()));
                }
            }
        });

        transferViewModel.getTransferResult().observe(this, result -> {
            if (result != null) {
                if (result) {
                    Intent intent = new Intent(this, TransactionSuccessActivity.class);
                    intent.putExtra("amount", currentBillAmount);
                    intent.putExtra("from_account", selectedAccount.getAccountNumber());
                    intent.putExtra("to_account", spinnerProvider.getText().toString());
                    intent.putExtra("description", "Thanh toan " + billType + " - " + etCustomerCode.getText().toString());
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    startActivity(intent);
                    finish();
                } else {
                    Toast.makeText(this, "Giao dịch thất bại. Vui lòng thử lại.", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void setupAccountSpinner() {
        List<String> accountNames = new ArrayList<>();
        for (BankAccount acc : userAccounts) {
            accountNames.add(acc.getAccountNumber() + " (" + String.format("%,.0f", acc.getBalance()) + ")");
        }
        
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, accountNames);
        spinnerSourceAccount.setAdapter(adapter);
        
        spinnerSourceAccount.setOnItemClickListener((parent, view, position, id) -> {
            if (position < userAccounts.size()) {
                selectedAccount = userAccounts.get(position);
                tvBalance.setText("Số dư: " + String.format("%,.0f VND", selectedAccount.getBalance()));
            }
        });
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        
        btnCheckBill.setOnClickListener(v -> {
            String code = etCustomerCode.getText().toString();
            if (code.isEmpty()) {
                etCustomerCode.setError("Vui lòng nhập mã");
                return;
            }
            
            // Mock API Check
            performMockBillCheck(code);
        });
        
        btnPay.setOnClickListener(v -> {
            if (selectedAccount == null) {
                Toast.makeText(this, "Vui lòng chọn tài khoản", Toast.LENGTH_SHORT).show();
                return;
            }
            if (selectedAccount.getBalance() < currentBillAmount) {
                Toast.makeText(this, "Số dư không đủ", Toast.LENGTH_SHORT).show();
                return;
            }

            if (savedPin != null && !savedPin.isEmpty()) {
                Intent intent = new Intent(this, PinVerificationActivity.class);
                intent.putExtra("amount", currentBillAmount);
                pinVerificationLauncher.launch(intent);
            } else {
                showPaymentConfirmation();
            }
        });
    }

    private void showPaymentConfirmation() {
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Xác nhận thanh toán")
                .setMessage("Bạn có chắc chắn muốn thanh toán hóa đơn " + billType.toLowerCase() + " số tiền " + 
                        String.format("%,.0f VND", currentBillAmount) + "?")
                .setPositiveButton("THANH TOÁN", (dialog, which) -> proceedToOTP())
                .setNegativeButton("HỦY", null)
                .show();
    }

    private void executeFinalPayment() {
        if (selectedAccount == null) {
            Toast.makeText(this, "Không tìm thấy tài khoản để thanh toán", Toast.LENGTH_SHORT).show();
            return;
        }
        
        Toast.makeText(this, "Đang thực hiện thanh toán...", Toast.LENGTH_SHORT).show();
        transferViewModel.executeTransaction(
            selectedAccount.getAccountId(),
            "BILL_PROVIDER",
            currentBillAmount,
            "Thanh toan " + billType + " - " + etCustomerCode.getText().toString()
        );
    }

    private void proceedToOTP() {
        Intent intent = new Intent(this, OTPVerificationActivity.class);
        intent.putExtra("from_account_id", selectedAccount.getAccountId());
        intent.putExtra("amount", currentBillAmount);
        intent.putExtra("description", "Thanh toan " + billType + " - " + etCustomerCode.getText().toString());
        intent.putExtra("to_account_number", "BILL_PROVIDER"); 
        startActivity(intent);
    }
    
    private void performMockBillCheck(String code) {
        btnCheckBill.setEnabled(false);
        btnCheckBill.setText("Đang kiểm tra...");
        
        new android.os.Handler().postDelayed(() -> {
            btnCheckBill.setEnabled(true);
            btnCheckBill.setText("KIỂM TRA HÓA ĐƠN");
            
            BillSeed seed = billSeeds.get(code.toUpperCase());
            
            if (seed == null) {
                Toast.makeText(this, "Không tìm thấy thông tin khách hàng. Thử: EVN123, WAT123, NET789", Toast.LENGTH_LONG).show();
                cardBillDetails.setVisibility(View.GONE);
                layoutPayment.setVisibility(View.GONE);
            } else if (seed.isPaid) {
                Toast.makeText(this, "Hóa đơn này đã được thanh toán.", Toast.LENGTH_LONG).show();
                cardBillDetails.setVisibility(View.GONE);
                layoutPayment.setVisibility(View.GONE);
            } else {
                currentBillAmount = seed.amount;
                tvCustomerName.setText(seed.name);
                tvAddress.setText(seed.address);
                tvPeriod.setText(seed.period);
                tvAmount.setText(String.format("%,.0f VND", currentBillAmount));
                
                cardBillDetails.setVisibility(View.VISIBLE);
                layoutPayment.setVisibility(View.VISIBLE);
                
                // Scroll to bottom to show details
                new android.os.Handler().postDelayed(() -> {
                    androidx.core.widget.NestedScrollView scrollView = findViewById(R.id.scrollViewBill);
                    if (scrollView != null) {
                        scrollView.fullScroll(View.FOCUS_DOWN);
                    }
                }, 100);
            }
        }, 1200);
    }
}
