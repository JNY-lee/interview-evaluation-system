# 智能模拟面试评测系统 · 后端

课题五的后端服务：Spring Boot 3 + MyBatis-Plus + MySQL + JWT，端口 **8080**，包名沿用旧作业的 `com.demo.usermanagebackend`（全项目统一，未再改名）。

## 一、技术栈

| 项目 | 版本 / 说明 |
|---|---|
| JDK | 17+（本机 JDK 21 也可运行） |
| Spring Boot | 3.5.6 |
| MyBatis-Plus | 3.5.7 |
| MySQL | 8.0，库名 `interview_system`，utf8mb4 |
| JWT | jjwt 0.11.5，有效期 24 小时 |
| 接口文档 | springdoc-openapi 2.8.9，`/swagger-ui.html` |

## 二、目录结构

```
interview-backend
├── pom.xml
└── src/main
    ├── java/com/demo/usermanagebackend
    │   ├── UserManageBackendApplication.java
    │   ├── config/          # MybatisPlusConfig、WebConfig（拦截器 + CORS）
    │   ├── controller/      # Auth / Direction / Question / Interview / Stats / User
    │   ├── service/         # 业务与五维规则评分引擎、自适应出题、学生管理
    │   ├── mapper/          # MyBatis-Plus Mapper
    │   ├── model/           # 实体（含 InterviewSessionQuestion）
    │   ├── dto/             # 入参与返回对象
    │   ├── common/          # QuestionType / QuestionValidator 等
    │   ├── interceptor/     # JwtRequestFilter
    │   └── util/            # JwtUtil
    └── resources/application.yml
```

## 三、启动

1. 先确保 MySQL 已启动，且已执行仓库根的 `db/init.sql`（只需一次，脚本开头会 DROP 重建，已有数据时不要执行）。
2. 数据库账号在 `src/main/resources/application.yml` 的 `spring.datasource` 中修改（默认 `root/123456`）。
3. 打包并运行：

```bash
mvn clean package -DskipTests
java -jar target/interview-backend-0.0.1-SNAPSHOT.jar
```

也可以用 IDEA 打开本目录，运行 `UserManageBackendApplication`。

4. 验证：`curl http://localhost:8080/api/directions` 未带 token 应返回 `{"code":401,...}`，说明服务已起。

## 四、接口与账号

- 接口契约：`../docs/api.md`（24 条，v2，统一返回 `{code,message,data}`）
- 二期新增：多题型（单选/多选/判断/简答）、客观题判分、自适应出题、跨轮策略、学生管理（添加/毕业状态）
- 升级已有 v1 库：执行 `../db/migration_v2.sql`，不要重跑 `init.sql`
- 在线调试：<http://localhost:8080/swagger-ui.html>
- 演示账号：`teacher01 / 123456`（教师）、`student01 / 123456`（学生）

## 五、常见问题

| 现象 | 处理 |
|---|---|
| 启动报 8080 被占用 | 先停掉占用进程：`netstat -ano \| findstr :8080`，再 `taskkill /PID <pid> /F` |
| 登录返回 401 且提示"登录已过期" | 8080 上跑的可能不是本项目（旧作业也用 8080），确认 jar 或启动类是否正确 |
| 打包报 rename 失败 | 旧 jar 仍在运行，先停进程再 `mvn clean package` |
| 中文路径控制台乱码 | IDEA 对 `D:\WEB全栈` 的显示问题，不影响运行 |
