package com.kiennguyen.vinabank.activities;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.models.AccountType;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.viewmodels.AccountViewModel;
import com.kiennguyen.vinabank.viewmodels.CustomerViewModel;
import com.kiennguyen.vinabank.viewmodels.TransferViewModel;
import java.util.HashMap;
import java.util.Map;

public class MobileTopUpActivity extends AppCompatActivity {

    private ImageButton btnBack, btnContacts;
    private EditText etPhoneNumber;
    private TextView tvSourceAccountNumber, tvSourceBalance;
    private MaterialButton btnContinue;
    
    private AccountViewModel accountViewModel;
    private CustomerViewModel customerViewModel;
    private TransferViewModel transferViewModel;
    private BankAccount selectedAccount;
    
    private Map<View, String> providerMap = new HashMap<>();
    
    private View selectedProviderView;
    private View selectedAmountView;
    private int selectedAmount = 0;
    private String selectedProvider = "";
    private String savedPin;
    private ActivityResultLauncher<Intent> pinVerificationLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mobile_topup);

        initViews();
        setupProviders();
        setupAmounts();
        setupViewModels();
        setupLaunchers();
        setupListeners();
        loadUserPin();
    }

    private void loadUserPin() {
        String userId = FirebaseAuth.getInstance().getUid();
        if (userId != null) {
            FirebaseFirestore.getInstance().collection("users").document(userId)
                    .get().addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            savedPin = doc.getString("transactionPin");
                        }
                    });
        }
    }

    private void setupLaunchers() {
        pinVerificationLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        proceedToPayment();
                    }
                }
        );
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        btnContacts = findViewById(R.id.btnContacts);
        etPhoneNumber = findViewById(R.id.etPhoneNumber);
        tvSourceAccountNumber = findViewById(R.id.tvSourceAccountNumber);
        tvSourceBalance = findViewById(R.id.tvSourceBalance);
        btnContinue = findViewById(R.id.btnContinue);
    }

    private void setupProviders() {
        View viettel = findViewById(R.id.providerViettel);
        if (viettel != null) setupProviderItem(viettel, "Viettel", "Viettel");
        
        View mobifone = findViewById(R.id.providerMobifone);
        if (mobifone != null) setupProviderItem(mobifone, "Mobifone", "Mobifone");
        
        View vinaphone = findViewById(R.id.providerVinaphone);
        if (vinaphone != null) setupProviderItem(vinaphone, "Vinaphone", "Vinaphone");
        
        View vietnamobile = findViewById(R.id.providerVietnamobile);
        if (vietnamobile != null) setupProviderItem(vietnamobile, "Vietnamobile", "VNM");
    }

    private void setupProviderItem(View view, String name, String code) {
        TextView tvName = view.findViewById(R.id.tvProviderName);
        
        tvName.setText(name);
        
        view.setOnClickListener(v -> {
            if (selectedProviderView != null) {
                selectedProviderView.setSelected(false);
                updateProviderItemStyle(selectedProviderView, false);
            }
            selectedProviderView = v;
            selectedProvider = code;
            v.setSelected(true);
            updateProviderItemStyle(v, true);
        });
    }

    private void updateProviderItemStyle(View container, boolean isSelected) {
        TextView tvName = container.findViewById(R.id.tvProviderName);
        ImageView ivLogo = container.findViewById(R.id.ivProviderLogo);
        
        if (isSelected) {
            tvName.setTextColor(Color.WHITE);
            ivLogo.setColorFilter(Color.WHITE);
        } else {
            tvName.setTextColor(Color.parseColor("#334155"));
            ivLogo.setColorFilter(Color.parseColor("#183469"));
        }
    }

    private void setupAmounts() {
        View a10 = findViewById(R.id.amount10);
        if (a10 != null) setupAmountItem(a10, 10000);
        
        View a20 = findViewById(R.id.amount20);
        if (a20 != null) setupAmountItem(a20, 20000);
        
        View a30 = findViewById(R.id.amount30);
        if (a30 != null) setupAmountItem(a30, 30000);
        
        View a50 = findViewById(R.id.amount50);
        if (a50 != null) setupAmountItem(a50, 50000);
        
        View a100 = findViewById(R.id.amount100);
        if (a100 != null) setupAmountItem(a100, 100000);
    }

    private void setupAmountItem(View view, int amount) {
        TextView tvLabel = view.findViewById(R.id.tvAmountLabel);
        
        tvLabel.setText(String.format("%,d", amount));
        
        view.setOnClickListener(v -> {
            if (selectedAmountView != null) {
                selectedAmountView.setSelected(false);
                updateAmountItemStyle(selectedAmountView, false);
            }
            selectedAmountView = v;
            selectedAmount = amount;
            v.setSelected(true);
            updateAmountItemStyle(v, true);
        });
    }

    private void updateAmountItemStyle(View container, boolean isSelected) {
        TextView tvLabel = container.findViewById(R.id.tvAmountLabel);
        TextView tvCurrency = container.findViewById(R.id.tvCurrencyLabel);
        
        if (isSelected) {
            tvLabel.setTextColor(Color.WHITE);
            tvCurrency.setTextColor(Color.parseColor("#CBD5E1")); // Light grey/blue for white background
        } else {
            tvLabel.setTextColor(Color.parseColor("#183469"));
            tvCurrency.setTextColor(Color.parseColor("#64748B"));
        }
    }

    private void setupViewModels() {
        accountViewModel = new ViewModelProvider(this).get(AccountViewModel.class);
        customerViewModel = new ViewModelProvider(this).get(CustomerViewModel.class);
        transferViewModel = new ViewModelProvider(this).get(TransferViewModel.class);
        String userId = FirebaseAuth.getInstance().getUid();
        
        if (userId != null) {
            accountViewModel.getUserAccounts().observe(this, accounts -> {
                if (accounts != null && !accounts.isEmpty()) {
                    for (BankAccount acc : accounts) {
                        if (acc.getAccountType() == AccountType.CHECKING) {
                            selectedAccount = acc;
                            updateSourceAccountUI();
                            break;
                        }
                    }
                }
            });
            accountViewModel.loadUserAccounts(userId);

            customerViewModel.getPhoneNumber().observe(this, phone -> {
                if (phone != null && !phone.isEmpty()) {
                    etPhoneNumber.setText(phone);
                }
            });
            customerViewModel.loadUserData(userId);

            transferViewModel.getTransferResult().observe(this, result -> {
                btnContinue.setEnabled(true);
                if (result != null && result) {
                    showSuccessScreen();
                } else if (result != null) {
                    Toast.makeText(this, "Giao dịch thất bại. Vui lòng thử lại.", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void updateSourceAccountUI() {
        if (selectedAccount != null) {
            tvSourceAccountNumber.setText(selectedAccount.getAccountNumber());
            tvSourceBalance.setText("Số dư: " + String.format("%,.0f VND", selectedAccount.getBalance()));
        }
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        
        btnContacts.setOnClickListener(v -> {
            Toast.makeText(this, "Tính năng chọn từ danh bạ đang được phát triển", Toast.LENGTH_SHORT).show();
        });
        
        btnContinue.setOnClickListener(v -> {
            validateAndProceed();
        });
    }

    private void validateAndProceed() {
        String phone = etPhoneNumber.getText().toString().trim();
        if (phone.isEmpty() || phone.length() < 10) {
            Toast.makeText(this, "Vui lòng nhập số điện thoại hợp lệ", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (selectedProvider.isEmpty()) {
            Toast.makeText(this, "Vui lòng chọn nhà mạng", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (selectedAmount == 0) {
            Toast.makeText(this, "Vui lòng chọn mệnh giá", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (selectedAccount == null) {
            Toast.makeText(this, "Vui lòng chọn tài khoản nguồn", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedAccount.getBalance() < selectedAmount) {
            Toast.makeText(this, "Số dư không đủ để thực hiện giao dịch", Toast.LENGTH_SHORT).show();
            return;
        }

        if (savedPin != null && !savedPin.isEmpty()) {
            Intent intent = new Intent(this, PinVerificationActivity.class);
            intent.putExtra("amount", (double)selectedAmount);
            pinVerificationLauncher.launch(intent);
        } else {
            proceedToPayment();
        }
    }

    private void proceedToPayment() {
        btnContinue.setEnabled(false);
        Toast.makeText(this, "Đang xử lý giao dịch...", Toast.LENGTH_SHORT).show();
        
        transferViewModel.executeTransaction(
            selectedAccount.getAccountId(),
            "BILL_PROVIDER",
            (double)selectedAmount,
            "Nạp tiền điện thoại " + selectedProvider + " cho số " + etPhoneNumber.getText().toString()
        );
    }

    private void showSuccessScreen() {
        Intent intent = new Intent(this, TransactionSuccessActivity.class);
        intent.putExtra("amount", (double)selectedAmount);
        intent.putExtra("from_account", selectedAccount != null ? selectedAccount.getAccountNumber() : "Tài khoản thanh toán");
        intent.putExtra("to_account", "Nạp ĐT: " + etPhoneNumber.getText().toString() + " (" + selectedProvider + ")");
        intent.putExtra("description", "Nạp tiền điện thoại " + selectedProvider);
        intent.putExtra("timestamp", System.currentTimeMillis());
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
        finish();
    }
}

