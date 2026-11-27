-- ============================================================
-- 在线考试系统 建表脚本（第 1 周）
-- MySQL 8.0 / InnoDB / utf8mb4
-- 共 13 张表，与《过程记录册》第一章 1.3 对应
-- 约定：id 为 BIGINT 雪花（应用侧生成），统一带 create_time / update_time / deleted
-- ============================================================

CREATE DATABASE IF NOT EXISTS exam_system
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE exam_system;

-- ---------- 用户域 ----------

CREATE TABLE sys_user (
  id            BIGINT UNSIGNED NOT NULL COMMENT '雪花 id',
  username      VARCHAR(32)  NOT NULL COMMENT '登录名',
  password      VARCHAR(100) NOT NULL COMMENT 'BCrypt 密文，禁止明文',
  real_name     VARCHAR(32)  NOT NULL COMMENT '姓名',
  status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1 正常 0 停用',
  last_login_at DATETIME     NULL COMMENT '最后登录时间',
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 正常 1 已删',
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username),
  KEY idx_status (status)
) ENGINE=InnoDB COMMENT='用户';

CREATE TABLE sys_role (
  id          BIGINT UNSIGNED NOT NULL,
  code        VARCHAR(16) NOT NULL COMMENT 'ADMIN / TEACHER / STUDENT',
  name        VARCHAR(32) NOT NULL,
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_code (code)
) ENGINE=InnoDB COMMENT='角色字典';

CREATE TABLE sys_user_role (
  user_id     BIGINT UNSIGNED NOT NULL,
  role_id     BIGINT UNSIGNED NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id, role_id),
  KEY idx_role (role_id)
) ENGINE=InnoDB COMMENT='用户-角色关联';

-- ---------- 题库域 ----------

CREATE TABLE question_category (
  id          BIGINT UNSIGNED NOT NULL,
  parent_id   BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0 表示根',
  name        VARCHAR(64) NOT NULL,
  sort        INT         NOT NULL DEFAULT 0,
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_parent (parent_id, sort)
) ENGINE=InnoDB COMMENT='题目分类';

CREATE TABLE question (
  id          BIGINT UNSIGNED NOT NULL,
  category_id BIGINT UNSIGNED NOT NULL,
  type        TINYINT         NOT NULL COMMENT '1 单选 2 多选 3 判断 4 填空（字典，不用 ENUM）',
  stem        VARCHAR(1000)   NOT NULL COMMENT '题干；与 type+category 组成查重键',
  answer      VARCHAR(2000)   NOT NULL COMMENT '标准答案：选项 label 逗号连接，或填空文本',
  score       DECIMAL(6,1)    NOT NULL DEFAULT 0.0 COMMENT '建议分值',
  analysis    VARCHAR(1000)   NULL COMMENT '解析',
  difficulty  TINYINT         NOT NULL DEFAULT 2 COMMENT '1 易 2 中 3 难',
  created_by  BIGINT UNSIGNED NOT NULL,
  create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_cat_type (category_id, type, deleted),
  KEY idx_stem (stem(64)) COMMENT '导入查重与关键字检索'
) ENGINE=InnoDB COMMENT='题目';

CREATE TABLE question_option (
  id          BIGINT UNSIGNED NOT NULL,
  question_id BIGINT UNSIGNED NOT NULL,
  label       CHAR(1)         NOT NULL COMMENT 'A/B/C/D；判断题固定 A、B',
  content     VARCHAR(500)    NOT NULL,
  is_correct  TINYINT         NOT NULL DEFAULT 0,
  sort        INT             NOT NULL DEFAULT 0,
  create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_question_label (question_id, label)
) ENGINE=InnoDB COMMENT='题目选项';

-- ---------- 试卷域 ----------

CREATE TABLE paper (
  id          BIGINT UNSIGNED NOT NULL,
  title       VARCHAR(128)    NOT NULL,
  total_score DECIMAL(6,1)    NOT NULL DEFAULT 0.0 COMMENT '设定总分',
  rule_json   JSON            NULL COMMENT '按比例抽题规则，如 {"单选题":8,"多选题":4,"判断题":8}',
  status      TINYINT         NOT NULL DEFAULT 0 COMMENT '0 草稿 1 已发布',
  created_by  BIGINT UNSIGNED NOT NULL,
  create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_status (status, deleted)
) ENGINE=InnoDB COMMENT='试卷';

