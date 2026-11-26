USE gaokao_zy_course;

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS assessment_question (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  question_no   INT          NOT NULL COMMENT '题目编号',
  content       VARCHAR(300) NOT NULL COMMENT '题干',
  options       VARCHAR(500) DEFAULT NULL COMMENT '选项配置',
  dimension     VARCHAR(10)  NOT NULL COMMENT '维度 EI/SN/TF/JP',
  positive_pole VARCHAR(2)   NOT NULL COMMENT '正向选项对应的字母 I/N/F/J',
  sort          INT          NOT NULL DEFAULT 0 COMMENT '题目顺序',
  PRIMARY KEY (id),
  UNIQUE KEY uk_question_no (question_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='测评题目表';

CREATE TABLE IF NOT EXISTS assessment_answer (
  id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  result_id   BIGINT      DEFAULT NULL COMMENT '所属测评结果ID',
  user_id     BIGINT      NOT NULL COMMENT '用户编号',
  question_no INT         NOT NULL COMMENT '题目编号',
  option_code VARCHAR(2)  NOT NULL COMMENT '所选选项 A-E',
  score       INT         NOT NULL DEFAULT 0 COMMENT '该题得分（-2 ~ 2）',
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '作答时间',
  PRIMARY KEY (id),
  KEY idx_answer_user (user_id),
  KEY idx_answer_result (result_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='用户答题记录表';

CREATE TABLE IF NOT EXISTS assessment_result (
  id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id       BIGINT      NOT NULL COMMENT '用户编号',
  type_code     VARCHAR(10) NOT NULL COMMENT '类型编码，如 I-N-F-J',
  type_name     VARCHAR(50) DEFAULT NULL COMMENT '类型名称，如 内倾·直觉·情感·判断',
  trait_summary TEXT        COMMENT '性格类型总结',
  pref_summary  TEXT        COMMENT '个人偏好总结',
  major_suggest TEXT        COMMENT '适配专业推荐',
  dim_scores    VARCHAR(200) DEFAULT NULL COMMENT '各维度得分，形如 EI:3,SN:-2',
  created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
  PRIMARY KEY (id),
  KEY idx_result_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='测评结果表';
