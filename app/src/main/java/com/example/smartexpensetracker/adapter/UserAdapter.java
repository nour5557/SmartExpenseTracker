package com.example.smartexpensetracker.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.util.List;

import com.example.smartexpensetracker.R;
import com.example.smartexpensetracker.dao.BudgetDAO;
import com.example.smartexpensetracker.dao.TransactionDAO;
import com.example.smartexpensetracker.model.Budget;
import com.example.smartexpensetracker.model.User;
import com.example.smartexpensetracker.util.AppUtils;
import com.example.smartexpensetracker.util.Constants;

/** Rows of the admin "Manage users" list: name, status, role and this month's spending vs budget. */
public class UserAdapter extends ArrayAdapter<User> {
    private final TransactionDAO transactionDAO;
    private final BudgetDAO budgetDAO;

    public UserAdapter(Context context, List<User> users) {
        super(context, 0, users);
        transactionDAO = new TransactionDAO(context);
        budgetDAO = new BudgetDAO(context);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View row = convertView;
        if (row == null) {
            row = LayoutInflater.from(getContext()).inflate(R.layout.item_user, parent, false);
        }
        User user = getItem(position);
        TextView tvName = row.findViewById(R.id.tv_user_name);
        TextView tvStatus = row.findViewById(R.id.tv_user_status);
        TextView tvEmailRole = row.findViewById(R.id.tv_user_email_role);
        TextView tvInfo = row.findViewById(R.id.tv_user_info);

        tvName.setText(user.getName());
        tvEmailRole.setText(getContext().getString(R.string.user_row_info, user.getEmail(), user.getRole()));
        tvStatus.setText(user.isActive() ? R.string.user_status_active : R.string.user_status_inactive);
        tvStatus.setTextColor(ContextCompat.getColor(getContext(),
                user.isActive() ? R.color.green : R.color.red));

        if (Constants.ROLE_USER.equals(user.getRole())) {
            double spent = transactionDAO.getTotal(user.getId(), Constants.TYPE_EXPENSE,
                    AppUtils.currentYearMonth());
            Budget budget = budgetDAO.getBudget(user.getId(), AppUtils.currentYear(), AppUtils.currentMonth());
            String budgetText = budget == null ? getContext().getString(R.string.no_budget_short)
                    : AppUtils.formatMoney(getContext(), budget.getAmount());
            tvInfo.setText(getContext().getString(R.string.user_month_info,
                    AppUtils.formatMoney(getContext(), spent), budgetText));
            tvInfo.setVisibility(View.VISIBLE);
        } else {
            tvInfo.setVisibility(View.GONE);
        }
        return row;
    }
}
