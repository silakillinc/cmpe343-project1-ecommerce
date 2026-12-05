package com.ecommerce.dao;

import com.ecommerce.db.DatabaseConnection;
import com.ecommerce.model.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs the SQL queries of the products table.
 * Every query uses PreparedStatement with ? placeholders,
 * so user input is never added to the SQL text (no SQL injection).
 */

public class ProductDAO {

    /**
     * The first part of every product list query.
     * It also reads the seller's name, the category name and the
     * average rating of each product.
     */
    private static final String SELECT_PRODUCTS =
            "SELECT p.product_id, p.seller_id, p.category_id, p.name, p.description, "
            + "p.price, p.vat_rate, p.stock_quantity, p.product_condition, "
            + "c.name AS category_name, "
            + "CONCAT(u.name, ' ', u.surname) AS seller_name, "
            + "IFNULL(AVG(r.score), 0) AS avg_rating "
            + "FROM products p "
            + "JOIN categories c ON p.category_id = c.category_id "
            + "JOIN users u ON p.seller_id = u.user_id "
            + "LEFT JOIN ratings r ON p.product_id = r.product_id ";

    /**
     * Lists all products that are on sale.
     *
     * @param sortChoice 1 = name, 2 = price, 3 = rating, 4 = stock
     * @param ascending  true for ascending, false for descending order
     * @return list of products
     * @throws SQLException if the database cannot be reached
     */
    public List<Product> getAllProducts(int sortChoice, boolean ascending) throws SQLException {
        String sql = SELECT_PRODUCTS
                + "WHERE p.is_active = TRUE "
                + "GROUP BY p.product_id "
                + getOrderBy(sortChoice, ascending);

        Connection connection = DatabaseConnection.getConnection();
        try {
            PreparedStatement ps = connection.prepareStatement(sql);
            return readProducts(ps.executeQuery());
        } finally {
            connection.close();
        }
    }

    /**
     * Finds the products whose name contains the given word.
     *
     * @param keyword    word to search for
     * @param sortChoice 1 = name, 2 = price, 3 = rating, 4 = stock
     * @param ascending  true for ascending, false for descending order
     * @return matching products (empty list if nothing matches)
     * @throws SQLException if the database cannot be reached
     */
    public List<Product> searchByName(String keyword, int sortChoice, boolean ascending)
            throws SQLException {
        String sql = SELECT_PRODUCTS
                + "WHERE p.is_active = TRUE AND p.name LIKE ? "
                + "GROUP BY p.product_id "
                + getOrderBy(sortChoice, ascending);

        Connection connection = DatabaseConnection.getConnection();
        try {
            PreparedStatement ps = connection.prepareStatement(sql);
            ps.setString(1, "%" + keyword + "%");
            return readProducts(ps.executeQuery());
        } finally {
            connection.close();
        }
    }

    /**
     * Lists the products of one category.
     *
     * @param categoryId 1 = Home and Furniture, 2 = Stationery and Office, 3 = Electronics
     * @param sortChoice 1 = name, 2 = price, 3 = rating, 4 = stock
     * @param ascending  true for ascending, false for descending order
     * @return products in that category
     * @throws SQLException if the database cannot be reached
     */
    public List<Product> getProductsByCategory(int categoryId, int sortChoice, boolean ascending)
            throws SQLException {
        String sql = SELECT_PRODUCTS
                + "WHERE p.is_active = TRUE AND p.category_id = ? "
                + "GROUP BY p.product_id "
                + getOrderBy(sortChoice, ascending);

        Connection connection = DatabaseConnection.getConnection();
        try {
            PreparedStatement ps = connection.prepareStatement(sql);
            ps.setInt(1, categoryId);
            return readProducts(ps.executeQuery());
        } finally {
            connection.close();
        }
    }

        /**
     * Lists the products of one seller (deleted products are not shown).
     *
     * @param sellerId id of the logged-in seller
     * @return the seller's active products, sorted by id
     * @throws SQLException if the database cannot be reached
     */
        public List<Product> getProductsBySeller(int sellerId) throws SQLException {
            String sql = SELECT_PRODUCTS
                    + "WHERE p.is_active = TRUE AND p.seller_id = ? "
                    + "GROUP BY p.product_id "
                    + "ORDER BY p.product_id";
    
            Connection connection = DatabaseConnection.getConnection();
            try {
                PreparedStatement ps = connection.prepareStatement(sql);
                ps.setInt(1, sellerId);
                return readProducts(ps.executeQuery());
            } finally {
                connection.close();
            }
        }
    
        /**
         * Finds one active product by its id.
         *
         * @param productId id of the product
         * @return the product, or null if there is no active product with that id
         * @throws SQLException if the database cannot be reached
         */
        public Product getProductById(int productId) throws SQLException {
            String sql = SELECT_PRODUCTS
                    + "WHERE p.is_active = TRUE AND p.product_id = ? "
                    + "GROUP BY p.product_id";
    
            Connection connection = DatabaseConnection.getConnection();
            try {
                PreparedStatement ps = connection.prepareStatement(sql);
                ps.setInt(1, productId);
                List<Product> result = readProducts(ps.executeQuery());
                if (result.isEmpty()) {
                    return null;
                }
                return result.get(0);
            } finally {
                connection.close();
            }
        }
    
