import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Reads and updates user accounts in MySQL.
 * Stores profile changes so users can undo them.
 */

public class UserRepository {
    /**
    * Registers a new customer with a hashed password.
    *
    * @param username the unique username
    * @param passwordHash the encoded password hash
    * @param name the customer's first name
    * @param surname the customer's last name
    * @param email the unique email address
    * @throws SQLException if the account cannot be saved
    */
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

    /**
     * Holds the account details used during login and menu selection.
     * @param userId database ID of the user
     * @param username account username
     * @param passwordHash encoded password hash used for verification
     * @param role account role used to select a menu
     * @param name first name displayed after login
     * @param surname last name displayed after login
     */

    public record LoginUser(int userId, String username, String passwordHash, String role,String name, String surname) {}

    /**
     * Looks up the account details needed to verify a login and select a role menu.
     *
     * @param username the username entered at login
     * @return the matching account, or {@code null} if the username does not exist
     * @throws SQLException if the lookup fails
     */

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

    /**
     * Updates one profile field and records its previous value in the same transaction.
     *
     * @param userId the ID of the signed-in user
     * @param field the profile field to update
     * @param input the new value entered by the user
     * @return {@code true} if the value changed, or {@code false} if it was already current
     * @throws IllegalArgumentException if the new value is invalid
     * @throws SQLException if the database operation fails
     */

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

    /**
     * Restores the previous value from the latest change that has not been undone
     * for the specified account and field.
     *
     * @param userId the ID of the signed-in user
     * @param field the profile field to restore
     * @return {@code true} if a value was restored, or {@code false} if no change was found
     * @throws SQLException if the database operation fails
     */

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

    /**
     * Lists the profile fields available for editing and undo.
     */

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