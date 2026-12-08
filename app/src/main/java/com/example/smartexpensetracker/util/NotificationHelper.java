package com.example.smartexpensetracker.util;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.smartexpensetracker.R;
import com.example.smartexpensetracker.controller.UserDashboardActivity;
import com.example.smartexpensetracker.dao.BudgetDAO;
import com.example.smartexpensetracker.dao.TransactionDAO;
import com.example.smartexpensetracker.model.Budget;

/**
 * Creates the notification channel (required from Android 8) and shows:
 *  - a warning at 80 percent of the monthly budget,
 *  - an alert when the budget is reached/exceeded,
 *  - an optional monthly summary.
 * From Android 13 the user must also grant the POST_NOTIFICATIONS permission.
 */
public final class NotificationHelper {
    /*
     * IMPORTANCE_HIGH = the alert pops up as a banner at the top of the screen (a "heads-up"
     * notification). With IMPORTANCE_DEFAULT it only appeared as a small icon in the status bar.
     * Android never lets an app raise the importance of a channel that already exists,
     * so the channel has a new id and the old "budget_alerts" channel is deleted.
     */
    public static final String CHANNEL_ID = "budget_alerts_high";
    private static final String OLD_CHANNEL_ID = "budget_alerts";
    private static final int ID_WARNING = 1001;
    private static final int ID_EXCEEDED = 1002;
    private static final int ID_SUMMARY = 1003;

    private NotificationHelper() { }

    public static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager == null) return;
            manager.deleteNotificationChannel(OLD_CHANNEL_ID);   // does nothing if it is already gone
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                    context.getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription(context.getString(R.string.notif_channel_desc));
            manager.createNotificationChannel(channel);
        }
    }

    @SuppressLint("MissingPermission")
    private static void show(Context context, int id, String title, String text) {
        createChannel(context);   // harmless if the channel already exists
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;               // the user refused notifications
        }
        Intent intent = new Intent(context, UserDashboardActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_wallet)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setDefaults(NotificationCompat.DEFAULT_SOUND)            // play the notification sound
                .setPriority(NotificationCompat.PRIORITY_HIGH);          // banner on Android 7 and older
        NotificationManagerCompat.from(context).notify(id, builder.build());
    }

    /** Call this after an expense is added: compares this month's spending with the budget. */
    public static void checkBudget(Context context, long userId) {
        Budget budget = new BudgetDAO(context).getBudget(userId,
                AppUtils.currentYear(), AppUtils.currentMonth());
        if (budget == null) return;
        double spent = new TransactionDAO(context).getTotal(userId, Constants.TYPE_EXPENSE,
                AppUtils.currentYearMonth());
        int percent = AppUtils.percentUsed(spent, budget.getAmount());

        if (percent >= 100) {
            show(context, ID_EXCEEDED, context.getString(R.string.notif_exceeded_title),
                    context.getString(R.string.notif_exceeded_text,
                            AppUtils.formatMoney(context, spent),
                            AppUtils.formatMoney(context, budget.getAmount())));
        } else if (percent >= 80) {
            show(context, ID_WARNING, context.getString(R.string.notif_warning_title),
                    context.getString(R.string.notif_warning_text, percent,
                            AppUtils.formatMoney(context, spent),
                            AppUtils.formatMoney(context, budget.getAmount())));
        }
    }

    /** Optional monthly financial summary (sent from the Statistics screen). */
    public static void showMonthlySummary(Context context, long userId) {
        TransactionDAO dao = new TransactionDAO(context);
        String ym = AppUtils.currentYearMonth();
        double income = dao.getTotal(userId, Constants.TYPE_INCOME, ym);
        double expense = dao.getTotal(userId, Constants.TYPE_EXPENSE, ym);
        show(context, ID_SUMMARY, context.getString(R.string.notif_summary_title),
                context.getString(R.string.notif_summary_text,
                        AppUtils.formatMoney(context, income),
                        AppUtils.formatMoney(context, expense),
                        AppUtils.formatMoney(context, income - expense)));
    }
}
