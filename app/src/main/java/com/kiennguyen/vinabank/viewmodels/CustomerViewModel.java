package com.kiennguyen.vinabank.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.models.Transaction;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class CustomerViewModel extends ViewModel {

    // Firebase instances
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    private final MutableLiveData<List<BankAccount>> accounts = new MutableLiveData<>();
    private final MutableLiveData<List<Transaction>> recentTransactions = new MutableLiveData<>();
    private final MutableLiveData<String> userName = new MutableLiveData<>();
    private final MutableLiveData<String> profilePictureUrl = new MutableLiveData<>();
    private final MutableLiveData<String> phoneNumber = new MutableLiveData<>();

    public LiveData<List<BankAccount>> getAccounts() {
        return accounts;
    }

    public LiveData<List<Transaction>> getRecentTransactions() {
        return recentTransactions;
    }

    public LiveData<String> getUserName() {
        return userName;
    }

    public LiveData<String> getProfilePictureUrl() {
        return profilePictureUrl;
    }

    public LiveData<String> getPhoneNumber() {
        return phoneNumber;
    }

    public void loadUserData(String userId) {
        db.collection("users").document(userId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String name = documentSnapshot.getString("fullName");
                        userName.setValue(name != null ? name : "Khách hàng");
                        
                        String phone = documentSnapshot.getString("phoneNumber");
                        phoneNumber.setValue(phone);
                        
                        String photoUrl = documentSnapshot.getString("profilePictureUrl");
                        profilePictureUrl.setValue(photoUrl);
                    } else {
                        userName.setValue("Khách hàng");
                    }
                })
                .addOnFailureListener(e -> {
                    userName.setValue("Khách hàng");
                });
    }

    public void loadAccounts(String userId) {
        db.collection("accounts")
                .whereEqualTo("userId", userId)
                .whereEqualTo("isActive", true)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<BankAccount> accountList = new ArrayList<>();
                    if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                        for (DocumentSnapshot document : queryDocumentSnapshots.getDocuments()) {
                            BankAccount account = document.toObject(BankAccount.class);
                            if (account != null) {
                                account.setAccountId(document.getId());
                                accountList.add(account);
                            }
                        }
                        accounts.setValue(accountList);
                    } else {
                        createSampleAccounts(userId);
                    }
                })
                .addOnFailureListener(e -> {
                    accounts.setValue(new ArrayList<>());
                });
    }

    public void loadRecentTransactions(String userId) {
        db.collection("transactions")
                .whereEqualTo("fromUserId", userId)
                .get()
                .addOnSuccessListener(outDocs -> {
                    List<Transaction> all = new ArrayList<>();
                    for (DocumentSnapshot doc : outDocs) {
                        Transaction t = doc.toObject(Transaction.class);
                        if (t != null) {
                            t.setTransactionId(doc.getId());
                            all.add(t);
                        }
                    }

                    db.collection("transactions")
                            .whereEqualTo("toUserId", userId)
                            .get()
                            .addOnSuccessListener(inDocs -> {
                                for (DocumentSnapshot doc : inDocs) {
                                    Transaction t = doc.toObject(Transaction.class);
                                    if (t != null) {
                                        t.setTransactionId(doc.getId());
                                        // Deduplicate
                                        boolean exists = false;
                                        for (Transaction existing : all) {
                                            if (existing.getTransactionId().equals(t.getTransactionId())) {
                                                exists = true;
                                                break;
                                            }
                                        }
                                        if (!exists) all.add(t);
                                    }
                                }

                                // Sort DESC
                                java.util.Collections.sort(all, (t1, t2) -> {
                                    if (t1.getCreatedAt() == null || t2.getCreatedAt() == null) return 0;
                                    return t2.getCreatedAt().compareTo(t1.getCreatedAt());
                                });

                                // Limit to 5
                                List<Transaction> limited = all.size() > 5 ? all.subList(0, 5) : all;
                                recentTransactions.setValue(limited);
                            });
                })
                .addOnFailureListener(e -> recentTransactions.setValue(new ArrayList<>()));
    }

    private void createSampleAccounts(String userId) {
        BankAccount checkingAccount = new BankAccount();
        checkingAccount.setUserId(userId);
        checkingAccount.setAccountNumber(generateAccountNumber());
        checkingAccount.setAccountType(com.kiennguyen.vinabank.models.AccountType.CHECKING);
        checkingAccount.setBalance(5000000.0);
        checkingAccount.setCurrency("VND");
        checkingAccount.setActive(true);
        checkingAccount.setCreatedAt(new Date());

        BankAccount savingAccount = new BankAccount();
        savingAccount.setUserId(userId);
        savingAccount.setAccountNumber(generateAccountNumber());
        savingAccount.setAccountType(com.kiennguyen.vinabank.models.AccountType.SAVING);
        savingAccount.setBalance(10000000.0);
        savingAccount.setCurrency("VND");
        savingAccount.setInterestRate(0.05);
        savingAccount.setActive(true);
        savingAccount.setCreatedAt(new Date());

        // Lưu lên Firestore
        db.collection("accounts").add(checkingAccount);
        db.collection("accounts").add(savingAccount);

        // Cập nhật LiveData
        List<BankAccount> newAccounts = new ArrayList<>();
        newAccounts.add(checkingAccount);
        newAccounts.add(savingAccount);
        accounts.setValue(newAccounts);
    }

    private String generateAccountNumber() {
        return String.valueOf((long) (Math.random() * 10000000000L));
    }

    // Phương thức tiện ích
    public String getCurrentUserId() {
        return auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
    }
}