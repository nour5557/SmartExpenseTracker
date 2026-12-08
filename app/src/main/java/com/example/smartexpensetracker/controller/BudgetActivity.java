package com.example.smartexpensetracker.controller;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.Locale;

import com.example.smartexpensetracker.R;
import com.example.smartexpensetracker.dao.BudgetDAO;
import com.example.smartexpensetracker.dao.TransactionDAO;
import com.example.smartexpensetracker.model.Budget;
import com.example.smartexpensetracker.util.AppUtils;
import com.example.smartexpensetracker.util.Constants;
import com.example.smartexpensetracker.util.NotificationHelper;

/** CONTROLLER: create / update the monthly budget and see how much is spent. */
public class BudgetActivity extends BaseActivity {
    private TextView tvMonth, tvPercent, tvSpent, tvRemaining, tvStatus;
    private EditText etBudgetAmount;
    private ProgressBar progressBudget;
    private Button btnPrev, btnNext, btnSave;
    private BudgetDAO budgetDAO;
    private TransactionDAO transactionDAO;

    private int year;
    private int month;      // 1..12, the month currently shown

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!checkAccess(Constants.ROLE_USER)) return;
        setContentView(R.layout.activity_budget);
        applyInsets();

        tvMonth = findViewById(R.id.tv_month);
        tvPercent = findViewById(R.id.tv_percent);
        tvSpent = findViewById(R.id.tv_spent);
        tvRemaining = findViewById(R.id.tv_remaining);
        tvStatus = findViewById(R.id.tv_status);
        etBudgetAmount = findViewById(R.id.et_budget_amount);
        progressBudget = findViewById(R.id.progress_budget);
        btnPrev = findViewById(R.id.btn_prev);
        btnNext = findViewById(R.id.btn_next);
        btnSave = findViewById(R.id.btn_save_budget);
        budgetDAO = new BudgetDAO(this);
        transactionDAO = new TransactionDAO(this);
        setupBottomNav(R.id.nav_budget);

        year = AppUtils.currentYear();
        month = AppUtils.currentMonth();

        btnPrev.setOnClickListener(v -> {
            month--;
            if (month < 1) { month = 12; year--; }
            refresh();
        });
        btnNext.setOnClickListener(v -> {
            month++;
            if (month > 12) { month = 1; year++; }
            refresh();
        });
        btnSave.setOnClickListener(v -> saveBudget());
        refresh();
    }

    private void saveBudget() {
        double amount;
        try {
            amount = Double.parseDouble(etBudgetAmount.getText().toString().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            amount = 0;
        }
        if (amount <= 0 || Double.isNaN(amount) || Double.isInfinite(amount)) {
            etBudgetAmount.setError(getString(R.string.error_amount_invalid));
            return;
        }
        if (budgetDAO.saveBudget(session.getUserId(), year, month, amount)) {
            showToast(R.string.msg_budget_saved);
            refresh();
            if (year == AppUtils.currentYear() && month == AppUtils.currentMonth()) {
                NotificationHelper.checkBudget(this, session.getUserId());
            }
        } else {
            showToast(R.string.msg_not_saved);
        }
    }

    /** Shows the budget, the spent amount, the remaining amount and the progress bar of the chosen month. */
    private void refresh() {
        long userId = session.getUserId();
        tvMonth.setText(AppUtils.monthLabel(year, month));

        Budget budget = budgetDAO.getBudget(userId, year, month);
        double spent = transactionDAO.getTotal(userId, Constants.TYPE_EXPENSE, AppUtils.yearMonth(year, month));
        tvSpent.setText(getString(R.string.label_spent, AppUtils.formatMoney(this, spent)));

        if (budget == null) {
            etBudgetAmount.setText("");
            progressBudget.setProgress(0);
            tvPercent.setText("-");
            tvRemaining.setText("");
            tvStatus.setText(R.string.no_budget);
            return;
        }

        etBudgetAmount.setText(String.format(Locale.US, "%.2f", budget.getAmount()));
        int percent = AppUtils.percentUsed(spent, budget.getAmount());
        int color = AppUtils.budgetColor(this, percent);

        progressBudget.setProgress(Math.min(percent, 100));
        progressBudget.setProgressTintList(ColorStateList.valueOf(color));
        tvPercent.setText(String.format(Locale.US, "%d%%", percent));
        tvPercent.setTextColor(color);
        tvRemaining.setText(getString(R.string.label_remaining,
                AppUtils.formatMoney(this, budget.getAmount() - spent)));

        tvStatus.setTextColor(color);
        if (percent >= 100) tvStatus.setText(R.string.status_exceeded);
        else if (percent >= 80) tvStatus.setText(R.string.status_warning);
        else tvStatus.setText(R.string.status_ok);
    }
}
