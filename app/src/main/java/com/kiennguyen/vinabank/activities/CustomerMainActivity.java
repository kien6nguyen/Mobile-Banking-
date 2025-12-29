package com.kiennguyen.vinabank.activities;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.adapters.AccountCardAdapter;
import com.kiennguyen.vinabank.adapters.TransactionAdapter;
import com.kiennguyen.vinabank.models.BankAccount;
import com.kiennguyen.vinabank.viewmodels.AccountViewModel;
import com.kiennguyen.vinabank.viewmodels.CustomerViewModel;

import de.hdodenhof.circleimageview.CircleImageView;
import java.util.ArrayList;
import java.util.List;
import com.kiennguyen.vinabank.models.AccountType;
import com.kiennguyen.vinabank.utils.ImageUtils;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.widget.ImageView;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import androidx.activity.result.ActivityResultLauncher;

public class CustomerMainActivity extends AppCompatActivity {

    private ViewPager2 vpAccounts;
    private View btnQuickTransfer, btnQuickElectricity, btnQuickWater, btnQuickTopup, btnQuickLoan, btnQuickDeposit, btnQuickSaving;
    private View btnQuickFlight, btnQuickHotel, btnQuickMovie, btnQuickEcommerce, btnQuickBranch, btnQuickRates;
    private TextView tvUserName;
    private CircleImageView ivProfile;
    private View btnNotifications;
    private androidx.core.widget.NestedScrollView scrollView;
    
    private View layoutRecentTransfers;
    private RecyclerView rvRecentTransfers;
    private com.kiennguyen.vinabank.adapters.RecentTransferAdapter recentTransferAdapter;

