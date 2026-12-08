package com.example.smartexpensetracker.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.smartexpensetracker.model.Budget;
import com.example.smartexpensetracker.util.SessionManager;

/** DAO for the "budgets" table. A user can only create/change his own budget. */
public class BudgetDAO {
    private final DatabaseHelper helper;
    private final SessionManager session;

    public BudgetDAO(Context context) {
        helper = DatabaseHelper.getInstance(context);
        session = new SessionManager(context);
    }

    /** Creates the budget of that month, or updates it if it already exists. */
    public boolean saveBudget(long userId, int year, int month, double amount) {
        session.requireOwner(userId);
        if (amount <= 0) return false;
        SQLiteDatabase db = helper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COL_AMOUNT, amount);
        int rows = db.update(DatabaseHelper.TABLE_BUDGETS, values,
                "user_id = ? AND year = ? AND month = ?",
                new String[]{String.valueOf(userId), String.valueOf(year), String.valueOf(month)});
        if (rows > 0) return true;

        values.put(DatabaseHelper.COL_USER_ID, userId);
        values.put(DatabaseHelper.COL_YEAR, year);
        values.put(DatabaseHelper.COL_MONTH, month);
        return db.insert(DatabaseHelper.TABLE_BUDGETS, null, values) > 0;
    }

    /** Returns the budget of that month or null. The owner or an admin (read only) may call it. */
    public Budget getBudget(long userId, int year, int month) {
        session.requireOwnerOrAdmin(userId);
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT * FROM budgets WHERE user_id = ? AND year = ? AND month = ?",
                new String[]{String.valueOf(userId), String.valueOf(year), String.valueOf(month)})) {
            if (!c.moveToFirst()) return null;
            Budget b = new Budget();
            b.setId(c.getLong(c.getColumnIndexOrThrow(DatabaseHelper.COL_ID)));
            b.setUserId(c.getLong(c.getColumnIndexOrThrow(DatabaseHelper.COL_USER_ID)));
            b.setYear(c.getInt(c.getColumnIndexOrThrow(DatabaseHelper.COL_YEAR)));
            b.setMonth(c.getInt(c.getColumnIndexOrThrow(DatabaseHelper.COL_MONTH)));
            b.setAmount(c.getDouble(c.getColumnIndexOrThrow(DatabaseHelper.COL_AMOUNT)));
            return b;
        }
    }
}
