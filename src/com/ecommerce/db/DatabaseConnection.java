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
            "jdbc:mysql://127.0.0.1:3306/ecommerce_db?useUnicode=true&characterEncoding=UTF-8";

    /** Database user name given in the project brief. */
    private static final String USER = "myuser";

    /** Database password given in the project brief. */
    private static final String PASSWORD = "1234";

    /**
     * Opens a new connection to the database.
     *
     * @return an open connection
     * @throws SQLException if MySQL is not running or the password is wrong
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DATABASE_URL, USER, PASSWORD);
    }
}