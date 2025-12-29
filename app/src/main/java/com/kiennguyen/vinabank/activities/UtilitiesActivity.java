package com.kiennguyen.vinabank.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.kiennguyen.vinabank.R;

public class UtilitiesActivity extends AppCompatActivity {

    private CardView cardElectricity;
    private CardView cardWater;
    private CardView cardMobileTopUp;
    private CardView cardFlightTicket;
    private CardView cardMovieTicket;
    private CardView cardHotelBooking;
    private CardView cardEcommerce;
    private CardView cardBranchLocator;
    private CardView cardInterestRates;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_utilities);

        initViews();
        setupListeners();
    }

    private void initViews() {
        cardElectricity = findViewById(R.id.cardElectricity);
        cardWater = findViewById(R.id.cardWater);
        cardMobileTopUp = findViewById(R.id.cardMobileTopUp);
        cardFlightTicket = findViewById(R.id.cardFlightTicket);
        cardMovieTicket = findViewById(R.id.cardMovieTicket);
        cardHotelBooking = findViewById(R.id.cardHotelBooking);
        cardEcommerce = findViewById(R.id.cardEcommerce);
        cardBranchLocator = findViewById(R.id.cardBranchLocator);
        cardInterestRates = findViewById(R.id.cardInterestRates);
    }

    private void setupListeners() {
        cardElectricity.setOnClickListener(v -> openBillPayment("ELECTRICITY"));
        cardWater.setOnClickListener(v -> openBillPayment("WATER"));
        cardMobileTopUp.setOnClickListener(v -> openMobileTopUp());
        cardFlightTicket.setOnClickListener(v -> openBooking("FLIGHT"));
        cardMovieTicket.setOnClickListener(v -> openBooking("MOVIE"));
        cardHotelBooking.setOnClickListener(v -> openBooking("HOTEL"));
        cardEcommerce.setOnClickListener(v -> openEcommerce());
        
        cardBranchLocator.setOnClickListener(v -> {
            startActivity(new Intent(this, BranchLocatorActivity.class));
        });

        cardInterestRates.setOnClickListener(v -> {
            startActivity(new Intent(this, BankRatesActivity.class));
        });
    }

    private void openBillPayment(String billType) {
        Intent intent = new Intent(this, BillPaymentActivity.class);
        intent.putExtra("bill_type", billType);
        startActivity(intent);
    }

    private void openMobileTopUp() {
        Intent intent = new Intent(this, MobileTopUpActivity.class);
        startActivity(intent);
    }

    private void openBooking(String bookingType) {
        Intent intent = new Intent(this, BookingActivity.class);
        intent.putExtra("booking_type", bookingType);
        startActivity(intent);
    }

    private void openEcommerce() {
        Intent intent = new Intent(this, EcommercePaymentActivity.class);
        startActivity(intent);
    }
}
