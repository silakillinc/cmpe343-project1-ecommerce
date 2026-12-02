package model;

/**
 * Represents an item in a user's shopping cart.
 */
public class CartItem {

    private int userId;
    private int productId;
    private String productName;
    private double price;
    private double vatRate;
    private int quantity;

    /**
     * Creates a cart item with product information.
     *
     * @param userId user ID
     * @param productId product ID
     * @param productName product name
     * @param price product price
     * @param vatRate VAT rate
     * @param quantity product quantity
     */
    public CartItem(int userId, int productId, String productName,
                    double price, double vatRate, int quantity) {

        this.userId = userId;
        this.productId = productId;
        this.productName = productName;
        this.price = price;
        this.vatRate = vatRate;
        this.quantity = quantity;
    }

    public int getUserId() {
        return userId;
    }

    public int getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public double getPrice() {
        return price;
    }

    public double getVatRate() {
        return vatRate;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
