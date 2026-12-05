package com.ecommerce;

import com.ecommerce.ui.CartHandler;
import com.ecommerce.ui.ProductCatalogMenu;

import java.util.Scanner;

/**
 * Temporary program to test the product catalog on its own.
 * It also acts as a fake cart: it only prints what would be added.
 * It will be removed when the group's main menu (login) is ready.
 */
public class CatalogTest implements CartHandler {

    /**
     * Fake cart method: prints the product id and quantity.
     *
     * @param productId id of the chosen product
     * @param quantity  chosen quantity
     * @return always true
     */
    public boolean addToCart(int productId, int quantity) {
        System.out.println("[TEST] addToCart(" + productId + ", " + quantity + ") was called.");
        return true;
    }

    /**
     * Opens the catalog menu with the fake cart.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        Scanner input = new Scanner(System.in);
        ProductCatalogMenu menu = new ProductCatalogMenu(input, new CatalogTest());
        menu.show();
        System.out.println("Goodbye!");
    }
}