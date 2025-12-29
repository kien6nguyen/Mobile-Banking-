package com.kiennguyen.vinabank.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.models.UserType;

public class LoginViewModel extends ViewModel {

    // Firebase instances - khai báo một lần duy nhất
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    private final MutableLiveData<LoginState> loginState = new MutableLiveData<>();
    private final MutableLiveData<UserType> userType = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isVerified = new MutableLiveData<>();
    private final MutableLiveData<Boolean> requiresPasswordChange = new MutableLiveData<>();
    private final MutableLiveData<com.kiennguyen.vinabank.models.User> currentUser = new MutableLiveData<>();

    public LiveData<LoginState> getLoginState() {
        return loginState;
    }

    public LiveData<UserType> getUserType() {
        return userType;
    }

    public LiveData<Boolean> getIsVerified() {
        return isVerified;
    }

    public LiveData<Boolean> getRequiresPasswordChange() {
        return requiresPasswordChange;
    }

    public LiveData<com.kiennguyen.vinabank.models.User> getCurrentUser() {
        return currentUser;
    }

    public void loginWithEmail(String email, String password) {
        loginState.setValue(LoginState.LOADING);

        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            FirebaseUser user = auth.getCurrentUser();
                            if (user != null) {
                                fetchUserData(user.getUid());
                            } else {
                                loginState.setValue(LoginState.error("Đăng nhập thất bại"));
                            }
                        } else {
                            String errorMessage = task.getException() != null ?
                                    task.getException().getMessage() : "Đăng nhập thất bại";
                            loginState.setValue(LoginState.error(errorMessage));
                        }
                    }
                });
    }

    private void fetchUserData(String userId) {
        db.collection("users").document(userId).get()
                .addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                    @Override
                    public void onComplete(Task<DocumentSnapshot> task) {
                        if (task.isSuccessful()) {
                            DocumentSnapshot document = task.getResult();
                            if (document != null && document.exists()) {
                                String userTypeString = document.getString("userType");
                                UserType type = "BANK_OFFICER".equals(userTypeString) ?
                                        UserType.BANK_OFFICER : UserType.CUSTOMER;
                                userType.setValue(type);
                                
                                boolean verified = document.contains("isVerified") && Boolean.TRUE.equals(document.getBoolean("isVerified"));
                                isVerified.setValue(verified);

                                boolean forceChange = document.contains("requiresPasswordChange") && Boolean.TRUE.equals(document.getBoolean("requiresPasswordChange"));
                                requiresPasswordChange.setValue(forceChange);
                                
                                com.kiennguyen.vinabank.models.User user = document.toObject(com.kiennguyen.vinabank.models.User.class);
                                currentUser.setValue(user);
                                
                                loginState.setValue(LoginState.SUCCESS);
                            } else {
                                loginState.setValue(LoginState.error("Không tìm thấy dữ liệu người dùng"));
                            }
                        } else {
                            loginState.setValue(LoginState.error("Lỗi khi tải dữ liệu người dùng"));
                        }
                    }
                });
    }

    public void resetPassword(String email) {
        auth.sendPasswordResetEmail(email)
                .addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(Task<Void> task) {
                        if (task.isSuccessful()) {
                            loginState.setValue(LoginState.RESET_EMAIL_SENT);
                        } else {
                            loginState.setValue(LoginState.error("Gửi email reset thất bại"));
                        }
                    }
                });
    }

    // Phương thức tiện ích
    public boolean isUserLoggedIn() {
        return auth.getCurrentUser() != null;
    }

    public String getCurrentUserId() {
        return auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
    }
    public void checkCurrentUser() {
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            loginState.setValue(LoginState.LOADING);
            fetchUserData(user.getUid());
        } else {
            loginState.setValue(LoginState.error("Vui lòng đăng nhập bằng mật khẩu trước"));
        }
    }
}