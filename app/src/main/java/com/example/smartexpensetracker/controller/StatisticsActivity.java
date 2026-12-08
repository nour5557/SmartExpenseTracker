package com.example.smartexpensetracker.controller;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import com.example.smartexpensetracker.R;
import com.example.smartexpensetracker.dao.TransactionDAO;
import com.example.smartexpensetracker.model.CategoryTotal;
import com.example.smartexpensetracker.util.AppUtils;
import com.example.smartexpensetracker.util.ChartHelper;
import com.example.smartexpensetracker.util.Constants;
import com.example.smartexpensetracker.util.NotificationHelper;

/** CONTROLLER: totals, expenses by category, monthly comparison and highest spending category. */
public class StatisticsActivity extends BaseActivity {
    private TextView tvTotalIncome, tvTotalExpense, tvTotalBalance, tvTopCategory, tvComparison;
    private LinearLayout containerCategoryChart, containerMonthlyChart;
    private TransactionDAO transactionDAO;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!checkAccess(Constants.ROLE_USER)) return;
        setContentView(R.layout.activity_statistics);
        applyInsets();

        tvTotalIncome = findViewById(R.id.tv_total_income);
        tvTotalExpense = findViewById(R.id.tv_total_expense);
        tvTotalBalance = findViewById(R.id.tv_total_balance);
        tvTopCategory = findViewById(R.id.tv_top_category);
        tvComparison = findViewById(R.id.tv_comparison);
        containerCategoryChart = findViewById(R.id.container_category_chart);
        containerMonthlyChart = findViewById(R.id.container_monthly_chart);
        transactionDAO = new TransactionDAO(this);
        setupBottomNav(R.id.nav_stats);

        findViewById(R.id.btn_send_summary).setOnClickListener(v -> {
            NotificationHelper.showMonthlySummary(this, session.getUserId());
            showToast(R.string.msg_summary_sent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tvTotalIncome != null) loadData();
    }

    private void loadData() {
        long userId = session.getUserId();

        // ----- all-time totals -----
        double income = transactionDAO.getTotal(userId, Constants.TYPE_INCOME, null);
        double expense = transactionDAO.getTotal(userId, Constants.TYPE_EXPENSE, null);
        tvTotalIncome.setText(AppUtils.formatMoney(this, income));
        tvTotalExpense.setText(AppUtils.formatMoney(this, expense));
        tvTotalBalance.setText(AppUtils.formatMoney(this, income - expense));

        // ----- expenses by category (this month) + highest category -----
        containerCategoryChart.removeAllViews();
        List<CategoryTotal> totals = transactionDAO.getTotalsByCategory(userId,
                Constants.TYPE_EXPENSE, AppUtils.currentYearMonth());
        if (totals.isEmpty()) {
            tvTopCategory.setText(R.string.none);
            ChartHelper.addMessage(this, containerCategoryChart, getString(R.string.no_expenses));
        } else {
            tvTopCategory.setText(totals.get(0).getName() + "  -  "
                    + AppUtils.formatMoney(this, totals.get(0).getTotal()));
            double max = totals.get(0).getTotal();
            for (CategoryTotal ct : totals) {
                ChartHelper.addBarRow(this, containerCategoryChart, ct.getName(), ct.getTotal(), max,
                        ContextCompat.getColor(this, R.color.red));
            }
        }

        // ----- monthly spending comparison: the last 6 months, oldest first -----
        containerMonthlyChart.removeAllViews();
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.add(Calendar.MONTH, -5);
        List<String> labels = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        double max = 0;
        for (int i = 0; i < 6; i++) {
            int y = cal.get(Calendar.YEAR);
            int m = cal.get(Calendar.MONTH) + 1;
            double total = transactionDAO.getTotal(userId, Constants.TYPE_EXPENSE, AppUtils.yearMonth(y, m));
            labels.add(AppUtils.monthLabel(y, m));
            values.add(total);
            max = Math.max(max, total);
            cal.add(Calendar.MONTH, 1);
        }
        for (int i = 0; i < labels.size(); i++) {
            int color = ContextCompat.getColor(this, i == labels.size() - 1 ? R.color.green : R.color.navy);
            ChartHelper.addBarRow(this, containerMonthlyChart, labels.get(i), values.get(i), max, color);
        }

        // ----- this month compared with last month -----
        double thisMonth = values.get(5);
        double lastMonth = values.get(4);
        String change = "-";
        if (lastMonth > 0) {
            change = String.format(Locale.US, "%+.0f%%", (thisMonth - lastMonth) / lastMonth * 100);
        }
        tvComparison.setText(getString(R.string.vs_last_month, change));
    }
}
