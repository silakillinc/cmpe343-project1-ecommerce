package model;

/**
 * Represents a discount coupon belonging to a user.
 */
public class Coupon {

    private int userId;
    private String code;
    private String discountType;
    private double discountValue;
    private double minCartTotal;
    private boolean used;

    public Coupon(int userId, String code,
                  String discountType, double discountValue,
                  double minCartTotal) {

        this.userId = userId;
        this.code = code;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.minCartTotal = minCartTotal;
        this.used = false;
    }

    public int getUserId() {
        return userId;
    }

    public String getCode() {
        return code;
    }

    public String getDiscountType() {
        return discountType;
    }

    public double getDiscountValue() {
        return discountValue;
    }

    public double getMinCartTotal() {
        return minCartTotal;
    }

    public boolean isUsed() {
        return used;
    }

    public void setUsed(boolean used) {
        this.used = used;
    }
}
