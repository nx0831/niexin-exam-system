-- 在线考试系统建表脚本
-- 与第一周记录册设计的 12 张核心表保持一致，另补 2 张实现阶段需要的表：
-- token_blacklist 用于令牌失效，wrong_question 用于参考视频里的错题本增强功能。
CREATE DATABASE IF NOT EXISTS exam_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE exam_db;

-- 1. 用户与角色
CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(64) NOT NULL UNIQUE,
  password_hash VARCHAR(128),
  role VARCHAR(16) NOT NULL,
  deleted INT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS sys_role (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  role_code VARCHAR(32) NOT NULL UNIQUE,
  role_name VARCHAR(64) NOT NULL
);

CREATE TABLE IF NOT EXISTS sys_user_role (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  UNIQUE KEY uk_user_role (user_id, role_id)
);

-- 2. 题目与分类
CREATE TABLE IF NOT EXISTS question_category (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(64) NOT NULL UNIQUE,
  deleted INT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS question (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  category_id BIGINT,
  content VARCHAR(500) NOT NULL,
  type VARCHAR(16) NOT NULL,
  answer VARCHAR(64),
  score DECIMAL(6,2) DEFAULT 1.00,
  deleted INT DEFAULT 0,
  UNIQUE KEY uk_content (content(255))
);

CREATE TABLE IF NOT EXISTS question_option (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  question_id BIGINT NOT NULL,
  option_key VARCHAR(8) NOT NULL,
  option_text VARCHAR(500),
  UNIQUE KEY uk_question_option (question_id, option_key)
);

-- 3. 试卷
CREATE TABLE IF NOT EXISTS paper (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(128) NOT NULL,
  total_score DECIMAL(6,2) NOT NULL,
  duration_minutes INT DEFAULT 60,
  deleted INT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS paper_question (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  paper_id BIGINT NOT NULL,
  question_id BIGINT NOT NULL,
  score_snapshot DECIMAL(6,2) NOT NULL
);

-- 4. 考试与作答
CREATE TABLE IF NOT EXISTS exam (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  paper_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  start_time DATETIME NOT NULL,
  end_time DATETIME NOT NULL,
  status VARCHAR(16) DEFAULT 'ongoing',
  submit_time DATETIME,
  UNIQUE KEY uk_user_paper (user_id, paper_id)
);

CREATE TABLE IF NOT EXISTS exam_answer (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  record_id BIGINT NOT NULL,
  question_id BIGINT NOT NULL,
  answer TEXT,
  score DECIMAL(6,2) DEFAULT 0.00
);

CREATE TABLE IF NOT EXISTS exam_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  exam_id BIGINT,
  paper_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  score DECIMAL(6,2),
  objective_score DECIMAL(6,2),
  subjective_score DECIMAL(6,2),
  submit_time DATETIME,
  status VARCHAR(16) DEFAULT 'submitted'
);

-- 5. 文件与鉴权
CREATE TABLE IF NOT EXISTS file_object (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  object_key VARCHAR(256) NOT NULL UNIQUE,
  bucket VARCHAR(64) NOT NULL,
  original_name VARCHAR(128),
  size BIGINT,
  created_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS token_blacklist (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  token VARCHAR(256) NOT NULL UNIQUE,
  created_at DATETIME NOT NULL
);

-- 6. 增强功能：错题本
CREATE TABLE IF NOT EXISTS wrong_question (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  paper_id BIGINT NOT NULL,
  question_id BIGINT NOT NULL,
  answer TEXT,
  correct_answer VARCHAR(64),
  wrong_time DATETIME NOT NULL
);
