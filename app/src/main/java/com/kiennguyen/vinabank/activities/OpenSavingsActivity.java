package com.kiennguyen.vinabank.activities;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.models.AccountType;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.utils.CurrencyUtils;
import com.kiennguyen.vinabank.viewmodels.AccountViewModel;

import java.util.Date;
import java.util.UUID;

public class OpenSavingsActivity extends AppCompatActivity {

    private TextInputEditText etSavingsName, etAmount, etNote;
    private RadioGroup rgTerm;
    private TextView tvAmountWords, tvInterestInfo;
    private MaterialAutoCompleteTextView spinnerPurpose;
    private Button btnConfirm;
    
    private AccountViewModel viewModel;
    private BankAccount checkingAccount;
    private String userId;

    private double currentRate = 5.0;
    private int currentTerm = 6;

    private double rate1M = 3.5;
    private double rate3M = 4.0;
    private double rate6M = 5.0;
    private double rate12M = 6.5;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_open_savings);
        
        initViews();
        
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        }

        setupViewModel();
        setupListeners();
        setupPurposeSpinner();
        fetchSavingsRates();
    }

    private void fetchSavingsRates() {
        com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("app_settings")
                .document("savings_rates")
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        rate1M = documentSnapshot.getDouble("1M") != null ? documentSnapshot.getDouble("1M") : 3.5;
                        rate3M = documentSnapshot.getDouble("3M") != null ? documentSnapshot.getDouble("3M") : 4.0;
                        rate6M = documentSnapshot.getDouble("6M") != null ? documentSnapshot.getDouble("6M") : 5.0;
                        rate12M = documentSnapshot.getDouble("12M") != null ? documentSnapshot.getDouble("12M") : 6.5;

                        
                        // Update UI labels
                        ((android.widget.RadioButton)findViewById(R.id.rb1M)).setText("1 Tháng\n(" + rate1M + "%/n)");
                        ((android.widget.RadioButton)findViewById(R.id.rb3M)).setText("3 Tháng\n(" + rate3M + "%/n)");
                        ((android.widget.RadioButton)findViewById(R.id.rb6M)).setText("6 Tháng\n(" + rate6M + "%/n)");
                        ((android.widget.RadioButton)findViewById(R.id.rb12M)).setText("12 Tháng\n(" + rate12M + "%/n)");
                        
                        updateCurrentSelection();
                        updateInterestCalculation();
                    } else {
                        // Document doesn't exist, create it with defaults for bank staff to edit later
                        java.util.Map<String, Object> defaults = new java.util.HashMap<>();
                        defaults.put("1M", 3.5);
                        defaults.put("3M", 4.0);
                        defaults.put("6M", 5.0);
                        defaults.put("12M", 6.5);

                        com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("app_settings")
                                .document("savings_rates").set(defaults);
                        
                        // Set standard text anyway
                        ((android.widget.RadioButton)findViewById(R.id.rb1M)).setText("1 Tháng\n(3.5%/n)");
                        ((android.widget.RadioButton)findViewById(R.id.rb3M)).setText("3 Tháng\n(4.0%/n)");
                        ((android.widget.RadioButton)findViewById(R.id.rb6M)).setText("6 Tháng\n(5.0%/n)");
                        ((android.widget.RadioButton)findViewById(R.id.rb12M)).setText("12 Tháng\n(6.5%/n)");
                    }
                });
    }

    private void updateCurrentSelection() {
        int checkedId = rgTerm.getCheckedRadioButtonId();
        if (checkedId == R.id.rb1M) {
            currentTerm = 1; currentRate = rate1M;
        } else if (checkedId == R.id.rb3M) {
            currentTerm = 3; currentRate = rate3M;
        } else if (checkedId == R.id.rb6M) {
            currentTerm = 6; currentRate = rate6M;
        } else if (checkedId == R.id.rb12M) {
            currentTerm = 12; currentRate = rate12M;
        }
    }

    private void initViews() {
        etSavingsName = findViewById(R.id.etSavingsName);
        etAmount = findViewById(R.id.etAmount);
        etNote = findViewById(R.id.etNote);
        rgTerm = findViewById(R.id.rgTerm);
        tvAmountWords = findViewById(R.id.tvAmountWords);
        tvInterestInfo = findViewById(R.id.tvInterestInfo);
        spinnerPurpose = findViewById(R.id.spinnerPurpose);
        btnConfirm = findViewById(R.id.btnConfirm);

        findViewById(R.id.toolbar).setOnClickListener(v -> finish());
    }

    private void setupPurposeSpinner() {
        String[] purposes = {
            "Tích lũy tài sản",
            "Mua nhà/Bất động sản",
            "Mua xe",
            "Giáo dục",
            "Nghỉ hưu",
            "Du lịch",
            "Kinh doanh",
            "Khác"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.item_dropdown, purposes);
        spinnerPurpose.setAdapter(adapter);
        // Set default
        spinnerPurpose.setText(purposes[0], false);
    }

    private void setupViewModel() {
        viewModel = new ViewModelProvider(this).get(AccountViewModel.class);
        viewModel.getUserAccounts().observe(this, accounts -> {
            if (accounts != null) {
                for (BankAccount acc : accounts) {
                    if (acc.getAccountType() == AccountType.CHECKING) {
                        checkingAccount = acc;
                        break;
                    }
                }
            }
        });
        
        if (userId != null) {
            viewModel.loadUserAccounts(userId);
        }
    }

    private void setupListeners() {
        // Amount Formatting & Words
        etAmount.addTextChangedListener(new TextWatcher() {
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
                        String formatted = CurrencyUtils.formatCurrencyPlain(parsed);

                        current = formatted;
                        etAmount.setText(formatted);
                        etAmount.setSelection(formatted.length());

                        tvAmountWords.setText(CurrencyUtils.convertToVietnameseWords((long) parsed) + " đồng");
                        updateInterestCalculation();
                    } else {
                        current = "";
                        etAmount.setText("");
                        tvAmountWords.setText("");
                        tvInterestInfo.setText("0 VND");
                    }

                    etAmount.addTextChangedListener(this);
                }
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Term Change
        rgTerm.setOnCheckedChangeListener((group, checkedId) -> {
            updateCurrentSelection();
            updateInterestCalculation();
        });

        // Confirm Button
        btnConfirm.setOnClickListener(v -> validateAndSubmit());
    }

    private void updateInterestCalculation() {
        String amountStr = etAmount.getText().toString().replaceAll("[^\\d]", "");
        if (TextUtils.isEmpty(amountStr)) return;

        double amount = Double.parseDouble(amountStr);
        // Interest = Amount * Rate/100 * Months/12
        double interest = amount * (currentRate / 100.0) * (currentTerm / 12.0);
        tvInterestInfo.setText(CurrencyUtils.formatCurrency(interest));
    }

    private void validateAndSubmit() {
        if (checkingAccount == null) {
            Toast.makeText(this, "Không tìm thấy tài khoản nguồn!", Toast.LENGTH_SHORT).show();
            return;
        }

        String name = etSavingsName.getText().toString().trim();
        String amountStr = etAmount.getText().toString().replaceAll("[^\\d]", "");
        String note = etNote.getText().toString().trim();
        String purpose = spinnerPurpose.getText().toString();

        if (TextUtils.isEmpty(name)) {
            etSavingsName.setError("Vui lòng đặt tên cho sổ");
            return;
        }

        if (TextUtils.isEmpty(amountStr)) {
            etAmount.setError("Vui lòng nhập số tiền");
            return;
        }

        double amount = Double.parseDouble(amountStr);
        if (amount < 1000000) { // Minimum 1 million for demo
            etAmount.setError("Số tiền gửi tối thiểu là 1.000.000 VND");
            return;
        }

        if (checkingAccount.getBalance() < amount) {
            Toast.makeText(this, "Số dư tài khoản nguồn không đủ!", Toast.LENGTH_SHORT).show();
            return;
        }

        openSavings(name, amount, currentTerm, currentRate, purpose, note);
    }

    private void openSavings(String name, double amount, int termMonths, double rate, String purpose, String note) {
        Toast.makeText(this, "Đang khởi tạo sổ tiết kiệm...", Toast.LENGTH_SHORT).show();
        btnConfirm.setEnabled(false);

        // Withdraw from source
        viewModel.withdraw(checkingAccount.getAccountId(), amount);
        
        // Create Savings Account
        BankAccount savings = new BankAccount();
        savings.setAccountId(UUID.randomUUID().toString());
        savings.setUserId(userId);
        savings.setAccountNumber("SV" + System.currentTimeMillis());
        savings.setAccountType(AccountType.SAVING);
        savings.setBalance(amount);
        savings.setCurrency("VND");
        savings.setAccountName(name);
        savings.setPurpose(purpose);
        savings.setNote(note);
        savings.setInterestRate(rate);
        savings.setTermMonths(termMonths);
        savings.setCreatedAt(new Date());
        savings.setActive(true);
        savings.setOriginAccountId(checkingAccount.getAccountId());
        
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.setTime(new Date());
        calendar.add(java.util.Calendar.MONTH, termMonths);
        savings.setMaturityDate(calendar.getTime());
        
        viewModel.createAccount(savings);
        
        Toast.makeText(this, "Mở sổ '" + name + "' thành công!", Toast.LENGTH_LONG).show();
        finish();
    }
}
