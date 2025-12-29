package com.kiennguyen.vinabank.repositories;

import android.util.Log;
import androidx.annotation.NonNull;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.kiennguyen.vinabank.models.Transaction;
import com.kiennguyen.vinabank.models.TransactionStatus;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

public class TransactionRepository {
    
    private static final String TAG = "TransactionRepository";
    private static final String COLLECTION_TRANSACTIONS = "transactions";
    
    private final FirebaseFirestore db;
    private final AccountRepository accountRepository;

    public interface TransactionCallback {
        void onSuccess(Transaction transaction);
        void onFailure(String error);
    }

    public interface TransactionsCallback {
        void onSuccess(List<Transaction> transactions);
        void onFailure(String error);
    }

    public interface ValidationCallback {
        void onValid();
        void onInvalid(String reason);
    }

    public TransactionRepository() {
        this.db = FirebaseFirestore.getInstance();
        this.accountRepository = new AccountRepository();
    }

    /**
     * Create a new transaction
     */
    public void createTransaction(Transaction transaction, TransactionCallback callback) {
        // Validate transaction first
        validateTransaction(transaction, new ValidationCallback() {
            @Override
            public void onValid() {
                db.collection(COLLECTION_TRANSACTIONS)
                        .document(transaction.getTransactionId())
                        .set(transaction)
                        .addOnSuccessListener(aVoid -> {
                            Log.d(TAG, "Transaction created successfully");
                            callback.onSuccess(transaction);
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Error creating transaction", e);
                            callback.onFailure("Failed to create transaction: " + e.getMessage());
                        });
            }

            @Override
            public void onInvalid(String reason) {
                callback.onFailure(reason);
            }
        });
    }

    /**
     * Validate transaction before processing
     */
    public void validateTransaction(Transaction transaction, ValidationCallback callback) {
        // Check if amount is valid
        if (transaction.getAmount() <= 0) {
            callback.onInvalid("Invalid transaction amount");
            return;
        }

        // Check if from account exists and has sufficient balance
        accountRepository.getAccountById(transaction.getFromAccountId(), new AccountRepository.AccountCallback() {
            @Override
            public void onSuccess(com.kiennguyen.vinabank.models.BankAccount account) {
                if (!account.isActive()) {
                    callback.onInvalid("Source account is not active");
                    return;
                }

                if (account.getBalance() < transaction.getAmount()) {
                    callback.onInvalid("Insufficient balance");
                    return;
                }

                // Check if 2FA is required for high-value transactions
                if (transaction.getAmount() > 10000000 && !transaction.is2FAVerified()) {
                    callback.onInvalid("2FA verification required for high-value transactions");
                    return;
                }

                // Check if face verification is required
                if (transaction.isRequiresFaceVerification() && !transaction.isFaceVerified()) {
                    callback.onInvalid("Face verification required");
                    return;
                }

                callback.onValid();
            }

            @Override
            public void onFailure(String error) {
                callback.onInvalid("Source account validation failed: " + error);
            }
        });
    }

    /**
     * Process transaction (update balances)
     */
    public void processTransaction(Transaction transaction, TransactionCallback callback) {
        // Get source account
        accountRepository.getAccountById(transaction.getFromAccountId(), new AccountRepository.AccountCallback() {
            @Override
            public void onSuccess(com.kiennguyen.vinabank.models.BankAccount fromAccount) {
                double newFromBalance = fromAccount.getBalance() - transaction.getAmount();
                
                // Update source account balance
                accountRepository.updateBalance(transaction.getFromAccountId(), newFromBalance, new AccountRepository.AccountCallback() {
                    @Override
                    public void onSuccess(com.kiennguyen.vinabank.models.BankAccount account) {
                        // If internal transfer, update destination account
                        if (transaction.getToAccountId() != null && !transaction.getToAccountId().isEmpty()) {
                            accountRepository.getAccountById(transaction.getToAccountId(), new AccountRepository.AccountCallback() {
                                @Override
                                public void onSuccess(com.kiennguyen.vinabank.models.BankAccount toAccount) {
                                    double newToBalance = toAccount.getBalance() + transaction.getAmount();
                                    accountRepository.updateBalance(transaction.getToAccountId(), newToBalance, new AccountRepository.AccountCallback() {
                                        @Override
                                        public void onSuccess(com.kiennguyen.vinabank.models.BankAccount account) {
                                            // Update transaction status
                                            updateTransactionStatus(transaction.getTransactionId(), TransactionStatus.COMPLETED, callback);
                                        }

                                        @Override
                                        public void onFailure(String error) {
                                            // Rollback source account
                                            accountRepository.updateBalance(transaction.getFromAccountId(), fromAccount.getBalance(), new AccountRepository.AccountCallback() {
                                                @Override
                                                public void onSuccess(com.kiennguyen.vinabank.models.BankAccount account) {
                                                    callback.onFailure("Failed to update destination account: " + error);
                                                }

                                                @Override
                                                public void onFailure(String error) {
                                                    callback.onFailure("Transaction failed and rollback failed: " + error);
                                                }
                                            });
                                        }
                                    });
                                }

                                @Override
                                public void onFailure(String error) {
                                    callback.onFailure("Destination account not found: " + error);
                                }
                            });
                        } else {
                            // External transfer or withdrawal
                            updateTransactionStatus(transaction.getTransactionId(), TransactionStatus.COMPLETED, callback);
                        }
                    }

                    @Override
                    public void onFailure(String error) {
                        callback.onFailure("Failed to update source account: " + error);
                    }
                });
            }

            @Override
            public void onFailure(String error) {
                callback.onFailure("Source account not found: " + error);
            }
        });
    }

