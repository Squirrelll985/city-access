ALTER TABLE item
    ADD COLUMN image_url VARCHAR(512) NULL COMMENT '商品图片 URL，如 /uploads/items/xxx.jpg' AFTER status;

CREATE OR REPLACE VIEW v_unsold_items AS
SELECT i.item_id,
       i.item_name,
       i.category,
       i.price,
       i.status,
       i.image_url,
       i.seller_id
FROM item i
WHERE i.status = 0;
