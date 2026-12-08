-- MSME Pulse v1.0 Sample Data
-- Demo credentials:
--   Business Owner 1: owner@sharmatraders.in / Owner@123
--   Business Owner 2: owner@vermaelectronics.in / Owner@123
--   System Admin:     anuragmaurya9892@gmail.com / Admin@123

USE msmepulse;

-- Businesses
INSERT INTO businesses (id, name, business_type, address, phone, email, status) VALUES
(1, 'MSME Pulse Platform Admin', 'Platform Administration', 'Bengaluru, Karnataka', '+91-80-40001000', 'anuragmaurya9892@gmail.com', 'ACTIVE'),
(2, 'Sharma Traders & Distributors', 'Wholesale & Retail', '42 MG Road, Pune, Maharashtra', '+91-9822011223', 'owner@sharmatraders.in', 'ACTIVE'),
(3, 'Verma Electronics Hub', 'Retail Store', '18 Nehru Place, New Delhi', '+91-9811099887', 'owner@vermaelectronics.in', 'ACTIVE');

-- Users (PBKDF2WithHmacSHA256 hashes)
INSERT INTO users (id, business_id, full_name, email, password_hash, mobile, role, status) VALUES
(1, 1, 'Anurag Maurya', 'anuragmaurya9892@gmail.com', 'pbkdf2$120000$z0u1zolYIwPamFymgZEIIg==$ZoMa1GA0nrjXXm8wL1qb8TgIvNkR0bOAvtHIXVvOux8=', '+91-80-40001000', 'ADMIN', 'ACTIVE'),
(2, 2, 'Rajesh Sharma', 'owner@sharmatraders.in', 'pbkdf2$120000$iFe6CaYr3PqS3Po6hwHp1w==$1uMXeal+Q+kBmJsvTWuCCuNtjVuT8UWEIHbbosb1dK8=', '+91-9822011223', 'OWNER', 'ACTIVE'),
(3, 3, 'Vikram Verma', 'owner@vermaelectronics.in', 'pbkdf2$120000$gmdRhP5sf7+2FxCnZCpX3Q==$8+EORATycMbFLbA6/lj+dUuapKjmv0Wu682VRC9F+48=', '+91-9811099887', 'OWNER', 'ACTIVE');

-- Categories for Business 2 (Sharma Traders)
INSERT INTO categories (id, business_id, name, active) VALUES
(1, 2, 'Staples & Grains', TRUE),
(2, 2, 'Beverages', TRUE),
(3, 2, 'Home Care', TRUE),
(4, 2, 'Packaging & Supplies', TRUE);

-- Categories for Business 3 (Verma Electronics)
INSERT INTO categories (id, business_id, name, active) VALUES
(5, 3, 'Accessories', TRUE),
(6, 3, 'Audio', TRUE);

-- Products for Business 2 (Sharma Traders)
-- Includes: healthy stock, low stock (<= min), out of stock (= 0), slow mover (no recent sales), inactive product
INSERT INTO products (id, business_id, category_id, name, sku, description, purchase_price, selling_price, stock_quantity, minimum_stock, active) VALUES
(1, 2, 1, 'Basmati Rice 5kg Pack', 'SH-RICE-5K', 'Aged long-grain basmati rice retail pack', 420.00, 540.00, 38, 15, TRUE),
(2, 2, 1, 'Cold-Pressed Groundnut Oil 1L', 'SH-OIL-1L', 'Pure cold-pressed cooking oil bottle', 165.00, 220.00, 8, 12, TRUE),
(3, 2, 2, 'Assam Gold Tea 500g', 'SH-TEA-500', 'Premium CTC Assam leaf tea pouch', 190.00, 260.00, 0, 10, TRUE),
(4, 2, 2, 'Filter Coffee Blend 250g', 'SH-COF-250', '80-20 Arabica chicory roast blend', 140.00, 195.00, 24, 8, TRUE),
(5, 2, 3, 'Herbal Dishwash Liquid 1L', 'SH-DISH-1L', 'Lemon concentrate dishwash liquid', 85.00, 130.00, 11, 15, TRUE),
(6, 2, 4, 'Corrugated Shipping Boxes (Pack 25)', 'SH-BOX-25', 'Heavy duty 3-ply Kraft boxes', 310.00, 425.00, 42, 10, TRUE),
(7, 2, 3, 'Floor Disinfectant Pine 5L', 'SH-FLR-5L', 'Commercial grade pine cleaner can', 210.00, 295.00, 19, 5, TRUE),
(8, 2, 1, 'Organic Jaggery Powder 1kg (Discontinued)', 'SH-JAG-1K', 'Legacy seasonal SKU', 95.00, 140.00, 4, 5, FALSE);

