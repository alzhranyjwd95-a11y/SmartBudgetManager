package com.example.smartbudgetmanager;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import java.util.List;
import java.time.YearMonth;
import android.widget.ProgressBar;
import java.util.Locale;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;

public class DashboardActivity extends AppCompatActivity {
    private DatabaseHelper databaseHelper;
    private TextView tvRecent1, tvRecent2, tvRecent3;

    // مكان الفئات في الداشبورد
    private LinearLayout dashboardCategoriesContainer;
    private TextView tvNoDashboardCategories;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState); EdgeToEdge.enable(this);
        setContentView(R.layout.activity_dashboard);
        databaseHelper = new DatabaseHelper(this);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v,insets)->{
            Insets bars=insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom); return insets;
        });
        findViewById(R.id.btnMenu).setOnClickListener(v->NavigationMenu.show(this,v));
        findViewById(R.id.btnMoreMenu).setOnClickListener(v->AppBarMenu.show(this,v));
        Button settings=findViewById(R.id.btnOpenSettings);
        settings.setOnClickListener(v->NavigationMenu.open(this,SettingsActivity.class));
        findViewById(R.id.btnOpenCategories).setOnClickListener(v->NavigationMenu.open(this,CategoriesActivity.class));
        tvRecent1=findViewById(R.id.tvRecentExpense1);
        tvRecent2=findViewById(R.id.tvRecentExpense2);
        tvRecent3=findViewById(R.id.tvRecentExpense3);
        findViewById(R.id.btnViewAllExpenses).setOnClickListener(v->NavigationMenu.open(this,ExpenseHistoryActivity.class));

        // كرت الفئات
        dashboardCategoriesContainer = findViewById(R.id.dashboardCategoriesContainer);
        tvNoDashboardCategories = findViewById(R.id.tvNoDashboardCategories);
    }
    @Override protected void onResume(){super.onResume();loadRecentExpenses();loadCategories();}
    private void loadRecentExpenses(){
        List<ExpenseRecord> records=databaseHelper.getRecentExpenses(3);
        TextView[] rows={tvRecent1,tvRecent2,tvRecent3};
        for(int i=0;i<rows.length;i++){
            if(i<records.size()){ExpenseRecord e=records.get(i); rows[i].setVisibility(View.VISIBLE);
                rows[i].setText(String.format(Locale.US,"%s - %.2f SAR (%s)",e.getCategory(),e.getAmount(),e.getDate()));
            } else rows[i].setVisibility(View.GONE);
        }
        if(records.isEmpty()){tvRecent1.setVisibility(View.VISIBLE);tvRecent1.setText("No expenses recorded yet.");}
    }

    // عرض الفئات بأيقوناتها وألوانها
    private void loadCategories() {
        dashboardCategoriesContainer.removeAllViews();

        List<BudgetCategory> categories = databaseHelper.getAllCategories();
        YearMonth month = YearMonth.now();
        String startDate = month.atDay(1).toString();
        String endDate = month.atEndOfMonth().toString();
        double totalPlanned = 0;
        BudgetCategory highestCategory = null;
        double highestRatio = 0;

        if (categories.isEmpty()) {
            tvNoDashboardCategories.setVisibility(View.VISIBLE);
        } else {
            tvNoDashboardCategories.setVisibility(View.GONE);
        }

        for (BudgetCategory category : categories) {
            int color = categoryColor(category);

            // صف فيه: أيقونة ملونة + اسم الفئة + المبلغ المخطط
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(6), 0, dp(6));

            // الأيقونة داخل دائرة بلون الفئة
            TextView iconView = new TextView(this);
            iconView.setText(categoryIcon(category));
            iconView.setTextSize(18);
            iconView.setGravity(Gravity.CENTER);
            GradientDrawable iconBg = new GradientDrawable();
            iconBg.setShape(GradientDrawable.OVAL);
            iconBg.setColor(color);
            iconView.setBackground(iconBg);
            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(38), dp(38));
            iconParams.setMarginEnd(dp(12));
            row.addView(iconView, iconParams);

            // اسم الفئة
            TextView name = new TextView(this);
            name.setText(category.getName());
            name.setTextColor(getColor(R.color.text_primary));
            name.setTextSize(15);
            row.addView(name, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            double planned = category.getPlannedAmount();
            double spent = databaseHelper.getTotalExpenses(category.getName(), startDate, endDate);
            totalPlanned += planned;
            double ratio = planned > 0 ? spent / planned : 0;
            if (ratio > highestRatio) {
                highestRatio = ratio;
                highestCategory = category;
            }

            TextView amount = new TextView(this);
            amount.setText(planned > 0
                    ? String.format(Locale.US, "%.2f / %.2f SAR%n%.1f%% used", spent, planned, ratio * 100)
                    : String.format(Locale.US, "%.2f SAR%nNo planned amount", spent));
            amount.setGravity(Gravity.END);
            amount.setTextColor(getColor(R.color.text_primary));
            amount.setTextSize(13);
            row.addView(amount);

            dashboardCategoriesContainer.addView(row);
        }

        double spent = databaseHelper.getTotalExpenses(null, startDate, endDate);
        ProgressBar progress = findViewById(R.id.progressBudget);
        progress.setProgress(totalPlanned > 0
                ? (int) Math.round(Math.min(100, 100 * spent / totalPlanned)) : 0);
        TextView summary = findViewById(R.id.tvBudgetPercent);
        summary.setText(totalPlanned > 0
                ? String.format(Locale.US, "Spent %.2f SAR · Remaining %.2f SAR", spent, totalPlanned - spent)
                : String.format(Locale.US, "Spent this month: %.2f SAR", spent));

        List<String> alerts = databaseHelper.getAlerts(startDate, endDate);
        TextView alert = findViewById(R.id.tvAlert);
        alert.setText(alerts.isEmpty() ? "No spending alerts this month." : String.join("\n", alerts));
        TextView tip = findViewById(R.id.tvBudgetTip);
        if (highestRatio >= 0.8 && highestCategory != null) {
            tip.setText("Review upcoming spending in " + highestCategory.getName()
                    + " before adding another expense.");
        } else if (totalPlanned == 0) {
            tip.setText("Set a planned amount in Manage Categories to track your spending.");
        } else {
            tip.setText("Record expenses as you go to keep your monthly budget up to date.");
        }
    }

    // أيقونة الفئة (لو ما لها أيقونة نحط 🗂️)
    private String categoryIcon(BudgetCategory category) {
        String icon = category.getIcon();
        if (icon == null || icon.isEmpty()) {
            return "🗂️";
        }
        return icon;
    }

    // لون الفئة (لو ما لها لون نحط لون التطبيق)
    private int categoryColor(BudgetCategory category) {
        try {
            return Color.parseColor(category.getColor());
        } catch (Exception e) {
            return getColor(R.color.primary);
        }
    }

    // نحول dp لـ pixels
    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}