package payment;

import common.*;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * PaymentService handles wallet balances, transaction processing, and functions
 * as a Participant in Two-Phase Commit (2PC) distributed checkout transactions.
 * Integrates with KafkaEventBus for distributed event logging.
 */
public class PaymentService {
    private final int port;
    private final Map<String, Double> userBalances = new ConcurrentHashMap<>();
    private final Map<String, PaymentHold> heldTransactions = new ConcurrentHashMap<>();
    private final ExecutorService threadPool = Executors.newCachedThreadPool();

    private static class PaymentHold {
        String userId;
        double amount;
        PaymentHold(String userId, double amount) {
            this.userId = userId;
            this.amount = amount;
        }
    }

    private final Map<String, Double> sellerSales = new ConcurrentHashMap<>();
    private final Map<String, Double> sellerCommissions = new ConcurrentHashMap<>();

    public PaymentService(int port) {
        this.port = port;
        seedInitialBalances();
    }

    private void seedInitialBalances() {
        // Customer Wallets
        userBalances.put("user1", 150000.00);
        userBalances.put("user2", 5000.00);
        userBalances.put("test_user", 100000.00);

        // Supplier / Seller Payout Accounts
        userBalances.put("seller_retailnet", 450000.00);
        userBalances.put("seller_supercomnet", 320000.00);
        userBalances.put("seller_omnitech", 180000.00);
        userBalances.put("seller_indistyle", 95000.00);
        userBalances.put("flipkart_platform_escrow", 500000.00);

        sellerSales.put("seller_retailnet", 1250000.00);
        sellerCommissions.put("seller_retailnet", 100000.00); // 8%

        sellerSales.put("seller_supercomnet", 890000.00);
        sellerCommissions.put("seller_supercomnet", 89000.00); // 10%

        sellerSales.put("seller_omnitech", 540000.00);
        sellerCommissions.put("seller_omnitech", 64800.00); // 12%

        sellerSales.put("seller_indistyle", 280000.00);
        sellerCommissions.put("seller_indistyle", 42000.00); // 15%
    }

