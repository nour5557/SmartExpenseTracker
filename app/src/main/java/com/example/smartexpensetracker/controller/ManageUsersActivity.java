package com.example.smartexpensetracker.controller;

import android.content.DialogInterface;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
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
import com.example.smartexpensetracker.adapter.UserAdapter;
import com.example.smartexpensetracker.dao.UserDAO;
import com.example.smartexpensetracker.model.User;
import com.example.smartexpensetracker.util.AppUtils;
import com.example.smartexpensetracker.util.Constants;
import com.example.smartexpensetracker.util.PasswordUtils;

/**
 * CONTROLLER (admin only): list, add, edit, activate / deactivate user accounts.
 * The add/edit form is a dialog built entirely in Java code (views created programmatically).
 */
public class ManageUsersActivity extends BaseActivity {
    private ListView lvUsers;
    private UserDAO userDAO;
    private List<User> users = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!checkAccess(Constants.ROLE_ADMIN)) return;
        setContentView(R.layout.activity_manage_users);
        applyInsets();

        lvUsers = findViewById(R.id.lv_users);
        userDAO = new UserDAO(this);

        findViewById(R.id.btn_add_user).setOnClickListener(v -> showUserDialog(null));

        // tap = edit
        lvUsers.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                showUserDialog(users.get(position));
            }
        });
        // long press = activate / deactivate
        lvUsers.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                confirmToggle(users.get(position));
                return true;
            }
        });
        loadUsers();
    }

    private void loadUsers() {
        users = userDAO.getAllUsers();
        lvUsers.setAdapter(new UserAdapter(this, users));
    }

    private void confirmToggle(final User user) {
        if (user.getId() == session.getUserId() && user.isActive()) {
            showToast(R.string.error_cannot_deactivate_self);
            return;
        }
        String message = user.isActive()
                ? getString(R.string.confirm_deactivate, user.getName())
                : getString(R.string.confirm_activate, user.getName());
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_toggle_title)
                .setMessage(message)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        userDAO.setActive(user.getId(), !user.isActive());
                        showToast(R.string.msg_status_changed);
                        loadUsers();
                    }
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    /** existing == null means "add a new user", otherwise "edit this user". */
    private void showUserDialog(final User existing) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = AppUtils.dp(this, 20);
        layout.setPadding(pad, pad / 2, pad, 0);

        final EditText etName = new EditText(this);
        etName.setHint(R.string.hint_name);
        etName.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        layout.addView(etName);

        final EditText etEmail = new EditText(this);
        etEmail.setHint(R.string.hint_email);
        etEmail.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        layout.addView(etEmail);

        final EditText etPassword = new EditText(this);
        etPassword.setHint(existing == null ? R.string.hint_password : R.string.hint_password_keep);
        etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        layout.addView(etPassword);

        final Spinner spRole = new Spinner(this);
        ArrayAdapter<String> roleAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
                new String[]{Constants.ROLE_USER, Constants.ROLE_ADMIN});
        roleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spRole.setAdapter(roleAdapter);
        layout.addView(spRole);

        if (existing != null) {
            etName.setText(existing.getName());
            etEmail.setText(existing.getEmail());
            spRole.setSelection(Constants.ROLE_ADMIN.equals(existing.getRole()) ? 1 : 0);
            if (existing.getId() == session.getUserId()) spRole.setEnabled(false);   // cannot change own role
        }

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(existing == null ? R.string.add_user : R.string.edit_user)
                .setView(layout)
                .setPositiveButton(R.string.btn_save, null)     // listener set below so we can keep the dialog open on errors
                .setNegativeButton(R.string.btn_cancel, null)
                .create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (saveUser(existing, etName, etEmail, etPassword, spRole)) dialog.dismiss();
            }
        });
    }

    /** Validates the form and calls the DAO. Returns true if everything was saved. */
    private boolean saveUser(User existing, EditText etName, EditText etEmail,
                             EditText etPassword, Spinner spRole) {
        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim().toLowerCase();
        String password = etPassword.getText().toString();
        String role = spRole.getSelectedItem().toString();

        if (name.isEmpty()) {
            etName.setError(getString(R.string.error_name_required));
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.error_email_invalid));
            return false;
        }
        long excludeId = existing == null ? -1 : existing.getId();
        if (userDAO.emailExists(email, excludeId)) {
            etEmail.setError(getString(R.string.error_email_taken));
            return false;
        }

        if (existing == null) {
            if (password.length() < 6) {
                etPassword.setError(getString(R.string.error_password_short));
                return false;
            }
            User user = new User();
            user.setName(name);
            user.setEmail(email);
            user.setPasswordHash(PasswordUtils.hashPassword(password));
            user.setRole(role);
            if (userDAO.adminCreateUser(user) <= 0) {
                showToast(R.string.error_generic);
                return false;
            }
        } else {
            String newHash = null;                         // null = keep the old password
            if (!password.isEmpty()) {
                if (password.length() < 6) {
                    etPassword.setError(getString(R.string.error_password_short));
                    return false;
                }
                newHash = PasswordUtils.hashPassword(password);
            }
            userDAO.adminUpdateUser(existing.getId(), name, email, role, newHash);
        }
        showToast(R.string.msg_user_saved);
        loadUsers();
        return true;
    }
}
