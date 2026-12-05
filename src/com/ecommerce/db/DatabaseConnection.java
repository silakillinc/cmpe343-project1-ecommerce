package com.ecommerce.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Opens connections to the project's MySQL database.
 * The address, user name and password are kept in one place,
 * so other classes only call {@link #getConnection()}.
 */
public class DatabaseConnection {

    /** Address of the database. UTF-8 keeps Turkish letters correct. */
    private static final String DATABASE_URL =
            "jdbc:mysql://localhost:3306/ecommerce_db?useUnicode=true&characterEncoding=UTF-8";

    /** Database user name given by the course. */
    private static final String USER = "myuser";

    /**
     * Opens a new connection to the database.
     * The password is read from the ECOMMERCE_DB_PASSWORD environment variable,
     * so it is not written in the code. If the variable is not set,
     * the course's default password is used.
     *
     * @return an open connection
     * @throws SQLException if MySQL is not running or the password is wrong
     */
    public static Connection getConnection() throws SQLException {
        String password = System.getenv("ECOMMERCE_DB_PASSWORD");
        if (password == null) {
            password = "1234";
        }
        return DriverManager.getConnection(DATABASE_URL, USER, password);
    }
}