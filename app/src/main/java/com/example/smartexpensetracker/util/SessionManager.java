package com.example.smartexpensetracker.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.smartexpensetracker.model.User;

/**
 * Session management with SharedPreferences (a small private key/value file).
 * It also contains the permission checks (require...) used by the DAO classes,
 * so security is verified in the data layer and not only by hiding buttons.
 */
public class SessionManager {
    private static final String PREFS_NAME = "session_prefs";
    private static final String KEY_LOGGED_IN = "logged_in";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_NAME = "name";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_ROLE = "role";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void saveLogin(User user) {
        prefs.edit()
                .putBoolean(KEY_LOGGED_IN, true)
                .putLong(KEY_USER_ID, user.getId())
                .putString(KEY_NAME, user.getName())
                .putString(KEY_EMAIL, user.getEmail())
                .putString(KEY_ROLE, user.getRole())
                .apply();
    }

    public void updateName(String name) { prefs.edit().putString(KEY_NAME, name).apply(); }

    public void logout() { prefs.edit().clear().apply(); }

    public boolean isLoggedIn() { return prefs.getBoolean(KEY_LOGGED_IN, false); }
    public long getUserId() { return prefs.getLong(KEY_USER_ID, -1L); }
    public String getName() { return prefs.getString(KEY_NAME, ""); }
    public String getEmail() { return prefs.getString(KEY_EMAIL, ""); }
    public String getRole() { return prefs.getString(KEY_ROLE, ""); }
    public boolean isAdmin() { return isLoggedIn() && Constants.ROLE_ADMIN.equals(getRole()); }

    // ---------- permission checks used by the DAO classes ----------

    /** Only an administrator may continue. */
    public void requireAdmin() {
        if (!isAdmin()) throw new SecurityException("Administrator access required");
    }

    /** Only the owner of the data may continue (not even the administrator). */
    public void requireOwner(long userId) {
        if (!isLoggedIn() || getUserId() != userId) throw new SecurityException("Not the owner of this data");
    }

    /** The owner or an administrator may continue (read-only access for the admin). */
    public void requireOwnerOrAdmin(long userId) {
        if (!isLoggedIn() || (getUserId() != userId && !isAdmin())) {
            throw new SecurityException("Access to this data is not allowed");
        }
    }
}