    public void start() {
        System.out.println("===============================================================");
        System.out.println("💳 [Payment Service] Initializing on Port " + port + "...");
        System.out.println("   * Initialized default customer wallets with test balances.");
        System.out.println("   * Concurrency Model: Multi-threaded with isolated 2PC escrow.");
        System.out.println("===============================================================");

        KafkaEventBus.publish("system.lifecycle", 0, "PAYMENT_SERVICE_ONLINE",
                "Payment Service started on port " + port + ". Wallets synced.");
        KafkaEventBus.publish("payments.events", 2, "WALLET_LEDGER_SYNC",
                "Customer wallet accounts synchronized with Escrow manager");

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                threadPool.execute(() -> handleConnection(clientSocket));
            }
        } catch (Exception e) {
            System.err.println("[Payment Service] Server error: " + e.getMessage());
        }
    }

    private void handleConnection(Socket socket) {
        try {
            socket.setSoTimeout(Constants.SOCKET_TIMEOUT_MS);
            ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

            Message request = (Message) in.readObject();
            System.out.printf("[Payment Service] Received %s (ReqId: %s) from %s\n",
                    request.getType(), request.getRequestId(), request.getSender());

            Message response = processMessage(request);
            out.writeObject(response);
            out.flush();
        } catch (Exception e) {
            System.err.println("[Payment Service] Error handling client: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private synchronized Message processMessage(Message request) {
        switch (request.getType()) {
            case GET_WALLET_BALANCE: {
                String userId = (String) request.getPayload();
                double balance = userBalances.getOrDefault(userId, 50000.00);
                userBalances.putIfAbsent(userId, balance);
                return Message.success(MessageType.RESPONSE_SUCCESS, "PaymentService", request.getSender(),
                        balance, String.format("Balance for %s: ₹%.2f", userId, balance));
            }

            case ADD_WALLET_FUNDS: {
                Map<String, Object> data = (Map<String, Object>) request.getPayload();
                String userId = (String) data.get("userId");
                double amount = ((Number) data.get("amount")).doubleValue();

                double current = userBalances.getOrDefault(userId, 0.0);
                double updated = current + amount;
                userBalances.put(userId, updated);

                KafkaEventBus.publish("payments.events", 2, "WALLET_TOPPED_UP",
                        "User " + userId + " topped up ₹" + String.format("%.2f", amount) +
                        ". New balance: ₹" + String.format("%.2f", updated));

                System.out.printf("  [Wallet Update] Added ₹%.2f to %s. New Balance: ₹%.2f\n", amount, userId, updated);
                return Message.success(MessageType.RESPONSE_SUCCESS, "PaymentService", request.getSender(),
                        updated, "Funds added successfully");
            }

            // ================= 2PC Participant Implementation =================
            case TWO_PC_PREPARE_PAYMENT: {
                Map<String, Object> paymentInfo = (Map<String, Object>) request.getPayload();
                String userId = (String) paymentInfo.get("userId");
                double amount = ((Number) paymentInfo.get("amount")).doubleValue();
                String txnId = request.getRequestId();

                System.out.printf("  [2PC - Phase 1: PREPARE] Verifying Flipkart Wallet (2PC Escrow) payment for Txn: %s (User: %s, Amount: ₹%.2f)\n",
                        txnId, userId, amount);

                double currentBalance = userBalances.getOrDefault(userId, 0.0);
                if (currentBalance >= amount) {
                    userBalances.put(userId, currentBalance - amount);
                    heldTransactions.put(txnId, new PaymentHold(userId, amount));

                    KafkaEventBus.publish("payments.events", 2, "FUNDS_ESCROW_HELD",
                            "Txn " + txnId + ": ₹" + String.format("%.2f", amount) + " locked in Escrow from " + userId);

                    System.out.printf("  [2PC - Phase 1] >>> VOTE_COMMIT for Txn: %s (₹%.2f held in escrow)\n", txnId, amount);
                    return Message.success(MessageType.RESPONSE_SUCCESS, "PaymentService", request.getSender(),
                            TransactionVote.VOTE_COMMIT, "Payment funds verified and held in escrow");
                } else {
                    System.out.printf("  [2PC - Phase 1] >>> VOTE_ABORT for Txn: %s (Insufficient balance: ₹%.2f < ₹%.2f)\n",
                            txnId, currentBalance, amount);
                    return Message.success(MessageType.RESPONSE_SUCCESS, "PaymentService", request.getSender(),
                            TransactionVote.VOTE_ABORT,
                            String.format("Insufficient balance (Avail: ₹%.2f, Req: ₹%.2f)", currentBalance, amount));
                }
            }

            case TWO_PC_COMMIT: {
                String txnId = request.getRequestId();
                System.out.printf("  [2PC - Phase 2: COMMIT] Finalizing payment for Txn: %s\n", txnId);
                PaymentHold hold = heldTransactions.remove(txnId);
                if (hold != null) {
                    String txnRef = "FK-PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

                    KafkaEventBus.publish("payments.events", 2, "PAYMENT_CAPTURED",
                            "Txn " + txnId + ": Payment finalized! Ref: " + txnRef +
                            " (₹" + String.format("%.2f", hold.amount) + ")");

                    System.out.printf("  [2PC - Phase 2] >>> Payment captured. Txn Ref: %s\n", txnRef);
                    return Message.success(MessageType.RESPONSE_SUCCESS, "PaymentService", request.getSender(),
                            txnRef, "Payment captured successfully");
                }
                return Message.error(MessageType.RESPONSE_ERROR, "PaymentService", request.getSender(),
                        "No held funds found for Txn: " + txnId);
            }

            case TWO_PC_ROLLBACK: {
                String txnId = request.getRequestId();
                System.out.printf("  [2PC - Phase 2: ROLLBACK] Refunding held funds for Txn: %s\n", txnId);
                PaymentHold hold = heldTransactions.remove(txnId);
                if (hold != null) {
                    double current = userBalances.getOrDefault(hold.userId, 0.0);
                    userBalances.put(hold.userId, current + hold.amount);

                    KafkaEventBus.publish("payments.events", 2, "PAYMENT_ROLLED_BACK",
                            "Txn " + txnId + ": ₹" + String.format("%.2f", hold.amount) +
                            " refunded to " + hold.userId);

                    System.out.printf("  [2PC - Phase 2] >>> Refunded ₹%.2f to %s. Restored Balance: ₹%.2f\n",
                            hold.amount, hold.userId, current + hold.amount);
                    return Message.success(MessageType.RESPONSE_SUCCESS, "PaymentService", request.getSender(),
                            null, "Payment rollback successful");
                }
                return Message.success(MessageType.RESPONSE_SUCCESS, "PaymentService", request.getSender(),
                        null, "No payment hold to rollback");
            }

            // ================= Seller Financials =================
            case SELLER_GET_FINANCES: {
                String sellerId = (String) request.getPayload();
                if (sellerId == null || sellerId.isEmpty()) sellerId = "seller_retailnet";

                double balance = userBalances.getOrDefault(sellerId, 250000.00);
                double gross = sellerSales.getOrDefault(sellerId, balance * 1.5);
                double commission = sellerCommissions.getOrDefault(sellerId, gross * 0.10);

                Map<String, Object> finances = new LinkedHashMap<>();
                finances.put("sellerId", sellerId);
                finances.put("availablePayout", balance);
                finances.put("grossRevenue", gross);
                finances.put("commissionDeducted", commission);
                finances.put("netDisbursed", gross - commission);
                finances.put("payoutSchedule", "Weekly Automated NEFT / IMPS Transfer via eKart Financial Gateway");
                finances.put("escrowHealth", "100% SECURE - Backed by 2PC Atomicity");

                return Message.success(MessageType.RESPONSE_SUCCESS, "PaymentService", request.getSender(),
                        (Serializable) finances, "Seller financial overview retrieved");
            }

            case HEARTBEAT:
                return Message.success(MessageType.RESPONSE_SUCCESS, "PaymentService", request.getSender(),
                        "ALIVE", "Payment service is operational");

            default:
                return Message.error(MessageType.RESPONSE_ERROR, "PaymentService", request.getSender(),
                        "Unknown command: " + request.getType());
        }
    }

    public static void main(String[] args) {
        int port = Constants.PAYMENT_PORT;
        if (args.length > 0) {
            try { port = Integer.parseInt(args[0]); } catch (NumberFormatException ignored) {}
        }
        new PaymentService(port).start();
    }
}
