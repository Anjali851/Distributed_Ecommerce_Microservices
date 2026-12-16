package common;

import java.io.Serializable;

public class Constants {
    public static final String HOST = "127.0.0.1";
    
    // Port mappings for Microservices
    public static final int GATEWAY_PORT = 8000;
    public static final int CATALOG_PORT = 8001;
    public static final int ORDER_PORT = 8002;
    public static final int PAYMENT_PORT = 8003;
    public static final int WEB_PORT = 8080;

    // Timeout settings (in ms)
    public static final int SOCKET_TIMEOUT_MS = 5000;
}
