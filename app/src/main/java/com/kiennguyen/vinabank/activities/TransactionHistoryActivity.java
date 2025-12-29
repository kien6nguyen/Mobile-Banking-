package com.kiennguyen.vinabank.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.adapters.TransactionAdapter;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.models.Transaction;
import com.kiennguyen.vinabank.viewmodels.AccountViewModel;

import java.util.ArrayList;
import java.util.List;

public class TransactionHistoryActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private SearchView searchView;
    private TextView tvSearchAmountWords; // Added declaration
    private RecyclerView rvTransactions;
    private ProgressBar progressBar;
    private LinearLayout layoutEmpty;

    private AccountViewModel accountViewModel;
    private TransactionAdapter adapter;
    private List<Transaction> allTransactions = new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_history);

        initViews();
        setupViewModel();
        setupRecyclerView();
        setupListeners();
        
        loadTransactionHistory(); // Renamed from loadUserAccounts
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        searchView = findViewById(R.id.searchView);
        tvSearchAmountWords = findViewById(R.id.tvSearchAmountWords); // Added initialization
        rvTransactions = findViewById(R.id.rvTransactions);
        progressBar = findViewById(R.id.progressBar);
        layoutEmpty = findViewById(R.id.layoutEmpty);
    }

    private void setupViewModel() {
        accountViewModel = new ViewModelProvider(this).get(AccountViewModel.class);

        accountViewModel.getTransactions().observe(this, transactions -> {
            allTransactions = transactions;
            updateList(transactions);
        });

        accountViewModel.getIsLoading().observe(this, isLoading -> {
            progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        });

        accountViewModel.getErrorMessage().observe(this, error -> {
            if (error != null) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupRecyclerView() {
        adapter = new TransactionAdapter();
        rvTransactions.setLayoutManager(new LinearLayoutManager(this));
        rvTransactions.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                filterTransactions(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                filterTransactions(newText);
                updateSearchWords(newText); // Added call
                return true;
            }
        });
    }

    private void updateSearchWords(String text) {
        String cleanString = text.replaceAll("[^\\d]", "");
        if (!cleanString.isEmpty() && cleanString.length() <= 15) {
            try {
                long amount = Long.parseLong(cleanString);
                tvSearchAmountWords.setText(convertToVietnameseWords(amount) + " đồng");
                tvSearchAmountWords.setVisibility(View.VISIBLE);
            } catch (Exception e) {
                tvSearchAmountWords.setVisibility(View.GONE);
            }
        } else {
            tvSearchAmountWords.setVisibility(View.GONE);
        }
    }

    private void loadTransactionHistory() { // Renamed from loadUserAccounts
        String userId = FirebaseAuth.getInstance().getUid();
        if (userId == null) return;

        accountViewModel.getUserAccounts().observe(this, accounts -> {
            if (accounts != null && !accounts.isEmpty()) {
                // Default to first checking account
                for (BankAccount acc : accounts) {
                    if (acc.getAccountType() == com.kiennguyen.vinabank.models.AccountType.CHECKING) {
                        adapter.setViewerId(acc.getAccountId());
                        accountViewModel.loadTransactionHistory(acc.getAccountId());
                        break;
                    }
                }
            }
        });

        accountViewModel.loadUserAccounts(userId);
    }

    private void filterTransactions(String query) {
        if (query.isEmpty()) {
            updateList(allTransactions);
            return;
        }

        String lowerQuery = query.toLowerCase();
        String numericQuery = query.replaceAll("[^\\d]", ""); // Modified to ignore non-digits

        List<Transaction> filteredList = new ArrayList<>();
        for (Transaction t : allTransactions) {
            boolean matchesDescription = t.getDescription().toLowerCase().contains(lowerQuery);
            boolean matchesAmount = false;
            if (!numericQuery.isEmpty()) {
                matchesAmount = String.valueOf((long)t.getAmount()).contains(numericQuery); // Modified to cast to long and use numericQuery
            }
            
            if (matchesDescription || matchesAmount) {
                filteredList.add(t);
            }
        }
        updateList(filteredList);
    }

    private void updateList(List<Transaction> list) {
        adapter.setTransactions(list);
        layoutEmpty.setVisibility(list == null || list.isEmpty() ? View.VISIBLE : View.GONE);
    }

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
