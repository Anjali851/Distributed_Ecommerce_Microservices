# Flipkart Distributed E-Commerce System (Java Sockets, 2PC & Web UI)

**Course:** Distributed Computing (Semester VII)  
**Project:** Distributed E-Commerce Architecture, Algorithms & Implementation  
**Technology Stack:** Pure Java SE Socket Programming (`java.net`, `java.io`, `java.util.concurrent`), Embedded Java HTTP Web Server (:8080), Responsive Flipkart Web UI (HTML5, Vanilla CSS, JS), Two-Phase Commit (2PC) Protocol, Role-Based Access Control (RBAC).

---

## 🌟 Project Highlights & Features

1. **Authentic Flipkart Web Application & Role-Based Dashboards:**
   - **Flipkart Classic Header & Branding:** Sticky navigation bar (`#2874f0`), Yellow *Explore Plus +* branding, search suggestions, and dynamic cart badge.
   - **3 Dedicated User Personas / Login Roles:**
     - 👤 **Customer / User (`user1` / `pass123`):** Product catalog browsing, deals filter, cart management, 4-step checkout with CAPTCHA, 2PC order confirmation, digital wallet recharge, and order tracking.
     - 🏬 **Supplier / Seller (`seller_retailnet` / `seller123`):** Flipkart Seller Hub access, live warehouse inventory table, one-click `+10 Stock` restocking, and modal to list new products with custom SKU, pricing, images, and categories.
     - 👑 **Platform Administrator (`admin` / `admin123`):** Distributed System Command Center with live node health heartbeats, supervisory oversight over all registered user and supplier accounts, live concurrency stress test triggers, real-time distributed audit event stream, and Seller Hub access.
   - **4-Step Flipkart Checkout Flow:** Step 1 (Login Verification) → Step 2 (Delivery Address) → Step 3 (Order Summary) → Step 4 (Payment Selection & 4-Digit CAPTCHA Verification).

2. **Distributed Microservices Topology over Raw Java TCP Sockets:**
   - **API Gateway Server (Port 8000):** Reverse-proxy routing, authentication token validation, RBAC enforcement, latency tracking, and circuit-breaking fallbacks.
   - **Catalog Microservice (Port 8001):** Multi-threaded in-memory inventory, category/keyword search, thread-safe atomic stock reservation locks, and supplier inventory ingestion.
   - **Order Service & 2PC Coordinator (Port 8002):** Shopping cart state, order history persistence, and Two-Phase Commit transaction orchestrator.
   - **Payment Microservice (Port 8003):** User digital wallet escrow, 2PC payment voting participant, and simulated settlement (Wallet/UPI/Card/COD).
   - **Web Server Bridge (`FlipkartWebServer.java`, Port 8080):** Embedded Java HTTP server providing REST API endpoints (`/api/catalog`, `/api/checkout`, `/api/auth/login`, `/api/seller/products`, `/api/admin/users`, `/api/admin/suppliers`, `/api/events`, `/api/stress-test`) and static asset hosting.

3. **Distributed Transaction Protocol: Two-Phase Commit (2PC):**
   - **Phase 1 (PREPARE):** Order Coordinator concurrently requests Catalog Service to lock stock units and Payment Service to hold buyer funds in escrow.
   - **Phase 2 (COMMIT / ROLLBACK):** If 100% of participants vote `VOTE_COMMIT`, the coordinator broadcasts `GLOBAL_COMMIT`. If any node aborts or encounters a socket timeout (3000ms), `GLOBAL_ROLLBACK` restores stock and refunds escrowed money.

4. **Zero-Overselling Flash Sale Concurrency Protection:**
   - Synchronized mutex locks and `ReentrantLock` guarantee atomic stock reservations during high-traffic surges.
   - Automated stress test (`FlashSaleSimulation.java` and Web Admin Stress Test) races 10 concurrent buyer threads for 3 stock units, resulting in exactly 3 successful checkouts and 7 clean rejections with 0 overselling.

---

## 📂 Project Structure

```
flipkart_distributed_system/
├── src/
│   ├── common/             # Serializable Message Protocol & Models (Product, Order, CartItem, Constants)
│   ├── catalog/            # Product Catalog Microservice (Port 8001)
│   ├── payment/            # Payment Service & 2PC Escrow Participant (Port 8003)
│   ├── order/              # Order Service & 2PC Transaction Coordinator (Port 8002)
│   ├── gateway/            # API Gateway Server (Port 8000)
│   ├── web/                # Embedded Java HTTP REST Web Server (Port 8080)
│   ├── main/               # Unified Master Controller launching all 5 nodes
│   ├── client/             # Interactive Flipkart Customer Console CLI
│   └── test/               # Concurrency Flash Sale Stress Test
├── web/
│   └── index.html          # Flipkart Web Frontend (Customer Store, Seller Hub, Admin Console, 4-Step Checkout)
├── screenshots/            # Application UI screenshots
├── docs/                   # Academic Deliverables (Word Docs)
├── presentation/           # Academic Slide Deck
└── bin/                    # Compiled Java .class bytecode (generated on build)
```

---

## 🚀 Manual Execution Guide & Guidelines

### Prerequisites
- **Java JDK 8 or higher** installed (`java -version` and `javac -version` must work in your terminal).
- **Zero external libraries required** — built strictly with standard Java SE APIs.
- Run all commands from the project root directory (`flipkart_distributed_system/`).

---

### Step 1: Compile All Java Source Files

**Windows (PowerShell):**
```powershell
New-Item -ItemType Directory -Force -Path bin
javac -d bin -sourcepath src src\common\*.java src\catalog\*.java src\payment\*.java src\order\*.java src\gateway\*.java src\client\*.java src\test\*.java src\web\*.java src\main\*.java
```

