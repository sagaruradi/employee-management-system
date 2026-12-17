package com.example.employees;

import java.math.BigDecimal;

public class Employee {
    private final int id;
    private final String name;
    private final String email;
    private final String department;
    private final BigDecimal salary;

    // New employees use 0 until MySQL assigns the actual ID.
    public Employee(int id, String name, String email, String department, BigDecimal salary) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.department = department;
        this.salary = salary;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getDepartment() { return department; }
    public BigDecimal getSalary() { return salary; }
}
