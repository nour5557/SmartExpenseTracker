package com.example.smartexpensetracker.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import com.example.smartexpensetracker.model.CategoryTotal;
import com.example.smartexpensetracker.model.Transaction;
import com.example.smartexpensetracker.util.SessionManager;

/**
 * DAO for the "transactions" table.
 * PRIVACY RULES (checked here, not only in the screens):
 *  - insert / update / delete / getById: only the OWNER (even the admin cannot modify).
 *  - search / totals of one user: the owner, or an admin for read-only totals.
 *  - searchAll and global statistics: administrator only (read-only).
 * Every query uses "?" placeholders, never string concatenation of user input (no SQL injection).
 */
public class TransactionDAO {
    private static final String BASE_SELECT =
            "SELECT t.id, t.user_id, t.category_id, t.title, t.amount, t.type, t.description, t.date, "
                    + "c.name AS category_name, u.name AS user_name "
                    + "FROM transactions t "
                    + "JOIN categories c ON c.id = t.category_id "
                    + "JOIN users u ON u.id = t.user_id ";

    private final DatabaseHelper helper;
    private final SessionManager session;

    public TransactionDAO(Context context) {
        helper = DatabaseHelper.getInstance(context);
        session = new SessionManager(context);
    }

    private Transaction fromCursor(Cursor c) {
        Transaction t = new Transaction();
        t.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        t.setUserId(c.getLong(c.getColumnIndexOrThrow("user_id")));
        t.setCategoryId(c.getLong(c.getColumnIndexOrThrow("category_id")));
        t.setTitle(c.getString(c.getColumnIndexOrThrow("title")));
        t.setAmount(c.getDouble(c.getColumnIndexOrThrow("amount")));
        t.setType(c.getString(c.getColumnIndexOrThrow("type")));
        t.setDescription(c.getString(c.getColumnIndexOrThrow("description")));
        t.setDate(c.getString(c.getColumnIndexOrThrow("date")));
        t.setCategoryName(c.getString(c.getColumnIndexOrThrow("category_name")));
        t.setUserName(c.getString(c.getColumnIndexOrThrow("user_name")));
        return t;
    }

