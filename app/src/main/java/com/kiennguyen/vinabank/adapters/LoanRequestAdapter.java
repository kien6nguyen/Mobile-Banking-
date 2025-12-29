package com.kiennguyen.vinabank.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.models.LoanRequest;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class LoanRequestAdapter extends RecyclerView.Adapter<LoanRequestAdapter.ViewHolder> {

    private List<LoanRequest> requests;
    private OnItemClickListener listener;
    private FirebaseFirestore db;

    public interface OnItemClickListener {
        void onItemClick(LoanRequest request);
    }

    public LoanRequestAdapter(List<LoanRequest> requests, OnItemClickListener listener) {
        this.requests = requests;
        this.listener = listener;
        this.db = FirebaseFirestore.getInstance();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_loan_request, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LoanRequest request = requests.get(position);
        
        holder.tvAmount.setText(String.format("Vay: %,.0f VND", request.getAmount()));
        
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        holder.tvDate.setText("Ngày gửi: " + (request.getCreatedAt() != null ? sdf.format(request.getCreatedAt()) : "N/A"));

        // Fetch user name (async, might be laggy in scroll but acceptable for MVP)
        holder.tvCustomerName.setText("Khách hàng: Loading...");
        db.collection("users").document(request.getUserId()).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String name = documentSnapshot.getString("fullName");
                        holder.tvCustomerName.setText("Khách hàng: " + name);
                    } else {
                        holder.tvCustomerName.setText("Khách hàng: Unknown");
                    }
                });

        holder.itemView.setOnClickListener(v -> listener.onItemClick(request));
    }

    @Override
    public int getItemCount() {
        return requests.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvCustomerName, tvAmount, tvDate;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCustomerName = itemView.findViewById(R.id.tvCustomerName);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvDate = itemView.findViewById(R.id.tvDate);
        }
    }
}
