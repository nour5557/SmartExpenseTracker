package com.example.smartexpensetracker.controller;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;

import com.example.smartexpensetracker.R;
import com.example.smartexpensetracker.dao.UserDAO;
import com.example.smartexpensetracker.util.PasswordUtils;

/**
 * CONTROLLER of the registration screen.
 * Here the buttons use the style from class: android:onClick="register" in the XML
 * calls the public method register(View) below.
 */
public class RegisterActivity extends BaseActivity {
    private EditText etName, etEmail, etPassword, etConfirmPassword;
    private UserDAO userDAO;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        applyInsets();

        etName = findViewById(R.id.et_name);
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        etConfirmPassword = findViewById(R.id.et_confirm_password);
        userDAO = new UserDAO(this);
    }

    /** Called by android:onClick="register". */
    public void register(View v) {
        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirm = etConfirmPassword.getText().toString();

        // ----- validation -----
        if (name.isEmpty()) {
            etName.setError(getString(R.string.error_name_required));
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.error_email_invalid));
            return;
        }
        if (password.length() < 6) {
            etPassword.setError(getString(R.string.error_password_short));
            return;
        }
        if (!password.equals(confirm)) {
            etConfirmPassword.setError(getString(R.string.error_password_mismatch));
            return;
        }
        if (userDAO.emailExists(email, -1)) {
            etEmail.setError(getString(R.string.error_email_taken));
            return;
        }

        // ----- save: the password is hashed BEFORE it reaches the database -----
        String hash = PasswordUtils.hashPassword(password);
        long id = userDAO.registerUser(name, email, hash);
        if (id > 0) {
            showToast(R.string.msg_registered);
            finish();                                   // back to the login screen
        } else {
            showToast(R.string.error_generic);
        }
    }

    /** Called by android:onClick="goToLogin". */
    public void goToLogin(View v) {
        finish();
    }
}
