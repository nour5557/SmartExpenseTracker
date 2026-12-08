package com.example.smartexpensetracker.controller;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import com.example.smartexpensetracker.R;
import com.example.smartexpensetracker.dao.UserDAO;
import com.example.smartexpensetracker.model.User;
import com.example.smartexpensetracker.util.PasswordUtils;

/**
 * CONTROLLER of the login screen (view = activity_login.xml, model = User, data = UserDAO).
 *
 * EXPLICIT LISTENER: this class "implements View.OnClickListener" and has one onClick method.
 * IMPLICIT (anonymous) LISTENER: the OnTouchListener below is created inline with "new ...".
 */
public class LoginActivity extends BaseActivity implements View.OnClickListener {
    private EditText etEmail, etPassword;
    private Button btnLogin;
    private TextView tvRegister;
    private UserDAO userDAO;

    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // session management: if somebody is already logged in, skip the login screen
        if (session.isLoggedIn()) {
            redirectByRole();
            return;
        }

        setContentView(R.layout.activity_login);
        applyInsets();

        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        btnLogin = findViewById(R.id.btn_login);
        tvRegister = findViewById(R.id.tv_register);
        userDAO = new UserDAO(this);

        btnLogin.setOnClickListener(this);
        tvRegister.setOnClickListener(this);

        // implicit listener: small press effect on the button (returns false so the click still works)
        btnLogin.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    v.setAlpha(0.7f);
                } else if (event.getAction() == MotionEvent.ACTION_UP
                        || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    v.setAlpha(1f);
                }
                return false;
            }
        });
    }

    @Override
    public void onClick(View v) {
        if (v.getId() == R.id.btn_login) {
            attemptLogin();
        } else if (v.getId() == R.id.tv_register) {
            startActivity(new Intent(this, RegisterActivity.class));   // explicit intent
        }
    }

    private void attemptLogin() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.error_email_invalid));
            return;
        }
        if (password.isEmpty()) {
            etPassword.setError(getString(R.string.error_password_short));
            return;
        }

        User user = userDAO.getByEmail(email);
        if (user == null || !PasswordUtils.verifyPassword(password, user.getPasswordHash())) {
            showToast(R.string.error_login_failed);   // same message for both cases: do not reveal which part is wrong
            return;
        }
        if (!user.isActive()) {
            showToast(R.string.error_account_disabled);
            return;
        }

        session.saveLogin(user);
        redirectByRole();
    }

    /** Role-based redirection: ADMIN -> admin dashboard, USER -> user dashboard. */
    private void redirectByRole() {
        Intent intent;
        if (session.isAdmin()) {
            intent = new Intent(this, AdminDashboardActivity.class);
        } else {
            intent = new Intent(this, UserDashboardActivity.class);
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
