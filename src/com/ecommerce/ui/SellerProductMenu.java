package com.ecommerce.ui;

import com.ecommerce.dao.ProductDAO;
import com.ecommerce.model.Product;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;
import java.util.function.Supplier;

/**
 * Menu where a seller manages his/her own products:
 * list, add, update and delete.
 * A seller can only change products that belong to him/her.
 */
public class SellerProductMenu {

    private static final String RESET = "\u001B[0m";
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String CYAN = "\u001B[36m";

    private final Supplier<String> readLine;
    private ProductDAO productDAO;
    private ProductCatalogMenu catalogMenu;
    private int sellerId;

    /**
     * Creates the menu for one seller.
     *
     * @param input    the Scanner that reads the keyboard
     * @param sellerId id of the logged-in seller
     */

    public SellerProductMenu(Scanner input, int sellerId) {
        this(input::nextLine, sellerId);
    }
    
    public SellerProductMenu(Supplier<String> readLine, int sellerId) {
        this.readLine = readLine;
        this.sellerId = sellerId;
        this.productDAO = new ProductDAO();
        this.catalogMenu = new ProductCatalogMenu(readLine, null);
    }
    /**
     * Shows the menu until the user chooses 0 (back).
     */
    public void show() {
        int choice = -1;
        while (choice != 0) {
            System.out.println();
            System.out.println(CYAN + "===== MY PRODUCTS (SELLER) =====" + RESET);
            System.out.println("1) List my products");
            System.out.println("2) Add a new product");
            System.out.println("3) Update a product");
            System.out.println("4) Delete a product");
            System.out.println("0) Back");
            choice = readInt("Your choice: ", 0, 4);

            try {
                switch (choice) {
                    case 1:
                        listMyProducts();
                        break;
                    case 2:
                        addProduct();
                        break;
                    case 3:
                        updateProduct();
                        break;
                    case 4:
                        deleteProduct();
                        break;
                    default:
                        break;
                }
            } catch (SQLException e) {
                System.out.println(RED + "Database error: " + e.getMessage() + RESET);
            }
        }
    }

    /**
     * Prints the seller's own products.
     *
     * @throws SQLException if the database cannot be reached
     */
    private void listMyProducts() throws SQLException {
        List<Product> products = productDAO.getProductsBySeller(sellerId);
        if (products.isEmpty()) {
            System.out.println("You have no products yet.");
        } else {
            catalogMenu.printProducts(products);
        }
    }

    /**
     * Asks for the details of a new product and saves it.
     *
     * @throws SQLException if the database cannot be reached
     */
    private void addProduct() throws SQLException {
        System.out.println(CYAN + "--- New product ---" + RESET);
        Product product = new Product();
        product.setSellerId(sellerId);
        askProductDetails(product);

        if (productDAO.addProduct(product)) {
            System.out.println(GREEN + "Product added: " + product.getName() + RESET);
        } else {
            System.out.println(RED + "Product could not be added." + RESET);
        }
    }

    /**
     * Lets the seller change one of his/her products.
     *
     * @throws SQLException if the database cannot be reached
     */
    private void updateProduct() throws SQLException {
        listMyProducts();
        int productId = readInt("ID of the product to update (0 to cancel): ", 0, Integer.MAX_VALUE);
        if (productId == 0) {
            return;
        }

        Product product = productDAO.getProductById(productId);
        if (product == null) {
            System.out.println(RED + "No product found with this ID." + RESET);
            return;
        }
        if (!product.isOwnedBy(sellerId)) {
            System.out.println(RED + "This product is not yours. You can only update your own products." + RESET);
            return;
        }

        System.out.println("Current values are shown in brackets. Press Enter to keep a value.");
        askProductDetails(product);

        if (productDAO.updateProduct(product, sellerId)) {
            System.out.println(GREEN + "Product updated." + RESET);
        } else {
            System.out.println(RED + "Product could not be updated." + RESET);
        }
    }

    /**
     * Lets the seller delete one of his/her products after confirmation.
     *
     * @throws SQLException if the database cannot be reached
     */
    private void deleteProduct() throws SQLException {
        listMyProducts();
        int productId = readInt("ID of the product to delete (0 to cancel): ", 0, Integer.MAX_VALUE);
        if (productId == 0) {
            return;
        }

        Product product = productDAO.getProductById(productId);
        if (product == null) {
            System.out.println(RED + "No product found with this ID." + RESET);
            return;
        }
        if (!product.isOwnedBy(sellerId)) {
            System.out.println(RED + "This product is not yours. You can only delete your own products." + RESET);
            return;
        }

        System.out.print("Delete \"" + product.getName() + "\"? (Y/N): ");
        String answer = readLine.get().trim();
        if (!answer.equalsIgnoreCase("Y")) {
            System.out.println("Delete cancelled.");
            return;
        }

        if (productDAO.deleteProduct(productId, sellerId)) {
            System.out.println(GREEN + "Product deleted." + RESET);
        } else {
            System.out.println(RED + "Product could not be deleted." + RESET);
        }
    }

