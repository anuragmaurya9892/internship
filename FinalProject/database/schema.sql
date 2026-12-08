-- MSME Pulse v1.0 Database Schema
-- Target: MySQL 8.0+ (InnoDB, utf8mb4)

CREATE DATABASE IF NOT EXISTS msmepulse
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE msmepulse;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS password_reset_tokens;
DROP TABLE IF EXISTS messages;
DROP TABLE IF EXISTS stock_movements;
DROP TABLE IF EXISTS expenses;
DROP TABLE IF EXISTS purchase_items;
DROP TABLE IF EXISTS purchases;
DROP TABLE IF EXISTS sale_items;
DROP TABLE IF EXISTS sales;
DROP TABLE IF EXISTS suppliers;
DROP TABLE IF EXISTS products;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS businesses;
SET FOREIGN_KEY_CHECKS = 1;

-- 1. Businesses
CREATE TABLE businesses (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(150) NOT NULL,
  business_type VARCHAR(60),
  address VARCHAR(255),
  phone VARCHAR(20),
  email VARCHAR(150),
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_businesses_status CHECK (status IN ('ACTIVE', 'SUSPENDED', 'INACTIVE'))
) ENGINE=InnoDB;

-- 2. Users
CREATE TABLE users (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  business_id BIGINT NOT NULL,
  full_name VARCHAR(120) NOT NULL,
  email VARCHAR(190) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  mobile VARCHAR(20),
  role VARCHAR(20) NOT NULL DEFAULT 'OWNER',
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_users_email UNIQUE (email),
  CONSTRAINT chk_users_role CHECK (role IN ('OWNER', 'ADMIN')),
  CONSTRAINT chk_users_status CHECK (status IN ('ACTIVE', 'SUSPENDED', 'INACTIVE')),
  CONSTRAINT fk_users_business FOREIGN KEY (business_id)
    REFERENCES businesses(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE INDEX idx_users_business ON users (business_id, role, status);

-- 3. Categories
CREATE TABLE categories (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  business_id BIGINT NOT NULL,
  name VARCHAR(100) NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT uq_categories_business_name UNIQUE (business_id, name),
  CONSTRAINT fk_categories_business FOREIGN KEY (business_id)
    REFERENCES businesses(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 4. Products
CREATE TABLE products (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  business_id BIGINT NOT NULL,
  category_id BIGINT NULL,
  name VARCHAR(150) NOT NULL,
  sku VARCHAR(80) NOT NULL,
  description VARCHAR(500),
  purchase_price DECIMAL(12,2) NOT NULL,
  selling_price DECIMAL(12,2) NOT NULL,
  stock_quantity INT NOT NULL DEFAULT 0,
  minimum_stock INT NOT NULL DEFAULT 0,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_product_sku UNIQUE (business_id, sku),
  CONSTRAINT chk_product_prices CHECK (purchase_price >= 0 AND selling_price >= 0),
  CONSTRAINT chk_product_stock CHECK (stock_quantity >= 0 AND minimum_stock >= 0),
  CONSTRAINT fk_products_business FOREIGN KEY (business_id)
    REFERENCES businesses(id) ON DELETE RESTRICT,
  CONSTRAINT fk_products_category FOREIGN KEY (category_id)
    REFERENCES categories(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE INDEX idx_products_business_active_name ON products (business_id, active, name);
CREATE INDEX idx_products_business_sku ON products (business_id, sku);

-- 5. Suppliers
CREATE TABLE suppliers (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  business_id BIGINT NOT NULL,
  name VARCHAR(150) NOT NULL,
  contact_person VARCHAR(120),
  email VARCHAR(190),
  phone VARCHAR(20),
  address VARCHAR(255),
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_suppliers_business FOREIGN KEY (business_id)
    REFERENCES businesses(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE INDEX idx_suppliers_business_active_name ON suppliers (business_id, active, name);

-- 6. Sales
CREATE TABLE sales (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  business_id BIGINT NOT NULL,
  sale_number VARCHAR(40) NOT NULL,
  sale_date DATETIME NOT NULL,
  subtotal DECIMAL(14,2) NOT NULL,
  total_amount DECIMAL(14,2) NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
  created_by BIGINT NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_sales_number UNIQUE (business_id, sale_number),
  CONSTRAINT chk_sales_amounts CHECK (subtotal >= 0 AND total_amount >= 0),
  CONSTRAINT chk_sales_status CHECK (status IN ('COMPLETED', 'VOID')),
  CONSTRAINT fk_sales_business FOREIGN KEY (business_id)
    REFERENCES businesses(id) ON DELETE RESTRICT,
  CONSTRAINT fk_sales_created_by FOREIGN KEY (created_by)
    REFERENCES users(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE INDEX idx_sales_business_date ON sales (business_id, sale_date);

-- 7. Sale Items
CREATE TABLE sale_items (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  business_id BIGINT NOT NULL,
  sale_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  quantity INT NOT NULL,
  unit_price DECIMAL(12,2) NOT NULL,
  unit_cost_snapshot DECIMAL(12,2) NOT NULL,
  line_total DECIMAL(14,2) NOT NULL,
  CONSTRAINT chk_sale_items_qty CHECK (quantity > 0),
  CONSTRAINT chk_sale_items_amounts CHECK (unit_price >= 0 AND unit_cost_snapshot >= 0 AND line_total >= 0),
  CONSTRAINT fk_sale_items_business FOREIGN KEY (business_id)
    REFERENCES businesses(id) ON DELETE RESTRICT,
  CONSTRAINT fk_sale_items_sale FOREIGN KEY (sale_id)
    REFERENCES sales(id) ON DELETE RESTRICT,
  CONSTRAINT fk_sale_items_product FOREIGN KEY (product_id)
    REFERENCES products(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE INDEX idx_sale_items_business_sale ON sale_items (business_id, sale_id);
CREATE INDEX idx_sale_items_business_product ON sale_items (business_id, product_id);

-- 8. Purchases
CREATE TABLE purchases (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  business_id BIGINT NOT NULL,
  supplier_id BIGINT NOT NULL,
  purchase_number VARCHAR(40) NOT NULL,
  purchase_date DATETIME NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
  total_amount DECIMAL(14,2) NOT NULL,
  created_by BIGINT NOT NULL,
  received_at DATETIME NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_purchases_number UNIQUE (business_id, purchase_number),
  CONSTRAINT chk_purchases_amount CHECK (total_amount >= 0),
  CONSTRAINT chk_purchases_status CHECK (status IN ('DRAFT', 'RECEIVED', 'CANCELLED')),
  CONSTRAINT fk_purchases_business FOREIGN KEY (business_id)
    REFERENCES businesses(id) ON DELETE RESTRICT,
  CONSTRAINT fk_purchases_supplier FOREIGN KEY (supplier_id)
    REFERENCES suppliers(id) ON DELETE RESTRICT,
  CONSTRAINT fk_purchases_created_by FOREIGN KEY (created_by)
    REFERENCES users(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE INDEX idx_purchases_business_date ON purchases (business_id, purchase_date);
CREATE INDEX idx_purchases_business_supplier ON purchases (business_id, supplier_id);

-- 9. Purchase Items
CREATE TABLE purchase_items (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  business_id BIGINT NOT NULL,
  purchase_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  quantity INT NOT NULL,
  unit_cost DECIMAL(12,2) NOT NULL,
  line_total DECIMAL(14,2) NOT NULL,
  CONSTRAINT chk_purchase_items_qty CHECK (quantity > 0),
  CONSTRAINT chk_purchase_items_amounts CHECK (unit_cost >= 0 AND line_total >= 0),
  CONSTRAINT fk_purchase_items_business FOREIGN KEY (business_id)
    REFERENCES businesses(id) ON DELETE RESTRICT,
  CONSTRAINT fk_purchase_items_purchase FOREIGN KEY (purchase_id)
    REFERENCES purchases(id) ON DELETE RESTRICT,
  CONSTRAINT fk_purchase_items_product FOREIGN KEY (product_id)
    REFERENCES products(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE INDEX idx_purchase_items_business_purchase ON purchase_items (business_id, purchase_id);
CREATE INDEX idx_purchase_items_business_product ON purchase_items (business_id, product_id);

-- 10. Expenses
CREATE TABLE expenses (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  business_id BIGINT NOT NULL,
  category VARCHAR(60) NOT NULL,
  amount DECIMAL(12,2) NOT NULL,
  expense_date DATE NOT NULL,
  description VARCHAR(500),
  created_by BIGINT NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_expenses_amount CHECK (amount > 0),
  CONSTRAINT fk_expenses_business FOREIGN KEY (business_id)
    REFERENCES businesses(id) ON DELETE RESTRICT,
  CONSTRAINT fk_expenses_created_by FOREIGN KEY (created_by)
    REFERENCES users(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE INDEX idx_expenses_business_date ON expenses (business_id, expense_date);
CREATE INDEX idx_expenses_business_category ON expenses (business_id, category);

-- 11. Stock Movements
CREATE TABLE stock_movements (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  business_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  movement_type VARCHAR(30) NOT NULL,
  quantity_change INT NOT NULL,
  reference_type VARCHAR(30) NOT NULL,
  reference_id BIGINT NULL,
  note VARCHAR(255),
  created_by BIGINT NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_stock_movements_type CHECK (movement_type IN ('OPENING', 'SALE', 'PURCHASE_RECEIPT', 'ADJUSTMENT')),
  CONSTRAINT fk_stock_movements_business FOREIGN KEY (business_id)
    REFERENCES businesses(id) ON DELETE RESTRICT,
  CONSTRAINT fk_stock_movements_product FOREIGN KEY (product_id)
    REFERENCES products(id) ON DELETE RESTRICT,
  CONSTRAINT fk_stock_movements_created_by FOREIGN KEY (created_by)
    REFERENCES users(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE INDEX idx_stock_movements_business_product_created ON stock_movements (business_id, product_id, created_at);

-- 12. Business <-> Admin Communication Messages (with SMTP & IMAP reply sync)
CREATE TABLE messages (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  business_id BIGINT NOT NULL,
  sender_user_id BIGINT NOT NULL,
  sender_role VARCHAR(20) NOT NULL,
  recipient_email VARCHAR(190) NOT NULL,
  subject VARCHAR(180) NOT NULL,
  body TEXT NOT NULL,
  email_status VARCHAR(20) NOT NULL DEFAULT 'DISABLED',
  email_error VARCHAR(255) NULL,
  internet_message_id VARCHAR(255) NULL,
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_messages_internet_id UNIQUE (internet_message_id),
  CONSTRAINT chk_messages_sender_role CHECK (sender_role IN ('OWNER', 'ADMIN')),
  CONSTRAINT chk_messages_email_status CHECK (email_status IN ('SENT', 'FAILED', 'DISABLED', 'RECEIVED')),
  CONSTRAINT fk_messages_business FOREIGN KEY (business_id)
    REFERENCES businesses(id) ON DELETE RESTRICT,
  CONSTRAINT fk_messages_sender FOREIGN KEY (sender_user_id)
    REFERENCES users(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE INDEX idx_messages_business_created ON messages (business_id, created_at DESC);
CREATE INDEX idx_messages_read_role ON messages (business_id, sender_role, is_read);

-- 13. Password Reset Tokens (SHA-256 hashed, single-use, time-limited)
CREATE TABLE password_reset_tokens (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  token_hash CHAR(64) NOT NULL,
  expires_at TIMESTAMP NOT NULL,
  used_at TIMESTAMP NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_password_reset_token_hash UNIQUE (token_hash),
  CONSTRAINT fk_password_reset_user FOREIGN KEY (user_id)
    REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE INDEX idx_password_reset_user_active ON password_reset_tokens (user_id, used_at, expires_at);
