package com.example.smartbudgetmanager;

public class Income {

    private int id;
    private int userId;
    private double amount;
    private String source;
    private String date;
    private String description;

    public Income() {
    }

    public Income(int userId, double amount, String source, String date, String description) {
        this.userId = userId;
        this.amount = amount;
        this.source = source;
        this.date = date;
        this.description = description;
    }

    // getters و setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    @Override
    public String toString() {
        return source + " - " + amount + " SAR (" + date + ")";
    }
}