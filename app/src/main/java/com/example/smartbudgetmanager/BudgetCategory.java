package com.example.smartbudgetmanager;

public class BudgetCategory {

    private int id;
    private String name;
    private double plannedAmount;
    private double spendingLimit;
    private String icon;
    private String color;

    public BudgetCategory() {
    }

    public BudgetCategory(String name, double plannedAmount, double spendingLimit,
                          String icon, String color) {
        this.name = name;
        this.plannedAmount = plannedAmount;
        this.spendingLimit = spendingLimit;
        this.icon = icon;
        this.color = color;
    }

    // getters و setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public double getPlannedAmount() { return plannedAmount; }
    public void setPlannedAmount(double plannedAmount) { this.plannedAmount = plannedAmount; }

    public double getSpendingLimit() { return spendingLimit; }
    public void setSpendingLimit(double spendingLimit) { this.spendingLimit = spendingLimit; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    @Override
    public String toString() {
        return name + " - " + plannedAmount + " SAR";
    }
}
