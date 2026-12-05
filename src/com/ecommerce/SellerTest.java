package com.ecommerce;

import com.ecommerce.ui.SellerProductMenu;

import java.util.Scanner;

/**
 * Temporary program to test the seller menu as the user "sell" (id 2).
 */
public class SellerTest {

    /**
     * Opens the seller product menu.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        Scanner input = new Scanner(System.in);
        new SellerProductMenu(input, 2).show();
    }
}