    private CustomerViewModel customerViewModel;
    private AccountViewModel accountViewModel;
    private AccountCardAdapter accountCardAdapter;
    private TransactionAdapter transactionAdapter;

    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_main);

        // Initialize Firebase
        auth = FirebaseAuth.getInstance();

        // Check login
        if (auth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        initViews();
        setupViewModels();
        setupAdapters();
        setupListeners();
        loadData();
    }

    private void initViews() {
        vpAccounts = findViewById(R.id.vpAccounts);
        btnQuickTransfer = findViewById(R.id.btnQuickTransfer);
        btnQuickElectricity = findViewById(R.id.btnQuickElectricity);
        btnQuickWater = findViewById(R.id.btnQuickWater);
        btnQuickTopup = findViewById(R.id.btnQuickTopup);
        btnQuickLoan = findViewById(R.id.btnQuickLoan);
        btnQuickDeposit = findViewById(R.id.btnQuickDeposit);
        btnQuickSaving = findViewById(R.id.btnQuickSaving);
        btnQuickFlight = findViewById(R.id.btnQuickFlight);
        btnQuickHotel = findViewById(R.id.btnQuickHotel);
        btnQuickMovie = findViewById(R.id.btnQuickMovie);
        btnQuickEcommerce = findViewById(R.id.btnQuickEcommerce);
        btnQuickBranch = findViewById(R.id.btnQuickBranch);
        btnQuickRates = findViewById(R.id.btnQuickRates);
        
        layoutRecentTransfers = findViewById(R.id.layoutRecentTransfers);
        rvRecentTransfers = findViewById(R.id.rvRecentTransfers);
        
        tvUserName = findViewById(R.id.tvUserName);
        ivProfile = findViewById(R.id.ivProfile);
        btnNotifications = findViewById(R.id.btnNotifications);
        scrollView = findViewById(R.id.scrollView);
    }

    private boolean hasTriedAutoCreation = false; // Flag to prevent infinite loop

    private final ActivityResultLauncher<ScanOptions> barcodeLauncher = registerForActivityResult(new ScanContract(),
            result -> {
                if(result.getContents() == null) {
                    Toast.makeText(this, "Đã hủy quét", Toast.LENGTH_LONG).show();
                } else {
                    Intent intent = new Intent(this, TransferActivity.class);
                    intent.putExtra("TARGET_ACCOUNT_NUMBER", result.getContents());
                    startActivity(intent);
                }
            });

    private void setupViewModels() {
        customerViewModel = new ViewModelProvider(this).get(CustomerViewModel.class);
        accountViewModel = new ViewModelProvider(this).get(AccountViewModel.class);

        // Observe user name
        customerViewModel.getUserName().observe(this, userName -> {
            if (userName != null && !userName.isEmpty()) {
                tvUserName.setText(com.kiennguyen.vinabank.utils.StringUtils.formatToTitleCase(userName));
            }
        });

        // Observe profile picture
        customerViewModel.getProfilePictureUrl().observe(this, url -> {
            if (url != null && !url.isEmpty()) {
                com.bumptech.glide.Glide.with(this)
                        .load(url)
                        .placeholder(R.drawable.ic_profile)
                        .error(R.drawable.ic_profile)
                        .into(ivProfile);
            } else {
                ivProfile.setImageResource(R.drawable.ic_profile);
            }
        });
     // Observe accounts
        accountViewModel.getUserAccounts().observe(this, accounts -> {
            if (accounts != null && !accounts.isEmpty()) {
                List<BankAccount> activeAccounts = new ArrayList<>();
                for (BankAccount acc : accounts) {
                    if (acc.isActive()) {
                        activeAccounts.add(acc);
                    }
                }
                accountCardAdapter.setAccounts(activeAccounts);
            } else if (!hasTriedAutoCreation) {
                // If NO accounts, maybe create sample ones once
                hasTriedAutoCreation = true;
                customerViewModel.loadAccounts(auth.getUid());
            }
        });
    }

    private void setupAdapters() {
        accountCardAdapter = new AccountCardAdapter();
        vpAccounts.setAdapter(accountCardAdapter);
        
        accountCardAdapter.setOnAccountClickListener(new AccountCardAdapter.OnAccountClickListener() {
            @Override
            public void onAccountClick(BankAccount account) {
                if (account.getAccountType() == AccountType.SAVING) {
                    Intent intent = new Intent(CustomerMainActivity.this, SavingsDetailsActivity.class);
                    intent.putExtra("account_id", account.getAccountId());
                    startActivity(intent);
                } else if (account.getAccountType() == AccountType.MORTGAGE) {
                    Intent intent = new Intent(CustomerMainActivity.this, LoanDetailsActivity.class);
                    intent.putExtra("account_id", account.getAccountId());
                    startActivity(intent);
                }
                // For CHECKING accounts, we no longer show the detail layout as requested
            }

            @Override
            public void onQrClick(BankAccount account) {
                showQrBottomSheet(account);
            }
        });

        recentTransferAdapter = new com.kiennguyen.vinabank.adapters.RecentTransferAdapter();
        rvRecentTransfers.setAdapter(recentTransferAdapter);
        
        recentTransferAdapter.setOnRecentClickListener(accountNumber -> {
             Intent intent = new Intent(this, TransferActivity.class);
             intent.putExtra("target_account_number", accountNumber);
             startActivity(intent);
        });
    }

    private void setupListeners() {
        btnQuickTransfer.setOnClickListener(v -> startActivity(new Intent(this, TransferActivity.class)));
        btnQuickDeposit.setOnClickListener(v -> {
            // Get current account from viewpager
            if (accountCardAdapter.getItemCount() > 0) {
                int currentItem = vpAccounts.getCurrentItem();
                
                // Get the account at current position
                BankAccount currentAccount = accountCardAdapter.getAccountAt(currentItem);
                
                if (currentAccount != null) {
                    Intent intent = new Intent(this, DepositWithdrawActivity.class);
                    intent.putExtra("account_id", currentAccount.getAccountId());
                    intent.putExtra("operation", "DEPOSIT");
                    startActivity(intent);
                } else {
                    Toast.makeText(this, "Không tìm thấy thông tin tài khoản", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "Không tìm thấy tài khoản để nạp tiền", Toast.LENGTH_SHORT).show();
            }
        });
        btnQuickElectricity.setOnClickListener(v -> {
            Intent intent = new Intent(this, BillPaymentActivity.class);
            intent.putExtra("bill_type", "ELECTRICITY");
            startActivity(intent);
        });
        btnQuickWater.setOnClickListener(v -> {
            Intent intent = new Intent(this, BillPaymentActivity.class);
            intent.putExtra("bill_type", "WATER");
            startActivity(intent);
        });
        btnQuickTopup.setOnClickListener(v -> startActivity(new Intent(this, MobileTopUpActivity.class)));
        btnQuickLoan.setOnClickListener(v -> startActivity(new Intent(this, LoanRegistrationActivity.class)));
        btnQuickSaving.setOnClickListener(v -> startActivity(new Intent(this, OpenSavingsActivity.class)));

        ivProfile.setOnClickListener(v -> {
            startActivity(new Intent(this, ProfileActivity.class));
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        });

        tvUserName.setOnClickListener(v -> {
            startActivity(new Intent(this, ProfileActivity.class));
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        });

        btnNotifications.setOnClickListener(v -> {
            startActivity(new Intent(this, NotificationsActivity.class));
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        });

        btnQuickFlight.setOnClickListener(v -> {
            Intent intent = new Intent(this, BookingActivity.class);
            intent.putExtra("booking_type", "FLIGHT");
            startActivity(intent);
        });

        btnQuickHotel.setOnClickListener(v -> {
            Intent intent = new Intent(this, BookingActivity.class);
            intent.putExtra("booking_type", "HOTEL");
            startActivity(intent);
        });

        btnQuickMovie.setOnClickListener(v -> {
            Intent intent = new Intent(this, BookingActivity.class);
            intent.putExtra("booking_type", "MOVIE");
            startActivity(intent);
        });

        btnQuickEcommerce.setOnClickListener(v -> {
            startActivity(new Intent(this, EcommercePaymentActivity.class));
        });

        btnQuickBranch.setOnClickListener(v -> {
            startActivity(new Intent(this, BranchLocatorActivity.class));
        });

        btnQuickRates.setOnClickListener(v -> {
            startActivity(new Intent(this, BankRatesActivity.class));
        });

        // BOTTOM NAV LISTENERS
        findViewById(R.id.btnNavAccounts).setOnClickListener(v -> {
            startActivity(new Intent(this, MyAccountsActivity.class));
        });
        findViewById(R.id.btnNavTransfer).setOnClickListener(v -> startActivity(new Intent(this, TransferActivity.class)));
        findViewById(R.id.btnNavQr).setOnClickListener(v -> {
            ScanOptions options = new ScanOptions();
            options.setDesiredBarcodeFormats(ScanOptions.QR_CODE);
            options.setPrompt("Quét mã QR để chuyển tiền");
            options.setCameraId(0);
            options.setBeepEnabled(true);
            options.setBarcodeImageEnabled(true);
            options.setCaptureActivity(PortraitCaptureActivity.class);
            barcodeLauncher.launch(options);
        });
        findViewById(R.id.btnNavHistory).setOnClickListener(v -> startActivity(new Intent(this, TransactionHistoryActivity.class)));
        findViewById(R.id.btnNavProfile).setOnClickListener(v -> {
            startActivity(new Intent(this, ProfileActivity.class));
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        });
    }

    private void loadData() {
        String userId = auth.getUid();
        if (userId != null) {
            customerViewModel.loadUserData(userId);
            accountViewModel.loadUserAccounts(userId);
            loadRecentTransfers(userId);
        }
    }

    private void loadRecentTransfers(String userId) {
        FirebaseFirestore.getInstance().collection("transactions")
                .whereEqualTo("fromUserId", userId)
                .whereEqualTo("transactionType", "TRANSFER")
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<com.kiennguyen.vinabank.adapters.RecentTransferAdapter.RecentAccount> recentList = new ArrayList<>();
                    List<String> addedAccountNumbers = new ArrayList<>();
                    
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        String toAcc = doc.getString("toAccountNumber");
                        if (toAcc != null && !addedAccountNumbers.contains(toAcc)) {
                            addedAccountNumbers.add(toAcc);
                            String name = doc.getString("toAccountName");
                            if (name == null || name.isEmpty()) {
                                name = "Người nhận";
                            }
                            recentList.add(new com.kiennguyen.vinabank.adapters.RecentTransferAdapter.RecentAccount(name, toAcc));
                        }
                        if (recentList.size() >= 8) break;
                    }
                    
                    if (!recentList.isEmpty()) {
                        layoutRecentTransfers.setVisibility(View.VISIBLE);
                        recentTransferAdapter.setAccounts(recentList);
                    } else {
                        layoutRecentTransfers.setVisibility(View.GONE);
                    }
                })
                .addOnFailureListener(e -> {
                    android.util.Log.e("CustomerMainActivity", "Error loading recent transfers: " + e.getMessage());
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload data when returning to this activity
        if (auth.getCurrentUser() != null) {
            loadData();
        }
    }
    private void showQrBottomSheet(BankAccount account) {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme);
        View view = LayoutInflater.from(this).inflate(R.layout.layout_qr_bottom_sheet, null);
        
        ImageView ivQrCode = view.findViewById(R.id.ivQrCode);
        TextView tvQrAccountInfo = view.findViewById(R.id.tvQrAccountInfo);
        
        tvQrAccountInfo.setText("Số tài khoản: " + account.getAccountNumber());
        
        // Generate QR content
        Bitmap qrBitmap = ImageUtils.generateQRCode(account.getAccountNumber(), 512);
        if (qrBitmap != null) {
            ivQrCode.setImageBitmap(qrBitmap);
        }

        view.findViewById(R.id.btnSaveQr).setOnClickListener(v -> {
            if (qrBitmap != null) {
                String userName = tvUserName.getText().toString();
                Bitmap brandedBitmap = ImageUtils.createBrandedQRBitmap(qrBitmap, userName, account.getAccountNumber());
                
                String fileName = "QR_" + account.getAccountNumber() + ".png";
                if (ImageUtils.saveBitmapToGallery(this, brandedBitmap, fileName)) {
                    Toast.makeText(this, "Đã lưu mã QR vào thư viện", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Lỗi khi lưu mã QR", Toast.LENGTH_SHORT).show();
                }
            }
            bottomSheetDialog.dismiss();
        });

        bottomSheetDialog.setContentView(view);
        bottomSheetDialog.show();
    }
}