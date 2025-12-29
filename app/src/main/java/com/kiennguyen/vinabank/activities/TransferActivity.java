package com.kiennguyen.vinabank.activities;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.databinding.ActivityTransferBinding;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.viewmodels.TransferViewModel;
import com.google.android.material.tabs.TabLayout;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import android.text.Editable;
import android.text.TextWatcher;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.kiennguyen.vinabank.activities.PinVerificationActivity;

public class TransferActivity extends AppCompatActivity {

    private ActivityTransferBinding binding;
    private TransferViewModel viewModel;
    private List<BankAccount> userAccounts = new ArrayList<>();
    private BankAccount selectedFromAccount;
    private boolean isInternalTransfer = true;
    private ActivityResultLauncher<Intent> pinVerificationLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Sử dụng ViewBinding đúng cách
        binding = ActivityTransferBinding.inflate(getLayoutInflater());
        View view = binding.getRoot(); // Lấy root view
        setContentView(view); // Set content view

        viewModel = new ViewModelProvider(this).get(TransferViewModel.class);

        setupUI();
        setupLaunchers();
        observeViewModel();
        
        // Pre-fill if from QR Scan (Move after setupUI so listeners catch it)
        String qrAccount = getIntent().getStringExtra("TARGET_ACCOUNT_NUMBER");
        if (qrAccount != null) {
            binding.etToAccount.setText(qrAccount);
            if (isInternalTransfer && qrAccount.length() >= 8) {
                binding.tvTargetAccountName.setText("Đang kiểm tra...");
                viewModel.lookupTargetAccountName(qrAccount);
            }
        }

