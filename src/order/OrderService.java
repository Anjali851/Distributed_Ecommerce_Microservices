package order;

import common.*;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * OrderService manages user carts, wishlists, coupon codes, order history with tracking,
 * and serves as the Two-Phase Commit (2PC) Distributed Transaction Coordinator during Checkout.
 */
public class OrderService {
    private final int port;
    private final Map<String, List<CartItem>> userCarts = new ConcurrentHashMap<>();
    private final Map<String, List<Order>> userOrders = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> userWishlists = new ConcurrentHashMap<>();
    private final ExecutorService threadPool = Executors.newCachedThreadPool();

    // Coupon codes: code -> discount percentage
    private final Map<String, Integer> validCoupons = new ConcurrentHashMap<>();
    // Active coupon applied per cart session: userId -> couponCode
    private final Map<String, String> activeCoupons = new ConcurrentHashMap<>();

    public OrderService(int port) {
        this.port = port;
        seedCoupons();
    }

    private void seedCoupons() {
        validCoupons.put("FLIPKART20", 20);
        validCoupons.put("WELCOME10", 10);
        validCoupons.put("SAVE15", 15);
        validCoupons.put("BIGBILLION", 25);
        validCoupons.put("STUDENT5",  5);
    }

    public void start() {
        System.out.println("===============================================================");
        System.out.println("📦 [Order Service & 2PC Coordinator] Starting on Port " + port + "...");
        System.out.println("   * Coordinator for Distributed Transactions (Catalog + Payment)");
        System.out.println("   * Wishlist Engine: Per-user product wishlist tracking enabled.");
        System.out.println("   * Coupon Engine: " + validCoupons.size() + " discount codes loaded.");
        System.out.println("   * Concurrency: Thread pool with synchronized 2PC execution.");
        System.out.println("===============================================================");

        KafkaEventBus.publish("system.lifecycle", 0, "ORDER_SERVICE_ONLINE",
                "Order Service & 2PC Coordinator started on port " + port);

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                threadPool.execute(() -> handleConnection(clientSocket));
            }
        } catch (Exception e) {
            System.err.println("[Order Service] Server error: " + e.getMessage());
        }
    }

    private void handleConnection(Socket socket) {
        try {
            socket.setSoTimeout(Constants.SOCKET_TIMEOUT_MS);
            ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

            Message request = (Message) in.readObject();
            System.out.printf("[Order Service] Received %s (ReqId: %s) from %s\n",
                    request.getType(), request.getRequestId(), request.getSender());

            Message response = processMessage(request);
            out.writeObject(response);
            out.flush();
        } catch (Exception e) {
            System.err.println("[Order Service] Error handling client: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private synchronized Message processMessage(Message request) {
        switch (request.getType()) {

            // ================= Cart Operations =================
            case ADD_TO_CART: {
                Map<String, Object> data = (Map<String, Object>) request.getPayload();
                String userId = (String) data.get("userId");
                Product product = (Product) data.get("product");
                int qty = ((Number) data.get("quantity")).intValue();

                List<CartItem> cart = userCarts.computeIfAbsent(userId, k -> new ArrayList<>());
                boolean itemFound = false;
                for (CartItem item : cart) {
                    if (item.getProduct().getId().equals(product.getId())) {
                        item.setQuantity(item.getQuantity() + qty);
                        itemFound = true;
                        break;
                    }
                }
                if (!itemFound) {
                    cart.add(new CartItem(product, qty));
                }

                KafkaEventBus.publish("cart.events", 0, "ITEM_ADDED",
                        "User " + userId + " added " + product.getName() + " (x" + qty + ") to cart");

                return Message.success(MessageType.RESPONSE_SUCCESS, "OrderService", request.getSender(),
                        cart, "Added " + product.getName() + " (x" + qty + ") to cart.");
            }

            case VIEW_CART: {
                String userId = (String) request.getPayload();
                List<CartItem> cart = userCarts.getOrDefault(userId, new ArrayList<>());
                return Message.success(MessageType.RESPONSE_SUCCESS, "OrderService", request.getSender(),
                        cart, "Cart fetched successfully (" + cart.size() + " items)");
            }

            case REMOVE_FROM_CART: {
                Map<String, Object> data = (Map<String, Object>) request.getPayload();
                String userId = (String) data.get("userId");
                String productId = (String) data.get("productId");

                List<CartItem> cart = userCarts.get(userId);
                if (cart != null) {
                    cart.removeIf(item -> item.getProduct().getId().equals(productId));
                }
                return Message.success(MessageType.RESPONSE_SUCCESS, "OrderService", request.getSender(),
                        cart, "Item removed from cart");
            }

            case CLEAR_CART: {
                String userId = (String) request.getPayload();
                userCarts.remove(userId);
                activeCoupons.remove(userId);
                return Message.success(MessageType.RESPONSE_SUCCESS, "OrderService", request.getSender(),
                        new ArrayList<CartItem>(), "Cart cleared");
            }

            // ================= Coupon System =================
            case APPLY_COUPON: {
                Map<String, Object> data = (Map<String, Object>) request.getPayload();
                String userId = (String) data.get("userId");
                String code = ((String) data.get("couponCode")).trim().toUpperCase();

                if (!validCoupons.containsKey(code)) {
                    return Message.error(MessageType.RESPONSE_ERROR, "OrderService", request.getSender(),
                            "Invalid coupon code: " + code + ". Try: FLIPKART20, BIGBILLION, WELCOME10");
                }

                int discountPct = validCoupons.get(code);
                activeCoupons.put(userId, code);

                List<CartItem> cart = userCarts.getOrDefault(userId, new ArrayList<>());
                double subtotal = cart.stream().mapToDouble(CartItem::getSubtotal).sum();
                double discount = subtotal * discountPct / 100.0;
                double total = subtotal - discount;

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("couponCode", code);
                result.put("discountPercent", discountPct);
                result.put("subtotal", subtotal);
                result.put("discountAmount", discount);
                result.put("finalTotal", total);

                KafkaEventBus.publish("cart.events", 0, "COUPON_APPLIED",
                        "User " + userId + " applied coupon " + code + " (-" + discountPct + "%, saving ₹" + String.format("%.2f", discount) + ")");

                return Message.success(MessageType.RESPONSE_SUCCESS, "OrderService", request.getSender(),
                        (java.io.Serializable) result,
                        "Coupon " + code + " applied! You save " + discountPct + "% (₹" + String.format("%.2f", discount) + ")");
            }

            // ================= Wishlist System =================
            case TOGGLE_WISHLIST: {
                Map<String, Object> data = (Map<String, Object>) request.getPayload();
                String userId = (String) data.get("userId");
                String productId = (String) data.get("productId");

                Set<String> wishlist = userWishlists.computeIfAbsent(userId, k -> new LinkedHashSet<>());
                boolean added;
                if (wishlist.contains(productId)) {
                    wishlist.remove(productId);
                    added = false;
                } else {
                    wishlist.add(productId);
                    added = true;
                }

                KafkaEventBus.publish("cart.events", 0, added ? "WISHLIST_ADDED" : "WISHLIST_REMOVED",
                        "User " + userId + (added ? " wishlisted " : " un-wishlisted ") + productId);

                return Message.success(MessageType.RESPONSE_SUCCESS, "OrderService", request.getSender(),
                        (java.io.Serializable) new ArrayList<>(wishlist),
                        added ? "Added to wishlist" : "Removed from wishlist");
            }

            case GET_WISHLIST: {
                String userId = (String) request.getPayload();
                Set<String> wishlist = userWishlists.getOrDefault(userId, new LinkedHashSet<>());
                return Message.success(MessageType.RESPONSE_SUCCESS, "OrderService", request.getSender(),
                        (java.io.Serializable) new ArrayList<>(wishlist),
                        "Wishlist fetched (" + wishlist.size() + " items)");
            }

            // ================= Order History & Tracking =================
            case VIEW_ORDERS: {
                String userId = (String) request.getPayload();
                List<Order> orders = userOrders.getOrDefault(userId, new ArrayList<>());
                return Message.success(MessageType.RESPONSE_SUCCESS, "OrderService", request.getSender(),
                        orders, "Orders retrieved (" + orders.size() + " orders)");
            }

            case GET_ORDER_TRACKING: {
                String orderId = (String) request.getPayload();
                Order found = null;
                for (List<Order> orders : userOrders.values()) {
                    for (Order o : orders) {
                        if (o.getOrderId().equals(orderId)) {
                            found = o;
                            break;
                        }
                    }
                    if (found != null) break;
                }
                if (found != null) {
                    return Message.success(MessageType.RESPONSE_SUCCESS, "OrderService", request.getSender(),
                            found, "Order tracking retrieved");
                }
                return Message.error(MessageType.RESPONSE_ERROR, "OrderService", request.getSender(),
                        "Order not found: " + orderId);
            }

            // ================= 2PC Checkout =================
            case CHECKOUT: {
                String userId = (String) request.getPayload();
                return executeTwoPhaseCommitCheckout(userId);
            }

            case HEARTBEAT:
                return Message.success(MessageType.RESPONSE_SUCCESS, "OrderService", request.getSender(),
                        "ALIVE", "Order service is operational");

            default:
                return Message.error(MessageType.RESPONSE_ERROR, "OrderService", request.getSender(),
                        "Unknown command: " + request.getType());
        }
    }

    /**
     * Executes the Two-Phase Commit (2PC) Protocol across CatalogService & PaymentService.
     * Supports coupon discounts applied before the payment prepare phase.
     */
    private Message executeTwoPhaseCommitCheckout(String userId) {
        List<CartItem> cart = userCarts.get(userId);
        if (cart == null || cart.isEmpty()) {
            return Message.error(MessageType.RESPONSE_ERROR, "OrderService", userId, "Cannot checkout an empty cart!");
        }

        double subtotal = cart.stream().mapToDouble(CartItem::getSubtotal).sum();
        double discountAmount = 0.0;
        String couponCode = activeCoupons.get(userId);

        if (couponCode != null && validCoupons.containsKey(couponCode)) {
            int discountPct = validCoupons.get(couponCode);
            discountAmount = subtotal * discountPct / 100.0;
        }

        double totalAmount = subtotal - discountAmount;
        String txnId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String orderId = "OD" + System.currentTimeMillis();

        System.out.println("\n----------------------------------------------------------------------");
        System.out.printf("⚡ [2PC COORDINATOR] Initiating Distributed Transaction for User: %s\n", userId);
        System.out.printf("   * Transaction ID: %s | Amount: ₹%.2f (Subtotal: ₹%.2f, Disc: ₹%.2f) | Items: %d\n",
                txnId, totalAmount, subtotal, discountAmount, cart.size());
        System.out.println("----------------------------------------------------------------------");

        KafkaEventBus.publish("orders.events", 0, "2PC_INITIATED",
                "Txn " + txnId + " started by Coordinator for " + userId +
                " (Items: " + cart.size() + ", Payable: ₹" + String.format("%.2f", totalAmount) + ")");

        // Phase 1: PREPARE PHASE
        System.out.println(">>> [2PC Phase 1: PREPARE] Sending PREPARE to Participants...");

        Message catalogPrepareReq = new Message(MessageType.TWO_PC_PREPARE_STOCK, "OrderCoordinator", "CatalogService", new ArrayList<>(cart));
        overrideRequestId(catalogPrepareReq, txnId);
        Message catalogVoteMsg = sendSocketRPC(Constants.HOST, Constants.CATALOG_PORT, catalogPrepareReq);

        Map<String, Object> paymentPayload = new HashMap<>();
        paymentPayload.put("userId", userId);
        paymentPayload.put("amount", totalAmount);
        Message paymentPrepareReq = new Message(MessageType.TWO_PC_PREPARE_PAYMENT, "OrderCoordinator", "PaymentService", paymentPayload);
        overrideRequestId(paymentPrepareReq, txnId);
        Message paymentVoteMsg = sendSocketRPC(Constants.HOST, Constants.PAYMENT_PORT, paymentPrepareReq);

        TransactionVote catalogVote = (catalogVoteMsg != null && catalogVoteMsg.getPayload() instanceof TransactionVote)
                ? (TransactionVote) catalogVoteMsg.getPayload() : TransactionVote.VOTE_ABORT;
        TransactionVote paymentVote = (paymentVoteMsg != null && paymentVoteMsg.getPayload() instanceof TransactionVote)
                ? (TransactionVote) paymentVoteMsg.getPayload() : TransactionVote.VOTE_ABORT;

        System.out.printf("   [2PC Vote Received] CatalogService: %s (%s)\n",
                catalogVote, catalogVoteMsg != null ? catalogVoteMsg.getMessage() : "NO_RESPONSE");
        System.out.printf("   [2PC Vote Received] PaymentService: %s (%s)\n",
                paymentVote, paymentVoteMsg != null ? paymentVoteMsg.getMessage() : "NO_RESPONSE");

        // Phase 2: DECISION
        if (catalogVote == TransactionVote.VOTE_COMMIT && paymentVote == TransactionVote.VOTE_COMMIT) {
            System.out.println(">>> [2PC Phase 2: GLOBAL COMMIT] Both nodes voted YES. Broadcasting COMMIT...");

            Message catalogCommitReq = new Message(MessageType.TWO_PC_COMMIT, "OrderCoordinator", "CatalogService", null);
            overrideRequestId(catalogCommitReq, txnId);
            sendSocketRPC(Constants.HOST, Constants.CATALOG_PORT, catalogCommitReq);

            Message paymentCommitReq = new Message(MessageType.TWO_PC_COMMIT, "OrderCoordinator", "PaymentService", null);
            overrideRequestId(paymentCommitReq, txnId);
            Message paymentCommitRes = sendSocketRPC(Constants.HOST, Constants.PAYMENT_PORT, paymentCommitReq);

            String paymentRef = (paymentCommitRes != null && paymentCommitRes.getPayload() instanceof String)
                    ? (String) paymentCommitRes.getPayload() : "FK-PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

            // Build confirmed order with full tracking
            Order confirmedOrder = new Order(orderId, userId, new ArrayList<>(cart), totalAmount);
            confirmedOrder.setSubtotalAmount(subtotal);
            confirmedOrder.setDiscountAmount(discountAmount);
            confirmedOrder.setTotalAmount(totalAmount);
            if (couponCode != null) confirmedOrder.setCouponCode(couponCode);
            confirmedOrder.setStatus(Order.Status.CONFIRMED);
            confirmedOrder.setPaymentTransactionId(paymentRef);

            // Seed tracking history
            confirmedOrder.addTrackingEvent("Order placed successfully. Payment ref: " + paymentRef);
            confirmedOrder.addTrackingEvent("Seller has been notified. Order is being packed.");
            confirmedOrder.setEstimatedDelivery(getEstimatedDelivery());

            userOrders.computeIfAbsent(userId, k -> new ArrayList<>()).add(confirmedOrder);
            userCarts.remove(userId);
            activeCoupons.remove(userId);

            KafkaEventBus.publish("orders.events", 0, "ORDER_CONFIRMED",
                    "Txn " + txnId + " -> Order " + orderId + " Confirmed! (Amount: ₹" +
                    String.format("%.2f", totalAmount) + ", Ref: " + paymentRef + ")");
            KafkaEventBus.publish("notifications.events", 3, "SMS_EMAIL_DISPATCHED",
                    "SMS sent to " + userId + ": 'Your Flipkart order " + orderId + " is confirmed! Expected delivery " +
                    confirmedOrder.getEstimatedDelivery() + ".'");

            System.out.println("✔ [2PC SUCCESS] Distributed Transaction Committed! Order placed: " + orderId);
            System.out.println("----------------------------------------------------------------------\n");

            return Message.success(MessageType.RESPONSE_SUCCESS, "OrderService", userId, confirmedOrder,
                    "🎉 Order Confirmed! (2PC Global Commit completed. Payment Ref: " + paymentRef + ")");

        } else {
            System.out.println("❌ [2PC Phase 2: GLOBAL ROLLBACK] Abort condition detected. Sending ROLLBACK...");

            Message catalogRollbackReq = new Message(MessageType.TWO_PC_ROLLBACK, "OrderCoordinator", "CatalogService", null);
            overrideRequestId(catalogRollbackReq, txnId);
            sendSocketRPC(Constants.HOST, Constants.CATALOG_PORT, catalogRollbackReq);

            Message paymentRollbackReq = new Message(MessageType.TWO_PC_ROLLBACK, "OrderCoordinator", "PaymentService", null);
            overrideRequestId(paymentRollbackReq, txnId);
            sendSocketRPC(Constants.HOST, Constants.PAYMENT_PORT, paymentRollbackReq);

            String reason = "";
            if (catalogVote != TransactionVote.VOTE_COMMIT)
                reason += "[Catalog: " + (catalogVoteMsg != null ? catalogVoteMsg.getMessage() : "Unreachable") + "] ";
            if (paymentVote != TransactionVote.VOTE_COMMIT)
                reason += "[Payment: " + (paymentVoteMsg != null ? paymentVoteMsg.getMessage() : "Unreachable") + "]";

            System.out.println("⚠️ [2PC ABORT] Distributed Transaction Aborted & Rolled Back. Reason: " + reason);
            System.out.println("----------------------------------------------------------------------\n");

            return Message.error(MessageType.RESPONSE_ERROR, "OrderService", userId,
                    "Checkout Failed! (2PC Abort & Rollback). Reason: " + reason);
        }
    }

    private String getEstimatedDelivery() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 2);
        return new SimpleDateFormat("EEE, dd MMM").format(cal.getTime()) + " by 9 PM";
    }

    private void overrideRequestId(Message msg, String requestId) {
        try {
            java.lang.reflect.Field field = Message.class.getDeclaredField("requestId");
            field.setAccessible(true);
            field.set(msg, requestId);
        } catch (Exception ignored) {}
    }

    private Message sendSocketRPC(String host, int targetPort, Message req) {
        try (Socket socket = new Socket(host, targetPort)) {
            socket.setSoTimeout(Constants.SOCKET_TIMEOUT_MS);
            ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
            out.writeObject(req);
            out.flush();
            return (Message) in.readObject();
        } catch (Exception e) {
            System.err.printf("   [RPC Error] Failed to contact service on port %d: %s\n", targetPort, e.getMessage());
            return null;
        }
    }

    public static void main(String[] args) {
        int port = Constants.ORDER_PORT;
        if (args.length > 0) {
            try { port = Integer.parseInt(args[0]); } catch (NumberFormatException ignored) {}
        }
        new OrderService(port).start();
    }
}
