import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Calculates cart totals before coupon discounts. */
public class CartPricing {
    private static final BigDecimal FREE_SHIPPING_THRESHOLD = new BigDecimal("500.00");
    private static final BigDecimal STANDARD_SHIPPING_FEE = new BigDecimal("49.90");

    /**
     * Holds the cart totals before any coupon discount.
     *
     * @param subtotal product total before VAT
     * @param vat total VAT amount
     * @param shipping shipping fee
     * @param totalBeforeCoupon subtotal plus VAT and shipping
     */
    public record Totals(BigDecimal subtotal, BigDecimal vat, BigDecimal shipping,
                         BigDecimal totalBeforeCoupon) {}

    /**
     * Calculates totals from current product prices and VAT rates.
     *
     * @param lines products and quantities in the cart
     * @return subtotal, VAT, shipping fee, and total before coupon
     */
    public static Totals calculate(List<ShoppingCartRepository.CartLine> lines) {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal vat = BigDecimal.ZERO;

        for (var line : lines) {
            BigDecimal lineTotal = line.price().multiply(BigDecimal.valueOf(line.quantity()));
            subtotal = subtotal.add(lineTotal);
            vat = vat.add(lineTotal.multiply(line.vatRate()).movePointLeft(2));
        }

        vat = vat.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalWithVat = subtotal.add(vat);
        BigDecimal shipping = lines.isEmpty()
                || totalWithVat.compareTo(FREE_SHIPPING_THRESHOLD) >= 0
                ? BigDecimal.ZERO : STANDARD_SHIPPING_FEE;

        return new Totals(subtotal, vat, shipping, totalWithVat.add(shipping));
    }
}