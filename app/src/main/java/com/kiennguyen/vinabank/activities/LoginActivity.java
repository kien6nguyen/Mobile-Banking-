package com.kiennguyen.vinabank.activities;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import com.kiennguyen.vinabank.databinding.ActivityLoginBinding;
import com.kiennguyen.vinabank.models.UserType;
import com.kiennguyen.vinabank.viewmodels.LoginState;
import com.kiennguyen.vinabank.viewmodels.LoginViewModel;
import com.kiennguyen.vinabank.R;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private LoginViewModel viewModel;
    private com.kiennguyen.vinabank.utils.BiometricAuthHelper biometricAuthHelper;
    private android.content.SharedPreferences preferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Load sharp background image
        com.bumptech.glide.Glide.with(this)
                .load(R.drawable.city)
                .centerCrop()
                .into(binding.ivBackground);

        // Setup Real-time Blur for the Login Card
        setupBlurView();

        viewModel = new ViewModelProvider(this).get(LoginViewModel.class);
        biometricAuthHelper = new com.kiennguyen.vinabank.utils.BiometricAuthHelper(this);
        preferences = getSharedPreferences("VinaBank_Settings", MODE_PRIVATE);
        FirebaseAuth.getInstance().getFirebaseAuthSettings().setAppVerificationDisabledForTesting(true);



        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            // If already logged in (firebase session), go mainly directly (or check biometric if needed)
            // But user requirement says: "Login implies entering pass or biometric again".
            // So we might let firebase session be valid but still require authentication UI.
            // For now, let's respect standard logout flow.
        }
        
        setupUI();
        checkLastLogin(); // CHECK LAST LOGIN
        observeViewModel();
        seedTestAccount(); // SEED DATA FOR TESTING
    }

    private void seedTestAccount() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        FirebaseAuth auth = FirebaseAuth.getInstance();
        
        // 1. Seed the Demo User in Auth and Firestore
        String demoEmail = "lethuychihr@gmail.com";
        String demoPass = "123456";
        String demoPin = "123456";
        
        // Use a background check to avoid blocking
        db.collection("users").whereEqualTo("email", demoEmail).get()
            .addOnSuccessListener(querySnapshot -> {
                if (querySnapshot == null || querySnapshot.isEmpty()) {
                    // Create in Auth (if not exists)
                    auth.createUserWithEmailAndPassword(demoEmail, demoPass)
                        .addOnSuccessListener(authResult -> {
                            String uid = authResult.getUser().getUid();
                            createDemoDataInFirestore(db, uid, demoEmail, demoPin);
                        })
                        .addOnFailureListener(e -> {
                            // User likely already exists in Auth, but profile might be missing in Firestore
                            auth.signInWithEmailAndPassword(demoEmail, demoPass)
                                .addOnSuccessListener(signInResult -> {
                                    createDemoDataInFirestore(db, signInResult.getUser().getUid(), demoEmail, demoPin);
                                });
                        });
                } else {
                    // User exists in Firestore, but let's ensure the account exists too
                    String uid = querySnapshot.getDocuments().get(0).getId();
                    createDemoDataInFirestore(db, uid, demoEmail, demoPin);
                }
            });

        // 2. Keep the previous test account as a target for transfer
        db.collection("accounts").whereEqualTo("accountNumber", "88888888").get()
            .addOnSuccessListener(querySnapshot -> {
                if (querySnapshot != null && querySnapshot.isEmpty()) {
                    // Create target receiver data
                    String testUserId = "test_user_seed_999";
                    com.kiennguyen.vinabank.models.User testUser = new com.kiennguyen.vinabank.models.User();
                    testUser.setUserId(testUserId);
                    testUser.setFullName("Nguyễn Văn Test");
                    testUser.setEmail("test@vinabank.com");
                    testUser.setUserType(UserType.CUSTOMER);
                    testUser.setVerified(true);
                    
                    db.collection("users").document(testUserId).set(testUser)
                        .addOnSuccessListener(aVoid -> {
                            com.kiennguyen.vinabank.models.BankAccount acc = new com.kiennguyen.vinabank.models.BankAccount();
                            acc.setAccountId("test_acc_seed_888");
                            acc.setUserId(testUserId);
                            acc.setAccountNumber("88888888");
                            acc.setAccountType(com.kiennguyen.vinabank.models.AccountType.CHECKING);
                            acc.setBalance(1000000.0);
                            acc.setCurrency("VND");
                            acc.setActive(true);
                            acc.setCreatedAt(new java.util.Date());
                            db.collection("accounts").document(acc.getAccountId()).set(acc);
                        });
                }
            });
    }

    private void createDemoDataInFirestore(FirebaseFirestore db, String uid, String email, String pin) {
        // Create User Profile
        com.kiennguyen.vinabank.models.User user = new com.kiennguyen.vinabank.models.User();
        user.setUserId(uid);
        user.setFullName("LE THUY CHI");
        user.setEmail(email);
        user.setUserType(UserType.CUSTOMER);
        user.setVerified(true);
        user.setTransactionPin(com.kiennguyen.vinabank.utils.HashUtils.hashSHA256(pin));
        user.setCreatedAt(new java.util.Date());
        
        db.collection("users").document(uid).set(user).addOnSuccessListener(v -> {
            // Create Bank Account
            com.kiennguyen.vinabank.models.BankAccount acc = new com.kiennguyen.vinabank.models.BankAccount();
            acc.setAccountId("demo_acc_" + uid.substring(0, 5));
            acc.setUserId(uid);
            acc.setAccountNumber("19008888");
            acc.setAccountType(com.kiennguyen.vinabank.models.AccountType.CHECKING);
            acc.setBalance(5000000.0);
            acc.setCurrency("VND");
            acc.setActive(true);
            acc.setCreatedAt(new java.util.Date());
            db.collection("accounts").document(acc.getAccountId()).set(acc);
        });
    }

    private void checkLastLogin() {
        String lastEmail = preferences.getString("last_login_email", null);
        if (lastEmail != null) {
            // Enable Quick Login Mode
            binding.tilEmail.setVisibility(View.GONE);
            binding.layoutWelcomeBack.setVisibility(View.VISIBLE);
            binding.layoutSignUp.setVisibility(View.GONE); // Hide signup when returning
            boolean biometricEnabled = preferences.getBoolean("biometric_enabled", false);
            if (biometricEnabled) {
                binding.btnBiometricLogin.setVisibility(View.VISIBLE);
            } else {
                binding.btnBiometricLogin.setVisibility(View.GONE);
            }


            
            String lastName = preferences.getString("last_login_name", "Khách hàng");
            binding.tvWelcomeName.setText(com.kiennguyen.vinabank.utils.StringUtils.formatToTitleCase(lastName));
            binding.etEmail.setText(lastEmail); // Pre-fill but hidden
            
            // Auto trigger disabled based on user feedback
            // User will click the button manually if they want validation
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
    }
    
    // ... (auto seed methods) ...

    private void setupUI() {
        binding.btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // If quick login is active, email is already set in etEmail (hidden) or from textview
                String email = binding.etEmail.getText().toString(); // Getting from hidden field is fine
                String password = binding.etPassword.getText().toString();

                if (validateInput(email, password)) {
                    viewModel.loginWithEmail(email, password);
                }
            }
        });
        
        // SWITCH ACCOUNT LISTENER
        binding.tvSwitchAccount.setOnClickListener(v -> {
            binding.layoutWelcomeBack.setVisibility(View.GONE);
            binding.btnBiometricLogin.setVisibility(View.GONE);
            binding.tilEmail.setVisibility(View.VISIBLE);
            binding.layoutSignUp.setVisibility(View.VISIBLE); // Show signup when switching
            binding.etEmail.setText("");
            binding.etPassword.setText("");
            preferences.edit().remove("last_login_email").apply();
            preferences.edit().remove("last_login_uid").apply();
        });

        binding.tvForgotPassword.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showForgotPasswordDialog();
            }
        });

        // Biometric Login (Click Listener)
        binding.btnBiometricLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Bypass Settings check for Demo User Experience
                if (biometricAuthHelper.isBiometricAvailable()) {
                    biometricAuthHelper.authenticateForLogin(new com.kiennguyen.vinabank.utils.BiometricAuthHelper.BiometricAuthCallback() {
                        @Override
                        public void onAuthenticationSucceeded() {
                            runOnUiThread(() -> {
                                // Logic: Get saved credentials and perform login
                                String savedEmail = preferences.getString("last_login_email", null);
                                String savedPassword = preferences.getString("saved_password_for_biometric", null);
                                
                                if (savedEmail != null && savedPassword != null) {
                                     Toast.makeText(LoginActivity.this, "Đang đăng nhập bằng vân tay...", Toast.LENGTH_SHORT).show();
                                     viewModel.loginWithEmail(savedEmail, savedPassword);
                                } else {
                                     Toast.makeText(LoginActivity.this, "Vui lòng đăng nhập bằng mật khẩu lần đầu để kích hoạt vân tay.", Toast.LENGTH_LONG).show();
                                }
                            });
                        }

                        @Override
                        public void onAuthenticationFailed() {
                            runOnUiThread(() -> Toast.makeText(LoginActivity.this, "Xác thực thất bại", Toast.LENGTH_SHORT).show());
                        }

                        @Override
                        public void onAuthenticationError(String errorMessage) {
                            runOnUiThread(() -> Toast.makeText(LoginActivity.this, "Lỗi: " + errorMessage, Toast.LENGTH_SHORT).show());
                        }
                    });
                } else if (!biometricAuthHelper.isBiometricAvailable()){
                    Toast.makeText(LoginActivity.this, biometricAuthHelper.getBiometricStatusMessage(), Toast.LENGTH_SHORT).show();
                } else {
                    // Biometric is available but maybe setting was manually changed/corrupted? 
                    // Or user clicked button even if hidden (unlikely but safe)
                    Toast.makeText(LoginActivity.this, "Vui lòng bật đăng nhập vân tay trong phần Cài đặt.", Toast.LENGTH_SHORT).show();
                }
            }
        });



        binding.tvSignUp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
            }
        });
    }



    // ... (observeViewModel) ...

    private void navigateToMainScreen() {
        UserType userType = viewModel.getUserType().getValue();
        Boolean isVerified = viewModel.getIsVerified().getValue();
        Boolean forcePasswordChange = viewModel.getRequiresPasswordChange().getValue();
        
        // If data is still loading, wait
        if (userType == null || isVerified == null || forcePasswordChange == null) {
             // If we don't have user data yet, we can't decide where to go
             viewModel.checkCurrentUser();
             return;
        }

        // SAVE EMAIL & PASSWORD FOR BIOMETRIC
        String email = binding.etEmail.getText().toString(); 
        if (TextUtils.isEmpty(email)) {
            email = preferences.getString("last_login_email", "");
        }
        String password = binding.etPassword.getText().toString();
        
        if (!TextUtils.isEmpty(email) && !TextUtils.isEmpty(password)) {
            String uid = FirebaseAuth.getInstance().getUid();
            String fullName = "Khách hàng"; // Default
            if (viewModel.getCurrentUser().getValue() != null) {
                fullName = viewModel.getCurrentUser().getValue().getFullName();
            }
            
            preferences.edit()
                .putString("last_login_email", email)
                .putString("last_login_name", fullName)
                .putString("last_login_uid", uid)
                .putString("saved_password_for_biometric", password)
                .apply();
        } else if (!TextUtils.isEmpty(email)) {
             preferences.edit().putString("last_login_email", email).apply();
        }

        // CHECK DEVICE VERIFICATION 
        boolean isDeviceVerified = preferences.getBoolean("device_verified_" + email, false);
        
        if (!isDeviceVerified) {
            // New Device -> Go to verification
            Intent intent = new Intent(this, DeviceVerificationActivity.class);
            intent.putExtra("user_type", userType.name());
            intent.putExtra("email", email);
            startActivity(intent);
            finish();
            return;
        }

        // NAVIGATE BASED ON USER STATUS
        Intent intent;
        if (userType == UserType.BANK_OFFICER) {
            intent = new Intent(LoginActivity.this, BankOfficerActivity.class);
        } else if (forcePasswordChange) {
            intent = new Intent(LoginActivity.this, ForceChangePasswordActivity.class);
            intent.putExtra("temp_password", password);
            Toast.makeText(LoginActivity.this, "Vui lòng đổi mật khẩu cho lần đăng nhập đầu tiên", Toast.LENGTH_LONG).show();
        } else if (!isVerified) {
            // Only force eKYC for customers who are NOT verified
            intent = new Intent(LoginActivity.this, EKycActivity.class);
            Toast.makeText(LoginActivity.this, "Vui lòng hoàn tất eKYC", Toast.LENGTH_SHORT).show();
        } else {
            intent = new Intent(LoginActivity.this, CustomerMainActivity.class);
        }
        
        startActivity(intent);
        finish();
    }




    private void observeViewModel() {
        viewModel.getLoginState().observe(this, new Observer<LoginState>() {
            @Override
            public void onChanged(LoginState state) {
                if (state instanceof LoginState.Loading) {
                    binding.btnLogin.setEnabled(false);
                    binding.progressBar.setVisibility(View.VISIBLE);
                } else if (state instanceof LoginState.Success) {
                    binding.progressBar.setVisibility(View.GONE);
                    navigateToMainScreen();
                } else if (state instanceof LoginState.Error) {
                    binding.btnLogin.setEnabled(true);
                    binding.progressBar.setVisibility(View.GONE);
                    showError(((LoginState.Error) state).getMessage());
                } else if (state instanceof LoginState.ResetEmailSent) {
                    binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(LoginActivity.this, "Email reset đã được gửi!", Toast.LENGTH_SHORT).show();
                } else {
                    binding.btnLogin.setEnabled(true);
                    binding.progressBar.setVisibility(View.GONE);
                }
            }
        });

        viewModel.getUserType().observe(this, new Observer<UserType>() {
            @Override
            public void onChanged(UserType userType) {
                // Store user type for navigation if needed
                // Có thể lưu vào SharedPreferences hoặc biến tạm
            }
        });
    }

    private boolean validateInput(String email, String password) {
        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.setError("Vui lòng nhập email hợp lệ");
            return false;
        }

        if (TextUtils.isEmpty(password) || password.length() < 6) {
            binding.etPassword.setError("Mật khẩu phải có ít nhất 6 ký tự");
            return false;
        }

        return true;
    }



    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void showForgotPasswordDialog() {
        String email = binding.etEmail.getText().toString();
        if (!TextUtils.isEmpty(email) && Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            viewModel.resetPassword(email);
        } else {
            Toast.makeText(this, "Vui lòng nhập email hợp lệ để reset mật khẩu", Toast.LENGTH_SHORT).show();
        }
    }

    private void createNewUser(String email, String password) {
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        createUserInFirestore(email);
                        Toast.makeText(this, "Đăng ký thành công! Đang đăng nhập...", Toast.LENGTH_SHORT).show();
                        viewModel.loginWithEmail(email, password);
                    } else {
                        Toast.makeText(this, "Đăng ký thất bại: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }
    private void createUserInFirestore(String email) {
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        com.kiennguyen.vinabank.models.User user = new com.kiennguyen.vinabank.models.User();
        user.setUserId(userId);
        user.setEmail(email);
        user.setFullName("Khách hàng mới");
        user.setUserType(UserType.CUSTOMER);
        user.setVerified(false);
        user.setCreatedAt(new java.util.Date());
        user.setUpdatedAt(new java.util.Date());

        FirebaseFirestore.getInstance().collection("users").document(userId).set(user);
    }

    private void setupBlurView() {
        float blurRadius = 8f;
        android.view.View decorView = getWindow().getDecorView();
        android.view.ViewGroup rootView = (android.view.ViewGroup) decorView.findViewById(android.R.id.content);
        android.graphics.drawable.Drawable windowBackground = decorView.getBackground();

        binding.blurView.setupWith(rootView, new eightbitlab.com.blurview.RenderScriptBlur(this))
                .setFrameClearDrawable(windowBackground)
                .setBlurRadius(blurRadius);
        
        binding.blurView.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
        binding.blurView.setClipToOutline(true);
    }
}