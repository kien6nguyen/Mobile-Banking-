package com.kiennguyen.vinabank.models;

import java.util.Date;

public class BankBranch {
    private String branchId;
    private String branchName;
    private String address;
    private String phoneNumber;
    private double latitude;
    private double longitude;
    private String openingHours;
    private String closingHours;
    private String[] services;
    private boolean isActive;
    private Date createdAt;

    public BankBranch() {
        // Default constructor required for Firestore
    }

    public BankBranch(String branchId, String branchName, String address, String phoneNumber,
                      double latitude, double longitude, String openingHours, String closingHours,
                      String[] services, boolean isActive, Date createdAt) {
        this.branchId = branchId;
        this.branchName = branchName;
        this.address = address;
        this.phoneNumber = phoneNumber;
        this.latitude = latitude;
        this.longitude = longitude;
        this.openingHours = openingHours;
        this.closingHours = closingHours;
        this.services = services;
        this.isActive = isActive;
        this.createdAt = createdAt;
    }

    // Getters and Setters
    public String getBranchId() { return branchId; }
    public void setBranchId(String branchId) { this.branchId = branchId; }

    public String getBranchName() { return branchName; }
    public void setBranchName(String branchName) { this.branchName = branchName; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public String getOpeningHours() { return openingHours; }
    public void setOpeningHours(String openingHours) { this.openingHours = openingHours; }

    public String getClosingHours() { return closingHours; }
    public void setClosingHours(String closingHours) { this.closingHours = closingHours; }

    public String[] getServices() { return services; }
    public void setServices(String[] services) { this.services = services; }

    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }

    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
}
