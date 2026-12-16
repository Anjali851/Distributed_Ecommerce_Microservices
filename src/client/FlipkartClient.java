package client;

import common.*;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.*;

/**
 * FlipkartClient provides an interactive e-commerce console interface
 * communicating directly with the API Gateway over TCP Sockets.
 */
public class FlipkartClient {
    private String currentUserId = "user1";
    private final Scanner scanner = new Scanner(System.in);

    public void start() {
        printBanner();
        promptUserLogin();

        boolean running = true;
        while (running) {
            printMenu();
            System.out.print("👉 Enter your choice: ");
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    viewCatalog();
                    break;
                case "2":
                    searchProducts();
                    break;
                case "3":
                    addToCart();
                    break;
                case "4":
                    viewCart();
                    break;
                case "5":
                    removeFromCart();
                    break;
                case "6":
                    checkout();
                    break;
                case "7":
                    viewWallet();
                    break;
                case "8":
                    addWalletFunds();
                    break;
                case "9":
                    viewOrderHistory();
                    break;
                case "10":
                    switchUser();
                    break;
                case "11":
                    runAutomated2PCDemo();
                    break;
                case "0":
                    System.out.println("\n👋 Thank you for shopping on Flipkart! Goodbye.");
                    running = false;
                    break;
                default:
                    System.out.println("❌ Invalid choice. Please try again.");
            }
            System.out.println();
        }
    }

    private void printBanner() {
        System.out.println("==========================================================================");
        System.out.println("        🛒 FLIPKART DISTRIBUTED E-COMMERCE PLATFORM (JAVA SOCKETS)        ");
        System.out.println("        Architecture: API Gateway -> Microservices + 2PC Coordinator      ");
        System.out.println("==========================================================================");
    }

    private void promptUserLogin() {
        System.out.print("👤 Enter your Customer User ID (or press Enter for 'user1'): ");
        String input = scanner.nextLine().trim();
        if (!input.isEmpty()) {
            this.currentUserId = input;
        }
        System.out.println("✔ Logged in as: " + this.currentUserId);
    }

    private void switchUser() {
        System.out.print("👤 Enter new User ID (e.g., user1 [Rich], user2 [Low Balance]): ");
        String input = scanner.nextLine().trim();
        if (!input.isEmpty()) {
            this.currentUserId = input;
            System.out.println("✔ Switched active session to: " + this.currentUserId);
        }
    }

    private void printMenu() {
        System.out.println("--------------------------------------------------------------------------");
        System.out.println("ACTIVE USER: [" + currentUserId + "]");
        System.out.println(" [1] 🛍️  Browse All Products");
        System.out.println(" [2] 🔍 Search Products by Keyword / Category");
        System.out.println(" [3] ➕ Add Item to Cart");
        System.out.println(" [4] 🛒 View My Shopping Cart");
        System.out.println(" [5] ❌ Remove Item from Cart");
        System.out.println(" [6] ⚡ Checkout (Triggers Two-Phase Commit Distributed Transaction)");
        System.out.println(" [7] 💳 View Wallet Balance");
        System.out.println(" [8] 💰 Add Funds to Wallet");
        System.out.println(" [9] 📜 View Order History");
        System.out.println(" [10] 🔄 Switch User Account");
        System.out.println(" [11] 🧪 Run Automated 2PC Distributed Transaction Demonstration");
        System.out.println(" [0]  🚪 Exit Application");
        System.out.println("--------------------------------------------------------------------------");
    }

    @SuppressWarnings("unchecked")
    private void viewCatalog() {
        System.out.println("\n--- [Flipkart Product Catalog] ---");
        Message req = new Message(MessageType.GET_CATALOG, currentUserId, "ApiGateway", null);
        Message res = sendRequest(req);

        if (res != null && res.isSuccess() && res.getPayload() instanceof List) {
            List<Product> products = (List<Product>) res.getPayload();
            displayProductTable(products);
        } else {
            System.out.println("❌ Failed to fetch catalog: " + (res != null ? res.getMessage() : "No response"));
        }
    }

    @SuppressWarnings("unchecked")
    private void searchProducts() {
        System.out.print("🔍 Enter search keyword (e.g. 'iPhone', 'Mobiles', 'Sony'): ");
        String keyword = scanner.nextLine().trim();
        if (keyword.isEmpty()) return;

        Message req = new Message(MessageType.SEARCH_PRODUCT, currentUserId, "ApiGateway", keyword);
        Message res = sendRequest(req);

        if (res != null && res.isSuccess() && res.getPayload() instanceof List) {
            List<Product> products = (List<Product>) res.getPayload();
            if (products.isEmpty()) {
                System.out.println("⚠️ No products found matching '" + keyword + "'.");
            } else {
                displayProductTable(products);
            }
        } else {
            System.out.println("❌ Search error: " + (res != null ? res.getMessage() : "No response"));
        }
    }

    private void displayProductTable(List<Product> products) {
        System.out.printf("%-12s | %-30s | %-12s | %-12s | %-12s\n",
                "Product ID", "Product Name", "Category", "Price", "Available Stock");
        System.out.println("-------------------------------------------------------------------------------------");
        for (Product p : products) {
            System.out.printf("%-12s | %-30s | %-12s | ₹%-11.2f | %-12d\n",
                    p.getId(), p.getName(), p.getCategory(), p.getPrice(), p.getAvailableStock());
        }
    }

    private void addToCart() {
        System.out.print("Enter Product ID to add (e.g. FK-MOB-101): ");
        String prodId = scanner.nextLine().trim().toUpperCase();

        // Check product details first
        Message prodReq = new Message(MessageType.GET_PRODUCT_DETAILS, currentUserId, "ApiGateway", prodId);
        Message prodRes = sendRequest(prodReq);

        if (prodRes == null || !prodRes.isSuccess() || !(prodRes.getPayload() instanceof Product)) {
            System.out.println("❌ Product not found with ID: " + prodId);
            return;
        }

        Product product = (Product) prodRes.getPayload();
        System.out.printf("Selected: %s (Price: ₹%.2f, Available: %d)\n",
                product.getName(), product.getPrice(), product.getAvailableStock());

        System.out.print("Enter Quantity to add: ");
        int qty;
        try {
            qty = Integer.parseInt(scanner.nextLine().trim());
            if (qty <= 0) {
                System.out.println("❌ Quantity must be at least 1.");
                return;
            }
        } catch (NumberFormatException e) {
            System.out.println("❌ Invalid quantity entered.");
            return;
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("userId", currentUserId);
        payload.put("product", product);
        payload.put("quantity", qty);

        Message addReq = new Message(MessageType.ADD_TO_CART, currentUserId, "ApiGateway", payload);
        Message addRes = sendRequest(addReq);

        if (addRes != null && addRes.isSuccess()) {
            System.out.println("✔ " + addRes.getMessage());
        } else {
            System.out.println("❌ Failed to add to cart: " + (addRes != null ? addRes.getMessage() : "Error"));
        }
    }

    @SuppressWarnings("unchecked")
    private void viewCart() {
        System.out.println("\n--- [🛒 My Shopping Cart] ---");
        Message req = new Message(MessageType.VIEW_CART, currentUserId, "ApiGateway", currentUserId);
        Message res = sendRequest(req);

        if (res != null && res.isSuccess() && res.getPayload() instanceof List) {
            List<CartItem> cart = (List<CartItem>) res.getPayload();
            if (cart.isEmpty()) {
                System.out.println("🛒 Your cart is currently empty.");
                return;
            }

            double total = 0;
            System.out.printf("%-12s | %-30s | %-8s | %-12s | %-12s\n",
                    "Product ID", "Item Name", "Qty", "Unit Price", "Subtotal");
            System.out.println("----------------------------------------------------------------------------------");
            for (CartItem item : cart) {
                System.out.printf("%-12s | %-30s | %-8d | ₹%-11.2f | ₹%-11.2f\n",
                        item.getProduct().getId(), item.getProduct().getName(),
                        item.getQuantity(), item.getProduct().getPrice(), item.getSubtotal());
                total += item.getSubtotal();
            }
            System.out.println("----------------------------------------------------------------------------------");
            System.out.printf("TOTAL PAYABLE: ₹%.2f\n", total);
        } else {
            System.out.println("❌ Failed to retrieve cart: " + (res != null ? res.getMessage() : "No response"));
        }
    }

    private void removeFromCart() {
        System.out.print("Enter Product ID to remove from cart: ");
        String prodId = scanner.nextLine().trim().toUpperCase();

        Map<String, Object> payload = new HashMap<>();
        payload.put("userId", currentUserId);
        payload.put("productId", prodId);

        Message req = new Message(MessageType.REMOVE_FROM_CART, currentUserId, "ApiGateway", payload);
        Message res = sendRequest(req);

        if (res != null && res.isSuccess()) {
            System.out.println("✔ " + res.getMessage());
        } else {
            System.out.println("❌ Failed to remove item: " + (res != null ? res.getMessage() : "Error"));
        }
    }

    private void checkout() {
        System.out.println("\n==========================================================================");
        System.out.println("🚀 INITIATING CHECKOUT WITH 2-PHASE COMMIT (2PC) PROTOCOL");
        System.out.println("   Phase 1 (Prepare): Reserve Stock with Catalog + Lock Funds with Payment");
        System.out.println("   Phase 2 (Commit/Rollback): Atomically finalize or abort across network");
        System.out.println("==========================================================================");

        Message req = new Message(MessageType.CHECKOUT, currentUserId, "ApiGateway", currentUserId);
        Message res = sendRequest(req);

        if (res != null && res.isSuccess()) {
            System.out.println("✔ SUCCESS: " + res.getMessage());
            if (res.getPayload() instanceof Order) {
                Order order = (Order) res.getPayload();
                System.out.println(order.toString());
            }
        } else {
            System.out.println("❌ CHECKOUT FAILED (2PC Abort): " + (res != null ? res.getMessage() : "No response"));
        }
    }

    private void viewWallet() {
        Message req = new Message(MessageType.GET_WALLET_BALANCE, currentUserId, "ApiGateway", currentUserId);
        Message res = sendRequest(req);

        if (res != null && res.isSuccess()) {
            double balance = (double) res.getPayload();
            System.out.printf("💳 Wallet Balance for [%s]: ₹%.2f\n", currentUserId, balance);
        } else {
            System.out.println("❌ Failed to fetch wallet: " + (res != null ? res.getMessage() : "Error"));
        }
    }

    private void addWalletFunds() {
        System.out.print("Enter amount in ₹ to add: ");
        try {
            double amount = Double.parseDouble(scanner.nextLine().trim());
            if (amount <= 0) {
                System.out.println("❌ Amount must be positive.");
                return;
            }
            Map<String, Object> payload = new HashMap<>();
            payload.put("userId", currentUserId);
            payload.put("amount", amount);

            Message req = new Message(MessageType.ADD_WALLET_FUNDS, currentUserId, "ApiGateway", payload);
            Message res = sendRequest(req);
            if (res != null && res.isSuccess()) {
                System.out.println("✔ " + res.getMessage() + ". New Balance: ₹" + res.getPayload());
            }
        } catch (NumberFormatException e) {
            System.out.println("❌ Invalid amount.");
        }
    }

    @SuppressWarnings("unchecked")
    private void viewOrderHistory() {
        System.out.println("\n--- [📜 Order History for " + currentUserId + "] ---");
        Message req = new Message(MessageType.VIEW_ORDERS, currentUserId, "ApiGateway", currentUserId);
        Message res = sendRequest(req);

        if (res != null && res.isSuccess() && res.getPayload() instanceof List) {
            List<Order> orders = (List<Order>) res.getPayload();
            if (orders.isEmpty()) {
                System.out.println("No past orders found.");
            } else {
                for (Order order : orders) {
                    System.out.println(order.toString());
                }
            }
        } else {
            System.out.println("❌ Failed to fetch order history.");
        }
    }

    /**
     * Automated test demonstrating both 2PC Success and 2PC Abort & Rollback.
     */
    private void runAutomated2PCDemo() {
        System.out.println("\n==========================================================================");
        System.out.println("🧪 RUNNING AUTOMATED 2-PHASE COMMIT (2PC) PROTOCOL DEMONSTRATION");
        System.out.println("==========================================================================");

        // Scenario 1: Insufficient Balance Rollback test
        System.out.println("\n[TEST CASE 1] Simulating 2PC Transaction ABORT due to Insufficient Funds:");
        System.out.println("Step 1: Switching to user 'user2' (Balance: ₹5,000)...");
        this.currentUserId = "user2";

        System.out.println("Step 2: Adding Expensive MacBook Air (₹114,900) to Cart...");
        Message prodReq = new Message(MessageType.GET_PRODUCT_DETAILS, "user2", "ApiGateway", "FK-LAP-201");
        Message prodRes = sendRequest(prodReq);
        if (prodRes != null && prodRes.getPayload() instanceof Product) {
            Product macbook = (Product) prodRes.getPayload();
            Map<String, Object> addPayload = new HashMap<>();
            addPayload.put("userId", "user2");
            addPayload.put("product", macbook);
            addPayload.put("quantity", 1);
            sendRequest(new Message(MessageType.ADD_TO_CART, "user2", "ApiGateway", addPayload));
        }

        System.out.println("Step 3: Triggering Checkout -> Watch 2PC Rollback in Action:");
        checkout();

        // Scenario 2: Successful 2PC Commit
        System.out.println("\n[TEST CASE 2] Simulating Successful 2PC Transaction COMMIT:");
        System.out.println("Step 1: Switching to user 'user1' (Balance: ₹150,000)...");
        this.currentUserId = "user1";

        System.out.println("Step 2: Adding Sony Headphones (₹26,990) to Cart...");
        Message prodReq2 = new Message(MessageType.GET_PRODUCT_DETAILS, "user1", "ApiGateway", "FK-AUD-301");
        Message prodRes2 = sendRequest(prodReq2);
        if (prodRes2 != null && prodRes2.getPayload() instanceof Product) {
            Product sony = (Product) prodRes2.getPayload();
            Map<String, Object> addPayload2 = new HashMap<>();
            addPayload2.put("userId", "user1");
            addPayload2.put("product", sony);
            addPayload2.put("quantity", 1);
            sendRequest(new Message(MessageType.ADD_TO_CART, "user1", "ApiGateway", addPayload2));
        }

        System.out.println("Step 3: Triggering Checkout -> Watch 2PC Commit in Action:");
        checkout();

        System.out.println("==========================================================================");
        System.out.println("✔ Automated 2PC Demonstration completed successfully!");
        System.out.println("==========================================================================");
    }

    private Message sendRequest(Message request) {
        try (Socket socket = new Socket(Constants.HOST, Constants.GATEWAY_PORT)) {
            socket.setSoTimeout(Constants.SOCKET_TIMEOUT_MS);
            ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

            out.writeObject(request);
            out.flush();

            return (Message) in.readObject();
        } catch (Exception e) {
            System.err.println("⚠️ Communication Error via API Gateway: " + e.getMessage());
            return null;
        }
    }

    public static void main(String[] args) {
        new FlipkartClient().start();
    }
}
