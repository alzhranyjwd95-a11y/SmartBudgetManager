
package com.example.smartbudgetmanager;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

public class BudgetCreationActivity extends AppCompatActivity {

    private EditText etBudgetName, etBudgetAmount;
    private Spinner spBudgetCategory, spBudgetPeriod;
    private Button btnCreateBudget;

    private int editIndex = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_budget_creation);

        etBudgetName = findViewById(R.id.etBudgetName);
        etBudgetAmount = findViewById(R.id.etBudgetAmount);
        spBudgetCategory = findViewById(R.id.spBudgetCategory);
        spBudgetPeriod = findViewById(R.id.spBudgetPeriod);
        btnCreateBudget = findViewById(R.id.btnCreateBudget);

        // Side Menu
        findViewById(R.id.btnMenu).setOnClickListener(v ->
                NavigationMenu.show(this, v));

        // Categories
        String[] categories = {
                "Food", "Transportation", "Shopping",
                "Bills", "Entertainment", "Health"
        };

        ArrayAdapter<String> categoryAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        categories);

        categoryAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        spBudgetCategory.setAdapter(categoryAdapter);

        // Periods
        String[] periods = {"Weekly", "Monthly", "Yearly"};

        ArrayAdapter<String> periodAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        periods);

        periodAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        spBudgetPeriod.setAdapter(periodAdapter);

        // Check Edit Mode
        editIndex = getIntent().getIntExtra("editIndex", -1);

        if (editIndex != -1) {
            loadBudgetForEditing();
            btnCreateBudget.setText("Update Budget");
        }

        btnCreateBudget.setOnClickListener(v -> createBudget());
    }

    private void loadBudgetForEditing() {

        SharedPreferences preferences =
                getSharedPreferences("BudgetData", MODE_PRIVATE);

        try {
            String savedData = preferences.getString("budgets", "[]");
            JSONArray budgets = new JSONArray(savedData);

            if (editIndex >= 0 && editIndex < budgets.length()) {

                JSONObject budget = budgets.getJSONObject(editIndex);

                etBudgetName.setText(budget.optString("name"));

                etBudgetAmount.setText(
                        String.valueOf(budget.optDouble("amount"))
                );

                setSpinnerSelection(
                        spBudgetCategory,
                        budget.optString("category")
                );

                setSpinnerSelection(
                        spBudgetPeriod,
                        budget.optString("period")
                );

            } else {
                Toast.makeText(this,
                        "Budget not found",
                        Toast.LENGTH_SHORT).show();
                finish();
            }

        } catch (Exception e) {
            Toast.makeText(this,
                    "Error loading budget",
                    Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void setSpinnerSelection(Spinner spinner, String value) {

        for (int i = 0; i < spinner.getCount(); i++) {

            if (spinner.getItemAtPosition(i).toString().equals(value)) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    private void createBudget() {

        String budgetName = etBudgetName.getText().toString().trim();
        String amountText = etBudgetAmount.getText().toString().trim();

        if (budgetName.isEmpty()) {
            etBudgetName.setError("Please enter budget name");
            etBudgetName.requestFocus();
            return;
        }

        if (amountText.isEmpty()) {
            etBudgetAmount.setError("Please enter budget amount");
            etBudgetAmount.requestFocus();
            return;
        }

        double amount;

        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            etBudgetAmount.setError("Invalid amount");
            etBudgetAmount.requestFocus();
            return;
        }

        if (!Double.isFinite(amount) || amount <= 0) {
            etBudgetAmount.setError(
                    "Amount must be greater than zero");
            etBudgetAmount.requestFocus();
            return;
        }

        String category = spBudgetCategory.getSelectedItem().toString();
        String period = spBudgetPeriod.getSelectedItem().toString();

        try {
            SharedPreferences preferences =
                    getSharedPreferences("BudgetData", MODE_PRIVATE);

            String oldData = preferences.getString("budgets", "[]");
            JSONArray budgets = new JSONArray(oldData);

            JSONObject budget = new JSONObject();

            budget.put("name", budgetName);
            budget.put("amount", amount);
            budget.put("category", category);
            budget.put("period", period);

            if (editIndex == -1) {
                budgets.put(budget);
            } else {
                if (editIndex >= 0 && editIndex < budgets.length()) {
                    budgets.put(editIndex, budget);
                } else {
                    Toast.makeText(this,
                            "Budget not found",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
            }

            boolean saved = preferences.edit()
                    .putString("budgets", budgets.toString())
                    .commit();

            if (saved) {

                if (editIndex == -1) {
                    Toast.makeText(this,
                            "Budget Saved Successfully!",
                            Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this,
                            "Budget Updated Successfully!",
                            Toast.LENGTH_LONG).show();
                }

                finish();

            } else {
                Toast.makeText(this,
                        "Error saving budget",
                        Toast.LENGTH_SHORT).show();
            }

        } catch (Exception e) {
            Toast.makeText(this,
                    "Error: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }
}
