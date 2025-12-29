package com.kiennguyen.vinabank.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.adapters.NotificationAdapter;
import com.kiennguyen.vinabank.models.Notification;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NotificationsActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private ImageButton btnMarkAllRead;
    private TextView tvUnreadCount;
    private TabLayout tabLayout;
    private RecyclerView rvNotifications;
    private LinearLayout layoutEmpty;
    private ProgressBar progressBar;

    private NotificationAdapter adapter;
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private String currentFilter = "ALL"; // ALL, UNREAD, TRANSACTION, SECURITY, PROMOTION, SYSTEM

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        initViews();
        setupTabs();
        setupRecyclerView();
        setupListeners();
        loadNotifications();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        btnMarkAllRead = findViewById(R.id.btnMarkAllRead);
        tvUnreadCount = findViewById(R.id.tvUnreadCount);
        tabLayout = findViewById(R.id.tabLayout);
        rvNotifications = findViewById(R.id.rvNotifications);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupTabs() {
        tabLayout.addTab(tabLayout.newTab().setText("Tất cả"));
        tabLayout.addTab(tabLayout.newTab().setText("Chưa đọc"));
        tabLayout.addTab(tabLayout.newTab().setText("Giao dịch"));
        tabLayout.addTab(tabLayout.newTab().setText("Bảo mật"));
        tabLayout.addTab(tabLayout.newTab().setText("Khuyến mãi"));

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0:
                        currentFilter = "ALL";
                        break;
                    case 1:
                        currentFilter = "UNREAD";
                        break;
                    case 2:
                        currentFilter = "TRANSACTION";
                        break;
                    case 3:
                        currentFilter = "SECURITY";
                        break;
                    case 4:
                        currentFilter = "PROMOTION";
                        break;
                }
                loadNotifications();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void setupRecyclerView() {
        adapter = new NotificationAdapter();
        rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        rvNotifications.setAdapter(adapter);

        adapter.setOnNotificationClickListener(notification -> {
            // Mark as read
            if (!notification.isRead()) {
                markAsRead(notification);
            }
            
            // Handle notification click based on type
            handleNotificationClick(notification);
        });
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> {
            finish();
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        });

        btnMarkAllRead.setOnClickListener(v -> markAllAsRead());
    }

    private void loadNotifications() {
        if (auth.getCurrentUser() == null) return;

        showLoading(true);
        String userId = auth.getCurrentUser().getUid();

        Query query = db.collection("notifications")
                .whereEqualTo("userId", userId);

        // Apply type filter if not ALL/UNREAD
        if (!currentFilter.equals("ALL") && !currentFilter.equals("UNREAD")) {
            query = query.whereEqualTo("type", currentFilter);
        }

        query.get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Notification> notifications = new ArrayList<>();
                    int unreadCount = 0;

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        Notification notification = document.toObject(Notification.class);
                        notification.setNotificationId(document.getId());

                        // Apply unread filter if needed
                        if (currentFilter.equals("UNREAD")) {
                            if (!notification.isRead()) {
                                notifications.add(notification);
                                unreadCount++;
                            }
                        } else {
                            notifications.add(notification);
                            if (!notification.isRead()) {
                                unreadCount++;
                            }
                        }
                    }

                    // Sort in memory to avoid needing a Firestore Composite Index
                    java.util.Collections.sort(notifications, (n1, n2) -> {
                        if (n1.getCreatedAt() == null || n2.getCreatedAt() == null) return 0;
                        return n2.getCreatedAt().compareTo(n1.getCreatedAt());
                    });

                    adapter.setNotifications(notifications);
                    updateUnreadCount(unreadCount);
                    showLoading(false);

                    if (notifications.isEmpty()) {
                        if (currentFilter.equals("ALL")) {
                            seedWelcomeNotification(userId);
                        } else {
                            showEmptyState(true);
                        }
                    } else {
                        showEmptyState(false);
                    }
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Lỗi tải thông báo: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void markAsRead(Notification notification) {
        if (auth.getCurrentUser() == null) return;

        Map<String, Object> updates = new HashMap<>();
        updates.put("isRead", true);

        db.collection("notifications")
                .document(notification.getNotificationId())
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    notification.setRead(true);
                    adapter.notifyDataSetChanged();
                    updateUnreadCountFromList();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Lỗi cập nhật: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void markAllAsRead() {
        if (auth.getCurrentUser() == null) return;

        String userId = auth.getCurrentUser().getUid();

        db.collection("notifications")
                .whereEqualTo("userId", userId)
                .whereEqualTo("isRead", false)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots.isEmpty()) {
                        Toast.makeText(this, "Không có thông báo chưa đọc",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        Map<String, Object> updates = new HashMap<>();
                        updates.put("isRead", true);
                        document.getReference().update(updates);
                    }

                    Toast.makeText(this, "Đã đánh dấu tất cả là đã đọc",
                            Toast.LENGTH_SHORT).show();
                    loadNotifications();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Lỗi: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void handleNotificationClick(Notification notification) {
        Intent intent = new Intent(this, NotificationDetailActivity.class);
        intent.putExtra("title", notification.getTitle());
        intent.putExtra("message", notification.getMessage());
        intent.putExtra("type", notification.getType());
        intent.putExtra("relatedId", notification.getRelatedId());
        if (notification.getCreatedAt() != null) {
            intent.putExtra("timestamp", notification.getCreatedAt().getTime());
        }
        startActivity(intent);
        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
    }

    private void updateUnreadCount(int count) {
        if (count == 0) {
            tvUnreadCount.setText("Không có thông báo chưa đọc");
        } else if (count == 1) {
            tvUnreadCount.setText("1 thông báo chưa đọc");
        } else {
            tvUnreadCount.setText(count + " thông báo chưa đọc");
        }
    }

    private void updateUnreadCountFromList() {
        int unreadCount = 0;
        for (Notification notification : adapter.getNotifications()) {
            if (!notification.isRead()) {
                unreadCount++;
            }
        }
        updateUnreadCount(unreadCount);
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        rvNotifications.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    private void showEmptyState(boolean show) {
        layoutEmpty.setVisibility(show ? View.VISIBLE : View.GONE);
        rvNotifications.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    private void seedWelcomeNotification(String userId) {
        com.kiennguyen.vinabank.utils.NotificationHelper.sendNotification(
            userId,
            "Chào mừng bạn đến với VinaBank",
            "Cảm ơn bạn đã tin dùng ứng dụng VinaBank. Chúng tôi sẽ cập nhật các thông tin giao dịch và bảo mật mới nhất của bạn tại đây.",
            "SYSTEM",
            null,
            new com.kiennguyen.vinabank.utils.NotificationHelper.NotificationCallback() {
                @Override
                public void onSuccess() {
                    loadNotifications(); // Reload to show the seeded notification
                }

                @Override
                public void onFailure(String error) {}
            }
        );
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
    }
}
