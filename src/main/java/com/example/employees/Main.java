package com.example.employees;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class Main {
    private final EmployeeDao dao;
    private final Scanner input;

    public Main(EmployeeDao dao, Scanner input) {
        this.dao = dao;
        this.input = input;
    }

    public static void main(String[] args) {
        // One console session owns the connection. Both resources close on exit.
        try (Scanner input = new Scanner(System.in); Connection connection = Database.connect()) {
            new Main(new EmployeeDao(connection), input).run();
        } catch (IllegalStateException e) {
            System.err.println(e.getMessage());
        } catch (SQLException e) {
            System.err.println("Database connection failed. Check MySQL, schema and settings. Code " + e.getErrorCode());
        } catch (NoSuchElementException e) {
            System.out.println("Input closed. Goodbye.");
        }
    }

    public void run() {
        while (true) {
            System.out.println("\nEmployee Management");
            System.out.println("1 Add   2 View all   3 Search by ID   4 Update   5 Delete   6 Filter by department   0 Exit");
            try {
                switch (read("Choice")) {
                    case "1" -> System.out.println("Added employee #" + dao.add(readEmployee(0)));
                    case "2" -> display(dao.findAll());
                    case "3" -> dao.findById(readId()).ifPresentOrElse(this::printEmployee,
                            () -> System.out.println("Employee not found."));
                    case "4" -> update();
                    case "5" -> delete();
                    case "6" -> display(dao.findByDepartment(readText("Department", 60)));
                    case "0" -> { return; }
                    default -> System.out.println("Choose 0 to 6.");
                }
            } catch (SQLException e) {
                // Keep database details out of the console and let the user retry.
                if (e.getErrorCode() == 1062) {
                    System.out.println("That email is already in use.");
                } else if (e.getSQLState() != null && e.getSQLState().startsWith("08")) {
                    System.out.println("Connection lost. Restart the application.");
                    return;
                } else {
                    System.out.println("Database operation failed. MySQL code " + e.getErrorCode());
                }
            }
        }
    }

    private void update() throws SQLException {
        int id = readId();
        if (dao.findById(id).isEmpty()) {
            System.out.println("Employee not found.");
            return;
        }
        System.out.println("Enter all replacement details.");
        System.out.println(dao.update(readEmployee(id)) ? "Employee updated." : "Employee not found.");
    }

    private void delete() throws SQLException {
        int id = readId();
        if (read("Delete employee #" + id + "? Type yes to confirm").equalsIgnoreCase("yes")) {
            System.out.println(dao.delete(id) ? "Employee deleted." : "Employee not found.");
        } else {
            System.out.println("Delete cancelled.");
        }
    }

    private Employee readEmployee(int id) {
        String name = readText("Name", 100);
        String email = readText("Email", 150);
        while (!email.matches("[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+")) {
            System.out.println("Use an email like name@example.com.");
            email = readText("Email", 150);
        }
        String department = readText("Department", 60);
        return new Employee(id, name, email, department, readSalary());
    }

    private String read(String label) {
        System.out.print(label + "> ");
        return input.nextLine().strip();
    }

    private String readText(String label, int limit) {
        while (true) {
            String value = read(label);
            if (!value.isBlank() && value.length() <= limit) {
                return value;
            }
            System.out.println("Enter 1 to " + limit + " characters.");
        }
    }

    private int readId() {
        while (true) {
            try {
                int id = Integer.parseInt(read("Employee ID"));
                if (id > 0) {
                    return id;
                }
            } catch (NumberFormatException e) {
                // Non-numeric input and numbers outside the int range share the same prompt.
            }
            System.out.println("Enter a positive integer ID.");
        }
    }

    private BigDecimal readSalary() {
        while (true) {
            String value = read("Salary");
            // DECIMAL(12,2) allows ten whole digits and two fractional digits.
            if (value.matches("[0-9]{1,10}(\\.[0-9]{1,2})?")) {
                BigDecimal salary = new BigDecimal(value);
                if (salary.signum() > 0) {
                    return salary;
                }
            }
            System.out.println("Enter a positive salary up to 9999999999.99 with at most two decimal places.");
        }
    }

    private void display(List<Employee> employees) {
        if (employees.isEmpty()) {
            System.out.println("No employees found.");
        }
        employees.forEach(this::printEmployee);
    }

    private void printEmployee(Employee employee) {
        System.out.printf("#%d | %s | %s | %s | %.2f%n", employee.getId(), employee.getName(),
                employee.getEmail(), employee.getDepartment(), employee.getSalary());
    }
}
