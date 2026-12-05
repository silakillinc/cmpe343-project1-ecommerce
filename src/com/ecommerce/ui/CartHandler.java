package com.ecommerce.ui;

import java.sql.SQLException;

/**
 * Connects the product catalog to the shopping cart.
 * The catalog only knows this interface; the cart part of the
 * project writes a class that implements it.
 */
public interface CartHandler {

    /**
     * Adds a product to the logged-in customer's cart.
     *
     * @param productId id of the chosen product
     * @param quantity  how many pieces the customer wants (at least 1)
     * @return true if the product was added, false otherwise
     * @throws SQLException if the database cannot be reached
     */
    boolean addToCart(int productId, int quantity) throws SQLException;
}