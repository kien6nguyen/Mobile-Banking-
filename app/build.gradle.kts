

plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
}




val localProperties = java.util.Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(java.io.FileInputStream(localPropertiesFile))
}

android {
    namespace = "com.kiennguyen.vinabank"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kiennguyen.vinabank"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        
        // Read all credentials from local.properties and inject into BuildConfig
        buildConfigField("String", "SENDER_EMAIL", "\"${localProperties.getProperty("SENDER_EMAIL")}\"")
        buildConfigField("String", "SENDER_PASSWORD", "\"${localProperties.getProperty("SENDER_PASSWORD")}\"")
        
        buildConfigField("String", "CLOUDINARY_CLOUD_NAME", "\"${localProperties.getProperty("CLOUDINARY_CLOUD_NAME")}\"")
        
        // VNPay Configuration (replacing Stripe)
        buildConfigField("String", "VNPAY_TMN_CODE", "\"${localProperties.getProperty("VNPAY_TMN_CODE")}\"")
        buildConfigField("String", "VNPAY_HASH_SECRET", "\"${localProperties.getProperty("VNPAY_HASH_SECRET")}\"")
        buildConfigField("String", "VNPAY_URL", "\"${localProperties.getProperty("VNPAY_URL")}\"")
        buildConfigField("String", "VNPAY_RETURN_URL", "\"${localProperties.getProperty("VNPAY_RETURN_URL")}\"")
        
        buildConfigField("String", "GOOGLE_MAPS_API_KEY", "\"${localProperties.getProperty("GOOGLE_MAPS_API_KEY")}\"")
        buildConfigField("String", "RECAPTCHA_SITE_KEY", "\"${localProperties.getProperty("RECAPTCHA_SITE_KEY")}\"")
        
        // Also inject into AndroidManifest placeholders
        manifestPlaceholders["googleMapsApiKey"] = localProperties.getProperty("GOOGLE_MAPS_API_KEY", "")
        manifestPlaceholders["recaptchaSiteKey"] = localProperties.getProperty("RECAPTCHA_SITE_KEY", "")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
    
    packaging {
        resources {
            excludes += setOf(
                "META-INF/NOTICE.md",
                "META-INF/LICENSE.md",
                "META-INF/DEPENDENCIES"
            )
        }
    }
}
dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)

    // Firebase BOM (Bill of Materials)
    implementation(platform("com.google.firebase:firebase-bom:32.7.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-storage")
    implementation("com.google.firebase:firebase-appcheck-debug")

    // ViewModel và LiveData
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.7.0")
    implementation("androidx.lifecycle:lifecycle-livedata:2.7.0")
    implementation("androidx.lifecycle:lifecycle-common-java8:2.7.0")

    // Navigation Component
    implementation("androidx.navigation:navigation-fragment:2.7.5")
    implementation("androidx.navigation:navigation-ui:2.7.5")

    // OTP và SMS Verification
    implementation("com.google.android.gms:play-services-auth:20.7.0")
    implementation("com.google.android.gms:play-services-auth-api-phone:18.0.1")

    // Google Maps và Location
    implementation("com.google.android.gms:play-services-maps:18.2.0")
    implementation("com.google.android.gms:play-services-location:21.0.1")

    // Image Loading
    implementation("com.github.bumptech.glide:glide:4.16.0")
    implementation("jp.wasabeef:glide-transformations:4.3.0")
    annotationProcessor("com.github.bumptech.glide:compiler:4.16.0")
    
    // If you want to use the GPU transformation (optional but faster for large blurs)
    // implementation "jp.co.cyberagent.android:gpuimage:2.1.0"

    // Circle Image View
    implementation("de.hdodenhof:circleimageview:3.1.0")

    // Biometric Authentication
    implementation("androidx.biometric:biometric:1.2.0-alpha05")

    // Stripe Payment SDK
    implementation("com.stripe:stripe-android:20.37.0")

    // MPAndroidChart for graphs
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    // Retrofit for API calls
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // Room Database for local caching
    implementation("androidx.room:room-runtime:2.6.1")
    annotationProcessor("androidx.room:room-compiler:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")

    // WorkManager for background tasks
    implementation("androidx.work:work-runtime:2.9.0")

    // Gson for JSON parsing
    implementation("com.google.code.gson:gson:2.10.1")

    // CameraX for camera operations
    implementation("androidx.camera:camera-camera2:1.3.1")
    implementation("androidx.camera:camera-lifecycle:1.3.1")
    implementation("androidx.camera:camera-view:1.3.1")

    // PDF generation for transaction history export
    implementation("com.itextpdf:itext7-core:7.2.5") {
        exclude(group = "org.bouncycastle", module = "bcprov-jdk15on")
    }

    // Cloudinary
    implementation("com.cloudinary:cloudinary-android:2.5.0")
    
    // JavaMail API for sending emails
    implementation("com.sun.mail:android-mail:1.6.7")
    implementation("com.sun.mail:android-activation:1.6.7")
    
    // ML Kit Text Recognition (Bundled version avoids DEVELOPER_ERROR from Play Services)
    implementation("com.google.mlkit:text-recognition:16.0.0")

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // QR Code Generation
    implementation("com.google.zxing:core:3.5.1")
    // QR Code Scanning
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")

    // Real-time Blur for Glassmorphism
    implementation("com.github.Dimezis:BlurView:version-2.0.3")
}