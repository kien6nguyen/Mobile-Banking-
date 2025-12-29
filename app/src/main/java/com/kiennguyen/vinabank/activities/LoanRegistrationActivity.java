package com.kiennguyen.vinabank.activities;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.utils.CurrencyUtils;

import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class LoanRegistrationActivity extends AppCompatActivity {

    private TextInputEditText etLoanAmount, etIncome, etPurpose;
    private MaterialAutoCompleteTextView spinnerTerm;
    private TextView tvAmountWords, tvPrincipalMonthly, tvInterestMonthly, tvTotalMonthly;
    private TextView tvTotalPrincipalOneTime, tvTotalInterestOneTime, tvTermDisplayOneTime, tvGrandTotalOneTime;
    private TextView tvAppliedRateMonthly, tvAppliedRateOneTime, tvFirstDueDate, tvMaturityDate;
    private RadioGroup rgRepaymentMethod;
    private View cardMonthlyPayment, cardOneTimePayment;
    private Button btnSubmit, btnViewSchedule;
    private double annualInterestRate = 0.12; // Default

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_loan_registration);

        initViews();
        setupListeners();
    }

    private void initViews() {
        etLoanAmount = findViewById(R.id.etLoanAmount);
        etIncome = findViewById(R.id.etIncome);
        spinnerTerm = findViewById(R.id.spinnerTerm);
        etPurpose = findViewById(R.id.etPurpose);
        rgRepaymentMethod = findViewById(R.id.rgRepaymentMethod);
        tvAmountWords = findViewById(R.id.tvAmountWords);
        
        // Monthly Views
        tvPrincipalMonthly = findViewById(R.id.tvPrincipalMonthly);
        tvInterestMonthly = findViewById(R.id.tvInterestMonthly);
        tvTotalMonthly = findViewById(R.id.tvTotalMonthly);
        tvAppliedRateMonthly = findViewById(R.id.tvAppliedRateMonthly);
        tvFirstDueDate = findViewById(R.id.tvFirstDueDate);
        cardMonthlyPayment = findViewById(R.id.cardMonthlyPayment);

        // One-time Views
        tvTotalPrincipalOneTime = findViewById(R.id.tvTotalPrincipalOneTime);
        tvTotalInterestOneTime = findViewById(R.id.tvTotalInterestOneTime);
        tvTermDisplayOneTime = findViewById(R.id.tvTermDisplayOneTime);
        tvGrandTotalOneTime = findViewById(R.id.tvGrandTotalOneTime);
        tvAppliedRateOneTime = findViewById(R.id.tvAppliedRateOneTime);
        tvMaturityDate = findViewById(R.id.tvMaturityDate);
        cardOneTimePayment = findViewById(R.id.cardOneTimePayment);

        btnSubmit = findViewById(R.id.btnSubmit);
        btnViewSchedule = findViewById(R.id.btnViewSchedule);

        findViewById(R.id.toolbar).setOnClickListener(v -> finish());
        setupTermSpinner();
        fetchGlobalLoanRate();
    }

    private void setupTermSpinner() {
        String[] terms = {"1 tháng", "3 tháng", "6 tháng", "1 năm", "2 năm", "5 năm"};
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(this, R.layout.item_dropdown, terms);
        spinnerTerm.setAdapter(adapter);
        spinnerTerm.setOnItemClickListener((parent, view, position, id) -> calculateRepaymentInfo());
    }

    private void fetchGlobalLoanRate() {
        FirebaseFirestore.getInstance().collection("app_settings").document("loan_rates")
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Double rate = doc.getDouble("default_rate");
                        if (rate != null) {
                            annualInterestRate = rate / 100.0;
                            String rateStr = String.format(Locale.getDefault(), "%.1f%%/năm", rate);
                            tvAppliedRateMonthly.setText(rateStr);
                            tvAppliedRateOneTime.setText(rateStr);
                            calculateRepaymentInfo();
                        }
                    }
                });
    }

    private void setupListeners() {
        // Loan Amount Formatting
        etLoanAmount.addTextChangedListener(new TextWatcher() {
            private String current = "";
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!s.toString().equals(current)) {
                    etLoanAmount.removeTextChangedListener(this);
                    String cleanString = s.toString().replaceAll("[^\\d]", "");
                    if (!cleanString.isEmpty()) {
                        double parsed = Double.parseDouble(cleanString);
                        String formatted = CurrencyUtils.formatCurrencyPlain(parsed);
                        current = formatted;
                        etLoanAmount.setText(formatted);
                        etLoanAmount.setSelection(formatted.length());
                        tvAmountWords.setText(CurrencyUtils.convertToVietnameseWords((long) parsed) + " đồng");
                        calculateRepaymentInfo();
                    } else {
                        current = "";
                        etLoanAmount.setText("");
                        tvAmountWords.setText("");
                    }
                    etLoanAmount.addTextChangedListener(this);
                }
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Income Formatting
        etIncome.addTextChangedListener(new TextWatcher() {
            private String current = "";
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!s.toString().equals(current)) {
                    etIncome.removeTextChangedListener(this);
                    String cleanString = s.toString().replaceAll("[^\\d]", "");
                    if (!cleanString.isEmpty()) {
                        double parsed = Double.parseDouble(cleanString);
                        String formatted = CurrencyUtils.formatCurrencyPlain(parsed);
                        current = formatted;
                        etIncome.setText(formatted);
                        etIncome.setSelection(formatted.length());
                    } else {
                        current = "";
                        etIncome.setText("");
                    }
                    etIncome.addTextChangedListener(this);
                }
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });


        // Repayment Method Switch
        rgRepaymentMethod.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbMonthly) {
                cardMonthlyPayment.setVisibility(View.VISIBLE);
                cardOneTimePayment.setVisibility(View.GONE);
            } else {
                cardMonthlyPayment.setVisibility(View.GONE);
                cardOneTimePayment.setVisibility(View.VISIBLE);
            }
            calculateRepaymentInfo();
        });

        btnSubmit.setOnClickListener(v -> submitLoanApplication());
        btnViewSchedule.setOnClickListener(v -> showSchedule());
        
        // Initial Calculation
        calculateRepaymentInfo();
    }

    private void calculateRepaymentInfo() {
        String amountStr = etLoanAmount.getText().toString().replaceAll("[^\\d]", "");
        String termText = spinnerTerm.getText().toString();

        if (TextUtils.isEmpty(amountStr) || TextUtils.isEmpty(termText)) {
            return;
        }

        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        java.util.Calendar cal = java.util.Calendar.getInstance();
        
        // Calculate dates
        int months = parseTermToMonths(termText);
        
        // First due date (next month + 1 day)
        cal.add(java.util.Calendar.MONTH, 1);
        cal.add(java.util.Calendar.DAY_OF_MONTH, 1);
        tvFirstDueDate.setText(sdf.format(cal.getTime()));
        
        // Maturity date (reset and add months)
        cal = java.util.Calendar.getInstance();
        cal.add(java.util.Calendar.MONTH, months);
        tvMaturityDate.setText(sdf.format(cal.getTime()));
        if (months <= 0) return;
        double amount = Double.parseDouble(amountStr);

        if (rgRepaymentMethod.getCheckedRadioButtonId() == R.id.rbMonthly) {
            // Formula for Dư nợ giảm dần (Reducing Balance)
            double principalPerMonth = amount / months;
            double interestFirstMonth = amount * (annualInterestRate / 12.0);
            double totalFirstMonth = principalPerMonth + interestFirstMonth;

            tvPrincipalMonthly.setText(CurrencyUtils.formatCurrency(principalPerMonth));
            tvInterestMonthly.setText(CurrencyUtils.formatCurrency(interestFirstMonth));
            tvTotalMonthly.setText(CurrencyUtils.formatCurrency(totalFirstMonth));
        } else {
            // Formula for Trả cuối kỳ (Simple Interest, No monthly compounding)
            // Total Interest = Principal * Rate * (Months / 12)
            double totalInterest = amount * annualInterestRate * (months / 12.0);
            double grandTotal = amount + totalInterest;

            tvTotalPrincipalOneTime.setText(CurrencyUtils.formatCurrency(amount));
            tvTotalInterestOneTime.setText(CurrencyUtils.formatCurrency(totalInterest));
            tvTermDisplayOneTime.setText(termText);
            tvGrandTotalOneTime.setText(CurrencyUtils.formatCurrency(grandTotal));
        }
    }

    private void showSchedule() {
        String amountStr = etLoanAmount.getText().toString().replaceAll("[^\\d]", "");
        String termText = spinnerTerm.getText().toString();
        
        if (TextUtils.isEmpty(amountStr) || TextUtils.isEmpty(termText)) {
            Toast.makeText(this, "Vui lòng nhập số tiền và kỳ hạn", Toast.LENGTH_SHORT).show();
            return;
        }

        int months = parseTermToMonths(termText);
        android.content.Intent intent = new android.content.Intent(this, LoanScheduleActivity.class);
        intent.putExtra("amount", Double.parseDouble(amountStr));
        intent.putExtra("term", months);
        intent.putExtra("rate", annualInterestRate);
        startActivity(intent);
    }

    private void submitLoanApplication() {
        String amountStr = etLoanAmount.getText().toString().replaceAll("[^\\d]", "");
        String incomeStr = etIncome.getText().toString().replaceAll("[^\\d]", "");
        String termText = spinnerTerm.getText().toString();
        String purpose = etPurpose.getText().toString();

        if (TextUtils.isEmpty(amountStr) || TextUtils.isEmpty(incomeStr) || 
            TextUtils.isEmpty(termText) || TextUtils.isEmpty(purpose)) {
            Toast.makeText(this, "Vui lòng điền đầy đủ thông tin", Toast.LENGTH_SHORT).show();
            return;
        }

        double amount = Double.parseDouble(amountStr);
        double income = Double.parseDouble(incomeStr);
        int term = parseTermToMonths(termText);

        if (income < 5000000) {
            Toast.makeText(this, "Thu nhập tối thiểu yêu cầu là 5.000.000 VND", Toast.LENGTH_LONG).show();
            return;
        }

        btnSubmit.setEnabled(false);
        Toast.makeText(this, "Đang gửi hồ sơ...", Toast.LENGTH_SHORT).show();

        Map<String, Object> application = new HashMap<>();
        application.put("userId", FirebaseAuth.getInstance().getCurrentUser().getUid());
        application.put("amount", amount);
        application.put("income", income);
        application.put("termMonths", term);
        application.put("purpose", purpose);
        application.put("repaymentMethod", rgRepaymentMethod.getCheckedRadioButtonId() == R.id.rbMonthly ? "REDUCING_BALANCE" : "ONE_TIME");
        application.put("status", "PENDING");
        application.put("createdAt", new Date());

        FirebaseFirestore.getInstance().collection("loan_requests")
                .add(application)
                .addOnSuccessListener(documentReference -> {
                    com.kiennguyen.vinabank.utils.NotificationHelper.sendNotification(
                            FirebaseAuth.getInstance().getCurrentUser().getUid(),
                            "Đã nhận hồ sơ vay",
                            "Hồ sơ vay " + CurrencyUtils.formatCurrency(amount) + " của bạn đã được tiếp nhận và đang chờ duyệt.",
                            "SYSTEM",
                            documentReference.getId(),
                            null
                    );
                    showSuccessDialog();
                })
                .addOnFailureListener(e -> {
                    btnSubmit.setEnabled(true);
                    Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void showSuccessDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Đăng ký thành công")
                .setMessage("Hồ sơ vay của bạn đã được gửi. Nhân viên ngân hàng sẽ xem xét và phản hồi trong thời gian sớm nhất.")
                .setPositiveButton("Đóng", (dialog, which) -> finish())
                .setCancelable(false)
                .show();
    }

    private int parseTermToMonths(String termText) {
        if (TextUtils.isEmpty(termText)) return 0;
        try {
            int value = Integer.parseInt(termText.replaceAll("[^\\d]", ""));
            if (termText.contains("năm")) {
                return value * 12;
            }
            return value;
        } catch (Exception e) {
            return 12; // Default
        }
    }
}
