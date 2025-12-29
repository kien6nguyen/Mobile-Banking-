package com.kiennguyen.vinabank.activities;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.models.AccountType;
import com.kiennguyen.vinabank.utils.ImageUtils;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;
import com.journeyapps.barcodescanner.CaptureActivity;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;
import com.kiennguyen.vinabank.R;

import java.io.InputStream;

public class PortraitCaptureActivity extends CaptureActivity {

    @Override
    protected DecoratedBarcodeView initializeContent() {
        setContentView(R.layout.activity_portrait_capture);
        DecoratedBarcodeView barcodeScannerView = findViewById(R.id.zxing_barcode_scanner);

        // Back button
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        // Gallery button
        findViewById(R.id.btn_gallery).setOnClickListener(v -> openGallery());

        // My QR button
        findViewById(R.id.btn_my_qr).setOnClickListener(v -> showMyQRBottomSheet());

        return barcodeScannerView;
    }

    private void showMyQRBottomSheet() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme);
        View view = LayoutInflater.from(this).inflate(R.layout.layout_qr_bottom_sheet, null);
        
        ImageView ivQrCode = view.findViewById(R.id.ivQrCode);
        TextView tvQrAccountInfo = view.findViewById(R.id.tvQrAccountInfo);
        
        // Load default account to generate QR
        String userId = FirebaseAuth.getInstance().getUid();
        if (userId != null) {
            FirebaseFirestore.getInstance().collection("accounts")
                .whereEqualTo("userId", userId)
                .whereEqualTo("accountType", AccountType.CHECKING.name())
                .limit(1)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        String accNum = queryDocumentSnapshots.getDocuments().get(0).getString("accountNumber");
                        tvQrAccountInfo.setText("Số tài khoản: " + accNum);
                        
                        // Generate QR content (NAPAS format or just account number for demo)
                        Bitmap qrBitmap = ImageUtils.generateQRCode(accNum, 512);
                        if (qrBitmap != null) {
                            ivQrCode.setImageBitmap(qrBitmap);
                        }
                        view.findViewById(R.id.btnSaveQr).setOnClickListener(v -> {
                            // Fetch user name for branding
                            FirebaseFirestore.getInstance().collection("users").document(userId)
                                .get()
                                .addOnSuccessListener(userDoc -> {
                                    String fullName = userDoc.getString("fullName");
                                    if (fullName == null) fullName = "Khách hàng VinaBank";
                                    
                                    Bitmap brandedBitmap = ImageUtils.createBrandedQRBitmap(qrBitmap, fullName, accNum);
                                    if (ImageUtils.saveBitmapToGallery(PortraitCaptureActivity.this, brandedBitmap, "QR_" + accNum + ".png")) {
                                        Toast.makeText(PortraitCaptureActivity.this, "Đã lưu mã QR định danh vào thư viện", Toast.LENGTH_SHORT).show();
                                    } else {
                                        Toast.makeText(PortraitCaptureActivity.this, "Lỗi khi lưu mã QR", Toast.LENGTH_SHORT).show();
                                    }
                                    bottomSheetDialog.dismiss();
                                });
                        });
                    } else {
                        Toast.makeText(this, "Không tìm thấy tài khoản thanh toán", Toast.LENGTH_SHORT).show();
                    }
                });
        }

        bottomSheetDialog.setContentView(view);
        bottomSheetDialog.show();
    }

    private static final int PICK_IMAGE_REQUEST = 101;

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            Uri imageUri = data.getData();
            if (imageUri != null) {
                scanQRFromImage(imageUri);
            }
        }
    }

    private void scanQRFromImage(Uri uri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);

            if (bitmap == null) {
                Toast.makeText(this, "Không thể đọc ảnh", Toast.LENGTH_SHORT).show();
                return;
            }

            int[] intArray = new int[bitmap.getWidth() * bitmap.getHeight()];
            bitmap.getPixels(intArray, 0, bitmap.getWidth(), 0, 0, bitmap.getWidth(), bitmap.getHeight());

            RGBLuminanceSource source = new RGBLuminanceSource(bitmap.getWidth(), bitmap.getHeight(), intArray);
            BinaryBitmap binaryBitmap = new BinaryBitmap(new HybridBinarizer(source));
            MultiFormatReader reader = new MultiFormatReader();

            try {
                Result qrResult = reader.decode(binaryBitmap);
                // Return result to calling activity
                Intent resultIntent = new Intent();
                resultIntent.putExtra("SCAN_RESULT", qrResult.getText());
                resultIntent.putExtra("SCAN_RESULT_FORMAT", qrResult.getBarcodeFormat().toString());
                setResult(RESULT_OK, resultIntent);
                finish();
            } catch (Exception e) {
                Toast.makeText(this, "Không tìm thấy mã QR trong ảnh", Toast.LENGTH_SHORT).show();
            }

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Lỗi khi đọc ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
