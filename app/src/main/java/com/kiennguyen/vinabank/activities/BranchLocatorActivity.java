package com.kiennguyen.vinabank.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import android.graphics.Color;
import com.kiennguyen.vinabank.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;


import java.util.ArrayList;
import java.util.List;

public class BranchLocatorActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private CardView cardBranchInfo;
    private TextView tvBranchName, tvBranchAddress, tvBranchPhone;
    private Button btnDirections, btnCall;
    private ImageButton btnBack;
    private SearchView searchView;
    private FusedLocationProviderClient fusedLocationClient;

    private List<Branch> branches = new ArrayList<>();
    private Branch selectedBranch;
    private Polyline currentPolyline;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_branch_locator);

        initViews();
        setupData();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        setupListeners();
    }
    
    private void initViews() {
        cardBranchInfo = findViewById(R.id.cardBranchInfo);
        tvBranchName = findViewById(R.id.tvBranchName);
        tvBranchAddress = findViewById(R.id.tvBranchAddress);
        tvBranchPhone = findViewById(R.id.tvBranchPhone);
        btnDirections = findViewById(R.id.btnDirections);
        btnCall = findViewById(R.id.btnCall);
        btnBack = findViewById(R.id.btnBack);
        searchView = findViewById(R.id.searchView);
    }

    private void setupData() {
        // --- Hà Nội ---
        branches.add(new Branch("CN Hội Sở Chính", "54A Nguyễn Chí Thanh, Đống Đa, Hà Nội", "024.3768.6868", 21.028511, 105.808209));
        branches.add(new Branch("CN Hoàn Kiếm", "34 Lý Thái Tổ, Hoàn Kiếm, Hà Nội", "024.3934.3333", 21.026411, 105.856980));
        branches.add(new Branch("CN Ba Đình", "14 Láng Hạ, Ba Đình, Hà Nội", "024.3831.3388", 21.016339, 105.815962));
        branches.add(new Branch("CN Cầu Giấy", "100 Cầu Giấy, Quan Hoa, Cầu Giấy, Hà Nội", "024.3767.1111", 21.034720, 105.795841));
        branches.add(new Branch("PGD Tây Hồ", "200 Lạc Long Quân, Tây Hồ, Hà Nội", "024.3758.2222", 21.047076, 105.813959));

        // --- TP. Hồ Chí Minh ---
        branches.add(new Branch("CN TP. Hồ Chí Minh", "180-192 Nguyễn Công Trứ, Q.1, TP.HCM", "028.3821.2260", 10.768451, 106.698375));
        branches.add(new Branch("CN Tân Bình", "123 Trường Chinh, P.12, Q. Tân Bình, TP.HCM", "028.3821.5555", 10.796300, 106.650800));
        branches.add(new Branch("CN Nam Sài Gòn", "456 Nguyễn Văn Linh, P. Tân Phong, Q.7, TP.HCM", "028.3771.6666", 10.729300, 106.721800));
        branches.add(new Branch("CN Thủ Đức", "789 Võ Văn Ngân, TP. Thủ Đức, TP.HCM", "028.3722.7777", 10.849600, 106.771900));
        branches.add(new Branch("PGD Bến Thành", "10 Lê Thánh Tôn, P. Bến Nghé, Q.1, TP.HCM", "028.3823.8888", 10.778500, 106.701000));
        branches.add(new Branch("CN Phú Nhuận", "200 Phan Xích Long, Phú Nhuận, TP.HCM", "028.3995.9999", 10.796198, 106.689625));
        branches.add(new Branch("CN Gò Vấp", "350 Quang Trung, P.10, Gò Vấp, TP.HCM", "028.3894.0000", 10.831518, 106.666759));

        // --- Các tỉnh miền Bắc ---
        branches.add(new Branch("CN Hải Phòng", "12 Điện Biên Phủ, Ngô Quyền, Hải Phòng", "0225.3555.555", 20.858700, 106.685300));
        branches.add(new Branch("CN Quảng Ninh", "50 Lê Thánh Tông, Hạ Long, Quảng Ninh", "0203.3666.666", 20.950462, 107.078440));

        // --- Các tỉnh miền Trung ---
        branches.add(new Branch("CN Đà Nẵng", "01 Âu Cơ, Liên Chiểu, Đà Nẵng", "0236.3764.764", 16.066498, 108.157833));
        branches.add(new Branch("CN Nha Trang", "40 Thái Nguyên, Phước Tân, Nha Trang", "0258.3888.888", 12.247895, 109.186849));
        branches.add(new Branch("CN Nghệ An", "150 Nguyễn Thị Minh Khai, Vinh, Nghệ An", "0238.3999.999", 18.671378, 105.670295));

        // --- Các tỉnh miền Nam ---
        branches.add(new Branch("CN Cần Thơ", "12 Hòa Bình, Ninh Kiều, Cần Thơ", "0292.3777.777", 10.038400, 105.787500));
        branches.add(new Branch("CN Bình Dương", "34 Đại lộ Bình Dương, Thủ Dầu Một, Bình Dương", "0274.3888.888", 10.980500, 106.651700));
        branches.add(new Branch("CN Đồng Nai", "56 Phạm Văn Thuận, Biên Hòa, Đồng Nai", "0251.3666.666", 10.957500, 106.822700));
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnDirections.setOnClickListener(v -> {
            if (selectedBranch != null) {
                drawShortestPath(new LatLng(selectedBranch.lat, selectedBranch.lng));
            }
        });

        btnCall.setOnClickListener(v -> {
            if (selectedBranch != null) {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + selectedBranch.phone.replace(".", "")));
                startActivity(intent);
            }
        });

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                filterBranches(query);
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                filterBranches(newText);
                return false;
            }
        });
    }
    
    private void filterBranches(String query) {
        if (mMap == null) return;
        mMap.clear();
        
        if (query.isEmpty()) {
            for (Branch b : branches) {
                addMarker(b);
            }
            return;
        }

        LatLngBounds.Builder builder = new LatLngBounds.Builder();
        boolean hasMatches = false;
        
        for (Branch b : branches) {
            if (b.name.toLowerCase().contains(query.toLowerCase()) || 
                b.address.toLowerCase().contains(query.toLowerCase())) {
                addMarker(b);
                builder.include(new LatLng(b.lat, b.lng));
                hasMatches = true;
            }
        }
        
        if (hasMatches) {
            LatLngBounds bounds = builder.build();
            int padding = 200; // offset from edges of the map in pixels
            mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, padding));
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        // Default location (Hanoi) - will be updated if current location is found
        LatLng hanoi = new LatLng(21.028511, 105.8542);
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(hanoi, 12));

        // Add Markers
        for (Branch b : branches) {
            addMarker(b);
        }

        mMap.setOnMarkerClickListener(marker -> {
            Branch branch = (Branch) marker.getTag();
            if (branch != null) {
                selectedBranch = branch;
                showBranchInfo(branch);
            }
            return false;
        });
        
        mMap.setOnMapClickListener(latLng -> {
            cardBranchInfo.setVisibility(View.GONE);
            selectedBranch = null;
            if (currentPolyline != null) {
                currentPolyline.remove();
                currentPolyline = null;
            }
        });

        checkLocationPermission();
        getCurrentLocation();
    }

    private void getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location != null && mMap != null) {
                        LatLng currentLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 15));
                    }
                });
    }

    private void addMarker(Branch b) {
        Marker marker = mMap.addMarker(new MarkerOptions()
                .position(new LatLng(b.lat, b.lng))
                .title(b.name));
        if (marker != null) {
            marker.setTag(b);
        }
    }

    private void showBranchInfo(Branch branch) {
        cardBranchInfo.setVisibility(View.VISIBLE);
        tvBranchName.setText(branch.name);
        tvBranchAddress.setText(branch.address);
        tvBranchPhone.setText(branch.phone);
    }

    private void checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            mMap.setMyLocationEnabled(true);
        } else {
             requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                         if (mMap != null) {
                             mMap.setMyLocationEnabled(true);
                             getCurrentLocation();
                         }
                    }
                }
            });

    // Inner class for data
    private static class Branch {
        String name;
        String address;
        String phone;
        double lat;
        double lng;

        public Branch(String name, String address, String phone, double lat, double lng) {
            this.name = name;
            this.address = address;
            this.phone = phone;
            this.lat = lat;
            this.lng = lng;
        }
    }
    private void drawShortestPath(LatLng dest) {
        if (mMap == null) return;

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Vui lòng cấp quyền vị trí để tìm đường!", Toast.LENGTH_SHORT).show();
            return;
        }

        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                LatLng origin = new LatLng(location.getLatitude(), location.getLongitude());
                fetchRoute(origin, dest);
            } else {
                Toast.makeText(this, "Không tìm thấy vị trí hiện tại của bạn!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void fetchRoute(LatLng origin, LatLng dest) {
        new Thread(() -> {
            try {
                // Using OSRM API for shortest path (Contraction Hierarchies)
                String urlString = "https://router.project-osrm.org/route/v1/driving/"
                        + origin.longitude + "," + origin.latitude + ";"
                        + dest.longitude + "," + dest.latitude
                        + "?overview=full&geometries=polyline";

                URL url = new URL(urlString);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                JSONObject jsonResponse = new JSONObject(response.toString());
                JSONArray routes = jsonResponse.getJSONArray("routes");
                if (routes.length() > 0) {
                    String encodedPolyline = routes.getJSONObject(0).getString("geometry");
                    List<LatLng> path = decodePolyline(encodedPolyline);

                    runOnUiThread(() -> {
                        if (currentPolyline != null) currentPolyline.remove();
                        currentPolyline = mMap.addPolyline(new PolylineOptions()
                                .addAll(path)
                                .color(Color.BLUE)
                                .width(12));
                        
                        // Zoom to see both points
                        LatLngBounds.Builder builder = new LatLngBounds.Builder();
                        builder.include(origin);
                        builder.include(dest);
                        mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 150));
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> Toast.makeText(this, "Lỗi khi tìm đường: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private List<LatLng> decodePolyline(String encoded) {
        List<LatLng> poly = new ArrayList<>();
        int index = 0, len = encoded.length();
        int lat = 0, lng = 0;

        while (index < len) {
            int b, shift = 0, result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlat = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lat += dlat;

            shift = 0;
            result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlng = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lng += dlng;

            LatLng p = new LatLng((((double) lat / 1E5)),
                    (((double) lng / 1E5)));
            poly.add(p);
        }
        return poly;
    }
}
