package com.kiennguyen.vinabank.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.models.BankAccount;

import java.util.List;

public class AccountAdapter extends RecyclerView.Adapter<AccountAdapter.AccountViewHolder> {

    private List<BankAccount> accounts;

    public AccountAdapter(List<BankAccount> accounts) {
        this.accounts = accounts;
    }

    @NonNull
    @Override
    public AccountViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_account, parent, false);
        return new AccountViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AccountViewHolder holder, int position) {
        BankAccount account = accounts.get(position);
        holder.bind(account);
    }

    @Override
    public int getItemCount() {
        return accounts.size();
    }

    public void updateAccounts(List<BankAccount> newAccounts) {
        this.accounts = newAccounts;
        notifyDataSetChanged();
    }

    static class AccountViewHolder extends RecyclerView.ViewHolder {
        private TextView tvAccountNumber;
        private TextView tvAccountType;
        private TextView tvBalance;

        public AccountViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAccountNumber = itemView.findViewById(R.id.tvAccountNumber);
            tvAccountType = itemView.findViewById(R.id.tvAccountType);
            tvBalance = itemView.findViewById(R.id.tvBalance);
        }

        public void bind(BankAccount account) {
            tvAccountNumber.setText("•••• " + account.getAccountNumber().substring(account.getAccountNumber().length() - 4));
            tvAccountType.setText(getAccountTypeName(account.getAccountType()));
            tvBalance.setText(String.format("%,d VND", (long) account.getBalance()));
        }

        private String getAccountTypeName(com.kiennguyen.vinabank.models.AccountType type) {
            switch (type) {
                case CHECKING:
                    return "Tài khoản thanh toán";
                case SAVING:
                    return "Tài khoản tiết kiệm";
                case MORTGAGE:
                    return "Tài khoản thế chấp";
                default:
                    return "Tài khoản";
            }
        }
    }
}