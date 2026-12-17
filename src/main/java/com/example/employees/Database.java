package com.example.employees;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Database {
    public static Connection connect() throws SQLException {
        String url = System.getenv("EMS_DB_URL");
        if (url == null || url.isBlank()) {
            url = "jdbc:mysql://localhost:3306/employee_management";
        }
        return DriverManager.getConnection(url, required("EMS_DB_USER"), required("EMS_DB_PASSWORD"));
    }

    private static String required(String key) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Set the " + key + " environment variable.");
        }
        return value;
    }
}
