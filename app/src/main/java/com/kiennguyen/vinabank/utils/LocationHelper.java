package com.kiennguyen.vinabank.utils;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import androidx.core.app.ActivityCompat;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.OnSuccessListener;
import com.kiennguyen.vinabank.models.BankBranch;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class LocationHelper {

    private final Context context;
    private final FusedLocationProviderClient fusedLocationClient;

    public interface LocationCallback {
        void onLocationReceived(Location location);
        void onLocationError(String error);
    }

    public interface NearestBranchCallback {
        void onNearestBranchFound(BankBranch branch, double distance);
        void onError(String error);
    }

    public LocationHelper(Context context) {
        this.context = context;
        this.fusedLocationClient = LocationServices.getFusedLocationProviderClient(context);
    }

    /**
     * Get the current location of the user
     */
    public void getCurrentLocation(LocationCallback callback) {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            callback.onLocationError("Location permission not granted");
            return;
        }

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(new OnSuccessListener<Location>() {
                    @Override
                    public void onSuccess(Location location) {
                        if (location != null) {
                            callback.onLocationReceived(location);
                        } else {
                            callback.onLocationError("Unable to get current location");
                        }
                    }
                })
                .addOnFailureListener(e -> callback.onLocationError(e.getMessage()));
    }

    /**
     * Calculate distance between two points using Haversine formula
     * @param lat1 Latitude of first point
     * @param lon1 Longitude of first point
     * @param lat2 Latitude of second point
     * @param lon2 Longitude of second point
     * @return Distance in kilometers
     */
    public static double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        final int EARTH_RADIUS = 6371; // Radius in kilometers

        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        
        return EARTH_RADIUS * c;
    }

    /**
     * Find the nearest bank branch from current location
     */
    public void findNearestBranch(List<BankBranch> branches, NearestBranchCallback callback) {
        getCurrentLocation(new LocationCallback() {
            @Override
            public void onLocationReceived(Location location) {
                if (branches == null || branches.isEmpty()) {
                    callback.onError("No branches available");
                    return;
                }

                BankBranch nearestBranch = null;
                double minDistance = Double.MAX_VALUE;

                for (BankBranch branch : branches) {
                    double distance = calculateDistance(
                            location.getLatitude(),
                            location.getLongitude(),
                            branch.getLatitude(),
                            branch.getLongitude()
                    );

                    if (distance < minDistance) {
                        minDistance = distance;
                        nearestBranch = branch;
                    }
                }

                if (nearestBranch != null) {
                    callback.onNearestBranchFound(nearestBranch, minDistance);
                } else {
                    callback.onError("Unable to find nearest branch");
                }
            }

            @Override
            public void onLocationError(String error) {
                callback.onError(error);
            }
        });
    }

    /**
     * Sort branches by distance from current location
     */
    public void sortBranchesByDistance(List<BankBranch> branches, LocationCallback locationCallback) {
        getCurrentLocation(new LocationCallback() {
            @Override
            public void onLocationReceived(Location location) {
                Collections.sort(branches, new Comparator<BankBranch>() {
                    @Override
                    public int compare(BankBranch b1, BankBranch b2) {
                        double dist1 = calculateDistance(
                                location.getLatitude(),
                                location.getLongitude(),
                                b1.getLatitude(),
                                b1.getLongitude()
                        );
                        double dist2 = calculateDistance(
                                location.getLatitude(),
                                location.getLongitude(),
                                b2.getLatitude(),
                                b2.getLongitude()
                        );
                        return Double.compare(dist1, dist2);
                    }
                });
                locationCallback.onLocationReceived(location);
            }

            @Override
            public void onLocationError(String error) {
                locationCallback.onLocationError(error);
            }
        });
    }

    /**
     * Get branches within a certain radius (in kilometers)
     */
    public void getBranchesWithinRadius(List<BankBranch> allBranches, double radiusKm,
                                       LocationCallback locationCallback) {
        getCurrentLocation(new LocationCallback() {
            @Override
            public void onLocationReceived(Location location) {
                List<BankBranch> nearbyBranches = new ArrayList<>();
                
                for (BankBranch branch : allBranches) {
                    double distance = calculateDistance(
                            location.getLatitude(),
                            location.getLongitude(),
                            branch.getLatitude(),
                            branch.getLongitude()
                    );
                    
                    if (distance <= radiusKm) {
                        nearbyBranches.add(branch);
                    }
                }
                
                locationCallback.onLocationReceived(location);
            }

            @Override
            public void onLocationError(String error) {
                locationCallback.onLocationError(error);
            }
        });
    }

    /**
     * Format distance for display
     */
    public static String formatDistance(double distanceKm) {
        if (distanceKm < 1) {
            return String.format("%.0f m", distanceKm * 1000);
        } else {
            return String.format("%.1f km", distanceKm);
        }
    }
}
