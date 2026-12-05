package com.ecommerce.model;

public class Product {

    private int productId;
    private int sellerId;
    private String sellerName;
    private int categoryId;
    private String categoryName;
    private String name;
    private String description;
    private double price;
    private double vatRate;
    private int stockQuantity;
    private String condition;
    private double averageRating;

  
    public Product() {
    }

    /**
     * Returns the price including VAT.
     *
     * @return price plus VAT
     */

    public double getPriceWithVat() {
        return price + price * vatRate / 100;
    }

    /**
     * Checks whether the given user is the seller of this product.
     *
     * @param userId id of the logged-in user
     * @return true if the user owns this product
     */

    public boolean isOwnedBy(int userId) {
        return sellerId == userId;
    }

    /** @return product id */
    public int getProductId() {
        return productId;
    }

    /** @param productId product id from the database */
    public void setProductId(int productId) {
        this.productId = productId;
    }

    /** @return id of the seller who owns the product */
    public int getSellerId() {
        return sellerId;
    }

    /** @param sellerId id of the seller who owns the product */
    public void setSellerId(int sellerId) {
        this.sellerId = sellerId;
    }

    /** @return name and surname of the seller */
    public String getSellerName() {
        return sellerName;
    }

    /** @param sellerName name and surname of the seller */
    public void setSellerName(String sellerName) {
        this.sellerName = sellerName;
    }

    /** @return category id (1, 2 or 3) */
    public int getCategoryId() {
        return categoryId;
    }

    /**
     * Sets the category.
     *
     * @param categoryId 1 = Home and Furniture, 2 = Stationery and Office, 3 = Electronics
     * @throws IllegalArgumentException if the id is not 1, 2 or 3
     */

    public void setCategoryId(int categoryId) {
        if (categoryId < 1 || categoryId > 3) {
            throw new IllegalArgumentException("Category must be 1, 2 or 3.");
        }
        this.categoryId = categoryId;
    }

    /** @return category name */
    public String getCategoryName() {
        return categoryName;
    }

    /** @param categoryName category name read from the database */
    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    /** @return product name */
    public String getName() {
        return name;
    }

    /**
     * Sets the product name.
     *
     * @param name product name, 2 to 100 characters
     * @throws IllegalArgumentException if the name is too short or too long
     */

    public void setName(String name) {
        if (name == null || name.trim().length() < 2 || name.trim().length() > 100) {
            throw new IllegalArgumentException("Product name must be 2-100 characters.");
        }
        this.name = name.trim();
    }

    /** @return product description */
    public String getDescription() {
        return description;
    }

    /**
     * Sets the description.
     *
     * @param description short description, at most 255 characters
     * @throws IllegalArgumentException if the description is too long
     */

    public void setDescription(String description) {
        if (description != null && description.length() > 255) {
            throw new IllegalArgumentException("Description can be at most 255 characters.");
        }
        this.description = description;
    }

    /** @return price without VAT */
    public double getPrice() {
        return price;
    }

    /**
     * Sets the price.
     *
     * @param price price without VAT, must be greater than 0
     * @throws IllegalArgumentException if the price is 0 or negative
     */

    public void setPrice(double price) {
        if (price <= 0) {
            throw new IllegalArgumentException("Price must be greater than 0.");
        }
        this.price = price;
    }

    /** @return VAT rate as a percentage */
    public double getVatRate() {
        return vatRate;
    }

    /**
     * Sets the VAT rate.
     *
     * @param vatRate VAT percentage between 0 and 100
     * @throws IllegalArgumentException if the rate is outside 0-100
     */

    public void setVatRate(double vatRate) {
        if (vatRate < 0 || vatRate > 100) {
            throw new IllegalArgumentException("VAT rate must be between 0 and 100.");
        }
        this.vatRate = vatRate;
    }

    /** @return number of items in stock */
    public int getStockQuantity() {
        return stockQuantity;
    }

    /**
     * Sets the stock quantity.
     *
     * @param stockQuantity number of items, cannot be negative
     * @throws IllegalArgumentException if the quantity is negative
     */

    public void setStockQuantity(int stockQuantity) {
        if (stockQuantity < 0) {
            throw new IllegalArgumentException("Stock quantity cannot be negative.");
        }
        this.stockQuantity = stockQuantity;
    }

    /** @return "NEW" or "SECOND_HAND" */
    public String getCondition() {
        return condition;
    }

    /**
     * Sets the condition.
     *
     * @param condition "NEW" or "SECOND_HAND"
     * @throws IllegalArgumentException for any other value
     */
    
    public void setCondition(String condition) {
        if (!condition.equals("NEW") && !condition.equals("SECOND_HAND")) {
            throw new IllegalArgumentException("Condition must be NEW or SECOND_HAND.");
        }
        this.condition = condition;
    }

    /** @return average rating (0 if nobody rated it) */
    public double getAverageRating() {
        return averageRating;
    }

    /** @param averageRating average rating calculated from the ratings table */
    public void setAverageRating(double averageRating) {
        this.averageRating = averageRating;
    }
}