import model.CartItem;
import service.CartService;
import model.Coupon;
import service.CouponService;

public class Main {

    public static void main(String[] args) {

        CartService cartService = new CartService();

        CouponService couponService = new CouponService();

        CartItem item = new CartItem(
            1, 101, "Laptop", 1000.0, 18.0, 2
        );

        cartService.addToCart(item);
        Coupon coupon = new Coupon(
        1,
        "SAVE10",
        "PERCENT",
        10,
        1000
);

couponService.addCoupon(coupon);

        System.out.println("Shopping Cart");
        System.out.println("----------------");

        for (CartItem cartItem : cartService.getCartItems(1)) {
            System.out.println(cartItem.getProductName());
            System.out.println("Quantity: " + cartItem.getQuantity());
        }

        System.out.println("----------------");
        System.out.println("Subtotal: " + cartService.calculateSubtotal(1));
        double subtotal = cartService.calculateSubtotal(1);

double discount = couponService.calculateDiscount(
    1, "SAVE10", subtotal
);

System.out.println("Discount: " + discount);

System.out.println("Shipping Fee: " + cartService.calculateShippingFee(1));

System.out.println("Final Total: " +
        cartService.calculateFinalTotal(1, discount));

couponService.useCoupon(1, "SAVE10");
        System.out.println("VAT: " + cartService.calculateVAT(1));
    }
}