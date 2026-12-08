package com.example.smartexpensetracker.util;

import android.content.Context;

import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import com.example.smartexpensetracker.R;

/** Small helper methods: dates, money format, colors, dp conversion. */
public final class AppUtils {
    private AppUtils() { }

    /** Dates are stored as text "yyyy-MM-dd" so they sort correctly. month is 1..12. */
    public static String formatDate(int year, int month, int day) {
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day);
    }

    public static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().getTime());
    }

    public static String yearMonth(int year, int month) {
        return String.format(Locale.US, "%04d-%02d", year, month);
    }

    public static int currentYear() { return Calendar.getInstance().get(Calendar.YEAR); }

    public static int currentMonth() { return Calendar.getInstance().get(Calendar.MONTH) + 1; }

    public static String currentYearMonth() { return yearMonth(currentYear(), currentMonth()); }

    public static String monthLabel(int year, int month) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month - 1, 1);
        return new SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(c.getTime());
    }

    public static String formatMoney(Context context, double value) {
        return String.format(Locale.US, "%.2f %s", value, context.getString(R.string.currency));
    }

    public static int dp(Context context, int dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }

    /** green below 80 percent, orange from 80 to 99, red from 100. */
    public static int budgetColor(Context context, int percent) {
        if (percent >= 100) return ContextCompat.getColor(context, R.color.red);
        if (percent >= 80) return ContextCompat.getColor(context, R.color.orange);
        return ContextCompat.getColor(context, R.color.green);
    }

    /** Percentage of the budget already used (rounded down, so 100 means "reached or exceeded"). */
    public static int percentUsed(double spent, double budget) {
        if (budget <= 0) return 0;
        return (int) Math.floor(spent / budget * 100);
    }
}
