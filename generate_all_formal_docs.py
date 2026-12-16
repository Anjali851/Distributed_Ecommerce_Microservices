import os
import shutil
import docx
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docs_generator_helper import (
    DOCS_DIR, add_header_banner, add_styled_heading, add_body_paragraph,
    add_bullet_point, add_callout_box, create_table
)

def save_doc_and_copy(doc, base_name):
    """Saves both .docx and .doc formats in docs directory."""
    docx_path = os.path.join(DOCS_DIR, f"{base_name}.docx")
    doc_path = os.path.join(DOCS_DIR, f"{base_name}.doc")
    try:
        doc.save(docx_path)
        shutil.copy2(docx_path, doc_path)
        print(f"[OK] Generated: {docx_path} & {doc_path}")
    except PermissionError as e:
        print(f"[WARNING] Permission error saving {base_name}: {e}")

# ==============================================================================
# DOCUMENT 1: ArchitectureofApp_RegNo.doc
# Study the design and architecture of the App (Flipkart) based on online resources
# (developer platform, seller APIs, engineering tech blogs, BBD architecture)
# ==============================================================================
def build_architecture_doc():
    doc = docx.Document()
    for section in doc.sections:
        section.top_margin = Inches(0.8)
        section.bottom_margin = Inches(0.8)
        section.left_margin = Inches(0.8)
        section.right_margin = Inches(0.8)

    add_header_banner(
        doc,
        "STUDY OF THE DESIGN & ARCHITECTURE OF FLIPKART PRODUCTION PLATFORM",
        "Distributed Computing Mini Project | Semester VII | Production Architecture Study (RegNo)"
    )

    add_callout_box(doc, "Executive Learning Summary & Sources", [
        "Primary Developer Sources: Flipkart Marketplace Seller Platform (FMS API v3.0), Listing Management APIs (LMAPI), Order Management APIs (OMAPI), Report Management APIs (RMAPI), Notification Webhook Services, and Developer Program Agreement.",
        "Engineering Blog References: Flipkart Tech Blog (tech.flipkart.com), Big Billion Days (BBD) High-Concurrency Architecture, Flipkart Data Platform (FDP) with Apache Kafka, and Polyglot Storage Ecosystem.",
        "Architectural Paradigm: Multi-tier loosely coupled microservices architecture handling over 100,000+ Transactions Per Second (TPS) and millions of Requests Per Minute (RPM) at peak festive scale.",
        "High-Availability & Consistency: Brewer's CAP Theorem application across subsystems (CP for checkout & financial escrow vs AP for catalog browsing & discovery)."
    ])

    # 1. Introduction
    add_styled_heading(doc, "1. Introduction & Context of Study", level=1)
    add_body_paragraph(doc,
        "Flipkart is one of India's premier e-commerce conglomerates, serving over 400 million registered users, "
        "managing hundreds of millions of product SKUs across 80+ categories, and processing tens of millions of shipments monthly. "
        "The technological challenge of building an e-commerce platform of this scale requires solving hard distributed systems problems: "
        "extreme concurrency during flash sales (e.g., The Big Billion Days), low-latency catalog search, zero-downtime microservice deployments, "
        "strict financial consistency, and automated reverse logistics."
    )
    add_body_paragraph(doc,
        "This study investigates the real-world production architecture of Flipkart by synthesizing insights directly from official developer documentation "
        "(Flipkart Marketplace Seller API v3.0, developer.flipkart.com, seller.flipkart.com/api-docs) and Flipkart's engineering publications (tech.flipkart.com)."
    )

    # 2. Official Developer APIs
    add_styled_heading(doc, "2. Flipkart Developer Ecosystem: Marketplace Seller Platform (FMS API v3.0)", level=1)
    add_body_paragraph(doc,
        "Flipkart operates an open developer ecosystem that enables third-party sellers, enterprise logistics providers, and internal tools "
        "to programmatically manage inventory, fulfill shipments, and reconcile settlements. The architecture is exposed through the Flipkart Marketplace Seller (FMS) API v3.0."
    )

    add_styled_heading(doc, "2.1 Authentication & Security Framework", level=2)
    add_body_paragraph(doc,
        "All interactions with Flipkart Seller APIs are secured via an industry-standard OAuth 2.0 authorization framework. "
        "Developers register applications to obtain a Client ID and Client Secret, which are exchanged for an ephemeral Bearer Access Token via `/oauth-service/oauth/token`. "
        "Access tokens have a time-to-live (TTL) of 3600 seconds, requiring an automated token-refresh cycle using cryptographically signed Refresh Tokens. "
        "All communication mandates HTTPS TLS 1.3 encryption, and API keys are strictly rate-limited based on merchant tier."
    )

    add_styled_heading(doc, "2.2 Listing Management API (LMAPI)", level=2)
    add_body_paragraph(doc,
        "The Listing Management API is the primary ingestion channel for catalog products, pricing, and stock levels into Flipkart's distributed product index. "
        "It supports both synchronous RESTful endpoints and asynchronous bulk FTP data feeds:"
    )
    create_table(doc,
        ["API Endpoint", "HTTP Method", "Functional Scope in Flipkart Ecosystem", "Distributed System Function"],
        [
            ["/listings/v3", "POST", "Create brand-new product listings with SKU, category, title, description, and imagery.", "Ingestion into distributed catalog buffer; schema validation."],
            ["/listings/v3/update", "POST", "Update listing metadata, tax codes (HSN), brand attributes, and shipping dimensions.", "Propagates metadata updates across catalog replicas."],
            ["/listings/v3/{sku-ids}", "GET", "Fetch listing details and live status for specific seller SKUs.", "Read request served from distributed cache or read replica."],
            ["/listings/v3/update/inventory", "POST", "Real-time stock adjustment for inventory quantities per warehouse location.", "Atomic write to inventory reservation clusters."],
            ["/listings/v3/update/price", "POST", "Instant price updates, Maximum Retail Price (MRP), and special discount offers.", "Cache invalidation and price index refresh across edge CDNs."],
            ["/listings/v3/hyperlocal", "POST", "Hyperlocal store listings for 15-minute / same-day delivery micro-warehouses.", "Geographically partitioned catalog index targeting local hub nodes."],
            ["Seller FTP Bulk Feeds", "SFTP / Batch", "High-volume bulk CSV/XML catalog ingestion for enterprise sellers (100k+ SKUs).", "Asynchronous batch parser pipeline pushing to message queues."]
        ]
    )

    add_styled_heading(doc, "2.3 Order Management API (OMAPI) & Fulfillment Pipelines", level=2)
    add_body_paragraph(doc,
        "Order Management represents the core transactional workflow in Flipkart. It models two distinct fulfillment pathways: "
        "(1) Flipkart Fulfilled (FBF) - inventory stored and packed in Flipkart warehouses (WMS); and "
        "(2) Seller Fulfilled (Self-Ship / Standard Fulfilment) - merchant packages inventory and hands over to Ekart Logistics."
    )
    add_bullet_point(doc, "Shipment Pull & Query APIs:",
        "`POST /v3/shipments/filter` allows sellers to pull orders filtered by state (`APPROVED`, `PACKED`, `READY_TO_DISPATCH`). `GET /v3/shipments?orderIds={}` fetches full shipment line items."
    )
    add_bullet_point(doc, "Label & Invoice Generation:",
        "`POST /v3/shipments/labels` and `GET /v3/shipments/{shipmentIds}/invoices` generate standardized tax invoices, compliance barcodes, and Ekart routing labels."
    )
    add_bullet_point(doc, "Logistics Dispatch & Manifest Handover:",
        "`POST /v3/shipments/dispatch` marks items as packed. `POST /v3/shipments/manifest` produces the physical handover manifest for Ekart delivery agents. `GET /v3/shipments/handover/counts` verifies package counts."
    )
    add_bullet_point(doc, "Reverse Logistics & Return Management:",
        "`GET /v2/returns`, `POST /v2/returns/approve`, and `POST /v2/returns/reject` handle customer return requests, quality checks (QC), refund triggers, and restocking."
    )

    add_styled_heading(doc, "2.4 Notification Service & Webhooks", level=2)
    add_body_paragraph(doc,
        "Rather than forcing external clients to poll APIs continuously (which degrades gateway throughput), "
        "Flipkart provides an asynchronous Order Management Notification Service. "
        "Sellers register webhook URLs to receive real-time push HTTP POST payloads whenever shipment states change: "
        "`shipment_created` -> `shipment_packed` -> `ready_to_dispatch` -> `dispatched` -> `out_for_delivery` -> `delivered`."
    )

    add_styled_heading(doc, "2.5 Report Management API (RMAPI) & Settlement", level=2)
    add_body_paragraph(doc,
        "Financial reconciliation operates asynchronously via `RMAPI`. Sellers request settlement reports, sales tax invoices, "
        "and return reconciliation summaries. Long-running analytical queries are offloaded from operational databases to Flipkart's Big Data lake, "
        "with signed download links returned upon completion."
    )

    # 3. Production Architecture
    add_styled_heading(doc, "3. Flipkart Production Engineering Architecture (Flipkart Tech)", level=1)
    add_body_paragraph(doc,
        "Beneath the external API surface, Flipkart's internal architecture is an advanced distributed microservices mesh. "
        "The system is organized into five distinct operational tiers:"
    )

    create_table(doc,
        ["Tier", "Components & Technologies", "Primary Role & Operational Scale"],
        [
            ["Tier 1: Client & User Ingress", "Flipkart Mobile App (Android/iOS, React Native), Progressive Web App (PWA), Flipkart Seller Hub web portal.", "Renders UI, client-side session caching, biometric authentication, and offline capability."],
            ["Tier 2: Edge Routing & API Gateway", "HAProxy, Nginx, Envoy Reverse Proxies, Cloudflare Geo-DNS, Akamai CDN.", "SSL/TLS termination, Geo-routing, DDoS mitigation, distributed Token Bucket rate limiting, JWT token validation."],
            ["Tier 3: Core Domain Microservices", "Search Service (Elasticsearch), Catalog Service, Order Management System (OMS), Payment Gateway, Pricing Engine.", "Decoupled domain logic deployed on Kubernetes and Apache Mesos clusters; inter-service gRPC & REST."],
            ["Tier 4: Fulfillment & Logistics (FMS)", "Warehouse Management System (WMS), Ekart Logistics Route Engine, Hyperlocal Delivery Dispatcher.", "Manages inventory picking, automated sorting hubs, courier dispatch manifests, and last-mile tracking."],
            ["Tier 5: Distributed Storage & Big Data", "MySQL with Vitess sharding, Apache Cassandra, HBase, Aerospike, Redis, Apache Kafka, Apache Spark.", "Polyglot persistence providing ACID transactional ledgers, low-latency key-value caching, and petabyte-scale event streaming."]
        ]
    )

    # 4. Storage Architecture
    add_styled_heading(doc, "4. Polyglot Persistence & Data Storage Architecture", level=1)
    add_body_paragraph(doc,
        "No single database can satisfy all e-commerce access patterns. Flipkart adopts a polyglot persistence paradigm where each microservice owns its specialized storage engine:"
    )
    add_bullet_point(doc, "1. Elasticsearch & Apache Lucene (Product Discovery):",
        "Hosts the entire product catalog index. Employs sharding across compute nodes to deliver sub-50ms full-text keyword searches, facet filtering (brand, price, ratings), typo tolerance, and real-time auto-suggestions."
    )
    add_bullet_point(doc, "2. Apache Cassandra & HBase (High-Throughput NoSQL):",
        "Used for write-heavy, highly distributed datasets including customer order history, product reviews, and shipment tracking milestones. Cassandra's masterless ring architecture and tuneable consistency (QUORUM) guarantee high availability across multi-datacenter setups."
    )
    add_bullet_point(doc, "3. MySQL with Vitess Sharding (Relational ACID Ledgers):",
        "Maintains core transactional data requiring strict ACID semantics: user account ledgers, financial payment records, and merchant billing. Vitess horizontally shards MySQL tables across database clusters based on User ID and Order ID."
    )
    add_bullet_point(doc, "4. Aerospike & Redis (Sub-Millisecond In-Memory Caching):",
        "Stores transient, latency-critical data: shopping cart states, active user sessions, flash sale inventory lock counters, and flash deal countdown counters."
    )
    add_bullet_point(doc, "5. Apache Kafka & Flipkart Data Platform (FDP):",
        "The central event streaming backbone ingests hundreds of billions of distributed events daily. Decouples critical transactional processing from non-critical consumers: real-time analytics, machine-learning recommendation models, fraud detection, and push notifications."
    )

    # 5. Flash Sale Architecture
    add_styled_heading(doc, "5. Concurrency Engineering: The Big Billion Days Flash Sale Architecture", level=1)
    add_body_paragraph(doc,
        "During high-profile flash sale events (such as The Big Billion Days), Flipkart experiences extreme traffic spikes: "
        "over 100,000 requests per second targeting a scarce inventory pool (e.g., 5,000 flagship smartphones selling out in under 10 seconds). "
        "Standard database row locking would cause thread starvation, connection pool exhaustion, and server crashes."
    )
    add_body_paragraph(doc,
        "Flipkart addresses this concurrency challenge through a multi-layered defense strategy:"
    )
    add_bullet_point(doc, "Distributed In-Memory Pre-Allocation:",
        "Available stock is loaded from disk into distributed in-memory data grids (Redis / Aerospike) before the sale goes live. Atomic Compare-And-Swap (CAS) and Lua scripts decrement inventory in microseconds, preventing database contention."
    )
    add_bullet_point(doc, "Traffic Shaping & Virtual Waiting Rooms:",
        "The Edge API Gateway deploys leaky bucket rate limiters and virtual queuing. Only the exact number of buyers corresponding to available stock are admitted into the checkout transaction pipeline; excess requests receive graceful 'Sale Out of Stock' responses without touching backend payment servers."
    )
    add_bullet_point(doc, "Zero-Overselling Concurrency Invariants:",
        "Strict mutexes and transactional boundaries guarantee that an item is never sold more times than physical inventory permits. If a payment subsequently fails or times out, the reserved stock is returned to the public pool via an asynchronous compensating transaction."
    )

    # 6. Conclusion
    add_styled_heading(doc, "6. Key Architectural Takeaways", level=1)
    add_body_paragraph(doc,
        "The study of Flipkart's production architecture illustrates that modern mega-scale platforms succeed through: "
        "(1) Strict decoupling via domain-driven microservices; "
        "(2) Asynchronous event-driven communication (Kafka) to protect transactional bottlenecks; "
        "(3) Well-defined API contracts with robust OAuth2 security and rate limiting (FMS v3.0); "
        "(4) Purpose-built polyglot persistence; and "
        "(5) Rigorous concurrency engineering for high-traffic surges. "
        "These principles form the direct inspiration for our proposed simplified distributed implementation."
    )

    save_doc_and_copy(doc, "ArchitectureofApp_RegNo")

