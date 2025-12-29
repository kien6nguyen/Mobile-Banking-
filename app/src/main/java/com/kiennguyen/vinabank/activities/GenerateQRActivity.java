package com.kiennguyen.vinabank.activities;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;
import com.kiennguyen.vinabank.R;

public class GenerateQRActivity extends AppCompatActivity {

    private ImageView ivQRCode;
    private TextView tvAccountInfo;
    private Button btnClose;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generate_qr);

        ivQRCode = findViewById(R.id.ivQRCode);
        tvAccountInfo = findViewById(R.id.tvAccountInfo);
        btnClose = findViewById(R.id.btnClose);

        String accountNumber = getIntent().getStringExtra("ACCOUNT_NUMBER");
        String accountName = getIntent().getStringExtra("ACCOUNT_NAME");

        if (accountNumber != null) {
            tvAccountInfo.setText("Tài khoản: " + accountNumber + "\n" + (accountName != null ? accountName : ""));
            generateQRCode(accountNumber);
        } else {
            Toast.makeText(this, "Thiếu thông tin tài khoản", Toast.LENGTH_SHORT).show();
            finish();
        }

        btnClose.setOnClickListener(v -> finish());
    }

    private void generateQRCode(String content) {
        MultiFormatWriter writer = new MultiFormatWriter();
        try {
            // Encode the content
            BitMatrix bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, 512, 512);
            int width = bitMatrix.getWidth();
            int height = bitMatrix.getHeight();
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565);

            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    bitmap.setPixel(x, y, bitMatrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }

            ivQRCode.setImageBitmap(bitmap);

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Lỗi tạo QR: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
