package com.kiennguyen.vinabank.utils;

import android.content.Context;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import java.util.concurrent.Executor;

public class BiometricAuthHelper {

    public interface BiometricAuthCallback {
        void onAuthenticationSucceeded();
        void onAuthenticationFailed();
        void onAuthenticationError(String errorMessage);
    }

    private final FragmentActivity activity;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;

    public BiometricAuthHelper(FragmentActivity activity) {
        this.activity = activity;
    }

    /**
     * Check if biometric authentication is available on the device
     */
    public boolean isBiometricAvailable() {
        BiometricManager biometricManager = BiometricManager.from(activity);
        int canAuthenticate = biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG |
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        );

        return canAuthenticate == BiometricManager.BIOMETRIC_SUCCESS;
    }

    /**
     * Get the status message for biometric availability
     */
    public String getBiometricStatusMessage() {
        BiometricManager biometricManager = BiometricManager.from(activity);
        int canAuthenticate = biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG |
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        );

        switch (canAuthenticate) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                return "Biometric authentication is available";
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                return "No biometric hardware available";
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                return "Biometric hardware is currently unavailable";
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                return "No biometric credentials enrolled";
            case BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED:
                return "Security update required";
            case BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED:
                return "Biometric authentication is not supported";
            case BiometricManager.BIOMETRIC_STATUS_UNKNOWN:
                return "Biometric status unknown";
            default:
                return "Unknown biometric status";
        }
    }

    /**
     * Show biometric authentication prompt
     */
    public void authenticate(String title, String subtitle, String description,
                           @NonNull BiometricAuthCallback callback) {
        Executor executor = ContextCompat.getMainExecutor(activity);

        biometricPrompt = new BiometricPrompt(activity, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        callback.onAuthenticationError(errString.toString());
                    }

                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        callback.onAuthenticationSucceeded();
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        callback.onAuthenticationFailed();
                    }
                });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setDescription(description)
                .setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_STRONG |
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
                .build();

        biometricPrompt.authenticate(promptInfo);
    }

    /**
     * Show biometric authentication for login
     */
    public void authenticateForLogin(@NonNull BiometricAuthCallback callback) {
        authenticate(
                "Đăng nhập VinaBank",
                "Xác thực sinh trắc học",
                "Sử dụng vân tay hoặc khuôn mặt để đăng nhập",
                callback
        );
    }

    /**
     * Show biometric authentication for transaction
     */
    public void authenticateForTransaction(double amount, @NonNull BiometricAuthCallback callback) {
        authenticate(
                "Xác nhận giao dịch",
                String.format("Số tiền: %,.0f VND", amount),
                "Xác thực để hoàn tất giao dịch",
                callback
        );
    }

    /**
     * Show biometric authentication for high-value transaction (face verification)
     */
    public void authenticateForHighValueTransaction(double amount, @NonNull BiometricAuthCallback callback) {
        authenticate(
                "Giao dịch giá trị cao",
                String.format("Số tiền: %,.0f VND", amount),
                "Giao dịch này yêu cầu xác thực bổ sung",
                callback
        );
    }

    /**
     * Cancel ongoing authentication
     */
    public void cancelAuthentication() {
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
        }
    }
}
