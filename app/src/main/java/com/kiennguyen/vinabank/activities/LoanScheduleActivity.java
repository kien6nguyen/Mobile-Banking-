package com.kiennguyen.vinabank.activities;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.kiennguyen.vinabank.R;
import com.kiennguyen.vinabank.utils.CurrencyUtils;
import java.util.ArrayList;
import java.util.List;

public class LoanScheduleActivity extends AppCompatActivity {

    private RecyclerView rvSchedule;
    private double amount, rate;
    private int term;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_loan_schedule);

        amount = getIntent().getDoubleExtra("amount", 0);
        term = getIntent().getIntExtra("term", 0);
        rate = getIntent().getDoubleExtra("rate", 0.12);

        rvSchedule = findViewById(R.id.rvSchedule);
        rvSchedule.setLayoutManager(new LinearLayoutManager(this));

        findViewById(R.id.toolbar).setOnClickListener(v -> finish());

        generateSchedule();
    }

    private void generateSchedule() {
        List<ScheduleItem> items = new ArrayList<>();
        double principalPerMonth = amount / term;
        double remainingBalance = amount;
        double totalInterestAccumulated = 0;

        for (int i = 1; i <= term; i++) {
            double interest = remainingBalance * (rate / 12.0);
            double total = principalPerMonth + interest;
            
            totalInterestAccumulated += interest;
            items.add(new ScheduleItem(i, principalPerMonth, interest, total));
            remainingBalance -= principalPerMonth;
            if (remainingBalance < 0) remainingBalance = 0;
        }

        rvSchedule.setAdapter(new ScheduleAdapter(items));

        // Update Summary
        ((TextView)findViewById(R.id.tvTotalPrincipal)).setText(CurrencyUtils.formatCurrency(amount));
        ((TextView)findViewById(R.id.tvTotalInterest)).setText(CurrencyUtils.formatCurrency(totalInterestAccumulated));
        ((TextView)findViewById(R.id.tvGrandTotal)).setText(CurrencyUtils.formatCurrency(amount + totalInterestAccumulated));
    }

    private static class ScheduleItem {
        int period;
        double principal, interest, total;
        ScheduleItem(int period, double principal, double interest, double total) {
            this.period = period;
            this.principal = principal;
            this.interest = interest;
            this.total = total;
        }
    }

    private class ScheduleAdapter extends RecyclerView.Adapter<ScheduleAdapter.ViewHolder> {
        private final List<ScheduleItem> items;
        ScheduleAdapter(List<ScheduleItem> items) { this.items = items; }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_loan_schedule, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ScheduleItem item = items.get(position);
            holder.tvPeriod.setText(String.valueOf(item.period));
            holder.tvPrincipal.setText(CurrencyUtils.formatCurrencyPlain(item.principal));
            holder.tvInterest.setText(CurrencyUtils.formatCurrencyPlain(item.interest));
            holder.tvTotal.setText(CurrencyUtils.formatCurrencyPlain(item.total));
        }

        @Override
        public int getItemCount() { return items.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvPeriod, tvPrincipal, tvInterest, tvTotal;
            ViewHolder(View v) {
                super(v);
                tvPeriod = v.findViewById(R.id.tvPeriod);
                tvPrincipal = v.findViewById(R.id.tvPrincipal);
                tvInterest = v.findViewById(R.id.tvInterest);
                tvTotal = v.findViewById(R.id.tvTotal);
            }
        }
    }
}
