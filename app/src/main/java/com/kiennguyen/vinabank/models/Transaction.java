package com.kiennguyen.vinabank.models;

import java.util.Date;

public class Transaction {
    private String transactionId;
    private String fromAccountId;
    private String toAccountId;
    private double amount;
    private String currency;
    private String description;
    private TransactionType transactionType;
    private TransactionStatus status;
    private String otpCode;
    private Date createdAt;
    private Date completedAt;
    
    // New fields for enhanced functionality
    private String externalBankName;
    private String externalBankCode;
    private String externalAccountNumber;
    private boolean requiresFaceVerification;
    private boolean isFaceVerified;
    private String paymentGatewayReference;
    private String paymentGateway; // "VNPAY" or "STRIPE"
    private boolean is2FAVerified;
    
    // User-centric fields for easier history querying
    private String fromUserId;
    private String toUserId;
    private String fromAccountName;
    private String toAccountName;
    private String fromAccountNumber;
    private String toAccountNumber;

    public Transaction() {
        // Default constructor required for Firestore
    }

    public Transaction(String transactionId, String fromAccountId, String toAccountId,
                       double amount, String currency, String description,
                       TransactionType transactionType, TransactionStatus status,
                       String otpCode, Date createdAt, Date completedAt) {
        this.transactionId = transactionId;
        this.fromAccountId = fromAccountId;
        this.toAccountId = toAccountId;
        this.amount = amount;
        this.currency = currency;
        this.description = description;
        this.transactionType = transactionType;
        this.status = status;
        this.otpCode = otpCode;
        this.createdAt = createdAt;
        this.completedAt = completedAt;
    }

    // Getters and Setters
    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }  // THÊM METHOD NÀY

    public String getFromAccountId() {
        return fromAccountId;
    }

    public void setFromAccountId(String fromAccountId) {
        this.fromAccountId = fromAccountId;
    }

    public String getToAccountId() {
        return toAccountId;
    }

    public void setToAccountId(String toAccountId) {
        this.toAccountId = toAccountId;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(TransactionType transactionType) {
        this.transactionType = transactionType;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public void setStatus(TransactionStatus status) {
        this.status = status;
    }

    public String getOtpCode() {
        return otpCode;
    }

    public void setOtpCode(String otpCode) {
        this.otpCode = otpCode;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public Date getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Date completedAt) {
        this.completedAt = completedAt;
    }

    public String getExternalBankName() { return externalBankName; }
    public void setExternalBankName(String externalBankName) { this.externalBankName = externalBankName; }

    public String getExternalBankCode() { return externalBankCode; }
    public void setExternalBankCode(String externalBankCode) { this.externalBankCode = externalBankCode; }

    public String getExternalAccountNumber() { return externalAccountNumber; }
    public void setExternalAccountNumber(String externalAccountNumber) { this.externalAccountNumber = externalAccountNumber; }

    public boolean isRequiresFaceVerification() { return requiresFaceVerification; }
    public void setRequiresFaceVerification(boolean requiresFaceVerification) { this.requiresFaceVerification = requiresFaceVerification; }

    public boolean isFaceVerified() { return isFaceVerified; }
    public void setFaceVerified(boolean faceVerified) { isFaceVerified = faceVerified; }

    public String getPaymentGatewayReference() { return paymentGatewayReference; }
    public void setPaymentGatewayReference(String paymentGatewayReference) { this.paymentGatewayReference = paymentGatewayReference; }

    public String getPaymentGateway() { return paymentGateway; }
    public void setPaymentGateway(String paymentGateway) { this.paymentGateway = paymentGateway; }

    public boolean is2FAVerified() { return is2FAVerified; }
    public void set2FAVerified(boolean is2FAVerified) { this.is2FAVerified = is2FAVerified; }

    public void setTimestamp(Date timestamp) {
        this.createdAt = timestamp;
    }

    public String getFromUserId() { return fromUserId; }
    public void setFromUserId(String fromUserId) { this.fromUserId = fromUserId; }

    public String getToUserId() { return toUserId; }
    public void setToUserId(String toUserId) { this.toUserId = toUserId; }

    public String getFromAccountName() { return fromAccountName; }
    public void setFromAccountName(String fromAccountName) { this.fromAccountName = fromAccountName; }

    public String getToAccountName() { return toAccountName; }
    public void setToAccountName(String toAccountName) { this.toAccountName = toAccountName; }

    public String getFromAccountNumber() { return fromAccountNumber; }
    public void setFromAccountNumber(String fromAccountNumber) { this.fromAccountNumber = fromAccountNumber; }

    public String getToAccountNumber() { return toAccountNumber; }
    public void setToAccountNumber(String toAccountNumber) { this.toAccountNumber = toAccountNumber; }
}