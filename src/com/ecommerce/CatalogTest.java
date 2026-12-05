package com.ecommerce;

import com.ecommerce.ui.ProductCatalogMenu;

import java.util.Scanner;

/**
 * Temporary program to test the product catalog on its own.
 * It will be removed when the group's main menu (login) is ready.
 */
public class CatalogTest {

    /**
     * Opens the catalog menu.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        Scanner input = new Scanner(System.in);
        ProductCatalogMenu menu = new ProductCatalogMenu(input);
        menu.show();
        System.out.println("Görüşmek üzere!");
    }
}