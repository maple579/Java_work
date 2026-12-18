-- CampusDelivery 数据库结构（MySQL 8.0）
-- 用法（PowerShell，项目根目录）：
--   Get-Content .\sql\01_schema.sql -Raw | & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -uroot -p --default-character-set=utf8mb4
-- 注意：本脚本会删除并重建 15 张业务表，请勿在正式数据上执行。

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS campus_delivery
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE campus_delivery;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS operation_logs;
DROP TABLE IF EXISTS wallet_transactions;
DROP TABLE IF EXISTS reviews;
DROP TABLE IF EXISTS delivery_records;
DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS cart_items;
DROP TABLE IF EXISTS addresses;
DROP TABLE IF EXISTS products;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS riders;
DROP TABLE IF EXISTS merchants;
DROP TABLE IF EXISTS map_edges;
DROP TABLE IF EXISTS map_nodes;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;

-- 01 用户
CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    salt VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
    balance DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_username (username),
    KEY idx_users_role (role),
    CONSTRAINT chk_users_balance CHECK (balance >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 02 地图节点
CREATE TABLE map_nodes (
    id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    x DOUBLE NOT NULL,
    y DOUBLE NOT NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 03 地图道路
CREATE TABLE map_edges (
    id BIGINT NOT NULL AUTO_INCREMENT,
    start_node_id BIGINT NOT NULL,
    end_node_id BIGINT NOT NULL,
    distance_meters DOUBLE NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_map_edges_pair (start_node_id, end_node_id),
    KEY idx_map_edges_end (end_node_id),
    CONSTRAINT fk_map_edges_start FOREIGN KEY (start_node_id) REFERENCES map_nodes (id),
    CONSTRAINT fk_map_edges_end FOREIGN KEY (end_node_id) REFERENCES map_nodes (id),
    CONSTRAINT chk_map_edges_distance CHECK (distance_meters >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 04 商家
CREATE TABLE merchants (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    shop_name VARCHAR(100) NOT NULL,
    pickup_node_id BIGINT NOT NULL,
    is_open TINYINT(1) NOT NULL DEFAULT 1,
    description VARCHAR(255) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_merchants_user (user_id),
    KEY idx_merchants_pickup_node (pickup_node_id),
    CONSTRAINT fk_merchants_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_merchants_pickup_node FOREIGN KEY (pickup_node_id) REFERENCES map_nodes (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 05 骑手
CREATE TABLE riders (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    online TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_riders_user (user_id),
    CONSTRAINT fk_riders_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 06 商品分类
CREATE TABLE categories (
    id BIGINT NOT NULL AUTO_INCREMENT,
    merchant_id BIGINT NOT NULL,
    name VARCHAR(50) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_categories_merchant_name (merchant_id, name),
    CONSTRAINT fk_categories_merchant FOREIGN KEY (merchant_id) REFERENCES merchants (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 07 商品
CREATE TABLE products (
    id BIGINT NOT NULL AUTO_INCREMENT,
    merchant_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    stock INT NOT NULL DEFAULT 0,
    image_path VARCHAR(500) NULL,
    description VARCHAR(500) NULL,
    on_sale TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_products_merchant (merchant_id),
    KEY idx_products_category (category_id),
    CONSTRAINT fk_products_merchant FOREIGN KEY (merchant_id) REFERENCES merchants (id),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (id),
    CONSTRAINT chk_products_price CHECK (price >= 0),
    CONSTRAINT chk_products_stock CHECK (stock >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 08 收货地址
CREATE TABLE addresses (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    contact_name VARCHAR(50) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    node_id BIGINT NOT NULL,
    detail VARCHAR(255) NOT NULL,
    is_default TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_addresses_user (user_id),
    KEY idx_addresses_node (node_id),
    CONSTRAINT fk_addresses_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_addresses_node FOREIGN KEY (node_id) REFERENCES map_nodes (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 09 购物车
CREATE TABLE cart_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_cart_user_product (user_id, product_id),
    CONSTRAINT fk_cart_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_cart_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE,
    CONSTRAINT chk_cart_quantity CHECK (quantity > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 10 订单
CREATE TABLE orders (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_no VARCHAR(32) NOT NULL,
    student_id BIGINT NOT NULL,
    merchant_id BIGINT NOT NULL,
    rider_id BIGINT NULL,
    address_contact VARCHAR(50) NOT NULL,
    address_phone VARCHAR(30) NOT NULL,
    address_detail VARCHAR(255) NOT NULL,
    address_node_id BIGINT NOT NULL,
    goods_amount DECIMAL(12, 2) NOT NULL,
    delivery_fee DECIMAL(12, 2) NOT NULL,
    total_amount DECIMAL(12, 2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    paid_at DATETIME NULL,
    accepted_at DATETIME NULL,
    prepared_at DATETIME NULL,
    delivered_at DATETIME NULL,
    completed_at DATETIME NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_orders_no (order_no),
    KEY idx_orders_student (student_id),
    KEY idx_orders_merchant (merchant_id),
    KEY idx_orders_rider (rider_id),
    KEY idx_orders_status (status),
    KEY idx_orders_created (created_at),
    CONSTRAINT fk_orders_student FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT fk_orders_merchant FOREIGN KEY (merchant_id) REFERENCES merchants (id),
    CONSTRAINT fk_orders_rider FOREIGN KEY (rider_id) REFERENCES riders (id),
    CONSTRAINT fk_orders_node FOREIGN KEY (address_node_id) REFERENCES map_nodes (id),
    CONSTRAINT chk_orders_amount CHECK (goods_amount >= 0 AND delivery_fee >= 0 AND total_amount >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 11 订单明细（保留商品名称和成交单价快照）
CREATE TABLE order_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    product_id BIGINT NULL,
    product_name VARCHAR(100) NOT NULL,
    unit_price DECIMAL(10, 2) NOT NULL,
    quantity INT NOT NULL,
    subtotal DECIMAL(12, 2) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_order_items_order (order_id),
    KEY idx_order_items_product (product_id),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE,
    CONSTRAINT fk_order_items_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE SET NULL,
    CONSTRAINT chk_order_items_quantity CHECK (quantity > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 12 配送记录（每单一条有效记录）
CREATE TABLE delivery_records (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    rider_id BIGINT NOT NULL,
    claimed_at DATETIME NOT NULL,
    picked_up_at DATETIME NULL,
    delivered_at DATETIME NULL,
    delivery_fee DECIMAL(12, 2) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_delivery_order (order_id),
    KEY idx_delivery_rider (rider_id),
    CONSTRAINT fk_delivery_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE,
    CONSTRAINT fk_delivery_rider FOREIGN KEY (rider_id) REFERENCES riders (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 13 评价
CREATE TABLE reviews (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    target VARCHAR(20) NOT NULL,
    rating INT NOT NULL,
    content VARCHAR(500) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_reviews_order_target (order_id, target),
    CONSTRAINT fk_reviews_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE,
    CONSTRAINT fk_reviews_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT chk_reviews_rating CHECK (rating BETWEEN 1 AND 5)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 14 钱包流水（订单 + 业务类型唯一，防重复支付/退款/入账）
CREATE TABLE wallet_transactions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    order_id BIGINT NULL,
    biz_type VARCHAR(30) NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    balance_after DECIMAL(12, 2) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_wallet_order_biz (order_id, biz_type),
    KEY idx_wallet_user (user_id),
    CONSTRAINT fk_wallet_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_wallet_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT chk_wallet_amount CHECK (amount > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 15 操作日志
CREATE TABLE operation_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NULL,
    username VARCHAR(50) NULL,
    action VARCHAR(50) NOT NULL,
    target_type VARCHAR(30) NULL,
    target_id VARCHAR(64) NULL,
    result VARCHAR(20) NOT NULL,
    detail VARCHAR(500) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_logs_created (created_at),
    KEY idx_logs_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
