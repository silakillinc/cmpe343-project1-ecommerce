import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Completes cash-on-delivery orders in a single database transaction. */
public class CheckoutService {

    /**
     * Places an order using current prices and stock from MySQL.
     *
     * @param userId ID of the signed-in buyer
     * @return ID of the completed order
     * @throws IllegalStateException if the cart is empty or a product is unavailable
     * @throws SQLException if the database operation fails
     * @param couponCode coupon code, or an empty string for checkout without a coupon
     */
    public int checkout(int userId, String couponCode) throws SQLException {
        String cartSql = """
                SELECT p.product_id, p.name, p.price, p.vat_rate,
                       p.stock_quantity, p.is_active, c.quantity
                FROM cart_items c
                JOIN products p ON p.product_id = c.product_id
                WHERE c.user_id = ?
                ORDER BY p.product_id
                FOR UPDATE
                """;
        String orderSql = """
                INSERT INTO orders (customer_id, coupon_id, subtotal, vat_total,
                            shipping_fee, discount, total)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        String itemSql = """
                INSERT INTO order_items (order_id, product_id, quantity, unit_price, vat_rate)
                VALUES (?, ?, ?, ?, ?)
                """;
        String stockSql = """
                UPDATE products SET stock_quantity = stock_quantity - ?
                WHERE product_id = ?
                """;
        String clearCartSql = "DELETE FROM cart_items WHERE user_id = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                var lines = new ArrayList<ShoppingCartRepository.CartLine>();
                try (var cart = connection.prepareStatement(cartSql)) {
                    cart.setInt(1, userId);
                    try (var rows = cart.executeQuery()) {
                        while (rows.next()) {
                            String name = rows.getString("name");
                            int quantity = rows.getInt("quantity");

                            if (!rows.getBoolean("is_active")) {
                                throw new IllegalStateException(name + " is no longer available.");
                            }
                            if (quantity > rows.getInt("stock_quantity")) {
                                throw new IllegalStateException("Not enough stock for " + name + ".");
                            }

                            lines.add(new ShoppingCartRepository.CartLine(
                                    rows.getInt("product_id"), name, quantity,
                                    rows.getBigDecimal("price"), rows.getBigDecimal("vat_rate")
                            ));
                        }
                    }
                }

                if (lines.isEmpty()) {
                    throw new IllegalStateException("Your cart is empty.");
                }

                CartPricing.Totals totals = CartPricing.calculate(lines);
                        AppliedCoupon coupon = couponCode.isBlank()
                ? null
                : findCoupon(connection, userId, couponCode.strip(), totals.subtotal());
        BigDecimal discount = coupon == null ? BigDecimal.ZERO : coupon.discount();
                int orderId;

                try (var order = connection.prepareStatement(orderSql, Statement.RETURN_GENERATED_KEYS)) {
                    order.setInt(1, userId);
                    if (coupon == null) {
                        order.setNull(2, java.sql.Types.INTEGER);
                    } else {
                        order.setInt(2, coupon.id());
                    }
                    order.setBigDecimal(3, totals.subtotal());
                    order.setBigDecimal(4, totals.vat());
                    order.setBigDecimal(5, totals.shipping());
                    order.setBigDecimal(6, discount);
                    order.setBigDecimal(7, totals.totalBeforeCoupon().subtract(discount));
                    order.executeUpdate();

                    try (var keys = order.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("The order ID could not be read.");
                        }
                        orderId = keys.getInt(1);
                    }
                }

                try (var item = connection.prepareStatement(itemSql);
                     var stock = connection.prepareStatement(stockSql)) {
                    for (var line : lines) {
                        item.setInt(1, orderId);
                        item.setInt(2, line.productId());
                        item.setInt(3, line.quantity());
                        item.setBigDecimal(4, line.price());
                        item.setBigDecimal(5, line.vatRate());
                        item.executeUpdate();

                        stock.setInt(1, line.quantity());
                        stock.setInt(2, line.productId());
                        stock.executeUpdate();
                    }
                }

                try (var clearCart = connection.prepareStatement(clearCartSql)) {
                    clearCart.setInt(1, userId);
                    clearCart.executeUpdate();
                }
                
                if (coupon != null) {
                    try (var markUsed = connection.prepareStatement(
                            "UPDATE coupons SET is_used = TRUE WHERE coupon_id = ?")) {
                        markUsed.setInt(1, coupon.id());
                        markUsed.executeUpdate();
                    }
                }

                connection.commit();
                return orderId;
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
        /** Coupon locked for use in the current checkout transaction. */
        private record AppliedCoupon(int id, BigDecimal discount) {}

        /**
         * Locks and validates a coupon, then calculates its discount.
         *
         * @param connection active checkout transaction
         * @param userId ID of the signed-in buyer
         * @param code coupon code supplied by the buyer
         * @param subtotal cart subtotal before VAT
         * @return the coupon ID and discount amount
         * @throws SQLException if the query fails
         * @throws IllegalStateException if the coupon cannot be applied
         */
        private AppliedCoupon findCoupon(Connection connection, int userId,
                                         String code, BigDecimal subtotal)
                throws SQLException {
            String sql = """
                    SELECT coupon_id, discount_type, discount_value, min_cart_total, is_used
                    FROM coupons
                    WHERE user_id = ? AND code = ?
                    FOR UPDATE
                    """;
    
            try (var statement = connection.prepareStatement(sql)) {
                statement.setInt(1, userId);
                statement.setString(2, code);
    
                try (var row = statement.executeQuery()) {
                    if (!row.next() || row.getBoolean("is_used")) {
                        throw new IllegalStateException("Coupon is unavailable or already used.");
                    }
                    if (subtotal.compareTo(row.getBigDecimal("min_cart_total")) < 0) {
                        throw new IllegalStateException("Cart subtotal is below the coupon minimum.");
                    }
    
                    BigDecimal value = row.getBigDecimal("discount_value");
                    BigDecimal discount = "PERCENT".equals(row.getString("discount_type"))
                            ? subtotal.multiply(value).movePointLeft(2)
                            : value;
    
                    return new AppliedCoupon(
                            row.getInt("coupon_id"),
                            discount.min(subtotal).setScale(2, RoundingMode.HALF_UP)
                    );
                }
            }
        }
            /**
     * Represents one order in the buyer's history.
     *
     * @param id order ID
     * @param createdAt order date and time
     * @param total amount after any coupon discount
     * @param status order status
     */
    public record OrderSummary(int id, String createdAt, BigDecimal total, String status) {}

    /**
     * Lists the signed-in buyer's orders, newest first.
     *
     * @param userId ID of the signed-in buyer
     * @return the buyer's order summaries
     * @throws SQLException if the query fails
     */
    public List<OrderSummary> findOrders(int userId) throws SQLException {
        String sql = """
                SELECT order_id, created_at, total, status
                FROM orders
                WHERE customer_id = ?
                ORDER BY order_id DESC
                """;

        List<OrderSummary> orders = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);

            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    orders.add(new OrderSummary(
                            rows.getInt("order_id"),
                            rows.getString("created_at"),
                            rows.getBigDecimal("total"),
                            rows.getString("status")
                    ));
                }
            }
        }
        return orders;
    }
}