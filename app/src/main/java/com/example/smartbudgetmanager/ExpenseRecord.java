package com.example.smartbudgetmanager;

public class ExpenseRecord {
    private final long id;
    private final double amount;
    private final String category, date, description, location;
    public ExpenseRecord(long id, double amount, String category, String date, String description, String location) {
        this.id=id; this.amount=amount; this.category=category; this.date=date; this.description=description; this.location=location;
    }
    public long getId(){return id;}
    public double getAmount(){return amount;}
    public String getCategory(){return category;}
    public String getDate(){return date;}
    public String getDescription(){return description;}
    public String getLocation(){return location;}
}
