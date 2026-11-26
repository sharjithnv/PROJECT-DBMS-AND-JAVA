# Canteen Pre-Order System (OOPs + DBMS College Project)

A robust, enterprise-structured Java desktop application built for an **Object-Oriented Programming (OOP) + Database Management Systems (DBMS)** college project.

Built strictly with **Java 17**, **Java Swing + Java2D**, **Maven**, and **MySQL 8** accessed **ONLY via plain JDBC (`PreparedStatement`, Connection transactions)** with **Google ZXing** for QR code generation and image decoding.

---

## 1. System Architecture & OOP Design

The system strictly follows the layered architecture:
```
com.canteen
├── model/        # Encapsulated domain entities (POJOs)
├── dao/          # Plain JDBC DAOs (PreparedStatement, Transactions)
├── database/     # DBConnection, DatabaseInitializer
├── service/      # Business logic & polymorphic payment strategies
├── util/         # Password hashing (PBKDF2) & ZXing QR utility
├── ui/           # Modern Dark Restaurant UI (Java Swing + Java2D)
│   ├── theme/    # UITheme (Deep charcoal #121214-#1E1E24, warm yellow #FFC93C, soft white #F5F5F7)
│   ├── student/  # Student Dashboard (Responsive grid, Hero strip, Category chips, 2-way Cart sync)
│   └── admin/    # Admin Dashboard (KPI stat cards, Scan & Handover, Food CRUD with image chooser & preview)
├── util/         # ImageLoader (async caching & placeholders), QRUtil (ZXing), PasswordUtil
└── exception/    # Domain-specific custom checked exceptions
```

### OOP Principles Demonstrated in Code

| OOP Principle | Implementation in Code |
| :--- | :--- |
| **Encapsulation** | All model classes (`Student`, `Admin`, `FoodItem`, `Order`, `OrderItem`, `Payment`, `CollectionToken`) have `private` fields with validated `public` getters/setters, defensive copies, and proper encapsulation of business state. |
| **Abstraction** | - Abstract base class `User` defining common attributes (`id`, `fullName`, `createdAt`) and abstract methods (`getRole()`, `getIdentifier()`, `getDisplayTitle()`).<br>- Interface `PaymentMethod` defining `generatePaymentQrString(Order, Payment)`, `verifyGateway(Order, Payment)`, `getModeCode()`, and `getMethodName()`. |
| **Inheritance** | - `Student extends User` and `Admin extends User`.<br>- All UI containers extend `JFrame`, `JDialog`, or `JPanel`.<br>- Custom components extend Swing primitives (e.g. `RoundedButton extends JButton`, `CardPanel extends JPanel`, `BadgeLabel extends JLabel`). |
| **Polymorphism** | - **Runtime Method Overriding**: `Student.getRole()` returns `"STUDENT"`, while `Admin.getRole()` returns staff roles (`"CANTEEN_STAFF"`, `"CANTEEN_MANAGER"`).<br>- **Two-QR Payment Strategy Pattern**: Polymorphic implementations in `UpiPayment` and `CardPayment` format the payment payload for QR #1 (`DEMO-PAY|...` vs `DEMO-CARD|...`) and verify gateway transactions dynamically without coupling to the UI. |
| **Custom Exceptions** | - `InvalidTokenException`: Thrown when a token is not found, malformed, unpaid, or if Payment QR #1 is scanned at the handover counter.<br>- `AlreadyCollectedException`: Thrown on repeated scan of an already collected QR code, preserving collection timestamp and staff name.<br>- `PaymentFailedException`: Thrown when payment verification fails, or when a payment timer expires. |

---

## 2. Relational Database Design (MySQL 8)

The schema (`schema.sql`) implements relational constraints (`PRIMARY KEY`, `FOREIGN KEY`, `UNIQUE`, `NOT NULL`, `CHECK`, and `INDEX`):

