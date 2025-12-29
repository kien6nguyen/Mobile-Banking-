package com.kiennguyen.vinabank.activities;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.adapters.LoanRequestAdapter;
import com.kiennguyen.vinabank.models.LoanRequest;

import java.util.ArrayList;
import java.util.List;

public class LoanApprovalListActivity extends AppCompatActivity {

    private RecyclerView rvLoanRequests;
    private LoanRequestAdapter adapter;
    private List<LoanRequest> requestList;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_loan_approval_list);

        rvLoanRequests = findViewById(R.id.rvLoanRequests);
        rvLoanRequests.setLayoutManager(new LinearLayoutManager(this));
        
        requestList = new ArrayList<>();
        adapter = new LoanRequestAdapter(requestList, this::onItemClick);
        rvLoanRequests.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadRequests();
    }

    private void loadRequests() {
        db.collection("loan_requests")
                .whereEqualTo("status", "PENDING")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    requestList.clear();
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        LoanRequest req = doc.toObject(LoanRequest.class);
                        if (req != null) {
                            req.setId(doc.getId());
                            requestList.add(req);
                        }
                    }
                    adapter.notifyDataSetChanged();
                    
                    if (requestList.isEmpty()) {
                        Toast.makeText(this, "Không có hồ sơ vay nào chờ duyệt.", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Lỗi tải dữ liệu: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void onItemClick(LoanRequest request) {
        Intent intent = new Intent(this, LoanApprovalDetailActivity.class);
        intent.putExtra("request_id", request.getId());
        startActivity(intent);
    }
}
