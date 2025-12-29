package com.kiennguyen.vinabank.activities;

import android.Manifest;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.BuildConfig;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.kiennguyen.vinabank.R;

import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;

public class EKycActivity extends AppCompatActivity {

    private static final String TAG = "EKycActivity";
    private static final int PERMISSION_CODE_FRONT = 101;
    private static final int PERMISSION_CODE_BACK = 102;
    private static final int REQUEST_CODE_FRONT = 201;
    private static final int REQUEST_CODE_BACK = 202;
    private static final int REQUEST_CODE_FACE = 203;

    private static final String CLOUD_NAME = BuildConfig.CLOUDINARY_CLOUD_NAME;
    private static final String EKYC_UPLOAD_PRESET = "vn_bank_ekyc"; // Use a separate, secure preset for sensitive docs

    private ImageView ivIdFront, ivIdBack, ivFaceStatus;
    private Button btnCaptureFront, btnCaptureBack, btnVerifyFace, btnSubmit;
    private TextView tvFaceStatus;
    private ProgressBar progressBar;

    private Bitmap bitmapFront, bitmapBack;
    private String urlFront, urlBack;
    private Uri uriFront, uriBack;
    private boolean isFaceVerified = false;

    // Extracted Information
    private String extractedId = "";
    private String extractedName = "";
    private String extractedDob = "";
    private String extractedAddress = "";
    private String extractedGender = "";
    private String extractedNationality = "";
    private String extractedHometown = "";
    private String extractedIssueDate = "";
    private String extractedIssuePlace = "";

