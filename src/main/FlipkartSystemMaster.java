package main;

import catalog.CatalogService;
import common.Constants;
import gateway.ApiGatewayServer;
import order.OrderService;
import payment.PaymentService;
import web.FlipkartWebServer;

import java.awt.Desktop;
import java.net.URI;

/**
 * FlipkartSystemMaster runs all distributed nodes (Catalog, Payment, Order & 2PC, Gateway, Web UI)
 * inside a single robust supervisor process.
 */
public class FlipkartSystemMaster {

    public static void main(String[] args) {
        System.out.println("==========================================================================");
        System.out.println("         🛒 FLIPKART DISTRIBUTED E-COMMERCE PLATFORM MASTER CONTROLLER    ");
        System.out.println("==========================================================================");

        // 1. Start Catalog Service on Port 8001
        new Thread(() -> {
            new CatalogService(Constants.CATALOG_PORT).start();
        }, "Catalog-Service-Thread").start();

        // 2. Start Payment Service on Port 8003
        new Thread(() -> {
            new PaymentService(Constants.PAYMENT_PORT).start();
        }, "Payment-Service-Thread").start();

        // 3. Start Order Service & 2PC Coordinator on Port 8002
        new Thread(() -> {
            new OrderService(Constants.ORDER_PORT).start();
        }, "Order-Service-Thread").start();

        // Wait a moment for microservices to bind
        try { Thread.sleep(600); } catch (InterruptedException ignored) {}

        // 4. Start API Gateway on Port 8000
        new Thread(() -> {
            new ApiGatewayServer(Constants.GATEWAY_PORT).start();
        }, "Gateway-Service-Thread").start();

        // 5. Start Web Server on Port 8080
        new Thread(() -> {
            new FlipkartWebServer(Constants.WEB_PORT, "web").start();
        }, "WebServer-Thread").start();

        try { Thread.sleep(800); } catch (InterruptedException ignored) {}

        System.out.println("\n--------------------------------------------------------------------------");
        System.out.println("✔ ALL 5 DISTRIBUTED NODES ARE LIVE AND COMMUNICATING OVER TCP SOCKETS:");
        System.out.println("   [Port 8001] -> Catalog Microservice (Products & Stock Locks)");
        System.out.println("   [Port 8003] -> Payment Microservice (Wallets & 2PC Escrow)");
        System.out.println("   [Port 8002] -> Order Microservice & 2PC Coordinator (Carts & Transactions)");
        System.out.println("   [Port 8000] -> API Gateway Server (Reverse Proxy & Socket Routing)");
        System.out.println("   [Port 8080] -> Web UI Dashboard (http://localhost:8080)");
        System.out.println("--------------------------------------------------------------------------\n");
        System.out.println("👉 Open your browser at: http://localhost:8080");
        System.out.println("👉 Keep this console window open while using the platform.");
        System.out.println("--------------------------------------------------------------------------\n");

        // Automatically open browser
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI("http://localhost:8080"));
            }
        } catch (Exception ignored) {}
    }
}
