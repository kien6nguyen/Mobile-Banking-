package com.kiennguyen.vinabank.repositories;

import android.util.Log;
import androidx.annotation.NonNull;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.kiennguyen.vinabank.models.BankAccount;
import java.util.ArrayList;
import java.util.List;

public class AccountRepository {
    
    private static final String TAG = "AccountRepository";
    private static final String COLLECTION_ACCOUNTS = "accounts";
    
    private final FirebaseFirestore db;

    public interface AccountCallback {
        void onSuccess(BankAccount account);
        void onFailure(String error);
    }

    public interface AccountsCallback {
        void onSuccess(List<BankAccount> accounts);
        void onFailure(String error);
    }

    public AccountRepository() {
        this.db = FirebaseFirestore.getInstance();
    }

    /**
     * Get account by ID
     */
    public void getAccountById(String accountId, AccountCallback callback) {
        db.collection(COLLECTION_ACCOUNTS)
                .document(accountId)
                .get()
                .addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null) {
                            BankAccount account = task.getResult().toObject(BankAccount.class);
                            if (account != null) {
                                callback.onSuccess(account);
                            } else {
                                callback.onFailure("Account not found");
                            }
                        } else {
                            callback.onFailure("Failed to get account: " + task.getException());
                        }
                    }
                });
    }

    /**
     * Get all accounts for a user
     */
    public void getAccountsByUserId(String userId, AccountsCallback callback) {
        db.collection(COLLECTION_ACCOUNTS)
                .whereEqualTo("userId", userId)
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null) {
                            List<BankAccount> accounts = new ArrayList<>();
                            for (DocumentSnapshot doc : task.getResult()) {
                                BankAccount account = doc.toObject(BankAccount.class);
                                if (account != null && account.isActive()) { // Client-side filter
                                    accounts.add(account);
                                }
                            }
                            callback.onSuccess(accounts);
                        } else {
                            callback.onFailure("Failed to get accounts: " + task.getException());
                        }
                    }
                });
    }

    /**
     * Create a new account
     */
    public void createAccount(BankAccount account, AccountCallback callback) {
        db.collection(COLLECTION_ACCOUNTS)
                .document(account.getAccountId())
                .set(account)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Account created successfully");
                    callback.onSuccess(account);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating account", e);
                    callback.onFailure("Failed to create account: " + e.getMessage());
                });
    }

    /**
     * Update account balance
     */
    public void updateBalance(String accountId, double newBalance, AccountCallback callback) {
        db.collection(COLLECTION_ACCOUNTS)
                .document(accountId)
                .update("balance", newBalance)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Balance updated successfully");
                    getAccountById(accountId, callback);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating balance", e);
                    callback.onFailure("Failed to update balance: " + e.getMessage());
                });
    }

    /**
     * Update interest rate (for savings accounts)
     */
    public void updateInterestRate(String accountId, double newRate, AccountCallback callback) {
        db.collection(COLLECTION_ACCOUNTS)
                .document(accountId)
                .update("interestRate", newRate)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Interest rate updated successfully");
                    getAccountById(accountId, callback);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating interest rate", e);
                    callback.onFailure("Failed to update interest rate: " + e.getMessage());
                });
    }

    /**
     * Deactivate account
     */
    public void deactivateAccount(String accountId, AccountCallback callback) {
        db.collection(COLLECTION_ACCOUNTS)
                .document(accountId)
                .update("active", false)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Account deactivated successfully");
                    getAccountById(accountId, callback);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deactivating account", e);
                    callback.onFailure("Failed to deactivate account: " + e.getMessage());
                });
    }

    /**
     * Get account by account number
     */
    public void getAccountByAccountNumber(String accountNumber, AccountCallback callback) {
        db.collection(COLLECTION_ACCOUNTS)
                .whereEqualTo("accountNumber", accountNumber)
                .limit(1)
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                            BankAccount account = task.getResult().getDocuments().get(0).toObject(BankAccount.class);
                            if (account != null) {
                                callback.onSuccess(account);
                            } else {
                                callback.onFailure("Account not found");
                            }
                        } else {
                            callback.onFailure("Account not found");
                        }
                    }
                });
    }
}
