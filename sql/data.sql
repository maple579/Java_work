-- 校园外卖 · 演示数据（负责人 B）。在 schema.sql 之后执行。
-- 所有账号密码都是 123456（SHA-256 见下）。

USE campus_delivery;

INSERT INTO users (id, username, password_hash, display_name, role, balance) VALUES
(1, 'student01',  '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', '张同学',       'STUDENT',  100.00),
(2, 'merchant01', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', '第一食堂档口', 'MERCHANT', 0),
(3, 'rider01',    '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', '骑手小李',     'RIDER',    0),
(4, 'rider02',    '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', '骑手小王',     'RIDER',    0),
(5, 'admin01',    '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', '管理员',       'ADMIN',    0);

-- 珠海校区地图开始。已有演示库只执行本段到 COMMIT，无需重建库。
-- 与 MapMock 一致。2 号仍是店铺取餐点。12 号模拟封路，不代表校门实际状态。
-- 坐标仅供绘图，长度为考虑道路绕行后的估算米数。
USE campus_delivery;
START TRANSACTION;
INSERT INTO map_nodes (id, name, x, y) VALUES
(1, '北门', 711, 203),
(2, '荔园食堂', 279, 284),
(3, '图书馆', 318, 497),
(4, '教学楼', 204, 398),
(5, '多功能体育馆', 86, 524),
(6, '榕园食堂', 559, 113),
(7, '岁月湖餐厅', 501, 246),
(8, '榕园宿舍区', 386, 78),
(9, '荔园宿舍区', 222, 167),
(10, '软件工程学院', 430, 361),
(11, '南门', 524, 588),
(12, '华厦门', 105, 83)
ON DUPLICATE KEY UPDATE name = VALUES(name), x = VALUES(x), y = VALUES(y);

-- 仅移除上一版演示路网中不再使用的连接，保留节点及其订单引用。
DELETE FROM map_edges WHERE (from_node, to_node) IN
    ((1,2), (1,3), (1,4), (2,3), (2,6), (3,7), (7,5),
     (7,9), (5,10), (9,10), (9,11));

INSERT INTO map_edges (from_node, to_node, length) VALUES
(1, 6, 420), (1, 7, 510), (2, 4, 330), (2, 7, 510),
(2, 9, 290), (2, 10, 410), (3, 4, 320), (3, 5, 540),
(3, 11, 550), (4, 5, 420), (4, 10, 530), (6, 7, 360),
(6, 8, 380), (7, 10, 300), (8, 9, 490), (10, 11, 650)
ON DUPLICATE KEY UPDATE length = VALUES(length);
COMMIT;
-- 珠海校区地图结束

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
