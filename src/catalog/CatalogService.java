package catalog;

import common.*;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.net.ServerSocket;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * CatalogService manages product information, inventory, reviews, consistent hash ring,
 * and acts as a Participant in Two-Phase Commit (2PC) distributed transactions for stock reservation.
 */
public class CatalogService {
    private final int port;
    private final Map<String, Product> productCatalog = new ConcurrentHashMap<>();
    private final Map<String, List<CartItem>> transactionLocks = new ConcurrentHashMap<>();
    private final Map<String, List<Map<String, Object>>> productReviews = new ConcurrentHashMap<>();
    private final ExecutorService threadPool = Executors.newCachedThreadPool();

    public CatalogService(int port) {
        this.port = port;
        seedInitialProducts();
        seedInitialReviews();
    }

    private void seedInitialProducts() {
        // 1. Mobiles
        addProduct(new Product(
                "FK-MOB-101",
                "Apple iPhone 15 (Black, 128 GB)",
                "Mobiles",
                65999.00, 79900.00, 4.7, 24890,
                "Dynamic Island, 48MP Main Camera with 2x Telephoto, A16 Bionic chip, and durable color-infused glass design with USB-C.",
                "https://images.unsplash.com/photo-1695048133142-1a20484d2569?w=600&auto=format&fit=crop&q=80",
                10, "seller_retailnet", "RetailNet Electronics Pvt Ltd", true, 0.08
        ));

        addProduct(new Product(
                "FK-MOB-102",
                "Samsung Galaxy S24 Ultra 5G (Titanium Gray, 256 GB)",
                "Mobiles",
                129999.00, 134999.00, 4.8, 14230,
                "200MP Quad Tele System with AI Photo Assist, S-Pen included, Snapdragon 8 Gen 3 for Galaxy, and Titanium frame.",
                "https://images.unsplash.com/photo-1610945265064-0e34e5519bbf?w=600&auto=format&fit=crop&q=80",
                5, "seller_retailnet", "RetailNet Electronics Pvt Ltd", true, 0.08
        ));

        addProduct(new Product(
                "FK-MOB-103",
                "Nothing Phone (2a) 5G (Black, 128 GB)",
                "Mobiles",
                23999.00, 25999.00, 4.4, 38120,
                "Custom MediaTek Dimensity 7200 Pro, Iconic Glyph Interface, 50MP Dual rear camera, and 120Hz Flexible AMOLED.",
                "https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=600&auto=format&fit=crop&q=80",
                15, "seller_omnitech", "OmniTech Smart Devices", true, 0.12
        ));

        // 2. Laptops
        addProduct(new Product(
                "FK-LAP-201",
                "Apple MacBook Air M3 (13.6-inch, 8GB Unified, 256GB SSD)",
                "Laptops",
                104990.00, 114900.00, 4.8, 8740,
                "Apple M3 8-core CPU & 8-core GPU, Liquid Retina display with True Tone, up to 18 hours battery life, MagSafe charging.",
                "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?w=600&auto=format&fit=crop&q=80",
                8, "seller_supercomnet", "SuperComNet Tech", true, 0.10
        ));

        addProduct(new Product(
                "FK-LAP-202",
                "ASUS ROG Strix G16 Gaming (Intel Core i7 13th Gen, RTX 4060)",
                "Laptops",
                98990.00, 119990.00, 4.6, 5210,
                "16-inch FHD+ 165Hz ROG Nebula Display, 16GB DDR5 RAM, 1TB PCIe 4.0 SSD, Tri-Fan Technology with liquid metal.",
                "https://images.unsplash.com/photo-1603302576837-37561b2e2302?w=600&auto=format&fit=crop&q=80",
                4, "seller_supercomnet", "SuperComNet Tech", true, 0.10
        ));

        // 3. Audio
        addProduct(new Product(
                "FK-AUD-301",
                "Sony WH-1000XM5 Wireless Active Noise Cancelling Headphones",
                "Audio",
                26990.00, 34990.00, 4.7, 18950,
                "Industry-leading noise cancellation with 8 microphones & Auto NC Optimizer, 30 hours battery life, lightweight design.",
                "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=600&auto=format&fit=crop&q=80",
                12, "seller_omnitech", "OmniTech Smart Devices", true, 0.12
        ));

        addProduct(new Product(
                "FK-AUD-302",
                "boAt Rockerz 450 Pro Bluetooth Headset with ASAP Charge",
                "Audio",
                1499.00, 3990.00, 4.3, 98430,
                "Up to 70 Hours playback, 40mm Dynamic Drivers with Super Extra Bass, Dual EQ Modes, ASAP charging.",
                "https://images.unsplash.com/photo-1583394838336-acd977736f90?w=600&auto=format&fit=crop&q=80",
                50, "seller_omnitech", "OmniTech Smart Devices", false, 0.12
        ));

        // 4. Smart Wearables
        addProduct(new Product(
                "FK-WEAR-351",
                "Apple Watch Series 9 GPS (Midnight Aluminium, 45mm)",
                "Smart Wearables",
                41999.00, 44900.00, 4.8, 6210,
                "S9 SiP chip, Double Tap gesture control, brighter display (up to 2000 nits), ECG and Blood Oxygen monitor, crash detection.",
                "https://images.unsplash.com/photo-1579586337278-3befd40fd17a?w=600&auto=format&fit=crop&q=80",
                14, "seller_retailnet", "RetailNet Electronics Pvt Ltd", true, 0.08
        ));

        addProduct(new Product(
                "FK-WEAR-352",
                "Samsung Galaxy Watch 6 Bluetooth (Graphite, 44mm)",
                "Smart Wearables",
                19999.00, 33999.00, 4.5, 8430,
                "Sapphire Crystal Glass, Sleep Coaching, Advanced BIA Body Composition sensor, One Click Band system.",
                "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=600&auto=format&fit=crop&q=80",
                18, "seller_supercomnet", "SuperComNet Tech", true, 0.10
        ));

        // 5. Fashion
        addProduct(new Product(
                "FK-FAS-401",
                "Puma Retro Club Men Classic White & Navy Sneakers",
                "Fashion",
                2999.00, 4999.00, 4.4, 12400,
                "Premium synthetic leather upper, SoftFoam+ comfort insole for instant step-in cushioning, durable rubber outsole.",
                "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=600&auto=format&fit=crop&q=80",
                20, "seller_indistyle", "IndiStyle Apparels", true, 0.15
        ));

        addProduct(new Product(
                "FK-FAS-402",
                "Levi's 511 Men Slim Fit Mid Rise Washed Denim Jeans",
                "Fashion",
                2199.00, 3599.00, 4.5, 15600,
                "Modern slim-cut with room to move, stretch-infused cotton denim fabric, classic 5-pocket styling.",
                "https://images.unsplash.com/photo-1541099649105-f69ad21f3246?w=600&auto=format&fit=crop&q=80",
                25, "seller_indistyle", "IndiStyle Apparels", true, 0.15
        ));

        // 6. Home & Kitchen
        addProduct(new Product(
                "FK-HOME-501",
                "Prestige Iris 750W Mixer Grinder (3 Stainless Steel Jars + Juicer)",
                "Home & Kitchen",
                3299.00, 6295.00, 4.4, 45200,
                "Heavy-duty 750 Watt motor, 3 stainless steel multipurpose jars, transparent juicer jar with blade extractor, overload protection.",
                "https://images.unsplash.com/photo-1584269600519-112d071b35e6?w=600&auto=format&fit=crop&q=80",
                30, "seller_retailnet", "RetailNet Electronics Pvt Ltd", true, 0.08
        ));

        addProduct(new Product(
                "FK-HOME-502",
                "Milton Thermosteel Flip Lid Vacuum Insulated Flask (1000 ml)",
                "Home & Kitchen",
                949.00, 1290.00, 4.6, 68900,
                "Double walled 18/8 stainless steel insulation, keeps beverages hot or cold for 24 hours, leak-proof flip lid with jacket.",
                "https://images.unsplash.com/photo-1602143407151-7111542de6e8?w=600&auto=format&fit=crop&q=80",
                45, "seller_supercomnet", "SuperComNet Tech", true, 0.10
        ));

        // 7. Appliances
        addProduct(new Product(
                "FK-APP-601",
                "LG 55-inch 4K Ultra HD Smart OLED TV (OLED55C3)",
                "Appliances",
                89990.00, 139990.00, 4.9, 3420,
                "Self-lit OLED pixels with Infinite Contrast, α9 AI Processor 4K Gen6, Dolby Vision & Atmos, 120Hz native refresh rate for gaming.",
                "https://images.unsplash.com/photo-1593359677879-a4bb92f829d1?w=600&auto=format&fit=crop&q=80",
                3, "seller_retailnet", "RetailNet Electronics Pvt Ltd", true, 0.08
        ));

        addProduct(new Product(
                "FK-APP-602",
                "Philips Digital Air Fryer HD9200/90 with Rapid Air Tech",
                "Appliances",
                4999.00, 9995.00, 4.5, 28100,
                "Rapid Air Technology for 90% less fat cooking, 4.1L capacity, 60-minute timer with auto shut-off, easy clean basket.",
                "https://images.unsplash.com/photo-1556911220-e15b29be8c8f?w=600&auto=format&fit=crop&q=80",
                16, "seller_supercomnet", "SuperComNet Tech", true, 0.10
        ));

        // 8. Grocery
        addProduct(new Product(
                "FK-GROC-701",
                "Fortune Sunlite Refined Sunflower Oil Pouch (1 Litre)",
                "Grocery",
                135.00, 175.00, 4.6, 92400,
                "Enriched with Vitamin A and Vitamin D, light and healthy cooking oil, zero cholesterol, ideal for daily home cooking.",
                "https://images.unsplash.com/photo-1474979266404-7eaacbcd87c5?w=600&auto=format&fit=crop&q=80",
                100, "seller_retailnet", "RetailNet Electronics Pvt Ltd", true, 0.05
        ));

        addProduct(new Product(
                "FK-GROC-702",
                "Aashirvaad Shudh Chakki Atta (100% Whole Wheat, 10 kg)",
                "Grocery",
                445.00, 520.00, 4.7, 115000,
                "100% pure whole wheat flour processed with 4-step advantage process, makes softer rotis with rich dietary fiber.",
                "https://images.unsplash.com/photo-1586201375761-83865001e31c?w=600&auto=format&fit=crop&q=80",
                60, "seller_retailnet", "RetailNet Electronics Pvt Ltd", true, 0.05
        ));

        addProduct(new Product(
                "FK-GROC-703",
                "Tata Tea Gold Rich Taste & Irresistible Aroma (1 kg)",
                "Grocery",
                520.00, 680.00, 4.6, 78400,
                "Exquisite blend of fine Assam CTC teas with 15% long leaves, delivers an enticing aroma and unmatched strength.",
                "https://images.unsplash.com/photo-1576092768241-dec231879fc3?w=600&auto=format&fit=crop&q=80",
                80, "seller_retailnet", "RetailNet Electronics Pvt Ltd", true, 0.05
        ));

        addProduct(new Product(
                "FK-GROC-704",
                "India Gate Basmati Rice Feast Rozzana (5 kg)",
                "Grocery",
                389.00, 495.00, 4.5, 43900,
                "Aged long grain aromatic Basmati rice, non-sticky and fluffy texture, perfect for daily pulao and biryani dishes.",
                "https://images.unsplash.com/photo-1586201375761-83865001e31c?w=600&auto=format&fit=crop&q=80",
                50, "seller_retailnet", "RetailNet Electronics Pvt Ltd", true, 0.05
        ));

        addProduct(new Product(
                "FK-GROC-705",
                "Happilo 100% Natural Premium California Almonds (500 g)",
                "Grocery",
                399.00, 695.00, 4.7, 54200,
                "100% real California almonds, high protein, rich in Vitamin E & antioxidants, gluten-free healthy energy snack.",
                "https://images.unsplash.com/photo-1508061253366-f7da158b6d46?w=600&auto=format&fit=crop&q=80",
                75, "seller_supercomnet", "SuperComNet Tech", true, 0.05
        ));

        addProduct(new Product(
                "FK-GROC-706",
                "Surf Excel Matic Top Load Liquid Detergent Refill (2 Litres)",
                "Grocery",
                379.00, 460.00, 4.8, 88900,
                "Superior stain removal in 1 wash inside top load machines, dissolves 100% without leaving residue, fresh floral fragrance.",
                "https://images.unsplash.com/photo-1610557892470-55d9e80c0bce?w=600&auto=format&fit=crop&q=80",
                90, "seller_retailnet", "RetailNet Electronics Pvt Ltd", true, 0.05
        ));
    }