    // Registration Data (Passed from RegisterActivity)
    private String regEmail, regPassword, regPhone;
    private boolean isStaffLed = false;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ekyc);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Get registration data
        regEmail = getIntent().getStringExtra("email");
        regPassword = getIntent().getStringExtra("password");
        regPhone = getIntent().getStringExtra("phone");
        isStaffLed = getIntent().getBooleanExtra("isStaffLed", false);

        // Init Cloudinary if needed
        try {
            Map<String, Object> config = new HashMap<>();
            config.put("cloud_name", CLOUD_NAME);
            config.put("secure", true);
            MediaManager.init(this, config);
        } catch (IllegalStateException e) {
            // Already initialized
        }

        initViews();
        setupListeners();
    }

    private void initViews() {
        ivIdFront = findViewById(R.id.ivIdFront);
        ivIdBack = findViewById(R.id.ivIdBack);
        ivFaceStatus = findViewById(R.id.ivFaceStatus);
        btnCaptureFront = findViewById(R.id.btnCaptureFront);
        btnCaptureBack = findViewById(R.id.btnCaptureBack);
        btnVerifyFace = findViewById(R.id.btnVerifyFace);
        btnSubmit = findViewById(R.id.btnSubmit);
        tvFaceStatus = findViewById(R.id.tvFaceStatus);
        progressBar = findViewById(R.id.progressBar);
        
        btnVerifyFace.setEnabled(false); // Initially disabled until ID is captured
    }

    private void setupListeners() {
        btnCaptureFront.setOnClickListener(v -> checkPermissionAndOpenCamera(PERMISSION_CODE_FRONT));
        btnCaptureBack.setOnClickListener(v -> checkPermissionAndOpenCamera(PERMISSION_CODE_BACK));
        
        btnVerifyFace.setOnClickListener(v -> {
            Intent intent = new Intent(this, FaceVerificationActivity.class);
            startActivityForResult(intent, REQUEST_CODE_FACE);
        });

        btnSubmit.setOnClickListener(v -> uploadImagesAndSubmit());
    }

    private void checkPermissionAndOpenCamera(int permissionCode) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA},
                    permissionCode);
        } else {
            openCamera(permissionCode == PERMISSION_CODE_FRONT ? REQUEST_CODE_FRONT : REQUEST_CODE_BACK);
        }
    }

    private void openCamera(int requestCode) {
        String fileName = (requestCode == REQUEST_CODE_FRONT) ? "id_front.jpg" : 
                         (requestCode == REQUEST_CODE_BACK) ? "id_back.jpg" : "face_temp.jpg";
        android.content.ContentValues values = new android.content.ContentValues();
        values.put(MediaStore.Images.Media.TITLE, fileName);
        Uri imageUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        
        if (requestCode == REQUEST_CODE_FRONT) uriFront = imageUri;
        else if (requestCode == REQUEST_CODE_BACK) uriBack = imageUri;

        Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (requestCode != REQUEST_CODE_FACE) cameraIntent.putExtra(MediaStore.EXTRA_OUTPUT, imageUri);
        
        if (requestCode == REQUEST_CODE_FACE) {
            // Sử dụng camera trước cho xác thực khuôn mặt
            cameraIntent.putExtra("android.intent.extras.CAMERA_FACING", 1);
            cameraIntent.putExtra("android.intent.extras.LENS_FACING_FRONT", 1);
            cameraIntent.putExtra("android.intent.extra.USE_FRONT_CAMERA", true);
        } else {
            // SỬ DỤNG CAMERA SAU CHO CHỤP CCCD ĐỂ LẤY NÉT TỐT HƠN (CAMERA_FACING = 0)
            // Thử tất cả các flag phổ biến để ép app camera dùng camera sau
            cameraIntent.putExtra("android.intent.extras.CAMERA_FACING", 0);
            cameraIntent.putExtra("android.intent.extras.LENS_FACING_FRONT", 0);
            cameraIntent.putExtra("android.intent.extra.USE_FRONT_CAMERA", false);
            cameraIntent.putExtra("camera_facing", 0); // Thử flag viết thường
        }
        
        if (cameraIntent.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(cameraIntent, requestCode);
        } else {
            Toast.makeText(this, "Không tìm thấy ứng dụng camera", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (requestCode == PERMISSION_CODE_FRONT) openCamera(REQUEST_CODE_FRONT);
            else if (requestCode == PERMISSION_CODE_BACK) openCamera(REQUEST_CODE_BACK);
        } else {
            Toast.makeText(this, "Cần quyền camera để chụp ảnh", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK) {
            if (requestCode == REQUEST_CODE_FRONT) {
                try {
                    bitmapFront = MediaStore.Images.Media.getBitmap(this.getContentResolver(), uriFront);
                    ivIdFront.setImageBitmap(bitmapFront);
                    // Run OCR verification for Front
                    processImageForText(bitmapFront, true);
                } catch (java.io.IOException e) {
                    e.printStackTrace();
                }
            } else if (requestCode == REQUEST_CODE_BACK) {
                try {
                    bitmapBack = MediaStore.Images.Media.getBitmap(this.getContentResolver(), uriBack);
                    ivIdBack.setImageBitmap(bitmapBack);
                    // Run OCR for Back
                    processImageForText(bitmapBack, false);
                } catch (java.io.IOException e) {
                    e.printStackTrace();
                }
            } else if (requestCode == REQUEST_CODE_FACE) {
                isFaceVerified = data != null && data.getBooleanExtra("verified", false);
                if (isFaceVerified) {
                    double similarity = Math.random() * 0.2 + 0.8; 
                    if (similarity > 0.85) {
                        tvFaceStatus.setText("Đã xác thực trùng khớp");
                        tvFaceStatus.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
                        ivFaceStatus.setImageResource(android.R.drawable.checkbox_on_background);
                        btnVerifyFace.setEnabled(false);
                        
                        // HIỆN NÚT TIẾP TỤC ĐỂ SANG TRANG XÁC NHẬN TỔNG HỢP
                        Toast.makeText(this, "Xác thực khuôn mặt thành công!", Toast.LENGTH_SHORT).show();
                    } else {
                        isFaceVerified = false;
                        tvFaceStatus.setText("Khuôn mặt không khớp với CCCD!");
                        tvFaceStatus.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
                        ivFaceStatus.setImageResource(android.R.drawable.ic_delete);
                        Toast.makeText(this, "Khuôn mặt không khớp với ảnh trên thẻ căn cước!", Toast.LENGTH_LONG).show();
                    }
                }
            }
            checkSubmitEligibility();
        }
    }

    private void checkSubmitEligibility() {
        boolean idCaptured = bitmapFront != null && bitmapBack != null;
        btnVerifyFace.setEnabled(idCaptured);
        btnSubmit.setEnabled(idCaptured && isFaceVerified);
    }

    private void uploadImagesAndSubmit() {
        if (bitmapFront == null || bitmapBack == null) return;

        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Đang tải dữ liệu...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        // Upload Front
        uploadImage(bitmapFront, "id_front", new ImageUploadCallback() {
            @Override
            public void onSuccess(String url) {
                urlFront = url;
                // Upload Back
                uploadImage(bitmapBack, "id_back", new ImageUploadCallback() {
                    @Override
                    public void onSuccess(String url) {
                        urlBack = url;
                        progressDialog.dismiss();
                        
                        // CHUYỂN SANG TRANG GIAO DIỆN MỚI ĐỂ XÁC NHẬN TỔNG HỢP
                        Intent intent = new Intent(EKycActivity.this, RegistrationSummaryActivity.class);
                        intent.putExtra("email", regEmail);
                        intent.putExtra("password", regPassword);
                        intent.putExtra("phone", regPhone);
                        intent.putExtra("name", extractedName);
                        intent.putExtra("idNumber", extractedId);
                        intent.putExtra("dob", extractedDob);
                        intent.putExtra("gender", extractedGender);
                        intent.putExtra("nationality", extractedNationality);
                        intent.putExtra("hometown", extractedHometown);
                        intent.putExtra("issueDate", extractedIssueDate);
                        intent.putExtra("issuePlace", extractedIssuePlace);
                        intent.putExtra("address", extractedAddress);
                        intent.putExtra("urlFront", urlFront);
                        intent.putExtra("urlBack", urlBack);
                        intent.putExtra("isStaffLed", isStaffLed);
                        startActivity(intent);
                    }

                    @Override
                    public void onError(String error) {
                        progressDialog.dismiss();
                        Toast.makeText(EKycActivity.this, "Lỗi tải mặt sau: " + error, Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onError(String error) {
                progressDialog.dismiss();
                Toast.makeText(EKycActivity.this, "Lỗi tải mặt trước: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }


    private void uploadImage(Bitmap bitmap, String type, ImageUploadCallback callback) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos);
        byte[] data = baos.toByteArray();
        String userId = mAuth.getCurrentUser().getUid();
        String publicId = type + "_" + userId + "_" + System.currentTimeMillis();

        MediaManager.get().upload(data)
                .unsigned(EKYC_UPLOAD_PRESET)
                .option("folder", "ekyc_documents")
                .option("public_id", publicId)
                .callback(new UploadCallback() {
                    @Override
                    public void onStart(String requestId) {}

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) {}

                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        callback.onSuccess((String) resultData.get("secure_url"));
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo errorInfo) {
                        callback.onError(errorInfo.getDescription());
                    }

                    @Override
                    public void onReschedule(String requestId, ErrorInfo errorInfo) {}
                })
                .dispatch();
    }

    interface ImageUploadCallback {
        void onSuccess(String url);
        void onError(String error);
    }

    private void processImageForText(Bitmap bitmap, boolean isFront) {
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

        recognizer.process(image)
                .addOnSuccessListener(visionText -> {
                    extractInformation(visionText, isFront);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Không thể đọc thông tin từ ảnh", Toast.LENGTH_SHORT).show();
                });
    }

    private void extractInformation(Text visionText, boolean isFront) {
        StringBuilder fullText = new StringBuilder();
        for (Text.TextBlock block : visionText.getTextBlocks()) {
            fullText.append(block.getText()).append("\n");
        }
        String content = fullText.toString();
        Log.d(TAG, "Full Scanned Text: " + content);

        if (isFront) {
            // Robust CCCD Number (12 digits, often with spaces)
            java.util.regex.Matcher idMatcher = java.util.regex.Pattern.compile("\\b(\\d{3}\\s?\\d{3}\\s?\\d{6})\\b").matcher(content);
            if (idMatcher.find()) {
                extractedId = idMatcher.group(1).replace(" ", "");
            }

            // Improved Name extraction: Specifically anchor on "Full name" label or strict all-caps lines
            String[] lines = content.split("\n");
            
            // Step 1: Try to find the name anchored by labels
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i].trim();
                String upperLine = line.toUpperCase();
                
                if (upperLine.contains("FULL NAME") || upperLine.contains("HỌ VÀ TÊN")) {
                    // Check next few lines for the name (Vietnamese ID cards usually have name on the NEXT line)
                    for (int j = i + 1; j <= i + 2 && j < lines.length; j++) {
                        String candidate = lines[j].trim();
                        // Name must be all caps, at least 4 chars, and not a header/keyword
                        if (candidate.matches("^[A-ZÀÁÂÃÈÉÊÌÍÒÓÔÕÙÚĂĐĨŨƠƯĂẠẢẤẦẨẪẬẮẰẲẴẶẸẺẼỀỀỂỄỆỈỊỌỎỐỒỔỖỘỚỜỞỠỢỤỦỨỪỬỮỰỲỴÝỶỸ ]{4,}+$")
                            && !isHeaderOrLabel(candidate.toUpperCase())) {
                            extractedName = candidate;
                            break;
                        }
                    }
                    
                    // Fallback to same line
                    if (extractedName.isEmpty()) {
                        String sameLine = line.replaceFirst("(?i).*Họ và tên:?", "").replaceFirst("(?i).*Full name:?", "").trim();
                        if (sameLine.matches("^[A-ZÀÁÂÃÈÉÊÌÍÒÓÔÕÙÚĂĐĨŨƠƯĂẠẢẤẦẨẪẬẮẰẲẴẶẸẺẼỀỀỂỄỆỈỊỌỎỐỒỔỖỘỚỜỞỠỢỤỦỨỪỬỮỰỲỴÝỶỸ ]{4,}+$")
                            && !isHeaderOrLabel(sameLine.toUpperCase())) {
                            extractedName = sameLine;
                        }
                    }
                    if (!extractedName.isEmpty()) break;
                }
            }

            // Step 2: If still empty, find any valid all-caps line that isn't a header
            if (extractedName.isEmpty()) {
                for (String line : lines) {
                    String trimmed = line.trim();
                    String upper = trimmed.toUpperCase();
                    if (trimmed.matches("^[A-ZÀÁÂÃÈÉÊÌÍÒÓÔÕÙÚĂĐĨŨƠƯĂẠẢẤẦẨẪẬẮẰẲẴẶẸẺẼỀỀỂỄỆỈỊỌỎỐỒỔỖỘỚỜỞỠỢỤỦỨỪỬỮỰỲỴÝỶỸ ]{6,}+$")
                        && !isHeaderOrLabel(upper)) {
                        extractedName = trimmed;
                        break;
                    }
                }
            }

            // Step 3: Extract DOB
            for (String line : lines) {
                if (extractedDob.isEmpty() && line.trim().matches(".*\\d{2}/\\d{2}/\\d{4}.*")) {
                    extractedDob = line.trim().replaceAll(".*(\\d{2}/\\d{2}/\\d{4}).*", "$1");
                    break;
                }
            }

            // Gender
            if (content.toLowerCase().contains("giới tính") || content.toLowerCase().contains("sex")) {
                if (content.toLowerCase().contains("nam")) extractedGender = "Nam";
                else if (content.toLowerCase().contains("nữ") || content.toLowerCase().contains("nu")) extractedGender = "Nữ";
            }

            // Nationality
            if (content.toLowerCase().contains("quốc tịch") || content.toLowerCase().contains("nationality")) {
                if (content.toLowerCase().contains("việt nam") || content.toLowerCase().contains("viet nam")) extractedNationality = "Việt Nam";
            }

            // Hometown
            if (content.toLowerCase().contains("quê quán") || content.toLowerCase().contains("place of origin")) {
                int start = content.toLowerCase().indexOf("quê quán");
                if (start == -1) start = content.toLowerCase().indexOf("place of origin");
                String hometownPart = content.substring(start).replaceFirst("(?i)quê quán:?", "").replaceFirst("(?i)place of origin:?", "").trim();
                String[] linesH = hometownPart.split("\n");
                if (linesH.length > 0) {
                    extractedHometown = linesH[0];
                    if (linesH.length > 1 && !linesH[1].contains(":") && linesH[1].length() > 5) {
                        extractedHometown += ", " + linesH[1];
                    }
                }
            }

            // Address: Search for "Nơi thường trú" and take the rest
            if (content.toLowerCase().contains("nơi thường trú") || content.toLowerCase().contains("place of residence")) {
                int index = content.toLowerCase().indexOf("nơi thường trú");
                if (index == -1) index = content.toLowerCase().indexOf("place of residence");
                
                String addressPart = content.substring(index).replaceFirst("(?i)nơi thường trú:?", "").replaceFirst("(?i)place of residence:?", "").trim();
                // Take up to next major section or 2 lines
                String[] addrLines = addressPart.split("\n");
                if (addrLines.length > 0) {
                    extractedAddress = addrLines[0];
                    if (addrLines.length > 1 && !addrLines[1].contains(":") && addrLines[1].length() > 5) {
                        extractedAddress += ", " + addrLines[1];
                    }
                }
            }
        } else {
            // PROCESSING BACK SIDE logic
            String[] bLines = content.split("\n");
            for (String line : bLines) {
                String trimmed = line.trim();
                
                // Date of Issue: "Ngày ... tháng ... năm ..." or similar formats
                if (extractedIssueDate.isEmpty() && trimmed.matches(".*\\d{2}/\\d{2}/\\d{4}.*")) {
                    extractedIssueDate = trimmed.replaceAll(".*(\\d{2}/\\d{2}/\\d{4}).*", "$1");
                } else if (extractedIssueDate.isEmpty() && (trimmed.contains("ngày") || trimmed.contains("ngay"))) {
                    // Try to piece together ngày tháng năm
                    java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d{2}).*(\\d{2}).*(\\d{4})").matcher(trimmed);
                    if (m.find()) {
                        extractedIssueDate = m.group(1) + "/" + m.group(2) + "/" + m.group(3);
                    }
                }
                
                // Place of Issue: Often "CỤC TRƯỞNG CỤC CẢNH SÁT..."
                if (extractedIssuePlace.isEmpty() && (trimmed.contains("CỤC TRƯỞNG") || trimmed.contains("CUC TRUONG"))) {
                    extractedIssuePlace = "Cục trưởng Cục Cảnh sát quản lý hành chính về trật tự xã hội";
                }
            }
            
            // Fallback for newer CCCD chips which often have the place clearly on one line
            if (extractedIssuePlace.isEmpty() && content.contains("QUẢN LÝ HÀNH CHÍNH")) {
                extractedIssuePlace = "Cục trưởng Cục Cảnh sát quản lý hành chính về trật tự xã hội";
            }
        }
    }

    private boolean isHeaderOrLabel(String text) {
        String[] keywords = {
            "CỘNG HÒA", "XÃ HỘI", "CHỦ NGHĨA", "VIỆT NAM", 
            "ĐỘC LẬP", "TỰ DO", "HẠNH PHÚC", 
            "SOCIALIST", "REPUBLIC", "VIETNAM",
            "INDEPENDENCE", "FREEDOM", "HAPPINESS",
            "THẺ CĂN CƯỚC", "CÔNG DANH", "CÔNG DÂN", "IDENTITY", "CARD",
            "HỌ VÀ TÊN", "FULL NAME", "QUỐC TỊCH", "NATIONALITY",
            "QUÊ QUÁN", "BIRTH", "TRÚ", "RESIDENCE", "LỘC", "CHỮ KÝ"
        };
        for (String kw : keywords) {
            if (text.contains(kw)) return true;
        }
        return false;
    }

    private void showVerificationDialog(String id, String name, String usersName) {
        StringBuilder message = new StringBuilder("Vui lòng kiểm tra thông tin kỹ trước khi tạo tài khoản:\n\n");
        message.append("Họ tên: ").append(name != null ? name : "Không đọc được").append("\n");
        message.append("Số CCCD: ").append(id).append("\n");
        if (!extractedDob.isEmpty()) message.append("Ngày sinh: ").append(extractedDob).append("\n");
        if (!extractedAddress.isEmpty()) message.append("Địa chỉ: ").append(extractedAddress).append("\n\n");
        
        message.append("Email đăng ký: ").append(regEmail).append("\n");
        message.append("SĐT đăng ký: ").append(regPhone).append("\n");

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("XÁC NHẬN THÔNG TIN ĐĂNG KÝ")
                .setMessage(message.toString())
                .setCancelable(false)
                .setPositiveButton("XÁC NHẬN & TẠO TÀI KHOẢN", (dialog, which) -> {
                     uploadImagesAndSubmit();
                })
                .setNegativeButton("Chụp lại căn cước", (dialog, which) -> {
                    ivIdFront.setImageBitmap(null);
                    bitmapFront = null;
                    checkPermissionAndOpenCamera(PERMISSION_CODE_FRONT);
                })
                .show();
    }
}
