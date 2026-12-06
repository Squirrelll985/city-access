-- 校园自习室座位预约系统 数据库初始化脚本
-- MySQL 8.0

DROP DATABASE IF EXISTS study_room_system;
CREATE DATABASE study_room_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE study_room_system;

-- 用户表
CREATE TABLE users (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL UNIQUE COMMENT '学号或管理员账号',
    password    VARCHAR(64)  NOT NULL COMMENT '密码(MD5)',
    name        VARCHAR(50)  NOT NULL COMMENT '姓名',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    role        ENUM('STUDENT', 'ADMIN') NOT NULL DEFAULT 'STUDENT',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 自习室表
CREATE TABLE study_rooms (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL COMMENT '自习室名称',
    location    VARCHAR(200) NOT NULL COMMENT '位置',
    open_time   TIME         NOT NULL COMMENT '开放时间',
    close_time  TIME         NOT NULL COMMENT '关闭时间',
    status      ENUM('OPEN', 'CLOSED') NOT NULL DEFAULT 'OPEN',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 座位表
CREATE TABLE seats (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    room_id     INT          NOT NULL,
    seat_no     VARCHAR(20)  NOT NULL COMMENT '座位号',
    status      ENUM('NORMAL', 'REPAIR') NOT NULL DEFAULT 'NORMAL',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_room_seat (room_id, seat_no),
    CONSTRAINT fk_seat_room FOREIGN KEY (room_id) REFERENCES study_rooms(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 预约表
CREATE TABLE reservations (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    user_id      INT          NOT NULL,
    room_id      INT          NOT NULL,
    seat_id      INT          NOT NULL,
    reserve_date DATE         NOT NULL COMMENT '预约日期',
    start_time   TIME         NOT NULL COMMENT '开始时间',
    end_time     TIME         NOT NULL COMMENT '结束时间',
    status       ENUM('RESERVED', 'CANCELLED', 'FINISHED') NOT NULL DEFAULT 'RESERVED',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_res_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_res_room FOREIGN KEY (room_id) REFERENCES study_rooms(id),
    CONSTRAINT fk_res_seat FOREIGN KEY (seat_id) REFERENCES seats(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ========== 初始化用户 ==========
-- 密码 admin123 的 MD5: 0192023a7bbd73250516f069df18b500
-- 密码 123456 的 MD5: e10adc3949ba59abbe56e057f20f883e
INSERT INTO users (username, password, name, phone, role) VALUES
('admin',   '0192023a7bbd73250516f069df18b500', '系统管理员', '00000000000', 'ADMIN'),
('2023001', 'e10adc3949ba59abbe56e057f20f883e', '张三',       '00000111111', 'STUDENT'),
('2023002', 'e10adc3949ba59abbe56e057f20f883e', '李四',       '00000222222', 'STUDENT'),
('2023003', 'e10adc3949ba59abbe56e057f20f883e', '王五',       '00000333333', 'STUDENT');

-- ========== 初始化自习室 ==========
INSERT INTO study_rooms (name, location, open_time, close_time, status) VALUES
('图书馆一楼自习室', '图书馆一楼东侧', '07:00:00', '22:00:00', 'OPEN'),
('教学楼A栋301',    '教学楼A栋3楼',   '08:00:00', '21:00:00', 'OPEN'),
('学生活动中心阅览室', '学生活动中心2楼', '09:00:00', '20:00:00', 'OPEN');

-- ========== 初始化座位（每个自习室24个座位）==========
-- 图书馆一楼自习室 (room_id=1)
INSERT INTO seats (room_id, seat_no, status) VALUES
(1,'A01','NORMAL'),(1,'A02','NORMAL'),(1,'A03','NORMAL'),(1,'A04','NORMAL'),
(1,'A05','NORMAL'),(1,'A06','NORMAL'),(1,'A07','NORMAL'),(1,'A08','NORMAL'),
(1,'A09','NORMAL'),(1,'A10','NORMAL'),(1,'A11','NORMAL'),(1,'A12','NORMAL'),
(1,'B01','NORMAL'),(1,'B02','NORMAL'),(1,'B03','NORMAL'),(1,'B04','NORMAL'),
(1,'B05','NORMAL'),(1,'B06','NORMAL'),(1,'B07','NORMAL'),(1,'B08','NORMAL'),
(1,'B09','NORMAL'),(1,'B10','NORMAL'),(1,'B11','REPAIR'),(1,'B12','NORMAL');

-- 教学楼A栋301 (room_id=2)
INSERT INTO seats (room_id, seat_no, status) VALUES
(2,'C01','NORMAL'),(2,'C02','NORMAL'),(2,'C03','NORMAL'),(2,'C04','NORMAL'),
(2,'C05','NORMAL'),(2,'C06','NORMAL'),(2,'C07','NORMAL'),(2,'C08','NORMAL'),
(2,'C09','NORMAL'),(2,'C10','NORMAL'),(2,'C11','NORMAL'),(2,'C12','NORMAL'),
(2,'D01','NORMAL'),(2,'D02','NORMAL'),(2,'D03','NORMAL'),(2,'D04','NORMAL'),
(2,'D05','NORMAL'),(2,'D06','NORMAL'),(2,'D07','REPAIR'),(2,'D08','NORMAL'),
(2,'D09','NORMAL'),(2,'D10','NORMAL'),(2,'D11','NORMAL'),(2,'D12','NORMAL');

-- 学生活动中心阅览室 (room_id=3)
INSERT INTO seats (room_id, seat_no, status) VALUES
(3,'E01','NORMAL'),(3,'E02','NORMAL'),(3,'E03','NORMAL'),(3,'E04','NORMAL'),
(3,'E05','NORMAL'),(3,'E06','NORMAL'),(3,'E07','NORMAL'),(3,'E08','NORMAL'),
(3,'E09','NORMAL'),(3,'E10','NORMAL'),(3,'E11','NORMAL'),(3,'E12','NORMAL'),
(3,'F01','NORMAL'),(3,'F02','NORMAL'),(3,'F03','NORMAL'),(3,'F04','NORMAL'),
(3,'F05','NORMAL'),(3,'F06','NORMAL'),(3,'F07','NORMAL'),(3,'F08','NORMAL'),
(3,'F09','NORMAL'),(3,'F10','NORMAL'),(3,'F11','NORMAL'),(3,'F12','NORMAL');

-- ========== 初始化历史预约数据（用于统计和AI预测）==========
INSERT INTO reservations (user_id, room_id, seat_id, reserve_date, start_time, end_time, status) VALUES
-- 图书馆历史预约
(2, 1, 1,  DATE_SUB(CURDATE(), INTERVAL 7 DAY), '08:00:00', '10:00:00', 'FINISHED'),
(2, 1, 2,  DATE_SUB(CURDATE(), INTERVAL 7 DAY), '14:00:00', '16:00:00', 'FINISHED'),
(3, 1, 3,  DATE_SUB(CURDATE(), INTERVAL 6 DAY), '09:00:00', '11:00:00', 'FINISHED'),
(3, 1, 4,  DATE_SUB(CURDATE(), INTERVAL 6 DAY), '14:00:00', '17:00:00', 'FINISHED'),
(4, 1, 5,  DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00', '12:00:00', 'FINISHED'),
(2, 1, 6,  DATE_SUB(CURDATE(), INTERVAL 5 DAY), '13:00:00', '15:00:00', 'FINISHED'),
(3, 1, 7,  DATE_SUB(CURDATE(), INTERVAL 4 DAY), '10:00:00', '12:00:00', 'FINISHED'),
(4, 1, 8,  DATE_SUB(CURDATE(), INTERVAL 4 DAY), '15:00:00', '17:00:00', 'FINISHED'),
(2, 1, 9,  DATE_SUB(CURDATE(), INTERVAL 3 DAY), '08:00:00', '10:00:00', 'FINISHED'),
(3, 1, 10, DATE_SUB(CURDATE(), INTERVAL 3 DAY), '14:00:00', '16:00:00', 'FINISHED'),
(4, 1, 13, DATE_SUB(CURDATE(), INTERVAL 2 DAY), '09:00:00', '11:00:00', 'FINISHED'),
(2, 1, 14, DATE_SUB(CURDATE(), INTERVAL 2 DAY), '16:00:00', '18:00:00', 'FINISHED'),
(3, 1, 15, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '08:00:00', '10:00:00', 'FINISHED'),
(4, 1, 16, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '14:00:00', '16:00:00', 'FINISHED'),
-- 教学楼历史预约
(2, 2, 25, DATE_SUB(CURDATE(), INTERVAL 7 DAY), '09:00:00', '11:00:00', 'FINISHED'),
(3, 2, 26, DATE_SUB(CURDATE(), INTERVAL 6 DAY), '10:00:00', '12:00:00', 'FINISHED'),
(4, 2, 27, DATE_SUB(CURDATE(), INTERVAL 5 DAY), '14:00:00', '16:00:00', 'FINISHED'),
(2, 2, 28, DATE_SUB(CURDATE(), INTERVAL 4 DAY), '08:00:00', '10:00:00', 'FINISHED'),
(3, 2, 29, DATE_SUB(CURDATE(), INTERVAL 3 DAY), '13:00:00', '15:00:00', 'FINISHED'),
(4, 2, 30, DATE_SUB(CURDATE(), INTERVAL 2 DAY), '09:00:00', '11:00:00', 'FINISHED'),
(2, 2, 31, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '14:00:00', '16:00:00', 'FINISHED'),
-- 活动中心历史预约
(3, 3, 49, DATE_SUB(CURDATE(), INTERVAL 7 DAY), '10:00:00', '12:00:00', 'FINISHED'),
(4, 3, 50, DATE_SUB(CURDATE(), INTERVAL 6 DAY), '14:00:00', '16:00:00', 'FINISHED'),
(2, 3, 51, DATE_SUB(CURDATE(), INTERVAL 5 DAY), '09:00:00', '11:00:00', 'FINISHED'),
(3, 3, 52, DATE_SUB(CURDATE(), INTERVAL 4 DAY), '15:00:00', '17:00:00', 'FINISHED'),
(4, 3, 53, DATE_SUB(CURDATE(), INTERVAL 3 DAY), '08:00:00', '10:00:00', 'FINISHED'),
(2, 3, 54, DATE_SUB(CURDATE(), INTERVAL 2 DAY), '13:00:00', '15:00:00', 'FINISHED'),
(3, 3, 55, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '10:00:00', '12:00:00', 'FINISHED'),
-- 未来有效预约（用于演示）
(2, 1, 17, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '08:00:00', '10:00:00', 'RESERVED'),
(3, 1, 18, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '14:00:00', '16:00:00', 'RESERVED'),
(4, 2, 32, DATE_ADD(CURDATE(), INTERVAL 2 DAY), '09:00:00', '11:00:00', 'RESERVED'),
(2, 3, 56, DATE_ADD(CURDATE(), INTERVAL 2 DAY), '13:00:00', '15:00:00', 'RESERVED'),
-- 已取消预约（不参与冲突）
(2, 1, 19, DATE_ADD(CURDATE(), INTERVAL 3 DAY), '08:00:00', '10:00:00', 'CANCELLED');
