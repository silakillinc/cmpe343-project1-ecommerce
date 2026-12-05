package com.ecommerce;

import com.ecommerce.ui.SellerSalesMenu;

import java.util.Scanner;

/**
 * Temporary program to test the sales menu as the user "sell" (id 2).
 */
public class SalesTest {

    /**
     * Opens the seller sales menu.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        Scanner input = new Scanner(System.in);
        new SellerSalesMenu(input, 2).show();
    }
}
