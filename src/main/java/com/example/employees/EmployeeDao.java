package com.example.employees;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class EmployeeDao {
    private final Connection connection;

    public EmployeeDao(Connection connection) {
        this.connection = connection;
    }

    public int add(Employee employee) throws SQLException {
        String sql = "INSERT INTO employees (name, email, department, salary) VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindDetails(statement, employee);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new SQLException("Missing generated ID.");
            }
        }
    }

    public List<Employee> findAll() throws SQLException {
        String sql = "SELECT id, name, email, department, salary FROM employees ORDER BY id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            return readEmployees(statement);
        }
    }

    public Optional<Employee> findById(int id) throws SQLException {
        String sql = "SELECT id, name, email, department, salary FROM employees WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(mapRow(rows)) : Optional.empty();
            }
        }
    }

    public List<Employee> findByDepartment(String department) throws SQLException {
        String sql = "SELECT id, name, email, department, salary FROM employees WHERE department = ? ORDER BY id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, department);
            return readEmployees(statement);
        }
    }

    public boolean update(Employee employee) throws SQLException {
        String sql = "UPDATE employees SET name = ?, email = ?, department = ?, salary = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bindDetails(statement, employee);
            statement.setInt(5, employee.getId());
            return statement.executeUpdate() == 1;
        }
    }

    public boolean delete(int id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM employees WHERE id = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    // INSERT and UPDATE have the same first four placeholders. JDBC starts at 1.
    private void bindDetails(PreparedStatement statement, Employee employee) throws SQLException {
        statement.setString(1, employee.getName());
        statement.setString(2, employee.getEmail());
        statement.setString(3, employee.getDepartment());
        statement.setBigDecimal(4, employee.getSalary());
    }

    private List<Employee> readEmployees(PreparedStatement statement) throws SQLException {
        List<Employee> employees = new ArrayList<>();
        try (ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                employees.add(mapRow(rows));
            }
        }
        return employees;
    }

    private Employee mapRow(ResultSet rows) throws SQLException {
        return new Employee(rows.getInt("id"), rows.getString("name"), rows.getString("email"),
                rows.getString("department"), rows.getBigDecimal("salary"));
    }
}
