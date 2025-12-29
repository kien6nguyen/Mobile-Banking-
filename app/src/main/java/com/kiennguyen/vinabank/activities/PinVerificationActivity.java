package com.kiennguyen.vinabank.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.R;

import java.util.ArrayList;
import java.util.List;

public class PinVerificationActivity extends AppCompatActivity {

    private TextView tvAmount;
    private LinearLayout layoutPinDots;
    private List<View> pinDots = new ArrayList<>();
    private StringBuilder currentPin = new StringBuilder();
    private String savedPin = "";
    private boolean isLoginMode = false;
    private String passedUserId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pin_verification);

        double amount = getIntent().getDoubleExtra("amount", 0);
        isLoginMode = getIntent().getBooleanExtra("is_login", false);
        passedUserId = getIntent().getStringExtra("user_id");
        
        initViews(amount);
        setupListeners();
        loadSavedPin();
    }

    private void initViews(double amount) {
        tvAmount = findViewById(R.id.tvAmount);
        layoutPinDots = findViewById(R.id.layoutPinDots);
        TextView tvInstruction = findViewById(R.id.tvInstruction);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        if (isLoginMode) {
            tvAmount.setVisibility(View.GONE);
            tvInstruction.setText("Nhập mã PIN 6 số để đăng nhập");
            // Also might want to hide the "Số tiền" label if it exists
        } else {
            tvAmount.setText(String.format("%,.0f VND", amount));
        }

        for (int i = 0; i < layoutPinDots.getChildCount(); i++) {
            pinDots.add(layoutPinDots.getChildAt(i));
        }
    }

    private void setupListeners() {
        LinearLayout root = (LinearLayout) layoutPinDots.getParent();
        View numPad = root.getChildAt(4); // The GridLayout (Header=0, Amount=1, Instruction=2, Dots=3, Pad=4)

        if (numPad instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) numPad;
            for (int i = 0; i < group.getChildCount(); i++) {
                View v = group.getChildAt(i);
                if (v instanceof Button) {
                    v.setOnClickListener(this::onNumberClick);
                } else if (v instanceof ImageButton) {
                    v.setOnClickListener(this::onDeleteClick);
                }
            }
        }
    }

    private void loadSavedPin() {
        String userId = passedUserId != null ? passedUserId : FirebaseAuth.getInstance().getUid();
        if (userId == null) {
            Toast.makeText(this, "Không tìm thấy thông tin định danh người dùng", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        FirebaseFirestore.getInstance().collection("users").document(userId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        savedPin = documentSnapshot.getString("transactionPin");
                    }
                });
    }

    private void onNumberClick(View v) {
        if (currentPin.length() < 6) {
            String val = ((Button) v).getText().toString();
            currentPin.append(val);
            updatePinDots();

            if (currentPin.length() == 6) {
                verifyPin();
            }
        }
    }

    private void onDeleteClick(View v) {
        if (currentPin.length() > 0) {
            currentPin.deleteCharAt(currentPin.length() - 1);
            updatePinDots();
        }
    }

    private void updatePinDots() {
        for (int i = 0; i < pinDots.size(); i++) {
            if (i < currentPin.length()) {
                pinDots.get(i).setBackgroundResource(R.drawable.bg_pin_dot_on);
            } else {
                pinDots.get(i).setBackgroundResource(R.drawable.bg_pin_dot_off);
            }
        }
    }

    private void verifyPin() {
        if (savedPin == null || savedPin.isEmpty()) {
            Toast.makeText(this, "Bạn chưa thiết lập mã PIN giao dịch. Vui lòng thiết lập trong mục Cá nhân.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        if (com.kiennguyen.vinabank.utils.HashUtils.verifyHash(currentPin.toString(), savedPin)) {
            // PIN Correct -> Return OK
            setResult(RESULT_OK);
            finish();
        } else {
            Toast.makeText(this, "Mã PIN không chính xác", Toast.LENGTH_SHORT).show();
            currentPin.setLength(0);
            updatePinDots();
        }
    }
}
