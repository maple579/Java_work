-- CampusDelivery 演示数据
-- 所有演示账号密码均为 123456（PBKDF2-HMAC-SHA256，独立随机盐，迭代 120000 次）。
-- 执行顺序：01_schema.sql → 02_seed.sql
-- 演示库初始状态包含一笔已完成历史订单，用于核对 D06 商家统计和 D11 骑手收入：
--   student01 余额 79.00；rider01 余额 3.00；番茄牛腩饭库存 9。
-- 建议连接时加 --default-character-set=utf8mb4；脚本内也会先执行 SET NAMES utf8mb4。

SET NAMES utf8mb4;

USE campus_delivery;

INSERT INTO map_nodes (id, name, x, y) VALUES
    (1, '学生宿舍1号楼', 150, 480),
    (2, '学生宿舍2号楼', 150, 380),
    (3, '图书馆', 360, 260),
    (4, '第一食堂', 520, 300),
    (5, '第二食堂', 660, 420),
    (6, '教学楼A', 360, 120),
    (7, '教学楼B', 520, 120),
    (8, '体育馆', 780, 180),
    (9, '北门', 450, 40),
    (10, '南门', 450, 560);

INSERT INTO map_edges (start_node_id, end_node_id, distance_meters) VALUES
    (1, 2, 100),
    (2, 3, 220),
    (3, 4, 180),
    (4, 5, 160),
    (5, 10, 180),
    (1, 10, 160),
    (2, 10, 240),
    (3, 6, 160),
    (4, 6, 220),
    (4, 7, 190),
    (6, 7, 160),
    (7, 8, 190),
    (5, 8, 150),
    (7, 9, 120),
    (8, 9, 170),
    (9, 6, 130),
    (3, 7, 210),
    (4, 8, 260);

INSERT INTO users (id, username, password_hash, salt, role, status, balance) VALUES
    (1, 'student01', 'ysoEnkxoCkzVZ0YTerR9kGJQ5p4mGJtsBzWRTQP1BMo=', 'RF6ADFLnIfA8eqgCeA64Rg==', 'STUDENT', 'ENABLED', 79.00),
    (2, 'merchant01', 'O15ZuzMKLT6KjajOB9twE6h4KwaDIdnDBBVWAGcJ8/g=', 'ZejOR58OKQaf0rvOg5lbOw==', 'MERCHANT', 'ENABLED', 0.00),
    (3, 'rider01', '5UK/qHY6jaN/v+h9bOzkqGtx4u5EsZQh04fXIZJmPNQ=', 'g03IIdnsLRkhuSiGTDRuEw==', 'RIDER', 'ENABLED', 3.00),
    (4, 'rider02', 'NGwSqRPNdBhEFaDEMmnMeYWit+BK5gJW6WmAyKxuczY=', 'ik4sKHcMad9N6vV1sfCOyQ==', 'RIDER', 'ENABLED', 0.00),
    (5, 'admin01', 'Fm5WmYYeBLhFGi5gE8zutGE+yyAkV2UbOPzSlYCanYE=', 'rAe6BJJGqq89GsMx6F3Gpg==', 'ADMIN', 'ENABLED', 0.00);

INSERT INTO merchants (id, user_id, shop_name, pickup_node_id, is_open, description) VALUES
    (1, 2, '第一食堂·明厨小馆', 4, 1, '校园演示店铺，取餐点在第一食堂');

INSERT INTO riders (id, user_id, online) VALUES
    (1, 3, 0),
    (2, 4, 0);

INSERT INTO categories (id, merchant_id, name, sort_order) VALUES
    (1, 1, '主食', 1),
    (2, 1, '饮品', 2),
    (3, 1, '小吃', 3);

INSERT INTO products (id, merchant_id, category_id, name, price, stock, image_path, description, on_sale) VALUES
    (1, 1, 1, '番茄牛腩饭', 18.00, 9, NULL, '酸甜番茄配软烂牛腩', 1),
    (2, 1, 1, '照烧鸡腿饭', 15.00, 12, NULL, '照烧汁鸡腿配时蔬', 1),
    (3, 1, 2, '鲜榨柠檬茶', 6.00, 20, NULL, '现做冰柠檬茶', 1),
    (4, 1, 3, '手抓饼', 8.00, 5, NULL, '外酥里嫩，加蛋加肠', 1),
    (5, 1, 1, '香辣排骨饭', 20.00, 0, NULL, '库存为 0，用于演示缺货', 1);

INSERT INTO addresses (id, user_id, contact_name, phone, node_id, detail, is_default) VALUES
    (1, 1, '张同学', '13800000001', 1, '学生宿舍1号楼 301', 1),
    (2, 1, '张同学', '13800000001', 3, '图书馆东门', 0);

-- 一笔已完成的历史订单，用于 D06 统计与 D11 收入核对
INSERT INTO orders (id, order_no, student_id, merchant_id, rider_id,
                    address_contact, address_phone, address_detail, address_node_id,
                    goods_amount, delivery_fee, total_amount, status,
                    created_at, paid_at, accepted_at, prepared_at, delivered_at, completed_at) VALUES
    (1, 'CD202612160001', 1, 1, 1,
     '张同学', '13800000001', '学生宿舍1号楼 301', 1,
     18.00, 3.00, 21.00, 'COMPLETED',
     '2026-12-16 12:00:00', '2026-12-16 12:01:00', '2026-12-16 12:02:00',
     '2026-12-16 12:10:00', '2026-12-16 12:35:00', '2026-12-16 12:40:00');

INSERT INTO order_items (order_id, product_id, product_name, unit_price, quantity, subtotal) VALUES
    (1, 1, '番茄牛腩饭', 18.00, 1, 18.00);

INSERT INTO delivery_records (order_id, rider_id, claimed_at, picked_up_at, delivered_at, delivery_fee) VALUES
    (1, 1, '2026-12-16 12:12:00', '2026-12-16 12:20:00', '2026-12-16 12:35:00', 3.00);

INSERT INTO wallet_transactions (user_id, order_id, biz_type, amount, balance_after, created_at) VALUES
    (1, 1, 'PAY', 21.00, 79.00, '2026-12-16 12:01:00'),
    (3, 1, 'RIDER_INCOME', 3.00, 3.00, '2026-12-16 12:40:00');
