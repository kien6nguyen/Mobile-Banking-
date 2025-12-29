package com.kiennguyen.vinabank.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.models.Transaction;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder> {

    private List<Transaction> transactions = new ArrayList<>();
    private String viewerId; // Can be AccountId or UserId
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

    public TransactionAdapter(List<Transaction> transactions) {
        this.transactions = transactions;
    }

    public TransactionAdapter() {
        this.transactions = new ArrayList<>();
    }

    public void setTransactions(List<Transaction> transactions) {
        this.transactions = transactions;
        notifyDataSetChanged();
    }

    public void setViewerId(String viewerId) {
        this.viewerId = viewerId;
    }

    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction, parent, false);
        return new TransactionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TransactionViewHolder holder, int position) {
        Transaction transaction = transactions.get(position);
        holder.bind(transaction);
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    class TransactionViewHolder extends RecyclerView.ViewHolder {
        private TextView tvDescription;
        private TextView tvAmount;
        private TextView tvDate;
        private TextView tvStatus;
        private android.widget.ImageView ivTransactionIcon;
        private androidx.cardview.widget.CardView cvIconContainer;

        public TransactionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            ivTransactionIcon = itemView.findViewById(R.id.ivTransactionIcon);
            cvIconContainer = (androidx.cardview.widget.CardView) ivTransactionIcon.getParent();
        }

        public void bind(Transaction transaction) {
            tvDescription.setText(transaction.getDescription());
            tvDate.setText(dateFormat.format(transaction.getCreatedAt()));
            tvStatus.setText(transaction.getStatus().toString());

            // Determine if incoming or outgoing
            boolean isIncoming = false;
            
            if (transaction.getTransactionType() == com.kiennguyen.vinabank.models.TransactionType.DEPOSIT) {
                isIncoming = true;
            } else if (transaction.getTransactionType() == com.kiennguyen.vinabank.models.TransactionType.WITHDRAWAL) {
                isIncoming = false;
            } else if (viewerId != null) {
                if (viewerId.equals(transaction.getToAccountId()) || viewerId.equals(transaction.getToUserId())) {
                    isIncoming = true;
                }
                
                // If viewer is the sender, it's outgoing
                if (viewerId.equals(transaction.getFromAccountId())) {
                    isIncoming = false;
                }
            }

            if (isIncoming) {
                tvAmount.setText(String.format("+%,.0f VND", transaction.getAmount()));
                tvAmount.setTextColor(android.graphics.Color.parseColor("#2E7D32")); // Deeper Green
                ivTransactionIcon.setImageResource(R.id.btnQuickDeposit != 0 ? R.drawable.ic_transaction_in : R.drawable.ic_transfer); // fallback logic
                ivTransactionIcon.setImageResource(R.drawable.ic_transaction_in);
                cvIconContainer.setCardBackgroundColor(android.graphics.Color.parseColor("#E8F5E9"));
                ivTransactionIcon.setColorFilter(android.graphics.Color.parseColor("#2E7D32"));
            } else {
                tvAmount.setText(String.format("-%,.0f VND", transaction.getAmount()));
                tvAmount.setTextColor(android.graphics.Color.parseColor("#C62828")); // Deeper Red
                ivTransactionIcon.setImageResource(R.drawable.ic_transaction_out);
                cvIconContainer.setCardBackgroundColor(android.graphics.Color.parseColor("#FFEBEE"));
                ivTransactionIcon.setColorFilter(android.graphics.Color.parseColor("#C62828"));
            }
        }
    }
}