-- H2 内存测试库结构（MySQL 模式），只用于服务端自动化测试
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    salt VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
    balance DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE map_nodes (
    id BIGINT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    x DOUBLE NOT NULL,
    y DOUBLE NOT NULL
);

CREATE TABLE map_edges (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    start_node_id BIGINT NOT NULL,
    end_node_id BIGINT NOT NULL,
    distance_meters DOUBLE NOT NULL,
    CONSTRAINT uk_map_edges_pair UNIQUE (start_node_id, end_node_id),
    CONSTRAINT fk_map_edges_start FOREIGN KEY (start_node_id) REFERENCES map_nodes (id),
    CONSTRAINT fk_map_edges_end FOREIGN KEY (end_node_id) REFERENCES map_nodes (id)
);

CREATE TABLE merchants (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    shop_name VARCHAR(100) NOT NULL,
    pickup_node_id BIGINT NOT NULL,
    is_open BOOLEAN NOT NULL DEFAULT TRUE,
    description VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_merchants_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_merchants_node FOREIGN KEY (pickup_node_id) REFERENCES map_nodes (id)
);

CREATE TABLE riders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    online BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_riders_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    merchant_id BIGINT NOT NULL,
    name VARCHAR(50) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    CONSTRAINT uk_categories_merchant_name UNIQUE (merchant_id, name),
    CONSTRAINT fk_categories_merchant FOREIGN KEY (merchant_id) REFERENCES merchants (id)
);

CREATE TABLE products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    merchant_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    stock INT NOT NULL DEFAULT 0,
    image_path VARCHAR(500),
    description VARCHAR(500),
    on_sale BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_products_merchant FOREIGN KEY (merchant_id) REFERENCES merchants (id),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (id)
);

CREATE TABLE addresses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    contact_name VARCHAR(50) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    node_id BIGINT NOT NULL,
    detail VARCHAR(255) NOT NULL,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_addresses_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_addresses_node FOREIGN KEY (node_id) REFERENCES map_nodes (id)
);

CREATE TABLE orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(32) NOT NULL UNIQUE,
    student_id BIGINT NOT NULL,
    merchant_id BIGINT NOT NULL,
    rider_id BIGINT,
    address_contact VARCHAR(50) NOT NULL,
    address_phone VARCHAR(30) NOT NULL,
    address_detail VARCHAR(255) NOT NULL,
    address_node_id BIGINT NOT NULL,
    goods_amount DECIMAL(12, 2) NOT NULL,
    delivery_fee DECIMAL(12, 2) NOT NULL,
    total_amount DECIMAL(12, 2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    paid_at DATETIME,
    accepted_at DATETIME,
    prepared_at DATETIME,
    delivered_at DATETIME,
    completed_at DATETIME,
    CONSTRAINT fk_orders_student FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT fk_orders_merchant FOREIGN KEY (merchant_id) REFERENCES merchants (id),
    CONSTRAINT fk_orders_rider FOREIGN KEY (rider_id) REFERENCES riders (id),
    CONSTRAINT fk_orders_node FOREIGN KEY (address_node_id) REFERENCES map_nodes (id)
);

CREATE TABLE order_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id BIGINT,
    product_name VARCHAR(100) NOT NULL,
    unit_price DECIMAL(10, 2) NOT NULL,
    quantity INT NOT NULL,
    subtotal DECIMAL(12, 2) NOT NULL,
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE,
    CONSTRAINT fk_order_items_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE SET NULL
);

CREATE TABLE delivery_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL UNIQUE,
    rider_id BIGINT NOT NULL,
    claimed_at DATETIME NOT NULL,
    picked_up_at DATETIME,
    delivered_at DATETIME,
    delivery_fee DECIMAL(12, 2) NOT NULL,
    CONSTRAINT fk_delivery_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE,
    CONSTRAINT fk_delivery_rider FOREIGN KEY (rider_id) REFERENCES riders (id)
);

CREATE TABLE wallet_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    order_id BIGINT,
    biz_type VARCHAR(30) NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    balance_after DECIMAL(12, 2) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_wallet_order_biz UNIQUE (order_id, biz_type),
    CONSTRAINT fk_wallet_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_wallet_order FOREIGN KEY (order_id) REFERENCES orders (id)
);
