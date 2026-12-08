package com.example.smartexpensetracker.controller;

import android.content.DialogInterface;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;

import androidx.appcompat.app.AlertDialog;

import java.util.ArrayList;
import java.util.List;

import com.example.smartexpensetracker.R;
import com.example.smartexpensetracker.dao.CategoryDAO;
import com.example.smartexpensetracker.model.Category;
import com.example.smartexpensetracker.util.AppUtils;
import com.example.smartexpensetracker.util.Constants;

/** CONTROLLER (admin only): add, rename and delete the global categories. */
public class ManageCategoriesActivity extends BaseActivity {
    private ListView lvCategories;
    private CategoryDAO categoryDAO;
    private List<Category> categories = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!checkAccess(Constants.ROLE_ADMIN)) return;
        setContentView(R.layout.activity_manage_categories);
        applyInsets();

        lvCategories = findViewById(R.id.lv_categories);
        categoryDAO = new CategoryDAO(this);

        findViewById(R.id.btn_add_category).setOnClickListener(v -> showCategoryDialog(null));

        lvCategories.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                showCategoryDialog(categories.get(position));          // tap = edit
            }
        });
        lvCategories.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                confirmDelete(categories.get(position));               // long press = delete
                return true;
            }
        });
        loadCategories();
    }

    private void loadCategories() {
        categories = categoryDAO.getAll();
        List<String> labels = new ArrayList<>();
        for (Category c : categories) {
            labels.add(getString(R.string.category_row, c.getName(), c.getType()));
        }
        lvCategories.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels));
    }

    private void confirmDelete(final Category category) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.btn_delete)
                .setMessage(getString(R.string.confirm_delete_category, category.getName()))
                .setPositiveButton(R.string.btn_delete, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        int result = categoryDAO.delete(category.getId());
                        if (result == CategoryDAO.RESULT_IN_USE) {
                            showToast(R.string.error_category_in_use);
                        } else if (result > 0) {
                            showToast(R.string.msg_deleted);
                            loadCategories();
                        }
                    }
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    /** existing == null means "add". When editing, only the name can change (not the type). */
    private void showCategoryDialog(final Category existing) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = AppUtils.dp(this, 20);
        layout.setPadding(pad, pad / 2, pad, 0);

        final EditText etName = new EditText(this);
        etName.setHint(R.string.hint_category_name);
        etName.setInputType(InputType.TYPE_CLASS_TEXT);
        layout.addView(etName);

        final Spinner spType = new Spinner(this);
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
                new String[]{Constants.TYPE_EXPENSE, Constants.TYPE_INCOME});
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spType.setAdapter(typeAdapter);
        layout.addView(spType);

        if (existing != null) {
            etName.setText(existing.getName());
            spType.setSelection(Constants.TYPE_INCOME.equals(existing.getType()) ? 1 : 0);
            spType.setEnabled(false);
        }

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(existing == null ? R.string.add_category : R.string.edit_category)
                .setView(layout)
                .setPositiveButton(R.string.btn_save, null)
                .setNegativeButton(R.string.btn_cancel, null)
                .create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String name = etName.getText().toString().trim();
                if (name.isEmpty()) {
                    etName.setError(getString(R.string.error_category_name));
                    return;
                }
                String type = spType.getSelectedItem().toString();
                long result;
                if (existing == null) {
                    result = categoryDAO.insert(new Category(0, name, type));
                } else {
                    result = categoryDAO.updateName(existing.getId(), name, existing.getType());
                }
                if (result == CategoryDAO.RESULT_DUPLICATE) {
                    etName.setError(getString(R.string.error_category_exists));
                } else if (result > 0) {
                    showToast(R.string.msg_category_saved);
                    loadCategories();
                    dialog.dismiss();
                } else {
                    showToast(R.string.error_generic);
                }
            }
        });
    }
}
