package com.kiennguyen.vinabank.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.models.Transaction;
import com.kiennguyen.vinabank.models.TransactionStatus;
import com.kiennguyen.vinabank.models.TransactionType;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class TransferViewModel extends ViewModel {

    // Firebase instances
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    private final MutableLiveData<List<BankAccount>> userAccounts = new MutableLiveData<>();
    private final MutableLiveData<Boolean> otpVerificationResult = new MutableLiveData<>();
    private final MutableLiveData<Boolean> transferResult = new MutableLiveData<>();
    private final MutableLiveData<String> targetAccountName = new MutableLiveData<>();
    private final MutableLiveData<String> userPin = new MutableLiveData<>();

    private String generatedOTP;

    public LiveData<String> getTargetAccountName() {
        return targetAccountName;
    }

    public LiveData<List<BankAccount>> getUserAccounts() {
        return userAccounts;
    }

    public LiveData<Boolean> getOtpVerificationResult() {
        return otpVerificationResult;
    }

    public LiveData<Boolean> getTransferResult() {
        return transferResult;
    }

    public LiveData<String> getUserPin() {
        return userPin;
    }

    public void setGeneratedOTP(String otp) {
        this.generatedOTP = otp;
    }

    public void loadUserAccounts() {
        String userId = getCurrentUserId();
        if (userId == null) return;

        db.collection("accounts")
                .whereEqualTo("userId", userId)
                .whereEqualTo("accountType", com.kiennguyen.vinabank.models.AccountType.CHECKING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<BankAccount> accounts = new ArrayList<>();
                    if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                        for (DocumentSnapshot document : queryDocumentSnapshots.getDocuments()) {
                            BankAccount account = document.toObject(BankAccount.class);
                            if (account != null && account.isActive()) {
                                account.setAccountId(document.getId());
                                accounts.add(account);
                            }
                        }
                    }
                    userAccounts.setValue(accounts);
                })
                .addOnFailureListener(e -> {
                    userAccounts.setValue(new ArrayList<>());
                });
    }

    public void loadUserPin() {
        String userId = getCurrentUserId();
        if (userId == null) return;

        db.collection("users").document(userId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        userPin.setValue(documentSnapshot.getString("transactionPin"));
                    } else {
                        userPin.setValue(null);
                    }
                })
                .addOnFailureListener(e -> userPin.setValue(null));
    }

    public void lookupTargetAccountName(String accountNumber) {
        if (accountNumber == null || accountNumber.length() < 8) {
            targetAccountName.setValue(null);
            return;
        }

        db.collection("accounts")
                .whereEqualTo("accountNumber", accountNumber)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                        String userId = queryDocumentSnapshots.getDocuments().get(0).getString("userId");
                        if (userId != null) {
                            db.collection("users").document(userId).get()
                                    .addOnSuccessListener(userDoc -> {
                                        if (userDoc.exists()) {
                                            String fullName = userDoc.getString("fullName");
                                            targetAccountName.setValue(fullName != null ? fullName.toUpperCase() : "Unknown");
                                        } else {
                                            targetAccountName.setValue(null);
                                        }
                                    })
                                    .addOnFailureListener(e -> targetAccountName.setValue(null));
                        } else {
                            targetAccountName.setValue(null);
                        }
                    } else {
                        targetAccountName.setValue(null);
                    }
                })
                .addOnFailureListener(e -> targetAccountName.setValue(null));
    }

    public void verifyOTP(String enteredOTP) {
        boolean isValid = generatedOTP != null && generatedOTP.equals(enteredOTP);
        otpVerificationResult.setValue(isValid);
    }

    public void executeTransaction(String fromAccountId, String toAccountNumber, double amount, String description) {
        if ("BILL_PROVIDER".equals(toAccountNumber)) {
            performBillPayment(fromAccountId, amount, description);
            return;
        }

        // Tìm tài khoản đích từ số tài khoản
        db.collection("accounts")
                .whereEqualTo("accountNumber", toAccountNumber)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        String toAccountId = null;
                        for (DocumentSnapshot doc : queryDocumentSnapshots) {
                            BankAccount acc = doc.toObject(BankAccount.class);
                            if (acc != null && acc.isActive()) {
                                toAccountId = doc.getId();
                                break;
                            }
                        }

                        if (toAccountId != null) {
                            performFundsTransfer(fromAccountId, toAccountId, amount, description);
                        } else {
                            transferResult.setValue(false);
                        }
                    } else {
                        transferResult.setValue(false);
                    }
                })
                .addOnFailureListener(e -> {
                    transferResult.setValue(false);
                });
    }

    private void performFundsTransfer(String fromAccountId, String toAccountId, double amount, String description) {
        db.collection("accounts").document(fromAccountId).get().addOnSuccessListener(fromDoc -> {
            BankAccount fromAcc = fromDoc.toObject(BankAccount.class);
            if (fromAcc == null) { transferResult.setValue(false); return; }

            db.collection("accounts").document(toAccountId).get().addOnSuccessListener(toDoc -> {
                BankAccount toAcc = toDoc.toObject(BankAccount.class);
                if (toAcc == null) { transferResult.setValue(false); return; }

                db.collection("users").document(fromAcc.getUserId()).get().addOnSuccessListener(fuDoc -> {
                    String fromName = fuDoc.getString("fullName");
                    db.collection("users").document(toAcc.getUserId()).get().addOnSuccessListener(tuDoc -> {
                        String toName = tuDoc.getString("fullName");

                        if (fromAcc.getBalance() >= amount) {
                            executeEnhancedFirestoreTransaction(fromAcc, toAcc, fromName, toName, amount, description);
                        } else {
                            transferResult.setValue(false);
                        }
                    });
                });
            });
        });
    }

    private void executeEnhancedFirestoreTransaction(BankAccount fromAcc, BankAccount toAcc, String fromName, String toName, double amount, String description) {
        db.runTransaction(transaction -> {
            DocumentSnapshot toSnap = transaction.get(db.collection("accounts").document(toAcc.getAccountId()));
            double currentToBalance = toSnap.getDouble("balance") != null ? toSnap.getDouble("balance") : 0.0;

            transaction.update(db.collection("accounts").document(fromAcc.getAccountId()), "balance", fromAcc.getBalance() - amount);
            transaction.update(db.collection("accounts").document(toAcc.getAccountId()), "balance", currentToBalance + amount);

            Transaction record = new Transaction();
            record.setTransactionId(java.util.UUID.randomUUID().toString());
            record.setFromAccountId(fromAcc.getAccountId());
            record.setToAccountId(toAcc.getAccountId());
            record.setFromUserId(fromAcc.getUserId());
            record.setToUserId(toAcc.getUserId());
            record.setFromAccountNumber(fromAcc.getAccountNumber());
            record.setToAccountNumber(toAcc.getAccountNumber());
            record.setFromAccountName(fromName);
            record.setToAccountName(toName);
            record.setAmount(amount);
            record.setCurrency("VND");
            record.setDescription(description);
            record.setTransactionType(TransactionType.TRANSFER);
            record.setStatus(TransactionStatus.COMPLETED);
            record.setCreatedAt(new Date());
            record.setCompletedAt(new Date());

            transaction.set(db.collection("transactions").document(record.getTransactionId()), record);
            return null;
        }).addOnSuccessListener(aVoid -> {
            sendTransferNotifications(fromAcc.getAccountId(), toAcc.getAccountId(), amount, description);
            transferResult.setValue(true);
        }).addOnFailureListener(e -> transferResult.setValue(false));
    }


    private void sendTransferNotifications(String fromAccountId, String toAccountId, double amount, String description) {
        // Notify Sender
        db.collection("accounts").document(fromAccountId).get().addOnSuccessListener(doc -> {
            String userId = doc.getString("userId");
            if (userId != null) {
                com.kiennguyen.vinabank.utils.NotificationHelper.sendTransactionNotification(
                    userId, amount, "TRANSFER", false, description
                );
            }
        });

        // Notify Receiver
        db.collection("accounts").document(toAccountId).get().addOnSuccessListener(doc -> {
            String userId = doc.getString("userId");
            if (userId != null) {
                com.kiennguyen.vinabank.utils.NotificationHelper.sendTransactionNotification(
                    userId, amount, "TRANSFER", true, description
                );
            }
        });
    }

    private void performBillPayment(String fromAccountId, double amount, String description) {
        db.collection("accounts").document(fromAccountId).get()
                .addOnSuccessListener(doc -> {
                    BankAccount fromAccount = doc.toObject(BankAccount.class);
                    if (fromAccount != null) {
                        db.collection("users").document(fromAccount.getUserId()).get().addOnSuccessListener(uDoc -> {
                            String fromName = uDoc.getString("fullName");
                            if (fromAccount.getBalance() >= amount) {
                                executeEnhancedBillTransaction(fromAccount, fromName, amount, description);
                            } else {
                                transferResult.setValue(false);
                            }
                        });
                    } else {
                        transferResult.setValue(false);
                    }
                })
                .addOnFailureListener(e -> transferResult.setValue(false));
    }

    private void executeEnhancedBillTransaction(BankAccount fromAcc, String fromName, double amount, String description) {
        db.runTransaction(transaction -> {
            transaction.update(db.collection("accounts").document(fromAcc.getAccountId()), "balance", fromAcc.getBalance() - amount);

            Transaction record = new Transaction();
            record.setTransactionId(java.util.UUID.randomUUID().toString());
            record.setFromAccountId(fromAcc.getAccountId());
            record.setToAccountId("BILL_PROVIDER");
            record.setFromUserId(fromAcc.getUserId());
            record.setToUserId("SYSTEM");
            record.setFromAccountNumber(fromAcc.getAccountNumber());
            record.setToAccountNumber("SYSTEM");
            record.setFromAccountName(fromName);
            record.setToAccountName(description); // Use description as receiver name for bills
            record.setAmount(amount);
            record.setCurrency("VND");
            record.setDescription(description);
            record.setTransactionType(TransactionType.BILL_PAYMENT);
            record.setStatus(TransactionStatus.COMPLETED);
            record.setCreatedAt(new Date());
            record.setCompletedAt(new Date());

            transaction.set(db.collection("transactions").document(record.getTransactionId()), record);
            return null;
        }).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                sendBillNotification(fromAcc.getAccountId(), amount, description);
            }
            transferResult.setValue(task.isSuccessful());
        });
    }


    private void sendBillNotification(String fromAccountId, double amount, String description) {
        db.collection("accounts").document(fromAccountId).get().addOnSuccessListener(doc -> {
            String userId = doc.getString("userId");
            if (userId != null) {
                com.kiennguyen.vinabank.utils.NotificationHelper.sendNotification(
                    userId,
                    "Thanh toán hóa đơn thành công",
                    String.format("Bạn đã thanh toán thành công %,.0f VND cho %s.", amount, description),
                    "TRANSACTION",
                    null,
                    null
                );
            }
        });
    }

    private Transaction createTransactionRecord(String fromAccountId, String toAccountId, double amount, String description) {
        Transaction transaction = new Transaction();
        transaction.setFromAccountId(fromAccountId);
        transaction.setToAccountId(toAccountId);
        transaction.setAmount(amount);
        transaction.setCurrency("VND");
        transaction.setDescription(description);
        transaction.setTransactionType(TransactionType.TRANSFER);
        transaction.setStatus(TransactionStatus.COMPLETED);
        transaction.setCreatedAt(new Date());
        transaction.setCompletedAt(new Date());
        return transaction;
    }

    // Phương thức tiện ích
    public String getCurrentUserId() {
        return auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
    }

    public void generateTestOTP() {
        setGeneratedOTP("123456");
    }
}