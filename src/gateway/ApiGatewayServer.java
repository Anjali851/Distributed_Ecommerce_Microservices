package gateway;

import common.*;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ApiGatewayServer serves as the single unified entry point for all Flipkart clients.
 * It simulates edge routing, reverse proxy, request logging, and fault-tolerant fallbacks.
 */
public class ApiGatewayServer {
    private final int port;
    private final ExecutorService clientHandlerPool = Executors.newCachedThreadPool();

    public ApiGatewayServer(int port) {
        this.port = port;
    }

    public void start() {
        System.out.println("==========================================================================");
        System.out.println("🌐 [Flipkart API Gateway] Listening for Client Connections on Port " + port + "...");
        System.out.println("   * Reverse Proxy Routing: ");
        System.out.println("     - Catalog Service -> " + Constants.HOST + ":" + Constants.CATALOG_PORT);
        System.out.println("     - Order Service   -> " + Constants.HOST + ":" + Constants.ORDER_PORT);
        System.out.println("     - Payment Service -> " + Constants.HOST + ":" + Constants.PAYMENT_PORT);
        System.out.println("   * High Availability & Thread Pooling Enabled.");
        System.out.println("==========================================================================");

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                clientHandlerPool.execute(() -> handleClient(clientSocket));
            }
        } catch (Exception e) {
            System.err.println("[Gateway] Fatal server error: " + e.getMessage());
        }
    }

    public static class UserAccount implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        public String username;
        public String password;
        public String role; // "ROLE_CUSTOMER", "ROLE_SUPPLIER", "ROLE_ADMIN"
        public String displayName;
        public String email;

        public UserAccount(String username, String password, String role, String displayName, String email) {
            this.username = username;
            this.password = password;
            this.role = role;
            this.displayName = displayName;
            this.email = email;
        }
    }

    private static final java.util.Map<String, UserAccount> ACCOUNTS = new java.util.concurrent.ConcurrentHashMap<>();

    static {
        // Customer Accounts
        ACCOUNTS.put("user1", new UserAccount("user1", "pass123", "ROLE_CUSTOMER", "Rahul Verma (VIP)", "rahul@flipkart.com"));
        ACCOUNTS.put("user2", new UserAccount("user2", "pass123", "ROLE_CUSTOMER", "Ananya Sen (Student)", "ananya@flipkart.com"));
        ACCOUNTS.put("test_user", new UserAccount("test_user", "pass123", "ROLE_CUSTOMER", "Test Buyer", "test@flipkart.com"));

        // Supplier / Seller Accounts
        ACCOUNTS.put("seller_retailnet", new UserAccount("seller_retailnet", "seller123", "ROLE_SUPPLIER", "RetailNet Electronics Pvt Ltd", "retailnet@sellers.flipkart.com"));
        ACCOUNTS.put("seller_supercomnet", new UserAccount("seller_supercomnet", "seller123", "ROLE_SUPPLIER", "SuperComNet Tech", "supercomnet@sellers.flipkart.com"));
        ACCOUNTS.put("seller_omnitech", new UserAccount("seller_omnitech", "seller123", "ROLE_SUPPLIER", "OmniTech Smart Devices", "omnitech@sellers.flipkart.com"));
        ACCOUNTS.put("seller_indistyle", new UserAccount("seller_indistyle", "seller123", "ROLE_SUPPLIER", "IndiStyle Apparels", "indistyle@sellers.flipkart.com"));

        // Platform Admin Accounts
        ACCOUNTS.put("admin", new UserAccount("admin", "admin123", "ROLE_ADMIN", "Flipkart Platform Master Admin", "admin.ops@flipkart.internal"));
    }

    private void handleClient(Socket clientSocket) {
        String clientIp = clientSocket.getInetAddress().getHostAddress();
        try {
            clientSocket.setSoTimeout(Constants.SOCKET_TIMEOUT_MS);
            ObjectOutputStream out = new ObjectOutputStream(clientSocket.getOutputStream());
            out.flush();
            ObjectInputStream in = new ObjectInputStream(clientSocket.getInputStream());

            Message clientRequest = (Message) in.readObject();
            long startTime = System.currentTimeMillis();

            System.out.printf("[Gateway Router] Incoming: %-22s | Client: %-15s | ReqID: %s\n",
                    clientRequest.getType(), clientIp, clientRequest.getRequestId());

            Message serviceResponse;

            // Direct Gateway Handling for Authentication
            if (clientRequest.getType() == MessageType.AUTH_LOGIN) {
                serviceResponse = handleAuthLogin(clientRequest);
            } else if (clientRequest.getType() == MessageType.AUTH_REGISTER) {
                serviceResponse = handleAuthRegister(clientRequest);
            } else {
                // Determine Target Microservice Port based on Message Type
                int targetPort = routeMessage(clientRequest.getType());
                if (targetPort == -1) {
                    serviceResponse = Message.error(MessageType.RESPONSE_ERROR, "ApiGateway", clientRequest.getSender(),
                            "Unknown or unsupported operation: " + clientRequest.getType());
                } else {
                    serviceResponse = forwardToMicroservice(targetPort, clientRequest);
                }
            }

            long duration = System.currentTimeMillis() - startTime;
            System.out.printf("[Gateway Router] Completed: %-21s | Status: %-7s | Latency: %d ms\n",
                    clientRequest.getType(), (serviceResponse.isSuccess() ? "SUCCESS" : "FAILED"), duration);

            out.writeObject(serviceResponse);
            out.flush();

        } catch (Exception e) {
            System.err.println("[Gateway] Connection handling error: " + e.getMessage());
        }
    }

    private int routeMessage(MessageType type) {
        switch (type) {
            case GET_CATALOG:
            case SEARCH_PRODUCT:
            case GET_PRODUCT_DETAILS:
            case GET_PRODUCT_REVIEWS:
            case ADD_PRODUCT_REVIEW:
            case GET_HASH_RING:
            case SELLER_GET_PRODUCTS:
            case SELLER_ADD_PRODUCT:
            case SELLER_UPDATE_STOCK:
                return Constants.CATALOG_PORT;

            case ADD_TO_CART:
            case VIEW_CART:
            case REMOVE_FROM_CART:
            case CLEAR_CART:
            case CHECKOUT:
            case VIEW_ORDERS:
            case TOGGLE_WISHLIST:
            case GET_WISHLIST:
            case APPLY_COUPON:
            case GET_ORDER_TRACKING:
            case SELLER_DISPATCH_ORDER:
                return Constants.ORDER_PORT;

            case GET_WALLET_BALANCE:
            case ADD_WALLET_FUNDS:
            case SELLER_GET_FINANCES:
                return Constants.PAYMENT_PORT;

            default:
                return -1;
        }
    }

    private Message forwardToMicroservice(int targetPort, Message request) {
        try (Socket serviceSocket = new Socket(Constants.HOST, targetPort)) {
            serviceSocket.setSoTimeout(Constants.SOCKET_TIMEOUT_MS);
            
            ObjectOutputStream out = new ObjectOutputStream(serviceSocket.getOutputStream());
            out.flush();
            ObjectInputStream in = new ObjectInputStream(serviceSocket.getInputStream());

            out.writeObject(request);
            out.flush();

            return (Message) in.readObject();

        } catch (Exception e) {
            System.err.printf("[Gateway Circuit Breaker] Downstream microservice at port %d unavailable! (%s)\n",
                    targetPort, e.getMessage());
            return Message.error(MessageType.RESPONSE_ERROR, "ApiGateway", request.getSender(),
                    "Service Unavailable (Port " + targetPort + " is unreachable or timed out). Please retry.");
        }
    }

    @SuppressWarnings("unchecked")
    private Message handleAuthLogin(Message request) {
        if (!(request.getPayload() instanceof java.util.Map)) {
            return Message.error(MessageType.RESPONSE_ERROR, "ApiGateway", request.getSender(), "Invalid auth payload format");
        }
        java.util.Map<String, String> creds = (java.util.Map<String, String>) request.getPayload();
        String username = creds.get("username");
        String password = creds.get("password");
        String expectedRole = creds.get("expectedRole");
        if (expectedRole == null || expectedRole.trim().isEmpty()) {
            expectedRole = creds.get("role");
        }

        UserAccount acc = ACCOUNTS.get(username);
        if (acc != null && acc.password.equals(password)) {
            if (expectedRole != null && !expectedRole.trim().isEmpty()) {
                String exp = expectedRole.toUpperCase();
                String actual = acc.role.toUpperCase();
                boolean matches = (exp.contains("ADMIN") && actual.contains("ADMIN"))
                               || (exp.contains("SUPPLIER") && actual.contains("SUPPLIER"))
                               || (exp.contains("CUSTOMER") && actual.contains("CUSTOMER"));
                if (!matches) {
                    String actualFriendly = actual.contains("SUPPLIER") ? "Supplier" : actual.contains("ADMIN") ? "Admin" : "Customer";
                    return Message.error(MessageType.RESPONSE_ERROR, "ApiGateway", request.getSender(),
                            "Access Denied: Account '" + username + "' is registered as a " + actualFriendly + ". Please switch to the " + actualFriendly + " tab to log in.");
                }
            }

            java.util.Map<String, Object> session = new java.util.LinkedHashMap<>();
            session.put("username", acc.username);
            session.put("role", acc.role);
            session.put("displayName", acc.displayName);
            session.put("email", acc.email);
            session.put("token", "FK-JWT-" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase());

            KafkaEventBus.publish("system.lifecycle", 0, "USER_AUTHENTICATED",
                    "User " + acc.username + " (" + acc.role + ") logged in successfully");

            return Message.success(MessageType.RESPONSE_SUCCESS, "ApiGateway", request.getSender(),
                    (java.io.Serializable) session, "Authentication successful");
        } else {
            return Message.error(MessageType.RESPONSE_ERROR, "ApiGateway", request.getSender(),
                    "Authentication failed: Invalid username or password");
        }
    }

    @SuppressWarnings("unchecked")
    private Message handleAuthRegister(Message request) {
        if (!(request.getPayload() instanceof java.util.Map)) {
            return Message.error(MessageType.RESPONSE_ERROR, "ApiGateway", request.getSender(), "Invalid registration payload");
        }
        java.util.Map<String, String> data = (java.util.Map<String, String>) request.getPayload();
        String username = data.get("username");
        String password = data.get("password");
        String role = data.getOrDefault("role", "ROLE_CUSTOMER");
        String displayName = data.getOrDefault("displayName", username);
        String email = data.getOrDefault("email", username + "@flipkart.com");

        if (role.toUpperCase().contains("ADMIN")) {
            return Message.error(MessageType.RESPONSE_ERROR, "ApiGateway", request.getSender(),
                    "Administrator account creation is restricted. Only 1 Master Admin account is permitted.");
        }

        if (ACCOUNTS.containsKey(username)) {
            return Message.error(MessageType.RESPONSE_ERROR, "ApiGateway", request.getSender(), "Username already registered");
        }

        UserAccount newAcc = new UserAccount(username, password, role, displayName, email);
        ACCOUNTS.put(username, newAcc);

        java.util.Map<String, Object> session = new java.util.LinkedHashMap<>();
        session.put("username", newAcc.username);
        session.put("role", newAcc.role);
        session.put("displayName", newAcc.displayName);
        session.put("email", newAcc.email);
        session.put("token", "FK-JWT-" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase());

        return Message.success(MessageType.RESPONSE_SUCCESS, "ApiGateway", request.getSender(),
                (java.io.Serializable) session, "Registration successful");
    }

    public static void main(String[] args) {
        int port = Constants.GATEWAY_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {}
        }
        new ApiGatewayServer(port).start();
    }
}
