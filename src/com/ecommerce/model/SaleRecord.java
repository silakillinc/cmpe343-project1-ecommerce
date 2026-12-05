package com.ecommerce.model;

/**
 * One line of a seller's sales history:
 * which product was sold, to whom, how many and for how much.
 */
public class SaleRecord {

    private int orderId;
    private String orderDate;
    private String productName;
    private String buyerName;
    private int quantity;
    private double unitPrice;
    private double vatRate;

    /**
     * Creates a sale record.
     *
     * @param orderId     id of the order
     * @param orderDate   date of the order as text
     * @param productName name of the sold product
     * @param buyerName   name and surname of the customer
     * @param quantity    number of items sold
     * @param unitPrice   price of one item without VAT, at the time of sale
     * @param vatRate     VAT percentage at the time of sale
     */
    public SaleRecord(int orderId, String orderDate, String productName, String buyerName,
                      int quantity, double unitPrice, double vatRate) {
        this.orderId = orderId;
        this.orderDate = orderDate;
        this.productName = productName;
        this.buyerName = buyerName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.vatRate = vatRate;
    }

    /**
     * Returns the total amount of this line including VAT.
     *
     * @return quantity * unit price * (1 + VAT / 100)
     */
    public double getTotalWithVat() {
        return quantity * (unitPrice + unitPrice * vatRate / 100);
    }

    /** @return id of the order */
    public int getOrderId() {
        return orderId;
    }

    /** @return date of the order */
    public String getOrderDate() {
        return orderDate;
    }

    /** @return name of the sold product */
    public String getProductName() {
        return productName;
    }

    /** @return name and surname of the customer */
    public String getBuyerName() {
        return buyerName;
    }

    /** @return number of items sold */
    public int getQuantity() {
        return quantity;
    }

    /** @return price of one item without VAT */
    public double getUnitPrice() {
        return unitPrice;
    }

    /** @return VAT percentage */
    public double getVatRate() {
        return vatRate;
    }
}
