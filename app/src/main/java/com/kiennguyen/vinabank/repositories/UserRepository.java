package com.kiennguyen.vinabank.repositories;

import androidx.annotation.NonNull;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.kiennguyen.vinabank.models.User;

public class UserRepository {

    private static final String COLLECTION_USERS = "users";
    private final FirebaseFirestore db;

    public interface UserCallback {
        void onSuccess(User user);
        void onFailure(String error);
    }

    public UserRepository() {
        this.db = FirebaseFirestore.getInstance();
    }

    public void getUserByEmail(String email, UserCallback callback) {
        db.collection(COLLECTION_USERS)
                .whereEqualTo("email", email)
                .limit(1)
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                            User user = task.getResult().getDocuments().get(0).toObject(User.class);
                            if (user != null) {
                                callback.onSuccess(user);
                            } else {
                                callback.onFailure("User not found");
                            }
                        } else {
                            callback.onFailure("User not found with this email");
                        }
                    }
                });
    }

    public void getUserById(String userId, UserCallback callback) {
        db.collection(COLLECTION_USERS).document(userId).get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    User user = task.getResult().toObject(User.class);
                     if (user != null) {
                        callback.onSuccess(user);
                    } else {
                        callback.onFailure("User not found");
                    }
                } else {
                    callback.onFailure("Failed to fetch user");
                }
            });
    }
}
