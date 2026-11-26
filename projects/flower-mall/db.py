# -*- coding: utf-8 -*-
"""数据库连接、建表与演示数据初始化。

程序第一次运行时会自动创建 database/flower_shop.db 并写入演示数据，
不需要手工导入 SQL 文件。
"""
import os
import random
import sqlite3
from datetime import datetime, timedelta

from flask import current_app, g
from werkzeug.security import generate_password_hash


# ----------------------------------------------------------------------
# 连接管理
# ----------------------------------------------------------------------
def get_db():
    if "db" not in g:
        os.makedirs(os.path.dirname(current_app.config["DATABASE"]), exist_ok=True)
        conn = sqlite3.connect(current_app.config["DATABASE"])
        conn.row_factory = sqlite3.Row
        conn.execute("PRAGMA foreign_keys = ON")
        g.db = conn
    return g.db


def close_db(e=None):
    db = g.pop("db", None)
    if db is not None:
        db.close()


def query(sql, args=(), one=False):
    cur = get_db().execute(sql, args)
    rows = cur.fetchall()
    cur.close()
    return (rows[0] if rows else None) if one else rows


def execute(sql, args=()):
    db = get_db()
    cur = db.execute(sql, args)
    db.commit()
    last = cur.lastrowid
    cur.close()
    return last


# ----------------------------------------------------------------------
# 建表
# ----------------------------------------------------------------------
SCHEMA = """
CREATE TABLE IF NOT EXISTS users (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    username      TEXT    NOT NULL UNIQUE,
    password_hash TEXT    NOT NULL,
    nickname      TEXT,
    phone         TEXT,
    email         TEXT,
    avatar        TEXT    DEFAULT '/static/img/avatars/u1.jpg',
    gender        TEXT    DEFAULT '保密',
    status        INTEGER DEFAULT 1,
    created_at    TEXT
);

CREATE TABLE IF NOT EXISTS admins (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    username      TEXT    NOT NULL UNIQUE,
    password_hash TEXT    NOT NULL,
    name          TEXT,
    role          TEXT    DEFAULT '系统管理员',
    last_login    TEXT,
    created_at    TEXT
);

CREATE TABLE IF NOT EXISTS categories (
    id        INTEGER PRIMARY KEY AUTOINCREMENT,
    name      TEXT    NOT NULL,
    slug      TEXT    NOT NULL UNIQUE,
    cover     TEXT,
    intro     TEXT,
    sort      INTEGER DEFAULT 0,
    is_active INTEGER DEFAULT 1
);

CREATE TABLE IF NOT EXISTS products (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    title          TEXT    NOT NULL,
    subtitle       TEXT,
    category_id    INTEGER,
    price          REAL    NOT NULL,
    origin_price   REAL,
    stock          INTEGER DEFAULT 0,
    sales          INTEGER DEFAULT 0,
    main_image     TEXT,
    gallery        TEXT,
    material       TEXT,
    packing        TEXT,
    size_desc      TEXT,
    flower_language TEXT,
    occasion       TEXT,
    detail         TEXT,
    is_hot         INTEGER DEFAULT 0,
    is_new         INTEGER DEFAULT 0,
    is_recommend   INTEGER DEFAULT 0,
    status         INTEGER DEFAULT 1,
    created_at     TEXT,
    FOREIGN KEY (category_id) REFERENCES categories (id)
);

CREATE TABLE IF NOT EXISTS addresses (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id    INTEGER NOT NULL,
    receiver   TEXT    NOT NULL,
    phone      TEXT    NOT NULL,
    province   TEXT,
    city       TEXT,
    district   TEXT,
    detail     TEXT,
    is_default INTEGER DEFAULT 0,
    created_at TEXT,
    FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE IF NOT EXISTS orders (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    order_no     TEXT    NOT NULL UNIQUE,
    user_id      INTEGER NOT NULL,
    total_amount REAL    NOT NULL,
    shipping_fee REAL    DEFAULT 0,
    status       INTEGER DEFAULT 0,
    receiver     TEXT,
    phone        TEXT,
    province     TEXT,
    city         TEXT,
    district     TEXT,
    detail       TEXT,
    remark       TEXT,
    pay_method   TEXT    DEFAULT '在线支付',
    created_at   TEXT,
    pay_time     TEXT,
    ship_time    TEXT,
    finish_time  TEXT,
    cancel_time  TEXT,
    FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE IF NOT EXISTS order_items (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id   INTEGER NOT NULL,
    product_id INTEGER,
    title      TEXT,
    image      TEXT,
    price      REAL,
    quantity   INTEGER,
    subtotal   REAL,
    FOREIGN KEY (order_id) REFERENCES orders (id)
);

CREATE TABLE IF NOT EXISTS reviews (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    product_id INTEGER NOT NULL,
    user_id    INTEGER NOT NULL,
    order_id   INTEGER,
    rating     INTEGER DEFAULT 5,
    content    TEXT,
    reply      TEXT,
    is_show    INTEGER DEFAULT 1,
    created_at TEXT
);

CREATE TABLE IF NOT EXISTS favorites (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id    INTEGER NOT NULL,
    product_id INTEGER NOT NULL,
    created_at TEXT,
    UNIQUE (user_id, product_id)
);

CREATE TABLE IF NOT EXISTS banners (
    id        INTEGER PRIMARY KEY AUTOINCREMENT,
    title     TEXT,
    subtitle  TEXT,
    image     TEXT,
    link      TEXT,
    sort      INTEGER DEFAULT 0,
    is_active INTEGER DEFAULT 1
);

CREATE TABLE IF NOT EXISTS articles (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    title      TEXT    NOT NULL,
    summary    TEXT,
    content    TEXT,
    cover      TEXT,
    author     TEXT    DEFAULT '花间集编辑部',
    views      INTEGER DEFAULT 0,
    is_active  INTEGER DEFAULT 1,
    created_at TEXT
);
"""


