package com.example.smartexpensetracker.controller;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import java.util.List;

import com.example.smartexpensetracker.R;
import com.example.smartexpensetracker.dao.BudgetDAO;
import com.example.smartexpensetracker.dao.TransactionDAO;
import com.example.smartexpensetracker.model.Budget;
import com.example.smartexpensetracker.model.CategoryTotal;
import com.example.smartexpensetracker.model.Transaction;
import com.example.smartexpensetracker.util.AppUtils;
import com.example.smartexpensetracker.util.ChartHelper;
import com.example.smartexpensetracker.util.Constants;

/**
 * CONTROLLER of the user dashboard: income, expenses, balance, budget progress,
 * a small expense chart and the 5 latest transactions (rows built in Java code).
 */
public class UserDashboardActivity extends BaseActivity {
    private TextView tvGreeting, tvIncome, tvExpense, tvBalance, tvBudgetSummary, tvBudgetStatus;
    private ProgressBar progressBudget;
    private LinearLayout containerCategoryBars, containerRecent;
    private TransactionDAO transactionDAO;
    private BudgetDAO budgetDAO;

    // Android 13+: asks the user for the permission to show notifications
    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> { });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!checkAccess(Constants.ROLE_USER)) return;     // role check
        setContentView(R.layout.activity_user_dashboard);
        applyInsets();

        tvGreeting = findViewById(R.id.tv_greeting);
        tvIncome = findViewById(R.id.tv_income);
        tvExpense = findViewById(R.id.tv_expense);
        tvBalance = findViewById(R.id.tv_balance);
        tvBudgetSummary = findViewById(R.id.tv_budget_summary);
        tvBudgetStatus = findViewById(R.id.tv_budget_status);
        progressBudget = findViewById(R.id.progress_budget);
        containerCategoryBars = findViewById(R.id.container_category_bars);
        containerRecent = findViewById(R.id.container_recent);
        transactionDAO = new TransactionDAO(this);
        budgetDAO = new BudgetDAO(this);

        tvGreeting.setText(getString(R.string.greeting, session.getName()));
        findViewById(R.id.btn_profile).setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
        setupBottomNav(R.id.nav_home);

        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    /** onResume runs every time we come back to this screen, so the numbers are always fresh. */
    @Override
    protected void onResume() {
        super.onResume();
        if (tvIncome != null) loadData();
    }

    private void loadData() {
        long userId = session.getUserId();
        String ym = AppUtils.currentYearMonth();

        double income = transactionDAO.getTotal(userId, Constants.TYPE_INCOME, ym);
        double expense = transactionDAO.getTotal(userId, Constants.TYPE_EXPENSE, ym);
        tvIncome.setText(AppUtils.formatMoney(this, income));
        tvExpense.setText(AppUtils.formatMoney(this, expense));
        tvBalance.setText(AppUtils.formatMoney(this, income - expense));

        // ----- budget -----
        Budget budget = budgetDAO.getBudget(userId, AppUtils.currentYear(), AppUtils.currentMonth());
        if (budget == null) {
            tvBudgetSummary.setText(R.string.no_budget);
            progressBudget.setProgress(0);
            tvBudgetStatus.setText("");
        } else {
            int percent = AppUtils.percentUsed(expense, budget.getAmount());
            int color = AppUtils.budgetColor(this, percent);
            progressBudget.setProgress(Math.min(percent, 100));
            progressBudget.setProgressTintList(ColorStateList.valueOf(color));
            tvBudgetSummary.setText(getString(R.string.budget_summary,
                    AppUtils.formatMoney(this, expense),
                    AppUtils.formatMoney(this, budget.getAmount()), percent));
            tvBudgetStatus.setTextColor(color);
            if (percent >= 100) tvBudgetStatus.setText(R.string.status_exceeded);
            else if (percent >= 80) tvBudgetStatus.setText(R.string.status_warning);
            else tvBudgetStatus.setText(R.string.status_ok);
        }

        // ----- visual summary: top 3 expense categories (views created in Java) -----
        containerCategoryBars.removeAllViews();
        List<CategoryTotal> totals = transactionDAO.getTotalsByCategory(userId, Constants.TYPE_EXPENSE, ym);
        if (totals.isEmpty()) {
            ChartHelper.addMessage(this, containerCategoryBars, getString(R.string.no_expenses));
        } else {
            double max = totals.get(0).getTotal();
            for (int i = 0; i < Math.min(3, totals.size()); i++) {
                CategoryTotal ct = totals.get(i);
                ChartHelper.addBarRow(this, containerCategoryBars, ct.getName(), ct.getTotal(), max,
                        ContextCompat.getColor(this, R.color.red));
            }
        }

        // ----- recent transactions (rows created in Java) -----
        containerRecent.removeAllViews();
        List<Transaction> recent = transactionDAO.getRecent(userId, 5);
        if (recent.isEmpty()) {
            ChartHelper.addMessage(this, containerRecent, getString(R.string.no_transactions));
        } else {
            for (Transaction t : recent) containerRecent.addView(createTransactionRow(t));
        }
    }

    /** Builds one row (title + category/date on the left, amount on the right) without any XML. */
    private View createTransactionRow(Transaction t) {
        boolean income = Constants.TYPE_INCOME.equals(t.getType());

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        int pad = AppUtils.dp(this, 8);
        row.setPadding(0, pad, 0, pad);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int color = ContextCompat.getColor(this, income ? R.color.green : R.color.red);

        // round icon: green arrow up for income, red arrow down for expense
        ImageView icon = new ImageView(this);
        icon.setImageResource(income ? R.drawable.ic_trending_up : R.drawable.ic_trending_down);
        icon.setBackgroundResource(income ? R.drawable.bg_icon_income : R.drawable.bg_icon_expense);
        ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(color));
        int iconPad = AppUtils.dp(this, 9);
        icon.setPadding(iconPad, iconPad, iconPad, iconPad);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int iconSize = AppUtils.dp(this, 40);
        row.addView(icon, new LinearLayout.LayoutParams(iconSize, iconSize));

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams leftParams =
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        leftParams.setMarginStart(AppUtils.dp(this, 12));
        leftParams.setMarginEnd(AppUtils.dp(this, 8));
        row.addView(left, leftParams);

        TextView title = new TextView(this);
        title.setText(t.getTitle());
        title.setTextSize(16);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        left.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText(t.getCategoryName() + " - " + t.getDate());
        subtitle.setTextSize(13);
        subtitle.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        left.addView(subtitle);

        TextView amount = new TextView(this);
        amount.setText((income ? "+ " : "- ") + AppUtils.formatMoney(this, t.getAmount()));
        amount.setTextSize(16);
        amount.setTypeface(null, Typeface.BOLD);
        amount.setTextColor(color);
        row.addView(amount);

        return row;
    }
}
