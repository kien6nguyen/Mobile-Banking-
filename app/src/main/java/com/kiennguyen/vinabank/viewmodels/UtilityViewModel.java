package com.kiennguyen.vinabank.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class UtilityViewModel extends ViewModel {
    
    private final MutableLiveData<String> selectedUtility = new MutableLiveData<>();
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> paymentSuccess = new MutableLiveData<>();
    private final MutableLiveData<String> transactionReference = new MutableLiveData<>();

    // LiveData Getters
    public LiveData<String> getSelectedUtility() { return selectedUtility; }
    public LiveData<String> getErrorMessage() { return errorMessage; }
    public LiveData<Boolean> getIsLoading() { return isLoading; }
    public LiveData<Boolean> getPaymentSuccess() { return paymentSuccess; }
    public LiveData<String> getTransactionReference() { return transactionReference; }

    /**
     * Pay electricity bill
     */
    public void payElectricityBill(String customerId, double amount) {
        isLoading.setValue(true);
        // Simulate API call
        simulatePayment("ELECTRICITY", customerId, amount);
    }

    /**
     * Pay water bill
     */
    public void payWaterBill(String customerId, double amount) {
        isLoading.setValue(true);
        // Simulate API call
        simulatePayment("WATER", customerId, amount);
    }

    /**
     * Top up mobile phone
     */
    public void topUpMobile(String phoneNumber, double amount, String carrier) {
        isLoading.setValue(true);
        // Simulate API call
        simulatePayment("MOBILE_TOPUP", phoneNumber, amount);
    }

    /**
     * Book flight ticket
     */
    public void bookFlight(String flightDetails, double amount) {
        isLoading.setValue(true);
        // Simulate API call
        simulatePayment("FLIGHT", flightDetails, amount);
    }

    /**
     * Book movie ticket
     */
    public void bookMovie(String movieDetails, double amount) {
        isLoading.setValue(true);
        // Simulate API call
        simulatePayment("MOVIE", movieDetails, amount);
    }

    /**
     * Book hotel room
     */
    public void bookHotel(String hotelDetails, double amount) {
        isLoading.setValue(true);
        // Simulate API call
        simulatePayment("HOTEL", hotelDetails, amount);
    }

    /**
     * Pay for e-commerce product
     */
    public void payEcommerce(String orderDetails, double amount) {
        isLoading.setValue(true);
        // Simulate API call
        simulatePayment("ECOMMERCE", orderDetails, amount);
    }

    /**
     * Simulate payment processing
     * In real implementation, this would call actual APIs
     */
    private void simulatePayment(String type, String details, double amount) {
        // Simulate network delay
        new Thread(() -> {
            try {
                Thread.sleep(2000);
                
                // Simulate success
                String reference = type + "_" + System.currentTimeMillis();
                transactionReference.postValue(reference);
                paymentSuccess.postValue(true);
                isLoading.postValue(false);
                
            } catch (InterruptedException e) {
                errorMessage.postValue("Payment failed: " + e.getMessage());
                paymentSuccess.postValue(false);
                isLoading.postValue(false);
            }
        }).start();
    }

    /**
     * Set selected utility type
     */
    public void selectUtility(String utilityType) {
        selectedUtility.setValue(utilityType);
    }

    /**
     * Reset payment status
     */
    public void resetPaymentStatus() {
        paymentSuccess.setValue(false);
        transactionReference.setValue(null);
        errorMessage.setValue(null);
    }
}
