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

public class AccountCardAdapter extends RecyclerView.Adapter<AccountCardAdapter.AccountCardViewHolder> {

    private List<BankAccount> accounts = new ArrayList<>();
    private OnAccountClickListener listener;

    public interface OnAccountClickListener {
        void onAccountClick(BankAccount account);
        void onQrClick(BankAccount account);
    }

    public void setAccounts(List<BankAccount> accounts) {
        this.accounts = accounts;
        notifyDataSetChanged();
    }

    public void setOnAccountClickListener(OnAccountClickListener listener) {
        this.listener = listener;
    }

    public BankAccount getAccountAt(int position) {
        if (position >= 0 && position < accounts.size()) {
            return accounts.get(position);
        }
        return null;
    }

    @NonNull
    @Override
    public AccountCardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_account_card, parent, false);
        return new AccountCardViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AccountCardViewHolder holder, int position) {
        BankAccount account = accounts.get(position);
        holder.bind(account, listener);
    }

    @Override
    public int getItemCount() {
        return accounts.size();
    }

    static class AccountCardViewHolder extends RecyclerView.ViewHolder {
        private View cardBackground;
        private TextView tvAccountType;
        private TextView tvBalance;
        private TextView tvAccountNumber;
        private ImageButton btnToggleBalance;
        private ImageButton btnCardQr;
        
        // Shared state for all cards
        private static boolean isBalanceVisible = false;

        public AccountCardViewHolder(@NonNull View itemView) {
            super(itemView);
            cardBackground = itemView.findViewById(R.id.cardBackground);
            tvAccountType = itemView.findViewById(R.id.tvAccountType);
            tvBalance = itemView.findViewById(R.id.tvBalance);
            tvAccountNumber = itemView.findViewById(R.id.tvAccountNumber);
            btnToggleBalance = itemView.findViewById(R.id.btnToggleBalance);
            btnCardQr = itemView.findViewById(R.id.btnCardQr);
        }

        public void bind(BankAccount account, OnAccountClickListener listener) {
            // Set account display name (Custom name if exists, else generic type)
            String accountDisplay = (account.getAccountName() != null && !account.getAccountName().isEmpty())
                    ? account.getAccountName()
                    : getAccountTypeName(account.getAccountType());
            tvAccountType.setText(accountDisplay.toUpperCase());

            // Set balance with visibility check
            updateBalanceDisplay(account);

            // Toggle Balance Logic
            btnToggleBalance.setOnClickListener(v -> {
                isBalanceVisible = !isBalanceVisible;
                updateBalanceDisplay(account);
                updateToggleIcon();
            });
            updateToggleIcon();

            // Set masked account number
            String maskedNumber = maskAccountNumber(account.getAccountNumber());
            tvAccountNumber.setText(maskedNumber);

            // Set background based on account type
            int backgroundRes = getBackgroundForAccountType(account.getAccountType());
            cardBackground.setBackgroundResource(backgroundRes);

            // Set click listener
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onAccountClick(account);
                }
            });

            btnCardQr.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onQrClick(account);
                }
            });
        }
        
        private void updateBalanceDisplay(BankAccount account) {
             if (isBalanceVisible) {
                tvBalance.setText(String.format("%,.0f", account.getBalance()));
            } else {
                tvBalance.setText("******");
            }
        }
        
        private void updateToggleIcon() {
            btnToggleBalance.setImageResource(isBalanceVisible ? R.drawable.ic_visibility : R.drawable.ic_visibility_off);
        }

        private String getAccountTypeName(AccountType type) {
            switch (type) {
                case CHECKING:
                    return "DEBIT";
                case SAVING:
                    return "SAVINGS";
                case MORTGAGE:
                    return "LOAN";
                default:
                    return "CARD";
            }
        }

        private String maskAccountNumber(String accountNumber) {
            if (accountNumber == null || accountNumber.isEmpty()) return "";
            StringBuilder formatted = new StringBuilder();
            for (int i = 0; i < accountNumber.length(); i++) {
                if (i > 0 && i % 4 == 0) {
                    formatted.append(" ");
                }
                formatted.append(accountNumber.charAt(i));
            }
            return formatted.toString();
        }

        private int getBackgroundForAccountType(AccountType type) {
            switch (type) {
                case CHECKING:
                case SAVING:
                case MORTGAGE:
                default:
                    return R.drawable.bg_card_premium;
            }
        }
    }
}