-- Products for Business 3 (Verma Electronics)
INSERT INTO products (id, business_id, category_id, name, sku, description, purchase_price, selling_price, stock_quantity, minimum_stock, active) VALUES
(9, 3, 5, 'USB-C 65W GaN Fast Charger', 'VE-CHG-65W', 'Dual-port PD fast wall charger', 950.00, 1499.00, 25, 8, TRUE),
(10, 3, 6, 'Wireless Neckband Earphones', 'VE-AUD-NB1', 'Bluetooth 5.3 magnetic earbuds', 520.00, 899.00, 5, 10, TRUE);

-- Suppliers for Business 2
INSERT INTO suppliers (id, business_id, name, contact_person, email, phone, address, active) VALUES
(1, 2, 'Deccan Agro Wholesale', 'Suresh Patil', 'orders@deccanagro.in', '+91-9823012345', 'Market Yard, Pune', TRUE),
(2, 2, 'Sahyadri FMCG Distributors', 'Meena Joshi', 'sales@sahyadrifmcg.in', '+91-9823054321', 'Pimpri Industrial Area, Pune', TRUE),
(3, 2, 'Western Pack Solutions', 'Karan Mehta', 'karan@westernpack.in', '+91-9823098765', 'Chakan MIDC, Pune', TRUE);

-- Suppliers for Business 3
INSERT INTO suppliers (id, business_id, name, contact_person, email, phone, address, active) VALUES
(4, 3, 'PrimeTech Imports', 'Amit Kapoor', 'b2b@primetech.in', '+91-9811223344', 'Okhla Phase 2, New Delhi', TRUE);

-- Purchases for Business 2 (demonstrates supplier price change + multi-supplier comparison + RECEIVED & DRAFT)
INSERT INTO purchases (id, business_id, supplier_id, purchase_number, purchase_date, status, total_amount, created_by, received_at) VALUES
(1, 2, 1, 'PUR-20261012-101', DATE_SUB(NOW(), INTERVAL 55 DAY), 'RECEIVED', 28450.00, 2, DATE_SUB(NOW(), INTERVAL 54 DAY)),
(2, 2, 2, 'PUR-20261105-102', DATE_SUB(NOW(), INTERVAL 32 DAY), 'RECEIVED', 17300.00, 2, DATE_SUB(NOW(), INTERVAL 31 DAY)),
(3, 2, 1, 'PUR-20261128-103', DATE_SUB(NOW(), INTERVAL 9 DAY), 'RECEIVED', 22800.00, 2, DATE_SUB(NOW(), INTERVAL 8 DAY)),
(4, 2, 2, 'PUR-20261206-104', DATE_SUB(NOW(), INTERVAL 1 DAY), 'DRAFT', 9700.00, 2, NULL);

INSERT INTO purchase_items (id, business_id, purchase_id, product_id, quantity, unit_cost, line_total) VALUES
-- Purchase 1: Deccan Agro Rice @ 395, Oil @ 155
(1, 2, 1, 1, 50, 395.00, 19750.00),
(2, 2, 1, 2, 40, 155.00, 6200.00),
(3, 2, 1, 4, 20, 125.00, 2500.00),
-- Purchase 2: Sahyadri FMCG Rice @ 455 (pricier than Deccan), Tea @ 190, Dishwash @ 85
(4, 2, 2, 1, 20, 455.00, 9100.00),
(5, 2, 2, 3, 25, 190.00, 4750.00),
(6, 2, 2, 5, 40, 86.25, 3450.00),
-- Purchase 3: Deccan Agro Rice increased from 395 -> 430 (+8.9%), Oil 155 -> 170 (+9.7%)
(7, 2, 3, 1, 40, 430.00, 17200.00),
(8, 2, 3, 2, 32, 175.00, 5600.00),
-- Purchase 4 (DRAFT - awaiting delivery for Tea & Oil)
(9, 2, 2, 3, 30, 195.00, 5850.00),
(10, 2, 2, 2, 22, 175.00, 3850.00);

