package com.example.smartbudgetmanager;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.DateFormatSymbols;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** Shared month and income selection used by Budget Creation and Salary Distribution. */
final class MonthlyBudget {
    private static final String PREFS = "BudgetData";

    private MonthlyBudget() {}

    static int userId(DatabaseHelper db) {
        // Same local-user convention used in Hajar's original salary screen.
        List<Income> incomes = db.getAllIncome();
        return incomes.isEmpty() ? 1 : incomes.get(0).getUserId();
    }

    static String[] months() {
        return Arrays.copyOf(new DateFormatSymbols(Locale.ENGLISH).getMonths(), 12);
    }

    static String[] years(int selectedYear) {
        int now = Calendar.getInstance().get(Calendar.YEAR);
        int first = Math.min(now - 5, selectedYear);
        int last = Math.max(now + 5, selectedYear);
        String[] years = new String[last - first + 1];
        for (int i = 0; i < years.length; i++) years[i] = String.valueOf(first + i);
        return years;
    }

    static String monthLabel(int month, int year) {
        return months()[month - 1] + " " + year;
    }

    static int selectedMonth(Context context) {
        int month = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt("selectedBudgetMonth", Calendar.getInstance().get(Calendar.MONTH) + 1);
        return month >= 1 && month <= 12 ? month : Calendar.getInstance().get(Calendar.MONTH) + 1;
    }

    static int selectedYear(Context context) {
        int now = Calendar.getInstance().get(Calendar.YEAR);
        int year = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt("selectedBudgetYear", now);
        return year >= 1900 && year <= 2200 ? year : now;
    }

    static void rememberPeriod(Context context, int month, int year) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putInt("selectedBudgetMonth", month)
                .putInt("selectedBudgetYear", year).apply();
    }

    static long incomeCents(Context context, DatabaseHelper db, int userId, int month, int year) {
        double saved = db.getMonthlySalary(userId, month, year);
        if (saved > 0) return safeCents(saved);

        // Older Part 1 builds stored income in budget JSON. Use matching month/year only.
        try {
            JSONArray budgets = new JSONArray(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getString("budgets", "[]"));
            for (int i = budgets.length() - 1; i >= 0; i--) {
                JSONObject budget = budgets.optJSONObject(i);
                if (budget != null && budget.optInt("month") == month && budget.optInt("year") == year) {
                    long income = safeCents(budget.optDouble("monthlyIncome", 0));
                    if (income > 0) return income;
                }
            }
        } catch (Exception ignored) {
            // Keep existing data intact if an old record is malformed.
        }
        // Only use legacy income entries dating to the requested month, not all-time income.
        return safeCents(db.getIncomeForMonth(userId, month, year));
    }

    private static long safeCents(double amount) {
        try {
            return SalaryMath.fromAmount(amount);
        } catch (IllegalArgumentException invalid) {
            return 0;
        }
    }
}
