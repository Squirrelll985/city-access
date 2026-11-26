CREATE DATABASE student_management DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE student_management;

CREATE TABLE users (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL UNIQUE,
  password VARCHAR(200) NOT NULL,
  display_name VARCHAR(80) NOT NULL,
  role VARCHAR(20) NOT NULL DEFAULT 'TEACHER',
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  last_login_at DATETIME NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='系统用户';

CREATE TABLE classes (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  class_no VARCHAR(30) NOT NULL UNIQUE,
  class_name VARCHAR(80) NOT NULL,
  grade_year INT NOT NULL,
  major VARCHAR(100) NOT NULL,
  head_teacher VARCHAR(50),
  remark VARCHAR(300),
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_classes_major (major)
) ENGINE=InnoDB COMMENT='班级';

CREATE TABLE students (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  student_no VARCHAR(30) NOT NULL UNIQUE,
  name VARCHAR(50) NOT NULL,
  gender VARCHAR(10) NOT NULL,
  age INT,
  major VARCHAR(100) NOT NULL,
  class_id BIGINT,
  phone VARCHAR(30) NOT NULL,
  email VARCHAR(100),
  admission_date DATE,
  birthday DATE,
  status VARCHAR(20) NOT NULL DEFAULT '在读',
  address VARCHAR(200),
  remark VARCHAR(500),
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_students_class (class_id),
  INDEX idx_students_major (major),
  INDEX idx_students_status (status),
  CONSTRAINT fk_student_class FOREIGN KEY (class_id) REFERENCES classes(id) ON DELETE SET NULL
) ENGINE=InnoDB COMMENT='学生档案';

CREATE TABLE courses (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  course_no VARCHAR(30) NOT NULL UNIQUE,
  course_name VARCHAR(80) NOT NULL,
  credit DECIMAL(4,1) NOT NULL DEFAULT 2.0,
  hours INT NOT NULL DEFAULT 32,
  teacher VARCHAR(50),
  semester VARCHAR(30) NOT NULL,
  course_type VARCHAR(20) NOT NULL DEFAULT '必修',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_courses_semester (semester)
) ENGINE=InnoDB COMMENT='课程';

CREATE TABLE scores (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  student_id BIGINT NOT NULL,
  course_id BIGINT NOT NULL,
  score DECIMAL(5,1) NOT NULL,
  exam_date DATE,
  remark VARCHAR(300),
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_score_student_course (student_id, course_id),
  CONSTRAINT fk_score_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
  CONSTRAINT fk_score_course FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='成绩';

CREATE TABLE operation_logs (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(50),
  module VARCHAR(50),
  action VARCHAR(50),
  detail VARCHAR(1000),
  ip VARCHAR(60),
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_logs_created (created_at)
) ENGINE=InnoDB COMMENT='操作日志';