    private ContentValues toValues(Transaction t) {
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COL_USER_ID, t.getUserId());
        values.put(DatabaseHelper.COL_CATEGORY_ID, t.getCategoryId());
        values.put(DatabaseHelper.COL_TITLE, t.getTitle());
        values.put(DatabaseHelper.COL_AMOUNT, t.getAmount());
        values.put(DatabaseHelper.COL_TYPE, t.getType());
        values.put(DatabaseHelper.COL_DESCRIPTION, t.getDescription());
        values.put(DatabaseHelper.COL_DATE, t.getDate());
        return values;
    }

    // ================================================================ CRUD (owner only)

    /** Returns the new id, or -1 if the data is invalid. */
    public long insert(Transaction t) {
        session.requireOwner(t.getUserId());
        if (t.getAmount() <= 0 || t.getTitle() == null || t.getTitle().trim().isEmpty()) return -1;
        return helper.getWritableDatabase().insert(DatabaseHelper.TABLE_TRANSACTIONS, null, toValues(t));
    }

    /** The WHERE clause contains user_id, so a user can never update another user's row. */
    public int update(Transaction t) {
        session.requireOwner(t.getUserId());
        if (t.getAmount() <= 0 || t.getTitle() == null || t.getTitle().trim().isEmpty()) return 0;
        return helper.getWritableDatabase().update(DatabaseHelper.TABLE_TRANSACTIONS, toValues(t),
                "id = ? AND user_id = ?",
                new String[]{String.valueOf(t.getId()), String.valueOf(t.getUserId())});
    }

    public int delete(long transactionId, long userId) {
        session.requireOwner(userId);
        return helper.getWritableDatabase().delete(DatabaseHelper.TABLE_TRANSACTIONS,
                "id = ? AND user_id = ?",
                new String[]{String.valueOf(transactionId), String.valueOf(userId)});
    }

    /** Returns null if the transaction does not exist OR belongs to someone else. */
    public Transaction getById(long transactionId, long userId) {
        session.requireOwner(userId);
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(BASE_SELECT + "WHERE t.id = ? AND t.user_id = ?",
                new String[]{String.valueOf(transactionId), String.valueOf(userId)})) {
            return c.moveToFirst() ? fromCursor(c) : null;
        }
    }

    // ================================================================ search / filters

    /** Filters: text (title or description), type, category (0 = all), dateFrom, dateTo (null = no limit). */
    public List<Transaction> search(long userId, String text, String type, long categoryId,
                                    String dateFrom, String dateTo) {
        session.requireOwner(userId);
        return runSearch(userId, text, type, categoryId, dateFrom, dateTo);
    }

    /** Administrator only: all users' transactions (read only). */
    public List<Transaction> searchAll(String text, String type, long categoryId,
                                       String dateFrom, String dateTo) {
        session.requireAdmin();
        return runSearch(null, text, type, categoryId, dateFrom, dateTo);
    }

    private List<Transaction> runSearch(Long userId, String text, String type, long categoryId,
                                        String dateFrom, String dateTo) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1 = 1 ");
        List<String> args = new ArrayList<>();

        if (userId != null) {
            sql.append("AND t.user_id = ? ");
            args.add(String.valueOf(userId));
        }
        if (text != null && !text.trim().isEmpty()) {
            sql.append("AND (t.title LIKE ? OR t.description LIKE ?) ");
            String like = "%" + text.trim() + "%";
            args.add(like);
            args.add(like);
        }
        if (type != null && !type.isEmpty()) {
            sql.append("AND t.type = ? ");
            args.add(type);
        }
        if (categoryId > 0) {
            sql.append("AND t.category_id = ? ");
            args.add(String.valueOf(categoryId));
        }
        if (dateFrom != null && !dateFrom.isEmpty()) {
            sql.append("AND t.date >= ? ");
            args.add(dateFrom);
        }
        if (dateTo != null && !dateTo.isEmpty()) {
            sql.append("AND t.date <= ? ");
            args.add(dateTo);
        }
        sql.append("ORDER BY t.date DESC, t.id DESC");   // chronological order, newest first

        List<Transaction> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(sql.toString(), args.toArray(new String[0]))) {
            while (c.moveToNext()) list.add(fromCursor(c));
        }
        return list;
    }

    public List<Transaction> getRecent(long userId, int limit) {
        session.requireOwner(userId);
        List<Transaction> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        // limit is an int (not user text) so it is safe to put it in the SQL text
        try (Cursor c = db.rawQuery(BASE_SELECT + "WHERE t.user_id = ? ORDER BY t.date DESC, t.id DESC LIMIT " + limit,
                new String[]{String.valueOf(userId)})) {
            while (c.moveToNext()) list.add(fromCursor(c));
        }
        return list;
    }

    // ================================================================ statistics of one user

    /** Sum of a type (INCOME/EXPENSE). yearMonth like "2026-11", or null for all time. */
    public double getTotal(long userId, String type, String yearMonth) {
        session.requireOwnerOrAdmin(userId);
        String sql = "SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE user_id = ? AND type = ?";
        List<String> args = new ArrayList<>();
        args.add(String.valueOf(userId));
        args.add(type);
        if (yearMonth != null) {
            sql += " AND substr(date, 1, 7) = ?";
            args.add(yearMonth);
        }
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, args.toArray(new String[0]))) {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        }
    }

    /** Totals per category, biggest first. */
    public List<CategoryTotal> getTotalsByCategory(long userId, String type, String yearMonth) {
        session.requireOwnerOrAdmin(userId);
        String sql = "SELECT c.name, SUM(t.amount) AS total, COUNT(*) AS cnt "
                + "FROM transactions t JOIN categories c ON c.id = t.category_id "
                + "WHERE t.user_id = ? AND t.type = ?";
        List<String> args = new ArrayList<>();
        args.add(String.valueOf(userId));
        args.add(type);
        if (yearMonth != null) {
            sql += " AND substr(t.date, 1, 7) = ?";
            args.add(yearMonth);
        }
        sql += " GROUP BY c.id ORDER BY total DESC";

        List<CategoryTotal> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, args.toArray(new String[0]))) {
            while (c.moveToNext()) list.add(new CategoryTotal(c.getString(0), c.getDouble(1), c.getInt(2)));
        }
        return list;
    }

    // ================================================================ global statistics (admin only)

    public long countAll() {
        session.requireAdmin();
        return DatabaseUtils.queryNumEntries(helper.getReadableDatabase(), DatabaseHelper.TABLE_TRANSACTIONS);
    }

    public double getGlobalTotal(String type) {
        session.requireAdmin();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type = ?",
                new String[]{type})) {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        }
    }

    /** Most frequently used categories (by number of transactions). */
    public List<CategoryTotal> getTopCategoriesByUsage(int limit) {
        session.requireAdmin();
        List<CategoryTotal> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT c.name, SUM(t.amount) AS total, COUNT(*) AS cnt "
                + "FROM transactions t JOIN categories c ON c.id = t.category_id "
                + "GROUP BY c.id ORDER BY cnt DESC, total DESC LIMIT " + limit, null)) {
            while (c.moveToNext()) list.add(new CategoryTotal(c.getString(0), c.getDouble(1), c.getInt(2)));
        }
        return list;
    }
}
