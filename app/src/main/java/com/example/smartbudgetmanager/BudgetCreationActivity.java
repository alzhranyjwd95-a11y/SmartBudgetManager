
package com.example.smartbudgetmanager;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONArray;
import org.json.JSONObject;


public class BudgetCreationActivity extends AppCompatActivity {

    private EditText etBudgetName, etBudgetAmount, etMonthlyIncome;
    private Spinner spBudgetCategory, spBudgetPeriod, spBudgetMonth, spBudgetYear;
    private Button btnCreateBudget;

    private int editIndex = -1;
    private DatabaseHelper databaseHelper;
    private int userId;
    private int loadedMonth, loadedYear;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_budget_creation);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.budgetCreationScreen), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        etBudgetName = findViewById(R.id.etBudgetName);
        etBudgetAmount = findViewById(R.id.etBudgetAmount);
        spBudgetCategory = findViewById(R.id.spBudgetCategory);
        spBudgetPeriod = findViewById(R.id.spBudgetPeriod);
        btnCreateBudget = findViewById(R.id.btnCreateBudget);

        etMonthlyIncome = findViewById(R.id.etMonthlyIncome);
        spBudgetMonth = findViewById(R.id.spBudgetMonth);
        spBudgetYear = findViewById(R.id.spBudgetYear);
        databaseHelper = new DatabaseHelper(this);
        userId = MonthlyBudget.userId(databaseHelper);
        setupMonthAndYear(MonthlyBudget.selectedMonth(this), MonthlyBudget.selectedYear(this));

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
        spBudgetPeriod.setSelection(1);

        // Check Edit Mode
        editIndex = getIntent().getIntExtra("editIndex", -1);

        if (editIndex != -1) {
            if (savedInstanceState == null) loadBudgetForEditing();
            btnCreateBudget.setText("Update Budget");
        }

        if (savedInstanceState != null) {
            setupMonthAndYear(savedInstanceState.getInt("budgetMonth", selectedMonth()),
                    savedInstanceState.getInt("budgetYear", selectedYear()));
            etMonthlyIncome.setText(savedInstanceState.getString("budgetIncome", ""));
        } else {
            // The same saved income is shared with Salary Distribution.
            long income = MonthlyBudget.incomeCents(this, databaseHelper, userId,
                    selectedMonth(), selectedYear());
            etMonthlyIncome.setText(income > 0 ? SalaryMath.editableAmount(income) : "");
        }
        loadedMonth = selectedMonth();
        loadedYear = selectedYear();
        AdapterView.OnItemSelectedListener periodListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadIncomeForSelectedMonth();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };
        spBudgetMonth.setOnItemSelectedListener(periodListener);
        spBudgetYear.setOnItemSelectedListener(periodListener);
        btnCreateBudget.setOnClickListener(v -> createBudget());
    }

    private void setupMonthAndYear(int month, int year) {
        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, MonthlyBudget.months());
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spBudgetMonth.setAdapter(monthAdapter);
        spBudgetMonth.setSelection(month - 1);

        ArrayAdapter<String> yearAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, MonthlyBudget.years(year));
        yearAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spBudgetYear.setAdapter(yearAdapter);
        setSpinnerSelection(spBudgetYear, String.valueOf(year));
    }

    private int selectedMonth() {
        return spBudgetMonth.getSelectedItemPosition() + 1;
    }

    private int selectedYear() {
        return Integer.parseInt(spBudgetYear.getSelectedItem().toString());
    }

    private void loadIncomeForSelectedMonth() {
        int month = selectedMonth();
        int year = selectedYear();
        if (month == loadedMonth && year == loadedYear) return;
        loadedMonth = month;
        loadedYear = year;
        long income = MonthlyBudget.incomeCents(this, databaseHelper, userId, month, year);
        etMonthlyIncome.setText(income > 0 ? SalaryMath.editableAmount(income) : "");
        etMonthlyIncome.setError(null);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("budgetMonth", selectedMonth());
        outState.putInt("budgetYear", selectedYear());
        outState.putString("budgetIncome", etMonthlyIncome.getText().toString());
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

                if (budget.has("monthlyIncome")) {
                    etMonthlyIncome.setText(String.valueOf(budget.optDouble("monthlyIncome")));
                }
                int month = budget.optInt("month", selectedMonth());
                int year = budget.optInt("year", selectedYear());
                if (month < 1 || month > 12) month = selectedMonth();
                if (year < 1900 || year > 2200) year = selectedYear();
                setupMonthAndYear(month, year);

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

        long amountCents;
        try {
            amountCents = SalaryMath.parseCents(amountText);
            if (amountCents <= 0) throw new IllegalArgumentException();
        } catch (IllegalArgumentException invalid) {
            etBudgetAmount.setError("Enter a valid amount greater than zero (up to two decimal places)");
            etBudgetAmount.requestFocus();
            return;
        }

        long incomeCents;
        try {
            incomeCents = SalaryMath.parseCents(etMonthlyIncome.getText().toString());
            if (incomeCents <= 0) throw new IllegalArgumentException();
        } catch (IllegalArgumentException invalid) {
            etMonthlyIncome.setError(getString(R.string.budget_income_invalid));
            etMonthlyIncome.requestFocus();
            return;
        }
        int month = selectedMonth();
        int year = selectedYear();
        double amount = SalaryMath.toAmount(amountCents);
        double monthlyIncome = SalaryMath.toAmount(incomeCents);

        String category = spBudgetCategory.getSelectedItem().toString();
        String period = spBudgetPeriod.getSelectedItem().toString();

        try {
            long allocated = 0;
            for (SalaryDistribution distribution : databaseHelper.getDistributions(month, year, userId)) {
                allocated += SalaryMath.fromAmount(distribution.getAmount());
            }
            if (allocated > incomeCents) {
                etMonthlyIncome.setError("Income cannot be below the saved salary allocation. Reduce it in Salary Distribution first.");
                etMonthlyIncome.requestFocus();
                return;
            }

            SharedPreferences preferences =
                    getSharedPreferences("BudgetData", MODE_PRIVATE);

            String oldData = preferences.getString("budgets", "[]");
            JSONArray budgets = new JSONArray(oldData);

            JSONObject budget = new JSONObject();

            budget.put("name", budgetName);
            budget.put("amount", amount);
            budget.put("category", category);
            budget.put("period", period);
            budget.put("monthlyIncome", monthlyIncome);
            budget.put("month", month);
            budget.put("year", year);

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

            // Retain old budget records and the shared database; only update this month's income.
            if (!databaseHelper.saveMonthlySalary(userId, month, year, monthlyIncome)) {
                Toast.makeText(this, "Could not save monthly income. Check the saved allocation.",
                        Toast.LENGTH_LONG).show();
                return;
            }
            boolean saved = preferences.edit()
                    .putString("budgets", budgets.toString())
                    .commit();

            if (saved) {
                MonthlyBudget.rememberPeriod(this, month, year);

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
