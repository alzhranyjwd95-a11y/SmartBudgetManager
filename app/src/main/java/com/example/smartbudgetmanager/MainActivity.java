
package com.example.smartbudgetmanager;

import android.os.Bundle;
import android.content.Intent;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    private ScrollView homeScrollView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars());

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom);

                    return insets;
                });

        homeScrollView = findViewById(R.id.homeScrollView);

        setupClickListeners();
    }

    private void setupClickListeners() {

        // Side Menu
        findViewById(R.id.btnMenu).setOnClickListener(v ->
                NavigationMenu.show(this, v));

        // Notifications
        findViewById(R.id.btnNotifications).setOnClickListener(v ->
                showMessage("No new notifications"));

        // Create Budget
        findViewById(R.id.btnCreateBudget).setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    BudgetCreationActivity.class);
            startActivity(intent);
        });

        // My Budgets
        findViewById(R.id.btnMyBudgets).setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    MyBudgetsActivity.class);
            startActivity(intent);
        });

        // Distribute Salary
        findViewById(R.id.btnDistributeSalary).setOnClickListener(v ->
                showMessage("Salary Distribution screen is coming soon"));

        // Add Expense
        findViewById(R.id.btnAddExpense).setOnClickListener(v ->
                startActivity(new Intent(this, ExpenseRecordingActivity.class)));

        // Dashboard
        findViewById(R.id.btnDashboard).setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    DashboardActivity.class);
            startActivity(intent);
        });

        // Financial Tips
        findViewById(R.id.btnExploreTips).setOnClickListener(v ->
                showMessage("Financial Tips"));

        // Bottom Navigation - Home
        findViewById(R.id.navHome).setOnClickListener(v ->
                homeScrollView.smoothScrollTo(0, 0));

        // Bottom Navigation - Dashboard
        findViewById(R.id.navDashboard).setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    DashboardActivity.class);
            startActivity(intent);
        });

        // Bottom Navigation - Tips
        findViewById(R.id.navTips).setOnClickListener(v ->
                showMessage("Financial Tips"));

        // Bottom Navigation - Settings
        findViewById(R.id.navSettings).setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    SettingsActivity.class);
            startActivity(intent);
        });
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
