package com.example.smartexpensetracker.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import com.example.smartexpensetracker.model.User;
import com.example.smartexpensetracker.util.Constants;
import com.example.smartexpensetracker.util.SessionManager;

/**
 * DAO = Data Access Object. ALL SQL about the "users" table is here and nowhere else.
 * Activities (controllers) never write SQL, they call these methods.
 * Methods that only an administrator may use start with session.requireAdmin().
 */
public class UserDAO {
    private final DatabaseHelper helper;
    private final SessionManager session;

    public UserDAO(Context context) {
        helper = DatabaseHelper.getInstance(context);
        session = new SessionManager(context);
    }

    private User fromCursor(Cursor c) {
        User user = new User();
        user.setId(c.getLong(c.getColumnIndexOrThrow(DatabaseHelper.COL_ID)));
        user.setName(c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_NAME)));
        user.setEmail(c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_EMAIL)));
        user.setPasswordHash(c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_PASSWORD_HASH)));
        user.setRole(c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_ROLE)));
        user.setActive(c.getInt(c.getColumnIndexOrThrow(DatabaseHelper.COL_ACTIVE)) == 1);
        return user;
    }

    // ---------------------------------------------------------------- public (no session needed)

    /** Self registration. The role is forced to USER here, nobody can register as ADMIN. */
    public long registerUser(String name, String email, String passwordHash) {
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COL_NAME, name);
        values.put(DatabaseHelper.COL_EMAIL, email.toLowerCase());
        values.put(DatabaseHelper.COL_PASSWORD_HASH, passwordHash);
        values.put(DatabaseHelper.COL_ROLE, Constants.ROLE_USER);
        values.put(DatabaseHelper.COL_ACTIVE, 1);
        return helper.getWritableDatabase().insert(DatabaseHelper.TABLE_USERS, null, values);
    }

    /** excludeUserId = -1 to check all users, or an id to ignore (used when editing a user). */
    public boolean emailExists(String email, long excludeUserId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT 1 FROM users WHERE LOWER(email) = LOWER(?) AND id <> ?",
                new String[]{email, String.valueOf(excludeUserId)})) {
            return c.moveToFirst();
        }
    }

    public User getByEmail(String email) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT * FROM users WHERE LOWER(email) = LOWER(?)",
                new String[]{email})) {
            return c.moveToFirst() ? fromCursor(c) : null;
        }
    }

    public User getById(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT * FROM users WHERE id = ?", new String[]{String.valueOf(id)})) {
            return c.moveToFirst() ? fromCursor(c) : null;
        }
    }

    // ---------------------------------------------------------------- the user edits his own account

    public int updateOwnName(long userId, String name) {
        session.requireOwner(userId);
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COL_NAME, name);
        return helper.getWritableDatabase().update(DatabaseHelper.TABLE_USERS, values,
                "id = ?", new String[]{String.valueOf(userId)});
    }

    public int updateOwnPassword(long userId, String newHash) {
        session.requireOwner(userId);
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COL_PASSWORD_HASH, newHash);
        return helper.getWritableDatabase().update(DatabaseHelper.TABLE_USERS, values,
                "id = ?", new String[]{String.valueOf(userId)});
    }

    // ---------------------------------------------------------------- administrator only

    public List<User> getAllUsers() {
        session.requireAdmin();
        List<User> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT * FROM users ORDER BY role, name", null)) {
            while (c.moveToNext()) list.add(fromCursor(c));
        }
        return list;
    }

    public long countUsers() {
        session.requireAdmin();
        return DatabaseUtils.queryNumEntries(helper.getReadableDatabase(), DatabaseHelper.TABLE_USERS);
    }

    /** Admin creates an account with a chosen role. Returns the new id or -1. */
    public long adminCreateUser(User user) {
        session.requireAdmin();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COL_NAME, user.getName());
        values.put(DatabaseHelper.COL_EMAIL, user.getEmail().toLowerCase());
        values.put(DatabaseHelper.COL_PASSWORD_HASH, user.getPasswordHash());
        values.put(DatabaseHelper.COL_ROLE, user.getRole());
        values.put(DatabaseHelper.COL_ACTIVE, 1);
        return helper.getWritableDatabase().insert(DatabaseHelper.TABLE_USERS, null, values);
    }

    /**
     * Admin edits an account. newHash = null means "keep the old password".
     * The admin cannot change the role of his own account (to avoid locking himself out).
     */
    public int adminUpdateUser(long id, String name, String email, String role, String newHash) {
        session.requireAdmin();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COL_NAME, name);
        values.put(DatabaseHelper.COL_EMAIL, email.toLowerCase());
        if (id != session.getUserId()) values.put(DatabaseHelper.COL_ROLE, role);
        if (newHash != null) values.put(DatabaseHelper.COL_PASSWORD_HASH, newHash);
        return helper.getWritableDatabase().update(DatabaseHelper.TABLE_USERS, values,
                "id = ?", new String[]{String.valueOf(id)});
    }

    /** Deactivate or reactivate. An admin cannot deactivate himself. */
    public int setActive(long id, boolean active) {
        session.requireAdmin();
        if (id == session.getUserId() && !active) return 0;
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COL_ACTIVE, active ? 1 : 0);
        return helper.getWritableDatabase().update(DatabaseHelper.TABLE_USERS, values,
                "id = ?", new String[]{String.valueOf(id)});
    }
}
