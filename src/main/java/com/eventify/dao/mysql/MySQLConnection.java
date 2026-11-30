package com.eventify.dao.mysql;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Central MySQL connection helper.
 * Configure EVENTIFY_DB_URL, EVENTIFY_DB_USER and EVENTIFY_DB_PASSWORD
 * as environment variables before running the application.
 */
public final class MySQLConnection {
    private static final String URL = System.getenv().getOrDefault(
            "EVENTIFY_DB_URL",
            "jdbc:mysql://localhost:3306/eventify?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true"
    );
    private static final String USER = System.getenv().getOrDefault("EVENTIFY_DB_USER", "root");
    private static final String PASSWORD = System.getenv().getOrDefault("EVENTIFY_DB_PASSWORD", "");

    private MySQLConnection() {
    }

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC driver could not be loaded. Check Maven dependencies.", e);
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
