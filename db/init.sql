-- ============================================================
-- 课题五：智能模拟面试评测系统  初始化脚本
-- 用法：mysql -u root -p < init.sql
-- 说明：一键建库 + 10 张表 + 种子数据（4 岗位 × 10 题 + 9 道客观题 + 7 账号 + 2 条历史记录）
-- ============================================================

SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS interview_system
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE interview_system;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS question_import_log;
DROP TABLE IF EXISTS evaluation_item;
DROP TABLE IF EXISTS evaluation;
DROP TABLE IF EXISTS interview_answer;
DROP TABLE IF EXISTS interview_session_question;
DROP TABLE IF EXISTS interview_session;
DROP TABLE IF EXISTS question_followup;
DROP TABLE IF EXISTS question;
DROP TABLE IF EXISTS job_direction;
DROP TABLE IF EXISTS sys_user;
SET FOREIGN_KEY_CHECKS = 1;

-- 1. 用户表
CREATE TABLE sys_user (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  username    VARCHAR(50)  NOT NULL COMMENT '登录名',
  password    VARCHAR(100) NOT NULL COMMENT '密码（课程项目明文，生产应用 BCrypt）',
  real_name   VARCHAR(50)  NOT NULL COMMENT '姓名',
  role        TINYINT      NOT NULL DEFAULT 2 COMMENT '角色：1教师/管理员，2学生',
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1在读 0已毕业/停用',
  class_name  VARCHAR(50)  DEFAULT NULL COMMENT '班级',
  created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB COMMENT='用户表';

-- 2. 岗位方向
CREATE TABLE job_direction (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  name        VARCHAR(50)  NOT NULL COMMENT '岗位方向名称',
  description VARCHAR(255) DEFAULT NULL COMMENT '方向说明',
  round_count TINYINT      NOT NULL DEFAULT 1 COMMENT '默认轮次数',
  created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_direction_name (name)
) ENGINE=InnoDB COMMENT='岗位方向表';

-- 3. 面试题
CREATE TABLE question (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  direction_id     BIGINT       NOT NULL COMMENT '所属岗位方向',
  category         VARCHAR(30)  NOT NULL COMMENT '题目分类，如 基础/进阶/场景',
  difficulty       TINYINT      NOT NULL DEFAULT 2 COMMENT '难度：1易 2中 3难',
  question_type    VARCHAR(20)  NOT NULL DEFAULT 'SHORT_ANSWER' COMMENT '题型：SINGLE_CHOICE/MULTIPLE_CHOICE/TRUE_FALSE/SHORT_ANSWER',
  options          TEXT         DEFAULT NULL COMMENT '选择题选项，JSON 数组字符串',
  correct_answer   VARCHAR(255) DEFAULT NULL COMMENT '客观题正确答案，如 A / A,C',
  content          TEXT         NOT NULL COMMENT '题干',
  reference_answer TEXT         NOT NULL COMMENT '参考答案',
  score_points     VARCHAR(255) NOT NULL COMMENT '评分要点（关键词，逗号分隔）',
  created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_direction (direction_id),
  CONSTRAINT fk_question_direction FOREIGN KEY (direction_id) REFERENCES job_direction (id)
) ENGINE=InnoDB COMMENT='面试题表';

-- 4. 追问链
CREATE TABLE question_followup (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  question_id      BIGINT       NOT NULL COMMENT '所属题目',
  trigger_keyword  VARCHAR(50)  NOT NULL COMMENT '触发关键词',
  followup_content VARCHAR(500) NOT NULL COMMENT '追问内容',
  PRIMARY KEY (id),
  KEY idx_followup_question (question_id),
  CONSTRAINT fk_followup_question FOREIGN KEY (question_id) REFERENCES question (id)
) ENGINE=InnoDB COMMENT='追问链表';

-- 5. 面试会话
CREATE TABLE interview_session (
  id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id      BIGINT       NOT NULL COMMENT '学生用户',
  direction_id BIGINT       NOT NULL COMMENT '面试岗位方向',
  round_no     TINYINT      NOT NULL DEFAULT 1 COMMENT '面试轮次',
  status       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1进行中 2已结束 3已评分',
  start_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '开始时间',
  end_time     DATETIME     DEFAULT NULL COMMENT '结束时间',
  total_score  DECIMAL(5,2) DEFAULT NULL COMMENT '总分',
  PRIMARY KEY (id),
  KEY idx_session_user (user_id),
  KEY idx_session_direction (direction_id),
  CONSTRAINT fk_session_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
  CONSTRAINT fk_session_direction FOREIGN KEY (direction_id) REFERENCES job_direction (id)
) ENGINE=InnoDB COMMENT='面试会话表';

-- 5.1 每场面试的题目计划（自适应出题）
CREATE TABLE interview_session_question (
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

-- 6. 逐题作答
CREATE TABLE interview_answer (
  id          BIGINT    NOT NULL AUTO_INCREMENT COMMENT '主键',
  session_id  BIGINT    NOT NULL COMMENT '所属会话',
  question_id BIGINT    NOT NULL COMMENT '题目',
  sequence_no INT       NOT NULL COMMENT '第几题（从 1 开始）',
  answer_text TEXT      NOT NULL COMMENT '学生作答内容',
  answer_time DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '作答时间',
  PRIMARY KEY (id),
  KEY idx_answer_session (session_id),
  CONSTRAINT fk_answer_session FOREIGN KEY (session_id) REFERENCES interview_session (id),
  CONSTRAINT fk_answer_question FOREIGN KEY (question_id) REFERENCES question (id)
) ENGINE=InnoDB COMMENT='逐题作答表';

-- 7. 评测结果
CREATE TABLE evaluation (
  id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  session_id BIGINT       NOT NULL COMMENT '所属会话',
  total_score DECIMAL(5,2) NOT NULL COMMENT '总分（0-100）',
  summary    VARCHAR(500) NOT NULL COMMENT '总体评价',
  suggestions TEXT        NOT NULL COMMENT '改进建议（换行分隔）',
  created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_eval_session (session_id),
  CONSTRAINT fk_eval_session FOREIGN KEY (session_id) REFERENCES interview_session (id)
) ENGINE=InnoDB COMMENT='评测结果表';

-- 8. 五项指标明细
CREATE TABLE evaluation_item (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  evaluation_id BIGINT       NOT NULL COMMENT '所属评测',
  dimension     VARCHAR(20)  NOT NULL COMMENT '维度：专业知识/逻辑思维/语言表达/岗位匹配/应变能力',
  score         DECIMAL(5,2) NOT NULL COMMENT '该维度得分（0-20）',
  reason        VARCHAR(500) NOT NULL COMMENT '评分理由',
  PRIMARY KEY (id),
  KEY idx_item_eval (evaluation_id),
  CONSTRAINT fk_item_eval FOREIGN KEY (evaluation_id) REFERENCES evaluation (id)
) ENGINE=InnoDB COMMENT='五项指标明细表';

-- 9. 批量导入记录
CREATE TABLE question_import_log (
  id           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  operator_id  BIGINT      NOT NULL COMMENT '操作人',
  file_name    VARCHAR(100) NOT NULL COMMENT '导入文件名',
  import_count INT         NOT NULL DEFAULT 0 COMMENT '导入条数',
  created_at   TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_import_operator (operator_id)
) ENGINE=InnoDB COMMENT='批量导入记录表';

-- ============================================================
-- 种子数据
-- ============================================================

INSERT INTO sys_user (username, password, real_name, role, class_name) VALUES
('teacher01', '123456', '顾老师', 1, NULL),
('teacher02', '123456', '陆老师', 1, NULL),
('student01', '123456', '林小舟', 2, '26演示软件1班'),
('student02', '123456', '许清岚', 2, '26演示软件1班'),
('student03', '123456', '赵启航', 2, '26演示软件1班'),
('student04', '123456', '何雨桐', 2, '26演示软件2班'),
('student05', '123456', '沈亦辰', 2, '26演示软件2班');

INSERT INTO job_direction (name, description, round_count) VALUES
('Java 后端开发', '面向初级 Java 后端岗位，考察基础、框架与工程能力', 2),
('前端开发', '面向初级前端岗位，考察基础、框架与性能优化', 2),
('软件测试', '面向初级测试岗位，考察用例设计、缺陷管理与自动化', 2),
('大数据开发', '数据采集、清洗与分析，考察大数据基础与工程能力', 2);

-- Java 后端（direction_id = 1）
INSERT INTO question (direction_id, category, difficulty, content, reference_answer, score_points) VALUES
(1, '基础', 1, 'ArrayList 和 LinkedList 的区别是什么？各自适合什么场景？',
 'ArrayList 底层是数组，随机访问 O(1)、中间插入删除 O(n)；LinkedList 底层是双向链表，插入删除 O(1)、随机访问 O(n)。读多写少用 ArrayList，频繁头尾增删用 LinkedList。',
 '数组,链表,时间复杂度,随机访问'),
(1, '基础', 2, 'HashMap 的底层结构是什么？为什么容量是 2 的幂？',
 'JDK8 是数组+链表+红黑树。容量为 2 的幂是为了让 hash & (n-1) 等价于取模且分布更均匀；链表长度超过 8 且数组长度超过 64 时转红黑树。',
 '数组,链表,红黑树,哈希,扩容'),
(1, '基础', 1, 'MyBatis 中 #{} 和 ${} 的区别？',
 '#{} 是预编译占位符，会做类型转换、可防 SQL 注入；${} 是字符串直接拼接，有注入风险，只在动态表名、排序字段等场景使用。',
 '预编译,SQL注入,字符串拼接'),
(1, '基础', 2, 'Spring 的 IOC 和 AOP 分别解决了什么问题？',
 'IOC 把对象创建与依赖装配交给容器，降低耦合；AOP 通过动态代理把日志、事务、权限等横切逻辑从业务代码中抽离。',
 '控制反转,依赖注入,面向切面,动态代理'),
(1, '进阶', 3, 'MySQL 的事务隔离级别有哪几种？分别解决什么问题？',
 '读未提交、读已提交、可重复读、串行化。依次解决脏读、不可重复读、幻读；MySQL 默认可重复读，通过 MVCC + 间隙锁实现。',
 '隔离级别,脏读,幻读,MVCC'),
(1, '进阶', 3, '哪些情况会导致 MySQL 索引失效？',
 '对索引列使用函数或运算、隐式类型转换、前导模糊查询 like %x、不满足最左前缀、使用 OR 且部分条件无索引、数据区分度极低。',
 '最左前缀,隐式转换,函数,模糊查询'),
(1, '进阶', 3, 'JVM 内存区域怎么划分？哪些区域会 OOM？',
 '线程私有：程序计数器、虚拟机栈、本地方法栈；线程共享：堆、方法区（元空间）。堆和方法区会 OOM，栈会 StackOverflowError。',
 '堆,方法区,虚拟机栈,元空间,OOM'),
(1, '场景', 3, '接口如何保证幂等？请给出至少两种方案。',
 '唯一业务号 + 数据库唯一索引；Redis setnx 抢占请求标识；状态机校验（已支付不允许再支付）；前端按钮防重只是辅助，不能替代服务端幂等。',
 '幂等,唯一索引,Redis,状态机'),
(1, '场景', 3, '高并发下如何做限流？',
 '单机可用令牌桶/漏桶（Guava RateLimiter）；分布式用 Redis + Lua 原子计数或网关层限流；配合降级、熔断、排队策略。',
 '令牌桶,漏桶,Redis,降级'),
(1, '综合', 2, '讲一个你做过的最难的技术问题，怎么定位、怎么解决？',
 '按 STAR 描述：背景、问题现象、排查过程（日志/链路/复现）、根因、修复方案、验证结果与后续预防。',
 '现象,排查,根因,验证,复盘');

-- 前端开发（direction_id = 2）
INSERT INTO question (direction_id, category, difficulty, content, reference_answer, score_points) VALUES
(2, '基础', 1, '标准盒模型和 IE 盒模型的区别？怎么切换？',
 '标准盒模型 width 只含内容区；IE 盒模型 width 含 padding 和 border。用 box-sizing: content-box / border-box 切换。',
 '盒模型,padding,border,box-sizing'),
(2, '基础', 1, 'var、let、const 的区别？',
 'var 有变量提升、函数作用域、可重复声明；let/const 是块级作用域、有暂时性死区；const 声明后不能重新赋值（对象属性可改）。',
 '作用域,变量提升,暂时性死区'),
(2, '基础', 2, '什么是跨域？有哪些解决方案？',
 '浏览器同源策略限制协议、域名、端口不同。方案：CORS（后端加响应头）、Nginx 反向代理、开发环境 Vite proxy、JSONP（仅 GET）。',
 '同源策略,CORS,代理,JSONP'),
(2, '基础', 2, '防抖和节流的区别？各适用什么场景？',
 '防抖是事件停止触发 n 秒后才执行（搜索联想、表单校验）；节流是固定间隔执行一次（滚动加载、拖拽、resize）。',
 '防抖,节流,定时器,场景'),
(2, '进阶', 2, '说说原型和原型链。',
 '每个函数有 prototype，实例的 __proto__ 指向构造函数的 prototype；查找属性时沿原型链向上直到 Object.prototype，最终为 null。',
 'prototype,__proto__,继承,查找'),
(2, '进阶', 3, '解释浏览器的事件循环（Event Loop）。',
 '同步代码进调用栈；异步任务分宏任务（setTimeout、I/O）与微任务（Promise.then、MutationObserver）。每轮宏任务后清空微任务队列，再渲染。',
 '调用栈,宏任务,微任务,渲染'),
(2, '进阶', 3, 'Vue3 的响应式原理和 Vue2 有什么不同？',
 'Vue2 用 Object.defineProperty 劫持 getter/setter；Vue3 用 Proxy 代理整个对象，能监听新增/删除属性与数组索引，配合 effect 依赖收集。',
 'Proxy,defineProperty,依赖收集,响应式'),
(2, '场景', 3, '前端性能优化你做过哪些？',
 '加载侧：路由懒加载、图片压缩与懒加载、CDN、gzip/brotli；运行侧：虚拟列表、防抖节流、减少重排重绘、缓存策略。',
 '懒加载,虚拟列表,缓存,重排重绘'),
(2, '场景', 3, '大文件上传怎么实现？',
 '分片上传（按固定大小切片）+ 并发控制 + 断点续传（记录已上传分片）+ 秒传（文件 hash 已存在直接返回）+ 后端合并分片。',
 '分片,断点续传,hash,合并'),
(2, '综合', 2, '讲一个你负责的前端项目，你解决了什么问题？',
 '按 STAR：项目背景、你的职责、遇到的性能或交互问题、方案与量化结果（首屏时间、包体积等）。',
 '背景,职责,方案,量化结果');

-- 软件测试（direction_id = 3）
INSERT INTO question (direction_id, category, difficulty, content, reference_answer, score_points) VALUES
(3, '基础', 1, '黑盒测试和白盒测试的区别？',
 '黑盒不看代码，按需求和界面设计用例（等价类、边界值、场景法）；白盒基于代码结构与逻辑覆盖（语句、分支、路径覆盖）。',
 '黑盒,白盒,用例设计,覆盖率'),
(3, '基础', 1, '等价类划分和边界值分析怎么用？',
 '把输入划为有效/无效等价类，每类取代表值；边界值取边界及其上下各一个点，因为缺陷多集中在边界。二者常组合使用。',
 '有效等价类,无效等价类,边界值'),
(3, '基础', 2, '一条完整的测试用例包含哪些要素？',
 '用例编号、标题、前置条件、测试步骤、测试数据、预期结果、实际结果、优先级、所属模块。',
 '前置条件,步骤,预期结果,优先级'),
(3, '基础', 2, '接口测试怎么做？关注哪些点？',
 '用 Postman/Apifox 构造请求，校验状态码、响应体字段与类型、业务码、边界与异常入参、鉴权失效、幂等与并发。',
 '状态码,响应体,鉴权,异常,边界'),
(3, '进阶', 2, '缺陷的生命周期是怎样的？',
 '新建 → 指派 → 修复 → 待验证 → 关闭；若验证不通过则重新打开；也有拒绝、延期、重复等状态。',
 '新建,指派,修复,验证,关闭'),
(3, '进阶', 3, '性能测试关注哪些指标？',
 '并发数、TPS/QPS、响应时间（P90/P95/P99）、错误率、资源占用（CPU/内存/IO）。压测要区分基准、负载、峰值、稳定性场景。',
 'TPS,响应时间,并发,错误率,资源'),
(3, '进阶', 3, '自动化测试框架怎么选型？',
 '按分层：接口层用 Pytest + Requests，UI 层用 Selenium/Playwright；关注可维护性（分层封装、数据驱动）、报告、CI 集成成本。',
 '分层,数据驱动,CI,维护成本'),
(3, '场景', 3, '线上偶发 bug 怎么定位？',
 '先保留现场（日志、请求 ID、时间点），按链路查日志与监控；尝试稳定复现（构造并发/数据条件）；对比正常与异常请求差异；必要时加埋点。',
 '日志,复现,链路,埋点'),
(3, '场景', 2, '上线前的冒烟测试怎么做？',
 '覆盖核心主流程（登录、下单/提交、查询、退出），15-30 分钟跑完；用例固定、由开发或测试执行，不通过则阻断发布。',
 '核心流程,冒烟,阻断发布'),
(3, '综合', 2, '讲一次你发现的重要缺陷，怎么发现的？',
 '按 STAR：测试场景、怎么构造数据、发现的现象、定位与推动修复、上线后验证结果。',
 '场景,数据构造,定位,推动修复');

-- 大数据开发（direction_id = 4）
INSERT INTO question (direction_id, category, difficulty, content, reference_answer, score_points) VALUES
(4, '基础', 1, 'HDFS 的架构是怎样的？副本机制解决什么问题？',
 'HDFS 采用主从架构：NameNode 管理元数据与目录树，DataNode 存储实际数据块；文件按 128MB 切块，每块默认 3 个副本分散到不同节点与机架。副本用于容错，并在读取时提供并行吞吐；NameNode 通过心跳和副本报告感知 DataNode 状态。',
 'NameNode,DataNode,数据块,副本,心跳'),
(4, '基础', 2, 'MapReduce 的执行流程分哪几个阶段？',
 '输入切片后由 Map 任务并行处理，输出经分区、排序、合并（Shuffle）后交给 Reduce 汇总；整体为 Map → Shuffle → Reduce，中间结果落盘，任务失败可重试。',
 '切片,Map,Shuffle,Reduce,分区,排序'),
(4, '基础', 2, 'Spark 和 MapReduce 的主要区别是什么？',
 'Spark 基于内存做迭代计算，用 DAG 调度拆成多个 Stage，减少中间落盘；MapReduce 每个作业多次读写 HDFS，延迟高。Spark 适合迭代与交互式场景，MR 适合一次扫描的大批量离线处理。',
 '内存计算,DAG,Stage,落盘,迭代'),
(4, '进阶', 3, 'RDD 有哪些核心特性？',
 'RDD 是不可变、可分区、可并行计算的数据集合，记录血缘（lineage）用于容错；算子分转换（惰性）与行动（触发计算），中间结果可用 cache/persist 复用。',
 '不可变,分区,血缘,惰性,转换,行动'),
(4, '基础', 2, 'Hive 内部表和外部表的区别？删除时分别发生什么？',
 '内部表的数据由 Hive 管理，删除表会同时删除 HDFS 上的数据；外部表只删除元数据，数据文件保留。外部表适合多系统共享的原始数据，内部表适合 Hive 独占的中间结果。',
 '元数据,内部表,外部表,HDFS,删除'),
(4, '进阶', 3, 'Hive 分区和分桶的区别？各自适用什么场景？',
 '分区按字段值建目录（如 dt=2026-11-27），缩小扫描范围，适合时间、地区等低基数且常用于过滤的字段；分桶按 hash 取模把数据切成固定文件，利于采样和 map 端 join，适合高基数的 join key。',
 '分区,目录,分桶,hash,过滤,join'),
(4, '进阶', 3, 'Kafka 为什么吞吐高？分区和消费者组起什么作用？',
 '顺序追加写磁盘、页缓存与零拷贝、批量发送与压缩，减少随机 IO 和数据拷贝；Topic 分区提供并行度并保证分区内有序，消费者组内每个分区只由一个消费者消费，从而水平扩展。',
 '顺序写,零拷贝,批量,分区,消费者组,并行'),
(4, '进阶', 3, 'Flink 的时间语义有哪几种？Watermark 解决什么问题？',
 '事件时间、处理时间、摄入时间。Watermark 用于事件时间下处理乱序和迟到数据，表示该时间之前的数据基本到齐，用来触发窗口计算；可配合 allowedLateness 处理迟到元素。',
 '事件时间,处理时间,Watermark,乱序,窗口,迟到'),
(4, '场景', 3, '数据倾斜有哪些表现？怎么解决？',
 '表现为少数 Task 长时间运行、其他 Task 空闲、作业卡在某个 Stage。解决：热点 key 加随机前缀打散后两阶段聚合；小表 broadcast join 避免 shuffle；提高并行度；单独处理 null 与异常 key；必要时拆分作业。',
 '长尾,Task,加盐,两阶段聚合,broadcast,并行度'),
(4, '综合', 2, '数据仓库为什么要分层？ODS、DWD、DWS、ADS 各做什么？',
 '分层为了职责清晰、复用和可追溯：ODS 贴源存放原始数据；DWD 做清洗、去重、维度关联形成明细；DWS 按主题做轻度汇总；ADS 面向报表与接口输出。分层避免重复计算，问题也能回溯到源头。',
 'ODS,DWD,DWS,ADS,清洗,汇总,复用');

-- 客观题种子（单选/多选/判断），用于演示多题型与自适应出题
INSERT INTO question (direction_id, category, difficulty, content, reference_answer, score_points, question_type, options, correct_answer) VALUES
(1, '基础', 1, 'Java 中下列哪个是基本数据类型？',
 '正确答案：B。int 是基本数据类型，String、ArrayList、Integer 都是引用类型。', '', 'SINGLE_CHOICE',
 '["A. String","B. int","C. ArrayList","D. Integer"]', 'B'),
(1, '进阶', 2, '以下哪些属于 Spring 框架的核心能力？',
 '正确答案：A、B、C。IOC、AOP、自动装配都是 Spring 核心能力，前端路由不属于后端框架。', '', 'MULTIPLE_CHOICE',
 '["A. IOC","B. AOP","C. 自动装配","D. 前端路由"]', 'A,B,C'),
(1, '基础', 2, 'HashMap 是线程安全的。',
 '正确答案：B（错）。HashMap 非线程安全，多线程并发写可能覆盖数据；可用 ConcurrentHashMap。', '', 'TRUE_FALSE',
 '["A. 对","B. 错"]', 'B'),
(2, '基础', 2, '以下哪个不是 JavaScript 的基本数据类型？',
 '正确答案：C。数组属于 Object 引用类型，其余 number/string/boolean 是基本类型。', '', 'SINGLE_CHOICE',
 '["A. number","B. string","C. array","D. boolean"]', 'C'),
(2, '进阶', 3, '以下哪些属于 Vue3 的响应式能力？',
 '正确答案：A、B、C。Proxy 代理、依赖收集、监听新增/删除属性都属于 Vue3 响应式；defineProperty 是 Vue2 的方案。', '', 'MULTIPLE_CHOICE',
 '["A. Proxy 代理","B. 依赖收集","C. 监听新增/删除属性","D. defineProperty"]', 'A,B,C'),
(3, '基础', 2, '边界值分析只需要测试边界上的一个点。',
 '正确答案：B（错）。边界值通常取边界本身及边界上下各一个点，缺陷更容易集中在边界附近。', '', 'TRUE_FALSE',
 '["A. 对","B. 错"]', 'B'),
(3, '基础', 1, '一条测试用例中，最关键的组成部分是？',
 '正确答案：C。预期结果是判断用例通过/失败的核心，其余是执行条件与过程。', '', 'SINGLE_CHOICE',
 '["A. 用例编号","B. 测试步骤","C. 预期结果","D. 所属模块"]', 'C'),
(4, '基础', 3, '以下哪些属于 Hadoop 生态组件？',
 '正确答案：A、B、C。HDFS、MapReduce、YARN 都属于 Hadoop 生态；Vue 是前端框架。', '', 'MULTIPLE_CHOICE',
 '["A. HDFS","B. MapReduce","C. YARN","D. Vue"]', 'A,B,C'),
(4, '进阶', 2, 'Spark 的转换算子是惰性的，遇到行动算子才会真正计算。',
 '正确答案：A（对）。转换算子只记录血缘，遇到 collect/count 等行动算子才触发作业执行。', '', 'TRUE_FALSE',
 '["A. 对","B. 错"]', 'A');

-- 追问链示例（有代表性的 6 条）
INSERT INTO question_followup (question_id, trigger_keyword, followup_content) VALUES
(2, '红黑树', '那你知道链表转红黑树的条件吗？为什么是 8 和 64？'),
(2, '扩容', '扩容时 JDK8 是怎么迁移数据的？和 JDK7 有什么区别？'),
(6, '最左前缀', '如果查询条件顺序和索引顺序不一致，还会走索引吗？'),
(18, 'Proxy', 'Proxy 相比 defineProperty 在数组操作上有什么优势？'),
(31, '副本', '副本分散在不同机架，如果某个 DataNode 宕机，HDFS 是怎么补回副本的？'),
(33, 'DAG', 'Spark 的宽依赖和窄依赖有什么区别？为什么要按 Stage 切分？');

-- 历史面试记录（给趋势图用）
INSERT INTO interview_session (user_id, direction_id, round_no, status, start_time, end_time, total_score) VALUES
(3, 1, 1, 3, '2026-11-10 19:30:00', '2026-11-10 19:52:00', 76.50),
(3, 1, 1, 3, '2026-11-17 20:10:00', '2026-11-17 20:35:00', 82.00);

INSERT INTO interview_answer (session_id, question_id, sequence_no, answer_text, answer_time) VALUES
(1, 1, 1, 'ArrayList 是数组，查询快；LinkedList 是链表，插入删除快。', '2026-11-10 19:33:00'),
(1, 2, 2, 'HashMap 是数组加链表，JDK8 加了红黑树。', '2026-11-10 19:38:00'),
(2, 1, 1, 'ArrayList 底层数组，随机访问 O(1)；LinkedList 链表，增删 O(1)，查询要遍历。', '2026-11-17 20:13:00'),
(2, 2, 2, 'HashMap 数组+链表+红黑树，容量 2 的幂是为了取模更快、分布更均匀。', '2026-11-17 20:18:00');

INSERT INTO evaluation (session_id, total_score, summary, suggestions) VALUES
(1, 76.50, '基础概念掌握尚可，表达偏简略，缺少原理与场景说明。',
 '回答时补上时间复杂度与适用场景；先给结论再展开原因；结合项目举例。'),
(2, 82.00, '概念准确、能说出设计原因，逻辑清晰，举例偏少。',
 '继续加强场景题练习；回答控制在 1 分钟内讲完重点；补充异常与边界情况。');

INSERT INTO evaluation_item (evaluation_id, dimension, score, reason) VALUES
(1, '专业知识', 16.00, '能说出基本概念，但 HashMap 原理表述不完整'),
(1, '逻辑思维', 14.50, '回答缺少层次，未先给结论'),
(1, '语言表达', 13.00, '句子过短，术语使用不规范'),
(1, '岗位匹配', 16.00, '方向正确，深度不足'),
(1, '应变能力', 17.00, '追问后能补充说明'),
(2, '专业知识', 17.50, '概念准确，能说明 2 的幂原因'),
(2, '逻辑思维', 16.50, '先结论后原因，结构清晰'),
(2, '语言表达', 15.00, '表达流畅，举例偏少'),
(2, '岗位匹配', 16.50, '符合初级后端要求'),
(2, '应变能力', 16.50, '能应对追问');

-- 校验
SELECT '用户' AS 表名, COUNT(*) AS 条数 FROM sys_user
UNION ALL SELECT '岗位', COUNT(*) FROM job_direction
UNION ALL SELECT '题目', COUNT(*) FROM question
UNION ALL SELECT '追问', COUNT(*) FROM question_followup
UNION ALL SELECT '会话', COUNT(*) FROM interview_session;
