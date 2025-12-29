package com.kiennguyen.vinabank.services;

import android.util.Log;
import com.kiennguyen.vinabank.BuildConfig;
import com.kiennguyen.vinabank.models.Transaction;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

public class VNPayService implements PaymentService {
    
    private static final String TAG = "VNPayService";
    
    // VNPay credentials are now read from local.properties via BuildConfig
    private static final String VNP_TMN_CODE = BuildConfig.VNPAY_TMN_CODE;
    private static final String VNP_HASH_SECRET = BuildConfig.VNPAY_HASH_SECRET;
    private static final String VNP_URL = BuildConfig.VNPAY_URL;
    private static final String VNP_RETURN_URL = BuildConfig.VNPAY_RETURN_URL;
    private static final String VNP_VERSION = "2.1.0";
    private static final String VNP_COMMAND = "pay";
    private static final String VNP_CURRENCY_CODE = "VND";
    private static final String VNP_LOCALE = "vn";

    @Override
    public void createPayment(Transaction transaction, PaymentCallback callback) {
        try {
            String paymentUrl = buildPaymentUrl(transaction);
            Log.d(TAG, "Payment URL created: " + paymentUrl);
            callback.onPaymentUrlCreated(paymentUrl);
        } catch (Exception e) {
            Log.e(TAG, "Error creating payment", e);
            callback.onPaymentFailure("Failed to create payment: " + e.getMessage());
        }
    }

    @Override
    public void verifyPayment(String transactionId, String paymentReference, PaymentCallback callback) {
        // This is generic verification, usually server-side
        // For App-based flow, we verify the Redirect URL directly in verifyPaymentFromUrl
    }

    /**
     * Verify payment from return URL (called by WebViewActivity)
     */
    public void verifyPaymentFromUrl(String url, PaymentCallback callback) {
        try {
            android.net.Uri uri = android.net.Uri.parse(url);
            Map<String, String> params = new HashMap<>();
            
            for (String key : uri.getQueryParameterNames()) {
                params.put(key, uri.getQueryParameter(key));
            }
            
            String vnpResponseCode = params.get("vnp_ResponseCode");
            String transactionId = params.get("vnp_TxnRef");
            String transactionNo = params.get("vnp_TransactionNo");

            if ("00".equals(vnpResponseCode)) {
                if (verifyCallback(new HashMap<>(params))) {
                    callback.onPaymentSuccess(transactionId, transactionNo);
                } else {
                    callback.onPaymentFailure("Invalid Signature");
                }
            } else {
                callback.onPaymentFailure("Payment Failed. Response Code: " + vnpResponseCode);
            }
        } catch (Exception e) {
            callback.onPaymentFailure("Error parsing response: " + e.getMessage());
        }
    }

    @Override
    public void getPaymentStatus(String transactionId, PaymentCallback callback) {
        // Query VNPay for payment status
        // For now, simulate status check
        callback.onPaymentPending(transactionId);
    }

    @Override
    public void cancelPayment(String transactionId, PaymentCallback callback) {
        // Cancel payment with VNPay
        callback.onPaymentSuccess(transactionId, "CANCELLED");
    }

    @Override
    public String getGatewayName() {
        return "VNPAY";
    }

    /**
     * Build VNPay payment URL
     */
    private String buildPaymentUrl(Transaction transaction) throws UnsupportedEncodingException, NoSuchAlgorithmException {
        Map<String, String> vnpParams = new HashMap<>();
        
        vnpParams.put("vnp_Version", VNP_VERSION);
        vnpParams.put("vnp_Command", VNP_COMMAND);
        vnpParams.put("vnp_TmnCode", VNP_TMN_CODE);
        vnpParams.put("vnp_Amount", String.valueOf((long)(transaction.getAmount() * 100))); // Amount in smallest currency unit
        vnpParams.put("vnp_CurrCode", VNP_CURRENCY_CODE);
        vnpParams.put("vnp_TxnRef", transaction.getTransactionId());
        vnpParams.put("vnp_OrderInfo", transaction.getDescription());
        vnpParams.put("vnp_OrderType", "other");
        vnpParams.put("vnp_Locale", VNP_LOCALE);
        vnpParams.put("vnp_ReturnUrl", VNP_RETURN_URL);
        vnpParams.put("vnp_IpAddr", "127.0.0.1"); // Should be actual IP
        
        // Create date format
        SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss");
        formatter.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        String vnpCreateDate = formatter.format(new Date());
        vnpParams.put("vnp_CreateDate", vnpCreateDate);
        
        // Build hash data
        List<String> fieldNames = new ArrayList<>(vnpParams.keySet());
        Collections.sort(fieldNames);
        
        StringBuilder hashData = new StringBuilder();
        StringBuilder query = new StringBuilder();
        
        Iterator<String> itr = fieldNames.iterator();
        while (itr.hasNext()) {
            String fieldName = itr.next();
            String fieldValue = vnpParams.get(fieldName);
            if ((fieldValue != null) && (fieldValue.length() > 0)) {
                // Build hash data
                hashData.append(fieldName);
                hashData.append('=');
                hashData.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII.toString()));
                
                // Build query
                query.append(URLEncoder.encode(fieldName, StandardCharsets.US_ASCII.toString()));
                query.append('=');
                query.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII.toString()));
                
                if (itr.hasNext()) {
                    query.append('&');
                    hashData.append('&');
                }
            }
        }
        
        String queryUrl = query.toString();
        String vnpSecureHash = hmacSHA512(VNP_HASH_SECRET, hashData.toString());
        queryUrl += "&vnp_SecureHash=" + vnpSecureHash;
        
        return VNP_URL + "?" + queryUrl;
    }

    /**
     * Generate HMAC SHA512 hash
     */
    private String hmacSHA512(String key, String data) throws NoSuchAlgorithmException, UnsupportedEncodingException {
        try {
            javax.crypto.Mac hmac512 = javax.crypto.Mac.getInstance("HmacSHA512");
            javax.crypto.spec.SecretKeySpec secretKey = new javax.crypto.spec.SecretKeySpec(
                    key.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
            hmac512.init(secretKey);
            byte[] result = hmac512.doFinal(data.getBytes(StandardCharsets.UTF_8));
            
            StringBuilder sb = new StringBuilder(2 * result.length);
            for (byte b : result) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate HMAC", e);
        }
    }

    /**
     * Verify VNPay callback signature
     */
    public boolean verifyCallback(Map<String, String> params) {
        try {
            String vnpSecureHash = params.get("vnp_SecureHash");
            params.remove("vnp_SecureHash");
            params.remove("vnp_SecureHashType");
            
            List<String> fieldNames = new ArrayList<>(params.keySet());
            Collections.sort(fieldNames);
            
            StringBuilder hashData = new StringBuilder();
            Iterator<String> itr = fieldNames.iterator();
            
            while (itr.hasNext()) {
                String fieldName = itr.next();
                String fieldValue = params.get(fieldName);
                if ((fieldValue != null) && (fieldValue.length() > 0)) {
                    hashData.append(fieldName);
                    hashData.append('=');
                    hashData.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII.toString()));
                    if (itr.hasNext()) {
                        hashData.append('&');
                    }
                }
            }
            
            String calculatedHash = hmacSHA512(VNP_HASH_SECRET, hashData.toString());
            return calculatedHash.equals(vnpSecureHash);
        } catch (Exception e) {
            Log.e(TAG, "Error verifying callback", e);
            return false;
        }
    }
}
