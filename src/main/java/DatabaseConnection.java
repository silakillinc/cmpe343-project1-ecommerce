import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

	/** Opens JDBC connections to the MySQL database. */

public class DatabaseConnection {
    /**
     * Opens a JDBC connection using the application's MySQL settings.
     * @return an open connection that the caller must close
     * @throws SQLException if the connection cannot be opened
     */
    public static Connection getConnection() throws SQLException {
        String url = "jdbc:mysql://127.0.0.1:3306/ecommerce_db";
        String username = "myuser";
        String password = System.getenv("ECOMMERCE_DB_PASSWORD");

        if (password == null || password.isBlank()) {
            throw new SQLException("ECOMMERCE_DB_PASSWORD is not set.");
        }

        return DriverManager.getConnection(url, username, password);
    }
}