-- Sales for Business 2 across last 4 months (note: Product 6 & 7 intentionally have 0 sales in last 30 days -> slow movers)
INSERT INTO sales (id, business_id, sale_number, sale_date, subtotal, total_amount, status, created_by) VALUES
(1, 2, 'SAL-20260918-201', DATE_SUB(NOW(), INTERVAL 80 DAY), 14460.00, 14460.00, 'COMPLETED', 2),
(2, 2, 'SAL-20261015-202', DATE_SUB(NOW(), INTERVAL 53 DAY), 19840.00, 19840.00, 'COMPLETED', 2),
(3, 2, 'SAL-20261029-203', DATE_SUB(NOW(), INTERVAL 39 DAY), 15620.00, 15620.00, 'COMPLETED', 2),
(4, 2, 'SAL-20261114-204', DATE_SUB(NOW(), INTERVAL 23 DAY), 11260.00, 11260.00, 'COMPLETED', 2),
(5, 2, 'SAL-20261124-205', DATE_SUB(NOW(), INTERVAL 13 DAY), 8890.00, 8890.00, 'COMPLETED', 2),
(6, 2, 'SAL-20261202-206', DATE_SUB(NOW(), INTERVAL 5 DAY), 6950.00, 6950.00, 'COMPLETED', 2),
(7, 2, 'SAL-20261206-207', DATE_SUB(NOW(), INTERVAL 1 DAY), 5420.00, 5420.00, 'COMPLETED', 2);

INSERT INTO sale_items (id, business_id, sale_id, product_id, quantity, unit_price, unit_cost_snapshot, line_total) VALUES
-- Sale 1
(1, 2, 1, 1, 15, 540.00, 395.00, 8100.00),
(2, 2, 1, 2, 18, 220.00, 155.00, 3960.00),
(3, 2, 1, 3, 8, 260.00, 185.00, 2080.00),
(4, 2, 1, 5, 2, 160.00, 85.00, 320.00),
-- Sale 2
(5, 2, 2, 1, 22, 540.00, 395.00, 11880.00),
(6, 2, 2, 2, 20, 220.00, 155.00, 4400.00),
(7, 2, 2, 3, 10, 260.00, 190.00, 2600.00),
(8, 2, 2, 4, 5, 192.00, 130.00, 960.00),
-- Sale 3
(9, 2, 3, 1, 16, 540.00, 410.00, 8640.00),
(10, 2, 3, 2, 15, 220.00, 160.00, 3300.00),
(11, 2, 3, 5, 20, 130.00, 85.00, 2600.00),
(12, 2, 3, 4, 6, 180.00, 135.00, 1080.00),
-- Sale 4 (last 30 days)
(13, 2, 4, 1, 12, 540.00, 420.00, 6480.00),
(14, 2, 4, 2, 12, 220.00, 165.00, 2640.00),
(15, 2, 4, 3, 5, 260.00, 190.00, 1300.00),
(16, 2, 4, 5, 6, 140.00, 85.00, 840.00),
-- Sale 5
(17, 2, 5, 1, 10, 540.00, 420.00, 5400.00),
(18, 2, 5, 2, 9, 220.00, 165.00, 1980.00),
(19, 2, 5, 4, 5, 195.00, 140.00, 975.00),
(20, 2, 5, 5, 4, 133.75, 85.00, 535.00),
-- Sale 6
(21, 2, 6, 1, 8, 540.00, 420.00, 4320.00),
(22, 2, 6, 3, 5, 260.00, 190.00, 1300.00),
(23, 2, 6, 5, 7, 130.00, 85.00, 910.00),
(24, 2, 6, 4, 2, 210.00, 140.00, 420.00),
-- Sale 7
(25, 2, 7, 1, 6, 540.00, 420.00, 3240.00),
(26, 2, 7, 2, 7, 220.00, 165.00, 1540.00),
(27, 2, 7, 5, 5, 128.00, 85.00, 640.00);

-- Sales for Business 3 (Verma Electronics)
INSERT INTO sales (id, business_id, sale_number, sale_date, subtotal, total_amount, status, created_by) VALUES
(8, 3, 'SAL-20261205-301', DATE_SUB(NOW(), INTERVAL 2 DAY), 4796.00, 4796.00, 'COMPLETED', 3);

INSERT INTO sale_items (id, business_id, sale_id, product_id, quantity, unit_price, unit_cost_snapshot, line_total) VALUES
(28, 3, 8, 9, 2, 1499.00, 950.00, 2998.00),
(29, 3, 8, 10, 2, 899.00, 520.00, 1798.00);

