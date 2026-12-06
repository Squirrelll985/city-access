USE canteen;

INSERT IGNORE INTO `user` (openid, nickname, role) VALUES ('staff_dev_openid', '食堂管理', 'STAFF');

INSERT IGNORE INTO category (id, name, sort_order) VALUES
(1, '主食', 1),
(2, '荤菜', 2),
(3, '素菜', 3),
(4, '汤粥', 4)
;

INSERT IGNORE INTO dish (id, category_id, name, description, price, image_url, stock, status, nutrition_tags) VALUES
(1, 1, '米饭', '优质大米', 0.50, '', 500, 'ON_SALE', '碳水'),
(2, 1, '馒头', '手工馒头', 0.80, '', 200, 'ON_SALE', '碳水'),
(3, 2, '红烧肉', '家常口味，偏甜', 12.00, '', 80, 'ON_SALE', '高蛋白|适量油脂'),
(4, 2, '宫保鸡丁', '微辣', 10.00, '', 100, 'ON_SALE', '高蛋白'),
(5, 3, '番茄炒蛋', '酸甜开胃', 6.00, '', 120, 'ON_SALE', '维生素'),
(6, 3, '清炒西兰花', '清淡', 5.00, '', 90, 'ON_SALE', '膳食纤维'),
(7, 4, '紫菜蛋花汤', '免费续碗', 2.00, '', 150, 'ON_SALE', '少油')
;