# ----------------------------------------------------------------------
# 演示数据
# ----------------------------------------------------------------------
CATEGORIES = [
    ("玫瑰花束", "rose", "banners/cat-rose.jpg", "从一枝到九十九枝，玫瑰永远是最直接的表白。", 1),
    ("百合与郁金香", "lily", "banners/cat-lily.jpg", "百合的清雅与郁金香的挺括，适合安静的祝福。", 2),
    ("向日葵与野花", "sun", "banners/cat-sun.jpg", "明亮的黄与松散的野趣，把阳光搬回房间。", 3),
    ("康乃馨与满天星", "carnation", "banners/cat-car.jpg", "温柔的颜色，送给母亲，也送给自己。", 4),
    ("绣球与兰草", "hydrangea", "banners/cat-hyd.jpg", "饱满的花球与舒展的兰叶，撑得起一个空间。", 5),
    ("干花与礼盒", "dried", "banners/cat-dry.jpg", "不必浇水的美，放上一整年也不会褪色。", 6),
    ("场景花艺", "scene", "banners/cat-scene.jpg", "婚礼、开业、乔迁，按场合定制。", 7),
]

# key, 标题, 副标题, 分类, 售价, 原价, 库存, 销量, 花材, 包装, 尺寸, 花语, 场合, 详情, 标记(h/n/r)
PRODUCTS = [
    ("rose-01", "初见 · 红玫瑰十一枝", "十一枝，是那句不太好意思说出口的话",
     "rose", 169, 199, 86, 326, "红玫瑰11枝、尤加利叶3枝、情人草少许",
     "韩式雾面纸双层包装，缎带手工打结", "花束直径约35cm，总高约45cm",
     "十一枝红玫瑰的花语是“一心一意”，最朴素的表达往往最难被替代。",
     "爱情纪念日", "选用昆明斗南当季A级红玫瑰，花头直径5cm以上，到货时外层两片护瓣已去掉。花束在门店现包现扎，从剪枝到打包不超过二十分钟。", "hr"),
    ("rose-02", "云间 · 白玫瑰与香槟玫瑰", "白与米，像清晨六点的雾",
     "rose", 219, 259, 52, 214, "白玫瑰9枝、香槟玫瑰6枝、银叶菊2枝",
     "米白棉纸内衬，外层牛皮纸，麻绳捆扎", "花束直径约40cm，总高约50cm",
     "白玫瑰说“我足以与你相配”，香槟玫瑰说“我只钟情你一个”。",
     "表白求婚", "两种玫瑰的花期不同，我们只用当天到货的花材。白玫瑰去刺后保留少量叶片，让整束花看起来更松弛。", "r"),
    ("rose-03", "暮色 · 香槟玫瑰礼盒", "打开盒子的那一刻，光都柔了下来",
     "rose", 268, 318, 34, 178, "香槟玫瑰15枝、小雏菊若干、洋桔梗2枝",
     "圆形礼盒，内置保水花泥，附赠手写卡片", "盒径约30cm，高约22cm",
     "香槟色的玫瑰不张扬，适合送给那些把喜欢藏在细节里的人。",
     "生日礼物", "礼盒款采用保水花泥固定，不需要花瓶，收到即可摆放。卡片可代写，下单时在备注里留言即可。", "hn"),
    ("rose-04", "橙意 · 多头玫瑰小花束", "一点点橙，像午后的阳光落在手上",
     "rose", 138, 168, 70, 402, "多头玫瑰8枝、小尤加利3枝、满天星少量",
     "ins 风牛皮纸，单层包装，轻便好拿", "花束直径约28cm，总高约38cm",
     "多头玫瑰一枝多朵，热闹却不拥挤，适合日常里的小惊喜。",
     "日常惊喜", "小花束适合通勤携带，地铁上也不会太显眼。包装用的是可回收牛皮纸。", "h"),
    ("lily-01", "白露 · 白百合六枝", "清清爽爽的一束，放在窗台上正好",
     "lily", 189, 219, 45, 156, "多头白百合6枝、尤加利叶4枝",
     "白色雪梨纸，浅灰缎带", "花束直径约38cm，总高约65cm",
     "百合的花语是“百年好合”，也常被用来表达纯粹的祝愿。",
     "探望祝福", "发货时为半开状态，到家后一到两天会相继开放，整束花的观赏期在七到十天。", "r"),
    ("lily-02", "香颂 · 香水百合混搭", "香味先到，人再到",
     "lily", 229, 269, 38, 132, "香水百合5枝、白玫瑰6枝、洋桔梗3枝",
     "双层雾面纸，丝绒缎带", "花束直径约42cm，总高约60cm",
     "香水百合香气浓郁，适合放在客厅或玄关，不建议放在卧室。",
     "乔迁新居", "香水百合的花粉容易染色，我们会在发货前摘除花蕊，收到后避免用手直接触碰花瓣。", "n"),
    ("tulip-01", "蜜糖 · 粉色郁金香十枝", "郁金香要有一点弯，才好看",
     "lily", 238, 278, 30, 198, "粉色郁金香10枝、尤加利叶2枝",
     "白色雾面纸，窄缎带", "花束直径约30cm，总高约45cm",
     "郁金香的花语是“爱的告白”，粉色则多了一层温柔的意思。",
     "爱情表白", "郁金香有向光性，插瓶后会慢慢弯向光源，这是正常的生长表现。若想让它挺立，可用报纸包裹后在水里养两小时。", "hn"),
    ("tulip-02", "调色盘 · 彩色郁金香", "红黄紫混在一起，像打翻的颜料",
     "lily", 218, 258, 26, 143, "彩色郁金香12枝、小苍兰2枝",
     "透明玻璃纸，麻绳", "花束直径约32cm，总高约48cm",
     "不同颜色的郁金香各有各的说法，混在一起就成了一句话：今天很好。",
     "生日礼物", "彩色郁金香按当周到货配比，具体颜色会有小幅差异，整体以暖色为主。", "n"),
    ("sun-01", "小太阳 · 向日葵五枝", "看见它的时候，心情会先好起来",
     "sun", 139, 169, 92, 288, "向日葵5枝、尤加利叶3枝、小雏菊少许",
     "牛皮纸单层包装，麻绳", "花束直径约33cm，总高约55cm",
     "向日葵的花语是“沉默的爱”，也是一种很直白的鼓励。",
     "升职祝贺", "向日葵的花盘较重，运输时会用纸托固定。收到后斜剪根部两厘米，水深三分之一即可。", "h"),
    ("sun-02", "木屋 · 向日葵陶罐桌花", "连同陶罐一起送到",
     "sun", 168, 198, 41, 167, "向日葵4枝、尤加利叶、干花点缀",
     "粗陶花器，附赠养护说明卡", "整体高约35cm，罐口直径12cm",
     "桌花不需要太多花，一两枝就能把桌面点亮。",
     "家居装饰", "花器为手工粗陶，表面有自然釉色差异，不属于瑕疵。花材可替换为当季同级花材。", ""),
    ("wild-01", "初夏 · 野花混搭花束", "不规整，才有野外的样子",
     "sun", 178, 208, 48, 121, "洋桔梗、小雏菊、飞燕草、尤加利叶",
     "浅绿棉纸，草绳", "花束直径约36cm，总高约48cm",
     "野花束没有固定搭配，每周的花材会随花市到货变化。",
     "日常惊喜", "这款花束强调自然的疏密关系，花枝高低错落，不做整齐排列。", ""),
    ("wild-02", "春信 · 绣球洋桔梗混搭", "蓝与粉，是很长一段时间的好天气",
     "sun", 258, 298, 33, 186, "进口绣球1枝、洋桔梗6枝、小飞燕3枝",
     "双层雾面纸，宽缎带", "花束直径约40cm，总高约52cm",
     "绣球的花语是“希望”，洋桔梗是“不变的爱”。",
     "纪念日", "绣球非常缺水，收到后请把花茎斜剪并深水养护，花头可每天喷雾一次。", "r"),
    ("car-01", "康乃馨之约 · 粉色康乃馨", "送给母亲，也送给照顾了很多人的人",
     "carnation", 129, 159, 110, 356, "粉色康乃馨11枝、尤加利叶2枝、满天星少许",
     "粉色雪梨纸，浅色缎带", "花束直径约30cm，总高约42cm",
     "康乃馨的花语是“母亲我爱您”，粉色代表祝愿她永远年轻。",
     "母亲节", "康乃馨耐放，是少数可以养到两周以上的切花。花茎上的节不要泡进水里，容易腐烂。", "h"),
    ("car-02", "星野 · 满天星礼盒", "一小盒星星，放在床头柜上",
     "carnation", 159, 189, 64, 203, "粉色满天星一大把、白色小雏菊少许",
     "方形礼盒，内衬雾面纸", "盒长18cm，宽18cm，高20cm",
     "满天星的花语是“甘愿做配角”，单独成束时反而最耐看。",
     "生日礼物", "满天星可以自然风干，礼盒里的花材风干后仍可继续摆放，颜色会略微变深。", "n"),
    ("car-03", "粉雾 · 满天星花束", "像一团抓得住的雾",
     "carnation", 119, 149, 88, 174, "粉色满天星、尤加利叶少量",
     "牛皮纸，麻绳", "花束直径约35cm，总高约45cm",
     "满天星成片开放时，像把整片星空收进了纸里。",
     "日常惊喜", "满天星的花枝较细，运输中可能有轻微压痕，抖松后即可恢复。", ""),
    ("car-04", "温柔岁月 · 康乃馨混搭花盒", "把花装进盒子，把话写在卡片上",
     "carnation", 199, 239, 39, 148, "康乃馨9枝、玫瑰5枝、洋桔梗2枝",
     "长方形花盒，保水花泥，附卡片", "盒长32cm，宽18cm，高20cm",
     "混搭花盒的好处是不用找花瓶，摆在桌上就是一处风景。",
     "母亲节", "花盒内使用保水花泥，每两天从缝隙里补少量清水即可，不需要取出花材。", "r"),
    ("hyd-01", "星河 · 蓝色绣球花束", "一朵绣球，能撑起整束花的分量",
     "hydrangea", 289, 329, 22, 134, "进口蓝绣球2枝、白玫瑰5枝、尤加利叶3枝",
     "双层雾面纸，蓝色缎带", "花束直径约42cm，总高约50cm",
     "绣球的花语是“美满团圆”，蓝色又多了一层安静的意思。",
     "生日礼物", "绣球对水分要求很高，运输中使用保水管。收到后请将花茎剪成十字口，深水养护。", "r"),
    ("hyd-02", "花园午后 · 绣球花篮", "提到办公室或客厅，立刻有花园的味道",
     "hydrangea", 329, 369, 18, 96, "绣球3枝、玫瑰6枝、洋桔梗4枝、绿植若干",
     "藤编花篮，内置保水花泥", "篮口直径约28cm，整体高约35cm",
     "花篮适合摆放在玄关、餐桌或前台，视线高度正好。",
     "开业乔迁", "花篮较重，配送时由花艺师直接送到指定位置。花泥保水期约五天，之后可整体更换花材。", "h"),
    ("lan-01", "兰心 · 白色蝴蝶兰盆栽", "一盆能开三个月的花",
     "hydrangea", 398, 458, 15, 78, "白色蝴蝶兰3枝、陶盆、苔藓铺面",
     "素烧陶盆，附养护卡片", "整体高约55cm，冠幅约35cm",
     "蝴蝶兰的花语是“幸福向你飞来”，是最耐看的年宵花。",
     "乔迁新居", "蝴蝶兰怕积水，一周浇一次即可，浇水时避开叶心。花期结束后剪掉花梗，第二年仍可复花。", "r"),
    ("lan-02", "紫烟 · 紫罗兰蝴蝶兰", "紫色比白色多一点点故事",
     "hydrangea", 428, 498, 12, 65, "紫罗兰色蝴蝶兰4枝、白瓷盆",
     "白瓷盆，附养护卡片", "整体高约60cm，冠幅约40cm",
     "紫色蝴蝶兰适合送礼，摆在办公室里不抢眼却很提气。",
     "开业乔迁", "兰花对通风要求较高，避免放在空调出风口正下方。盆土干透再浇，宁干勿湿。", "n"),
    ("dry-01", "时光标本 · 永生干花花束", "不用浇水，也不会谢",
     "dried", 178, 208, 56, 189, "兔尾草、尤加利、麦秆菊、满天星干花",
     "牛皮纸，麻绳，附干燥剂", "花束直径约30cm，总高约45cm",
     "干花把“盛开”固定下来，是另一种形式的保存。",
     "家居装饰", "干花怕潮，梅雨季节建议放在通风处或空调房内。落灰时用吹风机冷风档远距离吹。", ""),
    ("dry-02", "秋叙 · 干花桌面花艺", "秋天的颜色，可以摆一整年",
     "dried", 198, 228, 42, 112, "麦秆菊、兔尾草、尤加利、芦苇",
     "陶罐，附干燥剂", "整体高约40cm，罐口直径14cm",
     "干花的花语不必考据，它更像是把季节留下来。",
     "家居装饰", "这款花艺固定成型，不建议拆开重插。运输中若有少量落屑属于正常现象。", "n"),
    ("dry-03", "纸上花园 · 干花摆件", "压平的花，像一本没写完的日记",
     "dried", 128, 158, 68, 143, "压花、卡纸、原木相框",
     "原木相框，玻璃面板", "框长25cm，宽20cm",
     "压花是把花最平整的一面留下来，适合做纪念。",
     "手作礼品", "相框可平放也可壁挂。避免阳光直射，否则花色会逐渐变淡。", ""),
    ("wed-01", "白纱 · 新娘手捧花", "手捧花的重量，刚好是牵手的重量",
     "scene", 359, 399, 10, 54, "白玫瑰、香槟玫瑰、小苍兰、尤加利",
     "缎带缠绕手柄，附胸花一枚", "捧花直径约28cm，手柄长约12cm",
     "手捧花要经得起一整天的行程，所以我们选择了更耐脱水的花材。",
     "婚礼", "婚礼款需提前三天预订，可按婚纱颜色调整花材。附赠同款胸花一枚。", "r"),
    ("wed-02", "宴 · 婚宴桌花", "一桌一束，不抢新娘的风头",
     "scene", 299, 339, 14, 38, "白玫瑰、洋桔梗、绣球、尤加利",
     "玻璃花器，保水花泥", "整体高约30cm，冠幅约30cm",
     "桌花的高度控制在视线以下，方便客人交谈。",
     "婚礼", "支持批量定制，十桌起订可享折扣。桌花可回收花器，仅更换花材。", ""),
    ("shop-01", "门庭 · 花店橱窗花艺", "给门口挂一篮春天",
     "scene", 249, 289, 9, 27, "时令草花、垂吊绿植、椰棕吊篮",
     "椰棕吊篮，麻绳吊挂", "篮径约35cm，含吊绳总高约60cm",
     "门口的一篮花，比招牌更容易让人记住这家店。",
     "开业乔迁", "吊篮需每天浇水，夏季可早晚各一次。草花随季节更换，春秋两季效果最好。", ""),
]

