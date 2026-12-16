package web;

import com.sun.net.httpserver.Filter;
import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import common.*;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * FlipkartWebServer serves the interactive Web UI on Port 8080 and transparently
 * proxies all web actions to the distributed Java Socket API Gateway (Port 8000).
 */
public class FlipkartWebServer {
    private final int webPort;
    private final String webDir;

    public FlipkartWebServer(int webPort, String webDir) {
        this.webPort = webPort;
        this.webDir = webDir;
    }

    public void start() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(webPort), 0);
            server.setExecutor(Executors.newCachedThreadPool());

            Filter corsFilter = new CorsFilter();

            // Static Web UI
            server.createContext("/", new StaticFileHandler(webDir));

            // Catalog APIs
            registerApi(server, "/api/catalog",        new CatalogApiHandler(), corsFilter);
            registerApi(server, "/api/search",         new SearchApiHandler(), corsFilter);
            registerApi(server, "/api/product",        new ProductDetailApiHandler(), corsFilter);
            registerApi(server, "/api/reviews",        new ReviewsApiHandler(), corsFilter);
            registerApi(server, "/api/review/add",     new AddReviewApiHandler(), corsFilter);
            registerApi(server, "/api/hashring",       new HashRingApiHandler(), corsFilter);

            // Cart APIs
            registerApi(server, "/api/cart",           new CartApiHandler(), corsFilter);
            registerApi(server, "/api/cart/add",       new AddCartApiHandler(), corsFilter);
            registerApi(server, "/api/cart/remove",    new RemoveCartApiHandler(), corsFilter);
            registerApi(server, "/api/coupon",         new ApplyCouponApiHandler(), corsFilter);

            // Order APIs
            registerApi(server, "/api/checkout",       new CheckoutApiHandler(), corsFilter);
            registerApi(server, "/api/orders",         new ViewOrdersApiHandler(), corsFilter);
            registerApi(server, "/api/order/track",    new OrderTrackingApiHandler(), corsFilter);

            // Wishlist APIs
            registerApi(server, "/api/wishlist",       new WishlistApiHandler(), corsFilter);
            registerApi(server, "/api/wishlist/toggle",new WishlistToggleApiHandler(), corsFilter);

            // Wallet APIs
            registerApi(server, "/api/wallet",         new WalletApiHandler(), corsFilter);
            registerApi(server, "/api/wallet/fund",    new FundWalletApiHandler(), corsFilter);

            // Auth APIs
            registerApi(server, "/api/auth/login",     new AuthLoginApiHandler(), corsFilter);
            registerApi(server, "/api/auth/register",  new AuthRegisterApiHandler(), corsFilter);

            // Seller / Supplier APIs
            registerApi(server, "/api/seller/products",    new SellerProductsApiHandler(), corsFilter);
            registerApi(server, "/api/seller/add-product", new SellerAddProductApiHandler(), corsFilter);
            registerApi(server, "/api/seller/update-stock",new SellerUpdateStockApiHandler(), corsFilter);
            registerApi(server, "/api/seller/finances",    new SellerFinancesApiHandler(), corsFilter);

            // System APIs
            registerApi(server, "/api/stress-test",    new StressTestApiHandler(), corsFilter);
            registerApi(server, "/api/events",         new EventLogApiHandler(), corsFilter);
            registerApi(server, "/api/admin/directory",new AdminDirectoryApiHandler(), corsFilter);

            server.start();
            System.out.println("==========================================================================");
            System.out.println("🌐 [Flipkart Web Dashboard] Running at: http://localhost:" + webPort);
            System.out.println("   * Bridges Browser HTTP -> Java TCP Sockets (Gateway: " + Constants.GATEWAY_PORT + ")");
            System.out.println("   * All new APIs: Reviews, Wishlist, Coupons, Tracking, HashRing, EventLog");
            System.out.println("==========================================================================");

            KafkaEventBus.publish("system.lifecycle", 0, "WEB_SERVER_ONLINE",
                    "Web UI started on port " + webPort + " | All 20 REST endpoints active");

        } catch (Exception e) {
            System.err.println("[Web Server Error] Could not start: " + e.getMessage());
        }
    }

    private void registerApi(HttpServer server, String path, HttpHandler handler, Filter corsFilter) {
        com.sun.net.httpserver.HttpContext ctx = server.createContext(path, handler);
        if (corsFilter != null) {
            ctx.getFilters().add(corsFilter);
        }
    }

    // ===== CORS Filter =====
    private static class CorsFilter extends com.sun.net.httpserver.Filter {
        @Override
        public void doFilter(HttpExchange exchange, Chain chain) throws IOException {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS, PUT, DELETE");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With");
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            chain.doFilter(exchange);
        }

        @Override
        public String description() {
            return "CORS Filter";
        }
    }

    // ===== Static File Handler =====
    private static class StaticFileHandler implements HttpHandler {
        private final String baseDir;
        StaticFileHandler(String baseDir) { this.baseDir = baseDir; }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            // Never return index.html for unmatched API paths
            if (path.startsWith("/api/")) {
                sendJsonResponse(exchange, errorJson("API endpoint not found: " + path));
                return;
            }
            if (path.equals("/") || path.isEmpty()) path = "/index.html";
            File file = new File(baseDir + path);
            if (!file.exists() || file.isDirectory()) file = new File(baseDir + "/index.html");
            byte[] bytes = Files.readAllBytes(file.toPath());
            String ct = path.endsWith(".css") ? "text/css" : path.endsWith(".js") ? "application/javascript" : "text/html; charset=UTF-8";
            exchange.getResponseHeaders().set("Content-Type", ct);
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
        }
    }

    // ===== Catalog =====
    private static class CatalogApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            Message res = sendSocketGateway(new Message(MessageType.GET_CATALOG, "WebUser", "ApiGateway", null));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Gateway unreachable"));
        }
    }

    private static class SearchApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            String q = getQueryParam(e.getRequestURI().getQuery(), "q");
            Message res = sendSocketGateway(new Message(MessageType.SEARCH_PRODUCT, "WebUser", "ApiGateway", q));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Gateway unreachable"));
        }
    }

    private static class ProductDetailApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            String id = getQueryParam(e.getRequestURI().getQuery(), "id");
            Message res = sendSocketGateway(new Message(MessageType.GET_PRODUCT_DETAILS, "WebUser", "ApiGateway", id));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Product not found"));
        }
    }

    private static class ReviewsApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            String productId = getQueryParam(e.getRequestURI().getQuery(), "productId");
            Message res = sendSocketGateway(new Message(MessageType.GET_PRODUCT_REVIEWS, "WebUser", "ApiGateway", productId));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Reviews unavailable"));
        }
    }

    private static class AddReviewApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            String body = readBody(e);
            String userId = extractJsonString(body, "userId", "guest");
            String productId = extractJsonString(body, "productId", "");
            int rating = extractJsonInt(body, "rating", 5);
            String comment = extractJsonString(body, "comment", "");

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("userId", userId);
            payload.put("productId", productId);
            payload.put("rating", rating);
            payload.put("comment", comment);

            Message res = sendSocketGateway(new Message(MessageType.ADD_PRODUCT_REVIEW, userId, "ApiGateway", payload));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Failed to add review"));
        }
    }

    private static class HashRingApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            Message res = sendSocketGateway(new Message(MessageType.GET_HASH_RING, "WebUser", "ApiGateway", null));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Hash ring unavailable"));
        }
    }

    // ===== Cart =====
    private static class CartApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            String userId = getQueryParam(e.getRequestURI().getQuery(), "userId");
            if (userId == null) userId = "user1";
            Message res = sendSocketGateway(new Message(MessageType.VIEW_CART, userId, "ApiGateway", userId));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Gateway unreachable"));
        }
    }

    private static class AddCartApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            if (!"POST".equalsIgnoreCase(e.getRequestMethod())) { e.sendResponseHeaders(405, -1); return; }
            String body = readBody(e);
            String userId = extractJsonString(body, "userId", "user1");
            String prodId = extractJsonString(body, "productId", "");
            int qty = extractJsonInt(body, "quantity", 1);

            Message prodRes = sendSocketGateway(new Message(MessageType.GET_PRODUCT_DETAILS, userId, "ApiGateway", prodId));
            if (prodRes != null && prodRes.isSuccess() && prodRes.getPayload() instanceof Product) {
                Map<String, Object> payload = new HashMap<>();
                payload.put("userId", userId);
                payload.put("product", prodRes.getPayload());
                payload.put("quantity", qty);
                Message addRes = sendSocketGateway(new Message(MessageType.ADD_TO_CART, userId, "ApiGateway", payload));
                sendJsonResponse(e, addRes != null ? serializeMessage(addRes) : errorJson("Failed to add to cart"));
            } else {
                sendJsonResponse(e, errorJson("Product not found: " + prodId));
            }
        }
    }

    private static class RemoveCartApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            String body = readBody(e);
            String userId = extractJsonString(body, "userId", "user1");
            String prodId = extractJsonString(body, "productId", "");
            Map<String, Object> payload = new HashMap<>();
            payload.put("userId", userId);
            payload.put("productId", prodId);
            Message res = sendSocketGateway(new Message(MessageType.REMOVE_FROM_CART, userId, "ApiGateway", payload));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Failed to remove item"));
        }
    }

    private static class ApplyCouponApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            String body = readBody(e);
            String userId = extractJsonString(body, "userId", "user1");
            String couponCode = extractJsonString(body, "couponCode", "");
            Map<String, Object> payload = new HashMap<>();
            payload.put("userId", userId);
            payload.put("couponCode", couponCode);
            Message res = sendSocketGateway(new Message(MessageType.APPLY_COUPON, userId, "ApiGateway", payload));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Coupon service unavailable"));
        }
    }

    // ===== Checkout & Orders =====
    private static class CheckoutApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            String body = readBody(e);
            String userId = extractJsonString(body, "userId", "user1");
            Message res = sendSocketGateway(new Message(MessageType.CHECKOUT, userId, "ApiGateway", userId));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Checkout failed"));
        }
    }

    private static class ViewOrdersApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            String userId = getQueryParam(e.getRequestURI().getQuery(), "userId");
            if (userId == null) userId = "user1";
            Message res = sendSocketGateway(new Message(MessageType.VIEW_ORDERS, userId, "ApiGateway", userId));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Orders unavailable"));
        }
    }

    private static class OrderTrackingApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            String orderId = getQueryParam(e.getRequestURI().getQuery(), "orderId");
            Message res = sendSocketGateway(new Message(MessageType.GET_ORDER_TRACKING, "WebUser", "ApiGateway", orderId));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Order not found"));
        }
    }

    // ===== Wishlist =====
    private static class WishlistApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            String userId = getQueryParam(e.getRequestURI().getQuery(), "userId");
            if (userId == null) userId = "user1";
            Message res = sendSocketGateway(new Message(MessageType.GET_WISHLIST, userId, "ApiGateway", userId));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Wishlist unavailable"));
        }
    }

    private static class WishlistToggleApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            String body = readBody(e);
            String userId = extractJsonString(body, "userId", "user1");
            String productId = extractJsonString(body, "productId", "");
            Map<String, Object> payload = new HashMap<>();
            payload.put("userId", userId);
            payload.put("productId", productId);
            Message res = sendSocketGateway(new Message(MessageType.TOGGLE_WISHLIST, userId, "ApiGateway", payload));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Wishlist update failed"));
        }
    }

    // ===== Wallet =====
    private static class WalletApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            String userId = getQueryParam(e.getRequestURI().getQuery(), "userId");
            if (userId == null) userId = "user1";
            Message res = sendSocketGateway(new Message(MessageType.GET_WALLET_BALANCE, userId, "ApiGateway", userId));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Wallet error"));
        }
    }

    private static class FundWalletApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            String body = readBody(e);
            String userId = extractJsonString(body, "userId", "user1");
            double amount = extractJsonDouble(body, "amount", 10000.0);
            Map<String, Object> payload = new HashMap<>();
            payload.put("userId", userId);
            payload.put("amount", amount);
            Message res = sendSocketGateway(new Message(MessageType.ADD_WALLET_FUNDS, userId, "ApiGateway", payload));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Failed to fund wallet"));
        }
    }

    // ===== Event Log (Kafka simulation) =====
    private static class EventLogApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            List<Map<String, String>> events = KafkaEventBus.getRecentEvents(50);
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < events.size(); i++) {
                Map<String, String> ev = events.get(i);
                sb.append("{");
                sb.append("\"timestamp\":\"").append(escapeJson(ev.get("timestamp"))).append("\",");
                sb.append("\"topic\":\"").append(escapeJson(ev.get("topic"))).append("\",");
                sb.append("\"partition\":").append(ev.get("partition")).append(",");
                sb.append("\"eventType\":\"").append(escapeJson(ev.get("eventType"))).append("\",");
                sb.append("\"message\":\"").append(escapeJson(ev.get("message"))).append("\"");
                sb.append("}");
                if (i < events.size() - 1) sb.append(",");
            }
            sb.append("]");
            String json = "{\"success\":true,\"message\":\"Events fetched\",\"payload\":" + sb + "}";
            sendJsonResponse(e, json);
        }
    }

    // ===== Flash Sale Stress Test =====
    private static class StressTestApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            int concurrentUsers = 10;
            String targetProduct = "FK-APP-501";

            ExecutorService exec = Executors.newFixedThreadPool(concurrentUsers);
            CountDownLatch startSignal = new CountDownLatch(1);
            CountDownLatch doneSignal = new CountDownLatch(concurrentUsers);
            AtomicInteger successCount = new AtomicInteger(0);
            AtomicInteger failCount = new AtomicInteger(0);

            for (int i = 1; i <= concurrentUsers; i++) {
                final String user = "stress_buyer_" + i;
                exec.execute(() -> {
                    try {
                        Map<String, Object> fund = new HashMap<>();
                        fund.put("userId", user);
                        fund.put("amount", 200000.0);
                        sendSocketGateway(new Message(MessageType.ADD_WALLET_FUNDS, user, "ApiGateway", fund));

                        Message pRes = sendSocketGateway(new Message(MessageType.GET_PRODUCT_DETAILS, user, "ApiGateway", targetProduct));
                        if (pRes != null && pRes.getPayload() instanceof Product) {
                            Map<String, Object> add = new HashMap<>();
                            add.put("userId", user);
                            add.put("product", pRes.getPayload());
                            add.put("quantity", 1);
                            sendSocketGateway(new Message(MessageType.ADD_TO_CART, user, "ApiGateway", add));
                        }

                        startSignal.await();

                        Message cRes = sendSocketGateway(new Message(MessageType.CHECKOUT, user, "ApiGateway", user));
                        if (cRes != null && cRes.isSuccess()) {
                            successCount.incrementAndGet();
                        } else {
                            failCount.incrementAndGet();
                        }
                    } catch (Exception ignored) {
                        failCount.incrementAndGet();
                    } finally {
                        doneSignal.countDown();
                    }
                });
            }

            try {
                Thread.sleep(500);
                startSignal.countDown();
                doneSignal.await();
                exec.shutdown();
            } catch (Exception ignored) {}

            String json = String.format("{\"success\":true,\"message\":\"Stress test completed\",\"payload\":{\"successCount\":%d,\"failCount\":%d}}",
                    successCount.get(), failCount.get());
            sendJsonResponse(e, json);
        }
    }

    // ===== Seller APIs =====
    private static class SellerProductsApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            String sellerId = getQueryParam(e.getRequestURI().getQuery(), "sellerId");
            if (sellerId == null || sellerId.isEmpty()) sellerId = "seller_retailnet";
            Message res = sendSocketGateway(new Message(MessageType.SELLER_GET_PRODUCTS, sellerId, "ApiGateway", sellerId));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Failed to fetch seller products"));
        }
    }

    private static class SellerAddProductApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            if (!"POST".equalsIgnoreCase(e.getRequestMethod())) { e.sendResponseHeaders(405, -1); return; }
            String body = readBody(e);
            String name = extractJsonString(body, "name", "New Product");
            String category = extractJsonString(body, "category", "Electronics");
            double price = extractJsonDouble(body, "price", 999.0);
            double originalPrice = extractJsonDouble(body, "originalPrice", price * 1.25);
            int stock = extractJsonInt(body, "stockQuantity", 10);
            String desc = extractJsonString(body, "description", "Premium Flipkart product.");
            String img = extractJsonString(body, "imageUrl", "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=600&auto=format&fit=crop&q=80");
            String sellerId = extractJsonString(body, "sellerId", "seller_retailnet");
            String sellerName = extractJsonString(body, "sellerName", "RetailNet Electronics Pvt Ltd");
            boolean fAssured = body.contains("\"fAssured\":true");
            double commission = extractJsonDouble(body, "commissionRate", 0.08);

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("name", name);
            payload.put("category", category);
            payload.put("price", price);
            payload.put("originalPrice", originalPrice);
            payload.put("stockQuantity", stock);
            payload.put("description", desc);
            payload.put("imageUrl", img);
            payload.put("sellerId", sellerId);
            payload.put("sellerName", sellerName);
            payload.put("fAssured", fAssured);
            payload.put("commissionRate", commission);

            Message res = sendSocketGateway(new Message(MessageType.SELLER_ADD_PRODUCT, sellerId, "ApiGateway", payload));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Failed to list product"));
        }
    }

    private static class SellerUpdateStockApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            if (!"POST".equalsIgnoreCase(e.getRequestMethod())) { e.sendResponseHeaders(405, -1); return; }
            String body = readBody(e);
            String prodId = extractJsonString(body, "productId", "");
            String sellerId = extractJsonString(body, "sellerId", "seller_retailnet");

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("productId", prodId);
            if (body.contains("\"stockQuantity\"")) payload.put("stockQuantity", extractJsonInt(body, "stockQuantity", 0));
            if (body.contains("\"addStock\"")) payload.put("addStock", extractJsonInt(body, "addStock", 0));
            if (body.contains("\"price\"")) payload.put("price", extractJsonDouble(body, "price", 0.0));

            Message res = sendSocketGateway(new Message(MessageType.SELLER_UPDATE_STOCK, sellerId, "ApiGateway", payload));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Failed to update stock"));
        }
    }

    private static class SellerFinancesApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            String sellerId = getQueryParam(e.getRequestURI().getQuery(), "sellerId");
            if (sellerId == null || sellerId.isEmpty()) sellerId = "seller_retailnet";
            Message res = sendSocketGateway(new Message(MessageType.SELLER_GET_FINANCES, sellerId, "ApiGateway", sellerId));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Finances unavailable"));
        }
    }

    private static class AuthLoginApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            if (!"POST".equalsIgnoreCase(e.getRequestMethod())) { e.sendResponseHeaders(405, -1); return; }
            String body = readBody(e);
            String username = extractJsonString(body, "username", "");
            String password = extractJsonString(body, "password", "");
            String role = extractJsonString(body, "role", extractJsonString(body, "expectedRole", ""));

            Map<String, String> creds = new HashMap<>();
            creds.put("username", username);
            creds.put("password", password);
            if (!role.isEmpty()) {
                creds.put("expectedRole", role);
                creds.put("role", role);
            }

            Message res = sendSocketGateway(new Message(MessageType.AUTH_LOGIN, username, "ApiGateway", (Serializable) creds));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Authentication service unreachable"));
        }
    }

    private static class AuthRegisterApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            if (!"POST".equalsIgnoreCase(e.getRequestMethod())) { e.sendResponseHeaders(405, -1); return; }
            String body = readBody(e);
            String username = extractJsonString(body, "username", "");
            String password = extractJsonString(body, "password", "");
            String role = extractJsonString(body, "role", "ROLE_CUSTOMER");
            String displayName = extractJsonString(body, "displayName", username);
            String email = extractJsonString(body, "email", username + "@flipkart.com");

            if (role.toUpperCase().contains("ADMIN")) {
                sendJsonResponse(e, errorJson("Administrator account creation is restricted. Only 1 Master Admin account is permitted."));
                return;
            }

            Map<String, String> data = new HashMap<>();
            data.put("username", username);
            data.put("password", password);
            data.put("role", role);
            data.put("displayName", displayName);
            data.put("email", email);

            Message res = sendSocketGateway(new Message(MessageType.AUTH_REGISTER, username, "ApiGateway", (Serializable) data));
            sendJsonResponse(e, res != null ? serializeMessage(res) : errorJson("Registration service unreachable"));
        }
    }

    // ===== Admin User & Supplier Directory API =====
    private static class AdminDirectoryApiHandler implements HttpHandler {
        @Override public void handle(HttpExchange e) throws IOException {
            Map<String, Object> directory = new LinkedHashMap<>();

            // Registered Customers
            List<Map<String, Object>> customers = new ArrayList<>();
            customers.add(createAccountMap("user1", "Rahul Verma (VIP)", "rahul@flipkart.com", 50000.0, 6, "ACTIVE", "ROLE_CUSTOMER"));
            customers.add(createAccountMap("user2", "Ananya Sen (Student)", "ananya@flipkart.com", 35000.0, 2, "ACTIVE", "ROLE_CUSTOMER"));
            customers.add(createAccountMap("test_user", "Test Buyer", "test@flipkart.com", 20000.0, 1, "ACTIVE", "ROLE_CUSTOMER"));

            // Registered Suppliers / Sellers
            List<Map<String, Object>> suppliers = new ArrayList<>();
            suppliers.add(createSupplierMap("seller_retailnet", "RetailNet Electronics Pvt Ltd", "retailnet@sellers.flipkart.com", "Mobiles & Laptops", 8, 342800.0, 0.08, "VERIFIED"));
            suppliers.add(createSupplierMap("seller_supercomnet", "SuperComNet Tech", "supercomnet@sellers.flipkart.com", "Computers & Storage", 4, 185400.0, 0.10, "VERIFIED"));
            suppliers.add(createSupplierMap("seller_omnitech", "OmniTech Smart Devices", "omnitech@sellers.flipkart.com", "Audio & Wearables", 5, 92000.0, 0.12, "VERIFIED"));
            suppliers.add(createSupplierMap("seller_indistyle", "IndiStyle Apparels", "indistyle@sellers.flipkart.com", "Fashion & Lifestyle", 6, 54600.0, 0.15, "VERIFIED"));

            directory.put("customers", customers);
            directory.put("suppliers", suppliers);
            directory.put("totalUsers", customers.size());
            directory.put("totalSuppliers", suppliers.size());
            directory.put("systemStatus", "ALL_NODES_HEALTHY");

            String json = serializeMap(directory);
            sendJsonResponse(e, "{\"success\":true,\"message\":\"Directory fetched\",\"payload\":" + json + "}");
        }

        private Map<String, Object> createAccountMap(String uid, String name, String email, double bal, int orders, String status, String role) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("userId", uid);
            m.put("name", name);
            m.put("email", email);
            m.put("walletBalance", bal);
            m.put("totalOrders", orders);
            m.put("status", status);
            m.put("role", role);
            return m;
        }

        private Map<String, Object> createSupplierMap(String sid, String storeName, String email, String category, int prods, double escrow, double comm, String status) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("sellerId", sid);
            m.put("storeName", storeName);
            m.put("email", email);
            m.put("category", category);
            m.put("totalProducts", prods);
            m.put("escrowBalance", escrow);
            m.put("commissionRate", comm);
            m.put("status", status);
            return m;
        }
    }

    // ===== Socket RPC Helper =====
    private static Message sendSocketGateway(Message req) {
        try (Socket socket = new Socket(Constants.HOST, Constants.GATEWAY_PORT)) {
            socket.setSoTimeout(Constants.SOCKET_TIMEOUT_MS);
            ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
            out.writeObject(req);
            out.flush();
            return (Message) in.readObject();
        } catch (Exception e) {
            return null;
        }
    }

    private static void sendJsonResponse(HttpExchange exchange, String json) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS, PUT, DELETE");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With");
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[1024]; int n;
            while ((n = is.read(buf)) != -1) baos.write(buf, 0, n);
            return baos.toString(StandardCharsets.UTF_8);
        }
    }

    private static String getQueryParam(String query, String key) {
        if (query == null) return null;
        for (String pair : query.split("&")) {
            String[] parts = pair.split("=");
            if (parts.length == 2 && parts[0].equalsIgnoreCase(key)) return parts[1];
        }
        return null;
    }

    private static String errorJson(String msg) {
        return String.format("{\"success\":false,\"message\":\"%s\",\"payload\":null}", escapeJson(msg));
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    private static String extractJsonString(String json, String key, String def) {
        try {
            int idx = json.indexOf("\"" + key + "\"");
            if (idx == -1) return def;
            int colon = json.indexOf(":", idx);
            int start = json.indexOf("\"", colon) + 1;
            int end = json.indexOf("\"", start);
            return json.substring(start, end);
        } catch (Exception e) { return def; }
    }

    private static int extractJsonInt(String json, String key, int def) {
        try {
            int idx = json.indexOf("\"" + key + "\"");
            if (idx == -1) return def;
            int colon = json.indexOf(":", idx);
            int end = json.indexOf(",", colon);
            if (end == -1) end = json.indexOf("}", colon);
            return Integer.parseInt(json.substring(colon + 1, end).trim());
        } catch (Exception e) { return def; }
    }

    private static double extractJsonDouble(String json, String key, double def) {
        try {
            int idx = json.indexOf("\"" + key + "\"");
            if (idx == -1) return def;
            int colon = json.indexOf(":", idx);
            int end = json.indexOf(",", colon);
            if (end == -1) end = json.indexOf("}", colon);
            return Double.parseDouble(json.substring(colon + 1, end).trim());
        } catch (Exception e) { return def; }
    }

    @SuppressWarnings("unchecked")
    private static String serializeMessage(Message msg) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"success\":").append(msg.isSuccess()).append(",");
        sb.append("\"message\":\"").append(escapeJson(msg.getMessage())).append("\",");
        sb.append("\"payload\":");

        Object payload = msg.getPayload();
        if (payload == null) {
            sb.append("null");
        } else if (payload instanceof Product) {
            sb.append(serializeProduct((Product) payload));
        } else if (payload instanceof Order) {
            sb.append(serializeOrder((Order) payload));
        } else if (payload instanceof List) {
            List<?> list = (List<?>) payload;
            sb.append("[");
            for (int i = 0; i < list.size(); i++) {
                Object item = list.get(i);
                if (item instanceof Product) sb.append(serializeProduct((Product) item));
                else if (item instanceof CartItem) sb.append(serializeCartItem((CartItem) item));
                else if (item instanceof Order) sb.append(serializeOrder((Order) item));
                else if (item instanceof Map) sb.append(serializeMap((Map<String, Object>) item));
                else sb.append("\"").append(escapeJson(String.valueOf(item))).append("\"");
                if (i < list.size() - 1) sb.append(",");
            }
            sb.append("]");
        } else if (payload instanceof Map) {
            sb.append(serializeMap((Map<String, Object>) payload));
        } else if (payload instanceof Number || payload instanceof Boolean) {
            sb.append(payload);
        } else {
            sb.append("\"").append(escapeJson(payload.toString())).append("\"");
        }

        sb.append("}");
        return sb.toString();
    }

    private static String serializeProduct(Product p) {
        return String.format(Locale.US,
                "{\"id\":\"%s\",\"productId\":\"%s\",\"name\":\"%s\",\"category\":\"%s\",\"price\":%.2f," +
                "\"originalPrice\":%.2f,\"discountPercent\":%d,\"rating\":%.1f," +
                "\"ratingCount\":%d,\"description\":\"%s\",\"imageUrl\":\"%s\"," +
                "\"stockQuantity\":%d,\"lockedQuantity\":%d,\"availableStock\":%d," +
                "\"sellerId\":\"%s\",\"sellerName\":\"%s\",\"fAssured\":%b,\"commissionRate\":%.2f}",
                escapeJson(p.getId()), escapeJson(p.getId()), escapeJson(p.getName()), escapeJson(p.getCategory()),
                p.getPrice(), p.getOriginalPrice(), p.getDiscountPercent(), p.getRating(),
                p.getRatingCount(), escapeJson(p.getDescription()), escapeJson(p.getImageUrl()),
                p.getStockQuantity(), p.getLockedQuantity(), p.getAvailableStock(),
                escapeJson(p.getSellerId()), escapeJson(p.getSellerName()), p.isFAssured(), p.getCommissionRate());
    }

    private static String serializeCartItem(CartItem item) {
        return String.format("{\"product\":%s,\"quantity\":%d,\"subtotal\":%.2f}",
                serializeProduct(item.getProduct()), item.getQuantity(), item.getSubtotal());
    }

    private static String serializeOrder(Order o) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"orderId\":\"").append(escapeJson(o.getOrderId())).append("\",");
        sb.append("\"userId\":\"").append(escapeJson(o.getUserId())).append("\",");
        sb.append(String.format(Locale.US, "\"subtotalAmount\":%.2f,", o.getSubtotalAmount()));
        sb.append(String.format(Locale.US, "\"discountAmount\":%.2f,", o.getDiscountAmount()));
        sb.append(String.format(Locale.US, "\"totalAmount\":%.2f,", o.getTotalAmount()));
        sb.append("\"couponCode\":").append(o.getCouponCode() != null ? "\"" + escapeJson(o.getCouponCode()) + "\"" : "null").append(",");
        sb.append("\"status\":\"").append(o.getStatus()).append("\",");
        sb.append("\"paymentRef\":\"").append(escapeJson(o.getPaymentTransactionId())).append("\",");
        sb.append("\"estimatedDelivery\":\"").append(escapeJson(o.getEstimatedDelivery())).append("\",");
        sb.append("\"orderDate\":\"").append(escapeJson(o.getOrderDate().toString())).append("\",");

        // Items
        sb.append("\"items\":[");
        List<CartItem> items = o.getItems();
        for (int i = 0; i < items.size(); i++) {
            sb.append(serializeCartItem(items.get(i)));
            if (i < items.size() - 1) sb.append(",");
        }
        sb.append("],");

        // Tracking history
        sb.append("\"trackingHistory\":[");
        List<String> history = o.getTrackingHistory();
        for (int i = 0; i < history.size(); i++) {
            sb.append("\"").append(escapeJson(history.get(i))).append("\"");
            if (i < history.size() - 1) sb.append(",");
        }
        sb.append("]}");
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private static String serializeMap(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(escapeJson(entry.getKey())).append("\":");
            Object val = entry.getValue();
            if (val == null) sb.append("null");
            else if (val instanceof Number || val instanceof Boolean) sb.append(val);
            else if (val instanceof Map) sb.append(serializeMap((Map<String, Object>) val));
            else if (val instanceof List) {
                List<?> list = (List<?>) val;
                sb.append("[");
                for (int i = 0; i < list.size(); i++) {
                    Object item = list.get(i);
                    if (item instanceof Map) sb.append(serializeMap((Map<String, Object>) item));
                    else if (item instanceof Number || item instanceof Boolean) sb.append(item);
                    else sb.append("\"").append(escapeJson(String.valueOf(item))).append("\"");
                    if (i < list.size() - 1) sb.append(",");
                }
                sb.append("]");
            } else {
                sb.append("\"").append(escapeJson(val.toString())).append("\"");
            }
        }
        sb.append("}");
        return sb.toString();
    }

    public static void main(String[] args) {
        int port = Constants.WEB_PORT;
        String webDir = "web";
        if (args.length > 0) { try { port = Integer.parseInt(args[0]); } catch (Exception ignored) {} }
        if (args.length > 1) { webDir = args[1]; }
        new FlipkartWebServer(port, webDir).start();
    }
}
