
package com.example.smartbudgetmanager;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

public class MyBudgetsActivity extends AppCompatActivity {

    private LinearLayout budgetsContainer;
    private TextView tvEmptyBudgets;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_budgets);

        budgetsContainer = findViewById(R.id.budgetsContainer);
        tvEmptyBudgets = findViewById(R.id.tvEmptyBudgets);

        // Side Menu
        findViewById(R.id.btnMenu).setOnClickListener(v ->
                NavigationMenu.show(this, v));

        Button btnAddBudget = findViewById(R.id.btnAddBudget);

        btnAddBudget.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MyBudgetsActivity.this,
                    BudgetCreationActivity.class);
            startActivity(intent);
        });

        loadBudgets();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBudgets();
    }

    private void loadBudgets() {

        budgetsContainer.removeAllViews();

        SharedPreferences preferences =
                getSharedPreferences("BudgetData", MODE_PRIVATE);

        String savedData = preferences.getString("budgets", "[]");

        try {
            JSONArray budgets = new JSONArray(savedData);

            if (budgets.length() == 0) {
                tvEmptyBudgets.setVisibility(View.VISIBLE);
                tvEmptyBudgets.setText(
                        "No budgets yet. Create your first budget!");
                return;
            }

            tvEmptyBudgets.setVisibility(View.GONE);

            for (int i = 0; i < budgets.length(); i++) {

                JSONObject budget = budgets.getJSONObject(i);

                String name = budget.optString("name", "Unnamed Budget");
                double amount = budget.optDouble("amount", 0);
                String category = budget.optString("category", "Other");
                String period = budget.optString("period", "Monthly");

                int month = budget.optInt("month", 0);
                int year = budget.optInt("year", 0);
                String periodLabel = period;
                if (month >= 1 && month <= 12 && year >= 1900 && year <= 2200) {
                    periodLabel += "  •  " + MonthlyBudget.monthLabel(month, year);
                }
                addBudgetCard(name, amount, category, periodLabel, i);
            }

        } catch (Exception e) {
            tvEmptyBudgets.setVisibility(View.VISIBLE);
            tvEmptyBudgets.setText("Unable to load budgets.");
        }
    }

    private void addBudgetCard(
            String name,
            double amount,
            String category,
            String period,
            int position) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(16));

        GradientDrawable cardBackground = new GradientDrawable();
        cardBackground.setColor(Color.WHITE);
        cardBackground.setCornerRadius(dp(20));
        cardBackground.setStroke(
                dp(1), Color.parseColor("#EAEAEA"));

        card.setBackground(cardBackground);
        card.setElevation(dp(2));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);

        cardParams.setMargins(0, 0, 0, dp(14));
        card.setLayoutParams(cardParams);

        // Budget Name
        TextView tvName = new TextView(this);
        tvName.setText(name);
        tvName.setTextSize(18);
        tvName.setTypeface(null, Typeface.BOLD);
        tvName.setTextColor(Color.parseColor("#302B36"));
        card.addView(tvName);

        // Budget Amount
        TextView tvAmount = new TextView(this);
        tvAmount.setText(String.format(
                java.util.Locale.US,
                "%,.2f SAR",
                amount));
        tvAmount.setTextSize(22);
        tvAmount.setTypeface(null, Typeface.BOLD);
        tvAmount.setTextColor(Color.parseColor("#7654A8"));

        LinearLayout.LayoutParams amountParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);

        amountParams.topMargin = dp(12);
        tvAmount.setLayoutParams(amountParams);
        card.addView(tvAmount);

        // Category and Period
        TextView tvDetails = new TextView(this);
        tvDetails.setText(category + "  •  " + period);
        tvDetails.setTextSize(14);
        tvDetails.setTextColor(Color.parseColor("#706B76"));

        LinearLayout.LayoutParams detailsParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);

        detailsParams.topMargin = dp(8);
        tvDetails.setLayoutParams(detailsParams);
        card.addView(tvDetails);

        // Edit Button
        TextView btnEdit = new TextView(this);
        btnEdit.setText("Edit");
        btnEdit.setTextSize(14);
        btnEdit.setTypeface(null, Typeface.BOLD);
        btnEdit.setTextColor(Color.parseColor("#7654A8"));
        btnEdit.setPadding(dp(4), dp(12), dp(4), dp(4));
        btnEdit.setClickable(true);
        btnEdit.setFocusable(true);

        btnEdit.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MyBudgetsActivity.this,
                    BudgetCreationActivity.class);

            intent.putExtra("editIndex", position);
            startActivity(intent);
        });

        card.addView(btnEdit);

        // Delete Button
        TextView btnDelete = new TextView(this);
        btnDelete.setText("Delete");
        btnDelete.setTextSize(14);
        btnDelete.setTypeface(null, Typeface.BOLD);
        btnDelete.setTextColor(Color.parseColor("#B3261E"));
        btnDelete.setPadding(dp(4), dp(12), dp(4), dp(4));
        btnDelete.setClickable(true);
        btnDelete.setFocusable(true);

        btnDelete.setOnClickListener(v ->
                confirmDelete(position, name));

        card.addView(btnDelete);

        budgetsContainer.addView(card);
    }

    private void confirmDelete(int position, String name) {

        new AlertDialog.Builder(this)
                .setTitle("Delete Budget")
                .setMessage(
                        "Are you sure you want to delete \"" +
                                name + "\"?")
                .setNegativeButton("Cancel",
                        (dialog, which) -> dialog.dismiss())
                .setPositiveButton("Delete",
                        (dialog, which) -> deleteBudget(position))
                .show();
    }

    private void deleteBudget(int position) {

        SharedPreferences preferences =
                getSharedPreferences("BudgetData", MODE_PRIVATE);

        try {
            String savedData = preferences.getString("budgets", "[]");
            JSONArray budgets = new JSONArray(savedData);

            if (position >= 0 && position < budgets.length()) {

                budgets.remove(position);

                boolean saved = preferences.edit()
                        .putString("budgets", budgets.toString())
                        .commit();

                if (saved) {
                    loadBudgets();
                } else {
                    tvEmptyBudgets.setText(
                            "Unable to delete budget.");
                    tvEmptyBudgets.setVisibility(View.VISIBLE);
                }
            }

        } catch (Exception e) {
            tvEmptyBudgets.setText("Error deleting budget.");
            tvEmptyBudgets.setVisibility(View.VISIBLE);
        }
    }

    private int dp(int value) {
        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
    }
}
