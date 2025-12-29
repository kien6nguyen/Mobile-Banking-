package com.kiennguyen.vinabank.activities;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.adapters.AccountListAdapter;
import com.kiennguyen.vinabank.models.AccountType;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.viewmodels.AccountViewModel;

import java.util.ArrayList;
import java.util.List;

public class SavingsActivity extends AppCompatActivity {

    private RecyclerView rvSavings;
    private ImageButton btnBack;
    private ExtendedFloatingActionButton btnOpenSavings;
    private AccountViewModel accountViewModel;
    private AccountListAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_savings);

        initViews();
        setupRecyclerView();
        setupViewModel();
    }

    private void initViews() {
        rvSavings = findViewById(R.id.rvSavings);
        btnBack = findViewById(R.id.btnBack);
        btnOpenSavings = findViewById(R.id.btnOpenSavings);

        btnBack.setOnClickListener(v -> finish());
        
        btnOpenSavings.setOnClickListener(v -> {
            startActivity(new Intent(this, OpenSavingsActivity.class));
        });
    }

    private void setupRecyclerView() {
        adapter = new AccountListAdapter();
        rvSavings.setLayoutManager(new LinearLayoutManager(this));
        rvSavings.setAdapter(adapter);
    }

    private void setupViewModel() {
        accountViewModel = new ViewModelProvider(this).get(AccountViewModel.class);
        accountViewModel.getUserAccounts().observe(this, accounts -> {
            if (accounts != null) {
                List<BankAccount> savings = new ArrayList<>();
                for (BankAccount acc : accounts) {
                    if (acc.getAccountType() == AccountType.SAVING) {
                        savings.add(acc);
                    }
                }
                adapter.setAccounts(savings);
            }
        });

        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            accountViewModel.loadUserAccounts(FirebaseAuth.getInstance().getCurrentUser().getUid());
        }
    }
}
