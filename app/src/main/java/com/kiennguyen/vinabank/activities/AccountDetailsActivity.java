package com.kiennguyen.vinabank.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.adapters.TransactionAdapter;
import com.kiennguyen.vinabank.models.AccountType;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.viewmodels.AccountViewModel;

public class AccountDetailsActivity extends AppCompatActivity {

    private TextView tvAccountNumber;
    private TextView tvAccountType;
    private TextView tvBalance;
    private TextView tvInterestRate;
    private TextView tvMonthlyProfit;
    private TextView tvMonthlyPayment;
    private Button btnDeposit;
    private Button btnWithdraw;
    private Button btnTransfer;
    private RecyclerView rvTransactions;
    private ProgressBar progressBar;

    private AccountViewModel viewModel;
    private TransactionAdapter transactionAdapter;
    private String accountId;
    private BankAccount currentAccount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_account_details);

        // Get account ID from intent
        accountId = getIntent().getStringExtra("account_id");
        if (accountId == null) {
            Toast.makeText(this, "Invalid account", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        setupViewModel();
        setupRecyclerView();
        setupListeners();
        loadAccountData();
    }

    private void initViews() {
        tvAccountNumber = findViewById(R.id.tvAccountNumber);
        tvAccountType = findViewById(R.id.tvAccountType);
        tvBalance = findViewById(R.id.tvBalance);
        tvInterestRate = findViewById(R.id.tvInterestRate);
        tvMonthlyProfit = findViewById(R.id.tvMonthlyProfit);
        tvMonthlyPayment = findViewById(R.id.tvMonthlyPayment);
        btnDeposit = findViewById(R.id.btnDeposit);
        btnWithdraw = findViewById(R.id.btnWithdraw);
        btnTransfer = findViewById(R.id.btnTransfer);
        rvTransactions = findViewById(R.id.rvTransactions);
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupViewModel() {
        viewModel = new ViewModelProvider(this).get(AccountViewModel.class);

        viewModel.getCurrentAccount().observe(this, account -> {
            if (account != null) {
                currentAccount = account;
                displayAccountInfo(account);
            }
        });

        viewModel.getTransactions().observe(this, transactions -> {
            if (transactions != null) {
                transactionAdapter.setTransactions(transactions);
            }
        });

        viewModel.getMonthlyProfit().observe(this, profit -> {
            if (profit != null) {
                tvMonthlyProfit.setVisibility(View.VISIBLE);
                tvMonthlyProfit.setText(String.format("Lợi nhuận/tháng: %,.0f VND", profit));
            }
        });

        viewModel.getMonthlyPayment().observe(this, payment -> {
            if (payment != null) {
                tvMonthlyPayment.setVisibility(View.VISIBLE);
                tvMonthlyPayment.setText(String.format("Thanh toán/tháng: %,.0f VND", payment));
            }
        });

        viewModel.getIsLoading().observe(this, isLoading -> {
            progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        });

        viewModel.getErrorMessage().observe(this, error -> {
            if (error != null && !error.isEmpty()) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupRecyclerView() {
        transactionAdapter = new TransactionAdapter();
        rvTransactions.setLayoutManager(new LinearLayoutManager(this));
        rvTransactions.setAdapter(transactionAdapter);
    }

    private void setupListeners() {
        btnDeposit.setOnClickListener(v -> {
            Intent intent = new Intent(this, DepositWithdrawActivity.class);
            intent.putExtra("account_id", accountId);
            intent.putExtra("operation", "DEPOSIT");
            startActivity(intent);
        });

        btnWithdraw.setOnClickListener(v -> {
            Intent intent = new Intent(this, DepositWithdrawActivity.class);
            intent.putExtra("account_id", accountId);
            intent.putExtra("operation", "WITHDRAW");
            startActivity(intent);
        });

        btnTransfer.setOnClickListener(v -> {
            Intent intent = new Intent(this, TransferActivity.class);
            intent.putExtra("from_account_id", accountId);
            startActivity(intent);
        });

        findViewById(R.id.btnShowQR).setOnClickListener(v -> {
            if (currentAccount != null) {
                Intent intent = new Intent(this, GenerateQRActivity.class);
                intent.putExtra("ACCOUNT_NUMBER", currentAccount.getAccountNumber());
                // We could pass name if we had it easily from user profile, but Account Number is key
                startActivity(intent);
            }
        });
    }

    private void loadAccountData() {
        viewModel.loadAccount(accountId);
        viewModel.loadTransactionHistory(accountId);
    }

    private void displayAccountInfo(BankAccount account) {
        tvAccountNumber.setText("STK: " + account.getAccountNumber());
        tvAccountType.setText(getAccountTypeName(account.getAccountType()));
        tvBalance.setText(String.format("%,.0f VND", account.getBalance()));

        // Show/hide fields based on account type
        if (account.getAccountType() == AccountType.SAVING && account.getInterestRate() != null) {
            tvInterestRate.setVisibility(View.VISIBLE);
            tvInterestRate.setText(String.format("Lãi suất: %.2f%%", account.getInterestRate()));
        } else {
            tvInterestRate.setVisibility(View.GONE);
        }
    }

    private String getAccountTypeName(AccountType type) {
        switch (type) {
            case CHECKING:
                return "Tài khoản thanh toán";
            case SAVING:
                return "Tài khoản tiết kiệm";
            case MORTGAGE:
                return "Tài khoản vay";
            default:
                return "Tài khoản";
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload data when returning to this activity
        loadAccountData();
    }
}
