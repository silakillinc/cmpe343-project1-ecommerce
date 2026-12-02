import model.CartItem;
import service.CartService;

public class Main {

    public static void main(String[] args) {

        CartService cartService = new CartService();

        CartItem item = new CartItem(
            1, 101, "Laptop", 1000.0, 18.0, 2
        );

        cartService.addToCart(item);

        System.out.println("Shopping Cart");
        System.out.println("----------------");

        for (CartItem cartItem : cartService.getCartItems(1)) {
            System.out.println(cartItem.getProductName());
            System.out.println("Quantity: " + cartItem.getQuantity());
        }

        System.out.println("----------------");
        System.out.println("Subtotal: " + cartService.calculateSubtotal(1));
        System.out.println("VAT: " + cartService.calculateVAT(1));
    }
}