    private void seedInitialReviews() {
        addReview("FK-MOB-101", "buyer_ankit", 5, "Amazing phone! Camera quality is outstanding and the Dynamic Island is super useful.");
        addReview("FK-MOB-101", "tech_reviewer", 4, "Great value for money. Battery lasts a full day. Only wish it had a higher refresh rate.");
        addReview("FK-MOB-101", "priya_sharma", 5, "Switched from Android and absolutely love it. Fast delivery by Flipkart!");
        addReview("FK-MOB-102", "gadget_guru", 5, "The S-Pen is a game changer. Best Samsung phone ever made.");
        addReview("FK-MOB-102", "deepak_r", 4, "Premium build quality. Camera zoom is insane but a bit heavy.");
        addReview("FK-LAP-201", "dev_rahul", 5, "Perfect for coding and design work. Fanless design is amazing. Battery lasts forever.");
        addReview("FK-LAP-201", "student_user", 4, "Great laptop but wish it had more ports. Performance is excellent.");
        addReview("FK-LAP-202", "gamer_king", 5, "Beast gaming laptop! Runs all AAA titles at high FPS. RGB lighting is stunning.");
        addReview("FK-AUD-301", "music_lover", 5, "Best noise cancellation I've ever experienced. Worth every rupee.");
        addReview("FK-AUD-302", "budget_buyer", 4, "Incredible value at this price. Battery life is unreal. Bass is punchy.");
        addReview("FK-FAS-401", "sneaker_fan", 4, "Very comfortable and stylish. True to size. Looks even better in person.");
        addReview("FK-APP-501", "home_theatre", 5, "OLED picture quality is breathtaking. Perfect blacks. Gaming mode is buttery smooth.");
    }

