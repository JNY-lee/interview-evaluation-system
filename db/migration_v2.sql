-- ============================================================
-- v2 升级脚本：多题型 + 学生状态 + 会话题目计划表
-- 适用：已经在使用 v1 数据库（interview_system）的环境
-- 特点：只加字段/表/题目，不删除已有数据；可重复执行
-- ============================================================
USE interview_system;
SET NAMES utf8mb4;

-- 1. question：题型、选项、正确答案 ---------------------------------
-- question_type：SINGLE_CHOICE / MULTIPLE_CHOICE / TRUE_FALSE / SHORT_ANSWER
SET @has_question_type := (
  SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'question' AND column_name = 'question_type'
);
SET @sql_question_type := IF(@has_question_type = 0,
  'ALTER TABLE question ADD COLUMN question_type VARCHAR(20) NOT NULL DEFAULT ''SHORT_ANSWER'' COMMENT ''题型：SINGLE_CHOICE/MULTIPLE_CHOICE/TRUE_FALSE/SHORT_ANSWER'' AFTER difficulty',
  'SELECT 1');
PREPARE stmt FROM @sql_question_type; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @has_options := (
  SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'question' AND column_name = 'options'
);
SET @sql_options := IF(@has_options = 0,
  'ALTER TABLE question ADD COLUMN options TEXT NULL COMMENT ''选择题选项，JSON 数组字符串'' AFTER question_type',
  'SELECT 1');
PREPARE stmt FROM @sql_options; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @has_correct_answer := (
  SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'question' AND column_name = 'correct_answer'
);
SET @sql_correct_answer := IF(@has_correct_answer = 0,
  'ALTER TABLE question ADD COLUMN correct_answer VARCHAR(255) NULL COMMENT ''客观题正确答案，如 A / A,C / T'' AFTER options',
  'SELECT 1');
PREPARE stmt FROM @sql_correct_answer; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 已有 40 道题统一按简答题处理，不需要改动内容
UPDATE question SET question_type = 'SHORT_ANSWER' WHERE question_type IS NULL OR question_type = '';

-- 2. sys_user：在读/毕业状态 ----------------------------------------
-- status：1 在读/正常，0 已毕业/停用
SET @has_status := (
  SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'status'
);
SET @sql_status := IF(@has_status = 0,
  'ALTER TABLE sys_user ADD COLUMN status TINYINT NOT NULL DEFAULT 1 COMMENT ''状态：1在读 0已毕业/停用'' AFTER role',
  'SELECT 1');
PREPARE stmt FROM @sql_status; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE sys_user SET status = 1 WHERE status IS NULL;

-- 3. 每场面试的题目计划表 ------------------------------------------
CREATE TABLE IF NOT EXISTS interview_session_question (
  id                BIGINT    NOT NULL AUTO_INCREMENT COMMENT '主键',
  session_id        BIGINT    NOT NULL COMMENT '所属面试会话',
  question_id       BIGINT    NOT NULL COMMENT '题目',
  sequence_no       INT       NOT NULL COMMENT '本场第几题（从 1 开始）',
  target_difficulty TINYINT   DEFAULT NULL COMMENT '选题时目标难度',
  created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_session_seq (session_id, sequence_no),
  KEY idx_sq_session (session_id),
  CONSTRAINT fk_sq_session FOREIGN KEY (session_id) REFERENCES interview_session (id),
  CONSTRAINT fk_sq_question FOREIGN KEY (question_id) REFERENCES question (id)
) ENGINE=InnoDB COMMENT='每场面试的题目计划';

-- 4. 补充客观题种子（仅当题干不存在时插入，可重复执行） --------------
-- Java 后端
INSERT INTO question (direction_id, category, difficulty, content, reference_answer, score_points, question_type, options, correct_answer)
SELECT 1, '基础', 1, 'Java 中下列哪个是基本数据类型？',
       '正确答案：B。int 是基本数据类型，String、ArrayList、Integer 都是引用类型。', '', 'SINGLE_CHOICE',
       '["A. String","B. int","C. ArrayList","D. Integer"]', 'B'
WHERE NOT EXISTS (SELECT 1 FROM question WHERE content = 'Java 中下列哪个是基本数据类型？');

INSERT INTO question (direction_id, category, difficulty, content, reference_answer, score_points, question_type, options, correct_answer)
SELECT 1, '进阶', 2, '以下哪些属于 Spring 框架的核心能力？',
       '正确答案：A、B、C。IOC、AOP、自动装配都是 Spring 核心能力，前端路由不属于后端框架。', '', 'MULTIPLE_CHOICE',
       '["A. IOC","B. AOP","C. 自动装配","D. 前端路由"]', 'A,B,C'