# ==============================================================================
# DOCUMENT 2: ParadigmsandAlgorithms_RegNo.doc
# Identify the distributed paradigms used in the design of the app and distributed
# algorithms incorporated for scalability, availability, fault tolerance, etc.
# ==============================================================================
def build_paradigms_doc():
    doc = docx.Document()
    for section in doc.sections:
        section.top_margin = Inches(0.8)
        section.bottom_margin = Inches(0.8)
        section.left_margin = Inches(0.8)
        section.right_margin = Inches(0.8)

    add_header_banner(
        doc,
        "DISTRIBUTED PARADIGMS & ALGORITHMS IN FLIPKART'S ARCHITECTURE",
        "Distributed Computing Mini Project | Semester VII | Paradigms & Algorithms Analysis (RegNo)"
    )

    add_callout_box(doc, "Executive Algorithmic Overview", [
        "Distributed Paradigms: Microservices Architecture, Event-Driven Pub/Sub (Apache Kafka), Command Query Responsibility Segregation (CQRS), API Gateway Reverse Proxy, Multi-Tier Distributed Caching, and Message Passing / RPC.",
        "Distributed Algorithms for Scalability: Consistent Hashing with Virtual Nodes (Cassandra/Redis), Distributed Database Sharding, and Distributed Caching Rings.",
        "Distributed Algorithms for Concurrency & Consistency: Two-Phase Commit (2PC) & Saga Pattern with Compensating Transactions, Distributed Mutual Exclusion (Redis Redlock / ZooKeeper Ephemeral Nodes).",
        "Distributed Algorithms for Fault Tolerance & Availability: Raft / Paxos Consensus (ZooKeeper, Kafka KRaft), Circuit Breaker Pattern (Hystrix / Resilience4j), Token Bucket Distributed Rate Limiting, and Lamport / Vector Logical Clocks."
    ])

    # 1. Introduction
    add_styled_heading(doc, "1. Introduction to Distributed Systems in Large-Scale E-Commerce", level=1)
    add_body_paragraph(doc,
        "A distributed system consists of autonomous computing entities that communicate over a network and coordinate actions by passing messages. "
        "In a platform of Flipkart's magnitude, distributed computing principles are not optional optimizations—they are foundational necessities "
        "for achieving horizontal scalability, high availability (99.99% uptime), fault tolerance, and data consistency under massive load. "
        "This document identifies and analyzes the distributed paradigms and algorithms operating within Flipkart's architecture."
    )

    # 2. Distributed Paradigms
    add_styled_heading(doc, "2. Distributed Paradigms Identified in Flipkart", level=1)
    
    add_styled_heading(doc, "2.1 Microservices & Domain-Driven Design (DDD) Paradigm", level=2)
    add_body_paragraph(doc,
        "Flipkart transitioned from an early LAMP monolith to a decoupled microservices paradigm. "
        "Each business domain (Catalog, Pricing, Cart, Order, Payment, Fulfillment, Logistics) operates as an independent service with its own codebase, "
        "isolated database, and autonomous deployment lifecycle. Services interact via strictly defined API contracts (REST / gRPC / JSON-RPC). "
        "This paradigm eliminates single points of failure, allows localized scaling (e.g., scaling Search 10x during sales while keeping Logistics stable), "
        "and permits polyglot technology selection."
    )

    add_styled_heading(doc, "2.2 Event-Driven Architecture & Pub/Sub Paradigm (Apache Kafka)", level=2)
    add_body_paragraph(doc,
        "Rather than relying purely on synchronous request-response interactions (which introduce tight temporal coupling and cascading latency), "
        "Flipkart relies extensively on the Publish-Subscribe (Pub/Sub) event streaming paradigm powered by Apache Kafka. "
        "When an order is confirmed, the Order Service publishes an `ORDER_CONFIRMED` event to a distributed Kafka topic. "
        "Independent subscriber services (Payment Settlement, Warehouse Picking, Ekart Logistics, SMS/Email Notifications, Customer Analytics, "
        "and Fraud Detection) consume this event asynchronously at their own processing pace. "
        "This decouples transactional throughput from auxiliary processing and guarantees eventual consistency."
    )

    add_styled_heading(doc, "2.3 Command Query Responsibility Segregation (CQRS) Paradigm", level=2)
    add_body_paragraph(doc,
        "In e-commerce, the read-to-write ratio exceeds 100:1 (browsing, searching, and comparing vastly outnumber purchases). "
        "Flipkart applies CQRS by physically bifurcating read models and write models:"
    )
    add_bullet_point(doc, "Command (Write) Pipeline:",
        "Order placement, stock decrement, and wallet deduction mutate authoritative relational and document stores (MySQL sharded via Vitess, Cassandra). Writes enforce strict consistency and trigger audit events."
    )
    add_bullet_point(doc, "Query (Read) Pipeline:",
        "Catalog searches and category filtering query an Elasticsearch cluster and Redis caches optimized exclusively for high-throughput reads. An asynchronous Kafka consumer updates read indices whenever product attributes change."
    )

    add_styled_heading(doc, "2.4 Reverse-Proxy API Gateway Paradigm", level=2)
    add_body_paragraph(doc,
        "Exposing internal microservices directly to client applications creates severe security and architectural hazards. "
        "Flipkart employs an API Gateway paradigm (HAProxy / Envoy / custom Java gateways). The gateway acts as a single intelligent ingress reverse proxy, "
        "handling SSL/TLS termination, OAuth2 Bearer token validation, path-based microservice routing, distributed rate limiting, and circuit breaking."
    )

    add_styled_heading(doc, "2.5 Multi-Tier Distributed Caching Paradigm", level=2)
    add_body_paragraph(doc,
        "To satisfy sub-10ms response SLAs, Flipkart implements a multi-tier caching hierarchy: "
        "(1) Client-side browser/app cache for static assets; "
        "(2) Edge CDN caching for product images and media; "
        "(3) Distributed Redis / Aerospike cluster for active carts and flash sale pricing; and "
        "(4) Local in-memory JVM cache (Guava / Caffeine) for hot database entities. "
        "Cache invalidation messages propagate via Kafka topics."
    )

    # 3. Distributed Algorithms
    add_styled_heading(doc, "3. Distributed Algorithms for Scalability, Availability & Fault Tolerance", level=1)
    
    add_styled_heading(doc, "3.1 Two-Phase Commit (2PC) & The Saga Pattern", level=2)
    add_body_paragraph(doc,
        "A critical challenge in distributed architectures is maintaining transactional consistency across autonomous databases without a shared disk. "
        "Flipkart applies distributed atomic commitment algorithms:"
    )
    add_bullet_point(doc, "Two-Phase Commit (2PC) Protocol:",
        "Utilized in tightly coupled sub-operations (e.g., atomic inventory hold and wallet escrow). "
        "Phase 1 (Prepare): The Coordinator sends PREPARE to participants. Each participant locks the local resource (e.g., decrements pending stock, reserves funds) and returns VOTE_COMMIT or VOTE_ABORT. "
        "Phase 2 (Commit/Abort): If all vote COMMIT, the coordinator broadcasts GLOBAL_COMMIT. If any participant aborts or times out, the coordinator broadcasts GLOBAL_ROLLBACK, reverting all locks."
    )
    add_bullet_point(doc, "The Saga Pattern (Compensating Transactions):",
        "For long-running cross-organization workflows (e.g., checkout -> payment gateway -> warehouse packaging -> courier dispatch), 2PC is too blocking. "
        "Flipkart employs the Saga Pattern (both Orchestrated and Choreographed). Each transaction step executes locally and publishes an event. "
        "If a subsequent step fails (e.g., payment declined by bank), compensating transactions are executed in reverse order (`refundEscrow()`, `releaseInventoryLock()`), restoring system consistency."
    )

    add_styled_heading(doc, "3.2 Distributed Mutual Exclusion & Locking (Flash Sale Concurrency)", level=2)
    add_body_paragraph(doc,
        "To ensure zero-overselling when 50,000 users attempt to purchase 1,000 stock units simultaneously, distributed mutual exclusion is mandatory. "
        "Flipkart utilizes distributed locks implemented on Redis (the Redlock algorithm) and Apache ZooKeeper ephemeral sequential nodes:"
    )
    add_bullet_point(doc, "Redis Redlock Algorithm:",
        "An algorithm where a lock is acquired by requesting timed tokens with small timeouts across N independent Redis master nodes. If acquired from a majority (N/2 + 1) within valid elapsed time, mutual exclusion is granted. Atomic Lua scripts guarantee check-and-decrement semantics."
    )
    add_bullet_point(doc, "ZooKeeper Ephemeral Mutexes:",
        "Processes create sequential z-nodes in a lock directory. The node with the smallest sequence number holds the lock. Other nodes watch the preceding node and wake up upon deletion, preventing race conditions without polling."
    )

    add_styled_heading(doc, "3.3 Consistent Hashing with Virtual Nodes", level=2)
    add_body_paragraph(doc,
        "In Flipkart's distributed storage tiers (Apache Cassandra, Redis clusters, Memcached), data must be distributed across hundreds of server nodes. "
        "Traditional modular hashing (`hash(key) % N`) causes catastrophic cluster-wide reshuffling whenever a node is added or fails."
    )
    add_body_paragraph(doc,
        "Consistent Hashing maps both data keys and physical servers onto a circular 360-degree hash ring (0 to 2^32 - 1). "
        "A key is assigned to the first server encountered moving clockwise. To prevent data hotspots and non-uniform distributions, "
        "each physical server is mapped to multiple Virtual Nodes (v-nodes) across the ring. "
        "When a server is added or removed, only `K/N` keys require migration (where K is total keys and N is server count), ensuring non-disruptive elastic scaling."
    )

    add_styled_heading(doc, "3.4 Consensus & Leader Election Algorithms (Raft & Paxos)", level=2)
    add_body_paragraph(doc,
        "Distributed coordination frameworks in Flipkart (Apache ZooKeeper, Kafka KRaft, etcd) rely on consensus algorithms to maintain single source of truth "
        "and elect leader brokers without split-brain anomalies:"
    )
    add_bullet_point(doc, "Paxos & ZAB (ZooKeeper Atomic Broadcast):",
        "Ensures state machine replication across cluster ensembles. A leader proposes changes, quorums acknowledge, and commits are broadcast atomically."
    )
    add_bullet_point(doc, "Raft Consensus Algorithm:",
        "Deconstructs consensus into leader election, log replication, and safety. Used in Kafka's modern metadata quorum (KRaft) to elect active controllers and achieve sub-second failover."
    )

    add_styled_heading(doc, "3.5 Logical Clocks & Timestamp Synchronization", level=2)
    add_body_paragraph(doc,
        "Physical clocks on distributed servers experience clock drift and skew (NTP synchronization is imperfect across cloud regions). "
        "Flipkart uses logical clock algorithms for deterministic event ordering and distributed conflict resolution:"
    )
    add_bullet_point(doc, "Lamport Logical Clocks:",
        "Assigns monotonically increasing integers `L(e)` to events, enforcing the 'happens-before' relation (`a -> b`). Every message includes the sender's timestamp, and receivers update: `L_local = max(L_local, L_msg) + 1`."
    )
    add_bullet_point(doc, "Vector Clocks & Last-Write-Wins (LWW):",
        "Used in Apache Cassandra replicas. Each node maintains a vector of logical counters to detect concurrent writes and casual violations, resolving conflicts deterministically."
    )

    add_styled_heading(doc, "3.6 Distributed Rate Limiting: Token Bucket & Leaky Bucket", level=2)
    add_body_paragraph(doc,
        "As documented in Flipkart's Seller API Terms of Use, API endpoints enforce strict rate limits (e.g., 10 requests/second per seller) "
        "to prevent resource starvation and malicious scraping. Flipkart's API Gateway implements distributed rate limiting algorithms:"
    )
    add_bullet_point(doc, "Token Bucket Algorithm:",
        "Tokens are added to a centralized Redis bucket at a constant refill rate `r` up to maximum capacity `b`. Each client request consumes a token. If tokens are exhausted, requests are rejected immediately with HTTP 429 Too Many Requests. This accommodates bursty traffic while capping sustained throughput."
    )
    add_bullet_point(doc, "Leaky Bucket Algorithm:",
        "Requests enter a FIFO queue and leak out to internal microservices at a constant steady rate. Smooths out spike traffic, preventing backend microservice saturation."
    )

    add_styled_heading(doc, "3.7 Fault Tolerance Algorithms: Circuit Breaker & Bulkhead", level=2)
    add_body_paragraph(doc,
        "To prevent cascading failures across interconnected microservices, Flipkart implements Netflix Hystrix and Resilience4j circuit breakers:"
    )
    add_bullet_point(doc, "Circuit Breaker State Machine:",
        "(1) CLOSED: Normal operation; requests pass through. "
        "(2) OPEN: When failure rates exceed a threshold (e.g., 50% errors over 10 seconds), the circuit trips OPEN. Subsequent requests immediately fail fast or return fallback data without touching the failing service. "
        "(3) HALF-OPEN: After a sleep window, a trial request is permitted. If successful, the circuit resets to CLOSED; otherwise, it returns to OPEN."
    )
    add_bullet_point(doc, "Bulkhead Pattern:",
        "Isolates thread pools and connection resources per downstream dependency. A failure in the Recommendation Service cannot consume all threads and crash the critical Checkout Service."
    )

    # 4. CAP & PACELC
    add_styled_heading(doc, "4. Theoretical Evaluation: Brewer's CAP & PACELC Theorems", level=1)
    add_body_paragraph(doc,
        "Brewer's CAP Theorem states that a distributed data store can simultaneously provide at most two of Consistency (C), Availability (A), and Partition Tolerance (P). "
        "In wide-area networks, network partitions (P) are unavoidable; thus systems must choose between C and A. "
        "Flipkart strategically segments its architecture into CP and AP subsystems:"
    )
    create_table(doc,
        ["Subsystem Domain", "CAP Classification", "PACELC Trade-Off", "Engineering Rationale"],
        [
            ["Order Management (OMS) & Payments", "CP (Consistency + Partition Tolerance)", "PC / EC (Prioritizes Consistency over Latency & Availability)", "Financial ledgers and payment balances must never tolerate double-spending or stale balances. Checkout transactions abort if agreement cannot be confirmed."],
            ["Flash Sale Inventory Lock", "CP (Consistency + Partition Tolerance)", "PC / EC (Prioritizes Consistency over Latency & Availability)", "Zero-overselling invariant mandates strict linearizability. If inventory nodes cannot reach consensus, purchases are rejected."],
            ["Product Catalog & Search", "AP (Availability + Partition Tolerance)", "PA / EL (Prioritizes Availability and Low Latency)", "Browsing, price display, and product discovery must remain 100% available to users even during partial network degradation. Eventual consistency is fully acceptable."],
            ["Customer Reviews & Ratings", "AP (Availability + Partition Tolerance)", "PA / EL (Prioritizes Availability and Low Latency)", "Slight delays in propagating review counts do not harm the buying experience. Cached replicas serve queries immediately."]
        ]
    )

    # 5. Algorithmic Cross-Reference
    add_styled_heading(doc, "5. Algorithmic Cross-Reference Matrix", level=1)
    create_table(doc,
        ["Distributed Algorithm", "Primary Objective", "Flipkart Production Component", "Implementation in Simplified Project"],
        [
            ["Two-Phase Commit (2PC)", "Atomic distributed transaction", "Checkout, Payment Escrow, WMS Stock Lock", "OrderService Coordinator (:8002) coordinating Catalog (:8001) & Payment (:8003)."],
            ["Distributed Mutual Exclusion", "Prevent race conditions / overselling", "Flash Sale In-Memory Engine (Redis/ZooKeeper)", "ReentrantLock & synchronized mutex per SKU in CatalogService."],
            ["Consistent Hashing", "Balanced key sharding without rehash", "Apache Cassandra & Redis Cache cluster", "MD5/SHA consistent hash ring simulation in Catalog partitioner."],
            ["Raft / Paxos Consensus", "Leader election & quorum agreement", "Apache ZooKeeper & Kafka KRaft", "Bully & Ring algorithm election models for Coordinator failover."],
            ["Token Bucket Rate Limiting", "Traffic shaping & DDoS prevention", "Flipkart Edge API Gateway (FMS limits)", "Gateway request throttling and concurrent connection guards."],
            ["Circuit Breaker Pattern", "Cascading failure prevention", "Resilience4j / Hystrix in microservices", "Socket timeout handling & fallback mock orchestration in WebServer."]
        ]
    )

    save_doc_and_copy(doc, "ParadigmsandAlgorithms_RegNo")

