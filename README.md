# 智能模拟面试评测系统

> Web 全栈开发实践 · 期末大项目（课题五）
> 后端：Spring Boot 3 + MyBatis-Plus　前端：Vue 3 + Element Plus　数据库：MySQL 8

由系统担任虚拟面试官：按岗位方向逐题提问，根据学生回答追问，结束后按五个维度自动评分，生成能力雷达图、关键问题与改进建议；学生可查看历史与趋势，教师可维护题库、查看班级统计。

---

## 一、功能一览

| 模块 | 功能 |
|---|---|
| 用户与权限 | 教师 / 学生登录，JWT 鉴权，路由与接口双层权限控制 |
| 岗位与题库 | 4 个方向、40 道题（每个方向各 10 题）；分页查询、新增、编辑、删除；JSON 批量导入（≤200 条，逐行校验，导入日志）；教师新增方向 |
| 面试流程 | 选方向与轮次开始面试、逐题作答、关键词追问、中途结束、会话记录 |
| 评分与报告 | 五维规则评分（总分 100）、雷达图、五项明细、关键问题、改进建议 |
| 历史与统计 | 历史会话分页、报告详情、个人总分/五维趋势图、班级平均分与维度分布（筛选 + 雷达图/柱状图） |

---

## 二、技术栈

| 层 | 技术 |
|---|---|
| 前端 | Vue 3.5、Vite 8.3、Element Plus 2.14、Pinia 4.1、Vue Router 4、ECharts 6.1、Axios |
| 后端 | Spring Boot 3.5.6、MyBatis-Plus 3.5.7、JJWT 0.11.5、springdoc-openapi 2.8、Lombok |
| 数据库 | MySQL 8.0（utf8mb4） |
| 运行环境 | JDK 17、Node.js 20+、Maven 3.9+ |

---

## 三、目录结构

```
interview-evaluation-system/
├─ db/
│  └─ init.sql              # 一键建库 + 9 张表 + 种子数据
├─ docs/
│  ├─ api.md                # 接口契约（20 条）
│  ├─ 需求文档.md
│  ├─ 数据库设计.md
│  ├─ 原型图说明.md
│  ├─ 多角色登录说明.md
│  ├─ 分工表.md
│  ├─ samples/report-example.json
│  └─ screenshots/          # 页面效果图（02/03/07/08 已重拍，01/04/05/06 仍旧图）
├─ interview-backend/       # Spring Boot 后端，端口 8080
├─ interview-front/         # Vue 3 前端，端口 5173
├─ 启动.bat                 # Windows 一键启动
└─ README.md
```

---

## 四、快速开始

### 4.1 一键启动（Windows）

1. 确认本机已安装并启动 MySQL 8（默认 `root/123456`，可在 `启动.bat` 顶部修改）。
2. 双击仓库根目录的 `启动.bat`。
3. 脚本会自动完成：检测数据库 → 缺库时执行 `db/init.sql` → 打包后端（缺 jar 时）→ 启动后端与前端 → 打开浏览器。

> 首次启动需要 Maven 与 Node 依赖，耗时约 1~3 分钟；之后启动约 20 秒。

### 4.2 手动启动

**第一步：数据库**

```bash
# 仅当本机还没有 interview_system 库时执行；脚本会 DROP 重建表，已有数据会被清空
mysql -u root -p --default-character-set=utf8mb4 < db/init.sql
```

**第二步：后端**（端口 8080）

```bash
cd interview-backend
mvn clean package -DskipTests
java -jar target/interview-backend-0.0.1-SNAPSHOT.jar
```

也可以用 IDEA 打开 `interview-backend`，运行 `UserManageBackendApplication`。

**第三步：前端**（端口 5173）

```bash
cd interview-front
npm install        # 首次
npm run dev
```

**第四步**：浏览器打开 <http://localhost:5173>，用下方账号登录。

---

## 五、演示账号

| 账号 | 密码 | 角色 | 说明 |
|---|---|---|---|
| teacher01 | 123456 | 教师 | 题库管理、班级统计 |
| teacher02 | 123456 | 教师 | 同上 |
| student01 | 123456 | 学生 | 林小舟，26演示软件1班；种子数据含 2 条历史，当前答辩库另有 1 条 81.6 分演示记录（共 3 条） |
| student02~03 | 123456 | 学生 | 许清岚、赵启航，26演示软件1班 |
| student04~05 | 123456 | 学生 | 何雨桐、沈亦辰，26演示软件2班 |

两种角色的侧边栏菜单、首页卡片、数据范围均不同：教师看到「题库管理 / 班级统计」，学生看到「开始面试 / 我的记录」。

---

## 六、接口与数据

- 接口契约：[`docs/api.md`](docs/api.md)（统一返回 `{ code, message, data }`）
- 报告真实返回示例：[`docs/samples/report-example.json`](docs/samples/report-example.json)
- 数据库设计：[`docs/数据库设计.md`](docs/数据库设计.md)（9 张表、ER 图、种子数据）
- 后端启动后可访问 Swagger：<http://localhost:8080/swagger-ui.html>

---

## 七、评分口径

五项指标各 20 分，合计 100：

| 指标 | 依据 |
|---|---|
| 专业知识 | 各题评分要点（关键词）平均命中率 |
| 逻辑思维 | 连接词、分点与分层结构 |
| 语言表达 | 平均作答字数（15 / 40 / 80 / 150 字四档） |
| 岗位匹配 | 方向相关要点命中率 + 作答完整度 |
| 应变能力 | 按难度加权的要点命中率，含追问补充 |

评分全部为确定性计算，不使用随机数，同一份答案重复评测结果一致（分差 0，满足"≤10 分"要求）。

---

## 八、常见问题

| 现象 | 原因与处理 |
|---|---|
| 启动后端报 `Port 8080 already in use` | 8080 被其他项目占用（例如另一个作业的后端）。先停掉占用进程：`netstat -ano | findstr :8080` 找到 PID 后 `taskkill /PID <pid> /F` |
| 登录提示"登录已失效，请重新登录" | 8080 上跑的可能不是本项目后端。用 `curl http://localhost:8080/api/directions` 验证：本项目未带 token 返回 `{"code":401,...}`，旧项目返回 `{"timestamp":...,"status":401,...}` |
| 前端端口不是 5173 | 5173 被占用时 Vite 会自动换到 5174（或下一个空端口），以启动日志里的地址为准；`启动.bat` 固定打开 5173，若端口被占需先关掉占用的进程 |
| 执行 `db/init.sql` 后数据全没了 | 脚本开头有 `DROP TABLE`，属于重置操作，不要在有演示数据时执行 |
| 中文路径下控制台乱码 | IDEA 控制台对 `D:\WEB全栈` 这类路径显示异常，不影响运行 |
| 前端 401 后跳回登录页 | token 过期或被清空，重新登录即可 |
| 图表不显示 | 确认后端返回了 `items` 数组，且页面已登录；ECharts 需要容器有宽高 |

---

## 九、文档索引

| 文档 | 内容 |
|---|---|
| [需求文档](docs/需求文档.md) | 项目概述、角色与权限、页面清单、M1–M4 功能需求、流程与状态 |
| [数据库设计](docs/数据库设计.md) | ER 图、9 张表字段、索引外键、种子数据 |
| [原型图说明](docs/原型图说明.md) | 各角色页面截图与页面说明 |
| [多角色登录说明](docs/多角色登录说明.md) | 权限矩阵、登录与越权验证步骤 |
| [分工表](docs/分工表.md) | 成员分工、分支约定、提交记录 |
| [接口文档](docs/api.md) | 20 条接口的入参、返回与错误码 |
