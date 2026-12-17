-- 校园外卖 · 建表脚本（契约文件，修改需全组同意）
-- 会删除并重建 campus_delivery 库。执行后再执行 data.sql。
-- 用法：mysql -u root -p --default-character-set=utf8mb4 -e "source sql/schema.sql; source sql/data.sql"

DROP DATABASE IF EXISTS campus_delivery;
CREATE DATABASE campus_delivery DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE campus_delivery;

-- DB01 用户：四种角色共用一张表
CREATE TABLE users (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    username      VARCHAR(32)   NOT NULL UNIQUE,
    password_hash CHAR(64)      NOT NULL COMMENT 'SHA-256 十六进制小写',
    display_name  VARCHAR(32)   NOT NULL,
    role          VARCHAR(16)   NOT NULL COMMENT 'STUDENT / MERCHANT / RIDER / ADMIN',
    balance       DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '虚拟余额',
    enabled       TINYINT(1)    NOT NULL DEFAULT 1,
    CONSTRAINT chk_users_balance CHECK (balance >= 0)
);

-- DB07 地图节点
CREATE TABLE map_nodes (
    id   INT PRIMARY KEY,
    name VARCHAR(32) NOT NULL,
    x    DOUBLE      NOT NULL COMMENT '画布坐标，范围 0~800',
    y    DOUBLE      NOT NULL COMMENT '画布坐标，范围 0~650'
);

-- DB08 地图道路（双向通行，每条路只存一次）
CREATE TABLE map_edges (
    id        INT PRIMARY KEY AUTO_INCREMENT,
    from_node INT NOT NULL,
    to_node   INT NOT NULL,
    length    INT NOT NULL COMMENT '米',
    CONSTRAINT fk_edges_from FOREIGN KEY (from_node) REFERENCES map_nodes (id),
    CONSTRAINT fk_edges_to   FOREIGN KEY (to_node)   REFERENCES map_nodes (id),
    CONSTRAINT uk_edges UNIQUE (from_node, to_node),
    CONSTRAINT chk_edges_length CHECK (length >= 0)
);

-- DB02 店铺：一个商家账号一个店铺
CREATE TABLE shops (
    id             BIGINT PRIMARY KEY AUTO_INCREMENT,
    owner_id       BIGINT      NOT NULL UNIQUE,
    name           VARCHAR(64) NOT NULL,
    pickup_node_id INT         NOT NULL COMMENT '取餐点',
    CONSTRAINT fk_shops_owner FOREIGN KEY (owner_id) REFERENCES users (id),
    CONSTRAINT fk_shops_node  FOREIGN KEY (pickup_node_id) REFERENCES map_nodes (id)
);

-- DB03 商品：不删除，只上下架
CREATE TABLE products (
    id         BIGINT PRIMARY KEY AUTO_INCREMENT,
    shop_id    BIGINT        NOT NULL,
    name       VARCHAR(64)   NOT NULL,
    price      DECIMAL(10,2) NOT NULL,
    stock      INT           NOT NULL,
    on_sale    TINYINT(1)    NOT NULL DEFAULT 1,
    image_file VARCHAR(128)  NULL COMMENT 'images 目录下的文件名',
    CONSTRAINT fk_products_shop FOREIGN KEY (shop_id) REFERENCES shops (id),
    CONSTRAINT chk_products_price CHECK (price >= 0),
    CONSTRAINT chk_products_stock CHECK (stock >= 0)
);

-- DB04 订单：status 存 OrderStatus 枚举名
CREATE TABLE orders (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no     VARCHAR(32)   NOT NULL UNIQUE,
    student_id   BIGINT        NOT NULL,
    shop_id      BIGINT        NOT NULL,
    rider_id     BIGINT        NULL COMMENT '抢单前为 NULL',
    dest_node_id INT           NOT NULL COMMENT '收货地点',
    total_amount DECIMAL(10,2) NOT NULL,
    status       VARCHAR(20)   NOT NULL,
    created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_orders_student FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT fk_orders_shop    FOREIGN KEY (shop_id) REFERENCES shops (id),
    CONSTRAINT fk_orders_rider   FOREIGN KEY (rider_id) REFERENCES users (id),
    CONSTRAINT fk_orders_dest    FOREIGN KEY (dest_node_id) REFERENCES map_nodes (id),
    INDEX idx_orders_status (status)
);

-- DB05 订单明细：商品名和单价是下单时的快照
CREATE TABLE order_items (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id     BIGINT        NOT NULL,
    product_id   BIGINT        NOT NULL,
    product_name VARCHAR(64)   NOT NULL,
    unit_price   DECIMAL(10,2) NOT NULL,
    quantity     INT           NOT NULL,
    CONSTRAINT fk_items_order   FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_items_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT chk_items_quantity CHECK (quantity > 0)
);

-- DB06 配送记录：一个订单最多一条
CREATE TABLE delivery_records (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id     BIGINT   NOT NULL UNIQUE,
    rider_id     BIGINT   NOT NULL,
    claimed_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    delivered_at DATETIME NULL,
    CONSTRAINT fk_delivery_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_delivery_rider FOREIGN KEY (rider_id) REFERENCES users (id)
);
