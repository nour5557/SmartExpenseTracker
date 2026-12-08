package com.example.smartexpensetracker.util;

/** Constants shared by the whole app, so we never mistype a role or a type. */
public final class Constants {
    private Constants() { }

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_USER = "USER";

    public static final String TYPE_INCOME = "INCOME";
    public static final String TYPE_EXPENSE = "EXPENSE";

    public static final String EXTRA_TRANSACTION_ID = "transaction_id";
    public static final String EXTRA_ADMIN_VIEW = "admin_view";
}
