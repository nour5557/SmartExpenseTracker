package com.example.smartexpensetracker.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.content.res.ColorStateList;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import java.util.List;

import com.example.smartexpensetracker.R;
import com.example.smartexpensetracker.model.Transaction;
import com.example.smartexpensetracker.util.AppUtils;
import com.example.smartexpensetracker.util.Constants;

/** Connects a List<Transaction> (data) to the ListView rows (item_transaction.xml). */
public class TransactionAdapter extends ArrayAdapter<Transaction> {
    private final boolean showUser;

    public TransactionAdapter(Context context, List<Transaction> items, boolean showUser) {
        super(context, 0, items);
        this.showUser = showUser;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View row = convertView;
        if (row == null) {
            row = LayoutInflater.from(getContext()).inflate(R.layout.item_transaction, parent, false);
        }
        Transaction t = getItem(position);
        TextView tvTitle = row.findViewById(R.id.tv_item_title);
        TextView tvSubtitle = row.findViewById(R.id.tv_item_subtitle);
        TextView tvAmount = row.findViewById(R.id.tv_item_amount);

        tvTitle.setText(t.getTitle());
        String subtitle = t.getCategoryName() + " - " + t.getDate();
        if (showUser) subtitle += " - " + t.getUserName();
        tvSubtitle.setText(subtitle);

        boolean income = Constants.TYPE_INCOME.equals(t.getType());
        tvAmount.setText((income ? "+ " : "- ") + AppUtils.formatMoney(getContext(), t.getAmount()));
        int color = ContextCompat.getColor(getContext(), income ? R.color.green : R.color.red);
        tvAmount.setTextColor(color);

        ImageView icon = row.findViewById(R.id.iv_item_icon);
        icon.setImageResource(income ? R.drawable.ic_trending_up : R.drawable.ic_trending_down);
        icon.setBackgroundResource(income ? R.drawable.bg_icon_income : R.drawable.bg_icon_expense);
        ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(color));
        return row;
    }
}
