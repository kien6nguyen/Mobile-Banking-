package com.kiennguyen.vinabank.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.kiennguyen.vinabank.R;

import java.util.ArrayList;
import java.util.List;

import de.hdodenhof.circleimageview.CircleImageView;

public class RecentTransferAdapter extends RecyclerView.Adapter<RecentTransferAdapter.ViewHolder> {

    public interface OnRecentClickListener {
        void onRecentClick(String accountNumber);
    }

    public static class RecentAccount {
        public String name;
        public String accountNumber;
        public String profileUrl;

        public RecentAccount(String name, String accountNumber) {
            this.name = name;
            this.accountNumber = accountNumber;
        }
    }

    private List<RecentAccount> accounts = new ArrayList<>();
    private OnRecentClickListener listener;

    public void setAccounts(List<RecentAccount> accounts) {
        this.accounts = accounts;
        notifyDataSetChanged();
    }

    public void setOnRecentClickListener(OnRecentClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recent_transfer, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RecentAccount acc = accounts.get(position);
        holder.tvName.setText(acc.name);
        // Profile picture fallback logic can be added here if profileUrl exists
        
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onRecentClick(acc.accountNumber);
        });
    }

    @Override
    public int getItemCount() {
        return accounts.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        CircleImageView ivProfile;
        TextView tvName;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivProfile = itemView.findViewById(R.id.ivRecentProfile);
            tvName = itemView.findViewById(R.id.tvRecentName);
        }
    }
}
