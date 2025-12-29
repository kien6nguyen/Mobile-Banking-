package com.kiennguyen.vinabank.activities;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.kiennguyen.vinabank.R;

public class PaymentWebViewActivity extends AppCompatActivity {

    private static final String TAG = "PaymentWebView";
    public static final String EXTRA_PAYMENT_URL = "extra_payment_url";
    public static final String RESULT_RETURN_URL = "result_return_url";

    private WebView webView;
    private ProgressBar progressBar;
    private ImageButton btnBack;
    private TextView tvTitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment_webview);

        initViews();
        setupWebView();

        String url = getIntent().getStringExtra(EXTRA_PAYMENT_URL);
        if (url != null) {
            webView.loadUrl(url);
        } else {
            finish();
        }
    }

    private void initViews() {
        webView = findViewById(R.id.webView);
        progressBar = findViewById(R.id.progressBar);
        btnBack = findViewById(R.id.btnBack);
        tvTitle = findViewById(R.id.tvTitle);

        btnBack.setOnClickListener(v -> onBackPressed());
        tvTitle.setText("Thanh toán VNPay");
    }

    private void setupWebView() {
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                progressBar.setVisibility(View.VISIBLE);
                Log.d(TAG, "Loading URL: " + url);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                progressBar.setVisibility(View.GONE);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                
                // Check if this is the return URL from VNPay
                if (url.startsWith("vinabank://payment/vnpay/return") || url.contains("vnp_ResponseCode")) {
                    Log.d(TAG, "Payment Return URL detected: " + url);
                    
                    // Return result to calling activity
                    Intent resultIntent = new Intent();
                    resultIntent.putExtra(RESULT_RETURN_URL, url);
                    setResult(Activity.RESULT_OK, resultIntent);
                    finish();
                    return true;
                }
                
                return super.shouldOverrideUrlLoading(view, request);
            }
        });
    }

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
