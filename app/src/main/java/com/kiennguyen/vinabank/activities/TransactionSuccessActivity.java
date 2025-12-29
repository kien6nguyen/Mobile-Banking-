package com.kiennguyen.vinabank.activities;

import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.kiennguyen.vinabank.R;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class TransactionSuccessActivity extends AppCompatActivity {

    private TextView tvAmountLarge, tvFromAccount, tvToAccount, tvDateTime, tvDescription, tvTransactionId;
    private View btnExportPdf, btnHome, cardDetails;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_success);

        initViews();
        displayData();
        setupListeners();
    }

    private void initViews() {
        tvAmountLarge = findViewById(R.id.tvAmountLarge);
        tvFromAccount = findViewById(R.id.tvFromAccount);
        tvToAccount = findViewById(R.id.tvToAccount);
        tvDateTime = findViewById(R.id.tvDateTime);
        tvDescription = findViewById(R.id.tvDescription);
        tvTransactionId = findViewById(R.id.tvTransactionId);
        btnExportPdf = findViewById(R.id.btnExportPdf);
        btnHome = findViewById(R.id.btnHome);
        cardDetails = findViewById(R.id.cardDetails);
    }

    private void displayData() {
        double amount = getIntent().getDoubleExtra("amount", 0);
        String from = getIntent().getStringExtra("from_account");
        String to = getIntent().getStringExtra("to_account");
        String desc = getIntent().getStringExtra("description");
        String transId = getIntent().getStringExtra("transaction_id");
        long timestamp = getIntent().getLongExtra("timestamp", System.currentTimeMillis());

        if (transId == null) {
            transId = "VNB" + (100000000 + new java.util.Random().nextInt(900000000));
        }

        tvAmountLarge.setText(String.format("%,.0f VND", amount));
        tvFromAccount.setText(from != null ? from : "N/A");
        tvToAccount.setText(to != null ? to : "N/A");
        tvDescription.setText(desc != null ? desc : "Không có nội dung");
        tvTransactionId.setText(transId);

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault());
        tvDateTime.setText(sdf.format(new Date(timestamp)));
    }

    private void setupListeners() {
        btnHome.setOnClickListener(v -> {
            Intent intent = new Intent(this, CustomerMainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        btnExportPdf.setOnClickListener(v -> exportToPdf());
    }

    private void exportToPdf() {
        PdfDocument document = new PdfDocument();
        // Create a page description
        View view = cardDetails;
        int width = view.getWidth();
        int height = view.getHeight();
        
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(width + 80, height + 200, 1).create();
        PdfDocument.Page page = document.startPage(pageInfo);

        Canvas canvas = page.getCanvas();
        Paint paint = new Paint();
        
        // Draw White Background
        canvas.drawColor(Color.WHITE);
        
        // Header
        paint.setColor(Color.parseColor("#183469"));
        paint.setTextSize(24);
        paint.setFakeBoldText(true);
        canvas.drawText("VINABANK - BIÊN LAI GIAO DỊCH", 40, 60, paint);
        
        paint.setTextSize(14);
        paint.setFakeBoldText(false);
        paint.setColor(Color.GRAY);
        canvas.drawText("Ngân hàng số thế hệ mới", 40, 85, paint);
        
        canvas.drawLine(40, 110, width + 40, 110, paint);

        // Capture card content to bitmap
        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas viewCanvas = new Canvas(bitmap);
        view.draw(viewCanvas);
        
        canvas.drawBitmap(bitmap, 40, 130, null);
        
        // Footer
        paint.setColor(Color.GRAY);
        paint.setTextSize(12);
        canvas.drawText("Cảm ơn bạn đã sử dụng dịch vụ của VinaBank.", 40, height + 170, paint);
        canvas.drawText("Biên lai này được tạo tự động và có giá trị xác nhận giao dịch.", 40, height + 190, paint);

        document.finishPage(page);

        // Save the document
        String fileName = "VinaBank_Receipt_" + tvTransactionId.getText().toString() + ".pdf";
        
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues contentValues = new ContentValues();
                contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                contentValues.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
                contentValues.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues);
                if (uri != null) {
                    OutputStream outputStream = getContentResolver().openOutputStream(uri);
                    document.writeTo(outputStream);
                    document.close();
                    outputStream.close();
                    
                    Toast.makeText(this, "Đã lưu biên lai vào mục Tải về", Toast.LENGTH_LONG).show();
                    
                    // Option to open PDF
                    Intent intent = new Intent(Intent.ACTION_VIEW);
                    intent.setDataAndType(uri, "application/pdf");
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(intent, "Mở biên lai"));
                }
            } else {
                // For older versions, would need storage permission
                Toast.makeText(this, "Chức năng yêu cầu Android 10 trở lên", Toast.LENGTH_SHORT).show();
                document.close();
            }
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Lỗi khi xuất PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            document.close();
        }
    }
}
