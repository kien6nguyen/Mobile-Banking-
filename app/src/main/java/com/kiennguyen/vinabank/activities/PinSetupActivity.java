package com.kiennguyen.vinabank.activities;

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

public class PinSetupActivity extends AppCompatActivity {

    private TextView tvInstruction;
    private LinearLayout layoutPinDots;
    private String firstPin = "";
    private String secondPin = "";
    private boolean isConfirming = false;
    private List<View> pinDots = new ArrayList<>();
    private StringBuilder currentInput = new StringBuilder();
    private boolean hasExistingPin = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pin_setup);

        initViews();
        setupListeners();
        checkExistingPin();
    }

    private void initViews() {
        tvInstruction = findViewById(R.id.tvInstruction);
        layoutPinDots = findViewById(R.id.layoutPinDots);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        for (int i = 0; i < layoutPinDots.getChildCount(); i++) {
            pinDots.add(layoutPinDots.getChildAt(i));
        }

        tvInstruction.setText("Thiết lập mã PIN 6 số để bảo vệ giao dịch");
    }

    private void checkExistingPin() {
        String userId = FirebaseAuth.getInstance().getUid();
        if (userId == null) return;

        FirebaseFirestore.getInstance().collection("users").document(userId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String pin = documentSnapshot.getString("transactionPin");
                        if (pin != null && !pin.isEmpty()) {
                            hasExistingPin = true;
                            tvInstruction.setText("Bạn đã thiết lập mã PIN. Vui lòng liên hệ nhân viên ngân hàng để cấp lại nếu quên.");
                            tvInstruction.setTextColor(android.graphics.Color.RED);
                            // Disable numpad interaction if PIN already exists
                        }
                    }
                });
    }


    private void setupListeners() {
        // Set tag for buttons to identify their value
        int[] buttonIds = {
            R.id.layoutPinDots + 1, // Dummy IDs if I had them, but I'll use a better way
        };

        // Since I used a generic style in XML, I'll find all buttons in the parent layout
        LinearLayout root = (LinearLayout) layoutPinDots.getParent();
        View numPad = root.getChildAt(3); // The GridLayout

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

    private void onNumberClick(View v) {
        if (currentInput.length() < 6) {
            String val = ((Button) v).getText().toString();
            currentInput.append(val);
            updatePinDots();

            if (currentInput.length() == 6) {
                handleInputComplete();
            }
        }
    }

    private void onDeleteClick(View v) {
        if (currentInput.length() > 0) {
            currentInput.deleteCharAt(currentInput.length() - 1);
            updatePinDots();
        }
    }

    private void updatePinDots() {
        for (int i = 0; i < pinDots.size(); i++) {
            if (i < currentInput.length()) {
                pinDots.get(i).setBackgroundResource(R.drawable.bg_pin_dot_on);
            } else {
                pinDots.get(i).setBackgroundResource(R.drawable.bg_pin_dot_off);
            }
        }
    }

    private void handleInputComplete() {
        if (hasExistingPin) {
            Toast.makeText(this, "Vui lòng liên hệ nhân viên để reset mã PIN", Toast.LENGTH_LONG).show();
            currentInput.setLength(0);
            updatePinDots();
            return;
        }

        String input = currentInput.toString();
        currentInput.setLength(0); // Clear for next step

        if (!isConfirming) {
            firstPin = input;
            isConfirming = true;
            tvInstruction.setText("Nhập lại mã PIN để xác nhận");
            updatePinDots();
        } else {
            secondPin = input;
            if (firstPin.equals(secondPin)) {
                String hashedPin = com.kiennguyen.vinabank.utils.HashUtils.hashSHA256(firstPin);
                savePinToFirestore(hashedPin);
            } else {
                Toast.makeText(this, "Mã PIN không khớp. Vui lòng thử lại.", Toast.LENGTH_SHORT).show();
                isConfirming = false;
                firstPin = "";
                tvInstruction.setText("Thiết lập mã PIN 6 số mới");
                updatePinDots();
            }
        }
    }

    private void savePinToFirestore(String pin) {
        String userId = FirebaseAuth.getInstance().getUid();
        if (userId == null) return;

        FirebaseFirestore.getInstance().collection("users").document(userId)
                .update("transactionPin", pin)
                .addOnSuccessListener(aVoid -> {
                    // Send security notification
                    com.kiennguyen.vinabank.utils.NotificationHelper.sendSecurityNotification(
                            userId,
                            "Thiết lập mã PIN thành công",
                            "Mã PIN giao dịch của bạn đã được thiết lập thành công. Vui lòng không chia sẻ mã này với bất kỳ ai."
                    );
                    Toast.makeText(this, "Cài đặt mã PIN thành công", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
    @Override
    protected void onDestroy() {
        super.onDestroy();
    }
}
