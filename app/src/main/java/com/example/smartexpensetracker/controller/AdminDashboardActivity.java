package com.example.smartexpensetracker.controller;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.List;

import com.example.smartexpensetracker.R;
import com.example.smartexpensetracker.dao.TransactionDAO;
import com.example.smartexpensetracker.dao.UserDAO;
import com.example.smartexpensetracker.model.CategoryTotal;
import com.example.smartexpensetracker.util.AppUtils;
import com.example.smartexpensetracker.util.ChartHelper;
import com.example.smartexpensetracker.util.Constants;

/** CONTROLLER of the administrator dashboard: global numbers + shortcuts to the admin screens. */
public class AdminDashboardActivity extends BaseActivity {
    private TextView tvUsers, tvTransactions, tvIncome, tvExpense;
    private LinearLayout containerTopCategories;
    private UserDAO userDAO;
    private TransactionDAO transactionDAO;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!checkAccess(Constants.ROLE_ADMIN)) return;      // only an ADMIN may enter
        setContentView(R.layout.activity_admin_dashboard);
        applyInsets();

        tvUsers = findViewById(R.id.tv_total_users);
        tvTransactions = findViewById(R.id.tv_total_transactions);
        tvIncome = findViewById(R.id.tv_global_income);
        tvExpense = findViewById(R.id.tv_global_expense);
        containerTopCategories = findViewById(R.id.container_top_categories);
        userDAO = new UserDAO(this);
        transactionDAO = new TransactionDAO(this);

        // explicit intents: we name the destination class
        findViewById(R.id.btn_manage_users).setOnClickListener(v ->
                startActivity(new Intent(this, ManageUsersActivity.class)));
        findViewById(R.id.btn_manage_categories).setOnClickListener(v ->
                startActivity(new Intent(this, ManageCategoriesActivity.class)));
        findViewById(R.id.btn_view_all_transactions).setOnClickListener(v -> {
            Intent intent = new Intent(this, TransactionListActivity.class);
            intent.putExtra(Constants.EXTRA_ADMIN_VIEW, true);       // read-only mode
            startActivity(intent);
        });
        findViewById(R.id.btn_profile).setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tvUsers != null) loadData();
    }

    private void loadData() {
        tvUsers.setText(String.valueOf(userDAO.countUsers()));
        tvTransactions.setText(String.valueOf(transactionDAO.countAll()));
        tvIncome.setText(AppUtils.formatMoney(this, transactionDAO.getGlobalTotal(Constants.TYPE_INCOME)));
        tvExpense.setText(AppUtils.formatMoney(this, transactionDAO.getGlobalTotal(Constants.TYPE_EXPENSE)));

        containerTopCategories.removeAllViews();
        List<CategoryTotal> top = transactionDAO.getTopCategoriesByUsage(5);
        if (top.isEmpty()) {
            ChartHelper.addMessage(this, containerTopCategories, getString(R.string.no_transactions));
            return;
        }
        double max = top.get(0).getCount();
        for (CategoryTotal ct : top) {
            // for this chart the "value" is the number of transactions, so we build the label by hand
            addCountRow(ct, max);
        }
    }

    /** Programmatic row: category name + count, and a bar proportional to the count. */
    private void addCountRow(CategoryTotal ct, double max) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, AppUtils.dp(this, 6), 0, AppUtils.dp(this, 6));

        TextView label = new TextView(this);
        label.setText(getString(R.string.categories_usage, ct.getName(), ct.getCount()));
        label.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        row.addView(label);

        LinearLayout track = new LinearLayout(this);
        track.setWeightSum(1f);
        track.setBackgroundResource(R.drawable.bg_bar_track);
        LinearLayout.LayoutParams trackParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, AppUtils.dp(this, 10));
        trackParams.topMargin = AppUtils.dp(this, 4);
        row.addView(track, trackParams);

        android.view.View bar = new android.view.View(this);
        bar.setBackgroundResource(R.drawable.bg_bar_fill);          // rounded ends
        bar.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.green)));
        track.addView(bar, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, (float) (ct.getCount() / max)));

        containerTopCategories.addView(row);
    }
}