        /**
         * Saves a new product to the database.
         *
         * @param product the product to save (its sellerId must be set)
         * @return true if the product was saved
         * @throws SQLException if the database cannot be reached
         */
        public boolean addProduct(Product product) throws SQLException {
            String sql = "INSERT INTO products (seller_id, category_id, name, description, "
                    + "price, vat_rate, stock_quantity, product_condition) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
    
            Connection connection = DatabaseConnection.getConnection();
            try {
                PreparedStatement ps = connection.prepareStatement(sql);
                ps.setInt(1, product.getSellerId());
                ps.setInt(2, product.getCategoryId());
                ps.setString(3, product.getName());
                ps.setString(4, product.getDescription());
                ps.setDouble(5, product.getPrice());
                ps.setDouble(6, product.getVatRate());
                ps.setInt(7, product.getStockQuantity());
                ps.setString(8, product.getCondition());
                int changed = ps.executeUpdate();
                return changed == 1;
            } finally {
                connection.close();
            }
        }
    
        /**
         * Updates a product. The WHERE part also checks seller_id, so a seller
         * can never change a product that belongs to someone else.
         *
         * @param product  product with the new values
         * @param sellerId id of the logged-in seller
         * @return true if a row was updated, false if the product is not the seller's
         * @throws SQLException if the database cannot be reached
         */
        public boolean updateProduct(Product product, int sellerId) throws SQLException {
            String sql = "UPDATE products SET category_id = ?, name = ?, description = ?, "
                    + "price = ?, vat_rate = ?, stock_quantity = ?, product_condition = ? "
                    + "WHERE product_id = ? AND seller_id = ? AND is_active = TRUE";
    
            Connection connection = DatabaseConnection.getConnection();
            try {
                PreparedStatement ps = connection.prepareStatement(sql);
                ps.setInt(1, product.getCategoryId());
                ps.setString(2, product.getName());
                ps.setString(3, product.getDescription());
                ps.setDouble(4, product.getPrice());
                ps.setDouble(5, product.getVatRate());
                ps.setInt(6, product.getStockQuantity());
                ps.setString(7, product.getCondition());
                ps.setInt(8, product.getProductId());
                ps.setInt(9, sellerId);
                int changed = ps.executeUpdate();
                return changed == 1;
            } finally {
                connection.close();
            }
        }
    
        /**
         * Deletes a product of the seller. The row is not removed, it is only
         * marked as inactive, so old orders that contain it stay correct.
         *
         * @param productId id of the product
         * @param sellerId  id of the logged-in seller
         * @return true if the product was deleted, false if it is not the seller's
         * @throws SQLException if the database cannot be reached
         */
        public boolean deleteProduct(int productId, int sellerId) throws SQLException {
            String sql = "UPDATE products SET is_active = FALSE "
                    + "WHERE product_id = ? AND seller_id = ? AND is_active = TRUE";
    
            Connection connection = DatabaseConnection.getConnection();
            try {
                PreparedStatement ps = connection.prepareStatement(sql);
                ps.setInt(1, productId);
                ps.setInt(2, sellerId);
                int changed = ps.executeUpdate();
                return changed == 1;
            } finally {
                connection.close();
            }
        }
    

    /**
     * Builds the ORDER BY part of the query.
     * A column name cannot be given with ?, so the user only chooses
     * a number and the column name comes from this fixed list.
     *
     * @param sortChoice 1 = name, 2 = price, 3 = rating, 4 = stock
     * @param ascending  true for ascending, false for descending order
     * @return the ORDER BY text, for example "ORDER BY p.price DESC, p.name"
     */
    private String getOrderBy(int sortChoice, boolean ascending) {
        String column;
        if (sortChoice == 2) {
            column = "p.price";
        } else if (sortChoice == 3) {
            column = "avg_rating";
        } else if (sortChoice == 4) {
            column = "p.stock_quantity";
        } else {
            column = "p.name";
        }

        String direction;
        if (ascending) {
            direction = "ASC";
        } else {
            direction = "DESC";
        }

        // p.name is the second sort key, so equal values are listed alphabetically
        return "ORDER BY " + column + " " + direction + ", p.name";
    }

    /**
     * Turns every row of the result into a Product object.
     *
     * @param resultSet rows returned by the query
     * @return list of products
     * @throws SQLException if a column cannot be read
     */

    private List<Product> readProducts(ResultSet resultSet) throws SQLException {
        List<Product> products = new ArrayList<>();
        while (resultSet.next()) {
            Product product = new Product();
            product.setProductId(resultSet.getInt("product_id"));
            product.setSellerId(resultSet.getInt("seller_id"));
            product.setSellerName(resultSet.getString("seller_name"));
            product.setCategoryId(resultSet.getInt("category_id"));
            product.setCategoryName(resultSet.getString("category_name"));
            product.setName(resultSet.getString("name"));
            product.setDescription(resultSet.getString("description"));
            product.setPrice(resultSet.getDouble("price"));
            product.setVatRate(resultSet.getDouble("vat_rate"));
            product.setStockQuantity(resultSet.getInt("stock_quantity"));
            product.setCondition(resultSet.getString("product_condition"));
            product.setAverageRating(resultSet.getDouble("avg_rating"));
            products.add(product);
        }
        return products;
    }
}