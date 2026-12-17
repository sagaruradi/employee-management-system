package com.example.employees;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.math.BigDecimal;
import java.sql.*;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "EMS_RUN_TESTS", matches = "true")
class EmployeeDaoTest {
    private Connection connection;
    private EmployeeDao dao;

    @BeforeEach
    void setUp() throws SQLException {
        connection = Database.connect();
        // MySQL hides the permanent table behind this session's empty copy.
        try (Statement statement = connection.createStatement()) {
            String definition;
            try (ResultSet rows = statement.executeQuery("SHOW CREATE TABLE employees")) {
                rows.next();
                definition = rows.getString(2);
            }
            // Reset the next ID so tests work even after loading sample rows.
            String temporary = definition.replaceFirst("CREATE TABLE", "CREATE TEMPORARY TABLE")
                    .replaceFirst("AUTO_INCREMENT=[0-9]+", "AUTO_INCREMENT=1");
            statement.execute(temporary);
        }
        dao = new EmployeeDao(connection);
    }

    @AfterEach
    void close() throws SQLException {
        if (connection != null) {
            connection.close();
        }
    }

    private Employee sample() {
        return new Employee(0, "O'Neil", "oneil@example.com", "Sales", new BigDecimal("42000.50"));
    }

    @Test
    void addAndSearch() throws SQLException {
        int id = dao.add(sample());
        assertTrue(id > 0);
        Employee saved = dao.findById(id).orElseThrow();
        assertEquals(id, saved.getId());
        assertEquals("O'Neil", saved.getName());
        assertEquals("oneil@example.com", saved.getEmail());
        assertEquals("Sales", saved.getDepartment());
        assertEquals(new BigDecimal("42000.50"), saved.getSalary());
    }

    @Test
    void listAndFilter() throws SQLException {
        assertTrue(dao.findAll().isEmpty());
        int first = dao.add(sample());
        int second = dao.add(new Employee(0, "Jai", "jai@example.com", "HR", BigDecimal.TEN));
        var all = dao.findAll();
        assertEquals(2, all.size());
        assertEquals(first, all.get(0).getId());
        assertEquals(second, all.get(1).getId());
        var matches = dao.findByDepartment("hr");
        assertEquals(1, matches.size());
        assertEquals(second, matches.get(0).getId());
        assertTrue(dao.findByDepartment("HR' OR '1'='1").isEmpty());
    }

    @Test
    void updateDetails() throws SQLException {
        int id = dao.add(sample());
        Employee replacement = new Employee(id, "Ria", "ria@example.com", "IT", new BigDecimal("50000.01"));
        assertTrue(dao.update(replacement));
        Employee saved = dao.findById(id).orElseThrow();
        assertEquals("Ria", saved.getName());
        assertEquals("ria@example.com", saved.getEmail());
        assertEquals("IT", saved.getDepartment());
        assertEquals(replacement.getSalary(), saved.getSalary());
    }

    @Test
    void deleteAndCheckMissingId() throws SQLException {
        int id = dao.add(sample());
        assertTrue(dao.delete(id));
        assertTrue(dao.findById(id).isEmpty());
        assertFalse(dao.delete(id));
        assertFalse(dao.update(new Employee(id, "Ria", "ria@example.com", "IT", BigDecimal.TEN)));
    }

    @Test
    void duplicateEmail() throws SQLException {
        dao.add(sample());
        SQLException error = assertThrows(SQLException.class, () -> dao.add(sample()));
        assertEquals(1062, error.getErrorCode());
        assertEquals(1, dao.findAll().size());
    }

    @Test
    void validateConsoleInput() throws SQLException {
        String answers = String.join("\n", "9", "1", " ", "Dev", "bad", "dev@example.com",
                "", "IT", "-1", "0", "1.234", "25.75", "5", "abc", "0", "1", "no", "0");
        try (Scanner input = new Scanner(answers)) {
            new Main(dao, input).run();
        }
        Employee saved = dao.findById(1).orElseThrow();
        assertEquals("Dev", saved.getName());
        assertEquals("dev@example.com", saved.getEmail());
        assertEquals("IT", saved.getDepartment());
        assertEquals(new BigDecimal("25.75"), saved.getSalary());
    }
}