WHERE NOT EXISTS (SELECT 1 FROM question WHERE content = '以下哪些属于 Spring 框架的核心能力？');

INSERT INTO question (direction_id, category, difficulty, content, reference_answer, score_points, question_type, options, correct_answer)
SELECT 1, '基础', 2, 'HashMap 是线程安全的。',
       '正确答案：B（错）。HashMap 非线程安全，多线程并发写可能覆盖数据；可用 ConcurrentHashMap。', '', 'TRUE_FALSE',
       '["A. 对","B. 错"]', 'B'
WHERE NOT EXISTS (SELECT 1 FROM question WHERE content = 'HashMap 是线程安全的。');

-- 前端开发
INSERT INTO question (direction_id, category, difficulty, content, reference_answer, score_points, question_type, options, correct_answer)
SELECT 2, '基础', 2, '以下哪个不是 JavaScript 的基本数据类型？',
       '正确答案：C。数组属于 Object 引用类型，其余 number/string/boolean 是基本类型。', '', 'SINGLE_CHOICE',
       '["A. number","B. string","C. array","D. boolean"]', 'C'
WHERE NOT EXISTS (SELECT 1 FROM question WHERE content = '以下哪个不是 JavaScript 的基本数据类型？');

INSERT INTO question (direction_id, category, difficulty, content, reference_answer, score_points, question_type, options, correct_answer)
SELECT 2, '进阶', 3, '以下哪些属于 Vue3 的响应式能力？',
       '正确答案：A、B、C。Proxy 代理、依赖收集、监听新增/删除属性都属于 Vue3 响应式；defineProperty 是 Vue2 的方案。', '', 'MULTIPLE_CHOICE',
       '["A. Proxy 代理","B. 依赖收集","C. 监听新增/删除属性","D. defineProperty"]', 'A,B,C'
WHERE NOT EXISTS (SELECT 1 FROM question WHERE content = '以下哪些属于 Vue3 的响应式能力？');

-- 软件测试
INSERT INTO question (direction_id, category, difficulty, content, reference_answer, score_points, question_type, options, correct_answer)
SELECT 3, '基础', 2, '边界值分析只需要测试边界上的一个点。',
       '正确答案：B（错）。边界值通常取边界本身及边界上下各一个点，缺陷更容易集中在边界附近。', '', 'TRUE_FALSE',
       '["A. 对","B. 错"]', 'B'
WHERE NOT EXISTS (SELECT 1 FROM question WHERE content = '边界值分析只需要测试边界上的一个点。');

INSERT INTO question (direction_id, category, difficulty, content, reference_answer, score_points, question_type, options, correct_answer)
SELECT 3, '基础', 1, '一条测试用例中，最关键的组成部分是？',
       '正确答案：C。预期结果是判断用例通过/失败的核心，其余是执行条件与过程。', '', 'SINGLE_CHOICE',
       '["A. 用例编号","B. 测试步骤","C. 预期结果","D. 所属模块"]', 'C'
WHERE NOT EXISTS (SELECT 1 FROM question WHERE content = '一条测试用例中，最关键的组成部分是？');

-- 大数据开发
INSERT INTO question (direction_id, category, difficulty, content, reference_answer, score_points, question_type, options, correct_answer)
SELECT 4, '基础', 3, '以下哪些属于 Hadoop 生态组件？',
       '正确答案：A、B、C。HDFS、MapReduce、YARN 都属于 Hadoop 生态；Vue 是前端框架。', '', 'MULTIPLE_CHOICE',
       '["A. HDFS","B. MapReduce","C. YARN","D. Vue"]', 'A,B,C'
WHERE NOT EXISTS (SELECT 1 FROM question WHERE content = '以下哪些属于 Hadoop 生态组件？');

INSERT INTO question (direction_id, category, difficulty, content, reference_answer, score_points, question_type, options, correct_answer)
SELECT 4, '进阶', 2, 'Spark 的转换算子是惰性的，遇到行动算子才会真正计算。',
       '正确答案：A（对）。转换算子只记录血缘，遇到 collect/count 等行动算子才触发作业执行。', '', 'TRUE_FALSE',
       '["A. 对","B. 错"]', 'A'
WHERE NOT EXISTS (SELECT 1 FROM question WHERE content = 'Spark 的转换算子是惰性的，遇到行动算子才会真正计算。');
