package com.kiennguyen.vinabank;

import android.app.Application;
import com.google.firebase.FirebaseApp;
import androidx.appcompat.app.AppCompatDelegate;
import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;
import com.google.firebase.auth.FirebaseAuth;

public class VinaBankApplication extends Application {
    
    @Override
    public void onCreate() {
        super.onCreate();
        
        // Force Light Mode
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        
        // Initialize Firebase
        FirebaseApp.initializeApp(this);
        
        // Initialize Firebase App Check with debug provider
        FirebaseAppCheck firebaseAppCheck = FirebaseAppCheck.getInstance();
        firebaseAppCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        );
        
        // Disable automatic SMS retrieval and app verification
        FirebaseAuth auth = FirebaseAuth.getInstance();
        auth.getFirebaseAuthSettings().setAutoRetrievedSmsCodeForPhoneNumber(null, null);
        auth.getFirebaseAuthSettings().setAppVerificationDisabledForTesting(true);
    }
}
