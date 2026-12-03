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
    public record LoginUser(int userId, String username, String passwordHash, String role) {}

public LoginUser findLoginUser(String username) throws SQLException {
    String sql = "SELECT user_id, username, password_hash, role FROM users WHERE username = ?";

    try (Connection connection = DatabaseConnection.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
        statement.setString(1, username);

        try (var result = statement.executeQuery()) {
            if (!result.next()) {
                return null;
            }

            return new LoginUser(
                    result.getInt("user_id"),
                    result.getString("username"),
                    result.getString("password_hash"),
                    result.getString("role")
            );
        }
    }
}
}