ARTICLE_SEED = [
    ("玫瑰的花语，从希腊神话讲到今天的告白",
     "关于玫瑰，我们听过太多版本的故事。这一篇不打算考证，只想说清楚一件事：为什么它总是被用来表达爱。",
     "art-1",
     "玫瑰大概是最不需要介绍的切花。在希腊神话里，它是从阿佛洛狄忒的眼泪里长出来的；在中世纪的欧洲，它被绣在家族的旗帜上；到了今天，它出现在几乎每一场告白里。\n\n"
     "植物学上的玫瑰和花店里的玫瑰并不是一回事。我们在花市买到的，绝大多数是月季的园艺品种。真正的玫瑰花瓣薄、刺密、香气浓，花期却只有几天，很难长途运输。花店沿用了“玫瑰”这个名字，算是行业里一个约定俗成的说法。\n\n"
     "颜色是玫瑰最直接的语言。红玫瑰热烈，白玫瑰纯粹，香槟玫瑰温和，粉玫瑰带一点犹豫。同一种花，换个颜色，话说出口的分量就不一样了。\n\n"
     "选玫瑰的时候，先看花头。花头紧实、外层护瓣没有明显损伤的，回家能开得更久。再看花茎，粗壮挺直的更耐放。如果买回家发现花瓣边缘发软，斜剪根部后深水养一夜，多半能缓过来。"),
    ("一束花的旅程：从花田到你家门口",
     "凌晨三点的花市，是一整天里最热闹的时候。这一篇记录一束花从枝头到你手上的路径。",
     "art-2",
     "一束花到达顾客手里之前，通常要经过四个环节：产地、花市、花店、配送。\n\n"
     "产地多在昆明、广州、成都一带。花农在清晨采摘，花苞处于半开状态，这样在运输途中才不会被闷坏。采下来的花会立刻进入冷库，预冷四到六个小时，让花材进入休眠状态。\n\n"
     "花市是第二个环节。凌晨的花市灯火通明，批发商按等级把花分拣、扎把。等级主要看花头大小、茎长和整齐度，A级和C级的价格能差一倍。\n\n"
     "到了花店，花艺师要做的是修剪、醒花、去刺、配色。这一步最花时间，也最考验手艺。同一批花，不同的处理方式，成品的差别相当明显。\n\n"
     "最后一程是配送。鲜花怕闷、怕热、怕挤压，所以高温天气我们会加冰袋，包装也会留出透气孔。这个环节看着简单，实际上最容易出问题。"),
    ("送花指南：不同场合到底该选什么",
     "送花最难的从来不是买，而是选。这一篇按场合列了一张清单，可以直接照着买。",
     "art-3",
     "表白和求婚，红玫瑰是安全牌。如果对方不喜欢太浓烈的颜色，香槟玫瑰或白玫瑰会更妥帖。枝数不必追求九十九枝，十一枝、十九枝的寓意同样清楚，价格却友好得多。\n\n"
     "生日送花，可以跳出玫瑰。向日葵、郁金香、洋桔梗都很合适。如果对方是学生或刚工作，小花束比大花束更实用，携带方便，也不会让人有负担。\n\n"
     "探望病人要避开香味浓的花。百合、香水百合都不合适，花粉还容易引起过敏。洋桔梗、康乃馨、小雏菊是更稳妥的选择，颜色以浅色为主。\n\n"
     "开业和乔迁讲究体面。花篮、绿植、蝴蝶兰都比花束更合适，摆放时间长，也不用天天换水。送母亲，康乃馨不会出错；送长辈，兰花更显庄重。\n\n"
     "还有一条经验：如果不确定对方的喜好，就选颜色浅、花材少、包装简单的。花束越素，越不容易踩雷。"),
    ("干花与永生花：把时间按了暂停键",
     "干花不是“枯萎的花”。它的制作、养护和挑选，都有自己的一套讲究。",
     "art-4",
     "干花和永生花经常被混为一谈，其实是两种不同的工艺。\n\n"
     "干花靠自然风干或烘干脱水，花材会失去水分，颜色变深、质地变脆，形态也会略微收缩。兔尾草、麦秆菊、满天星、尤加利都适合做干花，因为它们本身含水量低，干燥后不容易变形。\n\n"
     "永生花则是用脱水后的鲜花，经过脱色、染色、再定型的工序做成的。它保留了鲜花的手感和柔软度，颜色也可以人为调整，代价是成本更高。\n\n"
     "养护干花，关键在一个字：干。不要浇水，不要喷水，避免放在潮湿的地方。梅雨季节最好移进空调房。落灰了用吹风机的冷风档，隔着二十厘米吹。\n\n"
     "干花的价值不在于“永不凋谢”，而在于它把某一个季节的样子留了下来。这一点，鲜花做不到。"),
]


