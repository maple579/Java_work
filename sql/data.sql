-- 校园外卖 · 演示数据（负责人 B）。在 schema.sql 之后执行。
-- 所有账号密码都是 123456（SHA-256 见下）。

USE campus_delivery;

INSERT INTO users (id, username, password_hash, display_name, role, balance) VALUES
(1, 'student01',  '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', '张同学',       'STUDENT',  100.00),
(2, 'merchant01', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', '第一食堂档口', 'MERCHANT', 0),
(3, 'rider01',    '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', '骑手小李',     'RIDER',    0),
(4, 'rider02',    '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', '骑手小王',     'RIDER',    0),
(5, 'admin01',    '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', '管理员',       'ADMIN',    0);

-- 地图与 campus-client 中 MapMock 保持一致。12 号节点没有道路，用来测试“无法到达”。
INSERT INTO map_nodes (id, name, x, y) VALUES
(1,  '北门',             400,  40),
(2,  '第一食堂',         200, 150),
(3,  '图书馆',           400, 180),
(4,  '教学楼',           600, 150),
(5,  '体育馆',           650, 330),
(6,  '第二食堂',         180, 330),
(7,  '中心广场',         400, 320),
(8,  '宿舍1栋',          150, 500),
(9,  '宿舍2栋',          350, 520),
(10, '宿舍3栋',          600, 500),
(11, '南门',             400, 610),
(12, '实验楼（施工中）', 730,  60);

INSERT INTO map_edges (from_node, to_node, length) VALUES
(1, 2, 260), (1, 3, 150), (1, 4, 260),
(2, 3, 210), (3, 4, 210), (2, 6, 190),
(3, 7, 140), (4, 5, 190), (6, 7, 220),
(7, 5, 250), (6, 8, 180), (7, 9, 210),
(5, 10, 180), (8, 9, 200), (9, 10, 250),
(9, 11, 100);

INSERT INTO shops (id, owner_id, name, pickup_node_id) VALUES
(1, 2, '第一食堂·家常小炒', 2);

-- 冰镇酸梅汤库存只有 1，用于演示“两人同时购买只有一人成功”
INSERT INTO products (id, shop_id, name, price, stock, on_sale, image_file) VALUES
(1, 1, '宫保鸡丁饭', 15.00, 20, 1, NULL),
(2, 1, '番茄炒蛋饭', 12.00, 20, 1, NULL),
(3, 1, '红烧牛肉面', 18.00, 10, 1, NULL),
(4, 1, '酸辣土豆丝',  8.00, 30, 1, NULL),
(5, 1, '冰镇酸梅汤',  4.00,  1, 1, NULL),
(6, 1, '鱼香肉丝饭', 14.00, 15, 0, NULL);
