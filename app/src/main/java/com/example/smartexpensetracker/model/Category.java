package com.example.smartexpensetracker.model;

/** MODEL: one row of the "categories" table. toString() lets a Spinner show the name. */
public class Category {
    private long id;
    private String name;
    private String type;      // "INCOME" or "EXPENSE"

    public Category() { }

    public Category(long id, String name, String type) {
        this.id = id;
        this.name = name;
        this.type = type;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    @Override
    public String toString() { return name; }
}
