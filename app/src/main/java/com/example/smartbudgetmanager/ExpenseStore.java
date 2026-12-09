package com.example.smartbudgetmanager;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Locale;

final class ExpenseStore extends DatabaseHelper {
    ExpenseStore(Context context) {
        super(context);
    }

    static void createTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE expenses (id INTEGER PRIMARY KEY, category_id INTEGER, "
                + "category_name TEXT NOT NULL, amount_minor INTEGER NOT NULL CHECK(amount_minor > 0), "
                + "date TEXT NOT NULL, description TEXT, location TEXT)");
        db.execSQL("CREATE INDEX expenses_date ON expenses(date)");
        db.execSQL("CREATE TABLE alerts (id INTEGER PRIMARY KEY, expense_id INTEGER NOT NULL "
                + "UNIQUE REFERENCES expenses(id), date TEXT NOT NULL, message TEXT NOT NULL)");
    }

    static String sar(long minor) {
        return String.format(Locale.getDefault(), "SAR %,.2f", BigDecimal.valueOf(minor, 2));
    }

    private static long minor(double amount) {
        return Math.round(amount * 100);
    }

    long planned(BudgetCategory category) {
        return minor(category.getPlannedAmount());
    }

    private String[] range(YearMonth month) {
        return new String[]{month.atDay(1).toString(), month.plusMonths(1).atDay(1).toString()};
    }

    private static final String MONTH = "date >= ? AND date < ?";

    long spent(BudgetCategory category, YearMonth month) {
        String[] dates = range(month);
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT COALESCE(SUM(amount_minor),0) FROM expenses WHERE " + MONTH
                + " AND (category_id = ? OR (category_id IS NULL AND category_name = ? COLLATE NOCASE))",
                new String[]{dates[0], dates[1], String.valueOf(category.getId()), category.getName()})) {
            cursor.moveToFirst();
            return cursor.getLong(0);
        }
    }

    long total(YearMonth month) {
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT COALESCE(SUM(amount_minor),0) FROM expenses WHERE " + MONTH, range(month))) {
            cursor.moveToFirst();
            return cursor.getLong(0);
        }
    }

    String save(BudgetCategory category, long amount, String date, String description, String location) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues expense = new ContentValues();
            if (category.getId() > 0) {
                expense.put("category_id", category.getId());
            }
            expense.put("category_name", category.getName());
            expense.put("amount_minor", amount);
            expense.put("date", date);
            expense.put("description", description);
            expense.put("location", location);
            long expenseId = db.insertOrThrow("expenses", null, expense);

            long planned = planned(category);
            long limit = minor(category.getSpendingLimit());
            long threshold = limit > 0 && planned > 0 ? Math.min(limit, planned) : Math.max(limit, planned);
            long spent = spent(category, YearMonth.parse(date.substring(0, 7)));
            String warning = null;
            if (threshold > 0 && spent == threshold) {
                warning = category.getName() + " reached its spending limit (" + sar(threshold) + ").";
            } else if (threshold > 0 && spent > threshold) {
                warning = category.getName() + " is over its spending limit (" + sar(threshold) + ").";
            } else if (threshold > 0 && spent >= threshold * 0.8 && spent - amount < threshold * 0.8) {
                warning = category.getName() + " has used at least 80% of its spending limit.";
            }
            if (warning != null) {
                ContentValues alert = new ContentValues();
                alert.put("expense_id", expenseId);
                alert.put("date", date);
                alert.put("message", warning);
                db.insertOrThrow("alerts", null, alert);
            }
            db.setTransactionSuccessful();
            return warning;
        } finally {
            db.endTransaction();
        }
    }

    Cursor recentExpenses() {
        return getReadableDatabase().rawQuery(
                "SELECT category_name, amount_minor, date FROM expenses ORDER BY date DESC, id DESC LIMIT 5", null);
    }

    Cursor alerts(YearMonth month) {
        return getReadableDatabase().rawQuery(
                "SELECT message FROM alerts WHERE " + MONTH + " ORDER BY date DESC, id DESC LIMIT 5", range(month));
    }
}
