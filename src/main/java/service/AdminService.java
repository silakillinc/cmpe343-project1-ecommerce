package service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Handles administrative operations in the application.
 */

public class AdminService {

    private static final String RESET = "\u001B[0m";
    private static final String RED = "\u001B[31m";
    private static final String YELLOW = "\u001B[33m";
    private static final String CYAN = "\u001B[36m";

    private final Connection connection;

    /**
     * Creates an admin service.
     *
     * @param connection the database connection
     */

    public AdminService(Connection connection) {
        this.connection = connection;
    }

    /**
     * Checks whether the user is an administrator.
     *
     * @param adminId the ID of the administrator
     * @return true if the user is an admin
     * @throws SQLException if a database error occurs
     */
    private boolean isAdmin(int adminId) throws SQLException {

        String sql = "SELECT user_id FROM users "
                + "WHERE user_id = ? AND role = 'ADMIN'";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, adminId);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    /**
     * Displays all pending seller applications.
     *
     * @param adminId the ID of the administrator
     * @throws SQLException if a database error occurs
     */

    public void viewPendingApplications(int adminId)
            throws SQLException {

        if (!isAdmin(adminId)) {
            System.out.println(RED + "[ERROR] Access denied." + RESET);
            return;
        }

        String sql = "SELECT user_id, username, name, surname "
                + "FROM users "
                + "WHERE role = 'CUSTOMER' "
                + "AND seller_status = 'PENDING'";

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            System.out.println(CYAN + "=== Pending Seller Applications ===" + RESET);

            boolean found = false;

            while (result.next()) {

                found = true;

                System.out.println(
                        result.getInt("user_id") + " | "
                                + result.getString("username") + " | "
                                + result.getString("name") + " "
                                + result.getString("surname")
                );
            }

            if (!found) {
                System.out.println(YELLOW + "No pending applications." + RESET);

            }
        }
    }

    /**
     * Approves a pending seller application.
     *
     * @param adminId the ID of the administrator
     * @param userId the ID of the applicant
     * @return true if the application is approved
     * @throws SQLException if a database error occurs
     */

    public boolean approveSeller(int adminId, int userId)
            throws SQLException {

        return processApplication(adminId, userId, true);
    }

    /**
     * Rejects a pending seller application.
     *
     * @param adminId the ID of the administrator
     * @param userId the ID of the applicant
     * @return true if the application is rejected
     * @throws SQLException if a database error occurs
     */

    public boolean rejectSeller(int adminId, int userId)
            throws SQLException {

        return processApplication(adminId, userId, false);
    }

    /**
     * Processes a pending seller application and records
     * the administrative action.
     *
     * @param adminId the ID of the administrator
     * @param userId the ID of the applicant
     * @param approve true to approve, false to reject
     * @return true if the operation is successful
     * @throws SQLException if a database error occurs
     */

    private boolean processApplication(
            int adminId, int userId, boolean approve)
            throws SQLException {

        if (!isAdmin(adminId)) {
            return false;
        }

        String newRole = approve ? "SELLER" : "CUSTOMER";
        String newStatus = approve ? "APPROVED" : "REJECTED";
        String actionType = approve
                ? "APPROVE_SELLER" : "REJECT_SELLER";

        String insertSql = "INSERT INTO admin_actions "
                + "(admin_id, action_type, target_user_id, "
                + "old_role, old_status) "
                + "SELECT ?, ?, user_id, role, seller_status "
                + "FROM users WHERE  user_id = ? "
                + "AND role = 'CUSTOMER' "
                + "AND seller_status = 'PENDING'";

        String updateSql = "UPDATE users "
                + "SET role = ?, seller_status = ? "
                + "WHERE user_id = ? "
                + "AND role = 'CUSTOMER' "
                + "AND seller_status = 'PENDING'";

        if (!connection.getAutoCommit()) {
            throw new SQLException(
                    "An existing transaction is active.");
        }

        connection.setAutoCommit(false);

        try (PreparedStatement insertStatement =
                     connection.prepareStatement(insertSql);
             PreparedStatement updateStatement =
                     connection.prepareStatement(updateSql)) {

            insertStatement.setInt(1, adminId);
            insertStatement.setString(2, actionType);
            insertStatement.setInt(3, userId);

            if (insertStatement.executeUpdate() != 1) {
                connection.rollback();
                return false;
            }

            updateStatement.setString(1, newRole);
            updateStatement.setString(2, newStatus);
            updateStatement.setInt(3, userId);

            if (updateStatement.executeUpdate() != 1) {
                connection.rollback();
                return false;
            }

            connection.commit();
            return true;

        } catch (SQLException e) {

            connection.rollback();
            throw e;

        } finally {

            connection.setAutoCommit(true);
        }
    }


    /**
     * Undoes the last administrative action performed
     * by the specified administrator
     *
     * @param adminId the ID of the administrator
     * @return true if the action is successfully undone
     * @throws SQLException if a database error occurs
     */

    public boolean undoLastAction(int adminId)
            throws SQLException {

        if (!isAdmin(adminId)) {
            return false;
        }

        String selectSql = "SELECT action_id, target_user_id, "
                + "old_role, old_status, action_type "
                + "FROM admin_actions "
                + "WHERE admin_id = ? AND is_undone = FALSE "
                + "ORDER BY action_id DESC LIMIT 1 FOR UPDATE";

        String updateUserSql = "UPDATE users "
                + "SET role = ?, seller_status = ? "
                + "WHERE user_id = ? "
                + "AND role = ? AND seller_status = ?";

        String updateActionSql = "UPDATE admin_actions "
                + "SET is_undone = TRUE "
                + "WHERE action_id = ? AND is_undone = FALSE";

        if (!connection.getAutoCommit()) {
            throw new SQLException(
                    "An existing transaction is active.");

        }

        connection.setAutoCommit(false);

        try (PreparedStatement selectStatement =
                     connection.prepareStatement(selectSql);
             PreparedStatement updateUserStatement =
                     connection.prepareStatement(updateUserSql);
             PreparedStatement updateActionStatement =
                     connection.prepareStatement(updateActionSql)) {

            selectStatement.setInt(1, adminId);

            int actionId;
            int userId;
            String oldRole;
            String oldStatus;
            String actionType;

            try (ResultSet result =
                         selectStatement.executeQuery()) {

                if (!result.next()) {
                    connection.rollback();
                    return false;
                }

                actionId = result.getInt("action_id");
                userId = result.getInt("target_user_id");
                oldRole = result.getString("old_role");
                oldStatus = result.getString("old_status");
                actionType = result.getString("action_type");
            }

            boolean approved =
                    actionType.equals("APPROVE_SELLER");

            updateUserStatement.setString(1, oldRole);
            updateUserStatement.setString(2, oldStatus);
            updateUserStatement.setInt(3, userId);
            updateUserStatement.setString(4, approved ? "SELLER" : "CUSTOMER");
            updateUserStatement.setString(5, approved ? "APPROVED" : "REJECTED");

            if (updateUserStatement.executeUpdate() != 1) {
                connection.rollback();
                return false;
            }

            updateActionStatement.setInt(1, actionId);

            if (updateActionStatement.executeUpdate() != 1) {
                connection.rollback();
                return false;
            }

            connection.commit();
            return true;

        } catch (SQLException e) {

            connection.rollback();
            throw e;

        } finally {

            connection.setAutoCommit(true);
        }
    }
