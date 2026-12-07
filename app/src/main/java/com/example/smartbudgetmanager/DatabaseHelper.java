package com.example.smartbudgetmanager;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    // اسم قاعدة البيانات ورقم النسخة
    private static final String DATABASE_NAME = "SmartBudgetDB";
    private static final int DATABASE_VERSION = 1;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        // جدول الدخل
        String CREATE_INCOME_TABLE = "CREATE TABLE income ( " +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER, " +
                "amount REAL, " +
                "source TEXT, " +
                "date TEXT, " +
                "description TEXT )";

        // جدول فئات الميزانية
        String CREATE_CATEGORIES_TABLE = "CREATE TABLE budget_categories ( " +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT, " +
                "planned_amount REAL, " +
                "spending_limit REAL, " +
                "icon TEXT, " +
                "color TEXT )";

        // جدول توزيع الراتب
        String CREATE_DISTRIBUTION_TABLE = "CREATE TABLE salary_distribution ( " +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER, " +
                "category_id INTEGER, " +
                "percentage REAL, " +
                "amount REAL, " +
                "month INTEGER, " +
                "year INTEGER )";

        db.execSQL(CREATE_INCOME_TABLE);
        db.execSQL(CREATE_CATEGORIES_TABLE);
        db.execSQL(CREATE_DISTRIBUTION_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // نحذف الجداول القديمة ونسويها من جديد
        db.execSQL("DROP TABLE IF EXISTS income");
        db.execSQL("DROP TABLE IF EXISTS budget_categories");
        db.execSQL("DROP TABLE IF EXISTS salary_distribution");
        this.onCreate(db);
    }

    // ===== دوال جدول الفئات =====

    // إضافة فئة
    public void addCategory(BudgetCategory category) {
        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("name", category.getName());
        values.put("planned_amount", category.getPlannedAmount());
        values.put("spending_limit", category.getSpendingLimit());
        values.put("icon", category.getIcon());
        values.put("color", category.getColor());

        db.insert("budget_categories", null, values);
        db.close();
    }

    // قراءة فئة وحدة بالـ id
    public BudgetCategory getCategory(int id) {
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query("budget_categories", null, "id = ?",
                new String[]{String.valueOf(id)}, null, null, null);

        BudgetCategory category = null;
        if (cursor.moveToFirst()) {
            category = new BudgetCategory();
            category.setId(cursor.getInt(0));
            category.setName(cursor.getString(1));
            category.setPlannedAmount(cursor.getDouble(2));
            category.setSpendingLimit(cursor.getDouble(3));
            category.setIcon(cursor.getString(4));
            category.setColor(cursor.getString(5));
        }

        cursor.close();
        db.close();
        return category;
    }

    // قراءة كل الفئات
    public List<BudgetCategory> getAllCategories() {
        List<BudgetCategory> categories = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery("SELECT * FROM budget_categories", null);

        if (cursor.moveToFirst()) {
            do {
                BudgetCategory category = new BudgetCategory();
                category.setId(cursor.getInt(0));
                category.setName(cursor.getString(1));
                category.setPlannedAmount(cursor.getDouble(2));
                category.setSpendingLimit(cursor.getDouble(3));
                category.setIcon(cursor.getString(4));
                category.setColor(cursor.getString(5));
                categories.add(category);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return categories;
    }

    // تعديل فئة
    public int updateCategory(BudgetCategory category) {
        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("name", category.getName());
        values.put("planned_amount", category.getPlannedAmount());
        values.put("spending_limit", category.getSpendingLimit());
        values.put("icon", category.getIcon());
        values.put("color", category.getColor());

        int rows = db.update("budget_categories", values, "id = ?",
                new String[]{String.valueOf(category.getId())});
        db.close();
        return rows;
    }

    // حذف فئة
    public void deleteCategory(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete("budget_categories", "id = ?", new String[]{String.valueOf(id)});
        db.close();
    }

    // ===== دوال جدول الدخل =====

    // إضافة دخل
    public void addIncome(Income income) {
        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("user_id", income.getUserId());
        values.put("amount", income.getAmount());
        values.put("source", income.getSource());
        values.put("date", income.getDate());
        values.put("description", income.getDescription());

        db.insert("income", null, values);
        db.close();
    }

    // قراءة كل الدخل
    public List<Income> getAllIncome() {
        List<Income> incomeList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery("SELECT * FROM income", null);

        if (cursor.moveToFirst()) {
            do {
                Income income = new Income();
                income.setId(cursor.getInt(0));
                income.setUserId(cursor.getInt(1));
                income.setAmount(cursor.getDouble(2));
                income.setSource(cursor.getString(3));
                income.setDate(cursor.getString(4));
                income.setDescription(cursor.getString(5));
                incomeList.add(income);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return incomeList;
    }

    // مجموع الدخل
    public double getTotalIncome() {
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery("SELECT SUM(amount) FROM income", null);

        double total = 0;
        if (cursor.moveToFirst()) {
            total = cursor.getDouble(0);
        }

        cursor.close();
        db.close();
        return total;
    }

    // تعديل دخل
    public int updateIncome(Income income) {
        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("user_id", income.getUserId());
        values.put("amount", income.getAmount());
        values.put("source", income.getSource());
        values.put("date", income.getDate());
        values.put("description", income.getDescription());

        int rows = db.update("income", values, "id = ?",
                new String[]{String.valueOf(income.getId())});
        db.close();
        return rows;
    }

    // حذف دخل
    public void deleteIncome(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete("income", "id = ?", new String[]{String.valueOf(id)});
        db.close();
    }

    // ===== دوال جدول توزيع الراتب =====

    // إضافة توزيع
    public void addDistribution(SalaryDistribution distribution) {
        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("user_id", distribution.getUserId());
        values.put("category_id", distribution.getCategoryId());
        values.put("percentage", distribution.getPercentage());
        values.put("amount", distribution.getAmount());
        values.put("month", distribution.getMonth());
        values.put("year", distribution.getYear());

        db.insert("salary_distribution", null, values);
        db.close();
    }

    // قراءة توزيع شهر معيّن
    public List<SalaryDistribution> getDistributions(int month, int year) {
        List<SalaryDistribution> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT * FROM salary_distribution WHERE month = ? AND year = ?",
                new String[]{String.valueOf(month), String.valueOf(year)});

        if (cursor.moveToFirst()) {
            do {
                SalaryDistribution distribution = new SalaryDistribution();
                distribution.setId(cursor.getInt(0));
                distribution.setUserId(cursor.getInt(1));
                distribution.setCategoryId(cursor.getInt(2));
                distribution.setPercentage(cursor.getDouble(3));
                distribution.setAmount(cursor.getDouble(4));
                distribution.setMonth(cursor.getInt(5));
                distribution.setYear(cursor.getInt(6));
                list.add(distribution);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return list;
    }

    // تعديل توزيع
    public int updateDistribution(SalaryDistribution distribution) {
        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("user_id", distribution.getUserId());
        values.put("category_id", distribution.getCategoryId());
        values.put("percentage", distribution.getPercentage());
        values.put("amount", distribution.getAmount());
        values.put("month", distribution.getMonth());
        values.put("year", distribution.getYear());

        int rows = db.update("salary_distribution", values, "id = ?",
                new String[]{String.valueOf(distribution.getId())});
        db.close();
        return rows;
    }

    // حذف توزيع
    public void deleteDistribution(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete("salary_distribution", "id = ?", new String[]{String.valueOf(id)});
        db.close();
    }
}
