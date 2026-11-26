CREATE DATABASE shangchao_viz_course DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE shangchao_viz_course;

CREATE TABLE sys_user (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username     VARCHAR(32)  NOT NULL COMMENT '登录账号',
    password     VARCHAR(64)  NOT NULL COMMENT '密码（MD5）',
    real_name    VARCHAR(32)  DEFAULT NULL COMMENT '姓名',
    phone        VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    email        VARCHAR(64)  DEFAULT NULL COMMENT '邮箱',
    avatar       VARCHAR(255) DEFAULT NULL COMMENT '头像地址',
    gender       TINYINT      DEFAULT 0 COMMENT '性别 0未知 1男 2女',
    role         VARCHAR(16)  NOT NULL DEFAULT 'user' COMMENT '角色 admin/user',
    points       INT          DEFAULT 0 COMMENT '会员积分',
    member_level VARCHAR(16)  DEFAULT '普通会员' COMMENT '会员等级',
    status       TINYINT      DEFAULT 1 COMMENT '状态 0禁用 1正常',
    create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted      TINYINT      DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '系统用户表';

CREATE TABLE category (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    name        VARCHAR(32) NOT NULL COMMENT '分类名称',
    parent_id   BIGINT      DEFAULT 0 COMMENT '上级分类',
    sort        INT         DEFAULT 0 COMMENT '排序号',
    icon        VARCHAR(64) DEFAULT NULL COMMENT '图标',
    remark      VARCHAR(255) DEFAULT NULL COMMENT '备注',
    status      TINYINT     DEFAULT 1 COMMENT '状态 0停用 1启用',
    create_time DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    deleted     TINYINT     DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商品分类表';

CREATE TABLE product (
    id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    category_id BIGINT        NOT NULL COMMENT '分类编号',
    name        VARCHAR(64)   NOT NULL COMMENT '商品名称',
    brand       VARCHAR(32)   DEFAULT NULL COMMENT '品牌',
    spec        VARCHAR(64)   DEFAULT NULL COMMENT '规格',
    barcode     VARCHAR(32)   DEFAULT NULL COMMENT '条形码',
    unit        VARCHAR(8)    DEFAULT '件' COMMENT '计量单位',
    price       DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '零售价',
    cost_price  DECIMAL(10,2) DEFAULT 0.00 COMMENT '成本价',
    stock       INT           DEFAULT 0 COMMENT '当前库存',
    warn_stock  INT           DEFAULT 20 COMMENT '库存预警值',
    sales       INT           DEFAULT 0 COMMENT '累计销量',
    image       VARCHAR(255)  DEFAULT NULL COMMENT '商品图片',
    description VARCHAR(500)  DEFAULT NULL COMMENT '商品描述',
    status      TINYINT       DEFAULT 1 COMMENT '状态 0下架 1上架',
    create_time DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted     TINYINT       DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (id),
    KEY idx_category (category_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商品表';

CREATE TABLE cart (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT   NOT NULL COMMENT '会员编号',
    product_id  BIGINT   NOT NULL COMMENT '商品编号',
    quantity    INT      DEFAULT 1 COMMENT '购买数量',
    checked     TINYINT  DEFAULT 1 COMMENT '是否选中',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    PRIMARY KEY (id),
    KEY idx_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '购物车表';

CREATE TABLE orders (
    id                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_no          VARCHAR(32)   NOT NULL COMMENT '订单编号',
    user_id           BIGINT        NOT NULL COMMENT '会员编号',
    total_amount      DECIMAL(10,2) DEFAULT 0.00 COMMENT '商品总额',
    pay_amount        DECIMAL(10,2) DEFAULT 0.00 COMMENT '实付金额',
    freight           DECIMAL(10,2) DEFAULT 0.00 COMMENT '运费',
    discount_amount   DECIMAL(10,2) DEFAULT 0.00 COMMENT '优惠金额',
    status            TINYINT       DEFAULT 0 COMMENT '0待付款 1待发货 2待收货 3已完成 4已取消',
    pay_type          TINYINT       DEFAULT 1 COMMENT '1微信 2支付宝 3银行卡 4现金',
    receiver_name     VARCHAR(32)   DEFAULT NULL COMMENT '收货人',
    receiver_phone    VARCHAR(20)   DEFAULT NULL COMMENT '联系电话',
    receiver_address  VARCHAR(255)  DEFAULT NULL COMMENT '收货地址',
    remark            VARCHAR(255)  DEFAULT NULL COMMENT '订单备注',
    create_time       DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
    pay_time          DATETIME      DEFAULT NULL COMMENT '支付时间',
    delivery_time     DATETIME      DEFAULT NULL COMMENT '发货时间',
    finish_time       DATETIME      DEFAULT NULL COMMENT '完成时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_user (user_id),
    KEY idx_create (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单主表';

CREATE TABLE order_item (
    id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_id      BIGINT        NOT NULL COMMENT '订单编号',
    product_id    BIGINT        NOT NULL COMMENT '商品编号',
    product_name  VARCHAR(64)   DEFAULT NULL COMMENT '商品名称快照',
    product_image VARCHAR(255)  DEFAULT NULL COMMENT '商品图片快照',
    price         DECIMAL(10,2) DEFAULT 0.00 COMMENT '成交单价',
    quantity      INT           DEFAULT 1 COMMENT '购买数量',
    subtotal      DECIMAL(10,2) DEFAULT 0.00 COMMENT '小计金额',
    PRIMARY KEY (id),
    KEY idx_order (order_id),
    KEY idx_product (product_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单明细表';

CREATE TABLE notice (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    title        VARCHAR(100) NOT NULL COMMENT '公告标题',
    content      TEXT         COMMENT '公告内容',
    type         TINYINT      DEFAULT 1 COMMENT '1系统公告 2促销活动 3帮助中心',
    status       TINYINT      DEFAULT 0 COMMENT '0草稿 1已发布',
    publish_time DATETIME     DEFAULT NULL COMMENT '发布时间',
    create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    deleted      TINYINT      DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '公告表';

CREATE TABLE stock_log (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    product_id   BIGINT       NOT NULL COMMENT '商品编号',
    product_name VARCHAR(64)  DEFAULT NULL COMMENT '商品名称',
    type         TINYINT      DEFAULT 1 COMMENT '1入库 2出库 3盘点 4退货',
    quantity     INT          DEFAULT 0 COMMENT '变动数量',
    before_stock INT          DEFAULT 0 COMMENT '变动前库存',
    after_stock  INT          DEFAULT 0 COMMENT '变动后库存',
    operator     VARCHAR(32)  DEFAULT NULL COMMENT '操作人',
    remark       VARCHAR(255) DEFAULT NULL COMMENT '备注',
    create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (id),
    KEY idx_product (product_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '库存流水表';

CREATE TABLE member_level (
    id         BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    level_name VARCHAR(16)   NOT NULL COMMENT '等级名称',
    min_points INT           DEFAULT 0 COMMENT '积分下限',
    max_points INT           DEFAULT 0 COMMENT '积分上限',
    discount   DECIMAL(4,2)  DEFAULT 1.00 COMMENT '折扣率',
    remark     VARCHAR(255)  DEFAULT NULL COMMENT '说明',
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '会员等级表';
