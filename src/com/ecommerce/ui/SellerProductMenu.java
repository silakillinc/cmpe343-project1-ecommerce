package com.ecommerce.ui;

import com.ecommerce.dao.ProductDAO;
import com.ecommerce.model.Product;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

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

    private Scanner input;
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
        this.input = input;
        this.sellerId = sellerId;
        this.productDAO = new ProductDAO();
        this.catalogMenu = new ProductCatalogMenu(input);
    }

    /**
     * Shows the menu until the user chooses 0 (back).
     */
    public void show() {
        int choice = -1;
        while (choice != 0) {
            System.out.println();
            System.out.println(CYAN + "===== ÜRÜNLERİM (SATICI) =====" + RESET);
            System.out.println("1) Ürünlerimi listele");
            System.out.println("2) Yeni ürün ekle");
            System.out.println("3) Ürün güncelle");
            System.out.println("4) Ürün sil");
            System.out.println("0) Geri");
            choice = readInt("Seçiminiz: ", 0, 4);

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
                System.out.println(RED + "Veritabanı hatası: " + e.getMessage() + RESET);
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
            System.out.println("Henüz ürününüz yok.");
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
        System.out.println(CYAN + "--- Yeni ürün ---" + RESET);
        Product product = new Product();
        product.setSellerId(sellerId);
        askProductDetails(product);

        if (productDAO.addProduct(product)) {
            System.out.println(GREEN + "Ürün eklendi: " + product.getName() + RESET);
        } else {
            System.out.println(RED + "Ürün eklenemedi." + RESET);
        }
    }

    /**
     * Lets the seller change one of his/her products.
     *
     * @throws SQLException if the database cannot be reached
     */
    private void updateProduct() throws SQLException {
        listMyProducts();
        int productId = readInt("Güncellenecek ürünün ID'si (iptal için 0): ", 0, Integer.MAX_VALUE);
        if (productId == 0) {
            return;
        }

        Product product = productDAO.getProductById(productId);
        if (product == null) {
            System.out.println(RED + "Bu ID ile bir ürün bulunamadı." + RESET);
            return;
        }
        if (!product.isOwnedBy(sellerId)) {
            System.out.println(RED + "Bu ürün size ait değil, sadece kendi ürünlerinizi güncelleyebilirsiniz." + RESET);
            return;
        }

        System.out.println("Şu anki değerler köşeli parantez içinde. Aynı kalsın istiyorsanız Enter'a basın.");
        askProductDetails(product);

        if (productDAO.updateProduct(product, sellerId)) {
            System.out.println(GREEN + "Ürün güncellendi." + RESET);
        } else {
            System.out.println(RED + "Ürün güncellenemedi." + RESET);
        }
    }

    /**
     * Lets the seller delete one of his/her products after confirmation.
     *
     * @throws SQLException if the database cannot be reached
     */
    private void deleteProduct() throws SQLException {
        listMyProducts();
        int productId = readInt("Silinecek ürünün ID'si (iptal için 0): ", 0, Integer.MAX_VALUE);
        if (productId == 0) {
            return;
        }

        Product product = productDAO.getProductById(productId);
        if (product == null) {
            System.out.println(RED + "Bu ID ile bir ürün bulunamadı." + RESET);
            return;
        }
        if (!product.isOwnedBy(sellerId)) {
            System.out.println(RED + "Bu ürün size ait değil, sadece kendi ürünlerinizi silebilirsiniz." + RESET);
            return;
        }

        System.out.print("\"" + product.getName() + "\" silinsin mi? (E/H): ");
        String answer = input.nextLine().trim();
        if (!answer.equalsIgnoreCase("E")) {
            System.out.println("Silme iptal edildi.");
            return;
        }

        if (productDAO.deleteProduct(productId, sellerId)) {
            System.out.println(GREEN + "Ürün silindi." + RESET);
        } else {
            System.out.println(RED + "Ürün silinemedi." + RESET);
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
            String text = readText("Ürün adı", product.getName(), isUpdate);
            try {
                product.setName(text);
                break;
            } catch (IllegalArgumentException e) {
                System.out.println(RED + e.getMessage() + RESET);
            }
        }

        // description
        while (true) {
            String text = readText("Açıklama", product.getDescription(), isUpdate);
            try {
                product.setDescription(text);
                break;
            } catch (IllegalArgumentException e) {
                System.out.println(RED + e.getMessage() + RESET);
            }
        }

        // category
        System.out.println("Kategoriler: 1) Home and Furniture  2) Stationery and Office  3) Electronics");
        while (true) {
            String text = readText("Kategori (1-3)", "" + product.getCategoryId(), isUpdate);
            try {
                product.setCategoryId(Integer.parseInt(text));
                break;
            } catch (NumberFormatException e) {
                System.out.println(RED + "Lütfen 1, 2 veya 3 girin." + RESET);
            } catch (IllegalArgumentException e) {
                System.out.println(RED + e.getMessage() + RESET);
            }
        }

        // price
        while (true) {
            String text = readText("Fiyat, KDV hariç (örn. 149.90)", "" + product.getPrice(), isUpdate);
            try {
                product.setPrice(Double.parseDouble(text.replace(',', '.')));
                break;
            } catch (NumberFormatException e) {
                System.out.println(RED + "Fiyat bir sayı olmalı, örn. 149.90" + RESET);
            } catch (IllegalArgumentException e) {
                System.out.println(RED + e.getMessage() + RESET);
            }
        }

        // VAT
        while (true) {
            String text = readText("KDV oranı % (örn. 20)", "" + product.getVatRate(), isUpdate);
            try {
                product.setVatRate(Double.parseDouble(text.replace(',', '.')));
                break;
            } catch (NumberFormatException e) {
                System.out.println(RED + "KDV oranı bir sayı olmalı, örn. 20" + RESET);
            } catch (IllegalArgumentException e) {
                System.out.println(RED + e.getMessage() + RESET);
            }
        }

        // stock
        while (true) {
            String text = readText("Stok adedi", "" + product.getStockQuantity(), isUpdate);
            try {
                product.setStockQuantity(Integer.parseInt(text));
                break;
            } catch (NumberFormatException e) {
                System.out.println(RED + "Stok adedi tam sayı olmalı, örn. 10" + RESET);
            } catch (IllegalArgumentException e) {
                System.out.println(RED + e.getMessage() + RESET);
            }
        }

        // condition
        String current = "1";
        if ("SECOND_HAND".equals(product.getCondition())) {
            current = "2";
        }
        System.out.println("Durum: 1) Yeni  2) İkinci el");
        while (true) {
            String text = readText("Durum (1-2)", current, isUpdate);
            if (text.equals("1")) {
                product.setCondition("NEW");
                break;
            } else if (text.equals("2")) {
                product.setCondition("SECOND_HAND");
                break;
            }
            System.out.println(RED + "Lütfen 1 veya 2 girin." + RESET);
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
        String text = input.nextLine().trim();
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