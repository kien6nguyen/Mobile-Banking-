package com.kiennguyen.vinabank.activities;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.kiennguyen.vinabank.R;
import java.text.SimpleDateFormat;
import java.util.Locale;

public class NotificationDetailActivity extends AppCompatActivity {

    private ImageView ivIcon;
    private View cardIcon;
    private TextView tvTag, tvTitle, tvTime, tvMessage;
    private MaterialButton btnAction, btnClose;
    private View btnBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification_detail);

        initViews();
        displayData();
        setupListeners();
    }

    private void initViews() {
        ivIcon = findViewById(R.id.ivNotificationIcon);
        cardIcon = findViewById(R.id.cardIcon);
        tvTag = findViewById(R.id.tvNotificationTag);
        tvTitle = findViewById(R.id.tvNotificationTitle);
        tvTime = findViewById(R.id.tvNotificationTime);
        tvMessage = findViewById(R.id.tvNotificationMessage);
        btnAction = findViewById(R.id.btnAction);
        btnClose = findViewById(R.id.btnClose);
        btnBack = findViewById(R.id.btnBack);
    }

    private void displayData() {
        String title = getIntent().getStringExtra("title");
        String message = getIntent().getStringExtra("message");
        String type = getIntent().getStringExtra("type");
        long timestamp = getIntent().getLongExtra("timestamp", 0);
        String relatedId = getIntent().getStringExtra("relatedId");

        tvTitle.setText(title);
        tvMessage.setText(message);
        
        if (timestamp > 0) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy - HH:mm", Locale.getDefault());
            tvTime.setText(sdf.format(new java.util.Date(timestamp)));
        }

        // Set icon and colors based on type
        int iconRes = R.drawable.ic_notifications;
        String colorStr = "#183469";
        String tagName = "HỆ THỐNG";

        if (type != null) {
            switch (type) {
                case "TRANSACTION":
                    iconRes = R.drawable.ic_transfer;
                    colorStr = "#10B981";
                    tagName = "GIAO DỊCH";
                    btnAction.setVisibility(View.VISIBLE);
                    btnAction.setText("XEM LỊCH SỬ");
                    break;
                case "SECURITY":
                    iconRes = R.drawable.ic_lock;
                    colorStr = "#EF4444";
                    tagName = "BẢO MẬT";
                    break;
                case "PROMOTION":
                    iconRes = R.drawable.ic_more;
                    colorStr = "#F59E0B";
                    tagName = "ƯU ĐÃI";
                    break;
                default: // SYSTEM
                    if (title != null && title.toLowerCase().contains("vay")) {
                        btnAction.setVisibility(View.VISIBLE);
                        btnAction.setText("XEM KHOẢN VAY");
                    }
                    break;
            }
        }

        ivIcon.setImageResource(iconRes);
        ivIcon.setColorFilter(Color.parseColor(colorStr));
        tvTag.setText(tagName);
        tvTag.setTextColor(Color.parseColor(colorStr));
        
        // Dynamic background for tag
        android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
        shape.setCornerRadius(100);
        shape.setColor(Color.parseColor(colorStr));
        shape.setAlpha(30);
        tvTag.setBackground(shape);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnClose.setOnClickListener(v -> finish());
        
        btnAction.setOnClickListener(v -> {
            String type = getIntent().getStringExtra("type");
            String title = getIntent().getStringExtra("title");
            
            if ("TRANSACTION".equals(type)) {
                startActivity(new Intent(this, TransactionHistoryActivity.class));
            } else if (title != null && title.toLowerCase().contains("vay")) {
                startActivity(new Intent(this, LoanDetailsActivity.class));
            }
            finish();
        });
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
    }
}
