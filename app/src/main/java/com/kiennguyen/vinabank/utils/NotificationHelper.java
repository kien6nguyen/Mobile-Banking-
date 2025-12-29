package com.kiennguyen.vinabank.utils;

import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.models.Notification;

import java.util.Date;
import java.util.UUID;

public class NotificationHelper {

    private static final String COLLECTION_NAME = "notifications";

    public interface NotificationCallback {
        void onSuccess();
        void onFailure(String error);
    }

    public static void sendNotification(String userId, String title, String message, String type, String relatedId, NotificationCallback callback) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        
        String notificationId = UUID.randomUUID().toString();
        Notification notification = new Notification(
                notificationId,
                userId,
                title,
                message,
                type,
                false, // isRead
                new Date(),
                relatedId
        );

        db.collection(COLLECTION_NAME).document(notificationId)
                .set(notification)
                .addOnSuccessListener(aVoid -> {
                    if (callback != null) callback.onSuccess();
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onFailure(e.getMessage());
                });
    }

    // Shortcut for transaction notifications
    public static void sendTransactionNotification(String userId, double amount, String type, boolean isCredit, String description) {
        String title = isCredit ? "Biến động số dư (+)" : "Biến động số dư (-)";
        String amountFormatted = String.format("%,.0f VND", amount);
        String message = String.format("Tài khoản của bạn vừa %s %s. Nội dung: %s", 
                isCredit ? "được cộng" : "bị trừ", 
                amountFormatted, 
                description);
        
        sendNotification(userId, title, message, "TRANSACTION", null, null);
    }
    
    // Shortcut for security notifications
    public static void sendSecurityNotification(String userId, String title, String message) {
        sendNotification(userId, title, message, "SECURITY", null, null);
    }
    
    // Shortcut for system notifications
    public static void sendSystemNotification(String userId, String title, String message) {
        sendNotification(userId, title, message, "SYSTEM", null, null);
    }
}
