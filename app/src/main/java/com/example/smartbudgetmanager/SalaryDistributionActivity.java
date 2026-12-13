package com.example.smartbudgetmanager;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.text.NumberFormat;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SalaryDistributionActivity extends AppCompatActivity {
    private DatabaseHelper databaseHelper;
    private TextView tvMonthlyIncome, tvAllocated, tvRemaining, tvMonth;
    private TextView btnManual, btnAutomatic;
    private final String[] categoryNames = {
            "Food", "Transportation", "Shopping", "Bills", "Entertainment", "Health"
    };
    private final int[] categoryIds = new int[categoryNames.length];
    private final TextView[] amountViews = new TextView[categoryNames.length];
    private long[] amounts = new long[categoryNames.length];
    private long monthlyIncome;
    private int userId, currentMonth, currentYear;
    private boolean manualMode = true;
    private boolean dirty;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);
    private final NumberFormat percentageFormat = NumberFormat.getNumberInstance(Locale.US);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_salary_distribution);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.salaryScreen), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        // Keep the system icons readable against the themed salary background.
        WindowInsetsControllerCompat controller = ViewCompat.getWindowInsetsController(
                getWindow().getDecorView());
        if (controller != null) {
            boolean light = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                    != Configuration.UI_MODE_NIGHT_YES;
            controller.setAppearanceLightStatusBars(light);
            controller.setAppearanceLightNavigationBars(light);
        }

        currencyFormat.setMinimumFractionDigits(2);
        currencyFormat.setMaximumFractionDigits(2);
        percentageFormat.setMaximumFractionDigits(2);
        databaseHelper = new DatabaseHelper(this);
        userId = MonthlyBudget.userId(databaseHelper);
        initializeViews();

        databaseHelper.ensureSalaryCategories();
        loadCategoryIds();
        currentMonth = MonthlyBudget.selectedMonth(this);
        currentYear = MonthlyBudget.selectedYear(this);
        if (savedInstanceState != null) {
            currentMonth = savedInstanceState.getInt("salaryMonth", currentMonth);
            currentYear = savedInstanceState.getInt("salaryYear", currentYear);
        }
        loadMonth(currentMonth, currentYear);
        if (savedInstanceState != null) {
            long[] draft = savedInstanceState.getLongArray("allocationDraft");
            dirty = savedInstanceState.getBoolean("allocationDirty");
            manualMode = savedInstanceState.getBoolean("manualMode", true);
            if (dirty && draft != null && draft.length == amounts.length) {
                amounts = draft;
            }
            updateDisplay();
        }
    }

    private void initializeViews() {
        tvMonthlyIncome = findViewById(R.id.tvMonthlyIncome);
        tvAllocated = findViewById(R.id.tvAllocated);
        tvRemaining = findViewById(R.id.tvRemaining);
        tvMonth = findViewById(R.id.btnSalaryMonth);
        btnManual = findViewById(R.id.btnManual);
        btnAutomatic = findViewById(R.id.btnAutomatic);

        findViewById(R.id.btnMenu).setOnClickListener(v -> NavigationMenu.show(this, v));
        tvMonth.setOnClickListener(v -> showPeriodDialog());
        tvMonthlyIncome.setOnClickListener(v -> showMonthlySalaryDialog());
        tvMonthlyIncome.setOnLongClickListener(v -> {
            showMonthlySalaryDialog();
            return true;
        });
        btnManual.setOnClickListener(v -> {
            manualMode = true;
            updateDisplay();
            showMessage("Manual mode: tap a category amount to edit it");
        });
        btnAutomatic.setOnClickListener(v -> distributeAutomatically());
        findViewById(R.id.btnSaveDistribution).setOnClickListener(v -> saveDistribution());

        amountViews[0] = findViewById(R.id.tvFoodAmount);
        amountViews[1] = findViewById(R.id.tvTransportationAmount);
        amountViews[2] = findViewById(R.id.tvShoppingAmount);
        amountViews[3] = findViewById(R.id.tvBillsAmount);
        amountViews[4] = findViewById(R.id.tvEntertainmentAmount);
        amountViews[5] = findViewById(R.id.tvHealthAmount);

        for (int i = 0; i < amountViews.length; i++) {
            final int position = i;
            amountViews[i].setOnClickListener(v -> {
                if (!manualMode) showMessage("Switch to Manual to edit amounts");
                else if (monthlyIncome <= 0) showMonthlySalaryDialog();
                else showAmountDialog(position);
            });
        }
    }

    private void loadCategoryIds() {
        List<BudgetCategory> categories = databaseHelper.getAllCategories();
        Map<String, Integer> idsByName = new HashMap<>();
        for (BudgetCategory category : categories) {
            if (category.getName() != null) {
                idsByName.put(category.getName().trim().toLowerCase(Locale.ROOT), category.getId());
            }
        }
        for (int i = 0; i < categoryNames.length; i++) {
            Integer id = idsByName.get(categoryNames[i].toLowerCase(Locale.ROOT));
            categoryIds[i] = id == null ? -1 : id;
        }
    }

    private void loadMonth(int month, int year) {
        currentMonth = month;
        currentYear = year;
        MonthlyBudget.rememberPeriod(this, month, year);
        monthlyIncome = MonthlyBudget.incomeCents(this, databaseHelper, userId, month, year);
        Arrays.fill(amounts, 0);
        for (SalaryDistribution distribution : databaseHelper.getDistributions(month, year, userId)) {
            for (int i = 0; i < categoryIds.length; i++) {
                if (distribution.getCategoryId() == categoryIds[i]) {
                    try {
                        amounts[i] = SalaryMath.fromAmount(distribution.getAmount());
                    } catch (IllegalArgumentException invalid) {
                        showMessage("One stored amount is invalid. Please review the allocation.");
                    }
                    break;
                }
            }
        }
        manualMode = true;
        dirty = false;
        updateDisplay();
    }

    private void showPeriodDialog() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(20 * getResources().getDisplayMetrics().density);
        content.setPadding(padding, padding / 2, padding, 0);
        Spinner month = new Spinner(this);
        ArrayAdapter<String> months = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, MonthlyBudget.months());
        month.setAdapter(months);
        month.setSelection(currentMonth - 1);
        content.addView(month);
        Spinner year = new Spinner(this);
        String[] yearValues = MonthlyBudget.years(currentYear);
        ArrayAdapter<String> years = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, yearValues);
        year.setAdapter(years);
        year.setSelection(Arrays.asList(yearValues).indexOf(String.valueOf(currentYear)));
        content.addView(year);
        new AlertDialog.Builder(this)
                .setTitle("Select budget month")
                .setView(content)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Apply", (dialog, which) -> {
                    int newMonth = month.getSelectedItemPosition() + 1;
                    int newYear = Integer.parseInt(year.getSelectedItem().toString());
                    if (newMonth == currentMonth && newYear == currentYear) return;
                    if (dirty) {
                        new AlertDialog.Builder(this)
                                .setTitle("Unsaved allocation")
                                .setMessage("Switching months will discard unsaved allocation changes.")
                                .setNegativeButton("Cancel", null)
                                .setPositiveButton("Switch month", (d, w) -> loadMonth(newMonth, newYear))
                                .show();
                    } else {
                        loadMonth(newMonth, newYear);
                    }
                })
                .show();
    }

    private void showMonthlySalaryDialog() {
        EditText input = moneyInput(monthlyIncome);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Monthly Income")
                .setMessage("Set income for " + MonthlyBudget.monthLabel(currentMonth, currentYear)
                        + ". The same income is used in Budget Creation.")
                .setView(input)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            long value;
            try {
                value = SalaryMath.parseCents(input.getText().toString());
                if (value <= 0) throw new IllegalArgumentException();
            } catch (IllegalArgumentException invalid) {
                input.setError("Enter a salary greater than zero (up to two decimal places)");
                return;
            }
            if (SalaryMath.allocated(amounts) > value) {
                input.setError("Income cannot be below the allocated total");
                return;
            }
            if (!databaseHelper.saveMonthlySalary(userId, currentMonth, currentYear,
                    SalaryMath.toAmount(value))) {
                input.setError("Save a reduced allocation first, or try again if storage is unavailable");
                return;
            }
            monthlyIncome = value;
            updateDisplay();
            dialog.dismiss();
            showMessage("Monthly income saved");
        });
    }

    private EditText moneyInput(long cents) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setSingleLine(true);
        input.setHint("Enter amount in SAR");
        input.setText(SalaryMath.editableAmount(cents));
        input.setSelectAllOnFocus(true);
        return input;
    }

    private void showAmountDialog(int index) {
        EditText input = moneyInput(amounts[index]);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(categoryNames[index] + " Amount")
                .setMessage("Enter the amount you want to allocate (SAR).")
                .setView(input)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            long value;
            try {
                value = SalaryMath.parseCents(input.getText().toString());
            } catch (IllegalArgumentException invalid) {
                input.setError("Enter a non-negative amount (up to two decimal places)");
                return;
            }
            long otherAmounts = SalaryMath.allocated(amounts) - amounts[index];
            if (otherAmounts + value > monthlyIncome) {
                input.setError("Total allocation cannot exceed monthly income");
                return;
            }
            if (amounts[index] != value) dirty = true;
            amounts[index] = value;
            updateDisplay();
            dialog.dismiss();
        });
    }

    private void distributeAutomatically() {
        if (monthlyIncome <= 0) {
            showMonthlySalaryDialog();
            return;
        }
        long[] distribution = SalaryMath.distributeEvenly(monthlyIncome, amounts.length);
        if (!Arrays.equals(distribution, amounts)) dirty = true;
        amounts = distribution;
        manualMode = false;
        updateDisplay();
    }

    private void updateDisplay() {
        tvMonth.setText(MonthlyBudget.monthLabel(currentMonth, currentYear) + "  ▾");
        tvMonthlyIncome.setText(formatMoney(monthlyIncome));
        long allocated = SalaryMath.allocated(amounts);
        long remaining = monthlyIncome - allocated;
        tvAllocated.setText(formatMoney(allocated));
        tvRemaining.setText(formatMoney(remaining));
        tvRemaining.setTextColor(getColor(remaining < 0 ? R.color.salary_over_budget : R.color.salary_remaining));

        // Show the actual percentage for each category, updated after every edit.
        for (int i = 0; i < amounts.length; i++) {
            amountViews[i].setText(formatMoney(amounts[i]) + "\n"
                    + percentageFormat.format(SalaryMath.percentage(amounts[i], monthlyIncome)) + "%");
        }
        btnManual.setBackgroundResource(manualMode ? R.drawable.bg_salary_selected : R.drawable.bg_salary_unselected);
        btnManual.setTextColor(getColor(manualMode ? R.color.white : R.color.salary_unselected_text));
        btnAutomatic.setBackgroundResource(manualMode ? R.drawable.bg_salary_unselected : R.drawable.bg_salary_selected);
        btnAutomatic.setTextColor(getColor(manualMode ? R.color.salary_unselected_text : R.color.white));
    }

    private void saveDistribution() {
        // A Budget Creation screen may have changed income since this screen was opened.
        long currentIncome = MonthlyBudget.incomeCents(this, databaseHelper, userId, currentMonth, currentYear);
        if (currentIncome != monthlyIncome) {
            monthlyIncome = currentIncome;
            updateDisplay();
        }
        if (monthlyIncome <= 0) {
            showMonthlySalaryDialog();
            return;
        }
        if (!SalaryMath.canAllocate(monthlyIncome, amounts)) {
            showMessage("Allocated amount exceeds monthly income");
            return;
        }

        if (!databaseHelper.replaceMonthlyDistribution(userId, currentMonth, currentYear,
                monthlyIncome, categoryIds, amounts)) {
            showMessage("Could not save distribution. Check categories and try again.");
            return;
        }
        dirty = false;
        MonthlyBudget.rememberPeriod(this, currentMonth, currentYear);
        showMessage("Salary distribution saved successfully");
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (databaseHelper != null) {
            // Refresh saved data when returning, preserving any unsaved allocation edits.
            if (!dirty) {
                databaseHelper.ensureSalaryCategories();
                loadCategoryIds();
                boolean previousMode = manualMode;
                loadMonth(currentMonth, currentYear);
                manualMode = previousMode;
            } else {
                monthlyIncome = MonthlyBudget.incomeCents(this, databaseHelper, userId, currentMonth, currentYear);
            }
            updateDisplay();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        int month = MonthlyBudget.selectedMonth(this);
        int year = MonthlyBudget.selectedYear(this);
        if (!dirty) loadMonth(month, year);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("salaryMonth", currentMonth);
        outState.putInt("salaryYear", currentYear);
        outState.putBoolean("manualMode", manualMode);
        outState.putBoolean("allocationDirty", dirty);
        outState.putLongArray("allocationDraft", amounts);
    }

    private String formatMoney(long cents) {
        return "SAR " + currencyFormat.format(SalaryMath.toAmount(cents));
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
