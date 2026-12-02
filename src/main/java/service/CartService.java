package service;

import model.CartItem;
import java.util.ArrayList;
import java.util.List;

public class CartService {

    private List<CartItem> cartItems;

    /**
     * Creates an empty shopping cart.
     */
    public CartService() {
        cartItems = new ArrayList<>();
    }

    /**
     * Adds a product to the user's shopping cart.
     * If the product already exists, its quantity is increased.
     *
     * @param item the cart item to be added
     */
    public void addToCart(CartItem item) {

        for (CartItem cartItem : cartItems) {
            if (cartItem.getUserId() == item.getUserId()
                    && cartItem.getProductId() == item.getProductId()) {

                cartItem.setQuantity(
                    cartItem.getQuantity() + item.getQuantity()
                );
                return;
            }
        }

        cartItems.add(item);
    }

    /**
     * Removes a product from a specific user's shopping cart.
     *
     * @param userId the ID of the user
     * @param productId the ID of the product
     */
    public void removeFromCart(int userId, int productId) {

        cartItems.removeIf(item ->
            item.getUserId() == userId
            && item.getProductId() == productId
        );
    }

    /**
     * Updates the quantity of a product in the user's cart.
     * Removes the product if the quantity is zero or negative.
     *
     * @param userId the ID of the user
     * @param productId the ID of the product
     * @param quantity the new quantity
     */
    public void updateQuantity(int userId, int productId, int quantity) {

        if (quantity <= 0) {
            removeFromCart(userId, productId);
            return;
        }

        for (CartItem item : cartItems) {
            if (item.getUserId() == userId
                    && item.getProductId() == productId) {

                item.setQuantity(quantity);
                return;
            }
        }
    }

    /**
     * Returns all cart items belonging to a specific user.
     *
     * @param userId the ID of the user
     * @return a list of the user's cart items
     */
    public List<CartItem> getCartItems(int userId) {

        List<CartItem> userCart = new ArrayList<>();

        for (CartItem item : cartItems) {
            if (item.getUserId() == userId) {
                userCart.add(item);
            }
        }

        return userCart;
    }

    /**
     * Calculates the subtotal of the user's cart, excluding VAT.
     *
     * @param userId the ID of the user
     * @return the subtotal amount
     */
    public double calculateSubtotal(int userId) {

        double subtotal = 0;

        for (CartItem item : cartItems) {
            if (item.getUserId() == userId) {
                subtotal += item.getPrice() * item.getQuantity();
            }
        }

        return subtotal;
    }

    /**
     * Calculates the total VAT of the user's cart.
     *
     * @param userId the ID of the user
     * @return the total VAT amount
     */
    public double calculateVAT(int userId) {

        double vatTotal = 0;

        for (CartItem item : cartItems) {
            if (item.getUserId() == userId) {
                vatTotal += item.getPrice()
                        * item.getQuantity()
                        * item.getVatRate() / 100.0;
            }
        }

        return vatTotal;
    }

    /**
     * Calculates the shipping fee.
     * Free shipping applies when the cart total including VAT
     * reaches 500 TL before coupon discount.
     */
    public double calculateShippingFee(int userId) {

        double totalBeforeDiscount =
                calculateSubtotal(userId) + calculateVAT(userId);

        if (totalBeforeDiscount >= 500.0) {
            return 0.0;
        }

        return 49.90;
    }

    /**
     * Calculates the final checkout total.
     */
    public double calculateFinalTotal(int userId, double discount) {

        double subtotal = calculateSubtotal(userId);
        double vat = calculateVAT(userId);
        double shippingFee = calculateShippingFee(userId);

        return subtotal + vat + shippingFee - discount;
    }

}