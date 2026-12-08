package com.example.smartexpensetracker.model;

/**
 * MODEL: one row of the "transactions" table.
 * categoryName and userName are filled by JOIN queries, only for display.
 */
public class Transaction {
    private long id;
    private long userId;
    private long categoryId;
    private String title;
    private double amount;
    private String type;        // "INCOME" or "EXPENSE"
    private String description;
    private String date;        // format yyyy-MM-dd
    private String categoryName;
    private String userName;

    public Transaction() { }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public long getCategoryId() { return categoryId; }
    public void setCategoryId(long categoryId) { this.categoryId = categoryId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
}