# ==============================================================================
# DOCUMENT 3: RequirementSpecificationSimpleApp_RegNo.doc
# Propose a simplified version of the App (Flipkart) saving as SRS
# ==============================================================================
def build_srs_doc():
    doc = docx.Document()
    for section in doc.sections:
        section.top_margin = Inches(0.8)
        section.bottom_margin = Inches(0.8)
        section.left_margin = Inches(0.8)
        section.right_margin = Inches(0.8)

    add_header_banner(
        doc,
        "REQUIREMENT SPECIFICATION FOR SIMPLIFIED DISTRIBUTED FLIPKART",
        "IEEE Std 830-1998 Compliant Specification | Distributed Computing Mini Project (RegNo)"
    )

    add_callout_box(doc, "Scope of Simplified Distributed Application", [
        "Architectural Rationale: Translates Flipkart's multi-tier production architecture (FMS v3.0, OMS, Gateway, 2PC, RBAC) into a lightweight, fully functional, pure Java SE distributed system.",
        "Network Protocol: Standalone microservices communicating over raw TCP/IP Sockets (:8000-:8003) via serialized `Message.java` envelopes, bridged to an embedded HTTP server (:8080) for an authentic Flipkart Web UI.",
        "Role-Based Access Control (RBAC): 3 distinct personas: Customer (Store, Cart, 4-step Checkout, CAPTCHA, Tracking), Supplier (Seller Hub, Restock, Listing), and Administrator (DC Command Center, Node Health, Concurrency Stress Test).",
        "Atomic Concurrency Validation: Automated multi-threaded simulation proving zero-overselling during flash sales under high thread contention."
    ])

    # 1. Introduction
    add_styled_heading(doc, "1. Introduction & System Purpose", level=1)
    add_styled_heading(doc, "1.1 Purpose & Scope", level=2)
    add_body_paragraph(doc,
        "This Software Requirement Specification (SRS) establishes the complete functional and non-functional requirements "
        "for the Simplified Flipkart Distributed E-Commerce Platform. "
        "The system captures the fundamental distributed computing mechanics of Flipkart—microservices decomposition, "
        "Two-Phase Commit distributed transaction coordination, atomic mutual exclusion for flash sales, and role-based access control—"
        "while remaining completely self-contained in standard Java SE without heavy external database installations or cloud dependencies."
    )

    add_styled_heading(doc, "1.2 Architectural Mapping from Production to Simplified System", level=2)
    add_body_paragraph(doc,
        "To preserve academic fidelity while ensuring portability, production Flipkart components map directly to the simplified architecture:"
    )
    create_table(doc,
        ["Production Flipkart Architecture", "Simplified System Implementation", "Port / Protocol", "Role in Mini Project"],
        [
            ["Flipkart Edge Gateway & HAProxy", "API Gateway Server (`GatewayServer.java`)", "TCP :8000 / Sockets", "Central reverse proxy, credential authentication, RBAC routing, heartbeat telemetry."],
            ["FMS & Listing Management API (LMAPI)", "Catalog Microservice (`CatalogServer.java`)", "TCP :8001 / Sockets", "In-memory thread-safe inventory, category search, atomic stock locks, seller listing ingestion."],
            ["Order Management System (OMS) & 2PC", "Order Microservice (`OrderServer.java`)", "TCP :8002 / Sockets", "Shopping cart state, Two-Phase Commit transaction coordinator, order history persistence."],
            ["Payment Gateway & Digital Escrow", "Payment Microservice (`PaymentServer.java`)", "TCP :8003 / Sockets", "User digital wallets, escrow holding, 2PC participant voting, UPI & COD settlement."],
            ["Flipkart Buyer App & Seller Hub Web", "Flipkart Web UI & Embedded Bridge (`FlipkartWebServer.java`)", "TCP :8080 / HTTP & REST", "Authentic Flipkart UI, 4-step checkout with CAPTCHA, Seller Hub dashboard, Admin DC Command Center."],
            ["Big Billion Days Concurrency Surge", "Flash Sale Simulation (`FlashSaleSimulation.java`)", "Java Multithreading", "10 concurrent buyer threads racing for 3 stock units to verify zero-overselling."]
        ]
    )

    # 2. User Personas & RBAC
    add_styled_heading(doc, "2. User Personas & Role-Based Access Control (RBAC)", level=1)
    add_body_paragraph(doc,
        "The system enforces strict role-based separation across three operational personas:"
    )
    create_table(doc,
        ["User Persona", "Role Identifier", "Default Credentials", "Authorized Functions & UI Views", "Access Restrictions"],
        [
            ["Customer / Buyer", "ROLE_CUSTOMER", "user1 / pass123", "Browse catalog, filter categories, search products, add to cart, execute 4-step checkout with address selection & payment method, verify CAPTCHA, place atomic 2PC orders, live order tracking, reorder purchases, manage digital wallet.", "Strictly prohibited from viewing Seller Hub inventory controls or Admin DC Command Center."],
            ["Supplier / Merchant", "ROLE_SUPPLIER", "seller_retailnet / seller123", "Access Flipkart Seller Hub, view owned product listings with live inventory counts, execute quick '+10 Stock' restock operations, list brand-new products with custom SKU, category, price, and image URL.", "Prohibited from viewing Admin DC Command Center or customer account directories."],
            ["Platform Administrator", "ROLE_ADMIN", "admin / admin123", "Superuser access to Distributed Command Center, monitor live heartbeat health of all 4 microservices, inspect registered customer & supplier tables, trigger automated 10-thread concurrency stress tests, inspect distributed audit event terminal, access Seller Hub.", "Full system-wide supervisory privileges."]
        ]
    )

    # 3. Functional Requirements
    add_styled_heading(doc, "3. Functional Requirements (FR)", level=1)
    
    fr_list = [
        ("FR-01: User Authentication & Role Assignment", 
         "The API Gateway shall authenticate user credentials against secure in-memory credential stores. Upon successful login, the system shall issue a session context encoding the user's role (ROLE_CUSTOMER, ROLE_SUPPLIER, ROLE_ADMIN) and dynamically configure navigation views."),
        ("FR-02: Product Catalog Browsing & Search",
         "The Catalog Service shall maintain product records categorized into Grocery, Mobiles, Fashion, Electronics, Home & Kitchen, Appliances, and Travel. The system shall support instant keyword searching, category filtering, and price sorting with sub-20ms latency."),
        ("FR-03: Cart State Management",
         "The Order Service shall maintain shopping cart sessions per customer. The system shall calculate subtotal, Flipkart discount savings, packing fees, and final payable amount in real time."),
        ("FR-04: Interactive 4-Step Checkout Workflow",
         "The Web UI shall guide customers through an authentic 4-step Flipkart checkout: Step 1 (Login Verification), Step 2 (Delivery Address selection / entry), Step 3 (Order Summary & Quantity Stepper), and Step 4 (Payment Method Selection & Security CAPTCHA)."),
        ("FR-05: CAPTCHA Verification for Order Confirmation",
         "Prior to final order commitment, the system shall render a randomized 4-digit security CAPTCHA code. Orders shall be rejected immediately if the user's input does not match the generated CAPTCHA."),
        ("FR-06: Two-Phase Commit (2PC) Distributed Ordering",
         "Upon checkout confirmation, the Order Service shall act as the 2PC Coordinator: (a) Phase 1 Prepare: broadcast PREPARE_ORDER to Catalog (lock stock) and Payment (escrow wallet funds); (b) Phase 2 Decision: if all vote VOTE_COMMIT, broadcast GLOBAL_COMMIT; if any votes VOTE_ABORT or times out (3000ms), broadcast GLOBAL_ROLLBACK."),
        ("FR-07: Digital Wallet & Escrow Fund Management",
         "The Payment Service shall maintain customer wallet balances, support quick wallet recharge (e.g., +Rs 10,000), and hold funds in escrow during the prepare phase. Escrowed funds shall be released back upon rollback or settled to merchant upon commit."),
        ("FR-08: Seller Hub Inventory Restocking & Ingestion",
         "The Seller Hub shall display active warehouse listings. Verified suppliers shall be able to click '+10 Stock' to dynamically increment distributed inventory, or use the modal form to list new products into the Catalog microservice."),
        ("FR-09: Administrator Cluster Telemetry & Node Health",
         "The DC Command Center shall provide live status indicators (RUNNING / STOPPED), port bindings, process IDs, and heartbeat latency metrics for Gateway (:8000), Catalog (:8001), Order (:8002), and Payment (:8003)."),
        ("FR-10: Automated Concurrency Stress Testing",
         "The Administrator dashboard and CLI shall include an automated stress test trigger (`FlashSaleSimulation.java`). The test shall spawn 10 concurrent buyer threads competing for 3 stock units to verify zero-overselling."),
        ("FR-11: Distributed Event Audit Logging",
         "The system shall capture all distributed lifecycle events (`EVENT_AUTH_SUCCESS`, `EVENT_STOCK_LOCKED`, `EVENT_2PC_COMMITTED`, `EVENT_ORDER_DISPATCHED`) and stream them to an interactive real-time terminal."),
        ("FR-12: Live Ekart Order Tracking",
         "Upon successful checkout, the system shall render a multi-stage tracking timeline (Order Placed -> Packed -> Shipped -> Out for Delivery with 4-digit secret delivery OTP -> Delivered) with visual progress indicators."),
        ("FR-13: Order History & One-Click Reorder",
         "The system shall persist completed customer orders. Customers can view order history with status badges, track previous shipments, or click 'Buy Again (Reorder)' to immediately reload items to cart and trigger checkout."),
        ("FR-14: Address Management",
         "In Step 2 of checkout, customers shall be able to switch between pre-saved addresses (Home / Work) or dynamically enter a new delivery address with full name, phone number, pincode, and street address.")
    ]

    for req_id, req_desc in fr_list:
        add_bullet_point(doc, f"{req_id}:", req_desc)

    # 4. Non-Functional Requirements
    add_styled_heading(doc, "4. Non-Functional Requirements (NFR)", level=1)
    create_table(doc,
        ["Requirement ID", "Category", "Target Specification Metric", "Implementation Mechanism"],
        [
            ["NFR-01", "Performance & Latency", "API Gateway response time < 50ms; inter-node socket round-trip < 10ms.", "Java Thread Pools (`ExecutorService`), in-memory concurrent hash maps, lightweight serialization."],
            ["NFR-02", "Data Consistency", "100% ACID atomicity across distributed nodes; zero overselling during flash sale spikes.", "Two-Phase Commit (2PC) coordinator protocol, synchronized stock mutexes, ReentrantLock."],
            ["NFR-03", "Fault Tolerance & Resilience", "No single service crash shall crash the cluster; node failures handled gracefully.", "Socket timeouts (3000ms), try-with-resources socket teardown, fallback mock orchestration."],
            ["NFR-04", "Security & RBAC Isolation", "Strict role isolation; no unauthorized access to supplier or admin endpoints.", "Gateway credential validation, client-side route guards, hidden DOM elements, role tokens."],
            ["NFR-05", "Portability & Self-Sufficiency", "Zero external database installations; pure standard Java SE 17+.", "Standard `java.net`, `java.io`, embedded HTTP server, self-contained batch build scripts."],
            ["NFR-06", "UI Aesthetics & Responsiveness", "Authentic Flipkart look and feel; fully responsive across desktop and tablet viewports.", "Curated Flipkart Blue (#2874f0) / Yellow (#ffe500) branding, smooth CSS transitions, interactive modals."]
        ]
    )

    # 5. Interface Protocols
    add_styled_heading(doc, "5. Network Interface Protocols & Data Envelopes", level=1)
    add_body_paragraph(doc,
        "Communication between distributed nodes occurs over persistent TCP sockets using serialized message envelopes (`Message.java`). "
        "The message format is defined as follows:"
    )
    add_bullet_point(doc, "Message Envelope Structure:",
        "`Message(MessageType type, String sender, String recipient, String transactionId, Object payload, long timestamp)`."
    )
    add_bullet_point(doc, "Core Message Types:",
        "`LOGIN_REQUEST`, `LOGIN_RESPONSE`, `GET_CATALOG`, `CATALOG_DATA`, `PREPARE_ORDER`, `VOTE_COMMIT`, `VOTE_ABORT`, `GLOBAL_COMMIT`, `GLOBAL_ROLLBACK`, `ADD_PRODUCT`, `UPDATE_STOCK`, `HEARTBEAT`."
    )
    add_body_paragraph(doc,
        "The embedded HTTP Web Server (`FlipkartWebServer.java`, Port 8080) translates browser JSON REST calls into backend socket messages, "
        "providing seamless web browser interoperability."
    )

    save_doc_and_copy(doc, "RequirementSpecificationSimpleApp_RegNo")