    /**
     * Asks for every field of a product. When a product is being updated,
     * the current value is shown and pressing Enter keeps it.
     * Each value is checked by the Product setters; on an error the
     * message is shown and the same question is asked again.
     *
     * @param product the product to fill in
     */
    private void askProductDetails(Product product) {
        boolean isUpdate = product.getName() != null;

        // name
        while (true) {
            String text = readText("Product name", product.getName(), isUpdate);
            try {
                product.setName(text);
                break;
            } catch (IllegalArgumentException e) {
                System.out.println(RED + e.getMessage() + RESET);
            }
        }

        // description
        while (true) {
            String text = readText("Description", product.getDescription(), isUpdate);
            try {
                product.setDescription(text);
                break;
            } catch (IllegalArgumentException e) {
                System.out.println(RED + e.getMessage() + RESET);
            }
        }

        // category
        System.out.println("Categories: 1) Home and Furniture  2) Stationery and Office  3) Electronics");
        while (true) {
            String text = readText("Category (1-3)", "" + product.getCategoryId(), isUpdate);
            try {
                product.setCategoryId(Integer.parseInt(text));
                break;
            } catch (NumberFormatException e) {
                System.out.println(RED + "Please enter 1, 2 or 3." + RESET);
            } catch (IllegalArgumentException e) {
                System.out.println(RED + e.getMessage() + RESET);
            }
        }

        // price
        while (true) {
            String text = readText("Price without VAT (e.g. 149.90)", "" + product.getPrice(), isUpdate);
            try {
                product.setPrice(Double.parseDouble(text.replace(',', '.')));
                break;
            } catch (NumberFormatException e) {
                System.out.println(RED + "Price must be a number, e.g. 149.90" + RESET);
            } catch (IllegalArgumentException e) {
                System.out.println(RED + e.getMessage() + RESET);
            }
        }

        // VAT
        while (true) {
            String text = readText("VAT rate % (e.g. 20)", "" + product.getVatRate(), isUpdate);
            try {
                product.setVatRate(Double.parseDouble(text.replace(',', '.')));
                break;
            } catch (NumberFormatException e) {
                System.out.println(RED + "VAT rate must be a number, e.g. 20" + RESET);
            } catch (IllegalArgumentException e) {
                System.out.println(RED + e.getMessage() + RESET);
            }
        }

        // stock
        while (true) {
            String text = readText("Stock quantity", "" + product.getStockQuantity(), isUpdate);
            try {
                product.setStockQuantity(Integer.parseInt(text));
                break;
            } catch (NumberFormatException e) {
                System.out.println(RED + "Stock quantity must be a whole number, e.g. 10" + RESET);
            } catch (IllegalArgumentException e) {
                System.out.println(RED + e.getMessage() + RESET);
            }
        }

        // condition
        String current = "1";
        if ("SECOND_HAND".equals(product.getCondition())) {
            current = "2";
        }
        System.out.println("Condition: 1) New  2) Second-hand");
        while (true) {
            String text = readText("Condition (1-2)", current, isUpdate);
            if (text.equals("1")) {
                product.setCondition("NEW");
                break;
            } else if (text.equals("2")) {
                product.setCondition("SECOND_HAND");
                break;
            }
            System.out.println(RED + "Please enter 1 or 2." + RESET);
        }
    }

    /**
     * Reads one line of text. During an update the current value is shown
     * in brackets, and an empty answer keeps the current value.
     *
     * @param label        question shown to the user
     * @param currentValue current value of the field
     * @param isUpdate     true if an existing product is being updated
     * @return the text the user typed, or the current value
     */
    private String readText(String label, String currentValue, boolean isUpdate) {
        if (isUpdate) {
            System.out.print(label + " [" + currentValue + "]: ");
        } else {
            System.out.print(label + ": ");
        }
        String text = readLine.get().trim();
        if (isUpdate && text.isEmpty()) {
            return currentValue;
        }
        return text;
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
