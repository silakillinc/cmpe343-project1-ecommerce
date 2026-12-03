import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {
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