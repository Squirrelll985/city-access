-- 未在 Navicat 里选中库时会出现 1046 No database selected，先建库并切换
CREATE DATABASE IF NOT EXISTS campus_trade CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE campus_trade;

-- 用户表（MySQL 中 user 为保留相关名，使用反引号）
CREATE TABLE IF NOT EXISTS `user` (
    user_id   VARCHAR(16)  NOT NULL PRIMARY KEY,
    user_name VARCHAR(64)  NOT NULL,
    phone     VARCHAR(32)  NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS item (
    item_id   VARCHAR(16)     NOT NULL PRIMARY KEY,
    item_name VARCHAR(128)    NOT NULL,
    category  VARCHAR(64)     NOT NULL,
    price     DECIMAL(12, 2)  NOT NULL,
    status    TINYINT         NOT NULL COMMENT '0未售出 1已售出',
    seller_id VARCHAR(16)     NOT NULL,
    CONSTRAINT fk_item_seller FOREIGN KEY (seller_id) REFERENCES `user` (user_id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS orders (
    order_id   VARCHAR(16) NOT NULL PRIMARY KEY,
    item_id    VARCHAR(16) NOT NULL,
    buyer_id   VARCHAR(16) NOT NULL,
    order_date DATE        NOT NULL,
    CONSTRAINT uk_orders_item UNIQUE (item_id),
    CONSTRAINT fk_orders_item FOREIGN KEY (item_id) REFERENCES item (item_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_orders_buyer FOREIGN KEY (buyer_id) REFERENCES `user` (user_id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 初始数据
INSERT INTO `user` (user_id, user_name, phone) VALUES
    ('u001', 'ZhangSan', '00000000001'),
    ('u002', 'LiSi', '00000000002'),
    ('u003', 'WangWu', '00000000003'),
    ('u004', 'ZhaoLiu', '00000000004');

INSERT INTO item (item_id, item_name, category, price, status, seller_id) VALUES
    ('i001', 'CalculusBook', 'Book', 20.00, 0, 'u001'),
    ('i002', 'DeskLamp', 'DailyGoods', 35.00, 1, 'u002'),
    ('i003', 'Microcontroller', 'Electronics', 80.00, 0, 'u001'),
    ('i004', 'Chair', 'Furniture', 50.00, 1, 'u003'),
    ('i005', 'WaterBottle', 'DailyGoods', 15.00, 0, 'u004');

INSERT INTO orders (order_id, item_id, buyer_id, order_date) VALUES
    ('o001', 'i002', 'u001', '2024-05-01'),
    ('o002', 'i004', 'u002', '2024-05-03');

-- 视图：已售商品（商品名 + 买家 ID）
CREATE OR REPLACE VIEW v_sold_items AS
SELECT i.item_name AS item_name, o.buyer_id AS buyer_id
FROM item i
         INNER JOIN orders o ON i.item_id = o.item_id;

-- 视图：未售商品
CREATE OR REPLACE VIEW v_unsold_items AS
SELECT i.item_id,
       i.item_name,
       i.category,
       i.price,
       i.status,
       i.seller_id
FROM item i
WHERE i.status = 0;
