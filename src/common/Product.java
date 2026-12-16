package common;

import java.io.Serializable;

public class Product implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String name;
    private String category;
    private double price;
    private double originalPrice;
    private int discountPercent;
    private double rating;
    private int ratingCount;
    private String description;
    private String imageUrl;
    private int stockQuantity;
    private int lockedQuantity; // Used during 2PC prepare phase
    
    // Seller / Marketplace Fields
    private String sellerId;
    private String sellerName;
    private boolean fAssured;
    private double commissionRate; // e.g. 0.08 = 8%

    public Product(String id, String name, String category, double price, double originalPrice,
                   double rating, int ratingCount, String description, String imageUrl, int stockQuantity) {
        this(id, name, category, price, originalPrice, rating, ratingCount, description, imageUrl, stockQuantity,
                "seller_retailnet", "RetailNet Electronics", true, 0.08);
    }

    public Product(String id, String name, String category, double price, double originalPrice,
                   double rating, int ratingCount, String description, String imageUrl, int stockQuantity,
                   String sellerId, String sellerName, boolean fAssured, double commissionRate) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
        this.originalPrice = originalPrice;
        this.discountPercent = (int) Math.round(((originalPrice - price) / originalPrice) * 100);
        this.rating = rating;
        this.ratingCount = ratingCount;
        this.description = description;
        this.imageUrl = imageUrl;
        this.stockQuantity = stockQuantity;
        this.lockedQuantity = 0;
        this.sellerId = sellerId;
        this.sellerName = sellerName;
        this.fAssured = fAssured;
        this.commissionRate = commissionRate;
    }

    public synchronized String getId() {
        return id;
    }

    public synchronized String getName() {
        return name;
    }

    public synchronized String getCategory() {
        return category;
    }

    public synchronized double getPrice() {
        return price;
    }

    public synchronized double getOriginalPrice() {
        return originalPrice;
    }

    public synchronized int getDiscountPercent() {
        return discountPercent;
    }

    public synchronized double getRating() {
        return rating;
    }

    public synchronized int getRatingCount() {
        return ratingCount;
    }

    public synchronized String getDescription() {
        return description;
    }

    public synchronized String getImageUrl() {
        return imageUrl;
    }

    public synchronized int getStockQuantity() {
        return stockQuantity;
    }

    public synchronized int getAvailableStock() {
        return stockQuantity - lockedQuantity;
    }

    public synchronized int getLockedQuantity() {
        return lockedQuantity;
    }

    public synchronized boolean lockStock(int quantity) {
        if (getAvailableStock() >= quantity) {
            lockedQuantity += quantity;
            return true;
        }
        return false;
    }

    public synchronized void commitStock(int quantity) {
        if (lockedQuantity >= quantity) {
            lockedQuantity -= quantity;
            stockQuantity -= quantity;
        }
    }

    public synchronized void rollbackStock(int quantity) {
        if (lockedQuantity >= quantity) {
            lockedQuantity -= quantity;
        }
    }

    public synchronized String getSellerId() {
        return sellerId != null ? sellerId : "seller_retailnet";
    }

    public synchronized String getSellerName() {
        return sellerName != null ? sellerName : "RetailNet Electronics";
    }

    public synchronized boolean isFAssured() {
        return fAssured;
    }

    public synchronized double getCommissionRate() {
        return commissionRate > 0 ? commissionRate : 0.08;
    }

    public synchronized void setPrice(double newPrice) {
        this.price = newPrice;
        if (originalPrice > 0) {
            this.discountPercent = (int) Math.round(((originalPrice - newPrice) / originalPrice) * 100);
        }
    }

    public synchronized void setStockQuantity(int qty) {
        this.stockQuantity = Math.max(0, qty);
    }

    public synchronized void addStock(int qty) {
        this.stockQuantity += qty;
    }

    @Override
    public synchronized String toString() {
        return String.format("[%s] %-28s | ₹%-8.2f (MRP: ₹%.2f, %d%% off) | Rating: %.1f* | Avail: %d | Seller: %s",
                id, name, price, originalPrice, discountPercent, rating, getAvailableStock(), getSellerName());
    }
}
