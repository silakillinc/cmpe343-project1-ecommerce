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
    public record LoginUser(int userId, String username, String passwordHash, String role,String name, String surname) {}

    public LoginUser findLoginUser(String username) throws SQLException {
        String sql = "SELECT user_id, username, password_hash, role, name, surname "
                + "FROM users WHERE username = ?";
    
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
                        result.getString("role"),
                        result.getString("name"),
                        result.getString("surname")
                );
            }
        }
    }
    public boolean changeFirstName(int userId, String firstName) throws SQLException {
        String newName = firstName.strip();
        if (newName.isEmpty() || newName.codePointCount(0, newName.length()) > 50) {
            throw new IllegalArgumentException("First name must contain 1 to 50 characters.");
        }

        String readSql = "SELECT name FROM users WHERE user_id = ? FOR UPDATE";
        String updateSql = "UPDATE users SET name = ? WHERE user_id = ?";
        String historySql = """
                INSERT INTO account_changes (user_id, field_name, old_value, new_value)
                VALUES (?, 'name', ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try (PreparedStatement read = connection.prepareStatement(readSql);
                 PreparedStatement update = connection.prepareStatement(updateSql);
                 PreparedStatement history = connection.prepareStatement(historySql)) {

                read.setInt(1, userId);
                String oldName;
                try (var result = read.executeQuery()) {
                    if (!result.next()) {
                        throw new SQLException("Account not found.");
                    }
                    oldName = result.getString("name");
                }

                if (oldName.equals(newName)) {
                    connection.rollback();
                    return false;
                }

                update.setString(1, newName);
                update.setInt(2, userId);
                update.executeUpdate();

                history.setInt(1, userId);
                history.setString(2, oldName);
                history.setString(3, newName);
                history.executeUpdate();

                connection.commit();
                return true;
            } catch (SQLException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    exception.addSuppressed(rollbackError);
                }
                throw exception;
            }
        }
    }
    public boolean undoLastFirstNameChange(int userId) throws SQLException {
        String lockSql = "SELECT user_id FROM users WHERE user_id = ? FOR UPDATE";
        String findSql = """
                SELECT change_id, old_value
                FROM account_changes
                WHERE user_id = ? AND field_name = 'name' AND is_undone = FALSE
                ORDER BY change_id DESC
                LIMIT 1
                FOR UPDATE
                """;
        String restoreSql = "UPDATE users SET name = ? WHERE user_id = ?";
        String markSql = "UPDATE account_changes SET is_undone = TRUE WHERE change_id = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try (PreparedStatement lock = connection.prepareStatement(lockSql);
                 PreparedStatement find = connection.prepareStatement(findSql);
                 PreparedStatement restore = connection.prepareStatement(restoreSql);
                 PreparedStatement mark = connection.prepareStatement(markSql)) {
                lock.setInt(1, userId);
                try (var result = lock.executeQuery()) {
                    if (!result.next()) {
                        throw new SQLException("Account not found.");
                    }
                }

                find.setInt(1, userId);
                int changeId;
                String previousName;
                try (var result = find.executeQuery()) {
                    if (!result.next()) {
                        connection.rollback();
                        return false;
                    }
                    changeId = result.getInt("change_id");
                    previousName = result.getString("old_value");
                }

                restore.setString(1, previousName);
                restore.setInt(2, userId);
                restore.executeUpdate();

                mark.setInt(1, changeId);
                mark.executeUpdate();

                connection.commit();
                return true;
            } catch (SQLException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    exception.addSuppressed(rollbackError);
                }
                throw exception;
            }
        }
    }
    
}