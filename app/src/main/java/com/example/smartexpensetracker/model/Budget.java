package com.example.smartexpensetracker.model;

/** MODEL: one row of the "budgets" table (one budget per user per month). */
public class Budget {
    private long id;
    private long userId;
    private int month;     // 1..12
    private int year;
    private double amount;

    public Budget() { }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public int getMonth() { return month; }
    public void setMonth(int month) { this.month = month; }
    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
}