-- Expenses for Business 2 (prior 30d vs recent 30d shows rising expenses insight)
INSERT INTO expenses (id, business_id, category, amount, expense_date, description, created_by) VALUES
(1, 2, 'Rent', 12000.00, DATE_SUB(CURDATE(), INTERVAL 45 DAY), 'Shop and warehouse monthly rent', 2),
(2, 2, 'Utilities', 2100.00, DATE_SUB(CURDATE(), INTERVAL 40 DAY), 'Electricity and broadband bill', 2),
(3, 2, 'Transport & Logistics', 1800.00, DATE_SUB(CURDATE(), INTERVAL 35 DAY), 'Local tempo delivery charges', 2),
(4, 2, 'Rent', 13500.00, DATE_SUB(CURDATE(), INTERVAL 15 DAY), 'Revised shop and storage rent', 2),
(5, 2, 'Utilities', 2950.00, DATE_SUB(CURDATE(), INTERVAL 11 DAY), 'Electricity bill + backup inverter servicing', 2),
(6, 2, 'Transport & Logistics', 3800.00, DATE_SUB(CURDATE(), INTERVAL 6 DAY), 'Express supplier pickup and bulk deliveries', 2),
(7, 2, 'Packaging', 1650.00, DATE_SUB(CURDATE(), INTERVAL 3 DAY), 'Carton tape, labels, and poly wraps', 2);

-- Expenses for Business 3
INSERT INTO expenses (id, business_id, category, amount, expense_date, description, created_by) VALUES
(8, 3, 'Rent', 18000.00, DATE_SUB(CURDATE(), INTERVAL 10 DAY), 'Showroom monthly lease', 3);

-- Stock Movements for Business 2
INSERT INTO stock_movements (business_id, product_id, movement_type, quantity_change, reference_type, reference_id, note, created_by, created_at) VALUES
(2, 1, 'OPENING', 20, 'PRODUCT', 1, 'Opening stock balance', 2, DATE_SUB(NOW(), INTERVAL 90 DAY)),
(2, 2, 'OPENING', 18, 'PRODUCT', 2, 'Opening stock balance', 2, DATE_SUB(NOW(), INTERVAL 90 DAY)),
(2, 3, 'OPENING', 10, 'PRODUCT', 3, 'Opening stock balance', 2, DATE_SUB(NOW(), INTERVAL 90 DAY)),
(2, 6, 'OPENING', 42, 'PRODUCT', 6, 'Opening stock balance', 2, DATE_SUB(NOW(), INTERVAL 90 DAY)),
(2, 7, 'OPENING', 19, 'PRODUCT', 7, 'Opening stock balance', 2, DATE_SUB(NOW(), INTERVAL 90 DAY)),
(2, 1, 'PURCHASE_RECEIPT', 50, 'PURCHASE', 1, 'Received purchase PUR-20261012-101', 2, DATE_SUB(NOW(), INTERVAL 54 DAY)),
(2, 2, 'PURCHASE_RECEIPT', 40, 'PURCHASE', 1, 'Received purchase PUR-20261012-101', 2, DATE_SUB(NOW(), INTERVAL 54 DAY)),
(2, 1, 'PURCHASE_RECEIPT', 40, 'PURCHASE', 3, 'Received purchase PUR-20261128-103', 2, DATE_SUB(NOW(), INTERVAL 8 DAY)),
(2, 1, 'SALE', -8, 'SALE', 6, 'Sale SAL-20261202-206', 2, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(2, 3, 'SALE', -5, 'SALE', 6, 'Sale SAL-20261202-206', 2, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(2, 1, 'SALE', -6, 'SALE', 7, 'Sale SAL-20261206-207', 2, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(2, 2, 'SALE', -7, 'SALE', 7, 'Sale SAL-20261206-207', 2, DATE_SUB(NOW(), INTERVAL 1 DAY));

-- Sample Business <-> Admin Messages
INSERT INTO messages (business_id, sender_user_id, sender_role, recipient_email, subject, body, email_status, is_read, created_at) VALUES
(2, 2, 'OWNER', 'anuragmaurya9892@gmail.com', 'Requesting GST invoice export guidance', 'Hello Anurag, could you let us know if we can export monthly sales and profit reports in CSV format for our CA?', 'SENT', TRUE, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(2, 1, 'ADMIN', 'owner@sharmatraders.in', 'Re: Requesting GST invoice export guidance', 'Hi Rajesh, yes! Open Reports -> Sales or Profit & Loss and click Export CSV for any date range. Let me know if you need anything else.', 'SENT', FALSE, DATE_SUB(NOW(), INTERVAL 2 DAY));
