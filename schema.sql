~-- ==============================================================
-- CANTEEN PRE-ORDER SYSTEM - DATABASE SCHEMA & SEED DATA
-- Target DBMS: MySQL 8.0+
-- Database: canteen_db
-- ==============================================================

CREATE DATABASE IF NOT EXISTS canteen_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE canteen_db;

-- --------------------------------------------------------------
-- 1. DROP EXISTING OBJECTS (SAFE RESET ORDER)
-- --------------------------------------------------------------
DROP TRIGGER IF EXISTS trg_log_order_status_update;
DROP PROCEDURE IF EXISTS sp_mark_token_collected;
DROP VIEW IF EXISTS v_daily_sales;
DROP VIEW IF EXISTS v_pending_orders;
DROP TABLE IF EXISTS order_status_history;
DROP TABLE IF EXISTS collection_tokens;
DROP TABLE IF EXISTS payments;
DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS food_items;
DROP TABLE IF EXISTS admins;
DROP TABLE IF EXISTS students;

-- --------------------------------------------------------------
-- 2. TABLE: students
-- --------------------------------------------------------------
CREATE TABLE students (
    student_id INT AUTO_INCREMENT PRIMARY KEY,
    roll_no VARCHAR(50) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_students_roll_no UNIQUE (roll_no),
    CONSTRAINT uq_students_email UNIQUE (email),
    CONSTRAINT chk_students_email CHECK (email LIKE '%@%._%')
) ENGINE=InnoDB;

-- --------------------------------------------------------------
-- 3. TABLE: admins
-- --------------------------------------------------------------
CREATE TABLE admins (
    admin_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    role VARCHAR(50) NOT NULL DEFAULT 'CANTEEN_STAFF',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_admins_username UNIQUE (username),
    CONSTRAINT chk_admins_role CHECK (role IN ('CANTEEN_STAFF', 'CANTEEN_MANAGER', 'ADMIN'))
) ENGINE=InnoDB;

-- --------------------------------------------------------------
-- 4. TABLE: food_items
-- --------------------------------------------------------------
CREATE TABLE food_items (
    item_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    price DECIMAL(10,2) NOT NULL,
    category VARCHAR(50) NOT NULL,
    is_available BOOLEAN NOT NULL DEFAULT TRUE,
    icon_type VARCHAR(50) NOT NULL DEFAULT 'FOOD',
    image_url VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_food_price CHECK (price >= 0.00),
    CONSTRAINT chk_food_category CHECK (category IN ('Breakfast', 'Meals', 'Snacks', 'Beverages', 'Desserts'))
) ENGINE=InnoDB;

-- --------------------------------------------------------------
-- 5. TABLE: orders (status supports PENDING_PAYMENT & CANCELLED)
-- --------------------------------------------------------------
CREATE TABLE orders (
    order_id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    total_amount DECIMAL(10,2) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING_PAYMENT',
    token_number VARCHAR(50) NULL,
    special_notes VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_orders_token UNIQUE (token_number),
    CONSTRAINT chk_orders_total CHECK (total_amount >= 0.00),
    CONSTRAINT chk_orders_status CHECK (status IN ('PENDING_PAYMENT', 'PLACED', 'PREPARING', 'READY', 'COLLECTED', 'CANCELLED')),
    CONSTRAINT fk_orders_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE RESTRICT
) ENGINE=InnoDB;