/**
 * Displays all registered users in the system.
 *
 * @param adminId the ID of the administrator
 * @throws SQLException if a database error occurs
 */

public void viewAllUsers(int adminId)
    throws SQLException {

    if (!isAdmin(adminId)) {
        System.out.println(RED + "[ERROR] Access denied." + RESET);
        return;
    }

    String sql = "SELECT user_id, username, name, "
            + "surname, email, role, seller_status "
            + "FROM users ORDER BY user_id";

    try (PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet result = statement.executeQuery()) {

        System.out.println(CYAN + "=== All Users ===" + RESET);

        while (result.next()) {

            System.out.println(
                    result.getInt("user_id") + " | "
                            + result.getString("username") + " | "
                            + result.getString("name") + " | "
                            + result.getString("surname") + " | "
                            + result.getString("email") + " | "
                            + result.getString("role") + " | "
                            + result.getString("seller_status")
            );
        }
    }
}
/**
 * Displays all product in the system.
 *
 * @param adminId the ID of the administrator
 * @throws SQLException if a database error occurs
 */

public void viewAllProducts(int adminId)
    throws SQLException {

    if (!isAdmin(adminId)) {
        System.out.println(RED + "[ERROR] Access denied." + RESET);
        return;
    }

    String sql = "SELECT p.product_id, p.name, "
            + "p.price, p.stock_quantity, "
            + "p.product_condition, p.is_active, "
            + "u.username AS seller_name "
            + "FROM products p "
            + "JOIN users u ON p.seller_id = u.user_id "
            + "ORDER BY p.product_id";

    try (PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet result = statement.executeQuery()) {

        System.out.println(CYAN + "=== All Products ===" + RESET);

        while (result.next()) {

            System.out.println(
                    result.getInt("product_id") + " | "
                            + result.getString("name") + " | "
                            + result.getBigDecimal("price") + " TL | "
                            + "Stock: "
                            + result.getInt("stock_quantity") + " | "
                            + result.getString("product_condition") + " | "
                            + "Seller: "
                            + result.getString("seller_name") + " | "
                            + "Active: "
                            + result.getBoolean("is_active")
            );
        }
    }
}

