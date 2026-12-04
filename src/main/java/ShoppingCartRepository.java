import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Stores shopping cart items in MySQL. */
public class ShoppingCartRepository {

    /**
     * Adds one unit of an active product to the signed-in user's cart.
     *
     * @param userId ID of the signed-in user
     * @param productId ID of the selected product
     * @return true if a unit was added, or false if the product was unavailable
     * @throws SQLException if the database operation fails
     */
    public boolean addOne(int userId, int productId) throws SQLException {
        String sql = """
                INSERT INTO cart_items (user_id, product_id, quantity)
                SELECT ?, product_id, 1
                FROM products
                WHERE product_id = ? AND is_active = TRUE AND stock_quantity > 0
                ON DUPLICATE KEY UPDATE quantity = cart_items.quantity + 1
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setInt(2, productId);
            return statement.executeUpdate() > 0;
        }
    }
        /**
     * Represents one product and its current price in a user's cart.
     *
     * @param productId product ID
     * @param name product name
     * @param quantity quantity in the cart
     * @param price current unit price before VAT
     * @param vatRate VAT rate as a percentage
     */
        public record CartLine(int productId, String name, int quantity,
            BigDecimal price, BigDecimal vatRate) {}

/**
* Loads the signed-in user's cart with current product prices.
*
* @param userId ID of the signed-in user
* @return the user's cart lines
* @throws SQLException if the query fails
*/
public List<CartLine> findCartLines(int userId) throws SQLException {
String sql = """
 SELECT p.product_id, p.name, c.quantity, p.price, p.vat_rate
 FROM cart_items c
 JOIN products p ON p.product_id = c.product_id
 WHERE c.user_id = ?
 ORDER BY p.product_id
 """;

List<CartLine> lines = new ArrayList<>();
try (Connection connection = DatabaseConnection.getConnection();
PreparedStatement statement = connection.prepareStatement(sql)) {
statement.setInt(1, userId);

try (var result = statement.executeQuery()) {
 while (result.next()) {
     lines.add(new CartLine(
             result.getInt("product_id"),
             result.getString("name"),
             result.getInt("quantity"),
             result.getBigDecimal("price"),
             result.getBigDecimal("vat_rate")
     ));
 }
}
}
return lines;
}
    /**
     * Removes all units of a product from the signed-in user's cart.
     *
     * @param userId ID of the signed-in user
     * @param productId ID of the product to remove
     * @return true if the product was removed
     * @throws SQLException if the database operation fails
     */
    public boolean removeProduct(int userId, int productId) throws SQLException {
        String sql = "DELETE FROM cart_items WHERE user_id = ? AND product_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setInt(2, productId);
            return statement.executeUpdate() > 0;
        }
    }
}