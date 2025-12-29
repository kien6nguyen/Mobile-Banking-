package com.kiennguyen.vinabank.services;

import com.kiennguyen.vinabank.models.Transaction;

public interface PaymentService {
    
    interface PaymentCallback {
        void onPaymentSuccess(String transactionId, String paymentReference);
        void onPaymentFailure(String errorMessage);
        void onPaymentPending(String transactionId);
        
        // New callback for redirect-based payments (like VNPay)
        default void onPaymentUrlCreated(String paymentUrl) {
            // Default implementation for backward compatibility
        }
    }

    /**
     * Create a payment transaction
     */
    void createPayment(Transaction transaction, PaymentCallback callback);

    /**
     * Verify a payment transaction
     */
    void verifyPayment(String transactionId, String paymentReference, PaymentCallback callback);

    /**
     * Get payment status
     */
    void getPaymentStatus(String transactionId, PaymentCallback callback);

    /**
     * Cancel a payment transaction
     */
    void cancelPayment(String transactionId, PaymentCallback callback);

    /**
     * Get payment gateway name
     */
    String getGatewayName();
}
