package common;

import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class Order implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Status {
        PENDING,
        CONFIRMED,
        SHIPPED,
        OUT_FOR_DELIVERY,
        DELIVERED,
        CANCELLED,
        FAILED
    }

    private String orderId;
    private String userId;
    private List<CartItem> items;
    private double subtotalAmount;
    private double discountAmount;
    private double totalAmount;
    private String couponCode;
    private Status status;
    private Date orderDate;
    private String paymentTransactionId;
    private List<String> trackingHistory;
    private String estimatedDelivery;

    public Order(String orderId, String userId, List<CartItem> items, double totalAmount) {
        this.orderId = orderId;
        this.userId = userId;
        this.items = items;
        this.subtotalAmount = totalAmount;
        this.discountAmount = 0;
        this.totalAmount = totalAmount;
        this.couponCode = null;
        this.status = Status.PENDING;
        this.orderDate = new Date();
        this.trackingHistory = new ArrayList<>();
        this.estimatedDelivery = "Tomorrow by 9 PM";
    }

    // Getters
    public String getOrderId() { return orderId; }
    public String getUserId() { return userId; }
    public List<CartItem> getItems() { return items; }
    public double getSubtotalAmount() { return subtotalAmount; }
    public double getDiscountAmount() { return discountAmount; }
    public double getTotalAmount() { return totalAmount; }
    public String getCouponCode() { return couponCode; }
    public Status getStatus() { return status; }
    public Date getOrderDate() { return orderDate; }
    public String getPaymentTransactionId() { return paymentTransactionId; }
    public List<String> getTrackingHistory() { return trackingHistory; }
    public String getEstimatedDelivery() { return estimatedDelivery; }

    // Setters
    public void setStatus(Status status) { this.status = status; }
    public void setPaymentTransactionId(String paymentTransactionId) { this.paymentTransactionId = paymentTransactionId; }
    public void setDiscountAmount(double discountAmount) { this.discountAmount = discountAmount; }
    public void setCouponCode(String couponCode) { this.couponCode = couponCode; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }
    public void setSubtotalAmount(double subtotalAmount) { this.subtotalAmount = subtotalAmount; }
    public void setEstimatedDelivery(String estimatedDelivery) { this.estimatedDelivery = estimatedDelivery; }

    public void addTrackingEvent(String event) {
        String timestamp = new SimpleDateFormat("dd-MMM-yyyy HH:mm:ss").format(new Date());
        this.trackingHistory.add("[" + timestamp + "] " + event);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("====================================================\n"));
        sb.append(String.format("Order ID: %s | Status: %s | Date: %s\n", orderId, status, orderDate));
        sb.append(String.format("User: %s | Txn ID: %s\n", userId, paymentTransactionId != null ? paymentTransactionId : "N/A"));
        if (couponCode != null) {
            sb.append(String.format("Coupon: %s | Discount: ₹%.2f\n", couponCode, discountAmount));
        }
        sb.append("Items:\n");
        for (CartItem item : items) {
            sb.append(String.format("  * %s\n", item.toString()));
        }
        sb.append(String.format("Subtotal: ₹%.2f", subtotalAmount));
        if (discountAmount > 0) {
            sb.append(String.format(" | Discount: -₹%.2f", discountAmount));
        }
        sb.append(String.format(" | Total: ₹%.2f\n", totalAmount));
        sb.append(String.format("Estimated Delivery: %s\n", estimatedDelivery));
        sb.append(String.format("===================================================="));
        return sb.toString();
    }
}