```mermaid
erDiagram
    STUDENTS ||--o{ ORDERS : places
    ORDERS ||--|{ ORDER_ITEMS : contains
    ORDERS ||--|| PAYMENTS : has
    ORDERS ||--|| COLLECTION_TOKENS : generates
    FOOD_ITEMS ||--o{ ORDER_ITEMS : referenced_in
    ADMINS ||--o{ COLLECTION_TOKENS : collects

    STUDENTS {
        int student_id PK
        string roll_no UK
        string full_name
        string email UK
        string phone
        string password_hash
        timestamp created_at
    }

    ADMINS {
        int admin_id PK
        string username UK
        string password_hash
        string full_name
        string role
        timestamp created_at
    }

    FOOD_ITEMS {
        int item_id PK
        string name
        string description
        decimal price
        string category
        boolean is_available
        string icon_type
    }

    ORDERS {
        int order_id PK
        int student_id FK
        decimal total_amount
        string status
        string token_number UK
        string special_notes
        timestamp created_at
    }

    ORDER_ITEMS {
        int order_item_id PK
        int order_id FK
        int item_id FK
        string item_name
        decimal unit_price
        int quantity
        decimal subtotal
    }

    PAYMENTS {
        int payment_id PK
        int order_id FK
        decimal amount
        string payment_mode
        string payment_status
        string transaction_ref UK
        timestamp payment_date
    }

    COLLECTION_TOKENS {
        int token_id PK
        int order_id FK
        string token_number UK
        text qr_code_data
        boolean is_collected
        timestamp collected_at
        int collected_by_admin FK
    }
```

### Stored Database Logic:
1. **Trigger `trg_log_order_status_update`**: Automatically records any change in `orders.status` into `order_status_history` table for auditing.
2. **Procedure `sp_mark_token_collected`**: Demonstrates stored procedure execution with `IN` and `OUT` parameters for atomic handover.
3. **Database Views**:
   - `v_daily_sales`: Daily summary of order count, total revenue, pending, and collected counts.
   - `v_pending_orders`: Active queue of uncollected orders with student roll number and token.

---

## 3. Two-Stage Secure Two-QR Checkout & Gateway Architecture

The system implements a secure **Mobile-Ready Two-Stage Architecture** utilizing two distinct QR codes generated with Google ZXing and server-side HMAC-SHA256 signature verification:

```
[Student Cart] ---> Clicks "Proceed to Checkout"
                         │
                         ▼
        ┌────────────────────────────────────────────────────────┐
        │ STAGE 1: Pending Order Creation                        │
        │ • orders: status = 'PENDING_PAYMENT'                   │
        │ • token_number = NULL (no collection token yet)        │
        │ • payments: payment_status = 'PENDING'                 │
        │ • Random 1-time payment_ref + 5-minute expiry          │
        │ • Server computes HMAC-SHA256 signature                │
        └────────────────────────────────────────────────────────┘
                         │
                         ▼
        ┌────────────────────────────────────────────────────────┐
        │ QR #1: Payment Screen (PaymentDialog)                  │
        │ • Encodes: "PAY|orderId|amt|paymentRef|expiry|sig"     │
        │ • 5-Minute Live Countdown Timer (05:00)                │
        │ • Animated "Waiting for payment..." status             │
        │ • ONLY [Cancel Order] button (NO paid/confirm button!) │
        │ • Polls database every 2 seconds for payment_status    │
        └────────────────────────────────────────────────────────┘
            │                                         │
       [Cancel] or [Timer Timeout]                    │
            │                                         ▼
            ▼                       ┌────────────────────────────────────────────────┐
 ┌───────────────────────────────────┐│ EXTERNAL PAYER: PaymentSimulatorApp            │
 │ Cancelled State                   ││ ("Campus Pay" Mobile UPI Simulator)          │
 │ • orders.status = 'CANCELLED'     ││ • Scans QR #1 (ZXing) or pastes payload      │
 │ • payments.status = 'FAILED'      ││ • Displays order, amount, expiry, HMAC audit │
 │ • NO collection_tokens row created││ • Click [Pay Now]                            │
 │ • NO Collection QR #2 created     ││ • Calls PaymentGateway.confirmPayment(...)   │
 └───────────────────────────────────┘└────────────────────────────────────────────────┘
                                                      │
                                                      ▼
                                    ┌────────────────────────────────────────────────┐
                                    │ STAGE 2: Server-Side Gateway Confirmation      │
                                    │ • Validates HMAC-SHA256, expiry, PENDING, amt  │
                                    │ • Atomic UPDATE WHERE payment_status='PENDING' │
                                    │ • Sets payment_status = 'SUCCESS', txn_ref     │
                                    │ • Prevents double payments completely          │
                                    └────────────────────────────────────────────────┘
                                                      │
                                                      ▼
                                    ┌────────────────────────────────────────────────┐
                                    │ Student Screen Auto-Detection (Polling)        │
                                    │ • Sees payment_status = SUCCESS                │
                                    │ • Shows green "Payment Successful!" for 2s     │
                                    │ • In ONE transaction: creates pickup token,    │
                                    │   inserts collection_tokens, sets status PLACED│
                                    └────────────────────────────────────────────────┘
                                                      │
                                                      ▼
                                    ┌────────────────────────────────────────────────┐
                                    │ QR #2: Collection QR Dialog (OrderSuccessDialog│
                                    │ • Token: TK-YYYYMMDD-XXXXXX                    │
                                    │ • Encodes full order, items, total, and student│
                                    │ • Presented at Canteen Pickup Counter          │
                                    └────────────────────────────────────────────────┘
                                                      │
                                                      ▼
                                    ┌────────────────────────────────────────────────┐
                                    │ Canteen Admin Pickup Counter (AdminDashboard)  │
                                    │ • Scans token / loads QR code image            │
                                    │ • Verifies payment = 'SUCCESS'                 │
                                    │ • Rejects Payment QR #1 if presented at pickup │
                                    │ • Atomic UPDATE WHERE is_collected = FALSE     │
                                    │ • 2nd scan throws AlreadyCollectedException    │
                                    └────────────────────────────────────────────────┘
```

