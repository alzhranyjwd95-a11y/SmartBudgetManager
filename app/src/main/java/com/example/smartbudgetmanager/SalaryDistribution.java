package com.example.smartbudgetmanager;

public class SalaryDistribution {

    private int id;
    private int userId;
    private int categoryId;
    private double percentage;
    private double amount;
    private int month;
    private int year;

    public SalaryDistribution() {
    }

    public SalaryDistribution(int userId, int categoryId, double percentage,
                              double amount, int month, int year) {
        this.userId = userId;
        this.categoryId = categoryId;
        this.percentage = percentage;
        this.amount = amount;
        this.month = month;
        this.year = year;
    }

    // getters و setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }

    public double getPercentage() { return percentage; }
    public void setPercentage(double percentage) { this.percentage = percentage; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public int getMonth() { return month; }
    public void setMonth(int month) { this.month = month; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    @Override
    public String toString() {
        return "Category " + categoryId + ": " + percentage + "% = " + amount + " SAR";
    }
}