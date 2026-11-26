CREATE DATABASE pet_cat_course DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE pet_cat_course;

CREATE TABLE sys_user (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  username      VARCHAR(50)  NOT NULL COMMENT '登录账号',
  password      VARCHAR(64)  NOT NULL COMMENT '登录密码(MD5)',
  nickname      VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
  avatar        VARCHAR(255) DEFAULT NULL COMMENT '头像',
  phone         VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  gender        TINYINT      DEFAULT 0 COMMENT '性别 0未知 1男 2女',
  email         VARCHAR(80)  DEFAULT NULL COMMENT '邮箱',
  status        TINYINT      DEFAULT 1 COMMENT '状态 1正常 0禁用',
  create_time   DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  last_login_time DATETIME   DEFAULT NULL COMMENT '最后登录时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='前台用户表';

CREATE TABLE sys_admin (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '管理员ID',
  username    VARCHAR(50)  NOT NULL COMMENT '登录账号',
  password    VARCHAR(64)  NOT NULL COMMENT '登录密码(MD5)',
  name        VARCHAR(50)  DEFAULT NULL COMMENT '姓名',
  avatar      VARCHAR(255) DEFAULT NULL COMMENT '头像',
  role        VARCHAR(30)  DEFAULT '运营管理员' COMMENT '角色',
  status      TINYINT      DEFAULT 1 COMMENT '状态 1正常 0禁用',
  create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_admin_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员表';

CREATE TABLE cat_breed (
  id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '品种ID',
  name       VARCHAR(50)  NOT NULL COMMENT '品种名称',
  cover      VARCHAR(255) DEFAULT NULL COMMENT '品种图片',
  intro      VARCHAR(500) DEFAULT NULL COMMENT '品种简介',
  sort       INT          DEFAULT 0 COMMENT '排序',
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='猫咪品种表';

CREATE TABLE cat_info (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '猫咪ID',
  name          VARCHAR(50)  NOT NULL COMMENT '猫咪名字',
  breed_id      BIGINT       DEFAULT NULL COMMENT '品种ID',
  age_month     INT          DEFAULT 0 COMMENT '月龄',
  gender        TINYINT      DEFAULT 1 COMMENT '性别 1公 2母',
  color         VARCHAR(30)  DEFAULT NULL COMMENT '毛色',
  cover         VARCHAR(255) DEFAULT NULL COMMENT '封面图',
  images        TEXT         COMMENT '轮播图(逗号分隔)',
  health_status VARCHAR(100) DEFAULT NULL COMMENT '健康状况',
  sterilized    TINYINT      DEFAULT 0 COMMENT '是否绝育 1是 0否',
  vaccinated    TINYINT      DEFAULT 0 COMMENT '是否已接种疫苗 1是 0否',
  cat_character VARCHAR(300) DEFAULT NULL COMMENT '性格描述',
  story         TEXT         COMMENT '救助故事',
  city          VARCHAR(50)  DEFAULT NULL COMMENT '所在城市',
  status        TINYINT      DEFAULT 0 COMMENT '状态 0待领养 1审核中 2已领养 3已下架',
  view_count    INT          DEFAULT 0 COMMENT '浏览量',
  create_time   DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '登记时间',
  PRIMARY KEY (id),
  KEY idx_breed (breed_id),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='待领养猫咪表';

CREATE TABLE cat_adoption (
  id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '申请ID',
  cat_id       BIGINT       NOT NULL COMMENT '猫咪ID',
  user_id      BIGINT       NOT NULL COMMENT '申请人ID',
  real_name    VARCHAR(50)  NOT NULL COMMENT '真实姓名',
  phone        VARCHAR(20)  NOT NULL COMMENT '联系电话',
  age          INT          DEFAULT NULL COMMENT '年龄',
  occupation   VARCHAR(50)  DEFAULT NULL COMMENT '职业',
  city         VARCHAR(50)  DEFAULT NULL COMMENT '所在城市',
  address      VARCHAR(200) DEFAULT NULL COMMENT '详细住址',
  has_pet_exp  TINYINT      DEFAULT 0 COMMENT '是否有养宠经验 1有 0无',
  has_child    TINYINT      DEFAULT 0 COMMENT '家中是否有小孩 1有 0无',
  house_type   VARCHAR(30)  DEFAULT NULL COMMENT '居住情况',
  reason       TEXT         COMMENT '领养理由',
  status       TINYINT      DEFAULT 0 COMMENT '状态 0待审核 1已通过 2已驳回 3已取消',
  audit_remark VARCHAR(300) DEFAULT NULL COMMENT '审核意见',
  audit_time   DATETIME     DEFAULT NULL COMMENT '审核时间',
  create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  PRIMARY KEY (id),
  KEY idx_cat (cat_id),
  KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='领养申请表';

CREATE TABLE product_category (
  id    BIGINT      NOT NULL AUTO_INCREMENT COMMENT '分类ID',
  name  VARCHAR(50) NOT NULL COMMENT '分类名称',
  icon  VARCHAR(255) DEFAULT NULL COMMENT '分类图标',
  sort  INT         DEFAULT 0 COMMENT '排序',
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品分类表';

CREATE TABLE product (
  id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '商品ID',
  category_id    BIGINT        DEFAULT NULL COMMENT '分类ID',
  name           VARCHAR(100)  NOT NULL COMMENT '商品名称',
  subtitle       VARCHAR(200)  DEFAULT NULL COMMENT '副标题',
  cover          VARCHAR(255)  DEFAULT NULL COMMENT '封面图',
  images         TEXT          COMMENT '商品图集(逗号分隔)',
  price          DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '售价',
  original_price DECIMAL(10,2) DEFAULT NULL COMMENT '原价',
  stock          INT           DEFAULT 0 COMMENT '库存',
  sales          INT           DEFAULT 0 COMMENT '销量',
  unit           VARCHAR(10)   DEFAULT '件' COMMENT '单位',
  detail         TEXT          COMMENT '商品详情',
  status         TINYINT       DEFAULT 1 COMMENT '状态 1上架 0下架',
  create_time    DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '上架时间',
  PRIMARY KEY (id),
  KEY idx_category (category_id),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

CREATE TABLE cart_item (
  id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '购物车ID',
  user_id     BIGINT   NOT NULL COMMENT '用户ID',
  product_id  BIGINT   NOT NULL COMMENT '商品ID',
  quantity    INT      DEFAULT 1 COMMENT '数量',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
  PRIMARY KEY (id),
  KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车表';

CREATE TABLE user_address (
  id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '地址ID',
  user_id    BIGINT       NOT NULL COMMENT '用户ID',
  receiver   VARCHAR(50)  NOT NULL COMMENT '收货人',
  phone      VARCHAR(20)  NOT NULL COMMENT '联系电话',
  province   VARCHAR(30)  DEFAULT NULL COMMENT '省',
  city       VARCHAR(30)  DEFAULT NULL COMMENT '市',
  district   VARCHAR(30)  DEFAULT NULL COMMENT '区',
  detail     VARCHAR(200) DEFAULT NULL COMMENT '详细地址',
  is_default TINYINT      DEFAULT 0 COMMENT '是否默认 1是 0否',
  PRIMARY KEY (id),
  KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收货地址表';

CREATE TABLE orders (
  id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '订单ID',
  order_no     VARCHAR(32)   NOT NULL COMMENT '订单编号',
  user_id      BIGINT        NOT NULL COMMENT '用户ID',
  total_amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '商品总额',
  freight      DECIMAL(10,2) DEFAULT 0 COMMENT '运费',
  pay_amount   DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '实付金额',
  receiver     VARCHAR(50)   DEFAULT NULL COMMENT '收货人',
  phone        VARCHAR(20)   DEFAULT NULL COMMENT '联系电话',
  address      VARCHAR(300)  DEFAULT NULL COMMENT '收货地址',
  status       TINYINT       DEFAULT 0 COMMENT '状态 0待付款 1待发货 2待收货 3已完成 4已取消',
  remark       VARCHAR(300)  DEFAULT NULL COMMENT '订单备注',
  pay_time     DATETIME      DEFAULT NULL COMMENT '支付时间',
  ship_time    DATETIME      DEFAULT NULL COMMENT '发货时间',
  finish_time  DATETIME      DEFAULT NULL COMMENT '完成时间',
  create_time  DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_user (user_id),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

CREATE TABLE order_item (
  id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '明细ID',
  order_id      BIGINT        NOT NULL COMMENT '订单ID',
  product_id    BIGINT        NOT NULL COMMENT '商品ID',
  product_name  VARCHAR(100)  DEFAULT NULL COMMENT '商品名称',
  product_cover VARCHAR(255)  DEFAULT NULL COMMENT '商品图片',
  price         DECIMAL(10,2) DEFAULT 0 COMMENT '单价',
  quantity      INT           DEFAULT 1 COMMENT '数量',
  PRIMARY KEY (id),
  KEY idx_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细表';

CREATE TABLE service_item (
  id       BIGINT        NOT NULL AUTO_INCREMENT COMMENT '服务ID',
  name     VARCHAR(80)   NOT NULL COMMENT '服务名称',
  type     TINYINT       DEFAULT 1 COMMENT '类型 1洗护美容 2寄养托养 3上门喂养 4健康体检',
  cover    VARCHAR(255)  DEFAULT NULL COMMENT '封面图',
  price    DECIMAL(10,2) DEFAULT 0 COMMENT '价格',
  duration VARCHAR(30)   DEFAULT NULL COMMENT '服务时长',
  intro    VARCHAR(300)  DEFAULT NULL COMMENT '简介',
  detail   TEXT          COMMENT '服务详情',
  status   TINYINT       DEFAULT 1 COMMENT '状态 1上架 0下架',
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='服务项目表';

CREATE TABLE service_appointment (
  id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '预约ID',
  order_no     VARCHAR(32)   NOT NULL COMMENT '预约单号',
  user_id      BIGINT        NOT NULL COMMENT '用户ID',
  service_id   BIGINT        NOT NULL COMMENT '服务ID',
  pet_name     VARCHAR(50)   DEFAULT NULL COMMENT '宠物昵称',
  pet_type     VARCHAR(30)   DEFAULT '猫咪' COMMENT '宠物类型',
  appoint_date DATE          DEFAULT NULL COMMENT '预约日期',
  appoint_time VARCHAR(20)   DEFAULT NULL COMMENT '预约时段',
  phone        VARCHAR(20)   DEFAULT NULL COMMENT '联系电话',
  remark       VARCHAR(300)  DEFAULT NULL COMMENT '备注',
  price        DECIMAL(10,2) DEFAULT 0 COMMENT '服务费用',
  status       TINYINT       DEFAULT 0 COMMENT '状态 0待确认 1已确认 2已完成 3已取消',
  create_time  DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  PRIMARY KEY (id),
  KEY idx_user (user_id),
  KEY idx_service (service_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='服务预约表';

CREATE TABLE community_post (
  id            BIGINT   NOT NULL AUTO_INCREMENT COMMENT '动态ID',
  user_id       BIGINT   NOT NULL COMMENT '发布人ID',
  content       TEXT     COMMENT '正文',
  images        TEXT     COMMENT '图片(逗号分隔)',
  like_count    INT      DEFAULT 0 COMMENT '点赞数',
  comment_count INT      DEFAULT 0 COMMENT '评论数',
  view_count    INT      DEFAULT 0 COMMENT '浏览数',
  status        TINYINT  DEFAULT 1 COMMENT '状态 0待审核 1已发布 2已屏蔽',
  create_time   DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  PRIMARY KEY (id),
  KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区动态表';

CREATE TABLE post_comment (
  id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '评论ID',
  post_id     BIGINT   NOT NULL COMMENT '动态ID',
  user_id     BIGINT   NOT NULL COMMENT '评论人ID',
  content     VARCHAR(500) NOT NULL COMMENT '评论内容',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '评论时间',
  PRIMARY KEY (id),
  KEY idx_post (post_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动态评论表';

CREATE TABLE post_like (
  id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '点赞ID',
  post_id     BIGINT   NOT NULL COMMENT '动态ID',
  user_id     BIGINT   NOT NULL COMMENT '用户ID',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_post_user (post_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动态点赞表';

CREATE TABLE banner (
  id      BIGINT       NOT NULL AUTO_INCREMENT COMMENT '轮播ID',
  title   VARCHAR(100) DEFAULT NULL COMMENT '主标题',
  subtitle VARCHAR(200) DEFAULT NULL COMMENT '副标题',
  image   VARCHAR(255) NOT NULL COMMENT '图片',
  link    VARCHAR(255) DEFAULT NULL COMMENT '跳转链接',
  sort    INT          DEFAULT 0 COMMENT '排序',
  status  TINYINT      DEFAULT 1 COMMENT '状态 1显示 0隐藏',
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='轮播图表';

CREATE TABLE notice (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '公告ID',
  title       VARCHAR(150) NOT NULL COMMENT '标题',
  content     TEXT         COMMENT '内容',
  create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告表';

CREATE TABLE collect (
  id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
  user_id     BIGINT   NOT NULL COMMENT '用户ID',
  target_type TINYINT  NOT NULL COMMENT '类型 1猫咪 2商品',
  target_id   BIGINT   NOT NULL COMMENT '目标ID',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_target (user_id, target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收藏表';

CREATE TABLE feedback (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '反馈ID',
  user_id     BIGINT       DEFAULT NULL COMMENT '用户ID',
  content     VARCHAR(500) NOT NULL COMMENT '反馈内容',
  contact     VARCHAR(80)  DEFAULT NULL COMMENT '联系方式',
  reply       VARCHAR(500) DEFAULT NULL COMMENT '回复内容',
  status      TINYINT      DEFAULT 0 COMMENT '状态 0待处理 1已回复',
  create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='留言反馈表';
