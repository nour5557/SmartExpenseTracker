package com.example.smartexpensetracker.controller;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import java.util.ArrayList;
import java.util.List;

import com.example.smartexpensetracker.R;
import com.example.smartexpensetracker.dao.CategoryDAO;
import com.example.smartexpensetracker.dao.TransactionDAO;
import com.example.smartexpensetracker.model.Category;
import com.example.smartexpensetracker.model.Transaction;
import com.example.smartexpensetracker.util.AppUtils;
import com.example.smartexpensetracker.util.Constants;
import com.example.smartexpensetracker.util.NotificationHelper;

/**
 * CONTROLLER: add a transaction, or edit one (when an id is received in the Intent).
 * EXPLICIT LISTENER: the class implements View.OnClickListener (one onClick for 3 buttons).
 */
public class AddTransactionActivity extends BaseActivity implements View.OnClickListener {
    private EditText etTitle, etAmount, etDescription;
    private RadioGroup rgType;
    private RadioButton rbIncome, rbExpense;
    private Spinner spinnerCategory;
    private Button btnDate, btnSave, btnDelete;
    private TextView tvScreenTitle;

    private TransactionDAO transactionDAO;
    private CategoryDAO categoryDAO;

    private long editingId = -1;            // -1 = we are adding a new transaction
    private String selectedDate;
    private List<Category> categories = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!checkAccess(Constants.ROLE_USER)) return;
        setContentView(R.layout.activity_add_transaction);
        applyInsets();

        tvScreenTitle = findViewById(R.id.tv_screen_title);
        etTitle = findViewById(R.id.et_title);
        etAmount = findViewById(R.id.et_amount);
        etDescription = findViewById(R.id.et_description);
        rgType = findViewById(R.id.rg_type);
        rbIncome = findViewById(R.id.rb_income);
        rbExpense = findViewById(R.id.rb_expense);
        spinnerCategory = findViewById(R.id.spinner_category);
        btnDate = findViewById(R.id.btn_date);
        btnSave = findViewById(R.id.btn_save);
        btnDelete = findViewById(R.id.btn_delete);
        transactionDAO = new TransactionDAO(this);
        categoryDAO = new CategoryDAO(this);

        btnDate.setOnClickListener(this);
        btnSave.setOnClickListener(this);
        btnDelete.setOnClickListener(this);
        setupBottomNav(R.id.nav_add);

        editingId = getIntent().getLongExtra(Constants.EXTRA_TRANSACTION_ID, -1);
        if (editingId != -1) {
            // EDIT MODE. getById also checks the owner: another user's id returns null.
            Transaction t = transactionDAO.getById(editingId, session.getUserId());
            if (t == null) {
                showToast(R.string.error_access_denied);
                finish();
                return;
            }
            tvScreenTitle.setText(R.string.edit_transaction);
            etTitle.setText(t.getTitle());
            etAmount.setText(String.valueOf(t.getAmount()));
            etDescription.setText(t.getDescription());
            selectedDate = t.getDate();
            if (Constants.TYPE_INCOME.equals(t.getType())) rbIncome.setChecked(true);
            else rbExpense.setChecked(true);
            loadCategories(t.getType(), t.getCategoryId());
        } else {
            tvScreenTitle.setText(R.string.add_transaction);
            selectedDate = AppUtils.today();
            rbExpense.setChecked(true);
            loadCategories(Constants.TYPE_EXPENSE, -1);
            btnDelete.setVisibility(View.GONE);
        }
        updateDateButton();

        // when the type changes, the list of categories changes too (income categories / expense categories)
        rgType.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                loadCategories(currentType(), -1);
            }
        });
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btn_date) {
            showDatePicker();
        } else if (id == R.id.btn_save) {
            saveTransaction();
        } else if (id == R.id.btn_delete) {
            confirmDelete();
        }
    }

    private String currentType() {
        return rbIncome.isChecked() ? Constants.TYPE_INCOME : Constants.TYPE_EXPENSE;
    }

    private void loadCategories(String type, long selectCategoryId) {
        categories = categoryDAO.getByType(type);
        ArrayAdapter<Category> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categories);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);
        for (int i = 0; i < categories.size(); i++) {
            if (categories.get(i).getId() == selectCategoryId) spinnerCategory.setSelection(i);
        }
    }

    private void updateDateButton() {
        btnDate.setText(getString(R.string.pick_date, selectedDate));
    }

    private void showDatePicker() {
        String[] parts = selectedDate.split("-");
        int year = Integer.parseInt(parts[0]);
        int month = Integer.parseInt(parts[1]) - 1;     // DatePickerDialog months start at 0
        int day = Integer.parseInt(parts[2]);
        new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int y, int m, int d) {
                selectedDate = AppUtils.formatDate(y, m + 1, d);
                updateDateButton();
            }
        }, year, month, day).show();
    }

    private void saveTransaction() {
        // ----- validation: empty title, invalid amount, missing category -----
        String title = etTitle.getText().toString().trim();
        if (title.isEmpty()) {
            etTitle.setError(getString(R.string.error_title_required));
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(etAmount.getText().toString().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            amount = 0;
        }
        if (amount <= 0 || Double.isNaN(amount) || Double.isInfinite(amount)) {
            etAmount.setError(getString(R.string.error_amount_invalid));
            return;
        }
        Category category = (Category) spinnerCategory.getSelectedItem();
        if (category == null) {
            showToast(R.string.error_category_required);
            return;
        }

        Transaction t = new Transaction();
        t.setUserId(session.getUserId());          // always the logged-in user, never taken from the screen
        t.setCategoryId(category.getId());
        t.setTitle(title);
        t.setAmount(amount);
        t.setType(currentType());
        t.setDescription(etDescription.getText().toString().trim());
        t.setDate(selectedDate);

        boolean ok;
        if (editingId == -1) {
            ok = transactionDAO.insert(t) > 0;
        } else {
            t.setId(editingId);
            ok = transactionDAO.update(t) > 0;
        }

        if (ok) {
            if (Constants.TYPE_EXPENSE.equals(t.getType())) {
                NotificationHelper.checkBudget(this, session.getUserId());   // 80 percent / exceeded alerts
            }
            showToast(R.string.msg_saved);
            finish();
        } else {
            showToast(R.string.msg_not_saved);
        }
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_delete_title)
                .setMessage(R.string.confirm_delete_msg)
                .setPositiveButton(R.string.btn_delete, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        if (transactionDAO.delete(editingId, session.getUserId()) > 0) {
                            showToast(R.string.msg_deleted);
                            finish();
                        }
                    }
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }
}
