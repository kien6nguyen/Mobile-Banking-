package com.kiennguyen.vinabank.activities;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.utils.BiometricAuthHelper;
import android.content.Intent;

public class SettingsActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private SwitchCompat switchBiometric;
    private SwitchCompat switchPIN;
    private SwitchCompat switchPushNotifications;
    private SwitchCompat switchEmailNotifications;
    private LinearLayout btnLanguage;
    private LinearLayout btnCurrency;
    private LinearLayout btnTerms;
    private LinearLayout btnPrivacy;
    private LinearLayout btnPinSettings;
    private TextView tvCurrentLanguage;
    private TextView tvCurrentCurrency;

    private SharedPreferences preferences;
    private static final String PREFS_NAME = "VinaBank_Settings";
    private static final String KEY_BIOMETRIC = "biometric_enabled";
    private static final String KEY_PIN = "pin_enabled";
    private static final String KEY_PUSH_NOTIF = "push_notifications";
    private static final String KEY_EMAIL_NOTIF = "email_notifications";
    private static final String KEY_LANGUAGE = "language";
    private static final String KEY_CURRENCY = "currency";

    private BiometricAuthHelper biometricAuthHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        biometricAuthHelper = new BiometricAuthHelper(this);

        initViews();
        loadSettings();
        setupListeners();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        switchBiometric = findViewById(R.id.switchBiometric);
        switchPIN = findViewById(R.id.switchPIN);
        switchPushNotifications = findViewById(R.id.switchPushNotifications);
        switchEmailNotifications = findViewById(R.id.switchEmailNotifications);
        btnLanguage = findViewById(R.id.btnLanguage);
        btnCurrency = findViewById(R.id.btnCurrency);
        btnTerms = findViewById(R.id.btnTerms);
        btnPrivacy = findViewById(R.id.btnPrivacy);
        btnPinSettings = findViewById(R.id.btnPinSettings);
        tvCurrentLanguage = findViewById(R.id.tvCurrentLanguage);
        tvCurrentCurrency = findViewById(R.id.tvCurrentCurrency);
    }

    private void loadSettings() {
        // Load saved settings
        switchBiometric.setChecked(preferences.getBoolean(KEY_BIOMETRIC, false));
        switchPIN.setChecked(preferences.getBoolean(KEY_PIN, false));
        switchPushNotifications.setChecked(preferences.getBoolean(KEY_PUSH_NOTIF, true));
        switchEmailNotifications.setChecked(preferences.getBoolean(KEY_EMAIL_NOTIF, true));
        
        String language = preferences.getString(KEY_LANGUAGE, "Tiếng Việt");
        String currency = preferences.getString(KEY_CURRENCY, "VND (₫)");
        
        tvCurrentLanguage.setText(language);
        tvCurrentCurrency.setText(currency);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> {
            finish();
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        });

        // Security Settings
        switchBiometric.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                if (biometricAuthHelper.isBiometricAvailable()) {
                    // Check if we have saved password for biometric login
                    String savedPassword = preferences.getString("saved_password_for_biometric", null);
                    if (savedPassword == null) {
                        Toast.makeText(this, "Vui lòng đăng nhập thủ công một lần để kích hoạt vân tay", Toast.LENGTH_LONG).show();
                        switchBiometric.setChecked(false);
                        return;
                    }
                    preferences.edit().putBoolean(KEY_BIOMETRIC, true).apply();
                    Toast.makeText(this, "Đã bật đăng nhập bằng vân tay", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, biometricAuthHelper.getBiometricStatusMessage(), Toast.LENGTH_SHORT).show();
                    switchBiometric.setChecked(false);
                }
            } else {
                preferences.edit().putBoolean(KEY_BIOMETRIC, false).apply();
                Toast.makeText(this, "Đã tắt đăng nhập bằng vân tay", Toast.LENGTH_SHORT).show();
            }
        });

        switchPIN.setOnClickListener(v -> {
            boolean isChecked = switchPIN.isChecked();
            if (isChecked) {
                // Check if PIN exists in Firestore
                String userId = com.google.firebase.auth.FirebaseAuth.getInstance().getUid();
                if (userId != null) {
                    com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("users").document(userId).get()
                        .addOnSuccessListener(documentSnapshot -> {
                            if (documentSnapshot.exists()) {
                                String pin = documentSnapshot.getString("transactionPin");
                                if (pin != null && !pin.isEmpty()) {
                                    preferences.edit().putBoolean(KEY_PIN, true).apply();
                                    Toast.makeText(this, "Đã bật xác thực giao dịch bằng mã PIN", Toast.LENGTH_SHORT).show();
                                } else {
                                    switchPIN.setChecked(false);
                                    showPINSetupDialog();
                                }
                            }
                        });
                }
            } else {
                preferences.edit().putBoolean(KEY_PIN, false).apply();
                Toast.makeText(this, "Đã tắt xác thực giao dịch bằng mã PIN", Toast.LENGTH_SHORT).show();
            }
        });

        btnPinSettings.setOnClickListener(v -> {
            startActivity(new Intent(this, PinSetupActivity.class));
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        });

        // Notification Settings
        switchPushNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            preferences.edit().putBoolean(KEY_PUSH_NOTIF, isChecked).apply();
            String message = isChecked ? "Thông báo đẩy đã bật" : "Thông báo đẩy đã tắt";
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        });

        switchEmailNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            preferences.edit().putBoolean(KEY_EMAIL_NOTIF, isChecked).apply();
            String message = isChecked ? "Thông báo Email đã bật" : "Thông báo Email đã tắt";
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        });

        // Preferences
        btnLanguage.setOnClickListener(v -> showLanguageDialog());
        btnCurrency.setOnClickListener(v -> showCurrencyDialog());

        // About
        btnTerms.setOnClickListener(v -> {
            showInfoDialog("Điều khoản & Điều kiện", 
                "Đây là điều khoản và điều kiện sử dụng dịch vụ VinaBank.\n\n" +
                "1. Chấp nhận điều khoản\n" +
                "Bằng việc sử dụng ứng dụng này, bạn đồng ý với các điều khoản được nêu.\n\n" +
                "2. Bảo mật tài khoản\n" +
                "Bạn có trách nhiệm bảo mật thông tin đăng nhập của mình.\n\n" +
                "3. Giao dịch\n" +
                "Mọi giao dịch đều được mã hóa và bảo mật cao.\n\n" +
                "Để biết thêm chi tiết, vui lòng truy cập website của chúng tôi.");
        });

        btnPrivacy.setOnClickListener(v -> {
            showInfoDialog("Chính sách bảo mật",
                "VinaBank cam kết bảo vệ quyền riêng tư của bạn.\n\n" +
                "1. Thu thập thông tin\n" +
                "Chúng tôi chỉ thu thập thông tin cần thiết để cung cấp dịch vụ.\n\n" +
                "2. Sử dụng thông tin\n" +
                "Thông tin của bạn chỉ được sử dụng cho mục đích ngân hàng.\n\n" +
                "3. Bảo mật dữ liệu\n" +
                "Dữ liệu được mã hóa và lưu trữ an toàn.\n\n" +
                "4. Chia sẻ thông tin\n" +
                "Chúng tôi không chia sẻ thông tin cá nhân với bên thứ ba.\n\n" +
                "Để biết thêm chi tiết, vui lòng liên hệ bộ phận hỗ trợ.");
        });
    }

    private void showLanguageDialog() {
        String[] languages = {"Tiếng Việt", "English", "中文 (Chinese)", "日本語 (Japanese)"};
        int currentSelection = 0;
        String currentLang = preferences.getString(KEY_LANGUAGE, "Tiếng Việt");
        
        for (int i = 0; i < languages.length; i++) {
            if (languages[i].equals(currentLang)) {
                currentSelection = i;
                break;
            }
        }

        new AlertDialog.Builder(this)
                .setTitle("Chọn ngôn ngữ")
                .setSingleChoiceItems(languages, currentSelection, (dialog, which) -> {
                    String selectedLanguage = languages[which];
                    preferences.edit().putString(KEY_LANGUAGE, selectedLanguage).apply();
                    tvCurrentLanguage.setText(selectedLanguage);
                    Toast.makeText(this, "Ngôn ngữ: " + selectedLanguage, Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showCurrencyDialog() {
        String[] currencies = {"VND (₫)", "USD ($)", "EUR (€)", "JPY (¥)"};
        int currentSelection = 0;
        String currentCurrency = preferences.getString(KEY_CURRENCY, "VND (₫)");
        
        for (int i = 0; i < currencies.length; i++) {
            if (currencies[i].equals(currentCurrency)) {
                currentSelection = i;
                break;
            }
        }

        new AlertDialog.Builder(this)
                .setTitle("Chọn đơn vị tiền tệ")
                .setSingleChoiceItems(currencies, currentSelection, (dialog, which) -> {
                    String selectedCurrency = currencies[which];
                    preferences.edit().putString(KEY_CURRENCY, selectedCurrency).apply();
                    tvCurrentCurrency.setText(selectedCurrency);
                    Toast.makeText(this, "Đơn vị tiền tệ: " + selectedCurrency, Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showPINSetupDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Cài đặt mã PIN")
                .setMessage("Dùng mã PIN 6 số để đăng nhập nhanh hoặc xác nhận giao dịch.\n\nBạn có muốn cài đặt ngay?")
                .setPositiveButton("Cài đặt", (dialog, which) -> {
                    Intent intent = new Intent(this, PinSetupActivity.class);
                    startActivity(intent);
                })
                .setNeutralButton("Đã có mã PIN", (dialog, which) -> {
                    preferences.edit().putBoolean(KEY_PIN, true).apply();
                    switchPIN.setChecked(true);
                    Toast.makeText(this, "Đã bật xác thực giao dịch bằng mã PIN", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Hủy", (dialog, which) -> {
                    switchPIN.setChecked(false);
                })
                .setOnCancelListener(dialog -> {
                    switchPIN.setChecked(false);
                })
                .show();
    }

    private void showInfoDialog(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Đóng", null)
                .show();
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
    }
}
