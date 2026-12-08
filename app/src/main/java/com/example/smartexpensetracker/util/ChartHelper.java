package com.example.smartexpensetracker.util;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.smartexpensetracker.R;

/**
 * Builds simple horizontal bar charts with views created IN JAVA (no XML).
 * This is the "views created programmatically" requirement.
 */
public final class ChartHelper {
    private ChartHelper() { }

    /** Adds one bar: a label line, then a gray track with a colored bar whose width is value/max. */
    public static void addBarRow(Context context, LinearLayout container, String label,
                                 double value, double max, int color) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, AppUtils.dp(context, 6), 0, AppUtils.dp(context, 6));

        TextView text = new TextView(context);
        text.setText(label + "  -  " + AppUtils.formatMoney(context, value));
        text.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
        text.setTextSize(14);
        row.addView(text);

        LinearLayout track = new LinearLayout(context);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setWeightSum(1f);
        track.setBackgroundResource(R.drawable.bg_bar_track);
        LinearLayout.LayoutParams trackParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, AppUtils.dp(context, 10));
        trackParams.topMargin = AppUtils.dp(context, 4);
        row.addView(track, trackParams);

        float fraction = max > 0 ? (float) (value / max) : 0f;
        if (value > 0 && fraction < 0.03f) fraction = 0.03f;      // keep a tiny bar visible
        View bar = new View(context);
        bar.setBackgroundResource(R.drawable.bg_bar_fill);          // rounded ends
        bar.setBackgroundTintList(ColorStateList.valueOf(color));
        track.addView(bar, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, fraction));

        container.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    /** Adds a simple gray message line (used for empty states). */
    public static void addMessage(Context context, LinearLayout container, String message) {
        TextView text = new TextView(context);
        text.setText(message);
        text.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
        text.setPadding(0, AppUtils.dp(context, 8), 0, AppUtils.dp(context, 8));
        text.setTypeface(null, Typeface.ITALIC);
        container.addView(text);
    }
}
