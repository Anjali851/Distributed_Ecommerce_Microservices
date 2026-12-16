import os
import shutil
import pptx
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.enum.shapes import MSO_SHAPE

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
DOCS_DIR = os.path.join(BASE_DIR, "docs")
PRES_DIR = os.path.join(BASE_DIR, "presentation")
os.makedirs(DOCS_DIR, exist_ok=True)
os.makedirs(PRES_DIR, exist_ok=True)

# Brand Colors (Flipkart Palettes)
COLOR_FK_BLUE = RGBColor(40, 116, 240)    # #2874f0
COLOR_FK_DARK = RGBColor(23, 35, 55)      # #172337
COLOR_FK_YELLOW = RGBColor(255, 229, 0)   # #ffe500
COLOR_FK_ORANGE = RGBColor(251, 100, 27)  # #fb641b
COLOR_FK_GREEN = RGBColor(56, 142, 60)    # #388e3c
COLOR_BG_LIGHT = RGBColor(241, 243, 246)  # #f1f3f6
COLOR_WHITE = RGBColor(255, 255, 255)
COLOR_DARK_TEXT = RGBColor(33, 33, 33)
COLOR_MUTED = RGBColor(100, 116, 139)

def add_header(slide, title_text, category="FLIPKART DISTRIBUTED COMPUTING"):
    header_box = slide.shapes.add_shape(MSO_SHAPE.RECTANGLE, Inches(0), Inches(0), Inches(13.333), Inches(1.15))
    header_box.fill.solid()
    header_box.fill.fore_color.rgb = COLOR_FK_DARK
    header_box.line.color.rgb = COLOR_FK_BLUE
    header_box.line.width = Pt(3)

    tf = header_box.text_frame
    tf.word_wrap = True
    tf.margin_left = Inches(0.6)
    tf.margin_top = Inches(0.12)

    p_cat = tf.paragraphs[0]
    p_cat.text = category.upper()
    p_cat.font.size = Pt(11)
    p_cat.font.bold = True
    p_cat.font.color.rgb = COLOR_FK_YELLOW

    p_title = tf.add_paragraph()
    p_title.text = title_text
    p_title.font.size = Pt(22)
    p_title.font.bold = True
    p_title.font.color.rgb = COLOR_WHITE

def add_footer(slide, current_slide, total_slides=14):
    footer_box = slide.shapes.add_shape(MSO_SHAPE.RECTANGLE, Inches(0), Inches(7.1), Inches(13.333), Inches(0.4))
    footer_box.fill.solid()
    footer_box.fill.fore_color.rgb = COLOR_FK_DARK
    footer_box.line.fill.background()

    tf = footer_box.text_frame
    tf.margin_left = Inches(0.6)
    tf.margin_right = Inches(0.6)
    tf.margin_top = Inches(0.08)

    p = tf.paragraphs[0]
    p.text = f"Flipkart Distributed System | Production Architecture, Paradigms & Simplified Implementation | Slide {current_slide} of {total_slides}"
    p.font.size = Pt(9.5)
    p.font.color.rgb = RGBColor(203, 213, 225)

def add_card(slide, left, top, width, height, title, items, bg_color=COLOR_WHITE, border_color=COLOR_FK_BLUE):
    card = slide.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(left), Inches(top), Inches(width), Inches(height))
    card.fill.solid()
    card.fill.fore_color.rgb = bg_color
    card.line.color.rgb = border_color
    card.line.width = Pt(1.5)

    tf = card.text_frame
    tf.word_wrap = True
    tf.margin_left = Inches(0.25)
    tf.margin_right = Inches(0.25)
    tf.margin_top = Inches(0.2)
    tf.margin_bottom = Inches(0.2)

    p_title = tf.paragraphs[0]
    p_title.text = title
    p_title.font.size = Pt(14)
    p_title.font.bold = True
    p_title.font.color.rgb = border_color
    p_title.space_after = Pt(8)

    for item in items:
        p_item = tf.add_paragraph()
        p_item.text = f"•  {item}"
        p_item.font.size = Pt(11)
        p_item.font.color.rgb = COLOR_DARK_TEXT
        p_item.space_after = Pt(4)

