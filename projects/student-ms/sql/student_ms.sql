CREATE DATABASE student_ms_course DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE student_ms_course;

SET NAMES utf8mb4;

SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE class_info (
  id           INT           NOT NULL AUTO_INCREMENT COMMENT '班级主键',
  class_no     VARCHAR(20)   NOT NULL COMMENT '班级编号',
  class_name   VARCHAR(50)   NOT NULL COMMENT '班级名称',
  grade        VARCHAR(10)   NOT NULL COMMENT '年级',
  major        VARCHAR(50)   NOT NULL COMMENT '所属专业',
  head_teacher VARCHAR(20)   DEFAULT NULL COMMENT '班主任',
  remark       VARCHAR(200)  DEFAULT NULL COMMENT '备注',
  create_time  DATETIME      DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_class_no (class_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='班级信息表';

CREATE TABLE student (
  id          INT          NOT NULL AUTO_INCREMENT COMMENT '学生主键',
  student_no  VARCHAR(20)  NOT NULL COMMENT '学号',
  name        VARCHAR(30)  NOT NULL COMMENT '姓名',
  gender      VARCHAR(4)   NOT NULL COMMENT '性别：男/女',
  birthday    DATE         DEFAULT NULL COMMENT '出生日期',
  phone       VARCHAR(20)  DEFAULT NULL COMMENT '联系电话',
  email       VARCHAR(60)  DEFAULT NULL COMMENT '电子邮箱',
  class_id    INT          NOT NULL COMMENT '所属班级（外键）',
  address     VARCHAR(120) DEFAULT NULL COMMENT '家庭住址',
  enroll_date DATE         DEFAULT NULL COMMENT '入学日期',
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '学籍状态：1在读 2休学 3毕业',
  remark      VARCHAR(200) DEFAULT NULL COMMENT '备注',
  create_time DATETIME     DEFAULT NULL COMMENT '创建时间',
  update_time DATETIME     DEFAULT NULL COMMENT '修改时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_student_no (student_no),
  KEY idx_class_id (class_id),
  CONSTRAINT fk_student_class FOREIGN KEY (class_id) REFERENCES class_info (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生信息表';

CREATE TABLE course (
  id          INT          NOT NULL AUTO_INCREMENT COMMENT '课程主键',
  course_no   VARCHAR(20)  NOT NULL COMMENT '课程编号',
  course_name VARCHAR(60)  NOT NULL COMMENT '课程名称',
  credit      DECIMAL(3,1) NOT NULL DEFAULT 2.0 COMMENT '学分',
  hours       INT          NOT NULL DEFAULT 32 COMMENT '总学时',
  teacher     VARCHAR(30)  DEFAULT NULL COMMENT '任课教师',
  exam_type   VARCHAR(10)  NOT NULL DEFAULT '考试' COMMENT '考核方式：考试/考查',
  create_time DATETIME     DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_course_no (course_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程信息表';

CREATE TABLE score (
  id          INT          NOT NULL AUTO_INCREMENT COMMENT '成绩主键',
  student_id  INT          NOT NULL COMMENT '学生ID（外键）',
  course_id   INT          NOT NULL COMMENT '课程ID（外键）',
  term        VARCHAR(20)  NOT NULL COMMENT '学期，例如 2025-2026-1',
  score       DECIMAL(4,1) NOT NULL COMMENT '分数（0-100）',
  exam_time   DATE         DEFAULT NULL COMMENT '考试日期',
  remark      VARCHAR(100) DEFAULT NULL COMMENT '备注，如缺考、缓考',
  create_time DATETIME     DEFAULT NULL COMMENT '录入时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_student_course_term (student_id, course_id, term),
  KEY idx_course_id (course_id),
  CONSTRAINT fk_score_student FOREIGN KEY (student_id) REFERENCES student (id),
  CONSTRAINT fk_score_course FOREIGN KEY (course_id) REFERENCES course (id),
  CONSTRAINT ck_score_range CHECK (score >= 0 AND score <= 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生成绩表';

CREATE TABLE notice (
  id           INT          NOT NULL AUTO_INCREMENT COMMENT '公告主键',
  title        VARCHAR(100) NOT NULL COMMENT '标题',
  content      TEXT         NOT NULL COMMENT '正文内容',
  publisher    VARCHAR(30)  DEFAULT NULL COMMENT '发布人',
  publish_time DATETIME     DEFAULT NULL COMMENT '发布时间',
  status       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1已发布 0草稿',
  create_time  DATETIME     DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知公告表';

CREATE TABLE sys_user (
  id              INT         NOT NULL AUTO_INCREMENT COMMENT '用户主键',
  username        VARCHAR(20) NOT NULL COMMENT '登录账号',
  password        VARCHAR(64) NOT NULL COMMENT '密码（加盐SHA-256）',
  salt            VARCHAR(16) NOT NULL COMMENT '密码盐值',
  role            VARCHAR(10) NOT NULL COMMENT '角色：admin管理员 student学生',
  real_name       VARCHAR(30) DEFAULT NULL COMMENT '真实姓名',
  student_id      INT         DEFAULT NULL COMMENT '关联学生ID（学生账号）',
  status          TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  last_login_time DATETIME    DEFAULT NULL COMMENT '最近登录时间',
  create_time     DATETIME    DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username),
  KEY idx_student_id (student_id),
  CONSTRAINT fk_user_student FOREIGN KEY (student_id) REFERENCES student (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

SET FOREIGN_KEY_CHECKS = 1;
