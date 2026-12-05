package com.ecommerce.dao;

import com.ecommerce.db.DatabaseConnection;
import com.ecommerce.model.SaleRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads the sales history and the statistics of a seller
 * from the orders, order_items and products tables.
 */
public class SalesDAO {

    /**
     * Lists every sale of the seller's products, newest first.
     *
     * @param sellerId id of the logged-in seller
     * @return list of sales (empty if nothing was sold)
     * @throws SQLException if the database cannot be reached
     */
    public List<SaleRecord> getSalesHistory(int sellerId) throws SQLException {
        String sql = "SELECT o.order_id, DATE_FORMAT(o.created_at, '%d.%m.%Y %H:%i') AS order_date, "
                + "p.name AS product_name, CONCAT(u.name, ' ', u.surname) AS buyer_name, "
                + "oi.quantity, oi.unit_price, oi.vat_rate "
                + "FROM order_items oi "
                + "JOIN orders o ON oi.order_id = o.order_id "
                + "JOIN products p ON oi.product_id = p.product_id "
                + "JOIN users u ON o.customer_id = u.user_id "
                + "WHERE p.seller_id = ? "
                + "ORDER BY o.created_at DESC, o.order_id DESC";

        Connection connection = DatabaseConnection.getConnection();
        try {
            PreparedStatement ps = connection.prepareStatement(sql);
            ps.setInt(1, sellerId);
            ResultSet rs = ps.executeQuery();

            List<SaleRecord> sales = new ArrayList<>();
            while (rs.next()) {
                SaleRecord sale = new SaleRecord(
                        rs.getInt("order_id"),
                        rs.getString("order_date"),
                        rs.getString("product_name"),
                        rs.getString("buyer_name"),
                        rs.getInt("quantity"),
                        rs.getDouble("unit_price"),
                        rs.getDouble("vat_rate"));
                sales.add(sale);
            }
            return sales;
        } finally {
            connection.close();
        }
    }

    /**
     * Counts the seller's products that are on sale.
     *
     * @param sellerId id of the seller
     * @return number of active products
     * @throws SQLException if the database cannot be reached
     */
    public int countActiveProducts(int sellerId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM products WHERE seller_id = ? AND is_active = TRUE";
        return readOneInt(sql, sellerId);
    }

    /**
     * Counts how many different orders contain the seller's products.
     *
     * @param sellerId id of the seller
     * @return number of orders
     * @throws SQLException if the database cannot be reached
     */
    public int countOrders(int sellerId) throws SQLException {
        String sql = "SELECT COUNT(DISTINCT oi.order_id) FROM order_items oi "
                + "JOIN products p ON oi.product_id = p.product_id WHERE p.seller_id = ?";
        return readOneInt(sql, sellerId);
    }

    /**
     * Returns the total number of items the seller has sold.
     *
     * @param sellerId id of the seller
     * @return total quantity sold
     * @throws SQLException if the database cannot be reached
     */
    public int countItemsSold(int sellerId) throws SQLException {
        String sql = "SELECT IFNULL(SUM(oi.quantity), 0) FROM order_items oi "
                + "JOIN products p ON oi.product_id = p.product_id WHERE p.seller_id = ?";
        return readOneInt(sql, sellerId);
    }

    /**
     * Returns the seller's total revenue including VAT.
     *
     * @param sellerId id of the seller
     * @return total revenue in TL
     * @throws SQLException if the database cannot be reached
     */
    public double getTotalRevenue(int sellerId) throws SQLException {
        String sql = "SELECT IFNULL(SUM(oi.quantity * oi.unit_price * (1 + oi.vat_rate / 100)), 0) "
                + "FROM order_items oi "
                + "JOIN products p ON oi.product_id = p.product_id WHERE p.seller_id = ?";

        Connection connection = DatabaseConnection.getConnection();
        try {
            PreparedStatement ps = connection.prepareStatement(sql);
            ps.setInt(1, sellerId);
            ResultSet rs = ps.executeQuery();
            rs.next();
            return rs.getDouble(1);
        } finally {
            connection.close();
        }
    }

    /**
     * Returns the average rating of all the seller's products.
     *
     * @param sellerId id of the seller
     * @return average rating, 0 if no product has been rated
     * @throws SQLException if the database cannot be reached
     */
    public double getAverageRating(int sellerId) throws SQLException {
        String sql = "SELECT IFNULL(AVG(r.score), 0) FROM ratings r "
                + "JOIN products p ON r.product_id = p.product_id WHERE p.seller_id = ?";

        Connection connection = DatabaseConnection.getConnection();
        try {
            PreparedStatement ps = connection.prepareStatement(sql);
            ps.setInt(1, sellerId);
            ResultSet rs = ps.executeQuery();
            rs.next();
            return rs.getDouble(1);
        } finally {
            connection.close();
        }
    }

    /**
     * Finds the seller's best-selling product.
     *
     * @param sellerId id of the seller
     * @return text like "Kablosuz Mouse (2 sold)", or null if nothing was sold
     * @throws SQLException if the database cannot be reached
     */
    public String getBestSeller(int sellerId) throws SQLException {
        String sql = "SELECT p.name, SUM(oi.quantity) AS total FROM order_items oi "
                + "JOIN products p ON oi.product_id = p.product_id "
                + "WHERE p.seller_id = ? "
                + "GROUP BY p.product_id ORDER BY total DESC, p.name LIMIT 1";

        Connection connection = DatabaseConnection.getConnection();
        try {
            PreparedStatement ps = connection.prepareStatement(sql);
            ps.setInt(1, sellerId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getString("name") + " (" + rs.getInt("total") + " sold)";
            }
            return null;
        } finally {
            connection.close();
        }
    }

    /**
     * Lists the names of the seller's products whose stock is low.
     *
     * @param sellerId id of the seller
     * @param limit    products with stock below this number are listed
     * @return names and stock of the low-stock products
     * @throws SQLException if the database cannot be reached
     */
    public List<String> getLowStockProducts(int sellerId, int limit) throws SQLException {
        String sql = "SELECT name, stock_quantity FROM products "
                + "WHERE seller_id = ? AND is_active = TRUE AND stock_quantity < ? "
                + "ORDER BY stock_quantity";

        Connection connection = DatabaseConnection.getConnection();
        try {
            PreparedStatement ps = connection.prepareStatement(sql);
            ps.setInt(1, sellerId);
            ps.setInt(2, limit);
            ResultSet rs = ps.executeQuery();

            List<String> names = new ArrayList<>();
            while (rs.next()) {
                names.add(rs.getString("name") + " (stock: " + rs.getInt("stock_quantity") + ")");
            }
            return names;
        } finally {
            connection.close();
        }
    }

    /**
     * Runs a query that returns a single whole number.
     *
     * @param sql      query with one ? for the seller id
     * @param sellerId id of the seller
     * @return the number in the first column of the first row
     * @throws SQLException if the database cannot be reached
     */
    private int readOneInt(String sql, int sellerId) throws SQLException {
        Connection connection = DatabaseConnection.getConnection();
        try {
            PreparedStatement ps = connection.prepareStatement(sql);
            ps.setInt(1, sellerId);
            ResultSet rs = ps.executeQuery();
            rs.next();
            return rs.getInt(1);
        } finally {
            connection.close();
        }
    }
}