def _now(offset_days=0, hour=None):
    t = datetime.now() + timedelta(days=offset_days)
    if hour is not None:
        t = t.replace(hour=hour, minute=random.randint(0, 59), second=0, microsecond=0)
    return t.strftime("%Y-%m-%d %H:%M:%S")


def init_db(app):
    """建表并写入演示数据（只在数据库为空时执行一次）。"""
    os.makedirs(os.path.dirname(app.config["DATABASE"]), exist_ok=True)
    conn = sqlite3.connect(app.config["DATABASE"])
    conn.row_factory = sqlite3.Row
    conn.executescript(SCHEMA)
    conn.commit()

    if conn.execute("SELECT COUNT(*) FROM categories").fetchone()[0] == 0:
        random.seed(20260418)
        _seed(conn)
    conn.close()


def _seed(conn):
    admin_password = os.environ.get("DEMO_ADMIN_PASSWORD")
    customer_password = os.environ.get("DEMO_CUSTOMER_PASSWORD")
    if not admin_password or not customer_password:
        raise RuntimeError("首次初始化请设置 DEMO_ADMIN_PASSWORD 和 DEMO_CUSTOMER_PASSWORD")
    # 分类
    for idx, (name, slug, cover, intro, sort) in enumerate(CATEGORIES):
        conn.execute(
            "INSERT INTO categories (name, slug, cover, intro, sort, is_active) VALUES (?,?,?,?,?,1)",
            (name, slug, f"/static/img/{cover}", intro, sort),
        )

    # 管理员
    conn.execute(
        "INSERT INTO admins (username, password_hash, name, role, created_at) VALUES (?,?,?,?,?)",
        ("admin", generate_password_hash(admin_password), "李静", "系统管理员", _now(-260)),
    )

    # 用户
    users = [
        (f"demo_customer_{i}", f"教学顾客 {i}", f"199000000{i:02d}", f"demo{i}@example.invalid", "未知")
        for i in range(1, 7)
    ]
    for i, (uname, nick, phone, mail, gender) in enumerate(users):
        conn.execute(
            """INSERT INTO users (username, password_hash, nickname, phone, email, avatar,
                                  gender, status, created_at)
               VALUES (?,?,?,?,?,?,?,1,?)""",
            (uname, generate_password_hash(customer_password), nick, phone, mail,
             f"/static/img/avatars/u{i + 1}.jpg", gender, _now(-120 + i * 9, 10)),
        )

    # 商品
    for item in PRODUCTS:
        (key, title, subtitle, slug, price, origin, stock, sales, material,
         packing, size_desc, language, occasion, detail, flags) = item
        cat_id = conn.execute("SELECT id FROM categories WHERE slug=?", (slug,)).fetchone()[0]
        gallery = "/static/img/gallery/g-%s-a.jpg,/static/img/gallery/g-%s-b.jpg,/static/img/gallery/g-%s-c.jpg" % (
            {"rose": "rose", "lily": "lily", "sun": "sun", "carnation": "car",
             "hydrangea": "hyd", "dried": "dry", "scene": "wed"}[slug],
            {"rose": "rose", "lily": "lily", "sun": "sun", "carnation": "car",
             "hydrangea": "hyd", "dried": "dry", "scene": "wed"}[slug],
            {"rose": "rose", "lily": "lily", "sun": "sun", "carnation": "car",
             "hydrangea": "hyd", "dried": "dry", "scene": "wed"}[slug],
        )
        conn.execute(
            """INSERT INTO products (title, subtitle, category_id, price, origin_price, stock,
                    sales, main_image, gallery, material, packing, size_desc, flower_language,
                    occasion, detail, is_hot, is_new, is_recommend, status, created_at)
               VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1,?)""",
            (title, subtitle, cat_id, price, origin, stock, sales,
             f"/static/img/products/{key}.jpg", gallery, material, packing, size_desc,
             language, occasion, detail,
             1 if "h" in flags else 0, 1 if "n" in flags else 0, 1 if "r" in flags else 0,
             _now(-90 + random.randint(0, 40), 9)),
        )

    # 收货地址
    addr_seed = [
        (i, f"教学顾客 {i}", f"199000000{i:02d}", "示例省", "示例市", "示例区", f"教学路 {i} 号", 1)
        for i in range(1, 7)
    ]
    for uid, rcv, ph, prov, city, dist, det, default in addr_seed:
        conn.execute(
            """INSERT INTO addresses (user_id, receiver, phone, province, city, district,
                    detail, is_default, created_at) VALUES (?,?,?,?,?,?,?,?,?)""",
            (uid, rcv, ph, prov, city, dist, det, default, _now(-60, 11)),
        )

    # 订单与订单明细：覆盖最近 30 天，保证后台图表有数据
    statuses = [3, 3, 3, 3, 2, 2, 1, 1, 0, 4]
    order_seq = 0
    for day in range(29, -1, -1):
        for _ in range(random.randint(0, 3)):
            order_seq += 1
            uid = random.randint(1, 6)
            status = random.choice(statuses)
            created = _now(-day, random.randint(9, 21))
            items = random.sample(range(1, len(PRODUCTS) + 1), random.randint(1, 2))
            total = 0.0
            rows = []
            for pid in items:
                p = conn.execute("SELECT title, main_image, price FROM products WHERE id=?", (pid,)).fetchone()
                qty = random.randint(1, 2)
                sub = round(p["price"] * qty, 2)
                total += sub
                rows.append((pid, p["title"], p["main_image"], p["price"], qty, sub))
            ship = 0 if total >= 199 else 12
            amount = round(total + ship, 2)
            addr = conn.execute("SELECT * FROM addresses WHERE user_id=?", (uid,)).fetchone()
            order_no = "HJ" + (datetime.now() + timedelta(days=-day)).strftime("%Y%m%d") + "%04d" % order_seq
            cur = conn.execute(
                """INSERT INTO orders (order_no, user_id, total_amount, shipping_fee, status,
                        receiver, phone, province, city, district, detail, remark, pay_method,
                        created_at, pay_time, ship_time, finish_time, cancel_time)
                   VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)""",
                (order_no, uid, amount, ship, status,
                 addr["receiver"], addr["phone"], addr["province"], addr["city"],
                 addr["district"], addr["detail"],
                 random.choice(["", "", "请写一张卡片：生日快乐", "麻烦工作日下午送", "母亲节，卡片写“妈妈辛苦了”"]),
                 random.choice(["在线支付", "在线支付", "货到付款"]),
                 created,
                 created if status in (1, 2, 3) else None,
                 _now(-day + 1, 10) if status in (2, 3) else None,
                 _now(-day + 2, 15) if status == 3 else None,
                 _now(-day, 12) if status == 4 else None),
            )
            oid = cur.lastrowid
            for pid, title, img, price, qty, sub in rows:
                conn.execute(
                    """INSERT INTO order_items (order_id, product_id, title, image, price,
                            quantity, subtotal) VALUES (?,?,?,?,?,?,?)""",
                    (oid, pid, title, img, price, qty, sub),
                )
            if status == 3:
                for pid, title, img, price, qty, sub in rows:
                    if random.random() < 0.55:
                        conn.execute(
                            """INSERT INTO reviews (product_id, user_id, order_id, rating,
                                    content, is_show, created_at) VALUES (?,?,?,?,?,1,?)""",
                            (pid, uid, oid, random.choice([5, 5, 5, 4, 4]),
                             random.choice([
                                 "花比图片上还要饱满，包装也很仔细，没有压坏。",
                                 "配送很准时，收花的人很高兴。卡片是手写的，这点很加分。",
                                 "颜色搭配很舒服，放在桌上被同事问了好几次在哪买的。",
                                 "整体不错，就是郁金香比想象中矮一点，不过养了两天就直起来了。",
                                 "第二次买了，花材新鲜，客服回复也快。",
                                 "母亲节当天送到的，妈妈拍了照片发到家族群里。",
                                 "干花做得很细致，没有掉屑，相框质量也可以。",
                                 "包装纸有点皱，花本身是好的，希望下次注意一下外观。",
                             ]),
                             _now(-day + 2, 19)),
                        )

    # 收藏
    for uid in range(1, 7):
        for pid in random.sample(range(1, len(PRODUCTS) + 1), random.randint(2, 5)):
            conn.execute(
                "INSERT OR IGNORE INTO favorites (user_id, product_id, created_at) VALUES (?,?,?)",
                (uid, pid, _now(-random.randint(1, 40), 20)),
            )

    # 轮播图
    banners = [
        ("春日花事", "当季花材上新，玫瑰与郁金香同价", "/static/img/banners/hero-1.jpg", "/product/list?sort=new", 1),
        ("满 199 元同城免配送费", "每日 9:00 前下单，当日送达", "/static/img/banners/hero-2.jpg", "/product/list", 2),
        ("婚礼花艺定制", "手捧花、胸花、桌花，一套配齐", "/static/img/banners/hero-3.jpg", "/product/list?category=scene", 3),
    ]
    for title, sub, img, link, sort in banners:
        conn.execute(
            "INSERT INTO banners (title, subtitle, image, link, sort, is_active) VALUES (?,?,?,?,?,1)",
            (title, sub, img, link, sort),
        )

    # 花语文章
    for idx, (title, summary, cover, content) in enumerate(ARTICLE_SEED):
        conn.execute(
            """INSERT INTO articles (title, summary, content, cover, author, views,
                    is_active, created_at) VALUES (?,?,?,?,?,?,1,?)""",
            (title, summary, content, f"/static/img/banners/{cover}.jpg",
             "花间集编辑部", random.randint(320, 1600), _now(-40 + idx * 8, 14)),
        )

    conn.commit()


def register(app):
    app.teardown_appcontext(close_db)
