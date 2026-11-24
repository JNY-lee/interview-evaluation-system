# 用户管理系统 · 后端（user-manage-backend）

Spring Boot 3 + MyBatis-Plus + MySQL + JWT + Swagger，接口与 `03-user-management/user-manage-front` 的
`API接口文档.md` 完全对齐，可直接与 Vue 前端联调。

## 一、技术栈

| 项目 | 版本 / 说明 |
|---|---|
| JDK | 17（本机 JDK 21 也能跑） |
| Spring Boot | 3.5.6 |
| MyBatis-Plus | 3.5.7（`mybatis-plus-spring-boot3-starter`） |
| MySQL | 8.0（本机 `localhost:3306`） |
| JWT | jjwt 0.11.5 |
| Swagger | springdoc-openapi 2.8.9 |

> 说明：课程 PDF 里写的是 springdoc 2.1.0，但 2.1.0 与 Spring Boot 3.5 不兼容（启动会报
> `NoSuchMethodError`），所以换成了兼容的 2.8.9，注解用法完全一致。

## 二、目录结构

```
user-manage-backend
├── db/init.sql                       # 建库建表 + 初始管理员
├── pom.xml
└── src/main
    ├── java/com/demo/usermanagebackend
    │   ├── UserManageBackendApplication.java
    │   ├── config/                   # MybatisPlusConfig、WebConfig（拦截器 + CORS）、自动填充
    │   ├── controller/UserController.java
    │   ├── interceptor/JwtRequestFilter.java
    │   ├── mapper/UserMapper.java
    │   ├── model/User.java
    │   ├── service/                  # UserService、UserServiceImpl、AuthService
    │   └── util/JwtUtil.java
    └── resources/application.yml
```

## 三、启动步骤

### 1. 建数据库

本机 MySQL 已启动的情况下，执行：

```bash
mysql -u root -p < db/init.sql
```

或者直接在 Navicat / IDEA 的 Database 面板里执行 `db/init.sql` 的内容。
执行完会得到：

- 数据库 `user_management_system`
- 表 `users`
- 初始账号 `admin / admin`（role=1 管理员）

### 2. 启动后端

用 IDEA 打开 `user-manage-backend` 文件夹，等 Maven 依赖下载完，
运行 `UserManageBackendApplication`。启动成功后：

- 接口地址：`http://localhost:8080/api/users`
- Swagger 文档：`http://localhost:8080/swagger-ui/index.html`

> 如果报 `Port 8080 was already in use`，说明你之前那个 mybatis-xml 应用还在跑，
> 先在 IDEA 里把它停掉，或者在 `application.yml` 里把 `server.port` 改成 8081。

### 3. 启动前端并联调

前端 `vite.config.js` 的代理已改成：

```js
'/api': { target: 'http://localhost:8080', changeOrigin: true }
```

然后在 `user-manage-front` 目录执行：

```bash
npm run dev
```

浏览器打开 `http://localhost:5173`，用 `admin / admin` 登录即可。

## 四、接口清单（与前端文档一致）

| # | 方法 | 路径 | 说明 | 认证 | 成功返回 |
|---|---|---|---|---|---|
| 1 | POST | `/api/users/register` | 注册 | 否 | 201 `"User registered successfully"` |
| 2 | POST | `/api/users/login` | 登录 | 否 | 200 纯文本 JWT |
| 3 | GET | `/api/users/{username}` | 按用户名查 | 是 | 200 User JSON |
| 4 | PUT | `/api/users/`（不带尾斜杠也行） | 按 body 里的 id 更新 | 是 | 200 更新后的 User |
| 5 | GET | `/api/users` | 全部用户（数组） | 是 | 200 User[] |
| 5-1 | GET | `/api/users/page?pageNum=1&pageSize=10` | 分页（作业任务 4） | 是 | 200 分页对象 |
| 6 | DELETE | `/api/users/{id}` | 按 id 删除 | 是 | 200 `"User deleted successfully"` |

错误返回：

- 未带 Token / Token 无效：401
- 用户名重复：409 `"User already exists"`
- 用户不存在：404 `"User not found"`
- 登录失败：401 `"Invalid username/password"`

## 五、几个实现细节（答辩/写报告可以用）

1. **密码不明文回显**：`User.password` 加了
   `@JsonProperty(access = WRITE_ONLY)`，注册/登录能收密码，但查询接口返回的 JSON 里没有密码。
2. **更新时间自动填充**：`MyMetaObjectHandler` 负责写 `createdAt` / `updatedAt`。
3. **更新是“按需更新”**：`updateById` 默认忽略 null 字段，前端只传要改的字段也不会把别的字段清空；
   前端为了兼容旧逻辑仍然会带上 `role`，不影响结果。
4. **邮箱可空**：课程 PDF 的建表语句写的是 `email NOT NULL UNIQUE`，但接口文档写“邮箱非必填”。
   本项目的表结构改成 `email VARCHAR(100) UNIQUE`（可为空），注册时把空字符串转成 null，
   这样前端不填邮箱也能注册成功（MySQL 的唯一索引允许多个 NULL）。
5. **CORS**：`WebConfig` 允许所有来源（`allowedOriginPatterns("*")`）并放行 OPTIONS 预检，
   前端 5173 直连 8080、或者走 Vite 代理都不会被拦。

## 六、Apifox 自测顺序

1. `POST /api/users/login`，body `{"username":"admin","password":"admin"}`，拿到纯文本 Token。
2. 在 Apifox 的“目录/环境”里把 Token 存成变量，或每个请求手动加 Header：
   `Authorization: Bearer <token>`。
3. 依次测：注册 → 查单个 → 查列表 → 分页 → 更新 → 删除。
4. 注册重复用户名应返回 409；不带 Token 查列表应返回 401。
