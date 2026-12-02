import model.CartItem;
import service.CartService;
import model.Coupon;
import service.CouponService;

public class Main {

    public static void main(String[] args) {

        CartService cartService = new CartService();
        CouponService couponService = new CouponService();

        // Add product to shopping cart
        CartItem item = new CartItem(
            1, 101, "Laptop", 1000.0, 18.0, 2
        );

        cartService.addToCart(item);

        // Create coupon
        Coupon coupon = new Coupon(
            1,
            "SAVE10",
            "PERCENT",
            10,
            1000
        );

        couponService.addCoupon(coupon);

        double subtotal = cartService.calculateSubtotal(1);
        double vat = cartService.calculateVAT(1);
        double shippingFee = cartService.calculateShippingFee(1);

        // SCENARIO 1: Checkout WITH coupon

        System.out.println("================================");
        System.out.println("CHECKOUT WITH COUPON");
        System.out.println("================================");

        double discount = couponService.calculateDiscount(
            1, "SAVE10", subtotal
        );

        double finalTotal = cartService.calculateFinalTotal(
            1, discount
        );

        System.out.println("Subtotal: " + subtotal);
        System.out.println("Coupon: SAVE10");
        System.out.println("Discount: " + discount);
        System.out.println("VAT: " + vat);
        System.out.println("Shipping Fee: " + shippingFee);
        System.out.println("Payment Method: Cash on Delivery (COD)");
        System.out.println("Final Total: " + finalTotal);

        couponService.useCoupon(1, "SAVE10");


        // SCENARIO 2: Checkout WITHOUT coupon

        System.out.println("\n================================");
        System.out.println("CHECKOUT WITHOUT COUPON");
        System.out.println("================================");

        double noCouponDiscount = 0.0;

        double finalTotalWithoutCoupon =
            cartService.calculateFinalTotal(1, noCouponDiscount);

        System.out.println("Subtotal: " + subtotal);
        System.out.println("Coupon: None");
        System.out.println("Discount: " + noCouponDiscount);
        System.out.println("VAT: " + vat);
        System.out.println("Shipping Fee: " + shippingFee);
        System.out.println("Payment Method: Cash on Delivery (COD)");
        System.out.println("Final Total: " + finalTotalWithoutCoupon);

        System.out.println("================================");
    }
}
