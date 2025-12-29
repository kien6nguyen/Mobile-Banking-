package com.kiennguyen.vinabank.viewmodels;

import android.location.Location;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.kiennguyen.vinabank.models.BankBranch;
import com.kiennguyen.vinabank.utils.LocationHelper;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class BranchViewModel extends ViewModel {
    
    private final FirebaseFirestore db;
    private final MutableLiveData<List<BankBranch>> branches = new MutableLiveData<>();
    private final MutableLiveData<BankBranch> nearestBranch = new MutableLiveData<>();
    private final MutableLiveData<Double> distanceToNearest = new MutableLiveData<>();
    private final MutableLiveData<Location> currentLocation = new MutableLiveData<>();
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);

    public BranchViewModel() {
        this.db = FirebaseFirestore.getInstance();
    }

    // LiveData Getters
    public LiveData<List<BankBranch>> getBranches() { return branches; }
    public LiveData<BankBranch> getNearestBranch() { return nearestBranch; }
    public LiveData<Double> getDistanceToNearest() { return distanceToNearest; }
    public LiveData<Location> getCurrentLocation() { return currentLocation; }
    public LiveData<String> getErrorMessage() { return errorMessage; }
    public LiveData<Boolean> getIsLoading() { return isLoading; }

    /**
     * Load all bank branches from Firestore
     */
    public void loadBranches() {
        isLoading.setValue(true);
        db.collection("branches")
                .whereEqualTo("isActive", true)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<BankBranch> branchList = new ArrayList<>();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        BankBranch branch = document.toObject(BankBranch.class);
                        branchList.add(branch);
                    }
                    branches.setValue(branchList);
                    isLoading.setValue(false);
                })
                .addOnFailureListener(e -> {
                    errorMessage.setValue("Failed to load branches: " + e.getMessage());
                    isLoading.setValue(false);
                });
    }

    /**
     * Find nearest branch from current location
     */
    public void findNearestBranch(LocationHelper locationHelper) {
        List<BankBranch> branchList = branches.getValue();
        if (branchList == null || branchList.isEmpty()) {
            errorMessage.setValue("No branches available");
            return;
        }

        isLoading.setValue(true);
        locationHelper.findNearestBranch(branchList, new LocationHelper.NearestBranchCallback() {
            @Override
            public void onNearestBranchFound(BankBranch branch, double distance) {
                nearestBranch.setValue(branch);
                distanceToNearest.setValue(distance);
                isLoading.setValue(false);
            }

            @Override
            public void onError(String error) {
                errorMessage.setValue(error);
                isLoading.setValue(false);
            }
        });
    }

    /**
     * Sort branches by distance from current location
     */
    public void sortBranchesByDistance(LocationHelper locationHelper) {
        List<BankBranch> branchList = branches.getValue();
        if (branchList == null || branchList.isEmpty()) {
            return;
        }

        isLoading.setValue(true);
        locationHelper.sortBranchesByDistance(branchList, new LocationHelper.LocationCallback() {
            @Override
            public void onLocationReceived(Location location) {
                currentLocation.setValue(location);
                branches.setValue(branchList); // Trigger update with sorted list
                isLoading.setValue(false);
            }

            @Override
            public void onLocationError(String error) {
                errorMessage.setValue(error);
                isLoading.setValue(false);
            }
        });
    }

    /**
     * Get branches within a specific radius (in km)
     */
    public void getBranchesWithinRadius(LocationHelper locationHelper, double radiusKm) {
        List<BankBranch> allBranches = branches.getValue();
        if (allBranches == null || allBranches.isEmpty()) {
            return;
        }

        isLoading.setValue(true);
        locationHelper.getBranchesWithinRadius(allBranches, radiusKm, new LocationHelper.LocationCallback() {
            @Override
            public void onLocationReceived(Location location) {
                currentLocation.setValue(location);
                // Filter branches within radius
                List<BankBranch> nearbyBranches = new ArrayList<>();
                for (BankBranch branch : allBranches) {
                    double distance = LocationHelper.calculateDistance(
                            location.getLatitude(),
                            location.getLongitude(),
                            branch.getLatitude(),
                            branch.getLongitude()
                    );
                    if (distance <= radiusKm) {
                        nearbyBranches.add(branch);
                    }
                }
                branches.setValue(nearbyBranches);
                isLoading.setValue(false);
            }

            @Override
            public void onLocationError(String error) {
                errorMessage.setValue(error);
                isLoading.setValue(false);
            }
        });
    }

    /**
     * Calculate distance to a specific branch
     */
    public double calculateDistanceToBranch(BankBranch branch, Location userLocation) {
        if (userLocation == null) {
            return 0;
        }
        return LocationHelper.calculateDistance(
                userLocation.getLatitude(),
                userLocation.getLongitude(),
                branch.getLatitude(),
                branch.getLongitude()
        );
    }

    /**
     * Get current location
     */
    public void updateCurrentLocation(LocationHelper locationHelper) {
        locationHelper.getCurrentLocation(new LocationHelper.LocationCallback() {
            @Override
            public void onLocationReceived(Location location) {
                currentLocation.setValue(location);
            }

            @Override
            public void onLocationError(String error) {
                errorMessage.setValue(error);
            }
        });
    }
}
