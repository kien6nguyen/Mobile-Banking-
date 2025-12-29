package com.kiennguyen.vinabank.models;

import java.util.Date;
import com.google.firebase.firestore.PropertyName;

public class BankAccount {
    private String accountId;
    private String userId;
    private String accountNumber;
    private AccountType accountType;
    private double balance;
    private String currency;
    private Double interestRate;
    private Double monthlyPayment;
    private Date createdAt;
    @PropertyName("active")
    private boolean isActive;
    
    // New fields for Savings/Loan
    private Integer termMonths;
    private Date maturityDate;
    private Date nextDueDate;
    private Double penaltyRate;
    private String originAccountId;
    private String accountName;
    private String purpose;
    private String note;

    public BankAccount() {
    }

    public BankAccount(String accountId, String userId, String accountNumber,
                       AccountType accountType, double balance, String currency,
                       Double interestRate, Double monthlyPayment, Date createdAt,
                       boolean isActive) {
        this.accountId = accountId;
        this.userId = userId;
        this.accountNumber = accountNumber;
        this.accountType = accountType;
        this.balance = balance;
        this.currency = currency;
        this.interestRate = interestRate;
        this.monthlyPayment = monthlyPayment;
        this.createdAt = createdAt;
        this.isActive = isActive;
    }

    // Getters and Setters
    public String getAccountId() { return accountId; }
    public void setAccountId(String accountId) { this.accountId = accountId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

    public AccountType getAccountType() { return accountType; }
    public void setAccountType(AccountType accountType) { this.accountType = accountType; }

    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public Double getInterestRate() { return interestRate; }
    public void setInterestRate(Double interestRate) { this.interestRate = interestRate; }

    public Double getMonthlyPayment() { return monthlyPayment; }
    public void setMonthlyPayment(Double monthlyPayment) { this.monthlyPayment = monthlyPayment; }

    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }

    @PropertyName("active")
    public boolean isActive() { return isActive; }
    @PropertyName("active")
    public void setActive(boolean active) { isActive = active; }

    public Integer getTermMonths() { return termMonths; }
    public void setTermMonths(Integer termMonths) { this.termMonths = termMonths; }

    public Date getMaturityDate() { return maturityDate; }
    public void setMaturityDate(Date maturityDate) { this.maturityDate = maturityDate; }

    public Date getNextDueDate() { return nextDueDate; }
    public void setNextDueDate(Date nextDueDate) { this.nextDueDate = nextDueDate; }

    public Double getPenaltyRate() { return penaltyRate; }
    public void setPenaltyRate(Double penaltyRate) { this.penaltyRate = penaltyRate; }

    public String getOriginAccountId() { return originAccountId; }
    public void setOriginAccountId(String originAccountId) { this.originAccountId = originAccountId; }

    public String getAccountName() { return accountName; }
    public void setAccountName(String accountName) { this.accountName = accountName; }

    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}