package com.example.smartexpensetracker.controller;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import com.example.smartexpensetracker.R;
import com.example.smartexpensetracker.adapter.TransactionAdapter;
import com.example.smartexpensetracker.dao.CategoryDAO;
import com.example.smartexpensetracker.dao.TransactionDAO;
import com.example.smartexpensetracker.model.Category;
import com.example.smartexpensetracker.model.Transaction;
import com.example.smartexpensetracker.util.AppUtils;
import com.example.smartexpensetracker.util.Constants;

/**
 * CONTROLLER: transaction history with search and filters (text, type, category, date range).
 * Two modes:
 *  - USER mode: his own transactions, tap = edit, long press = delete.
 *  - ADMIN mode (EXTRA_ADMIN_VIEW = true): all users' transactions, READ ONLY.
 */
public class TransactionListActivity extends BaseActivity {
    private boolean adminView;
    private EditText etSearch;
    private Spinner spinnerType, spinnerCategory;
    private Button btnDateFrom, btnDateTo, btnReset;
    private TextView tvCount;
    private ListView lvTransactions;

    private TransactionDAO transactionDAO;
    private CategoryDAO categoryDAO;

    private String dateFrom = null;
    private String dateTo = null;
    private List<Transaction> currentList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        adminView = getIntent().getBooleanExtra(Constants.EXTRA_ADMIN_VIEW, false);
        if (!checkAccess(adminView ? Constants.ROLE_ADMIN : Constants.ROLE_USER)) return;
        setContentView(R.layout.activity_transaction_list);
        applyInsets();

        etSearch = findViewById(R.id.et_search);
        spinnerType = findViewById(R.id.spinner_type);
        spinnerCategory = findViewById(R.id.spinner_category);
        btnDateFrom = findViewById(R.id.btn_date_from);
        btnDateTo = findViewById(R.id.btn_date_to);
        btnReset = findViewById(R.id.btn_reset);
        tvCount = findViewById(R.id.tv_count);
        lvTransactions = findViewById(R.id.lv_transactions);
        transactionDAO = new TransactionDAO(this);
        categoryDAO = new CategoryDAO(this);

        lvTransactions.setEmptyView(findViewById(R.id.tv_empty));

        if (adminView) {
            ((TextView) findViewById(R.id.tv_list_title)).setText(R.string.all_transactions_title);
            findViewById(R.id.bottom_nav).setVisibility(View.GONE);
        } else {
            setupBottomNav(R.id.nav_history);
        }

        setupFilters();

        if (!adminView) {
            // tap on a row = edit
            lvTransactions.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                    Intent intent = new Intent(TransactionListActivity.this, AddTransactionActivity.class);
                    intent.putExtra(Constants.EXTRA_TRANSACTION_ID, currentList.get(position).getId());
                    startActivity(intent);
                }
            });
            // IMPLICIT (anonymous) LISTENER: long press on a row = delete (after confirmation)
            lvTransactions.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
                @Override
                public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                    confirmDelete(currentList.get(position));
                    return true;
                }
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (lvTransactions != null) loadTransactions();
    }

    private void setupFilters() {
        // type spinner: values come from the string-array "filter_types" in strings.xml
        ArrayAdapter<CharSequence> typeAdapter = ArrayAdapter.createFromResource(this,
                R.array.filter_types, android.R.layout.simple_spinner_item);
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerType.setAdapter(typeAdapter);

        // category spinner: first item "All categories" (id 0) + the categories of the database
        List<Category> filterCategories = new ArrayList<>();
        filterCategories.add(new Category(0, getString(R.string.all_categories), ""));
        filterCategories.addAll(categoryDAO.getAll());
        ArrayAdapter<Category> categoryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, filterCategories);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(categoryAdapter);

        AdapterView.OnItemSelectedListener reloadListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadTransactions();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        };
        spinnerType.setOnItemSelectedListener(reloadListener);
        spinnerCategory.setOnItemSelectedListener(reloadListener);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                loadTransactions();
            }
        });

        btnDateFrom.setOnClickListener(v -> pickDate(true));
        btnDateTo.setOnClickListener(v -> pickDate(false));
        btnReset.setOnClickListener(v -> {
            etSearch.setText("");
            spinnerType.setSelection(0);
            spinnerCategory.setSelection(0);
            dateFrom = null;
            dateTo = null;
            btnDateFrom.setText(R.string.date_from);
            btnDateTo.setText(R.string.date_to);
            loadTransactions();
        });
    }

    private void pickDate(final boolean isFrom) {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int year, int month, int day) {
                String date = AppUtils.formatDate(year, month + 1, day);
                if (isFrom) {
                    dateFrom = date;
                    btnDateFrom.setText(date);
                } else {
                    dateTo = date;
                    btnDateTo.setText(date);
                }
                loadTransactions();
            }
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    /** Reads the filters, asks the DAO, and shows the result in the ListView. */
    private void loadTransactions() {
        String type = null;
        int typePosition = spinnerType.getSelectedItemPosition();
        if (typePosition == 1) type = Constants.TYPE_INCOME;
        else if (typePosition == 2) type = Constants.TYPE_EXPENSE;

        Category category = (Category) spinnerCategory.getSelectedItem();
        long categoryId = category == null ? 0 : category.getId();
        String text = etSearch.getText().toString().trim();

        if (adminView) {
            currentList = transactionDAO.searchAll(text, type, categoryId, dateFrom, dateTo);
        } else {
            currentList = transactionDAO.search(session.getUserId(), text, type, categoryId, dateFrom, dateTo);
        }
        lvTransactions.setAdapter(new TransactionAdapter(this, currentList, adminView));
        tvCount.setText(getString(R.string.transaction_count, currentList.size()));
    }

    private void confirmDelete(final Transaction t) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_delete_title)
                .setMessage(t.getTitle())
                .setPositiveButton(R.string.btn_delete, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        if (transactionDAO.delete(t.getId(), session.getUserId()) > 0) {
                            showToast(R.string.msg_deleted);
                            loadTransactions();
                        }
                    }
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }
}
