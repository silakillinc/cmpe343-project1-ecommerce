package com.ecommerce.ui;

import com.ecommerce.dao.ProductDAO;
import com.ecommerce.model.Product;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;
import java.util.function.Supplier;

/**
 * Menu for browsing the products: list all, search by name,
 * list by category, and sort in ascending or descending order.
 * Wrong inputs print a red message and the question is asked again.
 */
public class ProductCatalogMenu {

    // ANSI color codes: the terminal changes the text color when it sees them
    private static final String RESET = "\u001B[0m";
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String CYAN = "\u001B[36m";

    private static final String LINE =
            "------------------------------------------------------------------------------------------------------------";

    private final Supplier<String> readLine;
    private ProductDAO productDAO;

    /** The cart to add products to; null means the user cannot add to a cart. */
    private CartHandler cartHandler;

        /**
     * Creates a catalog menu for browsing products.
     *
     * @param input scanner used to read keyboard input
     */
    public ProductCatalogMenu(Scanner input) {
        this(input, null);
    }

    /**
     * Creates the menu without a cart (for example for sellers and admins).
     *
     * @param input the Scanner that reads the keyboard
     */
    public ProductCatalogMenu(Scanner input, CartHandler cartHandler) {
        this(input::nextLine, cartHandler);
    }
    
    /**
     * Creates a catalog menu with the application's line reader.
     *
     * @param readLine reads one line of input
     * @param cartHandler adds the selected product to the cart
     */
    public ProductCatalogMenu(Supplier<String> readLine, CartHandler cartHandler) {
        this.readLine = readLine;
        this.productDAO = new ProductDAO();
        this.cartHandler = cartHandler;
    }

    /**
     * Shows the catalog menu until the user chooses 0 (back).
     */
    public void show() {
        int choice = -1;
        while (choice != 0) {
            System.out.println();
            System.out.println(CYAN + "===== PRODUCT CATALOG =====" + RESET);
            System.out.println("1) List all products");
            System.out.println("2) Search by name");
            System.out.println("3) List by category");
            System.out.println("0) Back");
            choice = readInt("Your choice: ", 0, 3);

            try {
                switch (choice) {
                    case 1:
                        listAllProducts();
                        break;
                    case 2:
                        searchProducts();
                        break;
                    case 3:
                        listProductsByCategory();
                        break;
                    default:
                        break;
                }
            } catch (SQLException e) {
                System.out.println(RED + "Database error: " + e.getMessage() + RESET);
                System.out.println(RED + "Please make sure the MySQL server is running." + RESET);
            }
        }
    }

    /**
     * Lists every product in the order the user chooses.
     *
     * @throws SQLException if the database cannot be reached
     */
    private void listAllProducts() throws SQLException {
        int sortChoice = askSortField();
        boolean ascending = askAscending();
        List<Product> products = productDAO.getAllProducts(sortChoice, ascending);
        printProducts(products);
        askAddToCart(products);
    }

    /**
     * Asks for a word and lists the products whose name contains it.
     *
     * @throws SQLException if the database cannot be reached
     */
    private void searchProducts() throws SQLException {
        String keyword = "";
        while (keyword.isEmpty()) {
            System.out.print("Search word: ");
            keyword = readLine.get().trim();
            if (keyword.isEmpty()) {
                System.out.println(RED + "Search word cannot be empty, please try again." + RESET);
            }
        }

        int sortChoice = askSortField();
        boolean ascending = askAscending();
        List<Product> products = productDAO.searchByName(keyword, sortChoice, ascending);

        if (products.isEmpty()) {
            System.out.println(YELLOW + "No product matches \"" + keyword + "\"." + RESET);
        } else {
            printProducts(products);
            askAddToCart(products);
        }
    }

    /**
     * Asks for a category and lists its products.
     *
     * @throws SQLException if the database cannot be reached
     */
    private void listProductsByCategory() throws SQLException {
        System.out.println("1) Home and Furniture");
        System.out.println("2) Stationery and Office");
        System.out.println("3) Electronics");
        int categoryId = readInt("Category: ", 1, 3);

        int sortChoice = askSortField();
        boolean ascending = askAscending();
        List<Product> products = productDAO.getProductsByCategory(categoryId, sortChoice, ascending);
        printProducts(products);
        askAddToCart(products);
    }

    /**
     * Lets the customer pick a product from the list just shown
     * and enter a quantity, then sends them to the cart.
     * Does nothing if there is no cart or the list is empty.
     *
     * @param products the products that were just printed
     * @throws SQLException if the cart cannot reach the database
     */
    private void askAddToCart(List<Product> products) throws SQLException {
        if (cartHandler == null || products.isEmpty()) {
            return;
        }

        while (true) {
            int productId = readInt("Enter product ID to add to cart (0 to skip): ", 0, Integer.MAX_VALUE);
            if (productId == 0) {
                return;
            }

            // look for the product in the list that was shown
            Product chosen = null;
            for (Product p : products) {
                if (p.getProductId() == productId) {
                    chosen = p;
                }
            }

            if (chosen == null) {
                System.out.println(RED + "Product " + productId + " is not in the list above." + RESET);
            } else if (chosen.getStockQuantity() == 0) {
                System.out.println(RED + chosen.getName() + " is out of stock." + RESET);
            } else {
                int quantity = readInt("Quantity (1-" + chosen.getStockQuantity() + "): ",
                        1, chosen.getStockQuantity());
                if (cartHandler.addToCart(productId, quantity)) {
                    System.out.println(GREEN + quantity + " x " + chosen.getName() + " added to your cart." + RESET);
                } else {
                    System.out.println(RED + "The product could not be added to your cart." + RESET);
                }
                return;
            }
        }
    }

    /**
     * Asks which field the list should be sorted by.
     *
     * @return 1 = name, 2 = price, 3 = rating, 4 = stock
     */
    private int askSortField() {
        System.out.println("Sort by: 1) Name  2) Price  3) Rating  4) Stock");
        return readInt("Your choice: ", 1, 4);
    }

    /**
     * Asks for the sort direction.
     *
     * @return true for ascending, false for descending
     */
    private boolean askAscending() {
        System.out.println("Order: 1) Ascending  2) Descending");
        int direction = readInt("Your choice: ", 1, 2);
        return direction == 1;
    }

    /**
     * Prints the products as a table.
     *
     * @param products products to print
     */
    public void printProducts(List<Product> products) {
        System.out.println(LINE);
        System.out.printf(CYAN + "%-4s %-26s %-22s %11s %5s %6s %-12s %-5s %-15s%n" + RESET,
                "ID", "Product", "Category", "Price (TL)", "VAT%", "Stock", "Condition", "Rate", "Seller");
        System.out.println(LINE);

        for (Product p : products) {
            String condition = "New";
            if (p.getCondition().equals("SECOND_HAND")) {
                condition = "Second-hand";
            }

            String rating = "-";
            if (p.getAverageRating() > 0) {
                rating = String.format("%.1f", p.getAverageRating());
            }

            System.out.printf("%-4d %-26s %-22s " + GREEN + "%11.2f" + RESET
                            + " %5.0f %6d %-12s " + YELLOW + "%-5s" + RESET + " %-15s%n",
                    p.getProductId(), p.getName(), p.getCategoryName(), p.getPrice(),
                    p.getVatRate(), p.getStockQuantity(), condition, rating, p.getSellerName());
        }

        System.out.println(LINE);
        System.out.println(products.size() + " product(s) listed. (Prices do not include VAT.)");
    }

    /**
     * Reads a whole number between min and max.
     * If the user types letters or a number out of range,
     * an error is shown and the question is asked again.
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
