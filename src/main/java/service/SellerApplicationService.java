package service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Handles seller applications submitted by customers.
 */
public class SellerApplicationService {
    private final Connection connection;

    /**
     * Creates a seller application service.
     *
     * @param connection the database connection
     */
    public SellerApplicationService(Connection connection) {
        this.connection = connection;
    }

    /**
     * Allows a customer to apply to become a seller.
     *
     * @param userId the ID of the customer
     * @return true if the application is successful
     * @throws SQLException if a database error occurs
     */

    public boolean applyForSeller(int userId) throws SQLException {

        String sql = "UPDATE users "
                + "SET seller_status = 'PENDING' "
                + "WHERE user_id = ? "
                + "AND role = 'CUSTOMER' "
                + "AND seller_status = 'NONE' ";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);

            return statement.executeUpdate() == 1;
        }
    }
}