package com.example.smartexpensetracker.controller;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;

import com.example.smartexpensetracker.R;
import com.example.smartexpensetracker.dao.UserDAO;
import com.example.smartexpensetracker.model.User;
import com.example.smartexpensetracker.util.PasswordUtils;

/**
 * CONTROLLER: profile and settings, for both roles.
 * Contains the IMPLICIT INTENTS (we do not name a class, Android picks the app):
 *   ACTION_DIAL    -> opens the phone dialer with a number
 *   ACTION_SENDTO  -> opens the SMS app with a pre-filled message
 * and the EXPLICIT INTENT that opens the PDF user guide screen.
 */
public class ProfileActivity extends BaseActivity {
    private TextView tvName, tvEmail, tvRole;
    private EditText etName, etCurrentPassword, etNewPassword;
    private UserDAO userDAO;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!checkLoggedIn()) return;
        setContentView(R.layout.activity_profile);
        applyInsets();

        tvName = findViewById(R.id.tv_profile_name);
        tvEmail = findViewById(R.id.tv_profile_email);
        tvRole = findViewById(R.id.tv_profile_role);
        etName = findViewById(R.id.et_name);
        etCurrentPassword = findViewById(R.id.et_current_password);
        etNewPassword = findViewById(R.id.et_new_password);
        userDAO = new UserDAO(this);

        showProfile();

        findViewById(R.id.btn_update_name).setOnClickListener(v -> updateName());
        findViewById(R.id.btn_change_password).setOnClickListener(v -> changePassword());

        // ----- implicit intent 1: phone dialer (the user still has to press the call button) -----
        findViewById(R.id.btn_call_support).setOnClickListener(v -> {
            Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + getString(R.string.support_phone)));
            startSafely(dial);
        });

        // ----- implicit intent 2: SMS app with a ready message -----
        findViewById(R.id.btn_sms_support).setOnClickListener(v -> {
            Intent sms = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + getString(R.string.support_phone)));
            sms.putExtra("sms_body", getString(R.string.support_sms_body));
            startSafely(sms);
        });

        // ----- explicit intent: our own screen -----
        findViewById(R.id.btn_user_guide).setOnClickListener(v ->
                startActivity(new Intent(this, UserGuideActivity.class)));

        findViewById(R.id.btn_logout).setOnClickListener(v -> {
            session.logout();          // erase the session
            goToLogin();               // and clear the whole back stack
        });
    }

    private void showProfile() {
        tvName.setText(session.getName());
        tvEmail.setText(session.getEmail());
        tvRole.setText(getString(R.string.label_role, session.getRole()));
        etName.setText(session.getName());
    }

    /** If no app can handle the intent (for example a tablet without SIM), we show a message instead of crashing. */
    private void startSafely(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            showToast(R.string.error_no_app);
        }
    }

    private void updateName() {
        String name = etName.getText().toString().trim();
        if (name.isEmpty()) {
            etName.setError(getString(R.string.error_name_required));
            return;
        }
        if (userDAO.updateOwnName(session.getUserId(), name) > 0) {
            session.updateName(name);
            showProfile();
            showToast(R.string.msg_name_updated);
        }
    }

    private void changePassword() {
        String current = etCurrentPassword.getText().toString();
        String newPassword = etNewPassword.getText().toString();

        User user = userDAO.getById(session.getUserId());
        if (user == null || !PasswordUtils.verifyPassword(current, user.getPasswordHash())) {
            etCurrentPassword.setError(getString(R.string.error_current_password));
            return;
        }
        if (newPassword.length() < 6) {
            etNewPassword.setError(getString(R.string.error_password_short));
            return;
        }
        userDAO.updateOwnPassword(session.getUserId(), PasswordUtils.hashPassword(newPassword));
        etCurrentPassword.setText("");
        etNewPassword.setText("");
        showToast(R.string.msg_password_changed);
    }
}
