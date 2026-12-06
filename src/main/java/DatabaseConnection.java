import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Opens JDBC connections to the MySQL database.
 * The user name and password are the ones given in the project brief
 * (myuser / 1234), so the program runs without any extra setup.
 */
public class DatabaseConnection {

    /** Address of the database. UTF-8 keeps Turkish letters correct. */
    private static final String URL =
            "jdbc:mysql://127.0.0.1:3306/ecommerce_db?useUnicode=true&characterEncoding=UTF-8";

    /** Database user name given in the project brief. */
    private static final String USER = "myuser";

    /** Database password given in the project brief. */
    private static final String PASSWORD = "1234";

    /**
     * Opens a JDBC connection using the application's MySQL settings.
     *
     * @return an open connection that the caller must close
     * @throws SQLException if MySQL is not running or the login is wrong
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}