### Atomic One-Time QR Handover Rule:
In `CollectionDAO.confirmHandoverAtomic`:
```sql
UPDATE collection_tokens
SET is_collected = TRUE,
    collected_at = CURRENT_TIMESTAMP,
    collected_by_admin = ?
WHERE token_number = ? AND is_collected = FALSE;
```
If `affectedRows == 0`, a concurrent or duplicate scan has occurred. The system immediately checks the token and throws `AlreadyCollectedException` displaying the exact timestamp and admin who processed it.

---

## 4. Setup, Installation & Launching Apps

### Prerequisites:
1. **Java Development Kit (JDK) 17**: Oracle JDK, OpenJDK, or Eclipse Temurin 17.
2. **Apache Maven 3.8+**: For building the application.
3. **MySQL 8.0**: Running locally on port `3306`.

### 1. Configure MySQL Credentials & HMAC Secret:
Open `config.properties` in the project root:
```properties
db.host=localhost
db.port=3306
db.name=canteen_db
db.user=root
db.password=sha123
db.timeout=5

# Secret key for server-side HMAC-SHA256 signing of QR #1 (Payment QR)
payment.hmac.secret=CanteenSecurePaymentSecretKey2026!@#
```

### 2. Build the Project:
Double-click `build.bat` or run:
```cmd
mvn clean package
```
This compiles all classes and produces `target\canteen-preorder-system-1.0.0.jar`.

### 3. Launching the Applications:

- **Launch Student & Admin Canteen App**:
  ```cmd
  start.bat
  ```
  *(Or: `java -jar target\canteen-preorder-system-1.0.0.jar`)*

- **Launch UPI Payment Simulator ("Campus Pay")**:
  ```cmd
  start-payment-simulator.bat
  ```
  *(Or: `java -cp target\canteen-preorder-system-1.0.0.jar com.canteen.simulator.PaymentSimulatorApp`)*

---

## 5. Seed Accounts & Credentials

### Administrator / Canteen Staff:
- **Username**: `admin`
- **Password**: `admin123`
- **Role**: `CANTEEN_MANAGER`

### Students:
- **Roll No**: `23CS101` | **Password**: `student123` (Name: Aarav Patel)
- **Roll No**: `23IT205` | **Password**: `student123` (Name: Sneha Iyer)
- *Or register a new student account instantly in the UI.*

---

## 6. Full Pre-Order & Handover Workflow Walkthrough

1. **Student Sign In**:
   - Launch app -> select **Student Sign In** tab.
   - Enter `23CS101` and `student123`.
2. **Menu Selection & Card Controls**:
   - Browse the 16 food items across 4 categories (Breakfast, Meals, Snacks, Beverages).
   - Use search box (e.g. typing "Dosa" or "Chai") and category dropdown.
   - Each food item is displayed as a clean card with full descriptions and direct quantity controls: `[ - ]  qty  [ + ]`.
   - Clicking `[+]` increments the count and immediately adds the item to the cart on the right. Clicking `[-]` decrements it, and at 0 removes it.
3. **Cart Management & Two-Way Sync**:
   - In the right-hand sidebar, view live items, adjust quantities (`[-]`/`[+]`), or remove items.
   - Card quantities and cart rows stay 100% in sync both ways.
   - Filtering by category or searching preserves selected quantities.
