package com.kiennguyen.vinabank.activities;

import android.app.ProgressDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.databinding.ActivityCreateCustomerAccountBinding;
import com.kiennguyen.vinabank.models.AccountType;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.models.LoanRequest;
import com.kiennguyen.vinabank.models.Transaction;
import com.kiennguyen.vinabank.models.TransactionStatus;
import com.kiennguyen.vinabank.models.TransactionType;
import com.kiennguyen.vinabank.models.User;
import com.kiennguyen.vinabank.utils.CurrencyUtils;
import com.kiennguyen.vinabank.utils.EmailService;
import com.kiennguyen.vinabank.utils.NotificationHelper;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import androidx.activity.result.ActivityResultLauncher;

public class CreateCustomerAccountActivity extends AppCompatActivity {

    private ActivityCreateCustomerAccountBinding binding;
    private FirebaseFirestore db;
    private User foundUser;
    private String currentOtp;

    // Form State
    private AccountType selectedType = AccountType.SAVING;
    private double annualLoanRate = 12.0;
    private double rate1M = 3.5, rate3M = 4.0, rate6M = 5.0, rate12M = 6.5;

    private final ActivityResultLauncher<ScanOptions> qrScanLauncher = registerForActivityResult(new ScanContract(),
            result -> {
                if(result.getContents() != null) {
                    binding.etSearchQuery.setText(result.getContents());
                    searchCustomer();
                } else {
                    Toast.makeText(this, "Đã hủy quét", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCreateCustomerAccountBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();

        setupSpinners();
        setupListeners();
        fetchRates();
    }

    private void setupSpinners() {
        String[] terms = {"1 tháng", "3 tháng", "6 tháng", "1 năm", "2 năm", "5 năm"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.item_dropdown, terms);
        binding.spinnerLoanTerm.setAdapter(adapter);
        binding.spinnerLoanTerm.setText(terms[3], false); // Default 1 year
    }

    private void fetchRates() {
        // Savings Rates
        db.collection("app_settings").document("savings_rates").get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        rate1M = doc.getDouble("1M") != null ? doc.getDouble("1M") : 3.5;
                        rate3M = doc.getDouble("3M") != null ? doc.getDouble("3M") : 4.0;
                        rate6M = doc.getDouble("6M") != null ? doc.getDouble("6M") : 5.0;
                        rate12M = doc.getDouble("12M") != null ? doc.getDouble("12M") : 6.5;
                        updateSavingsRateLabels();
                        updateCalculations();
                    }
                });

        // Loan Rate
        db.collection("app_settings").document("loan_rates").get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Double r = doc.getDouble("default_rate");
                        if (r != null) {
                            annualLoanRate = r;
                            updateCalculations();
                        }
                    }
                });
    }

    private void updateSavingsRateLabels() {
        binding.rb1M.setText("1T\n(" + rate1M + "%)");
        binding.rb3M.setText("3T\n(" + rate3M + "%)");
        binding.rb6M.setText("6T\n(" + rate6M + "%)");
        binding.rb12M.setText("12T\n(" + rate12M + "%)");
    }

    private void setupListeners() {
        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnSearch.setOnClickListener(v -> searchCustomer());

        // QR Scan Listener
        binding.tilSearch.setEndIconOnClickListener(v -> {
            ScanOptions options = new ScanOptions();
            options.setDesiredBarcodeFormats(ScanOptions.QR_CODE);
            options.setPrompt("Quét mã QR khách hàng (STK/ID)");
            options.setCameraId(0);
            options.setBeepEnabled(true);
            options.setBarcodeImageEnabled(true);
            options.setCaptureActivity(PortraitCaptureActivity.class);
            qrScanLauncher.launch(options);
        });

        // Account Type Toggle
        binding.rgAccountType.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbTypeSaving) {
                selectedType = AccountType.SAVING;
                binding.layoutSavingsForm.setVisibility(View.VISIBLE);
                binding.layoutLoanForm.setVisibility(View.GONE);
            } else if (checkedId == R.id.rbTypeLoan) {
                selectedType = AccountType.MORTGAGE;
                binding.layoutSavingsForm.setVisibility(View.GONE);
                binding.layoutLoanForm.setVisibility(View.VISIBLE);
            }
            updateCalculations();
        });

        // Amount Formatting & Real-time Update
        binding.etAmount.addTextChangedListener(new TextWatcher() {
            private String current = "";
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!s.toString().equals(current)) {
                    binding.etAmount.removeTextChangedListener(this);
                    String clean = s.toString().replaceAll("[^\\d]", "");
                    if (!clean.isEmpty()) {
                        double parsed = Double.parseDouble(clean);
                        current = CurrencyUtils.formatCurrencyPlain(parsed);
                        binding.etAmount.setText(current);
                        binding.etAmount.setSelection(current.length());
                        binding.tvAmountWords.setText(CurrencyUtils.convertToVietnameseWords((long) parsed) + " đồng");
                        updateCalculations();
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

        binding.rgTermSavings.setOnCheckedChangeListener((group, checkedId) -> updateCalculations());
        binding.rgRepaymentLoan.setOnCheckedChangeListener((group, checkedId) -> updateCalculations());
        binding.spinnerLoanTerm.setOnItemClickListener((parent, view, position, id) -> updateCalculations());

        binding.btnSubmit.setOnClickListener(v -> handleSubmission());

        binding.btnConfirmOtp.setOnClickListener(v -> verifyOtp());
        binding.tvCancelOtp.setOnClickListener(v -> {
            binding.layoutOtpVerification.setVisibility(View.GONE);
            binding.layoutMain.setVisibility(View.VISIBLE);
        });
    }

    private void updateCalculations() {
        String amountStr = binding.etAmount.getText().toString().replaceAll("[^\\d]", "");
        if (TextUtils.isEmpty(amountStr)) return;
        double amount = Double.parseDouble(amountStr);

        if (selectedType == AccountType.SAVING) {
            double rate = getSelectedSavingsRate();
            int months = getSelectedSavingsTerm();
            double interest = amount * (rate / 100.0) * (months / 12.0);
            binding.tvInterestSaving.setText(CurrencyUtils.formatCurrency(interest));
        } else if (selectedType == AccountType.MORTGAGE) {
            int months = parseTermToMonths(binding.spinnerLoanTerm.getText().toString());
            if (months <= 0) return;

            if (binding.rgRepaymentLoan.getCheckedRadioButtonId() == R.id.rbReducing) {
                double principalPerMonth = amount / months;
                double interestFirstMonth = amount * (annualLoanRate / 100.0 / 12.0);
                binding.tvPaymentLoan.setText(CurrencyUtils.formatCurrency(principalPerMonth + interestFirstMonth));
            } else {
                // One time repayment at end
                double totalInterest = amount * (annualLoanRate / 100.0) * (months / 12.0);
                binding.tvPaymentLoan.setText(CurrencyUtils.formatCurrency(amount + totalInterest) + " (Cuối kỳ)");
            }
        }
    }

    private double getSelectedSavingsRate() {
        int id = binding.rgTermSavings.getCheckedRadioButtonId();
        if (id == R.id.rb1M) return rate1M;
        if (id == R.id.rb3M) return rate3M;
        if (id == R.id.rb6M) return rate6M;
        return rate12M;
    }

    private int getSelectedSavingsTerm() {
        int id = binding.rgTermSavings.getCheckedRadioButtonId();
        if (id == R.id.rb1M) return 1;
        if (id == R.id.rb3M) return 3;
        if (id == R.id.rb6M) return 6;
        return 12;
    }

    private int parseTermToMonths(String termText) {
        if (TextUtils.isEmpty(termText)) return 0;
        try {
            int value = Integer.parseInt(termText.replaceAll("[^\\d]", ""));
            if (termText.contains("năm")) return value * 12;
            return value;
        } catch (Exception e) { return 12; }
    }

    private void searchCustomer() {
        String query = binding.etSearchQuery.getText().toString().trim();
        if (TextUtils.isEmpty(query)) {
            Toast.makeText(this, "Vui lòng nhập thông tin tìm kiếm", Toast.LENGTH_SHORT).show();
            return;
        }

        ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("Đang tìm kiếm khách hàng...");
        pd.show();

        // 1. Search by Account Number?
        db.collection("accounts")
                .whereEqualTo("accountNumber", query)
                .get()
                .addOnSuccessListener(accountSnapshots -> {
                    if (!accountSnapshots.isEmpty()) {
                        String uid = accountSnapshots.getDocuments().get(0).getString("userId");
                        fetchUserById(uid, pd);
                    } else {
                        // 2. Search by Email
                        db.collection("users")
                                .whereEqualTo("email", query)
                                .get()
                                .addOnSuccessListener(emailSnapshots -> {
                                    if (!emailSnapshots.isEmpty()) {
                                        foundUser = emailSnapshots.getDocuments().get(0).toObject(User.class);
                                        pd.dismiss();
                                        showCustomerInfo();
                                    } else {
                                        // 3. Search by Phone
                                        db.collection("users")
                                                .whereEqualTo("phoneNumber", query)
                                                .get()
                                                .addOnSuccessListener(phoneSnapshots -> {
                                                    if (!phoneSnapshots.isEmpty()) {
                                                        foundUser = phoneSnapshots.getDocuments().get(0).toObject(User.class);
                                                        pd.dismiss();
                                                        showCustomerInfo();
                                                    } else {
                                                        // 4. Search by ID Number
                                                        db.collection("users")
                                                                .whereEqualTo("idNumber", query)
                                                                .get()
                                                                .addOnSuccessListener(idSnapshots -> {
                                                                    pd.dismiss();
                                                                    if (!idSnapshots.isEmpty()) {
                                                                        foundUser = idSnapshots.getDocuments().get(0).toObject(User.class);
                                                                        showCustomerInfo();
                                                                    } else {
                                                                        Toast.makeText(this, "Không tìm thấy khách hàng", Toast.LENGTH_SHORT).show();
                                                                        binding.cardCustomerProfile.setVisibility(View.GONE);
                                                                        binding.layoutAccountTypeSelection.setVisibility(View.GONE);
                                                                    }
                                                                });
                                                    }
                                                });
                                    }
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    pd.dismiss();
                    Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void fetchUserById(String uid, ProgressDialog pd) {
        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    pd.dismiss();
                    if (doc.exists()) {
                        foundUser = doc.toObject(User.class);
                        showCustomerInfo();
                    } else {
                        Toast.makeText(this, "Lỗi: Không tìm thấy hồ sơ người dùng", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    pd.dismiss();
                    Toast.makeText(this, "Lỗi fetch user: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void showCustomerInfo() {
        binding.cardCustomerProfile.setVisibility(View.VISIBLE);
        binding.layoutAccountTypeSelection.setVisibility(View.VISIBLE);
        binding.layoutSavingsForm.setVisibility(View.VISIBLE); // Default to Savings form
        binding.layoutLoanForm.setVisibility(View.GONE);
        binding.tvCustomerName.setText(foundUser.getFullName().toUpperCase());
        binding.tvCustomerEmail.setText(foundUser.getEmail());
        binding.tvCustomerStatus.setText(foundUser.isVerified() ? "E-KYC OK" : "CHƯA XÁC THỰC");
    }

    private void handleSubmission() {
        if (foundUser == null) return;

        String amountStr = binding.etAmount.getText().toString().replaceAll("[^\\d]", "");
        if (TextUtils.isEmpty(amountStr)) {
            binding.etAmount.setError("Vui lòng nhập số tiền");
            return;
        }

        double amount = Double.parseDouble(amountStr);
        if (amount < 50000) {
            binding.etAmount.setError("Số tiền tối thiểu 50.000 VND");
            return;
        }

        startOtpProcess(amount);
    }

    private void startOtpProcess(double amount) {
        // Generate 6-digit OTP
        int randomPin = (int) (Math.random() * 900000) + 100000;
        currentOtp = String.valueOf(randomPin);

        ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("Đang gửi mã OTP đến khách hàng...");
        pd.show();

        EmailService emailService = new EmailService();
        emailService.sendOtpEmail(foundUser.getEmail(), currentOtp, new EmailService.EmailCallback() {
            @Override
            public void onSuccess() {
                pd.dismiss();
                binding.layoutMain.setVisibility(View.GONE);
                binding.layoutOtpVerification.setVisibility(View.VISIBLE);
                binding.tvOtpMessage.setText("Mã OTP đã được gửi đến email: " + foundUser.getEmail());
            }

            @Override
            public void onFailure(String error) {
                pd.dismiss();
                Toast.makeText(CreateCustomerAccountActivity.this, "Lỗi gửi email: " + error + ". OTP Test: " + currentOtp, Toast.LENGTH_LONG).show();
                binding.layoutMain.setVisibility(View.GONE);
                binding.layoutOtpVerification.setVisibility(View.VISIBLE);
                binding.tvOtpMessage.setText("Lỗi gửi email. OTP test: " + currentOtp);
            }
        });
    }

    private void verifyOtp() {
        String input = binding.etOtp.getText().toString().trim();
        if (TextUtils.isEmpty(input)) {
            binding.etOtp.setError("Vui lòng nhập mã");
            return;
        }

        if (input.equals(currentOtp)) {
            binding.layoutOtpVerification.setVisibility(View.GONE);
            binding.layoutMain.setVisibility(View.VISIBLE);
            finalizeAccountCreation();
        } else {
            binding.etOtp.setError("Mã OTP sai");
        }
    }

    private void finalizeAccountCreation() {
        ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("Đang truy xuất thông tin tài khoản thanh toán...");
        pd.show();

        // 1. Find User's Checking Account first
        db.collection("accounts")
                .whereEqualTo("userId", foundUser.getUserId())
                .whereEqualTo("accountType", "CHECKING")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (querySnapshot.isEmpty()) {
                        pd.dismiss();
                        Toast.makeText(this, "Không tìm thấy tài khoản thanh toán của khách hàng!", Toast.LENGTH_LONG).show();
                        return;
                    }

                    DocumentSnapshot checkingDoc = querySnapshot.getDocuments().get(0);
                    BankAccount checkingAccount = checkingDoc.toObject(BankAccount.class);
                    
                    double amount = Double.parseDouble(binding.etAmount.getText().toString().replaceAll("[^\\d]", ""));
                    
                    if (selectedType == AccountType.SAVING) {
                        if (checkingAccount.getBalance() < amount) {
                            pd.dismiss();
                            Toast.makeText(this, "Số dư tài khoản thanh toán không đủ để mở sổ tiết kiệm!", Toast.LENGTH_LONG).show();
                            return;
                        }
                        executeSavingsCreation(checkingAccount, checkingDoc, amount, pd);
                    } else {
                        executeLoanCreation(checkingAccount, checkingDoc, amount, pd);
                    }
                })
                .addOnFailureListener(e -> {
                    pd.dismiss();
                    Toast.makeText(this, "Lỗi truy xuất tài khoản: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void executeSavingsCreation(BankAccount source, DocumentSnapshot sourceDoc, double amount, ProgressDialog pd) {
        pd.setMessage("Đang khởi tạo sổ tiết kiệm...");
        
        WriteBatch batch = db.batch();
        
        // A. Create Savings Account
        BankAccount savings = new BankAccount();
        String savingsId = UUID.randomUUID().toString();
        savings.setAccountId(savingsId);
        savings.setUserId(foundUser.getUserId());
        savings.setAccountNumber(generateAccountNumber(AccountType.SAVING));
        savings.setAccountType(AccountType.SAVING);
        savings.setBalance(amount);
        savings.setCurrency("VND");
        
        String customName = binding.etAccountName.getText().toString().trim();
        savings.setAccountName(customName.isEmpty() ? "Sổ Tiết Kiệm" : customName);
        
        savings.setInterestRate(getSelectedSavingsRate());
        savings.setTermMonths(getSelectedSavingsTerm());
        savings.setCreatedAt(new Date());
        savings.setActive(true);
        savings.setOriginAccountId(source.getAccountId());
        
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.MONTH, getSelectedSavingsTerm());
        savings.setMaturityDate(cal.getTime());

        batch.set(db.collection("accounts").document(savingsId), savings);

        // B. Update Checking Balance
        batch.update(sourceDoc.getReference(), "balance", source.getBalance() - amount);

        // C. Record Transaction
        Transaction trans = new Transaction();
        String transId = UUID.randomUUID().toString();
        trans.setTransactionId(transId);
        trans.setFromAccountId(source.getAccountId());
        trans.setToAccountId(savingsId);
        trans.setFromAccountNumber(source.getAccountNumber());
        trans.setToAccountNumber(savings.getAccountNumber());
        trans.setAmount(amount);
        trans.setTransactionType(TransactionType.TRANSFER); // Using TRANSFER for savings move
        trans.setStatus(TransactionStatus.COMPLETED);
        trans.setCreatedAt(new Date());
        trans.setDescription("Mở sổ tiết kiệm mới");
        trans.setFromUserId(foundUser.getUserId());
        trans.setToUserId(foundUser.getUserId());
        
        batch.set(db.collection("transactions").document(transId), trans);

        batch.commit().addOnSuccessListener(aVoid -> {
            pd.dismiss();
            NotificationHelper.sendNotification(foundUser.getUserId(), "Mở sổ tiết kiệm thành công", 
                    "Bạn vừa mở mới sổ tiết kiệm số " + savings.getAccountNumber() + " với số tiền " + CurrencyUtils.formatCurrency(amount), 
                    "SYSTEM", transId, null);
            Toast.makeText(this, "Đã mở sổ tiết kiệm thành công!", Toast.LENGTH_LONG).show();
            finish();
        }).addOnFailureListener(e -> {
            pd.dismiss();
            Toast.makeText(this, "Lỗi thực hiện: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

    private void executeLoanCreation(BankAccount target, DocumentSnapshot targetDoc, double amount, ProgressDialog pd) {
        pd.setMessage("Đang thực hiện giải ngân...");
        
        WriteBatch batch = db.batch();
        int months = parseTermToMonths(binding.spinnerLoanTerm.getText().toString());
        
        // A. Create Mortgage/Loan Account
        BankAccount loanAcc = new BankAccount();
        String loanAccId = UUID.randomUUID().toString();
        loanAcc.setAccountId(loanAccId);
        loanAcc.setUserId(foundUser.getUserId());
        loanAcc.setAccountNumber(generateAccountNumber(AccountType.MORTGAGE));
        loanAcc.setAccountType(AccountType.MORTGAGE);
        loanAcc.setBalance(amount); // Debt amount
        loanAcc.setCurrency("VND");
        
        String customName = binding.etAccountName.getText().toString().trim();
        loanAcc.setAccountName(customName.isEmpty() ? "Hợp Đồng Vay" : customName);
        
        loanAcc.setInterestRate(annualLoanRate);
        loanAcc.setTermMonths(months);
        loanAcc.setCreatedAt(new Date());
        loanAcc.setActive(true);
        
        // Maturity
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.MONTH, months);
        loanAcc.setMaturityDate(cal.getTime());
        
        // Calculate approx monthly payment
        double monthlyPrincipal = amount / months;
        double monthlyInterest = (amount * (annualLoanRate / 100)) / 12;
        loanAcc.setMonthlyPayment(monthlyPrincipal + monthlyInterest);

        batch.set(db.collection("accounts").document(loanAccId), loanAcc);

        // B. Disburse to Checking Account
        batch.update(targetDoc.getReference(), "balance", target.getBalance() + amount);

        // C. Record Loan Request (as Approved)
        Map<String, Object> req = new HashMap<>();
        String reqId = UUID.randomUUID().toString();
        req.put("userId", foundUser.getUserId());
        req.put("amount", amount);
        req.put("termMonths", months);
        req.put("interestRate", annualLoanRate);
        req.put("status", "APPROVED");
        req.put("repaymentMethod", binding.rgRepaymentLoan.getCheckedRadioButtonId() == R.id.rbReducing ? "REDUCING_BALANCE" : "ONE_TIME");
        req.put("createdAt", new Date());
        
        batch.set(db.collection("loan_requests").document(reqId), req);

        // D. Transaction
        Transaction trans = new Transaction();
        String transId = UUID.randomUUID().toString();
        trans.setTransactionId(transId);
        trans.setToAccountId(target.getAccountId());
        trans.setToAccountNumber(target.getAccountNumber());
        trans.setAmount(amount);
        trans.setTransactionType(TransactionType.DEPOSIT); // Disbursing is a deposit to user's checking
        trans.setStatus(TransactionStatus.COMPLETED);
        trans.setCreatedAt(new Date());
        trans.setDescription("Giải ngân khoản vay " + reqId);
        trans.setToUserId(foundUser.getUserId());

        batch.set(db.collection("transactions").document(transId), trans);

        batch.commit().addOnSuccessListener(aVoid -> {
            pd.dismiss();
            NotificationHelper.sendNotification(foundUser.getUserId(), "Giải ngân khoản vay", 
                    "Khoản vay " + CurrencyUtils.formatCurrency(amount) + " của bạn đã được giải ngân vào tài khoản thanh toán.", 
                    "SYSTEM", transId, null);
            Toast.makeText(this, "Đã giải ngân khoản vay thành công!", Toast.LENGTH_LONG).show();
            finish();
        }).addOnFailureListener(e -> {
            pd.dismiss();
            Toast.makeText(this, "Lỗi thực hiện: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

    private String generateAccountNumber(AccountType type) {
        String p = (type == AccountType.SAVING) ? "88" : (type == AccountType.MORTGAGE ? "99" : "11");
        return p + (System.currentTimeMillis() % 100000000);
    }
}