    /**
     * Update transaction status
     */
    public void updateTransactionStatus(String transactionId, TransactionStatus status, TransactionCallback callback) {
        db.collection(COLLECTION_TRANSACTIONS)
                .document(transactionId)
                .update("status", status, "completedAt", new Date())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Transaction status updated");
                    getTransactionById(transactionId, callback);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating transaction status", e);
                    callback.onFailure("Failed to update status: " + e.getMessage());
                });
    }

    /**
     * Get transaction by ID
     */
    public void getTransactionById(String transactionId, TransactionCallback callback) {
        db.collection(COLLECTION_TRANSACTIONS)
                .document(transactionId)
                .get()
                .addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null) {
                            Transaction transaction = task.getResult().toObject(Transaction.class);
                            if (transaction != null) {
                                callback.onSuccess(transaction);
                            } else {
                                callback.onFailure("Transaction not found");
                            }
                        } else {
                            callback.onFailure("Failed to get transaction: " + task.getException());
                        }
                    }
                });
    }

    /**
     * Get transaction history for an account
     */
    public void getTransactionHistory(String accountId, TransactionsCallback callback) {
        db.collection(COLLECTION_TRANSACTIONS)
                .whereEqualTo("fromAccountId", accountId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null) {
                            List<Transaction> transactions = new ArrayList<>();
                            for (DocumentSnapshot doc : task.getResult()) {
                                Transaction transaction = doc.toObject(Transaction.class);
                                if (transaction != null) {
                                    transactions.add(transaction);
                                }
                            }
                            callback.onSuccess(transactions);
                        } else {
                            callback.onFailure("Failed to get transactions: " + task.getException());
                        }
                    }
                });
    }

    /**
     * Get all transactions (incoming and outgoing) for an account
     */
    public void getAllTransactionsForAccount(String accountId, TransactionsCallback callback) {
        db.collection(COLLECTION_TRANSACTIONS)
                .whereEqualTo("fromAccountId", accountId)
                .get()
                .addOnSuccessListener(outDocs -> {
                    List<Transaction> allTransactions = new ArrayList<>();
                    for (DocumentSnapshot doc : outDocs) {
                        Transaction t = doc.toObject(Transaction.class);
                        if (t != null) {
                            t.setTransactionId(doc.getId());
                            allTransactions.add(t);
                        }
                    }

                    db.collection(COLLECTION_TRANSACTIONS)
                            .whereEqualTo("toAccountId", accountId)
                            .get()
                            .addOnSuccessListener(inDocs -> {
                                for (DocumentSnapshot doc : inDocs) {
                                    Transaction t = doc.toObject(Transaction.class);
                                    if (t != null) {
                                        t.setTransactionId(doc.getId());
                                        // Simple deduplication
                                        boolean exists = false;
                                        for (Transaction existing : allTransactions) {
                                            if (existing.getTransactionId() != null && existing.getTransactionId().equals(t.getTransactionId())) {
                                                exists = true;
                                                break;
                                            }
                                        }
                                        if (!exists) allTransactions.add(t);
                                    }
                                }

                                // Sort DESC by date
                                Collections.sort(allTransactions, (t1, t2) -> {
                                    if (t1.getCreatedAt() == null || t2.getCreatedAt() == null) return 0;
                                    return t2.getCreatedAt().compareTo(t1.getCreatedAt());
                                });

                                callback.onSuccess(allTransactions);
                            })
                            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }
}