    private void addReview(String productId, String userId, int rating, String comment) {
        Map<String, Object> review = new LinkedHashMap<>();
        review.put("userId", userId);
        review.put("rating", rating);
        review.put("comment", comment);
        review.put("date", new SimpleDateFormat("dd-MMM-yyyy").format(new Date()));
        review.put("verified", true);
        productReviews.computeIfAbsent(productId, k -> Collections.synchronizedList(new ArrayList<>())).add(review);
    }

    private void addProduct(Product p) {
        productCatalog.put(p.getId(), p);
    }

    /**
     * Computes a Consistent Hash Ring (Dynamo-style) visualization.
     * Maps service virtual nodes and product keys to positions on a circular ring.
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> computeHashRing() {
        TreeMap<Integer, String> ring = new TreeMap<>();

        String[][] services = {
                {"CatalogService", "8001", "Products, Stock, Search, Reviews"},
                {"OrderService", "8002", "Cart, Orders, Wishlist, 2PC Coordinator"},
                {"PaymentService", "8003", "Wallet, Escrow, Transactions"}
        };

        List<Map<String, Object>> serviceNodes = new ArrayList<>();

        for (String[] service : services) {
            for (int vn = 0; vn < 4; vn++) {
                String key = service[0] + "#VN" + vn;
                int hash = consistentHash(key, 360);
                ring.put(hash, service[0]);

                Map<String, Object> node = new LinkedHashMap<>();
                node.put("service", service[0]);
                node.put("port", service[1]);
                node.put("description", service[2]);
                node.put("virtualNode", vn);
                node.put("position", hash);
                serviceNodes.add(node);
            }
        }

        List<Map<String, Object>> productMappings = new ArrayList<>();
        for (Product p : productCatalog.values()) {
            int hash = consistentHash(p.getId(), 360);
            Map.Entry<Integer, String> entry = ring.ceilingEntry(hash);
            if (entry == null) entry = ring.firstEntry();

            Map<String, Object> pm = new LinkedHashMap<>();
            pm.put("productId", p.getId());
            pm.put("productName", p.getName());
            pm.put("position", hash);
            pm.put("assignedService", entry.getValue());
            productMappings.add(pm);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ringSize", 360);
        result.put("nodes", serviceNodes);
        result.put("products", productMappings);
        return result;
    }

    private int consistentHash(String key, int ringSize) {
        int hash = key.hashCode();
        return ((hash % ringSize) + ringSize) % ringSize;
    }

    public void start() {
        System.out.println("===============================================================");
        System.out.println("📦 [Catalog Service] Initializing on Port " + port + "...");
        System.out.println("   * Loaded " + productCatalog.size() + " products with online image CDN & specifications.");
        System.out.println("   * Reviews Engine: " + productReviews.values().stream().mapToInt(List::size).sum() + " reviews seeded.");
        System.out.println("   * Consistent Hash Ring: 12 virtual nodes mapped (4 per service).");
        System.out.println("   * Concurrency Model: Multi-threaded with fine-grained Mutex.");
        System.out.println("===============================================================");

        KafkaEventBus.publish("system.lifecycle", 0, "CATALOG_ONLINE",
                "Catalog Service started on port " + port + " with " + productCatalog.size() + " products");

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                threadPool.execute(() -> handleConnection(clientSocket));
            }
        } catch (Exception e) {
            System.err.println("[Catalog Service] Server error: " + e.getMessage());
        }
    }

    private void handleConnection(Socket socket) {
        try {
            socket.setSoTimeout(Constants.SOCKET_TIMEOUT_MS);
            ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

            Message request = (Message) in.readObject();
            System.out.printf("[Catalog Service] Received %s (ReqId: %s) from %s\n",
                    request.getType(), request.getRequestId(), request.getSender());

            Message response = processMessage(request);
            out.writeObject(response);
            out.flush();
        } catch (Exception e) {
            System.err.println("[Catalog Service] Error handling client: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private synchronized Message processMessage(Message request) {
        switch (request.getType()) {
            case GET_CATALOG: {
                List<Product> list = new ArrayList<>(productCatalog.values());
                return Message.success(MessageType.RESPONSE_SUCCESS, "CatalogService", request.getSender(),
                        list, "Product catalog fetched successfully");
            }

            case SEARCH_PRODUCT: {
                String keyword = (String) request.getPayload();
                List<Product> results = new ArrayList<>();
                if (keyword != null) {
                    String query = keyword.toLowerCase().trim();
                    for (Product p : productCatalog.values()) {
                        if (p.getName().toLowerCase().contains(query) ||
                            p.getCategory().toLowerCase().contains(query) ||
                            p.getId().toLowerCase().contains(query) ||
                            p.getDescription().toLowerCase().contains(query)) {
                            results.add(p);
                        }
                    }
                }
                return Message.success(MessageType.RESPONSE_SUCCESS, "CatalogService", request.getSender(),
                        results, "Search completed with " + results.size() + " results.");
            }

            case GET_PRODUCT_DETAILS: {
                String productId = (String) request.getPayload();
                Product product = productCatalog.get(productId);
                if (product != null) {
                    return Message.success(MessageType.RESPONSE_SUCCESS, "CatalogService", request.getSender(),
                            product, "Product details retrieved");
                } else {
                    return Message.error(MessageType.RESPONSE_ERROR, "CatalogService", request.getSender(),
                            "Product ID " + productId + " not found");
                }
            }

            // ================= Product Reviews =================
            case GET_PRODUCT_REVIEWS: {
                String productId = (String) request.getPayload();
                List<Map<String, Object>> reviews = productReviews.getOrDefault(productId, new ArrayList<>());
                return Message.success(MessageType.RESPONSE_SUCCESS, "CatalogService", request.getSender(),
                        (Serializable) new ArrayList<>(reviews), "Reviews fetched (" + reviews.size() + " reviews)");
            }

            case ADD_PRODUCT_REVIEW: {
                Map<String, Object> data = (Map<String, Object>) request.getPayload();
                String productId = (String) data.get("productId");
                String userId = (String) data.get("userId");
                int rating = ((Number) data.get("rating")).intValue();
                String comment = (String) data.get("comment");

                if (productCatalog.get(productId) == null) {
                    return Message.error(MessageType.RESPONSE_ERROR, "CatalogService", request.getSender(),
                            "Product not found: " + productId);
                }

                addReview(productId, userId, rating, comment);

                KafkaEventBus.publish("catalog.events", 1, "REVIEW_ADDED",
                        "User " + userId + " reviewed " + productId + " (" + rating + "★)");

                List<Map<String, Object>> reviews = productReviews.get(productId);
                return Message.success(MessageType.RESPONSE_SUCCESS, "CatalogService", request.getSender(),
                        (Serializable) new ArrayList<>(reviews), "Review submitted successfully");
            }

            // ================= Consistent Hash Ring (Dynamo-style) =================
            case GET_HASH_RING: {
                Map<String, Object> hashRingData = computeHashRing();

                KafkaEventBus.publish("catalog.events", 1, "CATALOG_INDEXED",
                        "Product catalog indexed with consistent hash ring partitions");

                return Message.success(MessageType.RESPONSE_SUCCESS, "CatalogService", request.getSender(),
                        (Serializable) hashRingData, "Hash ring computed with virtual nodes");
            }

            // ================= 2PC Participant Implementation =================
            case TWO_PC_PREPARE_STOCK: {
                List<CartItem> itemsToReserve = (List<CartItem>) request.getPayload();
                String txnId = request.getRequestId();
                System.out.printf("  [2PC - Phase 1: PREPARE] Validating stock for Txn: %s (Items: %d)\n", txnId, itemsToReserve.size());

                boolean canReserveAll = true;
                List<CartItem> successfullyLocked = new ArrayList<>();

                for (CartItem item : itemsToReserve) {
                    Product prod = productCatalog.get(item.getProduct().getId());
                    if (prod == null || !prod.lockStock(item.getQuantity())) {
                        canReserveAll = false;
                        break;
                    }
                    successfullyLocked.add(item);
                }

                if (canReserveAll) {
                    transactionLocks.put(txnId, itemsToReserve);

                    KafkaEventBus.publish("inventory.events", 1, "STOCK_LOCKED",
                            "Txn " + txnId + ": Reserved " + itemsToReserve.size() + " items under mutex lock");

                    System.out.printf("  [2PC - Phase 1] >>> VOTE_COMMIT for Txn: %s (Stock temporarily locked)\n", txnId);
                    return Message.success(MessageType.RESPONSE_SUCCESS, "CatalogService", request.getSender(),
                            TransactionVote.VOTE_COMMIT, "Stock successfully locked and reserved");
                } else {
                    // Rollback any partially locked items in this batch
                    for (CartItem item : successfullyLocked) {
                        Product prod = productCatalog.get(item.getProduct().getId());
                        if (prod != null) prod.rollbackStock(item.getQuantity());
                    }
                    System.out.printf("  [2PC - Phase 1] >>> VOTE_ABORT for Txn: %s (Insufficient stock)\n", txnId);
                    return Message.success(MessageType.RESPONSE_SUCCESS, "CatalogService", request.getSender(),
                            TransactionVote.VOTE_ABORT, "Insufficient stock for requested items");
                }
            }

            case TWO_PC_COMMIT: {
                String txnId = request.getRequestId();
                System.out.printf("  [2PC - Phase 2: COMMIT] Finalizing stock deduction for Txn: %s\n", txnId);
                List<CartItem> lockedItems = transactionLocks.remove(txnId);
                if (lockedItems != null) {
                    for (CartItem item : lockedItems) {
                        Product prod = productCatalog.get(item.getProduct().getId());
                        if (prod != null) {
                            prod.commitStock(item.getQuantity());
                        }
                    }

                    KafkaEventBus.publish("inventory.events", 1, "STOCK_COMMITTED",
                            "Txn " + txnId + ": Stock permanently deducted from inventory");

                    System.out.printf("  [2PC - Phase 2] >>> Stock permanently updated for Txn: %s\n", txnId);
                    return Message.success(MessageType.RESPONSE_SUCCESS, "CatalogService", request.getSender(),
                            null, "Stock commit successful");
                }
                return Message.error(MessageType.RESPONSE_ERROR, "CatalogService", request.getSender(),
                        "No pending lock found for Txn: " + txnId);
            }

            case TWO_PC_ROLLBACK: {
                String txnId = request.getRequestId();
                System.out.printf("  [2PC - Phase 2: ROLLBACK] Releasing locked stock for Txn: %s\n", txnId);
                List<CartItem> lockedItems = transactionLocks.remove(txnId);
                if (lockedItems != null) {
                    for (CartItem item : lockedItems) {
                        Product prod = productCatalog.get(item.getProduct().getId());
                        if (prod != null) {
                            prod.rollbackStock(item.getQuantity());
                        }
                    }
                    System.out.printf("  [2PC - Phase 2] >>> Stock lock released for Txn: %s\n", txnId);
                    return Message.success(MessageType.RESPONSE_SUCCESS, "CatalogService", request.getSender(),
                            null, "Stock rollback successful");
                }
                return Message.success(MessageType.RESPONSE_SUCCESS, "CatalogService", request.getSender(),
                        null, "No stock was locked for Txn: " + txnId);
            }

            // ================= Seller / Vendor Management =================
            case SELLER_GET_PRODUCTS: {
                String sellerId = (String) request.getPayload();
                List<Product> sellerItems = new ArrayList<>();
                for (Product p : productCatalog.values()) {
                    if (sellerId == null || sellerId.isEmpty() || p.getSellerId().equalsIgnoreCase(sellerId)) {
                        sellerItems.add(p);
                    }
                }
                return Message.success(MessageType.RESPONSE_SUCCESS, "CatalogService", request.getSender(),
                        sellerItems, "Fetched " + sellerItems.size() + " listings for seller " + sellerId);
            }

            case SELLER_ADD_PRODUCT: {
                Map<String, Object> data = (Map<String, Object>) request.getPayload();
                String id = (String) data.getOrDefault("id", "FK-NEW-" + System.currentTimeMillis() % 10000);
                String name = (String) data.get("name");
                String category = (String) data.getOrDefault("category", "General");
                double price = ((Number) data.get("price")).doubleValue();
                double originalPrice = data.containsKey("originalPrice") ? ((Number) data.get("originalPrice")).doubleValue() : price * 1.25;
                int stock = ((Number) data.getOrDefault("stockQuantity", 10)).intValue();
                String desc = (String) data.getOrDefault("description", "Premium product listed via Flipkart Seller Hub.");
                String img = (String) data.getOrDefault("imageUrl", "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=600&auto=format&fit=crop&q=80");
                String sellerId = (String) data.getOrDefault("sellerId", "seller_retailnet");
                String sellerName = (String) data.getOrDefault("sellerName", "RetailNet Electronics Pvt Ltd");
                boolean fAssured = Boolean.parseBoolean(String.valueOf(data.getOrDefault("fAssured", true)));
                double commission = data.containsKey("commissionRate") ? ((Number) data.get("commissionRate")).doubleValue() : 0.10;

                Product newProd = new Product(id, name, category, price, originalPrice, 4.5, 1, desc, img, stock,
                        sellerId, sellerName, fAssured, commission);
                addProduct(newProd);

                KafkaEventBus.publish("catalog.events", 1, "PRODUCT_LISTED",
                        "Seller " + sellerName + " listed new SKU " + id + ": " + name + " (Stock: " + stock + ", ₹" + price + ")");

                return Message.success(MessageType.RESPONSE_SUCCESS, "CatalogService", request.getSender(),
                        newProd, "Product " + id + " listed successfully on marketplace");
            }

            case SELLER_UPDATE_STOCK: {
                Map<String, Object> data = (Map<String, Object>) request.getPayload();
                String productId = (String) data.get("productId");
                Product prod = productCatalog.get(productId);
                if (prod == null) {
                    return Message.error(MessageType.RESPONSE_ERROR, "CatalogService", request.getSender(),
                            "Product " + productId + " not found");
                }

                if (data.containsKey("stockQuantity")) {
                    int newQty = ((Number) data.get("stockQuantity")).intValue();
                    prod.setStockQuantity(newQty);
                } else if (data.containsKey("addStock")) {
                    int addQty = ((Number) data.get("addStock")).intValue();
                    prod.addStock(addQty);
                }

                if (data.containsKey("price")) {
                    double newPrice = ((Number) data.get("price")).doubleValue();
                    prod.setPrice(newPrice);
                }

                KafkaEventBus.publish("catalog.events", 1, "INVENTORY_UPDATED",
                        "Seller updated " + productId + " -> Avail Stock: " + prod.getAvailableStock() + ", Price: ₹" + prod.getPrice());

                return Message.success(MessageType.RESPONSE_SUCCESS, "CatalogService", request.getSender(),
                        prod, "Product " + productId + " inventory updated successfully");
            }

            case HEARTBEAT:
                return Message.success(MessageType.RESPONSE_SUCCESS, "CatalogService", request.getSender(),
                        "ALIVE", "Catalog service is operational");

            default:
                return Message.error(MessageType.RESPONSE_ERROR, "CatalogService", request.getSender(),
                        "Unknown command: " + request.getType());
        }
    }

    public static void main(String[] args) {
        int port = Constants.CATALOG_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {}
        }
        new CatalogService(port).start();
    }
}
