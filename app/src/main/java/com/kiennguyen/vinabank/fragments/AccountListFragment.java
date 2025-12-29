package com.kiennguyen.vinabank.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.activities.AccountDetailsActivity;
import com.kiennguyen.vinabank.adapters.AccountListAdapter;
import com.kiennguyen.vinabank.models.AccountType;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.viewmodels.AccountViewModel;

import java.util.ArrayList;
import java.util.List;

public class AccountListFragment extends Fragment {

    private static final String ARG_TYPE = "account_type";
    private AccountType accountType;
    private RecyclerView rvAccounts;
    private TextView tvEmpty;
    private AccountListAdapter adapter;
    private AccountViewModel viewModel;

    public static AccountListFragment newInstance(AccountType type) {
        AccountListFragment fragment = new AccountListFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_TYPE, type);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            accountType = (AccountType) getArguments().getSerializable(ARG_TYPE);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_account_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        rvAccounts = view.findViewById(R.id.rvAccounts);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        
        setupRecyclerView();
        setupViewModel();
    }

    private void setupRecyclerView() {
        adapter = new AccountListAdapter();
        rvAccounts.setLayoutManager(new LinearLayoutManager(getContext()));
        rvAccounts.setAdapter(adapter);
        
        adapter.setOnAccountClickListener(account -> {
            // Navigate to Detail based on Type
            if (account.getAccountType() == AccountType.SAVING) {
                 Intent intent = new Intent(getContext(), com.kiennguyen.vinabank.activities.SavingsDetailsActivity.class);
                 intent.putExtra("account_id", account.getAccountId());
                 startActivity(intent);
            } else if (account.getAccountType() == AccountType.MORTGAGE) {
                 Intent intent = new Intent(getContext(), com.kiennguyen.vinabank.activities.LoanDetailsActivity.class);
                 intent.putExtra("account_id", account.getAccountId());
                 startActivity(intent);
            }
            // For CHECKING accounts, we no longer show the detail layout
        });
    }

    private void setupViewModel() {
        // Use Activity Scope to share data loaded by Parent Activity
        viewModel = new ViewModelProvider(requireActivity()).get(AccountViewModel.class);
        viewModel.getUserAccounts().observe(getViewLifecycleOwner(), accounts -> {
            if (accounts != null) {
                List<BankAccount> filtered = new ArrayList<>();
                for (BankAccount acc : accounts) {
                    if (acc.getAccountType() == accountType && acc.isActive()) {
                        filtered.add(acc);
                    }
                }
                
                adapter.setAccounts(filtered);
                
                if (filtered.isEmpty()) {
                    tvEmpty.setVisibility(View.VISIBLE);
                    rvAccounts.setVisibility(View.GONE);
                } else {
                    tvEmpty.setVisibility(View.GONE);
                    rvAccounts.setVisibility(View.VISIBLE);
                }
            }
        });
    }
}
