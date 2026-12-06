import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Stores shopping cart items in MySQL. */
public class ShoppingCartRepository {

        /**
     * Adds the requested quantity when the user's combined cart quantity fits the stock.
     *
     * @param userId ID of the signed-in user
     * @param productId ID of the selected product
     * @param quantity number of units to add
     * @throws IllegalStateException if the product is unavailable or stock is insufficient
     * @throws SQLException if the database operation fails
     */
        public void addProduct(int userId, int productId, int quantity) throws SQLException {
            String productSql = """
                    SELECT stock_quantity, seller_id
                    FROM products
                    WHERE product_id = ? AND is_active = TRUE
                    FOR UPDATE
                    """;
            String cartSql = """
                    SELECT quantity FROM cart_items
                    WHERE user_id = ? AND product_id = ?
                    FOR UPDATE
                    """;
            String saveSql = """
                    INSERT INTO cart_items (user_id, product_id, quantity)
                    VALUES (?, ?, ?)
                    ON DUPLICATE KEY UPDATE quantity = ?
                    """;
    
            try (Connection connection = DatabaseConnection.getConnection()) {
                connection.setAutoCommit(false);
    
                try {
                    int stock;
                    try (var product = connection.prepareStatement(productSql)) {
                        product.setInt(1, productId);
                        try (var row = product.executeQuery()) {
                            if (!row.next()) {
                                throw new IllegalStateException("Product not found or unavailable.");
                            }
                            stock = row.getInt("stock_quantity");
                            // a seller cannot buy his/her own product
                            if (row.getInt("seller_id") == userId) {
                                throw new IllegalStateException("You cannot buy your own product.");
                            }
                        }
                    }
    
                    int inCart = 0;
                    try (var cart = connection.prepareStatement(cartSql)) {
                        cart.setInt(1, userId);
                        cart.setInt(2, productId);
                        try (var row = cart.executeQuery()) {
                            if (row.next()) {
                                inCart = row.getInt("quantity");
                            }
                        }
                    }
    
                    int availableToAdd = Math.max(0, stock - inCart);
                    if (quantity <= 0 || quantity > availableToAdd) {
                        throw new IllegalStateException(
                                "You can add up to " + availableToAdd + " more unit(s).");
                    }
    
                    int newQuantity = inCart + quantity;
                    try (var save = connection.prepareStatement(saveSql)) {
                        save.setInt(1, userId);
                        save.setInt(2, productId);
                        save.setInt(3, newQuantity);
                        save.setInt(4, newQuantity);
                        save.executeUpdate();
                    }
    
                    connection.commit();
                } catch (SQLException | RuntimeException exception) {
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