-- --------------------------------------------------------------
-- 6. TABLE: order_items (Item snapshot preserved at purchase)
-- --------------------------------------------------------------
CREATE TABLE order_items (
    order_item_id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL,
    item_id INT NULL,
    item_name VARCHAR(100) NOT NULL,
    unit_price DECIMAL(10,2) NOT NULL,
    quantity INT NOT NULL,
    subtotal DECIMAL(10,2) NOT NULL,
    CONSTRAINT chk_items_qty CHECK (quantity > 0),
    CONSTRAINT chk_items_subtotal CHECK (subtotal >= 0.00),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE,
    CONSTRAINT fk_order_items_item FOREIGN KEY (item_id) REFERENCES food_items(item_id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- --------------------------------------------------------------
-- 7. TABLE: payments (supports PENDING, SUCCESS, FAILED + payment_ref, expires_at, signature)
-- --------------------------------------------------------------
CREATE TABLE payments (
    payment_id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL,
    amount DECIMAL(10,2) NOT NULL,
    payment_mode VARCHAR(50) NOT NULL,
    payment_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    payment_ref VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    signature VARCHAR(128) NOT NULL,
    transaction_ref VARCHAR(100) NULL,
    payment_date TIMESTAMP NULL,
    CONSTRAINT uq_payments_pref UNIQUE (payment_ref),
    CONSTRAINT uq_payments_txn UNIQUE (transaction_ref),
    CONSTRAINT chk_payments_amount CHECK (amount >= 0.00),
    CONSTRAINT chk_payments_status CHECK (payment_status IN ('PENDING', 'SUCCESS', 'FAILED')),
    CONSTRAINT fk_payments_order FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- --------------------------------------------------------------
-- MIGRATION SQL (For existing databases upgrading to Secure Two-QR Flow):
-- ALTER TABLE payments 
--     ADD COLUMN payment_ref VARCHAR(64) NULL AFTER payment_status,
--     ADD COLUMN expires_at TIMESTAMP NULL AFTER payment_ref,
--     ADD COLUMN signature VARCHAR(128) NULL AFTER expires_at,
--     MODIFY COLUMN transaction_ref VARCHAR(100) NULL,
--     MODIFY COLUMN payment_date TIMESTAMP NULL;
-- UPDATE payments SET payment_ref = CONCAT('PREF-MIGRATE-', payment_id), expires_at = DATE_ADD(payment_date, INTERVAL 5 MINUTE), signature = 'MIGRATED' WHERE payment_ref IS NULL;
-- ALTER TABLE payments MODIFY COLUMN payment_ref VARCHAR(64) NOT NULL, ADD CONSTRAINT uq_payments_pref UNIQUE (payment_ref);
-- --------------------------------------------------------------

-- --------------------------------------------------------------
-- 8. TABLE: collection_tokens (Created ONLY when payment_status = SUCCESS)
-- --------------------------------------------------------------
CREATE TABLE collection_tokens (
    token_id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL,
    token_number VARCHAR(50) NOT NULL,
    qr_code_data TEXT NOT NULL,
    is_collected BOOLEAN NOT NULL DEFAULT FALSE,
    collected_at TIMESTAMP NULL,
    collected_by_admin INT NULL,
    CONSTRAINT uq_tokens_order UNIQUE (order_id),
    CONSTRAINT uq_tokens_number UNIQUE (token_number),
    CONSTRAINT fk_tokens_order FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE,
    CONSTRAINT fk_tokens_admin FOREIGN KEY (collected_by_admin) REFERENCES admins(admin_id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- --------------------------------------------------------------
-- 9. TABLE: order_status_history (Audit Trail)
-- --------------------------------------------------------------
CREATE TABLE order_status_history (
    history_id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL,
    old_status VARCHAR(30) NOT NULL,
    new_status VARCHAR(30) NOT NULL,
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_history_order FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- --------------------------------------------------------------
-- 10. INDEXES FOR PERFORMANCE
-- --------------------------------------------------------------
CREATE INDEX idx_students_roll_no ON students(roll_no);
CREATE INDEX idx_students_email ON students(email);
CREATE INDEX idx_admins_username ON admins(username);
CREATE INDEX idx_food_items_category ON food_items(category);
CREATE INDEX idx_food_items_available ON food_items(is_available);
CREATE INDEX idx_orders_student ON orders(student_id);
CREATE INDEX idx_orders_status ON orders(status);
CREATE INDEX idx_orders_created ON orders(created_at);
CREATE INDEX idx_order_items_order ON order_items(order_id);
CREATE INDEX idx_tokens_token_num ON collection_tokens(token_number);
CREATE INDEX idx_tokens_collected ON collection_tokens(is_collected);

-- --------------------------------------------------------------
-- 11. TRIGGER: Automatic status change logging
-- --------------------------------------------------------------
DELIMITER $$
CREATE TRIGGER trg_log_order_status_update
AFTER UPDATE ON orders
FOR EACH ROW
BEGIN
    IF OLD.status <> NEW.status THEN
        INSERT INTO order_status_history (order_id, old_status, new_status, changed_at)
        VALUES (NEW.order_id, OLD.status, NEW.status, NOW());
    END IF;
END$$
DELIMITER ;

-- --------------------------------------------------------------
-- 12. STORED PROCEDURE: Atomic token collection verification
-- --------------------------------------------------------------
DELIMITER $$
CREATE PROCEDURE sp_mark_token_collected(
    IN in_token_number VARCHAR(50),
    IN in_admin_id INT,
    OUT out_status_code INT,
    OUT out_message VARCHAR(255)
)
BEGIN
    DECLARE v_is_collected BOOLEAN;
    DECLARE v_collected_time TIMESTAMP;
    DECLARE v_order_id INT;

    -- Check if token exists
    SELECT is_collected, collected_at, order_id
    INTO v_is_collected, v_collected_time, v_order_id
    FROM collection_tokens
    WHERE token_number = in_token_number;

    IF v_order_id IS NULL THEN
        -- Token not found
        SET out_status_code = 404;
        SET out_message = 'ERROR: Token does not exist or is invalid.';
    ELSEIF v_is_collected = TRUE THEN
        -- Already collected
        SET out_status_code = 409;
        SET out_message = CONCAT('ALREADY_COLLECTED: Token was previously collected at ', IFNULL(DATE_FORMAT(v_collected_time, '%Y-%m-%d %H:%i:%s'), 'Unknown time'));
    ELSE
        -- Atomic handover
        UPDATE collection_tokens
        SET is_collected = TRUE,
            collected_at = NOW(),
            collected_by_admin = in_admin_id
        WHERE token_number = in_token_number AND is_collected = FALSE;

        IF ROW_COUNT() = 1 THEN
            -- Also advance order status to COLLECTED
            UPDATE orders SET status = 'COLLECTED' WHERE order_id = v_order_id;
            SET out_status_code = 200;
            SET out_message = 'SUCCESS: Order handover confirmed.';
        ELSE
            SET out_status_code = 409;
            SET out_message = 'ALREADY_COLLECTED: Token collected concurrently by another counter.';
        END IF;
    END IF;
END$$
DELIMITER ;

-- --------------------------------------------------------------
-- 13. VIEWS: Analytics and Operations
-- --------------------------------------------------------------
CREATE VIEW v_daily_sales AS
SELECT
    DATE(o.created_at) AS sale_date,
    COUNT(DISTINCT o.order_id) AS total_orders,
    SUM(o.total_amount) AS total_revenue,
    SUM(CASE WHEN ct.is_collected = TRUE THEN 1 ELSE 0 END) AS collected_orders,
    SUM(CASE WHEN ct.is_collected = FALSE AND o.status = 'PLACED' THEN 1 ELSE 0 END) AS pending_orders
FROM orders o
LEFT JOIN collection_tokens ct ON o.order_id = ct.order_id
WHERE o.status <> 'CANCELLED' AND o.status <> 'PENDING_PAYMENT'
GROUP BY DATE(o.created_at);

CREATE VIEW v_pending_orders AS
SELECT
    o.order_id,
    o.token_number,
    s.roll_no AS student_roll_no,
    s.full_name AS student_name,
    s.phone AS student_phone,
    o.total_amount,
    o.status AS order_status,
    o.special_notes,
    o.created_at,
    ct.is_collected
FROM orders o
JOIN students s ON o.student_id = s.student_id
JOIN collection_tokens ct ON o.order_id = ct.order_id
WHERE ct.is_collected = FALSE AND o.status <> 'CANCELLED' AND o.status <> 'PENDING_PAYMENT'
ORDER BY o.created_at ASC;

-- --------------------------------------------------------------
-- 14. SEED DATA
-- Default passwords:
-- Admin (admin / admin123)
-- Students (23CS101 / student123, 23IT205 / student123)
-- --------------------------------------------------------------
INSERT INTO admins (username, password_hash, full_name, role) VALUES
('admin', '11e2716b7cd491b46f1a7353b94c58e9:1a1d74f41b1f6893dc1b1806c3745dd668ad92d1d38d489b4e2138a69322fbf8', 'Head Chef Sharma', 'CANTEEN_MANAGER');

INSERT INTO students (roll_no, full_name, email, phone, password_hash) VALUES
('23CS101', 'Aarav Patel', 'aarav.cs23@campus.edu', '9876543210', 'e5cc1dd98d80da4ed7531646f591a974:98e5f8868bef4704ee8a5d4ee26923790c53fcaa799826d4d8590c3346264cd8'),
('23IT205', 'Sneha Iyer', 'sneha.it23@campus.edu', '9876543211', 'e5cc1dd98d80da4ed7531646f591a974:98e5f8868bef4704ee8a5d4ee26923790c53fcaa799826d4d8590c3346264cd8');

INSERT INTO food_items (name, description, price, category, is_available, icon_type, image_url) VALUES
-- Breakfast
('Crispy Masala Dosa', 'Golden crisp fermented crepe filled with spiced potato masala, served with sambar & coconut chutney', 60.00, 'Breakfast', TRUE, 'DOSA', 'masala_dosa.jpg'),
('Idli Vada Combo', '2 steamed fluffy idlis & 1 crunchy medu vada served with piping hot sambar & fresh chutney', 50.00, 'Breakfast', TRUE, 'IDLI', 'idli_vada.jpg'),
('Kanda Poha', 'Flattened rice tempered with mustard, roasted peanuts, green chilies, and fresh coriander', 40.00, 'Breakfast', TRUE, 'POHA', 'kanda_poha.jpg'),
('Puri Bhaji (3 pcs)', 'Puffed whole wheat puris served with aromatic spiced potato curry', 55.00, 'Breakfast', TRUE, 'PURI', 'puri_bhaji.jpg'),

-- Meals
('Mini South Indian Thali', 'Steamed rice, sambar, rasam, kootu, papad, curd, pickle, and payasam', 120.00, 'Meals', TRUE, 'THALI', 'south_indian_thali.jpg'),
('Punjabi Rajma Chawal', 'Slow-cooked red kidney beans in thick spiced gravy served over fragrant jeera rice', 90.00, 'Meals', TRUE, 'RAJMA', 'rajma_chawal.jpg'),
('Veg Hakka Noodles', 'Wok-tossed noodles with shredded cabbage, bell peppers, carrots, and savory soy seasoning', 85.00, 'Meals', TRUE, 'NOODLES', 'veg_noodles.jpg'),
('Paneer Butter Masala Combo', 'Rich cottage cheese in buttery tomato gravy with 2 butter naans or rice', 130.00, 'Meals', TRUE, 'PANEER', 'paneer_butter_masala.jpg'),

-- Snacks
('Crispy Samosa (2 pcs)', 'Flaky pastry crust stuffed with savory spiced potatoes and green peas, served with mint chutney', 30.00, 'Snacks', TRUE, 'SAMOSA', 'crispy_samosa.jpg'),
('Grilled Veg Cheese Sandwich', 'Toasted triple-layer sandwich packed with cucumbers, tomatoes, bell peppers & melted cheddar', 50.00, 'Snacks', TRUE, 'SANDWICH', 'veg_sandwich.jpg'),
('Paneer Kathi Roll', 'Flaky paratha wrap filled with marinated tandoori paneer, onions, and tangy mint mayo', 70.00, 'Snacks', TRUE, 'ROLL', 'paneer_roll.jpg'),
('Peri Peri French Fries', 'Crispy potato fries dusted with spicy African bird''s eye chili seasoning', 55.00, 'Snacks', TRUE, 'FRIES', 'french_fries.jpg'),

-- Beverages
('Special Masala Chai', 'Freshly brewed Assam black tea infused with crushed cardamom, ginger, and cloves', 15.00, 'Beverages', TRUE, 'TEA', 'masala_chai.jpg'),
('South Indian Filter Coffee', 'Traditional strong decoction blended with frothed whole milk', 20.00, 'Beverages', TRUE, 'COFFEE', 'filter_coffee.jpg'),
('Fresh Lime Soda (Sweet/Salt)', 'Sparkling soda with freshly squeezed lime juice, mint leaves, and rock salt', 35.00, 'Beverages', TRUE, 'LIME', 'lime_soda.jpg'),
('Alphonso Mango Lassi', 'Chilled churned yogurt smoothie infused with sweet Alphonso mango pulp and cardamom', 45.00, 'Beverages', TRUE, 'LASSI', 'mango_lassi.jpg');
