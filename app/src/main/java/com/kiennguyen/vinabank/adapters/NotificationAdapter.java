package com.kiennguyen.vinabank.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.models.Notification;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder> {

    private List<Notification> notifications = new ArrayList<>();
    private OnNotificationClickListener listener;

    public interface OnNotificationClickListener {
        void onNotificationClick(Notification notification);
    }

    public void setOnNotificationClickListener(OnNotificationClickListener listener) {
        this.listener = listener;
    }

    public void setNotifications(List<Notification> notifications) {
        this.notifications = notifications;
        notifyDataSetChanged();
    }

    public List<Notification> getNotifications() {
        return notifications;
    }

    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new NotificationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NotificationViewHolder holder, int position) {
        Notification notification = notifications.get(position);
        holder.bind(notification);
    }

    @Override
    public int getItemCount() {
        return notifications.size();
    }

    class NotificationViewHolder extends RecyclerView.ViewHolder {
        private CardView cardNotification;
        private CardView cardIcon;
        private ImageView ivIcon;
        private TextView tvTitle;
        private TextView tvMessage;
        private TextView tvTime;
        private View viewUnreadIndicator;

        public NotificationViewHolder(@NonNull View itemView) {
            super(itemView);
            cardNotification = itemView.findViewById(R.id.cardNotification);
            cardIcon = itemView.findViewById(R.id.cardIcon);
            ivIcon = itemView.findViewById(R.id.ivNotificationIcon);
            tvTitle = itemView.findViewById(R.id.tvNotificationTitle);
            tvMessage = itemView.findViewById(R.id.tvNotificationMessage);
            tvTime = itemView.findViewById(R.id.tvNotificationTime);
            viewUnreadIndicator = itemView.findViewById(R.id.viewUnreadIndicator);
        }

        public void bind(Notification notification) {
            tvTitle.setText(notification.getTitle());
            tvMessage.setText(notification.getMessage());
            tvTime.setText(getTimeAgo(notification.getCreatedAt()));

            // Set icon and color based on type
            int iconRes;
            int colorRes;
            switch (notification.getType()) {
                case "TRANSACTION":
                    iconRes = R.drawable.ic_transfer;
                    colorRes = Color.parseColor("#10B981"); // Success green
                    break;
                case "SECURITY":
                    iconRes = R.drawable.ic_lock;
                    colorRes = Color.parseColor("#EF4444"); // Danger red
                    break;
                case "PROMOTION":
                    iconRes = R.drawable.ic_more;
                    colorRes = Color.parseColor("#F59E0B"); // Warning amber
                    break;
                default: // SYSTEM
                    iconRes = R.drawable.ic_notifications;
                    colorRes = Color.parseColor("#183469"); // Primary navy
                    break;
            }

            ivIcon.setImageResource(iconRes);
            cardIcon.setCardBackgroundColor(colorRes);

            // Show/hide unread indicator
            if (notification.isRead()) {
                viewUnreadIndicator.setVisibility(View.GONE);
                cardNotification.setCardBackgroundColor(Color.WHITE);
            } else {
                viewUnreadIndicator.setVisibility(View.VISIBLE);
                cardNotification.setCardBackgroundColor(Color.parseColor("#F1F5F9"));
            }

            // Click listener
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onNotificationClick(notification);
                }
            });
        }

        private String getTimeAgo(Date date) {
            if (date == null) return "";

            long timeInMillis = date.getTime();
            long now = System.currentTimeMillis();
            long diff = now - timeInMillis;

            long seconds = TimeUnit.MILLISECONDS.toSeconds(diff);
            long minutes = TimeUnit.MILLISECONDS.toMinutes(diff);
            long hours = TimeUnit.MILLISECONDS.toHours(diff);
            long days = TimeUnit.MILLISECONDS.toDays(diff);

            if (seconds < 60) {
                return "Vừa xong";
            } else if (minutes < 60) {
                return minutes + " phút trước";
            } else if (hours < 24) {
                return hours + " giờ trước";
            } else if (days < 7) {
                return days + " ngày trước";
            } else {
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                return sdf.format(date);
            }
        }
    }
}
