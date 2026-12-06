-- ============================================================
-- 班级图书角借阅管理系统 - 数据库初始化脚本
-- 数据库：class_library_db
-- MySQL 8.0
-- ============================================================

CREATE DATABASE class_library_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE class_library_db;

-- ------------------------------------------------------------
-- 1. 管理员表
-- ------------------------------------------------------------
CREATE TABLE admin (
    id          INT PRIMARY KEY AUTO_INCREMENT COMMENT '管理员ID',
    username    VARCHAR(50)  NOT NULL UNIQUE COMMENT '用户名',
    password    VARCHAR(100) NOT NULL COMMENT '密码',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员表';

-- ------------------------------------------------------------
-- 2. 图书表
-- ------------------------------------------------------------
CREATE TABLE books (
    id                  INT PRIMARY KEY AUTO_INCREMENT COMMENT '图书ID',
    book_code           VARCHAR(50)  NOT NULL UNIQUE COMMENT '图书编号',
    book_name           VARCHAR(100) NOT NULL COMMENT '图书名称',
    author              VARCHAR(50)  NOT NULL COMMENT '作者',
    publisher           VARCHAR(100) NOT NULL COMMENT '出版社',
    category            VARCHAR(50)  NOT NULL COMMENT '分类',
    total_quantity      INT          NOT NULL DEFAULT 1 COMMENT '总数量',
    available_quantity  INT          NOT NULL DEFAULT 1 COMMENT '当前可借数量',
    created_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    CHECK (total_quantity >= 0),
    CHECK (available_quantity >= 0),
    CHECK (available_quantity <= total_quantity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图书表';

-- ------------------------------------------------------------
-- 3. 学生表
-- ------------------------------------------------------------
CREATE TABLE students (
    id            INT PRIMARY KEY AUTO_INCREMENT COMMENT '学生ID',
    student_code  VARCHAR(50)  NOT NULL UNIQUE COMMENT '学生编号',
    name          VARCHAR(50)  NOT NULL COMMENT '姓名',
    gender        VARCHAR(10)  NOT NULL COMMENT '性别',
    class_name    VARCHAR(50)  NOT NULL COMMENT '班级',
    phone         VARCHAR(20)  DEFAULT NULL COMMENT '电话',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生表';

-- ------------------------------------------------------------
-- 4. 借阅记录表
-- ------------------------------------------------------------
CREATE TABLE borrow_records (
    id           INT PRIMARY KEY AUTO_INCREMENT COMMENT '借阅记录ID',
    student_id   INT          NOT NULL COMMENT '学生ID',
    book_id      INT          NOT NULL COMMENT '图书ID',
    borrow_date  DATE         NOT NULL COMMENT '借出日期',
    due_date     DATE         NOT NULL COMMENT '应还日期',
    return_date  DATE         DEFAULT NULL COMMENT '实际归还日期',
    status       VARCHAR(20)  NOT NULL DEFAULT '借阅中' COMMENT '状态：借阅中/已归还/已超期',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    CONSTRAINT fk_borrow_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_borrow_book     FOREIGN KEY (book_id)     REFERENCES books(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='借阅记录表';

-- ------------------------------------------------------------
-- 插入管理员数据（默认账号：admin / 123456）
-- ------------------------------------------------------------
INSERT INTO admin (username, password) VALUES ('admin', '123456');

-- ------------------------------------------------------------
-- 插入图书测试数据（至少 8 本）
-- ------------------------------------------------------------
INSERT INTO books (book_code, book_name, author, publisher, category, total_quantity, available_quantity) VALUES
('B001', 'Java 程序设计',       '张三',   '清华大学出版社',   '计算机',   5, 3),
('B002', '数据库系统概论',       '王珊',   '高等教育出版社',   '计算机',   3, 2),
('B003', '红楼梦',               '曹雪芹', '人民文学出版社',   '文学',     4, 4),
('B004', '西游记',               '吴承恩', '人民文学出版社',   '文学',     3, 2),
('B005', '三国演义',             '罗贯中', '人民文学出版社',   '文学',     3, 1),
('B006', '数据结构',             '严蔚敏', '清华大学出版社',   '计算机',   4, 3),
('B007', '操作系统概念',         'Silberschatz', '机械工业出版社', '计算机', 2, 1),
('B008', '小王子',               '圣埃克苏佩里', '人民文学出版社', '文学', 5, 4),
('B009', 'Python 编程从入门到实践', 'Eric Matthes', '人民邮电出版社', '计算机', 3, 2),
('B010', '活着',                 '余华',   '作家出版社',       '文学',     2, 2);

-- ------------------------------------------------------------
-- 插入学生测试数据（至少 6 个）
-- ------------------------------------------------------------
INSERT INTO students (student_code, name, gender, class_name, phone) VALUES
('S001', '李明',   '男', '计算机2201班', ''),
('S002', '王芳',   '女', '计算机2201班', ''),
('S003', '张伟',   '男', '计算机2202班', ''),
('S004', '刘洋',   '男', '软件工程2201班', ''),
('S005', '陈静',   '女', '软件工程2201班', ''),
('S006', '赵磊',   '男', '计算机2202班', ''),
('S007', '孙丽',   '女', '计算机2201班', ''),
('S008', '周强',   '男', '软件工程2202班', '');

-- ------------------------------------------------------------
-- 插入借阅记录测试数据（已归还、借阅中、超期未还）
-- ------------------------------------------------------------

-- 已归还记录
INSERT INTO borrow_records (student_id, book_id, borrow_date, due_date, return_date, status) VALUES
(1, 1, '2025-09-01', '2025-09-15', '2025-09-10', '已归还'),
(1, 2, '2025-09-05', '2025-09-20', '2025-09-18', '已归还'),
(1, 3, '2025-10-01', '2025-10-15', '2025-10-12', '已归还'),
(2, 1, '2025-09-10', '2025-09-25', '2025-09-22', '已归还'),
(2, 4, '2025-10-05', '2025-10-20', '2025-10-18', '已归还'),
(3, 1, '2025-09-15', '2025-09-30', '2025-09-28', '已归还'),
(3, 5, '2025-10-10', '2025-10-25', '2025-10-20', '已归还'),
(4, 2, '2025-09-20', '2025-10-05', '2025-10-01', '已归还'),
(4, 6, '2025-10-15', '2025-10-30', '2025-10-28', '已归还'),
(5, 3, '2025-09-25', '2025-10-10', '2025-10-08', '已归还'),
(6, 1, '2025-10-01', '2025-10-16', '2025-10-14', '已归还'),
(6, 8, '2025-10-20', '2025-11-04', '2025-11-01', '已归还'),
(7, 9, '2025-10-25', '2025-11-09', '2025-11-05', '已归还'),
(8, 2, '2025-11-01', '2025-11-16', '2025-11-12', '已归还');

-- 借阅中记录（未超期）
INSERT INTO borrow_records (student_id, book_id, borrow_date, due_date, return_date, status) VALUES
(2, 6, '2026-06-15', '2026-07-15', NULL, '借阅中'),
(3, 4, '2026-06-20', '2026-07-20', NULL, '借阅中'),
(5, 1, '2026-06-25', '2026-07-25', NULL, '借阅中'),
(7, 7, '2026-06-28', '2026-07-28', NULL, '借阅中'),
(8, 9, '2026-07-01', '2026-08-01', NULL, '借阅中');

-- 超期未还记录（应还日期早于当前日期，且未归还）
INSERT INTO borrow_records (student_id, book_id, borrow_date, due_date, return_date, status) VALUES
(4, 5, '2026-05-01', '2026-05-31', NULL, '已超期'),
(5, 4, '2026-05-10', '2026-06-10', NULL, '已超期'),
(6, 7, '2026-05-15', '2026-06-15', NULL, '已超期');
