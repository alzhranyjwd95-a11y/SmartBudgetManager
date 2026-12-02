
package com.example.smartbudgetmanager;

import android.os.Bundle;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Handle system bars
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

        setupClickListeners();
    }

    private void setupClickListeners() {

        // Notifications
        findViewById(R.id.btnNotifications).setOnClickListener(v ->
                showMessage("No new notifications"));

        // Create Budget
        findViewById(R.id.btnCreateBudget).setOnClickListener(v ->
                showMessage("Create Budget"));

        // Distribute Salary
        findViewById(R.id.btnDistributeSalary).setOnClickListener(v ->
                showMessage("Distribute Salary"));

        // Add Expense
        findViewById(R.id.btnAddExpense).setOnClickListener(v ->
                showMessage("Add Expense"));

        // Dashboard
        findViewById(R.id.btnDashboard).setOnClickListener(v ->
                showMessage("Dashboard"));

        // Explore Financial Tips
        findViewById(R.id.btnExploreTips).setOnClickListener(v ->
                showMessage("Financial Tips"));

        // Bottom Navigation - Home
        findViewById(R.id.navHome).setOnClickListener(v -> {
            ScrollView scrollView = findViewById(R.id.homeScrollView);
            scrollView.smoothScrollTo(0, 0);
        });

        // Bottom Navigation - Dashboard
        findViewById(R.id.navDashboard).setOnClickListener(v ->
                showMessage("Dashboard"));

        // Bottom Navigation - Tips
        findViewById(R.id.navTips).setOnClickListener(v ->
                showMessage("Financial Tips"));

        // Bottom Navigation - Settings
        findViewById(R.id.navSettings).setOnClickListener(v ->
                showMessage("Settings"));
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