/**
 * Displays general statistics about the system.
 *
 * @param adminId the ID of the administrator
 * @throws SQLException if a database error occurs
 */

public void viewStatistics(int adminId)
    throws SQLException {

    if (!isAdmin(adminId)) {
        System.out.println(RED + "[ERROR] Access denied." + RESET);
        return;
    }

    String sql = "SELECT "
            + "(SELECT COUNT(*) FROM users) AS total_users, "
            + "(SELECT COUNT(*) FROM users "
            + "WHERE role = 'CUSTOMER') AS total_customers, "
            + "(SELECT COUNT(*) FROM users "
            + "WHERE role = 'SELLER') AS total_sellers, "
            + "(SELECT COUNT(*) FROM users "
            + "WHERE role = 'ADMIN') AS total_admins, "
            + "(SELECT COUNT(*) FROM users "
            + "WHERE seller_status = 'PENDING') "
            + " AS pending_applications, "
            + "(SELECT COUNT(*) FROM products) "
            + "AS total_products, "
            + "(SELECT COUNT(*) FROM products "
            + "WHERE is_active = TRUE) AS active_products, "
            + "(SELECT COUNT(*) FROM orders) AS total_orders, "
            + "(SELECT COUNT(*) FROM ratings) AS total_ratings, "
            + "(SELECT COALESCE(SUM(total), 0) FROM orders) "
            + "AS total_revenue";

    try (PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet result = statement.executeQuery()) {

        if (result.next()) {

            System.out.println(CYAN + "=== System Statistics ===" + RESET);

            System.out.println("Total users: " + result.getInt("total_users"));

            System.out.println("Total customers: " + result.getInt("total_customers"));

            System.out.println("Total sellers: " + result.getInt("total_sellers"));

            System.out.println("Total admins: " + result.getInt("total_admins"));

            System.out.println("Pending applications: " + result.getInt("pending_applications"));

            System.out.println("Total products: " + result.getInt("total_products"));

            System.out.println("Active products: " + result.getInt("active_products"));

            System.out.println("Total orders: " + result.getInt("total_orders"));

            System.out.println("Total ratings: " + result.getInt("total_ratings"));

            System.out.println("Total revenue: " + result.getBigDecimal("total_revenue") + " TL ");
        }
    }
}

}