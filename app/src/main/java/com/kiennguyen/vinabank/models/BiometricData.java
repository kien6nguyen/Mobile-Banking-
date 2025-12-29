package com.kiennguyen.vinabank.models;

import java.util.Date;

public class BiometricData {
    private String biometricId;
    private String userId;
    private String faceImageUrl;
    private String faceDataHash;
    private boolean isVerified;
    private Date enrolledAt;
    private Date lastVerifiedAt;
    private int verificationCount;

    public BiometricData() {
        // Default constructor required for Firestore
    }

    public BiometricData(String biometricId, String userId, String faceImageUrl,
                        String faceDataHash, boolean isVerified, Date enrolledAt,
                        Date lastVerifiedAt, int verificationCount) {
        this.biometricId = biometricId;
        this.userId = userId;
        this.faceImageUrl = faceImageUrl;
        this.faceDataHash = faceDataHash;
        this.isVerified = isVerified;
        this.enrolledAt = enrolledAt;
        this.lastVerifiedAt = lastVerifiedAt;
        this.verificationCount = verificationCount;
    }

    // Getters and Setters
    public String getBiometricId() { return biometricId; }
    public void setBiometricId(String biometricId) { this.biometricId = biometricId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getFaceImageUrl() { return faceImageUrl; }
    public void setFaceImageUrl(String faceImageUrl) { this.faceImageUrl = faceImageUrl; }

    public String getFaceDataHash() { return faceDataHash; }
    public void setFaceDataHash(String faceDataHash) { this.faceDataHash = faceDataHash; }

    public boolean isVerified() { return isVerified; }
    public void setVerified(boolean verified) { isVerified = verified; }

    public Date getEnrolledAt() { return enrolledAt; }
    public void setEnrolledAt(Date enrolledAt) { this.enrolledAt = enrolledAt; }

    public Date getLastVerifiedAt() { return lastVerifiedAt; }
    public void setLastVerifiedAt(Date lastVerifiedAt) { this.lastVerifiedAt = lastVerifiedAt; }

    public int getVerificationCount() { return verificationCount; }
    public void setVerificationCount(int verificationCount) { this.verificationCount = verificationCount; }
}
