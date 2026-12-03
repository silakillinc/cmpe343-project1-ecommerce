import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class UserRepository {
    public void createUser(String username, String passwordHash,
                           String name, String surname, String email)
            throws SQLException {
        String sql = """
                INSERT INTO users (username, password_hash, name, surname, email)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            statement.setString(2, passwordHash);
            statement.setString(3, name);
            statement.setString(4, surname);
            statement.setString(5, email);
            statement.executeUpdate();
        }
    }
    public String findPasswordHash(String username) throws SQLException {
        String sql = "SELECT password_hash FROM users WHERE username = ?";
    
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
    
            try (var result = statement.executeQuery()) {
                return result.next() ? result.getString("password_hash") : null;
            }
        }
    }
}