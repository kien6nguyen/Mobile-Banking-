package com.kiennguyen.vinabank.activities;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.auth.FirebaseAuth;
import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.fragments.AccountListFragment;
import com.kiennguyen.vinabank.models.AccountType;
import com.kiennguyen.vinabank.viewmodels.AccountViewModel;

public class MyAccountsActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TabLayout tabLayout;
    private ViewPager2 viewPager;
    private ExtendedFloatingActionButton fabAddAccount;
    private AccountViewModel accountViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_accounts);

        initViews();
        setupViewModel();
        setupViewPager();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            accountViewModel.loadUserAccounts(FirebaseAuth.getInstance().getCurrentUser().getUid());
        }
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        tabLayout = findViewById(R.id.tabLayout);
        viewPager = findViewById(R.id.viewPager);
        fabAddAccount = findViewById(R.id.fabAddAccount);

        btnBack.setOnClickListener(v -> finish());
        
        fabAddAccount.setOnClickListener(v -> showServiceOptions());
    }
    
    private void showServiceOptions() {
        String[] options = {"Mở Sổ Tiết Kiệm Online", "Đăng Ký Khoản Vay"};
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Chọn dịch vụ")
            .setItems(options, (dialog, which) -> {
                if (which == 0) {
                    startActivity(new Intent(this, OpenSavingsActivity.class));
                } else {
                    startActivity(new Intent(this, LoanRegistrationActivity.class));
                }
            })
            .show();
    }

    private void setupViewModel() {
        accountViewModel = new ViewModelProvider(this).get(AccountViewModel.class);
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            accountViewModel.loadUserAccounts(FirebaseAuth.getInstance().getCurrentUser().getUid());
        }
    }

    private void setupViewPager() {
        AccountsPagerAdapter pagerAdapter = new AccountsPagerAdapter(this);
        viewPager.setAdapter(pagerAdapter);

        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            switch (position) {
                case 0: tab.setText("Thanh toán"); break;
                case 1: tab.setText("Tiết kiệm"); break;
                case 2: tab.setText("Vay"); break;
            }
        }).attach();
    }

    private class AccountsPagerAdapter extends FragmentStateAdapter {
        public AccountsPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
            super(fragmentActivity);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 0: return AccountListFragment.newInstance(AccountType.CHECKING);
                case 1: return AccountListFragment.newInstance(AccountType.SAVING);
                case 2: return AccountListFragment.newInstance(AccountType.MORTGAGE);
                default: return AccountListFragment.newInstance(AccountType.CHECKING);
            }
        }

        @Override
        public int getItemCount() {
            return 3;
        }
    }
}
