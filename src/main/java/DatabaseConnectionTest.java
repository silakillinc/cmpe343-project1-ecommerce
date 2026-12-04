import java.sql.Connection;
import java.sql.SQLException;

	/** Verifies the MySQL connection by executing a test query. */

public class DatabaseConnectionTest {

    /**
     * Runs the database connection test and reports the query result.
     * @param args command-line arguments, unused
     */

    public static void main(String[] args) {
        try (Connection connection = DatabaseConnection.getConnection();
             var statement = connection.createStatement();
             var result = statement.executeQuery("SELECT 1")) {

            if (result.next()) {
                System.out.println("Connection successful. SELECT 1 returned: " + result.getInt(1));
            }
        } catch (SQLException exception) {
            System.err.println("Connection failed: " + exception.getMessage());
        }
    }
}