CREATE TABLE paper_question (
  id            BIGINT UNSIGNED NOT NULL,
  paper_id      BIGINT UNSIGNED NOT NULL,
  question_id   BIGINT UNSIGNED NOT NULL,
  score         DECIMAL(6,1)    NOT NULL COMMENT '本卷该题分值',
  sort          INT             NOT NULL DEFAULT 0,
  stem_snapshot VARCHAR(1000)   NOT NULL COMMENT '抽题时题干快照，题库改动不影响历史试卷',
  create_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       TINYINT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_paper_question (paper_id, question_id) COMMENT '同一试卷内题目不重复',
  KEY idx_paper_sort (paper_id, sort)
) ENGINE=InnoDB COMMENT='试卷-题目';

-- ---------- 考试域 ----------

CREATE TABLE exam (
  id           BIGINT UNSIGNED NOT NULL,
  paper_id     BIGINT UNSIGNED NOT NULL,
  title        VARCHAR(128)    NOT NULL,
  start_time   DATETIME        NOT NULL,
  end_time     DATETIME        NOT NULL,
  duration_min INT             NOT NULL COMMENT '单人所给时长（分钟）',
  status       TINYINT         NOT NULL DEFAULT 0 COMMENT '0 未开始 1 进行中 2 已结束 3 已锁卷',
  create_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted      TINYINT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_time (start_time, end_time),
  KEY idx_paper (paper_id)
) ENGINE=InnoDB COMMENT='考试场次';

CREATE TABLE exam_student (
  id          BIGINT UNSIGNED NOT NULL,
  exam_id     BIGINT UNSIGNED NOT NULL,
  user_id     BIGINT UNSIGNED NOT NULL,
  start_at    DATETIME        NULL COMMENT '开考时间',
  deadline    DATETIME        NULL COMMENT '按人限时的截止时间',
  submit_at   DATETIME        NULL COMMENT '交卷时间',
  status      TINYINT         NOT NULL DEFAULT 0 COMMENT '0 未开考 1 作答中 2 已交卷 3 超时锁卷',
  create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_exam_user (exam_id, user_id) COMMENT '从库层面挡住重复开考',
  KEY idx_user (user_id)
) ENGINE=InnoDB COMMENT='考生开考记录';

CREATE TABLE answer_record (
  id              BIGINT UNSIGNED NOT NULL,
  exam_student_id BIGINT UNSIGNED NOT NULL,
  question_id     BIGINT UNSIGNED NOT NULL,
  answer          VARCHAR(2000)   NULL COMMENT '作答内容',
  score           DECIMAL(6,1)    NULL COMMENT '得分，未判为 NULL',
  graded          TINYINT         NOT NULL DEFAULT 0 COMMENT '0 未判 1 自动判 2 人工改',
  create_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted         TINYINT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_student_question (exam_student_id, question_id) COMMENT '同一题只保留一条作答',
  KEY idx_question (question_id)
) ENGINE=InnoDB COMMENT='作答记录';

CREATE TABLE score_record (
  id              BIGINT UNSIGNED NOT NULL,
  exam_student_id BIGINT UNSIGNED NOT NULL,
  objective_score DECIMAL(6,1)    NOT NULL DEFAULT 0.0 COMMENT '客观题得分',
  subjective_score DECIMAL(6,1)   NOT NULL DEFAULT 0.0 COMMENT '主观题得分',
  total_score     DECIMAL(6,1)    NOT NULL DEFAULT 0.0 COMMENT '总分',
  passed          TINYINT         NOT NULL DEFAULT 0,
  graded_at       DATETIME        NULL,
  create_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted         TINYINT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_exam_student (exam_student_id) COMMENT '一场考试一条成绩',
  KEY idx_total (total_score)
) ENGINE=InnoDB COMMENT='成绩';

-- ---------- 审计 ----------

CREATE TABLE operation_log (
  id          BIGINT UNSIGNED NOT NULL,
  user_id     BIGINT UNSIGNED NOT NULL,
  action      VARCHAR(32)     NOT NULL COMMENT 'LOGIN / LOGOUT / GRADE / ADJUST_SCORE / IMPORT ...',
  target_type VARCHAR(32)     NULL COMMENT 'USER / QUESTION / PAPER / SCORE',
  target_id   BIGINT UNSIGNED NULL,
  detail      JSON            NULL,
  ip          VARCHAR(45)     NULL,
  create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_user_time (user_id, create_time),
  KEY idx_action (action, create_time)
) ENGINE=InnoDB COMMENT='关键操作审计';