**Windows (CMD) / macOS / Linux:**
```bash
mkdir -p bin
javac -d bin -sourcepath src src/common/*.java src/catalog/*.java src/payment/*.java src/order/*.java src/gateway/*.java src/client/*.java src/test/*.java src/web/*.java src/main/*.java
```

---

### Step 2: Start the Full Platform (Recommended — Single Command)

Launch the unified master controller (`FlipkartSystemMaster`), which starts **all 4 microservices + the Web UI server** together in the required order:

```powershell
java -cp bin main.FlipkartSystemMaster
```

Once running, open **`http://localhost:8080`** in your browser.

---

### Step 3: Alternative — Start Each Microservice Manually (Separate Terminals)

If you prefer inspecting logs per node, open **5 separate terminals** in the project root and start them **in this exact order** (so dependencies bind before the gateway and web UI connect):

1. **Terminal 1 — Catalog Microservice (`localhost:8001`):**
   ```powershell
   java -cp bin catalog.CatalogService
   ```
2. **Terminal 2 — Payment Microservice (`localhost:8003`):**
   ```powershell
   java -cp bin payment.PaymentService
   ```
3. **Terminal 3 — Order Service & 2PC Coordinator (`localhost:8002`):**
   ```powershell
   java -cp bin order.OrderService
   ```
4. **Terminal 4 — API Gateway Server (`localhost:8000`):**
   ```powershell
   java -cp bin gateway.ApiGatewayServer
   ```
5. **Terminal 5 — Web UI HTTP Server (`http://localhost:8080`):**
   ```powershell
   java -cp bin web.FlipkartWebServer
   ```

---

### Step 4: Run Interactive Client CLI (Optional)

With the cluster running (Step 2 or Step 3), launch the interactive terminal client in a new terminal:

```powershell
java -cp bin client.FlipkartClient
```

---

### Step 5: Run the Flash Sale Concurrency Stress Test

With the cluster running (at least Catalog, Payment, Order, and API Gateway active), execute the 10-thread concurrency test in a new terminal:

```powershell
java -cp bin test.FlashSaleSimulation
```

**Expected behavior:** 10 concurrent buyer threads race for 3 limited stock units (`FK-APP-501`) via Two-Phase Commit, resulting in **3 committed orders**, **7 clean rejections**, and **0 overselling**.

---

### Troubleshooting & Guidelines
- **Port Conflicts (`8000`–`8003`, `8080`):** Ensure no previous Java server instances are still bound to ports `8000`, `8001`, `8002`, `8003`, or `8080` before starting.
- **Startup Order:** Always start **Catalog (`8001`)**, **Payment (`8003`)**, and **Order (`8002`)** before **API Gateway (`8000`)** and **Web Server (`8080`)**—or simply use `main.FlipkartSystemMaster`, which handles startup sequencing automatically.
- **Socket Timeout:** Inter-service calls enforce a `5000ms` timeout (`Constants.SOCKET_TIMEOUT_MS`), triggering automatic 2PC rollback if a downstream node stops responding.

---

## 📑 Assignment Deliverables Summary

All required academic deliverables are generated in both `.doc` and `.docx` formats (in `docs/`) and widescreen PowerPoint presentation (in `presentation/` and `docs/`):
1. [ArchitectureofApp_RegNo.doc](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/docs/ArchitectureofApp_RegNo.doc) / [.docx](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/docs/ArchitectureofApp_RegNo.docx): Comprehensive study of Flipkart's production architecture based on official developer platforms (FMS API v3.0, LMAPI, OMAPI, RMAPI, Webhooks) and engineering blogs (Big Billion Days 100k+ TPS concurrency, Kafka FDP, polyglot storage with Cassandra, HBase, Vitess, Aerospike).
2. [ParadigmsandAlgorithms_RegNo.doc](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/docs/ParadigmsandAlgorithms_RegNo.doc) / [.docx](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/docs/ParadigmsandAlgorithms_RegNo.docx): Rigorous identification of distributed paradigms (Microservices, Pub/Sub Event Streaming, CQRS, API Gateway, Distributed Caching) and distributed algorithms (Two-Phase Commit, Sagas, Redis Redlock / ZooKeeper Mutexes, Consistent Hashing, Raft/Paxos Consensus, Token Bucket Rate Limiting, Lamport/Vector Clocks, CAP/PACELC trade-offs).
3. [RequirementSpecificationSimpleApp_RegNo.doc](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/docs/RequirementSpecificationSimpleApp_RegNo.doc) / [.docx](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/docs/RequirementSpecificationSimpleApp_RegNo.docx): IEEE 830-compliant Software Requirement Specification proposing our simplified distributed version of Flipkart (FR-01 to FR-14, NFR-01 to NFR-06, 3 RBAC personas, 4-step checkout with CAPTCHA, 2PC coordination, and socket IPC protocol).
4. [Tutorial_UsageManual_RegNo.doc](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/docs/Tutorial_UsageManual_RegNo.doc) / [.docx](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/docs/Tutorial_UsageManual_RegNo.docx): Step-by-step setup guide, role walkthroughs (Customer Buy Now & Address change, Supplier Seller Hub, Administrator DC Command Center), 2PC checkout, live tracking, and cluster recovery.
5. [Presentation_Flipkart_Distributed.pptx](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/presentation/Presentation_Flipkart_Distributed.pptx): Professional 14-slide widescreen presentation deck covering the real developer architecture, distributed paradigms & algorithms, simplified Java implementation, 2PC protocol, and flash sale concurrency validation.

