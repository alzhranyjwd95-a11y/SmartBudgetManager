package com.example.smartbudgetmanager;

import android.content.Intent;
import android.database.Cursor;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.time.YearMonth;
import java.util.Locale;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class DashboardActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_dashboard);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // القائمة الجانبية
        findViewById(R.id.btnMenu).setOnClickListener(v ->
                NavigationMenu.show(this, v));

        // قائمة الخيارات (App Bar Menu)
        findViewById(R.id.btnMoreMenu).setOnClickListener(v ->
                AppBarMenu.show(this, v));

        // زر يفتح شاشة الإعدادات
        Button btnOpenSettings = findViewById(R.id.btnOpenSettings);
        btnOpenSettings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(DashboardActivity.this, SettingsActivity.class);
                startActivity(intent);
            }
        });

        // زر يفتح شاشة الفئات
        findViewById(R.id.btnOpenCategories).setOnClickListener(v ->
                startActivity(new Intent(this, CategoriesActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        YearMonth month = YearMonth.now();
        try (ExpenseStore store = new ExpenseStore(this)) {
            StringBuilder categories = new StringBuilder();
            long plannedTotal = 0;
            for (BudgetCategory category : store.getAllCategories()) {
                long planned = store.planned(category);
                long spent = store.spent(category, month);
                plannedTotal += planned;
                if (categories.length() > 0) {
                    categories.append("\n");
                }
                if (category.getIcon() != null && !category.getIcon().isEmpty()) {
                    categories.append(category.getIcon()).append(" ");
                }
                categories.append(category.getName()).append(" · ").append(ExpenseStore.sar(spent));
                if (planned > 0) {
                    categories.append(String.format(Locale.getDefault(), " / %s · %.1f%%",
                            ExpenseStore.sar(planned), 100.0 * spent / planned));
                }
            }
            long total = store.total(month);
            int progress = plannedTotal > 0
                    ? (int) Math.min(100, Math.round(100.0 * total / plannedTotal)) : 0;
            ((ProgressBar) findViewById(R.id.progressBudget)).setProgress(progress);
            ((TextView) findViewById(R.id.tvBudgetPercent)).setText(plannedTotal > 0
                    ? "Spent " + ExpenseStore.sar(total) + " · Remaining " + ExpenseStore.sar(plannedTotal - total)
                    : "Spent this month: " + ExpenseStore.sar(total));
            ((TextView) findViewById(R.id.tvCategorySpending)).setText(categories.length() == 0
                    ? "Add a planned amount in Manage Categories to see spending percentages." : categories);
            StringBuilder expenses = new StringBuilder();
            try (Cursor cursor = store.recentExpenses()) {
                while (cursor.moveToNext()) {
                    if (expenses.length() > 0) {
                        expenses.append("\n");
                    }
                    expenses.append(cursor.getString(0)).append(" · ")
                            .append(ExpenseStore.sar(cursor.getLong(1))).append(" · ")
                            .append(cursor.getString(2));
                }
            }
            ((TextView) findViewById(R.id.tvRecentExpenses)).setText(expenses.length() == 0
                    ? "No recorded expenses yet." : expenses);
            StringBuilder alerts = new StringBuilder();
            try (Cursor cursor = store.alerts(month)) {
                while (cursor.moveToNext()) {
                    alerts.append(cursor.getString(0)).append("\n");
                }
            }
            ((TextView) findViewById(R.id.tvAlert)).setText(alerts.length() == 0
                    ? "No spending alerts this month." : alerts.toString().trim());
        }
    }
}