def build_presentation():
    prs = pptx.Presentation()
    prs.slide_width = Inches(13.333)
    prs.slide_height = Inches(7.5)
    blank_layout = prs.slide_layouts[6]

    # Slide 1: Title Slide
    s1 = prs.slides.add_slide(blank_layout)
    bg1 = s1.shapes.add_shape(MSO_SHAPE.RECTANGLE, Inches(0), Inches(0), Inches(13.333), Inches(7.5))
    bg1.fill.solid()
    bg1.fill.fore_color.rgb = COLOR_FK_DARK
    bg1.line.fill.background()

    accent = s1.shapes.add_shape(MSO_SHAPE.RECTANGLE, Inches(0.8), Inches(1.8), Inches(11.733), Inches(0.08))
    accent.fill.solid()
    accent.fill.fore_color.rgb = COLOR_FK_YELLOW
    accent.line.fill.background()

    tf1 = s1.shapes.add_textbox(Inches(0.8), Inches(2.1), Inches(11.733), Inches(4.5)).text_frame
    tf1.word_wrap = True

    p = tf1.paragraphs[0]
    p.text = "FLIPKART DISTRIBUTED E-COMMERCE PLATFORM"
    p.font.size = Pt(36)
    p.font.bold = True
    p.font.color.rgb = COLOR_WHITE
    p.space_after = Pt(6)

    p_sub = tf1.add_paragraph()
    p_sub.text = "Production Developer Architecture, Distributed Paradigms, Algorithms & Simplified Implementation"
    p_sub.font.size = Pt(18)
    p_sub.font.color.rgb = COLOR_FK_YELLOW
    p_sub.space_after = Pt(20)

    p_desc = tf1.add_paragraph()
    p_desc.text = "Course: Distributed Computing (Semester VII Mini Project)\nStudy: Official Flipkart Developer APIs (FMS v3.0, LMAPI, OMAPI) & Tech Engineering Blogs\nImplementation: Pure Java SE Sockets (:8000-:8003), Two-Phase Commit (2PC), Multi-Role Web UI (:8080)"
    p_desc.font.size = Pt(13)
    p_desc.font.color.rgb = RGBColor(203, 213, 225)
    p_desc.space_after = Pt(16)

    p_tags = tf1.add_paragraph()
    p_tags.text = "⚡ Real Developer Architecture Study  |  ⚖️ Paradigms & Distributed Algorithms  |  🛡️ Zero-Overselling Concurrency Validation"
    p_tags.font.size = Pt(12)
    p_tags.font.bold = True
    p_tags.font.color.rgb = COLOR_FK_ORANGE

    # Slide 2: Project Scope & Four Pillars
    s2 = prs.slides.add_slide(blank_layout)
    add_header(s2, "Project Scope & Assignment Framework")
    add_footer(s2, 2)
    add_card(s2, 0.8, 1.5, 5.6, 5.2, "📚 Academic Objectives", [
        "1. Study Production App: Real Flipkart developer APIs (FMS v3.0, LMAPI, OMAPI, RMAPI, Webhooks) and engineering stack.",
        "2. Identify Distributed Paradigms: Microservices, Event-Driven Pub/Sub (Kafka), CQRS, API Gateway, Distributed Caching.",
        "3. Analyze Distributed Algorithms: Two-Phase Commit (2PC), Sagas, Consistent Hashing, Paxos/Raft Consensus, Token Bucket.",
        "4. Propose & Implement Simplified App: Pure Java SE socket microservices + Two-Phase Commit coordinator + Web UI.",
        "5. Concurrency Validation: Multi-threaded Flash Sale simulation proving zero-overselling under high thread contention."
    ], border_color=COLOR_FK_BLUE)
    add_card(s2, 6.9, 1.5, 5.6, 5.2, "📄 Deliverable Portfolio", [
        "Doc 1: ArchitectureofApp_RegNo.doc - Learning summary based on Flipkart developer APIs and tech blogs.",
        "Doc 2: ParadigmsandAlgorithms_RegNo.doc - In-depth breakdown of 6 paradigms and 8 distributed algorithms.",
        "Doc 3: RequirementSpecificationSimpleApp_RegNo.doc - IEEE 830-compliant SRS for our simplified system.",
        "Presentation: Presentation_Flipkart_Distributed.pptx - Comprehensive technical defense deck.",
        "Codebase: Functional Java socket cluster (:8000-:8003) and embedded Web Server (:8080) with 3 RBAC roles."
    ], border_color=COLOR_FK_GREEN)

    # Slide 3: Real Flipkart Production Developer Architecture
    s3 = prs.slides.add_slide(blank_layout)
    add_header(s3, "Official Flipkart Developer Ecosystem (FMS API v3.0)")
    add_footer(s3, 3)
    add_card(s3, 0.8, 1.5, 3.6, 5.2, "🔑 Security & Auth", [
        "OAuth 2.0 Protocol",
        "`/oauth-service/oauth/token`",
        "Bearer tokens (TTL 3600s)",
        "Refresh token rotation",
        "Strict API rate limiting",
        "TLS 1.3 encrypted transport",
        "Developer Program Agreement"
    ], border_color=COLOR_FK_DARK)
    add_card(s3, 4.8, 1.5, 3.6, 5.2, "📦 Listing Management (LMAPI)", [
        "`POST /listings/v3` (New listings)",
        "`POST /listings/v3/update` (Metadata)",
        "`POST /listings/v3/update/inventory`",
        "`POST /listings/v3/update/price`",
        "Hyperlocal API (`/listings/v3/hyperlocal`)",
        "Seller SFTP Bulk Data Feeds",
        "Real-time catalog ingestion"
    ], border_color=COLOR_FK_BLUE)
    add_card(s3, 8.8, 1.5, 3.6, 5.2, "🚚 Order Management (OMAPI)", [
        "Standard vs Self-Ship Fulfilment",
        "`POST /v3/shipments/filter`",
        "`POST /v3/shipments/labels` & Invoices",
        "`POST /v3/shipments/dispatch` & Manifest",
        "Notification Service (Webhooks)",
        "`GET /v2/returns` (Reverse logistics)",
        "RMAPI settlement reconciliation"
    ], border_color=COLOR_FK_ORANGE)

    # Slide 4: Real Flipkart Engineering Infrastructure
    s4 = prs.slides.add_slide(blank_layout)
    add_header(s4, "Flipkart Engineering Tech Stack & Polyglot Storage")
    add_footer(s4, 4)
    add_card(s4, 0.8, 1.5, 5.6, 5.2, "🏗️ Multi-Tier Topology", [
        "Edge Tier: Cloudflare Geo-DNS, Akamai CDN, Nginx & HAProxy reverse proxies with Token Bucket rate limiting.",
        "Microservices Mesh: Hundreds of autonomous services orchestrated on Kubernetes and Apache Mesos clusters.",
        "Search & Discovery: Elasticsearch / Lucene cluster providing sub-50ms full-text keyword and facet search.",
        "Fulfillment Engine: Ekart Logistics routing and automated Warehouse Management System (WMS) sorting hubs."
    ], border_color=COLOR_FK_BLUE)
    add_card(s4, 6.9, 1.5, 5.6, 5.2, "💾 Polyglot Persistence", [
        "Apache Kafka (FDP): Central streaming backbone processing hundreds of billions of events/day for async decoupling.",
        "Apache Cassandra & HBase: Distributed masterless NoSQL storage for order history, reviews, and tracking events.",
        "MySQL with Vitess: Sharded relational database providing ACID transactional ledgers for payments and orders.",
        "Aerospike & Redis: Distributed in-memory data grid for sub-millisecond carts, sessions, and flash sale locks."
    ], border_color=COLOR_FK_DARK)

    # Slide 5: Distributed Paradigms Identified in Flipkart
    s5 = prs.slides.add_slide(blank_layout)
    add_header(s5, "Distributed Computing Paradigms in Flipkart")
    add_footer(s5, 5)
    add_card(s5, 0.8, 1.5, 5.6, 5.2, "⚙️ Architecture Paradigms", [
        "1. Microservices Paradigm: Bounded domain contexts (Catalog, OMS, Payments, FMS) with independent scaling.",
        "2. Event-Driven Pub/Sub Paradigm: Kafka event streaming decouples transactional order placement from downstream shipping, analytics, and notification workers.",
        "3. Command Query Responsibility Segregation (CQRS): Separates write-intensive transactional OMS from read-heavy Elasticsearch catalog indexing."
    ], border_color=COLOR_FK_BLUE)
    add_card(s5, 6.9, 1.5, 5.6, 5.2, "🌐 Communication Paradigms", [
        "4. Reverse-Proxy API Gateway Paradigm: Centralized entry point enforcing TLS, OAuth2 authentication, rate limiting, and circuit breaking.",
        "5. Multi-Tier Distributed Caching Paradigm: Browser -> CDN -> Redis/Aerospike L2 -> Database cache hierarchy.",
        "6. Remote Procedure Call (RPC) & IPC: High-throughput binary messaging (gRPC / Protobuf / Sockets) for microsecond latency."
    ], border_color=COLOR_FK_GREEN)

    # Slide 6: Distributed Algorithms - Scalability & Availability
    s6 = prs.slides.add_slide(blank_layout)
    add_header(s6, "Distributed Algorithms: Scalability & Availability")
    add_footer(s6, 6)
    add_card(s6, 0.8, 1.5, 5.6, 5.2, "📈 Partitioning & Consensus", [
        "Consistent Hashing with Virtual Nodes:",
        "- Maps keys and servers onto 360-degree hash ring.",
        "- Virtual nodes eliminate data hotspots.",
        "- Adding/removing nodes moves only K/N keys, preventing massive cluster rehashing in Cassandra and Redis.",
        "Consensus & Leader Election (Raft / Paxos):",
        "- Implemented in ZooKeeper & Kafka KRaft.",
        "- Guarantees state replication and leader election without split-brain risk during network partitions."
    ], border_color=COLOR_FK_DARK)
    add_card(s6, 6.9, 1.5, 5.6, 5.2, "⏱️ Traffic Shaping & Logical Time", [
        "Token Bucket & Leaky Bucket Rate Limiting:",
        "- Enforced at API Gateway (e.g. FMS 10 req/s limit).",
        "- Centralized Redis token buckets prevent API abuse, DDoS, and backend database exhaustion.",
        "Lamport Logical Clocks & Vector Clocks:",
        "- Monotonically increasing clock timestamps L(e).",
        "- Establishes happens-before ordering (a -> b).",
        "- Resolves replica conflict resolution in Cassandra via Last-Write-Wins (LWW) and vector timestamps."
    ], border_color=COLOR_FK_BLUE)

    # Slide 7: Distributed Algorithms - Concurrency & Fault Tolerance
    s7 = prs.slides.add_slide(blank_layout)
    add_header(s7, "Distributed Algorithms: Concurrency & Fault Tolerance")
    add_footer(s7, 7)
    add_card(s7, 0.8, 1.5, 5.6, 5.2, "🔒 Concurrency & Transactions", [
        "Two-Phase Commit (2PC):",
        "- Atomic commitment across Order, Catalog, and Payment.",
        "- Voting Phase: All nodes prepare and lock resources.",
        "- Decision Phase: Global commit or rollback.",
        "Saga Pattern with Compensating Actions:",
        "- Decouples long-running cross-service checkouts.",
        "- Rollbacks execute inverse actions (refund, unlock).",
        "Distributed Mutual Exclusion (Redlock / ZooKeeper):",
        "- Prevents race conditions during Flash Sales."
    ], border_color=COLOR_FK_ORANGE)
    add_card(s7, 6.9, 1.5, 5.6, 5.2, "🛡️ Fault Tolerance & CAP Theorem", [
        "Circuit Breaker Pattern (Resilience4j / Hystrix):",
        "- Closed -> Open -> Half-Open state transitions.",
        "- Fails fast during downstream outages; prevents cascading failure.",
        "CAP & PACELC Theorem Trade-Offs:",
        "- CP Subsystems: Payments & OMS choose Consistency over Availability during partitions (no overdrafts/overselling).",
        "- AP Subsystems: Catalog Search chooses Availability over Consistency (eventual consistency)."
    ], border_color=COLOR_FK_GREEN)

    # Slide 8: Proposed Simplified Distributed Architecture
    s8 = prs.slides.add_slide(blank_layout)
    add_header(s8, "Proposed Simplified Distributed Architecture")
    add_footer(s8, 8)
    add_card(s8, 0.8, 1.5, 3.6, 5.2, "🌐 Client & Web Tier", [
        "Flipkart Web UI (Port 8080)",
        "Customer Storefront",
        "Supplier Seller Hub",
        "Admin DC Command Center",
        "FlipkartWebServer.java",
        "Embedded Java HTTP Server",
        "REST API JSON Bridge",
        "Interactive Java CLI Client"
    ], border_color=COLOR_FK_BLUE)
    add_card(s8, 4.8, 1.5, 3.6, 5.2, "🚪 Gateway & Catalog", [
        "API Gateway (:8000)",
        "Reverse proxy & routing",
        "RBAC Credential verification",
        "Heartbeat health monitoring",
        "Catalog Microservice (:8001)",
        "Thread-safe Product Catalog",
        "ReentrantLock Stock Mutexes",
        "Supplier listing ingestion"
    ], border_color=COLOR_FK_DARK)
    add_card(s8, 8.8, 1.5, 3.6, 5.2, "💳 Order & Payment Tier", [
        "Order Microservice (:8002)",
        "2PC Transaction Coordinator",
        "Shopping cart state manager",
        "Order history persistence",
        "Payment Microservice (:8003)",
        "Customer digital wallets",
        "Escrow hold & release",
        "2PC Payment Voting Participant"
    ], border_color=COLOR_FK_ORANGE)

    # Slide 9: Two-Phase Commit in Simplified System
    s9 = prs.slides.add_slide(blank_layout)
    add_header(s9, "Two-Phase Commit (2PC) Protocol Execution")
    add_footer(s9, 9)
    add_card(s9, 0.8, 1.5, 5.6, 5.2, "1️⃣ Phase 1: PREPARE (Voting Phase)", [
        "Customer initiates checkout on Web UI or CLI.",
        "Order Service acts as 2PC Coordinator; generates TxID.",
        "Broadcasts PREPARE_ORDER to Catalog (:8001) and Payment (:8003) concurrently.",
        "Catalog locks stock units in memory using SKU mutex.",
        "Payment checks balance and locks funds in escrow.",
        "Both participants return VOTE_COMMIT or VOTE_ABORT."
    ], border_color=COLOR_FK_BLUE)
    add_card(s9, 6.9, 1.5, 5.6, 5.2, "2️⃣ Phase 2: DECISION (Commit/Rollback)", [
        "GLOBAL_COMMIT: If both participants vote COMMIT.",
        "- Coordinator broadcasts GLOBAL_COMMIT.",
        "- Catalog permanently deducts stock; Payment settles escrow.",
        "GLOBAL_ROLLBACK: If any participant aborts or times out (3s).",
        "- Coordinator broadcasts GLOBAL_ROLLBACK.",
        "- Catalog unlocks stock; Payment refunds escrow.",
        "- 100% ACID consistency; zero partial states."
    ], border_color=COLOR_FK_GREEN)

    # Slide 10: Role-Based Access Control (RBAC) & 3 Personas
    s10 = prs.slides.add_slide(blank_layout)
    add_header(s10, "Role-Based Access Control (3 Personas)")
    add_footer(s10, 10)
    add_card(s10, 0.8, 1.5, 3.6, 5.2, "👤 Customer / User", [
        "Credentials: user1 / pass123",
        "Browse categorized catalog",
        "Keyword search & price sort",
        "Add to Cart & Quick Buy Now",
        "4-Step checkout with CAPTCHA",
        "2PC atomic order placement",
        "Live Ekart delivery tracking",
        "One-click reorder ('Buy Again')",
        "⛔ Restricted from Seller Hub & Admin"
    ], border_color=COLOR_FK_BLUE)
    add_card(s10, 4.8, 1.5, 3.6, 5.2, "🏬 Supplier / Seller", [
        "Credentials: seller_retailnet",
        "Access Flipkart Seller Hub",
        "Monitor active warehouse listings",
        "Real-time stock restock (+10 units)",
        "List brand-new products with SKU, title, price, and image URL",
        "Direct Catalog sync via REST",
        "⛔ Restricted from Admin Ops"
    ], border_color=COLOR_FK_GREEN)
    add_card(s10, 8.8, 1.5, 3.6, 5.2, "👑 Platform Admin", [
        "Credentials: admin / admin123",
        "DC Command Center supervision",
        "Supervise registered users & sellers",
        "Live node heartbeat telemetry",
        "Run Flash Sale stress simulation",
        "Real-time distributed audit terminal",
        "Full supervisory access to Seller Hub"
    ], border_color=COLOR_FK_DARK)

    # Slide 11: High-Concurrency Flash Sale Resilience
    s11 = prs.slides.add_slide(blank_layout)
    add_header(s11, "Flash Sale Concurrency & Zero-Overselling")
    add_footer(s11, 11)
    add_card(s11, 0.8, 1.5, 5.6, 5.2, "⚡ Concurrency Challenge", [
        "Big Billion Days Flash Sale surges.",
        "10+ concurrent buyer threads competing for 3 limited stock units.",
        "Risk: Race conditions, dirty reads, negative inventory, double-selling.",
        "Mandate: Absolute mutual exclusion and atomic state transitions."
    ], border_color=COLOR_FK_ORANGE)
    add_card(s11, 6.9, 1.5, 5.6, 5.2, "🛡️ Synchronization & Results", [
        "Implementation: Java ReentrantLock & synchronized mutexes per product SKU.",
        "Stress Test Setup: `FlashSaleSimulation.java` / Admin dashboard trigger.",
        "Experimental Outcome: Exactly 3 purchases succeed (COMMITTED).",
        "Experimental Outcome: Exactly 7 purchases rejected cleanly (OUT OF STOCK).",
        "Final Inventory: Exactly 0 remaining units.",
        "Zero-Overselling mathematically verified!"
    ], border_color=COLOR_FK_GREEN)

    # Slide 12: Architectural Mapping: Production vs Simplified
    s12 = prs.slides.add_slide(blank_layout)
    add_header(s12, "Architecture Mapping: Production vs Simplified")
    add_footer(s12, 12)
    add_card(s12, 0.8, 1.5, 5.6, 5.2, "🏭 Production Flipkart", [
        "Cloudflare, Akamai CDN, HAProxy, Envoy Gateway.",
        "FMS API v3.0, LMAPI, OMAPI, RMAPI, Webhooks.",
        "Apache Kafka event streaming with hundreds of billions msgs/day.",
        "Polyglot databases: Vitess/MySQL, Cassandra, HBase, Aerospike.",
        "Distributed Redlock (Redis) & ZooKeeper mutex locks.",
        "Orchestrated Sagas across payment gateways and Ekart supply chain."
    ], border_color=COLOR_FK_DARK)
    add_card(s12, 6.9, 1.5, 5.6, 5.2, "🎓 Simplified Mini Project", [
        "API Gateway (`GatewayServer.java`, Port 8000).",
        "Catalog Microservice (`CatalogServer.java`, Port 8001) + Seller Hub.",
        "Order Microservice (`OrderServer.java`, Port 8002) + 2PC Coordinator.",
        "Payment Microservice (`PaymentServer.java`, Port 8003) + Wallets.",
        "ReentrantLock & Java synchronized mutual exclusion per SKU.",
        "Authentic Flipkart Web UI (:8080) with 3 Personas & 4-step checkout."
    ], border_color=COLOR_FK_BLUE)

    # Slide 13: Technical Implementation Highlights
    s13 = prs.slides.add_slide(blank_layout)
    add_header(s13, "Implementation Highlights & System Verification")
    add_footer(s13, 13)
    add_card(s13, 0.8, 1.5, 5.6, 5.2, "💻 Pure Java SE Engineering", [
        "Standard Java Sockets (`java.net.Socket`, `ServerSocket`).",
        "Concurrent multi-threading via `ExecutorService` thread pools.",
        "Serialized `Message.java` envelope with typed domain payloads.",
        "Embedded `FlipkartWebServer.java` HTTP server with REST JSON bridge.",
        "Zero external database installations; completely self-contained."
    ], border_color=COLOR_FK_BLUE)
    add_card(s13, 6.9, 1.5, 5.6, 5.2, "🎯 Verification & Polish", [
        "Authentic Flipkart brand aesthetic (#2874f0 blue, #ffe500 yellow).",
        "4-Step checkout workflow with address selection & CAPTCHA validation.",
        "Live Ekart logistics delivery tracking with secret OTP.",
        "One-click reordering ('Buy Again') in customer order history.",
        "Automated one-click build and launch scripts (`.bat` files)."
    ], border_color=COLOR_FK_GREEN)

    # Slide 14: Conclusion & Q&A
    s14 = prs.slides.add_slide(blank_layout)
    bg14 = s14.shapes.add_shape(MSO_SHAPE.RECTANGLE, Inches(0), Inches(0), Inches(13.333), Inches(7.5))
    bg14.fill.solid()
    bg14.fill.fore_color.rgb = COLOR_FK_DARK
    bg14.line.fill.background()

    tf14 = s14.shapes.add_textbox(Inches(1.5), Inches(2.0), Inches(10.333), Inches(4.0)).text_frame
    tf14.word_wrap = True

    p = tf14.paragraphs[0]
    p.text = "THANK YOU!"
    p.font.size = Pt(46)
    p.font.bold = True
    p.font.color.rgb = COLOR_FK_YELLOW
    p.alignment = PP_ALIGN.CENTER
    p.space_after = Pt(12)

    p2 = tf14.add_paragraph()
    p2.text = "Flipkart Distributed E-Commerce Mini Project"
    p2.font.size = Pt(22)
    p2.font.color.rgb = COLOR_WHITE
    p2.alignment = PP_ALIGN.CENTER
    p2.space_after = Pt(16)

    p3 = tf14.add_paragraph()
    p3.text = "Distributed Systems Demonstration: Web UI (http://localhost:8080) & TCP Socket Cluster (:8000-:8003)\nTwo-Phase Commit • Role-Based Access Control • Zero-Overselling Flash Sales"
    p3.font.size = Pt(14)
    p3.font.color.rgb = RGBColor(203, 213, 225)
    p3.alignment = PP_ALIGN.CENTER
    p3.space_after = Pt(20)

    p4 = tf14.add_paragraph()
    p4.text = "Questions & Interactive Q&A"
    p4.font.size = Pt(16)
    p4.font.bold = True
    p4.font.color.rgb = COLOR_FK_ORANGE
    p4.alignment = PP_ALIGN.CENTER

    ppt_path_pres = os.path.join(PRES_DIR, "Presentation_Flipkart_Distributed.pptx")
    ppt_path_docs = os.path.join(DOCS_DIR, "Presentation_Flipkart_Distributed.pptx")
    prs.save(ppt_path_pres)
    shutil.copy2(ppt_path_pres, ppt_path_docs)
    print(f"[OK] Generated: {ppt_path_pres} & {ppt_path_docs}")

if __name__ == "__main__":
    print("=" * 70)
    print("GENERATING PRESENTATION PPTX (14 SLIDES)")
    print("=" * 70)
    build_presentation()
    print("\n[SUCCESS] Presentation decks updated successfully!")
