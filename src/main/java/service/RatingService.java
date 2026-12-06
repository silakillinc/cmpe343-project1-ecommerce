package service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Handles product ratings and average rating calculations.
 */

public class RatingService {

    private static final String RESET = "\u001B[0m";
    private static final String RED = "\u001B[31m";

    private final Connection connection;

    /**
     * Creates a rating service.
     *
     * @param connection the database connection
     */

    public RatingService(Connection connection) {
        this.connection = connection;
    }

    /**
     * Checks whether a user has purchased a product.
     *
     * @param userId the ID of the user
     * @param productId the ID of the product
     * @return true if the product has been purchased
     * @throws SQLException if a database error occurs
     */

    public boolean hasPurchasedProduct(int userId, int productId)
        throws SQLException {

        String sql = "SELECT 1 FROM orders o "
                + "JOIN order_items oi ON o.order_id = oi.order_id "
                + "WHERE o.customer_id = ? "
                + "AND oi.product_id = ? "
                + "AND o.status = 'DELIVERED' "
                + "LIMIT 1 ";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);
            statement.setInt(2, productId);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    /**
     * Checks whether a user has already rated a product.
     *
     * @param userId the ID of the user
     * @param productId the ID of the product
     * @return true if a rating already exists
     * @throws SQLException if a database error occurs
     */

    private boolean hasAlreadyRated(int userId, int productId)
        throws SQLException {

        String sql = "SELECT rating_id FROM ratings "
                + "WHERE user_id = ? AND product_id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);
            statement.setInt(2, productId);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    /**
     * Allows a user to rate a purchased product.
     *
     * @param userId the ID of the user
     * @param productId the ID of the product
     * @param score the rating score between 1 and 5
     * @param comment the users comment
     * @return true if the rating is successfully submitted
     * @throws SQLException if a database error occurs
     */

    public boolean rateProduct(int userId, int productId, int score, String comment)
        throws SQLException {

        if (score < 1 || score > 5) {
            System.out.println(RED + "[ERROR] Rating must be between 1 and 5." + RESET);
            return false;
        }

        if (!hasPurchasedProduct(userId, productId)) {
            System.out.println(RED + "[ERROR] You can only rate purchased products." + RESET);
            return false;
        }

        if (hasAlreadyRated(userId, productId)) {
            System.out.println(RED + "[ERROR] You have already rated this product." + RESET);
            return false;
        }

        String sql = "INSERT INTO ratings " + "(product_id, user_id, score, comment) " + "VALUES (?, ?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, productId);
            statement.setInt(2, userId);
            statement.setInt(3, score);
            statement.setString(4, comment);

            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Calculates the average rating of a product.
     *
     * @param productId the ID of the product
     * @return the average rating or zero if no ratings exist
     * @throws SQLException if a database error occurs
     */

    public double getAverageRating(int productId)
        throws SQLException {

        String sql = "SELECT COALESCE(AVG(score), 0) " + "AS average_rating FROM ratings " + "WHERE product_id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, productId);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return result.getDouble("average_rating");
                }

                return 0.0;
            }
        }
    }
}