4. **Checkout (Stage 1: Pending Order & Payment QR #1)**:
   - Click **Proceed to Checkout** (enabled when cart has ≥ 1 item).
   - Select payment mode (Demo UPI or Campus Dining Card).
   - The application creates an order in `PENDING_PAYMENT` status with a `PENDING` payment row, generating a 1-time `payment_ref` and computing an HMAC-SHA256 signature.
   - **Payment Screen** displays **QR #1 (Payment QR)**:
     - Encodes `"PAY|orderId|amount|paymentRef|expiry|signature"`.
     - Prominent **DEMO PAYMENT** banner.
     - Live **5-minute countdown timer**.
     - Animated status: `Waiting for payment...`
     - **SECURITY**: The screen has **NO** button to pay or confirm. It polls the database every 2 seconds.
5. **External Payment via PaymentSimulatorApp ("Campus Pay")**:
   - Launch `start-payment-simulator.bat` (simulates student's mobile UPI app).
   - Click **📁 Load QR Image** or paste the QR payload.
   - The simulator parses the payload and verifies the HMAC-SHA256 signature and expiry timestamp.
   - Click **Pay Now (Authorize UPI Payment)**.
   - The server validates the cryptographic signature, checks that the order is PENDING, verifies the amount, and atomically marks `payment_status = 'SUCCESS'`.
6. **Auto-Detection & Collection QR #2 (Stage 2)**:
   - The student screen's polling detects `payment_status = 'SUCCESS'`.
   - The student screen immediately transitions to a green **Payment Successful!** panel for 2 seconds.
   - In ONE ACID transaction, the order is updated to `PLACED`, a unique token (e.g. `TK-20261125-477E04`) is generated, inserted into `collection_tokens`, and **QR #2 (Collection QR)** is displayed automatically.
7. **Admin Verification & Handover Counter**:
   - Open Admin portal (log in as `admin` / `admin123`).
   - In the **Scan & Verify Handover** tab:
     - Type/paste the token number and hit `Enter` (or click `Load QR Image` and pick the saved `.png` file).
     - The admin sees: Student name, roll number, ordered food items, quantities, subtotal, and payment confirmation.
   - Click **CONFIRM HANDOVER**.
   - Status updates to `COLLECTED` and token is permanently marked used.
8. **Second Scan Rejection & Security Rules**:
   - Try scanning or entering the same token number again:
     **Result**: The system rejects the scan: `"Token was ALREADY COLLECTED at <timestamp> by Head Chef Sharma"`.
   - If a student mistakenly scans Payment QR #1 at the pickup counter:
     **Result**: The counter rejects it with `"REJECTED: Scanned code is Payment QR #1, not Collection QR #2"`.
   - If an order is unpaid or cancelled:
     **Result**: Collection QR cannot be opened or regenerated.

---

## 7. SQL Queries Reference (For Viva Examination)

| Operation | SQL Query Used | Description |
| :--- | :--- | :--- |
| **Student Auth** | `SELECT student_id, roll_no, full_name, email, phone, password_hash FROM students WHERE LOWER(roll_no) = LOWER(?) OR LOWER(email) = LOWER(?)` | Uses `PreparedStatement` to securely query salted hash by roll number or email. |
| **Menu Query** | `SELECT item_id, name, description, price, category, is_available FROM food_items WHERE is_available = TRUE ORDER BY category, name` | Queries active food items for the student ordering catalog. |
| **Stage 1: Pending Order** | `INSERT INTO orders (student_id, total_amount, status, token_number, special_notes) VALUES (?, ?, 'PENDING_PAYMENT', NULL, ?)` | Creates order before payment with NULL token. |
| **Batch Item Insert** | `INSERT INTO order_items (order_id, item_id, item_name, unit_price, quantity, subtotal) VALUES (?, ?, ?, ?, ?, ?)` | Preserves original item name and price snapshot using JDBC batch execution. |
| **Payment Insert** | `INSERT INTO payments (order_id, amount, payment_mode, payment_status, payment_ref, expires_at, signature, transaction_ref, payment_date) VALUES (?, ?, ?, 'PENDING', ?, ?, ?, NULL, NULL)` | Records transaction reference, expiry, signature, and pending payment status. |
| **Payment Status Polling** | `SELECT payment_status FROM payments WHERE order_id = ?` | Fast read-only query polled every 2 seconds by student screen. |
| **Gateway Confirmation** | `UPDATE payments SET payment_status = 'SUCCESS', transaction_ref = ?, payment_date = CURRENT_TIMESTAMP WHERE order_id = ? AND payment_ref = ? AND payment_status = 'PENDING'` | Atomic server-side confirmation preventing double payments. |
| **Stage 2: Confirm Order** | `UPDATE orders SET status = 'PLACED', token_number = ? WHERE order_id = ? AND status = 'PENDING_PAYMENT'` | Sets order status to PLACED only after payment is confirmed SUCCESS. |
| **Token Insert** | `INSERT INTO collection_tokens (order_id, token_number, qr_code_data, is_collected) VALUES (?, ?, ?, FALSE)` | Inserts unique token and ZXing payload linked to the order. |
| **Cancel / Timeout** | `UPDATE orders SET status = 'CANCELLED' WHERE order_id = ? AND status = 'PENDING_PAYMENT'; UPDATE payments SET payment_status = 'FAILED' WHERE order_id = ? AND payment_status = 'PENDING';` | Cancels order and fails payment atomically if user cancels or 5-min timer expires. |
| **Atomic Handover** | `UPDATE collection_tokens SET is_collected = TRUE, collected_at = CURRENT_TIMESTAMP, collected_by_admin = ? WHERE token_number = ? AND is_collected = FALSE` | Atomic condition prevents race conditions or double collections. |
| **Order Status Sync** | `UPDATE orders SET status = 'COLLECTED' WHERE token_number = ?` | Advances order state to COLLECTED upon successful handover. |
| **Today's Analytics** | `SELECT COUNT(DISTINCT o.order_id) AS total_orders, COALESCE(SUM(o.total_amount), 0.00) AS total_revenue, COALESCE(SUM(CASE WHEN ct.is_collected = FALSE AND o.status <> 'CANCELLED' THEN 1 ELSE 0 END), 0) AS pending_orders, COALESCE(SUM(CASE WHEN ct.is_collected = TRUE THEN 1 ELSE 0 END), 0) AS collected_orders FROM orders o LEFT JOIN collection_tokens ct ON o.order_id = ct.order_id WHERE DATE(o.created_at) = CURRENT_DATE()` | Aggregates real-time daily metrics for admin dashboard cards. |

---

## 8. Test Checklist & Verification Results

| # | Test Scenario | Expected Result | Actual Result | Status |
| :---: | :--- | :--- | :--- | :---: |
| **a** | **Student Screen Has NO Paid/Confirm Button** | Screen contains ONLY Cancel button. Zero code paths exist for student to mark SUCCESS. | Verified via reflection and source grep in `SecurityTwoQrFlowTest`. | **PASS** |
| **b** | **Pay via PaymentSimulatorApp -> Student Screen Auto-Shows Success -> QR #2** | Separate payer authorizes payment. Student polling detects SUCCESS, displays green success card for 2s, creates token & Collection QR #2. | Verified in `SecurityTwoQrFlowTest` and `TwoQrCheckoutFlowTest`. End-to-end flow executed. | **PASS** |
| **c** | **Pay Same QR Twice -> Duplicate Rejected** | Second payment attempt is rejected (`ALREADY_PAID`). Token creation is idempotent (1 token only). | Verified in `SecurityTwoQrFlowTest`. Duplicate payment blocked, single token verified. | **PASS** |
| **d** | **Edit Amount or Ref in Payload -> Rejected (Bad Signature)** | Any tampering of amount or payment_ref fails HMAC-SHA256 signature check. | Verified in `SecurityTwoQrFlowTest`. Tampered payloads strictly declined. | **PASS** |
| **e** | **Pay After Expiry or After Cancel -> Rejected** | Payments on cancelled or expired orders are declined with clear error messages. | Verified in `SecurityTwoQrFlowTest`. Expired/cancelled payloads strictly declined. | **PASS** |
| **f** | **Close Student Screen Without Paying -> Zero QR #2 in Database** | Closing dialog marks order CANCELLED and payment FAILED. No token row exists in `collection_tokens`. | Verified in `SecurityTwoQrFlowTest`. Zero token rows created. | **PASS** |
| 7 | Menu Card Direct Quantity Controls & Sync | Cards show `[ - ] qty [ + ]`. Clicking `+` increments count and updates Cart in real time. Removing in Cart updates Menu Card. | Verified in `MenuCardCartSyncTest`. Full two-way real-time synchronization. | **PASS** |
| 8 | OOP Abstraction & Model Hierarchy | Subclasses `Student` and `Admin` extend abstract `User`, overriding `getRole()`, `getIdentifier()`, and `getDisplayTitle()`. | Verified via `SystemFlowTest`. Correct polymorphic behavior. | **PASS** |
| 9 | Pluggable PaymentGateway Architecture | `PaymentGateway` interface implemented by `SimulatedGateway` allows mobile app/real gateway drop-in. | Verified in `SecurityTwoQrFlowTest`. Polymorphic gateway execution verified. | **PASS** |
| 10 | Salted PBKDF2 Password Security | Salted PBKDF2 with HMAC-SHA256 generates unique hash per password and verifies accurately in constant-time. | Passwords hashed with 16-byte cryptographic salt; zero plain-text storage. | **PASS** |
| 11 | ZXing QR Encode / Decode Round-Trip | Generate QR images (Payment QR #1 and Collection QR #2), save as PNG, and decode back via `MultiFormatReader`. | Decoded payloads match tokens and summaries with zero loss. | **PASS** |
| 12 | One-Time Token Handover Guarantee | Scanning an already collected token triggers `AlreadyCollectedException` with exact timestamp and admin info. | Second scan triggers `AlreadyCollectedException` and displays `"Already collected at <timestamp>"`. | **PASS** |
| **14** | **Modern Dark Restaurant UI & Image Caching** | High-DPI dark charcoal theme (`#121214` to `#1E1E24`), warm yellow (`#FFC93C`), soft white (`#F5F5F7`), responsive 3-4 card grid, `ImageLoader` async bicubic downsampling, rounded corners, and live placeholder fallbacks. | Verified across all frames and dialogs. Zero broken glyphs or emojis. | **PASS** |

---

## 9. Modern Dark Restaurant UI Design System

The application features a complete modern redesign inspired by dark restaurant websites:

### 1. Visual Theme & Palette
- **Deep Charcoal Backgrounds**: `#121214` (deepest base), `#18181B` (main window), `#1E1E24` (headers & toolbars), `#24242C` (card surface).
- **Warm Restaurant Yellow**: `#FFC93C` accent for primary action buttons, item prices, badge outlines, and active navigation indicators.
- **Crisp Typography**: Soft white (`#F5F5F7`) headings and labels with muted gray (`#9A9AA2`) descriptions. Fallback to high-DPI antialiased Segoe UI.
- **Java2D Vector Elements**: Zero broken glyphs or square emoji boxes. Quantity buttons (`[ - ]` and `[ + ]`) are drawn directly with anti-aliased Java2D lines.

### 2. Split-Layout Auth Screen (`LoginFrame`)
- **Left 50%**: High-resolution culinary hero banner (`login_hero.jpg`) with a dark vignette gradient overlay, bold typographic branding (`CAMPUS CANTEEN`), and feature value propositions.
- **Right 50%**: Charcoal card containing student sign-in, new student registration, and staff console tabs, complete with active yellow bottom indicators and live MySQL connection status.

### 3. Student Menu & Interactive Food Cards (`StudentDashboardFrame`)
- **Top Navigation Bar**: Canteen logo badge, navigation items (`Menu`, `My Orders`, `Profile`) with active yellow underlines, student details, and Logout.
- **Hero Banner Strip**: Prominent `"BEST QUALITY FOOD"` heading with real-time search and category filter chips (`All`, `Breakfast`, `Meals`, `Snacks`, `Beverages`).
- **Responsive Card Grid**: Dynamic multi-column layout (3–4 cards per row) that automatically tracks viewport width with **strictly zero horizontal scrollbars**.
- **Food Cards**:
  - Rounded food photography loaded asynchronously via `ImageLoader` with smooth rounded corner clipping and automatic in-memory caching.
  - Category badge, item name, and word-wrapped description (never cut off).
  - Price in bold yellow (`₹XX.00`).
  - Interactive `[ - ] qty [ + ]` quantity controls directly under description for instant addition/removal. Unavailable items show disabled status.
- **Live Cart Sidebar**:
  - Live table of items with thumbnails, quantities, and prices.
  - Full two-way synchronization: modifying or removing items in the cart updates the card quantities instantly, and vice versa.
  - Bill total in large yellow font, with full-width `"Proceed to Checkout"` button.

### 4. Admin Management Console (`AdminDashboardFrame` & `FoodItemDialog`)
- **Verify & Handover Counter**: Prominent token scanner input (USB barcode/QR auto-submit), ZXing image loader, green/red status banners, and `"CONFIRM HANDOVER"` button.
- **Analytics & Metrics**: Today's orders, revenue, pending handovers, and collected tokens displayed on dark metric cards with large accent figures.
- **Food Catalog CRUD**: Dark table with search, category filters, and an enhanced `FoodItemDialog` featuring a **"Choose Image"** file chooser and live thumbnail preview.


