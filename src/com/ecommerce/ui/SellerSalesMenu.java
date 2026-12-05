package com.ecommerce.ui;

import com.ecommerce.dao.SalesDAO;
import com.ecommerce.model.SaleRecord;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;
import java.util.function.Supplier;

/**
 * Shows a seller the sales history of his/her own products
 * and statistics about his/her activity.
 */
public class SellerSalesMenu {

    private static final String RESET = "\u001B[0m";
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String CYAN = "\u001B[36m";

    private static final String LINE =
            "---------------------------------------------------------------------------------------------------";

    /** Products with less stock than this are shown as a warning. */
    private static final int LOW_STOCK_LIMIT = 5;

    private final Supplier<String> readLine;
    private SalesDAO salesDAO;
    private int sellerId;

    /**
     * Creates the menu for one seller.
     *
     * @param input    the Scanner that reads the keyboard
     * @param sellerId id of the logged-in seller
     */
    public SellerSalesMenu(Scanner input, int sellerId) {
        this(input::nextLine, sellerId);
    }
        public SellerSalesMenu(Supplier<String> readLine, int sellerId) {
            this.readLine = readLine;
        this.sellerId = sellerId;
        this.salesDAO = new SalesDAO();
    }

    /**
     * Shows the menu until the user chooses 0 (back).
     */
    public void show() {
        int choice = -1;
        while (choice != 0) {
            System.out.println();
            System.out.println(CYAN + "===== MY SALES =====" + RESET);
            System.out.println("1) Sales history");
            System.out.println("2) My statistics");
            System.out.println("0) Back");
            choice = readInt("Your choice: ", 0, 2);

            try {
                if (choice == 1) {
                    showSalesHistory();
                } else if (choice == 2) {
                    showStatistics();
                }
            } catch (SQLException e) {
                System.out.println(RED + "Database error: " + e.getMessage() + RESET);
            }
        }
    }

    /**
     * Prints every sale of the seller's products as a table.
     *
     * @throws SQLException if the database cannot be reached
     */
    private void showSalesHistory() throws SQLException {
        List<SaleRecord> sales = salesDAO.getSalesHistory(sellerId);
        if (sales.isEmpty()) {
            System.out.println(YELLOW + "You have no sales yet." + RESET);
            return;
        }

        System.out.println(LINE);
        System.out.printf(CYAN + "%-8s %-17s %-26s %-18s %5s %12s %5s %13s%n" + RESET,
                "Order", "Date", "Product", "Buyer", "Qty", "Unit (TL)", "VAT%", "Total (TL)");
        System.out.println(LINE);

        double grandTotal = 0;
        for (SaleRecord s : sales) {
            System.out.printf("%-8d %-17s %-26s %-18s %5d %12.2f %5.0f " + GREEN + "%13.2f" + RESET + "%n",
                    s.getOrderId(), s.getOrderDate(), s.getProductName(), s.getBuyerName(),
                    s.getQuantity(), s.getUnitPrice(), s.getVatRate(), s.getTotalWithVat());
            grandTotal = grandTotal + s.getTotalWithVat();
        }

        System.out.println(LINE);
        System.out.printf("%d sale line(s), total " + GREEN + "%.2f TL" + RESET + " (VAT included)%n",
                sales.size(), grandTotal);
    }

    /**
     * Prints the seller's statistics.
     *
     * @throws SQLException if the database cannot be reached
     */
    private void showStatistics() throws SQLException {
        int productCount = salesDAO.countActiveProducts(sellerId);
        int orderCount = salesDAO.countOrders(sellerId);
        int itemsSold = salesDAO.countItemsSold(sellerId);
        double revenue = salesDAO.getTotalRevenue(sellerId);
        double rating = salesDAO.getAverageRating(sellerId);
        String bestSeller = salesDAO.getBestSeller(sellerId);
        List<String> lowStock = salesDAO.getLowStockProducts(sellerId, LOW_STOCK_LIMIT);

        System.out.println(CYAN + "===== MY STATISTICS =====" + RESET);
        System.out.println("Products on sale        : " + productCount);
        System.out.println("Number of orders        : " + orderCount);
        System.out.println("Total items sold        : " + itemsSold);
        System.out.printf("Revenue (VAT included)  : " + GREEN + "%.2f TL" + RESET + "%n", revenue);

        if (orderCount > 0) {
            System.out.printf("Average per order       : %.2f TL%n", revenue / orderCount);
        }

        if (rating > 0) {
            System.out.printf("Average product rating  : " + YELLOW + "%.1f / 5" + RESET + "%n", rating);
        } else {
            System.out.println("Average product rating  : no ratings yet");
        }

        if (bestSeller != null) {
            System.out.println("Best-selling product    : " + bestSeller);
        } else {
            System.out.println("Best-selling product    : no sales yet");
        }

        if (lowStock.isEmpty()) {
            System.out.println("No products with low stock.");
        } else {
            System.out.println(RED + "Products with stock below " + LOW_STOCK_LIMIT + ":" + RESET);
            for (String name : lowStock) {
                System.out.println("  - " + name);
            }
        }
    }

    /**
     * Reads a whole number between min and max, asking again on wrong input.
     *
     * @param message text shown to the user
     * @param min     smallest accepted number
     * @param max     largest accepted number
     * @return the number the user entered
     */
    private int readInt(String message, int min, int max) {
        while (true) {
            System.out.print(message);
            String text = readLine.get().trim();
            try {
                int number = Integer.parseInt(text);
                if (number >= min && number <= max) {
                    return number;
                }
                System.out.println(RED + "Please enter a number between " + min + " and " + max + "." + RESET);
            } catch (NumberFormatException e) {
                System.out.println(RED + "\"" + text + "\" is not a number, please try again." + RESET);
            }
        }
    }
}
