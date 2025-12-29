package com.kiennguyen.vinabank.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ImageButton;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.models.AccountType;
import com.kiennguyen.vinabank.models.BankAccount;

import java.util.ArrayList;
import java.util.List;

public class AccountListAdapter extends RecyclerView.Adapter<AccountListAdapter.AccountViewHolder> {

    private List<BankAccount> accounts = new ArrayList<>();
    private OnAccountClickListener listener;

    public interface OnAccountClickListener {
        void onAccountClick(BankAccount account);
    }

    public void setAccounts(List<BankAccount> accounts) {
        this.accounts = accounts;
        notifyDataSetChanged();
    }

    public void setOnAccountClickListener(OnAccountClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public AccountViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_account_card_list, parent, false);
        return new AccountViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AccountViewHolder holder, int position) {
        BankAccount account = accounts.get(position);
        holder.bind(account, listener);
    }

    @Override
    public int getItemCount() {
        return accounts.size();
    }

    static class AccountViewHolder extends RecyclerView.ViewHolder {
        private LinearLayout cardBackground;
        private TextView tvAccountType;
        private TextView tvBalance;
        private TextView tvAccountNumber;
        private ImageButton btnToggleBalance;

        // Shared visibility state
        private static boolean isBalanceVisible = false;

        public AccountViewHolder(@NonNull View itemView) {
            super(itemView);
            cardBackground = itemView.findViewById(R.id.cardBackground);
            tvAccountType = itemView.findViewById(R.id.tvAccountType);
            tvBalance = itemView.findViewById(R.id.tvBalance);
            tvAccountNumber = itemView.findViewById(R.id.tvAccountNumber);
            btnToggleBalance = itemView.findViewById(R.id.btnToggleBalance);
        }

        public void bind(BankAccount account, OnAccountClickListener listener) {
            // Set account type
            tvAccountType.setText(getAccountTypeName(account.getAccountType()));

            // Balance
            updateBalanceDisplay(account);
            
            // Toggle
            btnToggleBalance.setOnClickListener(v -> {
                isBalanceVisible = !isBalanceVisible;
                updateBalanceDisplay(account);
                updateToggleIcon();
            });
            updateToggleIcon();

            // Account number (FULL)
            tvAccountNumber.setText(maskAccountNumber(account.getAccountNumber()));

            // Background
            cardBackground.setBackgroundResource(getBackgroundForAccountType(account.getAccountType()));

            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onAccountClick(account);
            });
        }
        
        private void updateBalanceDisplay(BankAccount account) {
             if (isBalanceVisible) {
                tvBalance.setText(String.format("%,.0f", account.getBalance()));
            } else {
                tvBalance.setText("••••••••");
            }
        }
        
        private void updateToggleIcon() {
            btnToggleBalance.setImageResource(isBalanceVisible ? R.drawable.ic_visibility : R.drawable.ic_visibility_off);
        }

        private String getAccountTypeName(AccountType type) {
            switch (type) {
                case CHECKING: return "Tài khoản thanh toán";
                case SAVING: return "Tài khoản tiết kiệm";
                case MORTGAGE: return "Tài khoản vay";
                default: return "Tài khoản";
            }
        }

        private String maskAccountNumber(String accountNumber) {
            return accountNumber; // Show Full
        }

        private int getBackgroundForAccountType(AccountType type) {
            switch (type) {
                case CHECKING: return R.drawable.bg_checking_account;
                case SAVING: return R.drawable.bg_savings_account;
                case MORTGAGE: return R.drawable.bg_mortgage_account;
                default: return R.drawable.bg_checking_account;
            }
        }
    }
}
