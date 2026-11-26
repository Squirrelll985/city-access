# -*- coding: utf-8 -*-
"""应用配置：路径、密钥、分页与业务常量。"""
import os
import secrets

BASE_DIR = os.path.abspath(os.path.dirname(__file__))


class Config:
    SECRET_KEY = os.environ.get("FLOWER_SECRET_KEY") or secrets.token_hex(32)
    DATABASE = os.path.join(BASE_DIR, "database", "flower_shop.db")
    UPLOAD_FOLDER = os.path.join(BASE_DIR, "static", "uploads")
    ALLOWED_EXTENSIONS = {"png", "jpg", "jpeg", "gif", "webp"}
    MAX_CONTENT_LENGTH = 8 * 1024 * 1024

    PAGE_SIZE = 9
    ADMIN_PAGE_SIZE = 10
    FREE_SHIPPING = 199.0
    SHIPPING_FEE = 12.0
    SHOP_NAME = "花间集"
    SHOP_SLOGAN = "把一整个春天，装进一束花里"
    SHOP_PHONE = "000-0000-0000"
    SHOP_ADDRESS = "教学示例地址"


# 订单状态：0 待付款 / 1 待发货 / 2 待收货 / 3 已完成 / 4 已取消
ORDER_STATUS = {
    0: "待付款",
    1: "待发货",
    2: "待收货",
    3: "已完成",
    4: "已取消",
}