        loadUserAccounts();
        viewModel.loadUserPin();
    }

    private void setupLaunchers() {
        pinVerificationLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        // PIN verification successful, execute transaction directly
                        executeTransfer();
                    }
                }
        );
    }

    private void setupUI() {
        binding.btnBack.setOnClickListener(v -> finish());

        // Transfer Type Switcher
        binding.tabTransferType.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                isInternalTransfer = tab.getPosition() == 0;
                binding.layoutSelectBank.setVisibility(isInternalTransfer ? View.GONE : View.VISIBLE);
                
                if (isInternalTransfer) {
                    binding.tilToAccount.setHint("Số tài khoản nhận");
                    String accountNum = binding.etToAccount.getText().toString();
                    if (accountNum.length() >= 8) {
                        binding.tvTargetAccountName.setText("Đang kiểm tra...");
                        viewModel.lookupTargetAccountName(accountNum);
                    }
                } else {
                    binding.tilToAccount.setHint("Số thẻ hoặc số tài khoản");
                    binding.tvTargetAccountName.setText("Dịch vụ: Chuyển tiền nhanh Napas 247");
                    binding.tvTargetAccountName.setTextColor(getResources().getColor(R.color.gray));
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        setupBankSpinner();

        // Target Account Number Listener
        binding.etToAccount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (isInternalTransfer) {
                    if (s.length() >= 8) {
                        binding.tvTargetAccountName.setText("Đang kiểm tra...");
                        binding.tvTargetAccountName.setTextColor(android.graphics.Color.GRAY);
                        viewModel.lookupTargetAccountName(s.toString());
                    } else {
                        binding.tvTargetAccountName.setText("");
                    }
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Amount Listener for formatting and words
        binding.etAmount.addTextChangedListener(new TextWatcher() {
            private String current = "";

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!s.toString().equals(current)) {
                    binding.etAmount.removeTextChangedListener(this);

                    String cleanString = s.toString().replaceAll("[^\\d]", "");
                    if (!cleanString.isEmpty()) {
                        double parsed = Double.parseDouble(cleanString);
                        
                        // Format with thousands separator
                        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.getDefault());
                        symbols.setGroupingSeparator('.');
                        DecimalFormat formatter = new DecimalFormat("#,###", symbols);
                        String formatted = formatter.format(parsed);

                        current = formatted;
                        binding.etAmount.setText(formatted);
                        binding.etAmount.setSelection(formatted.length());

                        // Update words
                        binding.tvAmountWords.setText(convertToVietnameseWords((long) parsed) + " đồng");
                    } else {
                        current = "";
                        binding.etAmount.setText("");
                        binding.tvAmountWords.setText("");
                    }

                    binding.etAmount.addTextChangedListener(this);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.btnContinue.setOnClickListener(v -> {
            if (validateTransferForm()) {
                if (!isInternalTransfer) {
                    Toast.makeText(this, "Chức năng chuyển liên ngân hàng Napas đang bảo trì (Demo Only). Vui lòng dùng chuyển nội bộ.", Toast.LENGTH_LONG).show();
                    return;
                }

                String amountStr = binding.etAmount.getText().toString().replaceAll("[^\\d]", "");
                double amount = Double.parseDouble(amountStr);

                String savedPin = viewModel.getUserPin().getValue();
                if (savedPin != null && !savedPin.isEmpty()) {
                    Intent intent = new Intent(TransferActivity.this, PinVerificationActivity.class);
                    intent.putExtra("amount", amount);
                    pinVerificationLauncher.launch(intent);
                } else {
                    proceedToOTP();
                }
            }
        });
    }

    private void executeTransfer() {
        String toAccountNumber = binding.etToAccount.getText().toString();
        String amountStr = binding.etAmount.getText().toString().replaceAll("[^\\d]", "");
        String description = binding.etDescription.getText().toString();
        double amount = Double.parseDouble(amountStr);

        binding.btnContinue.setEnabled(false);
        Toast.makeText(this, "Đang thực hiện giao dịch...", Toast.LENGTH_SHORT).show();
        viewModel.executeTransaction(selectedFromAccount.getAccountId(), toAccountNumber, amount, description);
    }

    private void proceedToOTP() {
        String toAccountNumber = binding.etToAccount.getText().toString();
        String amountStr = binding.etAmount.getText().toString().replaceAll("[^\\d]", "");
        String description = binding.etDescription.getText().toString();

        double amount = Double.parseDouble(amountStr);

        // Generate OTP
        viewModel.generateTestOTP();
        
        // Log the OTP for development (since we might not have email configured correctly in all environments)
        // In real app, this sends to Gmail.
        
        // Chuyển sang màn hình xác nhận OTP
        Intent intent = new Intent(TransferActivity.this, OTPVerificationActivity.class);
        intent.putExtra("from_account_id", selectedFromAccount.getAccountId());
        intent.putExtra("to_account_number", toAccountNumber);
        intent.putExtra("amount", amount);
        intent.putExtra("description", description);
        startActivity(intent);
    }

    private void loadUserAccounts() {
        viewModel.loadUserAccounts();
    }

    private void observeViewModel() {
        viewModel.getUserAccounts().observe(this, accounts -> {
            if (accounts != null && !accounts.isEmpty()) {
                userAccounts = accounts;
                // Auto pick first checking account
                selectedFromAccount = accounts.get(0);
                updateSourceAccountUI();
            } else {
                binding.tvSourceAccountNumber.setText("Không tìm thấy tài khoản thanh toán");
            }
        });

        viewModel.getTransferResult().observe(this, result -> {
            binding.btnContinue.setEnabled(true);
            if (result != null) {
                if (result) {
                    String toAccountNumber = binding.etToAccount.getText().toString();
                    String amountStr = binding.etAmount.getText().toString().replaceAll("[^\\d]", "");
                    String description = binding.etDescription.getText().toString();
                    double amount = Double.parseDouble(amountStr);

                    Intent intent = new Intent(this, TransactionSuccessActivity.class);
                    intent.putExtra("amount", amount);
                    intent.putExtra("from_account", selectedFromAccount.getAccountNumber());
                    intent.putExtra("to_account", toAccountNumber);
                    intent.putExtra("description", description);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    startActivity(intent);
                    finish();
                } else {
                    Toast.makeText(this, "Giao dịch thất bại!", Toast.LENGTH_SHORT).show();
                }
            }
        });

        viewModel.getTargetAccountName().observe(this, name -> {
            if (name != null) {
                binding.tvTargetAccountName.setText("Tên người nhận: " + name);
                binding.tvTargetAccountName.setTextColor(android.graphics.Color.parseColor("#183469"));
            } else if (binding.etToAccount.getText().length() >= 8) {
                binding.tvTargetAccountName.setText("Trạng thái: Không tìm thấy tài khoản");
                binding.tvTargetAccountName.setTextColor(android.graphics.Color.RED);
            }
        });
    }

    private void updateSourceAccountUI() {
        if (selectedFromAccount != null) {
            binding.tvSourceAccountNumber.setText(selectedFromAccount.getAccountNumber());
            binding.tvAvailableBalance.setText(
                    String.format("%,.0f VND", selectedFromAccount.getBalance())
            );
        }
    }

    private boolean validateTransferForm() {
        if (selectedFromAccount == null) {
            Toast.makeText(this, "Không tìm thấy tài khoản nguồn", Toast.LENGTH_SHORT).show();
            return false;
        }

        String toAccount = binding.etToAccount.getText().toString();
        if (TextUtils.isEmpty(toAccount)) {
            binding.etToAccount.setError("Vui lòng nhập số tài khoản nhận");
            return false;
        }

        if (binding.tvTargetAccountName.getText().toString().equals("Không tìm thấy tài khoản")) {
            binding.etToAccount.setError("Tài khoản nhận không tồn tại");
            return false;
        }

        String amountStr = binding.etAmount.getText().toString().replaceAll("[^\\d]", "");
        if (TextUtils.isEmpty(amountStr)) {
            binding.etAmount.setError("Vui lòng nhập số tiền");
            return false;
        }

        double amount = Double.parseDouble(amountStr);
        if (amount <= 0) {
            binding.etAmount.setError("Số tiền phải lớn hơn 0");
            return false;
        }

        if (selectedFromAccount.getBalance() < amount) {
            binding.etAmount.setError("Số dư không đủ");
            return false;
        }

        return true;
    }

    private void setupBankSpinner() {
        String[] banks = {
            "Vietcombank (VCB)",
            "Techcombank (TCB)",
            "VietinBank (CTG)",
            "BIDV",
            "Agribank",
            "Military Bank (MB)",
            "VPBank",
            "ACB",
            "TPBank",
            "Sacombank"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.item_dropdown, banks);
        binding.spinnerBanks.setAdapter(adapter);
        binding.spinnerBanks.setText(banks[0], false);
    }

    // Tiện ích chuyển số thành chữ (Tiếng Việt)
    private String convertToVietnameseWords(long number) {
        if (number == 0) return "Không";
        String[] units = {"", "ngàn", "triệu", "tỷ", "ngàn tỷ", "triệu tỷ"};
        String[] digits = {"không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín"};
        
        StringBuilder result = new StringBuilder();
        int unitIndex = 0;
        
        while (number > 0) {
            int part = (int) (number % 1000);
            if (part > 0) {
                String partStr = formatThreeDigits(part, digits);
                result.insert(0, partStr + " " + units[unitIndex] + " ");
            }
            number /= 1000;
            unitIndex++;
        }
        
        String finalOutput = result.toString().trim().replaceAll("\\s+", " ");
        if (finalOutput.isEmpty()) return "";
        return finalOutput.substring(0, 1).toUpperCase() + finalOutput.substring(1);
    }

    private String formatThreeDigits(int number, String[] digits) {
        int h = number / 100;
        int t = (number % 100) / 10;
        int u = number % 10;
        
        StringBuilder sb = new StringBuilder();
        if (h > 0) {
            sb.append(digits[h]).append(" trăm ");
        }
        
        if (t > 1) {
            sb.append(digits[t]).append(" mươi ");
            if (u == 1) sb.append("mốt");
            else if (u == 5) sb.append("lăm");
            else if (u > 0) sb.append(digits[u]);
        } else if (t == 1) {
            sb.append("mười ");
            if (u == 5) sb.append("lăm");
            else if (u > 0) sb.append(digits[u]);
        } else if (h > 0 && u > 0) {
            sb.append("lẻ ").append(digits[u]);
        } else if (u > 0) {
            sb.append(digits[u]);
        }
        
        return sb.toString();
    }
}