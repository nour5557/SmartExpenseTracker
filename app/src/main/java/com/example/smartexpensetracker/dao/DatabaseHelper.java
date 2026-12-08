package com.example.smartexpensetracker.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.smartexpensetracker.util.Constants;
import com.example.smartexpensetracker.util.PasswordUtils;

/**
 * Creates and upgrades the SQLite database. Same role as MaBaseOpenHelper in class.
 * It is a singleton: the whole app shares one instance (one connection).
 */
public class DatabaseHelper extends SQLiteOpenHelper {
    public static final String DB_NAME = "expense_tracker.db";
    public static final int DB_VERSION = 1;

    public static final String TABLE_USERS = "users";
    public static final String TABLE_CATEGORIES = "categories";
    public static final String TABLE_TRANSACTIONS = "transactions";
    public static final String TABLE_BUDGETS = "budgets";

    public static final String COL_ID = "id";
    public static final String COL_NAME = "name";
    public static final String COL_EMAIL = "email";
    public static final String COL_PASSWORD_HASH = "password_hash";
    public static final String COL_ROLE = "role";
    public static final String COL_ACTIVE = "active";
    public static final String COL_TYPE = "type";
    public static final String COL_USER_ID = "user_id";
    public static final String COL_CATEGORY_ID = "category_id";
    public static final String COL_TITLE = "title";
    public static final String COL_AMOUNT = "amount";
    public static final String COL_DESCRIPTION = "description";
    public static final String COL_DATE = "date";
    public static final String COL_MONTH = "month";
    public static final String COL_YEAR = "year";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    /** SQLite ignores foreign keys unless we switch them on for every connection. */
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL, "
                + "email TEXT NOT NULL UNIQUE, "
                + "password_hash TEXT NOT NULL, "
                + "role TEXT NOT NULL CHECK (role IN ('ADMIN','USER')), "
                + "active INTEGER NOT NULL DEFAULT 1)");

        db.execSQL("CREATE TABLE categories ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL, "
                + "type TEXT NOT NULL CHECK (type IN ('INCOME','EXPENSE')), "
                + "UNIQUE (name, type))");

        db.execSQL("CREATE TABLE transactions ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "user_id INTEGER NOT NULL, "
                + "category_id INTEGER NOT NULL, "
                + "title TEXT NOT NULL, "
                + "amount REAL NOT NULL CHECK (amount > 0), "
                + "type TEXT NOT NULL CHECK (type IN ('INCOME','EXPENSE')), "
                + "description TEXT, "
                + "date TEXT NOT NULL, "
                + "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE, "
                + "FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE RESTRICT)");

        db.execSQL("CREATE TABLE budgets ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "user_id INTEGER NOT NULL, "
                + "month INTEGER NOT NULL CHECK (month BETWEEN 1 AND 12), "
                + "year INTEGER NOT NULL, "
                + "amount REAL NOT NULL CHECK (amount > 0), "
                + "UNIQUE (user_id, month, year), "
                + "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE)");

        seedCategories(db);
        seedAdmin(db);
    }

    /** Simple strategy for a student project: drop everything and recreate (data is lost). */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS transactions");
        db.execSQL("DROP TABLE IF EXISTS budgets");
        db.execSQL("DROP TABLE IF EXISTS categories");
        db.execSQL("DROP TABLE IF EXISTS users");
        onCreate(db);
    }

    private void seedCategories(SQLiteDatabase db) {
        String[] expense = {"Food", "Transport", "Shopping", "Health", "Education",
                "Entertainment", "Housing", "Other"};
        for (String name : expense) insertCategory(db, name, Constants.TYPE_EXPENSE);
        String[] income = {"Salary", "Gift", "Other Income"};
        for (String name : income) insertCategory(db, name, Constants.TYPE_INCOME);
    }

    private void insertCategory(SQLiteDatabase db, String name, String type) {
        ContentValues values = new ContentValues();
        values.put(COL_NAME, name);
        values.put(COL_TYPE, type);
        db.insert(TABLE_CATEGORIES, null, values);
    }

    /** Default administrator: admin@tracker.com / Admin@123  (change it after the first login). */
    private void seedAdmin(SQLiteDatabase db) {
        ContentValues values = new ContentValues();
        values.put(COL_NAME, "Administrator");
        values.put(COL_EMAIL, "admin@tracker.com");
        values.put(COL_PASSWORD_HASH, PasswordUtils.hashPassword("Admin@123"));
        values.put(COL_ROLE, Constants.ROLE_ADMIN);
        values.put(COL_ACTIVE, 1);
        db.insert(TABLE_USERS, null, values);
    }
}
