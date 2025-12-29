package com.kiennguyen.vinabank.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import android.graphics.Color;
import android.content.ContentValues;
import android.provider.MediaStore;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.Rect;
import java.io.OutputStream;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;

public class ImageUtils {

    /**
     * Generate QR Code bitmap from text
     */
    public static Bitmap generateQRCode(String content, int size) {
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            hints.put(EncodeHintType.MARGIN, 1);

            BitMatrix bitMatrix = new MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints);
            int width = bitMatrix.getWidth();
            int height = bitMatrix.getHeight();
            int[] pixels = new int[width * height];

            for (int y = 0; y < height; y++) {
                int offset = y * width;
                for (int x = 0; x < width; x++) {
                    pixels[offset + x] = bitMatrix.get(x, y) ? Color.BLACK : Color.WHITE;
                }
            }

            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height);
            return bitmap;
        } catch (WriterException e) {
            e.printStackTrace();
            return null;
        }
    }


    /**
     * Compress image to reduce file size
     */
    public static byte[] compressImage(Context context, Uri imageUri, int maxWidth, int maxHeight, int quality) {
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(imageUri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            if (inputStream != null) {
                inputStream.close();
            }

            if (bitmap == null) {
                return null;
            }

            // Rotate bitmap if needed
            bitmap = rotateImageIfRequired(context, bitmap, imageUri);

            // Scale bitmap
            bitmap = scaleBitmap(bitmap, maxWidth, maxHeight);

            // Compress to byte array
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos);
            bitmap.recycle();

            return baos.toByteArray();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Scale bitmap to fit within max dimensions while maintaining aspect ratio
     */
    private static Bitmap scaleBitmap(Bitmap bitmap, int maxWidth, int maxHeight) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();

        if (width <= maxWidth && height <= maxHeight) {
            return bitmap;
        }

        float scaleWidth = ((float) maxWidth) / width;
        float scaleHeight = ((float) maxHeight) / height;
        float scale = Math.min(scaleWidth, scaleHeight);

        Matrix matrix = new Matrix();
        matrix.postScale(scale, scale);

        Bitmap scaledBitmap = Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, true);
        bitmap.recycle();

        return scaledBitmap;
    }

    /**
     * Creates a branded QR bitmap with bank logo and account info
     */
    public static Bitmap createBrandedQRBitmap(Bitmap qrBitmap, String accountName, String accountNumber) {
        int width = qrBitmap.getWidth();
        int headerHeight = 100;
        int footerHeight = 150;
        int totalHeight = qrBitmap.getHeight() + headerHeight + footerHeight;
        int margin = 40;

        Bitmap result = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(result);
        canvas.drawColor(Color.WHITE);

        Paint paint = new Paint();
        paint.setAntiAlias(true);

        // Header - VinaBank
        paint.setColor(Color.parseColor("#183469"));
        paint.setTextSize(36f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        String brand = "VINABANK";
        Rect bounds = new Rect();
        paint.getTextBounds(brand, 0, brand.length(), bounds);
        canvas.drawText(brand, (width - bounds.width()) / 2f, headerHeight - 20, paint);

        // QR Code
        canvas.drawBitmap(qrBitmap, 0, headerHeight, null);

        // Footer - Account Info
        float currentY = headerHeight + qrBitmap.getHeight() + 40;

        // Account Name
        paint.setColor(Color.BLACK);
        paint.setTextSize(32f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        String nameText = accountName.toUpperCase();
        paint.getTextBounds(nameText, 0, nameText.length(), bounds);
        canvas.drawText(nameText, (width - bounds.width()) / 2f, currentY, paint);

        // Account Number
        currentY += 50;
        paint.setTextSize(28f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        paint.setColor(Color.DKGRAY);
        String accText = "STK: " + accountNumber;
        paint.getTextBounds(accText, 0, accText.length(), bounds);
        canvas.drawText(accText, (width - bounds.width()) / 2f, currentY, paint);

        // Slogan/Watermark
        currentY += 40;
        paint.setTextSize(20f);
        paint.setColor(Color.LTGRAY);
        String slogan = "Ngân hàng số tin cậy của bạn";
        paint.getTextBounds(slogan, 0, slogan.length(), bounds);
        canvas.drawText(slogan, (width - bounds.width()) / 2f, currentY, paint);

        return result;
    }

    /**
     * Rotate image based on EXIF data
     */
    private static Bitmap rotateImageIfRequired(Context context, Bitmap img, Uri selectedImage) throws IOException {
        InputStream input = context.getContentResolver().openInputStream(selectedImage);
        ExifInterface ei;
        
        if (input != null) {
            ei = new ExifInterface(input);
            int orientation = ei.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            input.close();

            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return rotateImage(img, 90);
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return rotateImage(img, 180);
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return rotateImage(img, 270);
                default:
                    return img;
            }
        }
        return img;
    }

    /**
     * Rotate bitmap by specified degrees
     */
    /**
     * Rotate bitmap by specified degrees
     */
    private static Bitmap rotateImage(Bitmap img, int degree) {
        Matrix matrix = new Matrix();
        matrix.postRotate(degree);
        Bitmap rotatedImg = Bitmap.createBitmap(img, 0, 0, img.getWidth(), img.getHeight(), matrix, true);
        img.recycle();
        return rotatedImg;
    }

    /**
     * Save bitmap to device gallery
     */
    public static boolean saveBitmapToGallery(Context context, Bitmap bitmap, String fileName) {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/VinaBank");

        Uri uri = context.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (uri != null) {
            try (OutputStream out = context.getContentResolver().openOutputStream(uri)) {
                return bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        return false;
    }
}
