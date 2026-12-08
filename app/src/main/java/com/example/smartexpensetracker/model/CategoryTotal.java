package com.example.smartexpensetracker.model;

/** MODEL (not a table): result of a GROUP BY query = a category name with a total and a count. */
public class CategoryTotal {
    private final String name;
    private final double total;
    private final int count;

    public CategoryTotal(String name, double total, int count) {
        this.name = name;
        this.total = total;
        this.count = count;
    }

    public String getName() { return name; }
    public double getTotal() { return total; }
    public int getCount() { return count; }
}
