package com.ecommerce.ui;

import com.ecommerce.dao.ProductDAO;
import com.ecommerce.model.Product;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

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

    private Scanner input;
    private ProductDAO productDAO;

    /**
     * Creates the menu.
     *
     * @param input the Scanner that reads the keyboard
     */
    
    public ProductCatalogMenu(Scanner input) {
        this.input = input;
        this.productDAO = new ProductDAO();
    }

    /**
     * Shows the catalog menu until the user chooses 0 (back).
     */
    public void show() {
        int choice = -1;
        while (choice != 0) {
            System.out.println();
            System.out.println(CYAN + "===== ÜRÜN KATALOĞU =====" + RESET);
            System.out.println("1) Tüm ürünleri listele");
            System.out.println("2) İsimle ara");
            System.out.println("3) Kategoriye göre listele");
            System.out.println("0) Geri");
            choice = readInt("Seçiminiz: ", 0, 3);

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
                System.out.println(RED + "Veritabanı hatası: " + e.getMessage() + RESET);
                System.out.println(RED + "MySQL sunucusunun çalıştığından emin olun." + RESET);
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
    }

    /**
     * Asks for a word and lists the products whose name contains it.
     *
     * @throws SQLException if the database cannot be reached
     */
    private void searchProducts() throws SQLException {
        String keyword = "";
        while (keyword.isEmpty()) {
            System.out.print("Aranacak kelime: ");
            keyword = input.nextLine().trim();
            if (keyword.isEmpty()) {
                System.out.println(RED + "Boş arama yapılamaz, tekrar deneyin." + RESET);
            }
        }

        int sortChoice = askSortField();
        boolean ascending = askAscending();
        List<Product> products = productDAO.searchByName(keyword, sortChoice, ascending);

        if (products.isEmpty()) {
            System.out.println(YELLOW + "\"" + keyword + "\" ile eşleşen ürün yok." + RESET);
        } else {
            printProducts(products);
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
        int categoryId = readInt("Kategori: ", 1, 3);

        int sortChoice = askSortField();
        boolean ascending = askAscending();
        List<Product> products = productDAO.getProductsByCategory(categoryId, sortChoice, ascending);
        printProducts(products);
    }

    /**
     * Asks which field the list should be sorted by.
     *
     * @return 1 = name, 2 = price, 3 = rating, 4 = stock
     */
    private int askSortField() {
        System.out.println("Sırala: 1) İsim  2) Fiyat  3) Puan  4) Stok");
        return readInt("Seçiminiz: ", 1, 4);
    }

    /**
     * Asks for the sort direction.
     *
     * @return true for ascending, false for descending
     */
    private boolean askAscending() {
        System.out.println("Yön: 1) Artan  2) Azalan");
        int direction = readInt("Seçiminiz: ", 1, 2);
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
                "ID", "Ürün", "Kategori", "Fiyat (TL)", "KDV%", "Stok", "Durum", "Puan", "Satıcı");
        System.out.println(LINE);

        for (Product p : products) {
            String condition = "Yeni";
            if (p.getCondition().equals("SECOND_HAND")) {
                condition = "İkinci el";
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
        System.out.println(products.size() + " ürün listelendi. (Fiyatlara KDV dahil değildir.)");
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
            String text = input.nextLine().trim();
            try {
                int number = Integer.parseInt(text);
                if (number >= min && number <= max) {
                    return number;
                }
                System.out.println(RED + "Lütfen " + min + " ile " + max
                        + " arasında bir sayı girin." + RESET);
            } catch (NumberFormatException e) {
                System.out.println(RED + "\"" + text + "\" bir sayı değil, tekrar deneyin." + RESET);
            }
        }
    }
}