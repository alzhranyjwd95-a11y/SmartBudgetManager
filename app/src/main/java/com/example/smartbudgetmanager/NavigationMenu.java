package com.example.smartbudgetmanager;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ScrollView;

public class NavigationMenu {

    public static void show(Activity activity, View anchor) {

        LinearLayout menu = new LinearLayout(activity);
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setPadding(dp(activity, 16), dp(activity, 20),
                dp(activity, 16), dp(activity, 16));
        menu.setBackgroundColor(activity.getColor(R.color.background));

        TextView header = new TextView(activity);
        header.setText("Smart Budget");
        header.setTextSize(22);
        header.setTypeface(null, Typeface.BOLD);
        header.setTextColor(Color.WHITE);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(activity, 16), 0, dp(activity, 16), 0);
        header.setBackgroundColor(Color.parseColor("#7654A8"));

        menu.addView(header, new LinearLayout.LayoutParams(
                -1, dp(activity, 85)));

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.addView(menu);
        PopupWindow popup = new PopupWindow(
                scroll, dp(activity, 280),
                -1, true);

        popup.setBackgroundDrawable(new GradientDrawable());
        popup.setOutsideTouchable(true);
        popup.setElevation(dp(activity, 12));

        addItem(activity, menu, popup, "🏠   Main Screen",
                MainActivity.class);

        addItem(activity, menu, popup, "💜   Budget Creation",
                BudgetCreationActivity.class);

        addItem(activity, menu, popup, "📁   My Budgets",
                MyBudgetsActivity.class);

        addItem(activity, menu, popup,
                "💰   Salary Distribution",
                SalaryDistributionActivity.class);

        addItem(activity, menu, popup, "🧾   Expense Recording",
                ExpenseRecordingActivity.class);

        addItem(activity, menu, popup, "📋   Expense History",
                ExpenseHistoryActivity.class);

        // صفحاتي: Dashboard و Settings
        addItem(activity, menu, popup, "📊   Dashboard",
                DashboardActivity.class);

        addItem(activity, menu, popup, "⚙️   Settings",
                SettingsActivity.class);

        addItem(activity, menu, popup, "🗂️   Categories",
                CategoriesActivity.class);

        popup.showAtLocation(
                activity.getWindow().getDecorView(),
                Gravity.START | Gravity.TOP,
                0, 0);
    }

    private static void addItem(
            Activity activity,
            LinearLayout menu,
            PopupWindow popup,
            String title,
            Class<? extends Activity> destination) {

        TextView item = createItem(activity, title);

        item.setOnClickListener(v -> {
            popup.dismiss();

            open(activity, destination);
        });

        menu.addView(item);
    }

    // Haneen's navigation helper: reuse an existing destination instead of stacking copies.
    static void open(Activity activity, Class<? extends Activity> destination) {
        if (!destination.isInstance(activity)) {
            Intent intent = new Intent(activity, destination);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            activity.startActivity(intent);
        }
    }

    private static void addComingSoon(
            Activity activity,
            LinearLayout menu,
            PopupWindow popup,
            String title) {

        TextView item = createItem(activity, title);

        item.setOnClickListener(v -> {
            popup.dismiss();
            Toast.makeText(activity,
                    "This screen is coming soon",
                    Toast.LENGTH_SHORT).show();
        });

        menu.addView(item);
    }

    private static TextView createItem(
            Activity activity, String title) {

        TextView item = new TextView(activity);
        item.setText(title);
        item.setTextSize(16);
        item.setTextColor(activity.getColor(R.color.text_primary));
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setPadding(dp(activity, 12), 0,
                dp(activity, 12), 0);
        item.setBackgroundResource(
                android.R.drawable.list_selector_background);

        item.setLayoutParams(new LinearLayout.LayoutParams(
                -1, dp(activity, 58)));

        return item;
    }

    private static int dp(Activity activity, int value) {
        return (int) (value *
                activity.getResources().getDisplayMetrics().density
                + 0.5f);
    }
}