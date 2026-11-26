CREATE DATABASE supermarket_forecast_course DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE supermarket_forecast_course;

CREATE TABLE sys_user (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username        VARCHAR(32)  NOT NULL COMMENT '登录账号',
    password        VARCHAR(64)  NOT NULL COMMENT '加盐摘要后的口令',
    real_name       VARCHAR(32)  NOT NULL COMMENT '姓名',
    role            VARCHAR(16)  NOT NULL DEFAULT 'CLERK' COMMENT '角色：ADMIN/MANAGER/CLERK',
    store_id        BIGINT       DEFAULT NULL COMMENT '所属门店，管理员可为空',
    phone           VARCHAR(20)  DEFAULT NULL COMMENT '联系电话',
    status          TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
    last_login_time DATETIME     DEFAULT NULL COMMENT '最近登录时间',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB COMMENT = '系统用户表';

CREATE TABLE store (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    store_code VARCHAR(16)  NOT NULL COMMENT '门店编码',
    store_name VARCHAR(64)  NOT NULL COMMENT '门店名称',
    city       VARCHAR(32)  NOT NULL COMMENT '所在城市',
    address    VARCHAR(128) DEFAULT NULL COMMENT '门店地址',
    manager    VARCHAR(32)  DEFAULT NULL COMMENT '店长',
    phone      VARCHAR(20)  DEFAULT NULL COMMENT '联系电话',
    area       DECIMAL(8,2) DEFAULT NULL COMMENT '营业面积（平方米）',
    open_date  DATE         DEFAULT NULL COMMENT '开业日期',
    status     TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1营业 0停业',
    PRIMARY KEY (id),
    UNIQUE KEY uk_store_code (store_code)
) ENGINE = InnoDB COMMENT = '门店表';

CREATE TABLE category (
    id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    category_name VARCHAR(32) NOT NULL COMMENT '分类名称',
    parent_id     BIGINT      NOT NULL DEFAULT 0 COMMENT '上级分类，0 表示一级分类',
    sort_no       INT         NOT NULL DEFAULT 0 COMMENT '排序号',
    status        TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
    PRIMARY KEY (id)
) ENGINE = InnoDB COMMENT = '商品分类表';

CREATE TABLE product (
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    product_code    VARCHAR(32)   NOT NULL COMMENT '商品编码',
    barcode         VARCHAR(32)   DEFAULT NULL COMMENT '条形码',
    product_name    VARCHAR(64)   NOT NULL COMMENT '商品名称',
    category_id     BIGINT        NOT NULL COMMENT '所属分类',
    brand           VARCHAR(32)   DEFAULT NULL COMMENT '品牌',
    spec            VARCHAR(64)   DEFAULT NULL COMMENT '规格',
    unit            VARCHAR(16)   NOT NULL DEFAULT '件' COMMENT '计量单位',
    purchase_price  DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '进货价',
    sale_price      DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '零售价',
    shelf_life_days INT           DEFAULT NULL COMMENT '保质期（天）',
    status          TINYINT       NOT NULL DEFAULT 1 COMMENT '状态：1在售 0停售',
    create_time     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '建档时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_product_code (product_code),
    KEY idx_category (category_id)
) ENGINE = InnoDB COMMENT = '商品表';

CREATE TABLE inventory (
    id            BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    store_id      BIGINT   NOT NULL COMMENT '门店',
    product_id    BIGINT   NOT NULL COMMENT '商品',
    stock_qty     INT      NOT NULL DEFAULT 0 COMMENT '当前库存',
    safety_stock  INT      NOT NULL DEFAULT 0 COMMENT '安全库存',
    reorder_point INT      NOT NULL DEFAULT 0 COMMENT '再订货点',
    max_stock     INT      NOT NULL DEFAULT 0 COMMENT '库存上限',
    update_time   DATETIME DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_store_product (store_id, product_id),
    KEY idx_product (product_id)
) ENGINE = InnoDB COMMENT = '门店库存表';

CREATE TABLE sale_order (
    id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_no     VARCHAR(32)   NOT NULL COMMENT '订单号',
    store_id     BIGINT        NOT NULL COMMENT '门店',
    sale_date    DATE          NOT NULL COMMENT '销售日期',
    order_time   DATETIME      NOT NULL COMMENT '收银时间',
    total_qty    INT           NOT NULL DEFAULT 0 COMMENT '商品件数',
    total_amount DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '订单金额',
    pay_type     VARCHAR(16)   NOT NULL DEFAULT 'WECHAT' COMMENT '支付方式',
    cashier      VARCHAR(32)   DEFAULT NULL COMMENT '收银员',
    member_flag  TINYINT       NOT NULL DEFAULT 0 COMMENT '是否会员：1是 0否',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_store_date (store_id, sale_date)
) ENGINE = InnoDB COMMENT = '销售订单表';

CREATE TABLE sale_order_item (
    id         BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_id   BIGINT        NOT NULL COMMENT '订单',
    product_id BIGINT        NOT NULL COMMENT '商品',
    qty        INT           NOT NULL COMMENT '数量',
    unit_price DECIMAL(10,2) NOT NULL COMMENT '成交单价',
    amount     DECIMAL(12,2) NOT NULL COMMENT '金额小计',
    PRIMARY KEY (id),
    KEY idx_order (order_id),
    KEY idx_product (product_id)
) ENGINE = InnoDB COMMENT = '销售订单明细表';

CREATE TABLE sales_daily (
    id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    store_id    BIGINT        NOT NULL COMMENT '门店',
    product_id  BIGINT        NOT NULL COMMENT '商品',
    sale_date   DATE          NOT NULL COMMENT '销售日期',
    qty         INT           NOT NULL DEFAULT 0 COMMENT '销量',
    amount      DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '销售额',
    order_count INT           NOT NULL DEFAULT 0 COMMENT '订单数',
    PRIMARY KEY (id),
    UNIQUE KEY uk_store_product_date (store_id, product_id, sale_date),
    KEY idx_store_date (store_id, sale_date)
) ENGINE = InnoDB COMMENT = '日销量汇总表';

CREATE TABLE inventory_txn (
    id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    txn_no     VARCHAR(32) NOT NULL COMMENT '流水号',
    store_id   BIGINT      NOT NULL COMMENT '门店',
    product_id BIGINT      NOT NULL COMMENT '商品',
    txn_type   VARCHAR(16) NOT NULL COMMENT '类型：IN_PURCHASE/IN_RETURN/OUT_SALE/OUT_LOSS/ADJUST',
    qty        INT         NOT NULL COMMENT '变动数量',
    before_qty INT         NOT NULL COMMENT '变动前库存',
    after_qty  INT         NOT NULL COMMENT '变动后库存',
    biz_no     VARCHAR(32) DEFAULT NULL COMMENT '关联单号',
    operator   VARCHAR(32) DEFAULT NULL COMMENT '操作人',
    remark     VARCHAR(128) DEFAULT NULL COMMENT '备注',
    txn_time   DATETIME    NOT NULL COMMENT '发生时间',
    PRIMARY KEY (id),
    KEY idx_store_time (store_id, txn_time),
    KEY idx_product (product_id)
) ENGINE = InnoDB COMMENT = '出入库流水表';

CREATE TABLE forecast_result (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    store_id      BIGINT       NOT NULL COMMENT '门店',
    product_id    BIGINT       NOT NULL COMMENT '商品',
    forecast_date DATE         NOT NULL COMMENT '预测日期',
    forecast_qty  INT          NOT NULL COMMENT '预测销量',
    lower_bound   DECIMAL(10,2) DEFAULT NULL COMMENT '置信下限',
    upper_bound   DECIMAL(10,2) DEFAULT NULL COMMENT '置信上限',
    model_name    VARCHAR(64)  DEFAULT NULL COMMENT '模型名称',
    mape          DECIMAL(6,2) DEFAULT NULL COMMENT '平均绝对百分比误差',
    wape          DECIMAL(6,2) DEFAULT NULL COMMENT '加权绝对百分比误差',
    rmse          DECIMAL(10,2) DEFAULT NULL COMMENT '均方根误差',
    create_time   DATETIME     NOT NULL COMMENT '生成时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_store_product_date (store_id, product_id, forecast_date),
    KEY idx_store_date (store_id, forecast_date)
) ENGINE = InnoDB COMMENT = '销量预测结果表';

CREATE TABLE replenishment_plan (
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    plan_no         VARCHAR(32)   NOT NULL COMMENT '批次号',
    store_id        BIGINT        NOT NULL COMMENT '门店',
    product_id      BIGINT        NOT NULL COMMENT '商品',
    plan_date       DATE          NOT NULL COMMENT '建议日期',
    current_stock   INT           NOT NULL DEFAULT 0 COMMENT '当前库存',
    in_transit      INT           NOT NULL DEFAULT 0 COMMENT '在途数量',
    avg_daily_sales DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '预测日均销量',
    lead_time_days  INT           NOT NULL DEFAULT 2 COMMENT '补货提前期',
    safety_stock    INT           NOT NULL DEFAULT 0 COMMENT '安全库存',
    reorder_point   INT           NOT NULL DEFAULT 0 COMMENT '再订货点',
    suggest_qty     INT           NOT NULL DEFAULT 0 COMMENT '建议补货量',
    eoq_qty         INT           NOT NULL DEFAULT 0 COMMENT '经济订货批量参考值',
    order_amount    DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '建议进货金额',
    status          VARCHAR(16)   NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/CONFIRMED/CANCELED',
    creator         VARCHAR(32)   DEFAULT NULL COMMENT '创建人',
    create_time     DATETIME      NOT NULL COMMENT '创建时间',
    confirm_time    DATETIME      DEFAULT NULL COMMENT '处理时间',
    PRIMARY KEY (id),
    KEY idx_store_status (store_id, status),
    KEY idx_product (product_id)
) ENGINE = InnoDB COMMENT = '补货建议表';

CREATE TABLE alert_record (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    store_id    BIGINT       NOT NULL COMMENT '门店',
    product_id  BIGINT       NOT NULL COMMENT '商品',
    alert_type  VARCHAR(16)  NOT NULL COMMENT '类型：LOW_STOCK/OVER_STOCK/SLOW_MOVING/SURGE',
    alert_level VARCHAR(8)   NOT NULL COMMENT '级别：HIGH/MID/LOW',
    title       VARCHAR(64)  NOT NULL COMMENT '预警标题',
    content     VARCHAR(255) DEFAULT NULL COMMENT '预警内容',
    status      TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0待处理 1已处理',
    handler     VARCHAR(32)  DEFAULT NULL COMMENT '处理人',
    create_time DATETIME     NOT NULL COMMENT '产生时间',
    handle_time DATETIME     DEFAULT NULL COMMENT '处理时间',
    PRIMARY KEY (id),
    KEY idx_store_status (store_id, status),
    KEY idx_product (product_id)
) ENGINE = InnoDB COMMENT = '预警记录表';
