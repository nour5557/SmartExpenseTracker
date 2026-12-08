package com.example.smartexpensetracker.controller;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.widget.ImageViewCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.smartexpensetracker.R;
import com.example.smartexpensetracker.util.SessionManager;

/**
 * Parent class of all our screens (CONTROLLER layer).
 * It contains what every screen needs: the session, the access check,
 * the system-bar padding and the bottom navigation bar.
 */
public abstract class BaseActivity extends AppCompatActivity {
    protected SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // our colors are designed for a light background, so we always use the light theme
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        session = new SessionManager(this);
    }

    /**
     * ROLE-BASED ACCESS CONTROL. Every protected screen calls this first.
     * If the person is not logged in or has the wrong role, we go back to the login screen.
     */
    protected boolean checkAccess(String requiredRole) {
        if (!session.isLoggedIn() || !requiredRole.equals(session.getRole())) {
            goToLogin();
            return false;
        }
        return true;
    }

    /** For screens open to both roles (profile, user guide). */
    protected boolean checkLoggedIn() {
        if (!session.isLoggedIn()) {
            goToLogin();
            return false;
        }
        return true;
    }

    protected void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /** Keeps the content out of the status bar / navigation bar / keyboard. The root view must have id "main". */
    protected void applyInsets() {
        View root = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }

    /** Wires the 5 items of layout_bottom_nav.xml with EXPLICIT INTENTS (we name the target class). */
    protected void setupBottomNav(int selectedId) {
        int[] ids = {R.id.nav_home, R.id.nav_history, R.id.nav_add, R.id.nav_budget, R.id.nav_stats};
        final Class<?>[] targets = {UserDashboardActivity.class, TransactionListActivity.class,
                AddTransactionActivity.class, BudgetActivity.class, StatisticsActivity.class};

        for (int i = 0; i < ids.length; i++) {
            View item = findViewById(ids[i]);
            final Class<?> target = targets[i];
            if (ids[i] == selectedId) {
                highlightNavItem((ViewGroup) item);
            } else {
                item.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent intent = new Intent(BaseActivity.this, target);
                        if (target == UserDashboardActivity.class) {
                            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                        }
                        startActivity(intent);
                        if (!(BaseActivity.this instanceof UserDashboardActivity)) finish();
                    }
                });
            }
        }
    }

    /** Selected item: green icon on a light-green pill and a bold green label. The round "Add" button keeps its own look. */
    private void highlightNavItem(ViewGroup item) {
        ImageView icon = (ImageView) item.getChildAt(0);
        TextView label = (TextView) item.getChildAt(1);
        int green = ContextCompat.getColor(this, R.color.green);
        if (item.getId() != R.id.nav_add) {
            icon.setBackgroundResource(R.drawable.bg_nav_selected);
            ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(green));
        }
        label.setTextColor(green);
        label.setTypeface(null, Typeface.BOLD);
    }

    protected void showToast(int messageResId) {
        Toast.makeText(this, messageResId, Toast.LENGTH_SHORT).show();
    }
}
