CREATE DATABASE gaokao_zy_course DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE gaokao_zy_course;

CREATE TABLE sys_user (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  username    VARCHAR(50)  NOT NULL COMMENT '用户名（唯一）',
  password    VARCHAR(100) NOT NULL COMMENT '密码（BCrypt 哈希）',
  nickname    VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
  phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  avatar      VARCHAR(200) DEFAULT NULL COMMENT '头像',
  role_code   VARCHAR(20)  NOT NULL DEFAULT 'STUDENT' COMMENT '角色标识 STUDENT/TEACHER/ADMIN/PARENT',
  province    VARCHAR(30)  DEFAULT NULL COMMENT '高考省份',
  score       INT          DEFAULT NULL COMMENT '高考分数',
  rank_no     INT          DEFAULT NULL COMMENT '省位次',
  subjects    VARCHAR(50)  DEFAULT NULL COMMENT '选科，逗号分隔',
  class_name  VARCHAR(50)  DEFAULT NULL COMMENT '班级（教师查看用）',
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '账号状态 1正常 0禁用',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_username (username),
  KEY idx_user_phone (phone),
  KEY idx_user_role (role_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='用户表';

CREATE TABLE sys_role (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  role_code   VARCHAR(20)  NOT NULL COMMENT '角色标识',
  role_name   VARCHAR(50)  NOT NULL COMMENT '角色名（学生/教师/管理员）',
  permissions VARCHAR(500) DEFAULT NULL COMMENT '权限标识，逗号分隔',
  sort        INT          NOT NULL DEFAULT 0 COMMENT '排序',
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (role_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='角色表';

CREATE TABLE sys_user_role (
  id      BIGINT NOT NULL AUTO_INCREMENT COMMENT '关联ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  role_id BIGINT NOT NULL COMMENT '角色ID',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_role (user_id, role_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='用户角色关联表';

CREATE TABLE sys_operation_log (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  user_id     BIGINT       DEFAULT NULL COMMENT '用户ID',
  operation   VARCHAR(100) DEFAULT NULL COMMENT '操作类型（新增院校/导出志愿…）',
  method      VARCHAR(10)  DEFAULT NULL COMMENT '请求方法',
  path        VARCHAR(200) DEFAULT NULL COMMENT '请求路径',
  ip          VARCHAR(50)  DEFAULT NULL COMMENT 'IP',
  status_code INT          DEFAULT NULL COMMENT '状态码',
  cost_ms     BIGINT       DEFAULT NULL COMMENT '耗时(ms)',
  error_msg   VARCHAR(500) DEFAULT NULL COMMENT '错误信息',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (id),
  KEY idx_op_log_time (created_at),
  KEY idx_op_log_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='操作日志表';

CREATE TABLE user_favorite (
  id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
  user_id     BIGINT      NOT NULL COMMENT '用户ID',
  target_type VARCHAR(20) NOT NULL COMMENT '收藏类型 COLLEGE 院校 / MAJOR 专业',
  target_id   BIGINT      NOT NULL COMMENT '目标ID',
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_favorite (user_id, target_type, target_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='用户收藏表';

CREATE TABLE college_type (
  id        BIGINT      NOT NULL AUTO_INCREMENT COMMENT '类型ID',
  type_name VARCHAR(30) NOT NULL COMMENT '类型名（综合/理工/师范/医药/财经…）',
  sort      INT         NOT NULL DEFAULT 0 COMMENT '排序',
  PRIMARY KEY (id),
  UNIQUE KEY uk_type_name (type_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='院校类型表';

CREATE TABLE college (
  id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '院校ID',
  college_code    VARCHAR(20)  DEFAULT NULL COMMENT '院校代码',
  name            VARCHAR(100) NOT NULL COMMENT '院校名称',
  province        VARCHAR(30)  DEFAULT NULL COMMENT '所在省份',
  city            VARCHAR(30)  DEFAULT NULL COMMENT '城市',
  level           VARCHAR(20)  DEFAULT NULL COMMENT '层次（本科/专科）',
  nature          VARCHAR(20)  DEFAULT NULL COMMENT '办学性质（公办/民办/中外合作）',
  is_985          TINYINT      NOT NULL DEFAULT 0 COMMENT '是否985',
  is_211          TINYINT      NOT NULL DEFAULT 0 COMMENT '是否211',
  is_double_first TINYINT      NOT NULL DEFAULT 0 COMMENT '是否双一流',
  type_id         BIGINT       DEFAULT NULL COMMENT '院校类型ID',
  type            VARCHAR(30)  DEFAULT NULL COMMENT '院校类型（冗余，便于查询）',
  founded_year    INT          DEFAULT NULL COMMENT '创办时间',
  website         VARCHAR(200) DEFAULT NULL COMMENT '官网',
  intro           TEXT         COMMENT '院校简介',
  status          TINYINT      NOT NULL DEFAULT 1 COMMENT '状态 1正常 0停招',
  created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_college_name (name),
  KEY idx_college_province (province),
  KEY idx_college_level (level),
  KEY idx_college_type (type_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='院校表';

CREATE TABLE major (
  id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '专业ID',
  major_code      VARCHAR(20)  DEFAULT NULL COMMENT '专业代码',
  name            VARCHAR(100) NOT NULL COMMENT '专业名称',
  category        VARCHAR(30)  DEFAULT NULL COMMENT '学科门类（工学/理学/医学…）',
  major_class     VARCHAR(50)  DEFAULT NULL COMMENT '专业大类',
  subject_require VARCHAR(50)  DEFAULT NULL COMMENT '选科要求',
  duration        VARCHAR(20)  DEFAULT NULL COMMENT '学制',
  degree          VARCHAR(30)  DEFAULT NULL COMMENT '授予学位',
  intro           TEXT         COMMENT '专业介绍',
  created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_major_name (name),
  KEY idx_major_code (major_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='专业表';

CREATE TABLE college_major (
  id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'ID',
  college_id BIGINT       NOT NULL COMMENT '院校ID',
  major_id   BIGINT       NOT NULL COMMENT '专业ID',
  year       INT          NOT NULL COMMENT '招生年份',
  duration   VARCHAR(20)  DEFAULT NULL COMMENT '学制',
  tuition    INT          DEFAULT NULL COMMENT '学费(元/年)',
  plan_count INT          DEFAULT NULL COMMENT '招生计划',
  is_new     TINYINT      NOT NULL DEFAULT 0 COMMENT '是否新增专业',
  is_stopped TINYINT      NOT NULL DEFAULT 0 COMMENT '是否停招',
  created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_cm_college (college_id),
  KEY idx_cm_major (major_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='院校专业开设表';

CREATE TABLE admission_brochure (
  id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '简章ID',
  college_id BIGINT       NOT NULL COMMENT '院校ID',
  year       INT          NOT NULL COMMENT '年份',
  title      VARCHAR(200) DEFAULT NULL COMMENT '标题',
  file_url   VARCHAR(300) DEFAULT NULL COMMENT '附件URL（图片或PDF）',
  summary    TEXT         COMMENT '摘要文本',
  created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_brochure_college (college_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='招生简章表';

CREATE TABLE college_dormitory (
  id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '宿舍ID',
  college_id        BIGINT       NOT NULL COMMENT '院校ID',
  campus            VARCHAR(50)  DEFAULT NULL COMMENT '校区',
  room_type         VARCHAR(50)  NOT NULL COMMENT '房型（四人间/六人间…）',
  bed_count         INT          DEFAULT NULL COMMENT '宿舍人数',
  price             INT          DEFAULT NULL COMMENT '住宿费(元/年)',
  has_aircon        TINYINT      NOT NULL DEFAULT 0 COMMENT '有无空调',
  has_water_heater  TINYINT      NOT NULL DEFAULT 0 COMMENT '有无热水器',
  has_private_bath  TINYINT      NOT NULL DEFAULT 0 COMMENT '有无独立卫浴',
  canteen_info      VARCHAR(200) DEFAULT NULL COMMENT '食堂情况',
  network_fee       VARCHAR(100) DEFAULT NULL COMMENT '网费',
  facilities        VARCHAR(200) DEFAULT NULL COMMENT '设施，逗号分隔',
  description       TEXT         COMMENT '房型说明',
  image_urls        TEXT         COMMENT '宿舍图片，逗号分隔',
  sort              INT          NOT NULL DEFAULT 0 COMMENT '排序',
  status            TINYINT      NOT NULL DEFAULT 1 COMMENT '状态',
  created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_dorm_college (college_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='院校宿舍信息表';

CREATE TABLE college_contact (
  id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'ID',
  college_id BIGINT       NOT NULL COMMENT '院校ID',
  phone      VARCHAR(50)  DEFAULT NULL COMMENT '招生办电话',
  email      VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
  address    VARCHAR(200) DEFAULT NULL COMMENT '通讯地址',
  postcode   VARCHAR(20)  DEFAULT NULL COMMENT '邮编',
  PRIMARY KEY (id),
  UNIQUE KEY uk_contact_college (college_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='院校联系方式表';

CREATE TABLE admission_score (
  id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT 'ID',
  college_id    BIGINT      NOT NULL COMMENT '院校ID',
  major_id      BIGINT      DEFAULT NULL COMMENT '专业ID（空表示院校投档线）',
  province      VARCHAR(30) NOT NULL COMMENT '生源省份',
  year          INT         NOT NULL COMMENT '年份',
  batch         VARCHAR(30) DEFAULT NULL COMMENT '批次',
  subject_group VARCHAR(30) DEFAULT NULL COMMENT '科类（物理类/历史类/理科/文科）',
  min_score     INT         DEFAULT NULL COMMENT '最低分',
  max_score     INT         DEFAULT NULL COMMENT '最高分',
  avg_score     INT         DEFAULT NULL COMMENT '平均分',
  min_rank      INT         DEFAULT NULL COMMENT '最低位次',
  plan_num      INT         DEFAULT NULL COMMENT '计划数',
  created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_score_college (college_id),
  KEY idx_score_major (major_id),
  KEY idx_score_query (province, year, subject_group)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='投档分数线表';

CREATE TABLE score_rank (
  id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT 'ID',
  province      VARCHAR(30) NOT NULL COMMENT '省份',
  year          INT         NOT NULL COMMENT '年份',
  subject_group VARCHAR(30) DEFAULT NULL COMMENT '科类',
  score         INT         NOT NULL COMMENT '分数',
  person_count  INT         DEFAULT NULL COMMENT '本段人数',
  cumulative    INT         DEFAULT NULL COMMENT '累计人数（位次）',
  PRIMARY KEY (id),
  KEY idx_rank_query (province, year, subject_group, score)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='一分一档表';

CREATE TABLE enrollment_plan (
  id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT 'ID',
  college_id    BIGINT      NOT NULL COMMENT '院校ID',
  major_id      BIGINT      DEFAULT NULL COMMENT '专业ID',
  province      VARCHAR(30) NOT NULL COMMENT '省份',
  year          INT         NOT NULL COMMENT '年份',
  subject_group VARCHAR(30) DEFAULT NULL COMMENT '科类',
  plan_num      INT         DEFAULT NULL COMMENT '计划招生人数',
  tuition       INT         DEFAULT NULL COMMENT '学费',
  created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_plan_query (province, year),
  KEY idx_plan_college (college_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='招生计划表';

CREATE TABLE batch (
  id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '批次ID',
  batch_name VARCHAR(30) NOT NULL COMMENT '批次名（提前批/本科批/专科批）',
  sort       INT         NOT NULL DEFAULT 0 COMMENT '排序',
  PRIMARY KEY (id),
  UNIQUE KEY uk_batch_name (batch_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='批次表';

CREATE TABLE volunteer_plan (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '方案ID',
  user_id     BIGINT       NOT NULL COMMENT '用户ID',
  name        VARCHAR(100) DEFAULT NULL COMMENT '方案名',
  province    VARCHAR(30)  DEFAULT NULL COMMENT '考生省份',
  score       INT          DEFAULT NULL COMMENT '分数',
  rank_no     INT          DEFAULT NULL COMMENT '位次',
  subjects    VARCHAR(50)  DEFAULT NULL COMMENT '选科要求',
  level_pref  VARCHAR(100) DEFAULT NULL COMMENT '院校等级偏好',
  major_pref  VARCHAR(100) DEFAULT NULL COMMENT '专业大类偏好',
  city_pref   VARCHAR(100) DEFAULT NULL COMMENT '城市地区偏好',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_plan_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='志愿方案表';

CREATE TABLE volunteer_item (
  id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '条目ID',
  plan_id    BIGINT       NOT NULL COMMENT '方案ID',
  college_id BIGINT       NOT NULL COMMENT '院校ID',
  major_id   BIGINT       DEFAULT NULL COMMENT '专业ID',
  sort_no    INT          NOT NULL DEFAULT 0 COMMENT '排序序号',
  level_tag  VARCHAR(10)  DEFAULT NULL COMMENT '冲/稳/保',
  checked    TINYINT      NOT NULL DEFAULT 1 COMMENT '是否勾选',
  remark     VARCHAR(200) DEFAULT NULL COMMENT '备注',
  created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_item_plan (plan_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='志愿条目表';

CREATE TABLE risk_assessment (
  id           BIGINT   NOT NULL AUTO_INCREMENT COMMENT '评估ID',
  plan_id      BIGINT   NOT NULL COMMENT '方案ID',
  rush_count   INT      NOT NULL DEFAULT 0 COMMENT '冲刺数',
  stable_count INT      NOT NULL DEFAULT 0 COMMENT '稳妥数',
  safe_count   INT      NOT NULL DEFAULT 0 COMMENT '保底数',
  risk_level   VARCHAR(20) DEFAULT NULL COMMENT '风险等级（低/中/高）',
  risk_text    TEXT     COMMENT '风险提示文案',
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评估时间',
  PRIMARY KEY (id),
  KEY idx_risk_plan (plan_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='风险评估表';

CREATE TABLE policy (
  id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '政策ID',
  province     VARCHAR(30)  DEFAULT NULL COMMENT '省份（空为全国）',
  year         INT          DEFAULT NULL COMMENT '年份',
  title        VARCHAR(200) NOT NULL COMMENT '标题',
  content      LONGTEXT     COMMENT '正文',
  category     VARCHAR(30)  DEFAULT '填报规则' COMMENT '分类（填报规则/批次设置/加分政策）',
  publish_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  status       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态',
  PRIMARY KEY (id),
  KEY idx_policy_province (province)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='报考政策表';

CREATE TABLE news (
  id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '资讯ID',
  title        VARCHAR(200) NOT NULL COMMENT '标题',
  content      LONGTEXT     COMMENT '内容',
  category     VARCHAR(30)  DEFAULT 'NOTICE' COMMENT '分类 NOTICE公告/POLICY政策/EMPLOYMENT就业/FRAUD反诈',
  province     VARCHAR(30)  DEFAULT NULL COMMENT '适用省份',
  author       VARCHAR(50)  DEFAULT NULL COMMENT '发布人',
  view_count   INT          NOT NULL DEFAULT 0 COMMENT '浏览量',
  status       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态',
  publish_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  PRIMARY KEY (id),
  KEY idx_news_category (category)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='公告资讯表';

CREATE TABLE ai_chat (
  id         BIGINT   NOT NULL AUTO_INCREMENT COMMENT '对话ID',
  user_id    BIGINT   DEFAULT NULL COMMENT '用户ID',
  question   TEXT     NOT NULL COMMENT '提问内容',
  answer     TEXT     COMMENT '回答内容',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '对话时间',
  PRIMARY KEY (id),
  KEY idx_chat_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='AI对话记录表';

CREATE TABLE ai_hotword (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '词条ID',
  word        VARCHAR(100) NOT NULL COMMENT '词条文本',
  click_count INT          NOT NULL DEFAULT 0 COMMENT '点击次数',
  sort        INT          NOT NULL DEFAULT 0 COMMENT '排序',
  PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='高频问讯词条表';

CREATE TABLE banner_config (
  id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '图片ID',
  image_url  VARCHAR(300) NOT NULL COMMENT '图片URL',
  title      VARCHAR(100) DEFAULT NULL COMMENT '标题',
  subtitle   VARCHAR(200) DEFAULT NULL COMMENT '副标题',
  link_url   VARCHAR(300) DEFAULT NULL COMMENT '跳转链接',
  sort       INT          NOT NULL DEFAULT 0 COMMENT '排序',
  enabled    TINYINT      NOT NULL DEFAULT 1 COMMENT '是否启用',
  created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='轮播图片配置表';

CREATE TABLE sys_config (
  id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'ID',
  config_key   VARCHAR(50)  NOT NULL COMMENT '配置键',
  config_value VARCHAR(500) DEFAULT NULL COMMENT '配置值',
  remark       VARCHAR(200) DEFAULT NULL COMMENT '说明',
  updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_config_key (config_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='系统设置表';

CREATE TABLE sys_file (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '文件ID',
  file_name   VARCHAR(200) NOT NULL COMMENT '文件名',
  path        VARCHAR(300) NOT NULL COMMENT '存储路径',
  file_type   VARCHAR(30)  DEFAULT NULL COMMENT '类型（banner/brochure/dorm/avatar）',
  size        BIGINT       DEFAULT NULL COMMENT '文件大小(字节)',
  uploader_id BIGINT       DEFAULT NULL COMMENT '上传人',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  PRIMARY KEY (id),
  KEY idx_file_type (file_type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='文件资源表';
