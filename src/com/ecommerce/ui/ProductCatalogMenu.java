package com.ecommerce.ui;

import com.ecommerce.dao.ProductDAO;
import com.ecommerce.model.Product;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.function.Supplier;

/**
 * Menu for browsing the products: list all, search by name,
 * list by category, and sort in ascending or descending order.
 * Lists are sorted by name at first and shown 20 products per page.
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

    /** Number of products shown on one page. */
    private static final int PAGE_SIZE = 20;

    /** Names of the sort fields; index 0 is not used. */
    private static final String[] SORT_NAMES = {"", "name", "price", "rating", "stock"};

    private final Supplier<String> readLine;

    /** Which list is open: 1 = all products, 2 = search, 3 = category. */
    private int listMode;

    /** Search word of the open list (used when listMode is 2). */
    private String listKeyword;

    /** Category of the open list (used when listMode is 3). */
    private int listCategoryId;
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
     * Lists every product, sorted by name at first.
     *
     * @throws SQLException if the database cannot be reached
     */
    private void listAllProducts() throws SQLException {
        listMode = 1;
        browse();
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
                System.out.println(RED + "[ERROR] Search word cannot be empty, please try again." + RESET);
            }
        }
        listMode = 2;
        listKeyword = keyword;
        browse();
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
        listMode = 3;
        listCategoryId = readInt("Category: ", 1, 3);
        browse();
    }

    /**
     * Reads the products of the current list (all, search or category)
     * from the database in the given order.
     *
     * @param sortChoice 1 = name, 2 = price, 3 = rating, 4 = stock
     * @param ascending  true for ascending order
     * @return the products of the current list
     * @throws SQLException if the database cannot be reached
     */
    private List<Product> loadProducts(int sortChoice, boolean ascending) throws SQLException {
        if (listMode == 2) {
            return productDAO.searchByName(listKeyword, sortChoice, ascending);
        }
        if (listMode == 3) {
            return productDAO.getProductsByCategory(listCategoryId, sortChoice, ascending);
        }
        return productDAO.getAllProducts(sortChoice, ascending);
    }

    /**
     * Shows the current list page by page (PAGE_SIZE products per page).
     * The list starts sorted by name; the user can go to the next or
     * previous page, change the sort order or add a product to the cart.
     *
     * @throws SQLException if the database cannot be reached
     */
    private void browse() throws SQLException {
        int sortChoice = 1;
        boolean ascending = true;
        List<Product> products = loadProducts(sortChoice, ascending);
        if (products.isEmpty()) {
            System.out.println(YELLOW + "No products found." + RESET);
            return;
        }

        int page = 1;
        while (true) {
            int totalPages = (products.size() + PAGE_SIZE - 1) / PAGE_SIZE;

            // copy only the products of this page into a new list
            List<Product> pageItems = new ArrayList<>();
            int from = (page - 1) * PAGE_SIZE;
            for (int i = from; i < from + PAGE_SIZE && i < products.size(); i++) {
                pageItems.add(products.get(i));
            }

            printProducts(pageItems);
            String direction = "descending";
            if (ascending) {
                direction = "ascending";
            }
            System.out.println("Page " + page + " of " + totalPages + "  |  " + products.size()
                    + " product(s)  |  sorted by " + SORT_NAMES[sortChoice] + " (" + direction + ")");

            String options = "N) Next page  P) Previous page  S) Change sort";
            if (cartHandler != null) {
                options = options + "  A) Add to cart";
            }
            System.out.println(CYAN + options + "  0) Back" + RESET);
            System.out.print("Your choice: ");
            String command = readLine.get().trim();

            if (command.equalsIgnoreCase("N")) {
                if (page < totalPages) {
                    page++;
                } else {
                    System.out.println(RED + "[ERROR] This is the last page." + RESET);
                }
            } else if (command.equalsIgnoreCase("P")) {
                if (page > 1) {
                    page--;
                } else {
                    System.out.println(RED + "[ERROR] This is the first page." + RESET);
                }
            } else if (command.equalsIgnoreCase("S")) {
                sortChoice = askSortField();
                ascending = askAscending();
                products = loadProducts(sortChoice, ascending);
                page = 1;
            } else if (command.equalsIgnoreCase("A") && cartHandler != null) {
                askAddToCart(pageItems);
            } else if (command.equals("0")) {
                return;
            } else {
                System.out.println(RED + "[ERROR] \"" + command + "\" is not a valid choice." + RESET);
            }
        }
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
            int productId = readInt("Enter product ID to add to cart (0 to cancel): ", 0, Integer.MAX_VALUE);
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
                System.out.println(RED + "[ERROR] Product " + productId + " is not on this page." + RESET);
            } else if (chosen.getStockQuantity() == 0) {
                System.out.println(RED + "[ERROR] " + chosen.getName() + " is out of stock." + RESET);
            } else {
                int quantity = readInt("Quantity (1-" + chosen.getStockQuantity() + "): ",
                        1, chosen.getStockQuantity());
                // if adding fails, the cart prints the reason itself
                if (cartHandler.addToCart(productId, quantity)) {
                    System.out.println(GREEN + quantity + " x " + chosen.getName() + " added to your cart." + RESET);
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
        System.out.println("(Prices do not include VAT.)");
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
                System.out.println(RED + "[ERROR] Please enter a number between " + min + " and " + max + "." + RESET);
            } catch (NumberFormatException e) {
                System.out.println(RED + "[ERROR] \"" + text + "\" is not a number, please try again." + RESET);
            }
        }
    }
}
