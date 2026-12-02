package service;

import model.Coupon;
import java.util.ArrayList;
import java.util.List;

public class CouponService {

    private List<Coupon> coupons;

    public CouponService() {
        coupons = new ArrayList<>();
    }

    // Adds a coupon to the system
    public void addCoupon(Coupon coupon) {
        coupons.add(coupon);
    }

    // Finds a coupon by its code and user ID
    public Coupon findCoupon(int userId, String code) {

        for (Coupon coupon : coupons) {
            if (coupon.getUserId() == userId &&
                coupon.getCode().equalsIgnoreCase(code)) {

                return coupon;
            }
        }

        return null;
    }

    // Calculates the discount amount
    public double calculateDiscount(
            int userId, String code, double cartTotal) {

        Coupon coupon = findCoupon(userId, code);

        if (coupon == null || coupon.isUsed()) {
            return 0;
        }

        if (cartTotal < coupon.getMinCartTotal()) {
            return 0;
        }

        double discount = 0;

        if (coupon.getDiscountType().equalsIgnoreCase("PERCENT")) {
            discount = cartTotal * coupon.getDiscountValue() / 100.0;

        } else if (coupon.getDiscountType().equalsIgnoreCase("FIXED")) {
            discount = coupon.getDiscountValue();
        }

        return Math.min(discount, cartTotal);
    }

    // Marks a coupon as used
    public void useCoupon(int userId, String code) {

        Coupon coupon = findCoupon(userId, code);

        if (coupon != null) {
            coupon.setUsed(true);
        }
    }
}
