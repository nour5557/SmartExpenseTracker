package com.example.smartexpensetracker.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import com.example.smartexpensetracker.model.Category;
import com.example.smartexpensetracker.util.SessionManager;

/**
 * DAO for the "categories" table. Everybody can read categories,
 * but only an administrator can add, edit or delete them (checked here).
 */
public class CategoryDAO {
    public static final int RESULT_DUPLICATE = -2;   // returned by insert/update
    public static final int RESULT_IN_USE = -2;      // returned by delete

    private final DatabaseHelper helper;
    private final SessionManager session;

    public CategoryDAO(Context context) {
        helper = DatabaseHelper.getInstance(context);
        session = new SessionManager(context);
    }

    private Category fromCursor(Cursor c) {
        return new Category(
                c.getLong(c.getColumnIndexOrThrow(DatabaseHelper.COL_ID)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_NAME)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_TYPE)));
    }

    public List<Category> getAll() {
        List<Category> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT * FROM categories ORDER BY type, name", null)) {
            while (c.moveToNext()) list.add(fromCursor(c));
        }
        return list;
    }

    public List<Category> getByType(String type) {
        List<Category> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT * FROM categories WHERE type = ? ORDER BY name",
                new String[]{type})) {
            while (c.moveToNext()) list.add(fromCursor(c));
        }
        return list;
    }

    private boolean nameExists(String name, String type, long excludeId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT 1 FROM categories WHERE LOWER(name) = LOWER(?) AND type = ? AND id <> ?",
                new String[]{name, type, String.valueOf(excludeId)})) {
            return c.moveToFirst();
        }
    }

    /** Returns the new id, RESULT_DUPLICATE, or -1 on another error. */
    public long insert(Category category) {
        session.requireAdmin();
        if (nameExists(category.getName(), category.getType(), -1)) return RESULT_DUPLICATE;
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COL_NAME, category.getName());
        values.put(DatabaseHelper.COL_TYPE, category.getType());
        return helper.getWritableDatabase().insert(DatabaseHelper.TABLE_CATEGORIES, null, values);
    }

    /** Only the name can change: changing the type would make old transactions inconsistent. */
    public int updateName(long id, String newName, String type) {
        session.requireAdmin();
        if (nameExists(newName, type, id)) return RESULT_DUPLICATE;
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COL_NAME, newName);
        return helper.getWritableDatabase().update(DatabaseHelper.TABLE_CATEGORIES, values,
                "id = ?", new String[]{String.valueOf(id)});
    }

    /** Returns 1 if deleted, 0 if not found, RESULT_IN_USE if transactions still use it. */
    public int delete(long id) {
        session.requireAdmin();
        SQLiteDatabase db = helper.getWritableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM transactions WHERE category_id = ?",
                new String[]{String.valueOf(id)})) {
            if (c.moveToFirst() && c.getInt(0) > 0) return RESULT_IN_USE;
        }
        return db.delete(DatabaseHelper.TABLE_CATEGORIES, "id = ?", new String[]{String.valueOf(id)});
    }
}