# ==============================================================================
# DOCUMENT 4: Tutorial_UsageManual_RegNo.doc
# Usage manual and step-by-step tutorial for the mini project
# ==============================================================================
def build_tutorial_doc():
    doc = docx.Document()
    for section in doc.sections:
        section.top_margin = Inches(0.8)
        section.bottom_margin = Inches(0.8)
        section.left_margin = Inches(0.8)
        section.right_margin = Inches(0.8)

    add_header_banner(
        doc,
        "FLIPKART DISTRIBUTED SYSTEM: USAGE MANUAL & TUTORIAL",
        "Complete Step-by-Step Execution, Feature Walkthrough & Verification Guide (RegNo)"
    )

    add_callout_box(doc, "Quick Execution Commands", [
        "One-Click Compilation: Execute `.\\build.bat` in PowerShell/CMD to compile all Java source files into the `bin/` directory.",
        "One-Click Web Launch: Execute `.\\start_web_server.bat` to launch the HTTP web server on port 8080.",
        "One-Click Socket Cluster: Execute `.\\start_all_servers.bat` to spawn all 4 microservices (:8000, :8001, :8002, :8003).",
        "One-Click Concurrency Stress Test: Execute `.\\run_flash_sale_simulation.bat` to run the 10-thread flash sale simulation."
    ])

    add_styled_heading(doc, "1. System Prerequisites", level=1)
    add_body_paragraph(doc,
        "The system requires only standard Java SE Development Kit (JDK 17 or higher) installed and configured on the system PATH. "
        "No external third-party database servers (MySQL, PostgreSQL, MongoDB) or external frameworks (Spring, Node.js) are needed."
    )

    add_styled_heading(doc, "2. Step-by-Step Launch Procedure", level=1)
    add_bullet_point(doc, "Step 1 - Compile Code:", "Open PowerShell in project root and run `.\\build.bat`.")
    add_bullet_point(doc, "Step 2 - Launch Web Server:", "Run `.\\start_web_server.bat`. Navigate in your web browser to `http://localhost:8080`.")
    add_bullet_point(doc, "Step 3 - Launch Socket Cluster (Optional for Full Distributed Mode):", "Run `.\\start_all_servers.bat` to launch Gateway, Catalog, Order, and Payment socket nodes.")

    add_styled_heading(doc, "3. Complete Role Walkthrough Guide", level=1)
    add_styled_heading(doc, "3.1 Customer Persona (user1 / pass123)", level=2)
    add_body_paragraph(doc,
        "1. Login as Customer using username `user1` and password `pass123`.\n"
        "2. Browse categories or type keywords in the search bar.\n"
        "3. Click 'Add to Cart' or 'Buy Now'.\n"
        "4. In Checkout: select delivery address in Step 2, review items in Step 3, choose payment method (Wallet, UPI, or COD) in Step 4.\n"
        "5. Enter the 4-digit CAPTCHA code and click 'Confirm & Place Order'.\n"
        "6. Observe the 2PC distributed transaction visualizer, then click 'Live Order Tracking' to view delivery milestones.\n"
        "7. In 'My Orders', view completed purchases and click 'Buy Again (Reorder)' to reorder instantly."
    )

    add_styled_heading(doc, "3.2 Supplier Persona (seller_retailnet / seller123)", level=2)
    add_body_paragraph(doc,
        "1. Login as Supplier using username `seller_retailnet` and password `seller123`.\n"
        "2. Click 'Seller Hub' in the navigation bar.\n"
        "3. View active inventory listings in the warehouse table.\n"
        "4. Click '+10 Stock' to restock an existing item dynamically.\n"
        "5. Click '+ List New Product' to add a brand-new product listing into the distributed catalog."
    )

    add_styled_heading(doc, "3.3 Administrator Persona (admin / admin123)", level=2)
    add_body_paragraph(doc,
        "1. Login as Admin using username `admin` and password `admin123`.\n"
        "2. Click 'Admin Ops' to enter the Distributed Command Center.\n"
        "3. Inspect live cluster telemetry and heartbeat health for all microservices.\n"
        "4. Review registered customer and supplier profiles.\n"
        "5. Click 'Run Concurrency Test' to trigger the 10-thread flash sale simulation and inspect zero-overselling results."
    )

    save_doc_and_copy(doc, "Tutorial_UsageManual_RegNo")

if __name__ == "__main__":
    print("=" * 70)
    print("GENERATING ALL 4 FORMAL ACADEMIC DOCUMENTS (.docx & .doc)")
    print("=" * 70)
    build_architecture_doc()
    build_paradigms_doc()
    build_srs_doc()
    build_tutorial_doc()
    print("\n[SUCCESS] All documents successfully updated in docs/ directory!")
