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
    public boolean changeAccountField(int userId, AccountField field, String input)
        throws SQLException {
    String newName = input.strip();
    if (newName.isEmpty() || newName.codePointCount(0, newName.length()) > field.maxLength) {
        throw new IllegalArgumentException(
                field.label + " must contain 1 to " + field.maxLength + " characters.");
    }
    if (field == AccountField.EMAIL && !newName.matches("[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+")) {
        throw new IllegalArgumentException("Enter an email like name@example.com.");
    }

    String readSql = "SELECT " + field.column + " FROM users WHERE user_id = ? FOR UPDATE";
    String updateSql = "UPDATE users SET " + field.column + " = ? WHERE user_id = ?";
    String historySql = """
            INSERT INTO account_changes (user_id, field_name, old_value, new_value)
            VALUES (?, ?, ?, ?)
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
                    oldName = result.getString(1);
                }

                if (oldName.equals(newName)) {
                    connection.rollback();
                    return false;
                }

                update.setString(1, newName);
                update.setInt(2, userId);
                update.executeUpdate();

                history.setInt(1, userId);
                history.setString(2, field.column);
                history.setString(3, oldName);
                history.setString(4, newName);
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
    public boolean undoLastAccountChange(int userId, AccountField field) throws SQLException {
        String lockSql = "SELECT user_id FROM users WHERE user_id = ? FOR UPDATE";
        String findSql = """
                SELECT change_id, old_value
                FROM account_changes
                WHERE user_id = ? AND field_name = ? AND is_undone = FALSE
                ORDER BY change_id DESC
                LIMIT 1
                FOR UPDATE
                """;
        String restoreSql = "UPDATE users SET " + field.column + " = ? WHERE user_id = ?";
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
                find.setString(2, field.column);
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
    public enum AccountField {
        FIRST_NAME("name", "First name", 50),
        LAST_NAME("surname", "Last name", 50),
        EMAIL("email", "Email", 100);
    
        private final String column;
        private final int maxLength;
        public final String label;
    
        AccountField(String column, String label, int maxLength) {
            this.column = column;
            this.label = label;
            this.maxLength = maxLength;
        }
    }
    
}