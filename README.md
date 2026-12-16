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
│   ├── gateway/            # API Gateway Server (Port 8000)
│   ├── catalog/            # Product Catalog Microservice (Port 8001)
│   ├── order/              # Order Service & 2PC Transaction Coordinator (Port 8002)
│   ├── payment/            # Payment Service & 2PC Escrow Participant (Port 8003)
│   ├── web/                # Embedded Java HTTP REST Web Server (Port 8080)
│   ├── client/             # Interactive Flipkart Customer Console CLI
│   └── test/               # Concurrency Flash Sale Stress Test
├── web/
│   └── index.html          # Flipkart Web Frontend (Customer Store, Seller Hub, Admin Console, 4-Step Checkout)
├── docs/                   # Academic Deliverables (Word Docs)
│   ├── ArchitectureofApp_RegNo.docx
│   ├── ParadigmsandAlgorithms_RegNo.docx
│   ├── RequirementSpecificationSimpleApp_RegNo.docx
│   └── Tutorial_UsageManual_RegNo.docx
├── presentation/           # Academic Slide Deck
│   └── Presentation_Flipkart_Distributed.pptx
├── bin/                    # Compiled Java .class bytecode
├── build.bat               # One-click compile script for all Java classes
├── start_web_server.bat    # Launches Web Server on :8080 and opens browser
├── start_all_servers.bat   # Launches all 4 microservices in separate windows
├── start_client.bat        # Launches interactive client console
├── run_flash_sale_simulation.bat # Launches 10-thread flash sale test
├── generate_all_formal_docs.py   # Regenerates all academic Word documents
├── generate_presentation.py      # Regenerates PowerPoint slide decks
└── package_submission.py   # Bundles everything into submission zip
```

---

## 🚀 Quick Execution Guide (Windows)

### 1. Compile Source Code
Double-click `build.bat` or run:
```powershell
javac -d bin -sourcepath src src/common/*.java src/catalog/*.java src/payment/*.java src/order/*.java src/gateway/*.java src/client/*.java src/web/*.java src/test/*.java
```

### 2. Launch the Flipkart Web Application
Double-click `start_web_server.bat` or run:
```powershell
java -cp bin web.FlipkartWebServer 8080
```
*Opens `http://localhost:8080` in your default browser.*

### 3. Launch the Distributed Socket Cluster (Optional for Full Microservice Mesh)
Double-click `start_all_servers.bat`:
- **Gateway Server:** `localhost:8000`
- **Catalog Microservice:** `localhost:8001`
- **Order Microservice (2PC):** `localhost:8002`
- **Payment Microservice:** `localhost:8003`

### 4. Launch Interactive Client CLI
Double-click `start_client.bat` or run:
```powershell
java -cp bin client.FlipkartClient
```

### 5. Run Concurrency Stress Test (Flash Sale)
Double-click `run_flash_sale_simulation.bat` or run:
```powershell
java -cp bin test.FlashSaleSimulation
```

---

## 📑 Assignment Deliverables Summary

All required academic deliverables are generated in both `.doc` and `.docx` formats (in `docs/`) and widescreen PowerPoint presentation (in `presentation/` and `docs/`):
1. [ArchitectureofApp_RegNo.doc](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/docs/ArchitectureofApp_RegNo.doc) / [.docx](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/docs/ArchitectureofApp_RegNo.docx): Comprehensive study of Flipkart's production architecture based on official developer platforms (FMS API v3.0, LMAPI, OMAPI, RMAPI, Webhooks) and engineering blogs (Big Billion Days 100k+ TPS concurrency, Kafka FDP, polyglot storage with Cassandra, HBase, Vitess, Aerospike).
2. [ParadigmsandAlgorithms_RegNo.doc](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/docs/ParadigmsandAlgorithms_RegNo.doc) / [.docx](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/docs/ParadigmsandAlgorithms_RegNo.docx): Rigorous identification of distributed paradigms (Microservices, Pub/Sub Event Streaming, CQRS, API Gateway, Distributed Caching) and distributed algorithms (Two-Phase Commit, Sagas, Redis Redlock / ZooKeeper Mutexes, Consistent Hashing, Raft/Paxos Consensus, Token Bucket Rate Limiting, Lamport/Vector Clocks, CAP/PACELC trade-offs).
3. [RequirementSpecificationSimpleApp_RegNo.doc](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/docs/RequirementSpecificationSimpleApp_RegNo.doc) / [.docx](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/docs/RequirementSpecificationSimpleApp_RegNo.docx): IEEE 830-compliant Software Requirement Specification proposing our simplified distributed version of Flipkart (FR-01 to FR-14, NFR-01 to NFR-06, 3 RBAC personas, 4-step checkout with CAPTCHA, 2PC coordination, and socket IPC protocol).
4. [Tutorial_UsageManual_RegNo.doc](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/docs/Tutorial_UsageManual_RegNo.doc) / [.docx](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/docs/Tutorial_UsageManual_RegNo.docx): Step-by-step setup guide, role walkthroughs (Customer Buy Now & Address change, Supplier Seller Hub, Administrator DC Command Center), 2PC checkout, live tracking, and cluster recovery.
5. [Presentation_Flipkart_Distributed.pptx](file:///d:/INTEGRATED_MTECH/SEMESTER_7/DC/flipkart_distributed_system/presentation/Presentation_Flipkart_Distributed.pptx): Professional 14-slide widescreen presentation deck covering the real developer architecture, distributed paradigms & algorithms, simplified Java implementation, 2PC protocol, and flash sale concurrency validation.

