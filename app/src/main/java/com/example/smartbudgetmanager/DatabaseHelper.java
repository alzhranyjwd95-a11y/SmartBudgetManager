package com.example.smartbudgetmanager;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "SmartBudgetDB";
    private static final int DATABASE_VERSION = 6;

    private static final String TABLE_INCOME = "income";
    private static final String TABLE_CATEGORIES = "budget_categories";
    private static final String TABLE_EXPENSES = "expenses";
    private static final String TABLE_DISTRIBUTION = "salary_distribution";
    private static final String TABLE_MONTHLY_SALARY = "monthly_salary";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_INCOME + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER, amount REAL, source TEXT, date TEXT, description TEXT)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CATEGORIES + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT, planned_amount REAL, spending_limit REAL, icon TEXT, color TEXT)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_DISTRIBUTION + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER, category_id INTEGER, percentage REAL, amount REAL, " +
                "month INTEGER, year INTEGER)");

        createExpensesTable(db);
        createMonthlySalaryTable(db);
        createAlertsTable(db);
    }

    private void createExpensesTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_EXPENSES + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "amount REAL NOT NULL, " +
                "category TEXT, " +
                "date TEXT, " +
                "description TEXT, " +
                "location TEXT)");
    }

    private void createAlertsTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS alerts (id INTEGER PRIMARY KEY, "
                + "expense_id INTEGER NOT NULL UNIQUE REFERENCES expenses(id), "
                + "date TEXT NOT NULL, message TEXT NOT NULL)");
    }

    private void upgradeExpenses(SQLiteDatabase db) {
        boolean legacy = false;
        try (Cursor columns = db.rawQuery("PRAGMA table_info(expenses)", null)) {
            while (columns.moveToNext()) {
                if ("amount_minor".equals(columns.getString(1))) {
                    legacy = true;
                    break;
                }
            }
        }
        if (legacy) {
            db.execSQL("ALTER TABLE expenses RENAME TO legacy_expenses");
            createExpensesTable(db);
            db.execSQL("INSERT INTO expenses (id, amount, category, date, description, location) "
                    + "SELECT id, amount_minor / 100.0, category_name, date, description, location "
                    + "FROM legacy_expenses");
            db.execSQL("ALTER TABLE alerts RENAME TO legacy_alerts");
            createAlertsTable(db);
            db.execSQL("INSERT INTO alerts SELECT id, expense_id, date, message FROM legacy_alerts");
            db.execSQL("DROP TABLE legacy_alerts");
            db.execSQL("DROP TABLE legacy_expenses");
        }
        createAlertsTable(db);
    }

    private void createMonthlySalaryTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_MONTHLY_SALARY + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL, month INTEGER NOT NULL, year INTEGER NOT NULL, " +
                "amount REAL NOT NULL, UNIQUE(user_id, month, year))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

        if (oldVersion < 2) {
            createMonthlySalaryTable(db);
        }

        // Version 4 ensures the expenses table exists even in databases that
        // were previously marked as version 3 without creating this table.
        if (oldVersion < 4) {
            createExpensesTable(db);
            createMonthlySalaryTable(db);
        }
        if (oldVersion < 6) {
            upgradeExpenses(db);
        }
    }

    // -------------------- Categories --------------------

    public void addCategory(BudgetCategory category) {
        SQLiteDatabase db = getWritableDatabase();
        try {
            ContentValues values = new ContentValues();
            values.put("name", category.getName());
            values.put("planned_amount", category.getPlannedAmount());
            values.put("spending_limit", category.getSpendingLimit());
            values.put("icon", category.getIcon());
            values.put("color", category.getColor());
            db.insert(TABLE_CATEGORIES, null, values);
        } finally {
            db.close();
        }
    }

    public BudgetCategory getCategory(int id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        BudgetCategory category = null;
        try {
            cursor = db.query(TABLE_CATEGORIES, null, "id = ?",
                    new String[]{String.valueOf(id)}, null, null, null);
            if (cursor.moveToFirst()) {
                category = readCategory(cursor);
            }
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
        return category;
    }

    public List<BudgetCategory> getAllCategories() {
        List<BudgetCategory> categories = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT * FROM " + TABLE_CATEGORIES + " ORDER BY id", null);
            while (cursor.moveToNext()) {
                categories.add(readCategory(cursor));
            }
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
        return categories;
    }

    private BudgetCategory readCategory(Cursor cursor) {
        BudgetCategory category = new BudgetCategory();
        category.setId(cursor.getInt(cursor.getColumnIndexOrThrow("id")));
        category.setName(cursor.getString(cursor.getColumnIndexOrThrow("name")));
        category.setPlannedAmount(cursor.getDouble(cursor.getColumnIndexOrThrow("planned_amount")));
        category.setSpendingLimit(cursor.getDouble(cursor.getColumnIndexOrThrow("spending_limit")));
        category.setIcon(cursor.getString(cursor.getColumnIndexOrThrow("icon")));
        category.setColor(cursor.getString(cursor.getColumnIndexOrThrow("color")));
        return category;
    }

    public int updateCategory(BudgetCategory category) {
        SQLiteDatabase db = getWritableDatabase();
        try {
            ContentValues values = new ContentValues();
            values.put("name", category.getName());
            values.put("planned_amount", category.getPlannedAmount());
            values.put("spending_limit", category.getSpendingLimit());
            values.put("icon", category.getIcon());
            values.put("color", category.getColor());
            return db.update(TABLE_CATEGORIES, values, "id = ?",
                    new String[]{String.valueOf(category.getId())});
        } finally {
            db.close();
        }
    }

    public void deleteCategory(int id) {
        SQLiteDatabase db = getWritableDatabase();
        try {
            db.delete(TABLE_CATEGORIES, "id = ?", new String[]{String.valueOf(id)});
        } finally {
            db.close();
        }
    }

    /** Adds any missing standard categories required by Salary Distribution. */
    public void ensureSalaryCategories() {
        String[] required = {"Food", "Transportation", "Shopping", "Bills", "Entertainment", "Health"};
        List<BudgetCategory> existing = getAllCategories();

        for (String name : required) {
            boolean found = false;
            for (BudgetCategory category : existing) {
                if (category.getName() != null && category.getName().trim().equalsIgnoreCase(name)) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                addCategory(new BudgetCategory(name, 0, 0, "", ""));
            }
        }
    }

    // -------------------- Income --------------------

    public void addIncome(Income income) {
        SQLiteDatabase db = getWritableDatabase();
        try {
            ContentValues values = new ContentValues();
            values.put("user_id", income.getUserId());
            values.put("amount", income.getAmount());
            values.put("source", income.getSource());
            values.put("date", income.getDate());
            values.put("description", income.getDescription());
            db.insert(TABLE_INCOME, null, values);
        } finally {
            db.close();
        }
    }

    public List<Income> getAllIncome() {
        List<Income> incomeList = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT * FROM " + TABLE_INCOME + " ORDER BY id DESC", null);
            while (cursor.moveToNext()) {
                Income income = new Income();
                income.setId(cursor.getInt(cursor.getColumnIndexOrThrow("id")));
                income.setUserId(cursor.getInt(cursor.getColumnIndexOrThrow("user_id")));
                income.setAmount(cursor.getDouble(cursor.getColumnIndexOrThrow("amount")));
                income.setSource(cursor.getString(cursor.getColumnIndexOrThrow("source")));
                income.setDate(cursor.getString(cursor.getColumnIndexOrThrow("date")));
                income.setDescription(cursor.getString(cursor.getColumnIndexOrThrow("description")));
                incomeList.add(income);
            }
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
        return incomeList;
    }

    public double getTotalIncome() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT COALESCE(SUM(amount), 0) FROM " + TABLE_INCOME, null);
            return cursor.moveToFirst() ? cursor.getDouble(0) : 0;
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
    }

    public double getTotalIncome(int userId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT COALESCE(SUM(amount), 0) FROM " + TABLE_INCOME +
                            " WHERE user_id = ?",
                    new String[]{String.valueOf(userId)});
            return cursor.moveToFirst() ? cursor.getDouble(0) : 0;
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
    }

    public double getIncomeForMonth(int userId, int month, int year) {
        SQLiteDatabase db = getReadableDatabase();
        String prefix = String.format(java.util.Locale.US, "%04d-%02d", year, month);
        try (Cursor cursor = db.rawQuery("SELECT COALESCE(SUM(amount), 0) FROM " + TABLE_INCOME
                        + " WHERE user_id = ? AND substr(date, 1, 7) = ?",
                new String[]{String.valueOf(userId), prefix})) {
            return cursor.moveToFirst() ? cursor.getDouble(0) : 0;
        } finally {
            db.close();
        }
    }

    public int updateIncome(Income income) {
        SQLiteDatabase db = getWritableDatabase();
        try {
            ContentValues values = new ContentValues();
            values.put("user_id", income.getUserId());
            values.put("amount", income.getAmount());
            values.put("source", income.getSource());
            values.put("date", income.getDate());
            values.put("description", income.getDescription());
            return db.update(TABLE_INCOME, values, "id = ?",
                    new String[]{String.valueOf(income.getId())});
        } finally {
            db.close();
        }
    }

    public void deleteIncome(int id) {
        SQLiteDatabase db = getWritableDatabase();
        try {
            db.delete(TABLE_INCOME, "id = ?", new String[]{String.valueOf(id)});
        } finally {
            db.close();
        }
    }

    // -------------------- Monthly Salary --------------------

    public double getMonthlySalary(int userId, int month, int year) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT amount FROM " + TABLE_MONTHLY_SALARY +
                            " WHERE user_id = ? AND month = ? AND year = ? LIMIT 1",
                    new String[]{String.valueOf(userId), String.valueOf(month), String.valueOf(year)});
            return cursor.moveToFirst() ? cursor.getDouble(0) : 0;
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
    }

    // Reject a salary below existing allocations. Update stored percentages if income changes.
    public boolean saveMonthlySalary(int userId, int month, int year, double amount) {
        long salary;
        try {
            salary = SalaryMath.fromAmount(amount);
        } catch (IllegalArgumentException invalid) {
            return false;
        }
        if (salary <= 0) return false;
        SQLiteDatabase db = getWritableDatabase();
        String[] args = periodArgs(month, year, userId);
        db.beginTransaction();
        try {
            long total = 0;
            try (Cursor c = db.query(TABLE_DISTRIBUTION, new String[]{"amount"},
                    "month = ? AND year = ? AND user_id = ?", args, null, null, null)) {
                while (c.moveToNext()) {
                    total = Math.addExact(total, SalaryMath.fromAmount(c.getDouble(0)));
                    if (total > salary) return false;
                }
            }
            if (!writeMonthlySalary(db, userId, month, year, salary)) return false;
            db.execSQL("UPDATE " + TABLE_DISTRIBUTION
                            + " SET percentage = amount * 100.0 / ? WHERE month = ? AND year = ? AND user_id = ?",
                    new Object[]{SalaryMath.toAmount(salary), month, year, userId});
            db.setTransactionSuccessful();
            return true;
        } catch (RuntimeException error) {
            return false;
        } finally {
            db.endTransaction();
            db.close();
        }
    }

    private boolean writeMonthlySalary(SQLiteDatabase db, int userId, int month, int year, long salary) {
        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("month", month);
        values.put("year", year);
        values.put("amount", SalaryMath.toAmount(salary));
        return db.insertWithOnConflict(TABLE_MONTHLY_SALARY, null, values,
                SQLiteDatabase.CONFLICT_REPLACE) != -1;
    }

    private String[] periodArgs(int month, int year, int userId) {
        return new String[]{String.valueOf(month), String.valueOf(year), String.valueOf(userId)};
    }

    // Store the complete allocation after validation: failed insertion leaves the old plan intact.
    public boolean replaceMonthlyDistribution(int userId, int month, int year, long salary,
                                              int[] categoryIds, long[] amounts) {
        if (categoryIds.length != amounts.length || !SalaryMath.canAllocate(salary, amounts)) return false;
        java.util.HashSet<Integer> uniqueIds = new java.util.HashSet<>();
        for (int categoryId : categoryIds) {
            if (categoryId <= 0 || !uniqueIds.add(categoryId)) return false;
        }
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (!writeMonthlySalary(db, userId, month, year, salary)) return false;
            db.delete(TABLE_DISTRIBUTION, "month = ? AND year = ? AND user_id = ?",
                    periodArgs(month, year, userId));
            for (int i = 0; i < categoryIds.length; i++) {
                SalaryDistribution distribution = new SalaryDistribution(userId, categoryIds[i],
                        SalaryMath.percentage(amounts[i], salary),
                        SalaryMath.toAmount(amounts[i]), month, year);
                db.insertOrThrow(TABLE_DISTRIBUTION, null, distributionValues(distribution));
            }
            db.setTransactionSuccessful();
            return true;
        } catch (RuntimeException error) {
            return false;
        } finally {
            db.endTransaction();
            db.close();
        }
    }

    // -------------------- Salary Distribution --------------------

    public void addDistribution(SalaryDistribution distribution) {
        SQLiteDatabase db = getWritableDatabase();
        try {
            ContentValues values = distributionValues(distribution);
            db.insert(TABLE_DISTRIBUTION, null, values);
        } finally {
            db.close();
        }
    }

    private ContentValues distributionValues(SalaryDistribution distribution) {
        ContentValues values = new ContentValues();
        values.put("user_id", distribution.getUserId());
        values.put("category_id", distribution.getCategoryId());
        values.put("percentage", distribution.getPercentage());
        values.put("amount", distribution.getAmount());
        values.put("month", distribution.getMonth());
        values.put("year", distribution.getYear());
        return values;
    }

    public List<SalaryDistribution> getDistributions(int month, int year) {
        return getDistributionsInternal(month, year, null);
    }

    public List<SalaryDistribution> getDistributions(int month, int year, int userId) {
        return getDistributionsInternal(month, year, userId);
    }

    private List<SalaryDistribution> getDistributionsInternal(int month, int year, Integer userId) {
        List<SalaryDistribution> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        try {
            String sql = "SELECT * FROM " + TABLE_DISTRIBUTION + " WHERE month = ? AND year = ?";
            String[] args;
            if (userId == null) {
                args = new String[]{String.valueOf(month), String.valueOf(year)};
            } else {
                sql += " AND user_id = ?";
                args = new String[]{String.valueOf(month), String.valueOf(year), String.valueOf(userId)};
            }
            cursor = db.rawQuery(sql + " ORDER BY id", args);
            while (cursor.moveToNext()) {
                SalaryDistribution distribution = new SalaryDistribution();
                distribution.setId(cursor.getInt(cursor.getColumnIndexOrThrow("id")));
                distribution.setUserId(cursor.getInt(cursor.getColumnIndexOrThrow("user_id")));
                distribution.setCategoryId(cursor.getInt(cursor.getColumnIndexOrThrow("category_id")));
                distribution.setPercentage(cursor.getDouble(cursor.getColumnIndexOrThrow("percentage")));
                distribution.setAmount(cursor.getDouble(cursor.getColumnIndexOrThrow("amount")));
                distribution.setMonth(cursor.getInt(cursor.getColumnIndexOrThrow("month")));
                distribution.setYear(cursor.getInt(cursor.getColumnIndexOrThrow("year")));
                list.add(distribution);
            }
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
        return list;
    }

    public int updateDistribution(SalaryDistribution distribution) {
        SQLiteDatabase db = getWritableDatabase();
        try {
            return db.update(TABLE_DISTRIBUTION, distributionValues(distribution), "id = ?",
                    new String[]{String.valueOf(distribution.getId())});
        } finally {
            db.close();
        }
    }

    public void deleteDistribution(int id) {
        SQLiteDatabase db = getWritableDatabase();
        try {
            db.delete(TABLE_DISTRIBUTION, "id = ?", new String[]{String.valueOf(id)});
        } finally {
            db.close();
        }
    }

    public void deleteDistributions(int month, int year, int userId) {
        SQLiteDatabase db = getWritableDatabase();
        try {
            db.delete(TABLE_DISTRIBUTION, "month = ? AND year = ? AND user_id = ?",
                    new String[]{String.valueOf(month), String.valueOf(year), String.valueOf(userId)});
        } finally {
            db.close();
        }
    }
    public long addExpense(double amount, String category,
                           String date, String description, String location) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("amount", amount);
            values.put("category", category);
            values.put("date", date);
            values.put("description", description);
            values.put("location", location);
            long expenseId = db.insert(TABLE_EXPENSES, null, values);
            if (expenseId != -1) {
                recordBudgetAlert(db, expenseId, category, date, amount);
                db.setTransactionSuccessful();
            }
            return expenseId;
        } finally {
            db.endTransaction();
            db.close();
        }
    }

    private void recordBudgetAlert(SQLiteDatabase db, long expenseId, String category,
                                   String date, double amount) {
        long limit = getCategoryLimit(db, category);
        if (limit <= 0) return;

        long spent = getMonthSpending(db, category, date);
        String message = getLimitWarning(category, spent, limit);
        String previous = getLimitWarning(category, spent - Math.round(amount * 100), limit);
        if (message == null || message.equals(previous)) return;

        ContentValues alert = new ContentValues();
        alert.put("expense_id", expenseId);
        alert.put("date", date);
        alert.put("message", message);
        db.insertOrThrow("alerts", null, alert);
    }

    private long getCategoryLimit(SQLiteDatabase db, String category) {
        try (Cursor cursor = db.rawQuery("SELECT planned_amount, spending_limit FROM "
                + TABLE_CATEGORIES + " WHERE name = ? COLLATE NOCASE ORDER BY id LIMIT 1",
                new String[]{category})) {
            if (!cursor.moveToFirst()) return 0;
            double planned = cursor.getDouble(0);
            double spendingLimit = cursor.getDouble(1);
            double limit = planned > 0 && spendingLimit > 0 ? Math.min(planned, spendingLimit)
                    : Math.max(planned, spendingLimit);
            return Math.round(limit * 100);
        }
    }

    private long getMonthSpending(SQLiteDatabase db, String category, String date) {
        java.time.YearMonth month = java.time.YearMonth.parse(date.substring(0, 7));
        return Math.round(sumExpenses(db, category, month.atDay(1).toString(),
                month.atEndOfMonth().toString()) * 100);
    }

    private String getLimitWarning(String category, long spent, long limit) {
        if (spent > limit) return category + " is over its spending limit.";
        if (spent == limit) return category + " reached its spending limit.";
        if (spent >= Math.ceil(limit * 0.8)) {
            return category + " has used at least 80% of its spending limit.";
        }
        return null;
    }

    public String getCategorySpendingStatus(String category, String date) {
        SQLiteDatabase db = getReadableDatabase();
        try {
            long limit = getCategoryLimit(db, category);
            if (limit <= 0) return null;
            long spent = getMonthSpending(db, category, date);
            String warning = getLimitWarning(category, spent, limit);
            String totals = String.format(java.util.Locale.US, "Spent %.2f of %.2f SAR this month.",
                    spent / 100.0, limit / 100.0);
            return warning == null ? totals : warning + "\n\n" + totals;
        } finally {
            db.close();
        }
    }

    public List<String> getAlerts(String startDate, String endDate) {
        List<String> messages = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.rawQuery("SELECT message FROM alerts WHERE date BETWEEN ? AND ? "
                + "ORDER BY date DESC, id DESC LIMIT 5", new String[]{startDate, endDate})) {
            while (cursor.moveToNext()) messages.add(cursor.getString(0));
        } finally {
            db.close();
        }
        return messages;
    }

    public double getTotalExpenses(String category, String startDate, String endDate) {
        SQLiteDatabase db = getReadableDatabase();
        try {
            return sumExpenses(db, category, startDate, endDate);
        } finally {
            db.close();
        }
    }

    private double sumExpenses(SQLiteDatabase db, String category, String startDate, String endDate) {
        String sql = "SELECT COALESCE(SUM(amount), 0) FROM " + TABLE_EXPENSES
                + " WHERE date BETWEEN ? AND ?";
        String[] args = {startDate, endDate};
        if (category != null) {
            sql += " AND category = ? COLLATE NOCASE";
            args = new String[]{startDate, endDate, category};
        }
        try (Cursor cursor = db.rawQuery(sql, args)) {
            return cursor.moveToFirst() ? cursor.getDouble(0) : 0;
        }
    }

    // Returns the most recent saved expenses for Dashboard.
    public List<ExpenseRecord> getRecentExpenses(int limit) {
        List<ExpenseRecord> expenses = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.rawQuery(
                "SELECT id, amount, category, date, description, location FROM " + TABLE_EXPENSES +
                        " ORDER BY date DESC, id DESC LIMIT ?",
                new String[]{String.valueOf(Math.max(1, limit))})) {
            while (cursor.moveToNext()) {
                expenses.add(readExpenseRecord(cursor));
            }
        } finally { db.close(); }
        return expenses;
    }

    // Returns all saved expenses, newest first, for the history screen.
    public List<ExpenseRecord> getAllExpenses() {
        List<ExpenseRecord> expenses = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.rawQuery(
                "SELECT id, amount, category, date, description, location FROM " + TABLE_EXPENSES +
                        " ORDER BY date DESC, id DESC", null)) {
            while (cursor.moveToNext()) {
                expenses.add(readExpenseRecord(cursor));
            }
        } finally { db.close(); }
        return expenses;
    }

    private ExpenseRecord readExpenseRecord(Cursor cursor) {
        return new ExpenseRecord(
                cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                cursor.getDouble(cursor.getColumnIndexOrThrow("amount")),
                cursor.getString(cursor.getColumnIndexOrThrow("category")),
                cursor.getString(cursor.getColumnIndexOrThrow("date")),
                cursor.getString(cursor.getColumnIndexOrThrow("description")),
                cursor.getString(cursor.getColumnIndexOrThrow("location")));
    }

}
