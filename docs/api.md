# 智能模拟面试评测系统 · 接口契约 v2

> 二期增量：多题型（单选/多选/判断/简答）、自适应出题、跨轮出题、学生管理与毕业状态。
> 前后端共同遵守。字段改名必须先改本文件、群里通知、同一天两端一起改。
> 后端地址：`http://localhost:8080`，前端代理规则：`/api → http://localhost:8080`

## 全局约定

**统一返回体**

```json
{ "code": 200, "message": "ok", "data": ... }
```

| code | 含义 |
|---|---|
| 200 | 成功 |
| 400 | 参数错误 |
| 401 | 未登录 / Token 失效 |
| 403 | 无权限（如学生访问教师接口） |
| 404 | 资源不存在 |
| 409 | 冲突（用户名重复等） |
| 500 | 服务端异常 |

**鉴权**：除登录外，所有接口需带 `Authorization: Bearer <token>`。
**角色**：`role=1` 教师/管理员，`role=2` 学生。
**账号状态**：`sys_user.status=1` 在读，`0` 已毕业/停用。毕业账号登录返回 401「该账号已毕业或已停用，请联系教师」；旧 Token 访问受保护接口也会被拦截。
**分页返回**

```json
{ "records": [], "total": 0, "pageNum": 1, "pageSize": 10 }
```

---

## 一、认证（2 条）

### 1. POST /api/auth/login
| 项 | 内容 |
|---|---|
| 入参 | `{"username":"student01","password":"123456"}` |
| 返回 | `{"token":"xxx","userId":3,"username":"student01","realName":"林小舟","role":2,"className":"26演示软件1班"}` |
| 错误 | 401 用户名或密码错误 |

### 2. GET /api/auth/me
| 项 | 内容 |
|---|---|
| 入参 | Header Token |
| 返回 | `{"userId":3,"username":"student01","realName":"林小舟","role":2,"className":"26演示软件1班"}` |

---

## 二、岗位方向（2 条）

### 3. GET /api/directions
| 项 | 内容 |
|---|---|
| 入参 | 无 |
| 返回 | `[{"id":1,"name":"Java 后端开发","description":"...","roundCount":2,"questionCount":10}]` |

### 4. POST /api/directions （教师）
| 项 | 内容 |
|---|---|
| 入参 | `{"name":"前端开发","description":"...","roundCount":2}` |
| 返回 | 新增后的方向对象 |

---

## 三、题库（6 条）

### 5. GET /api/questions/page
| 项 | 内容 |
|---|---|
| 入参 | query：`directionId`（可空）、`difficulty`（可空）、`keyword`（可空）、`pageNum=1`、`pageSize=10` |
| 返回 | 分页对象，`records` 每项：`id,directionId,directionName,category,difficulty,questionType,content` |
| 权限 | 教师 |

**题型字段**

| 字段 | 说明 |
|---|---|
| `questionType` | `SINGLE_CHOICE` 单选 / `MULTIPLE_CHOICE` 多选 / `TRUE_FALSE` 判断 / `SHORT_ANSWER` 简答 |
| `options` | 客观题选项，JSON 数组字符串，如 `["A. IOC","B. AOP"]`；简答题为空 |
| `correctAnswer` | 客观题答案，字母表示：单选 `A`、多选 `A,C`、判断 `A/B`（A=对，B=错） |

### 6. GET /api/questions/{id}
| 项 | 内容 |
|---|---|
| 入参 | 路径 id |
| 返回 | `{id,directionId,category,difficulty,content,referenceAnswer,scorePoints}` |
| 权限 | 教师；学生答题时不返回 `referenceAnswer`，改由 `/api/questions/{id}/public` |

### 7. POST /api/questions （教师）
| 项 | 内容 |
|---|---|
| 入参 | `{"directionId":1,"category":"基础","difficulty":2,"questionType":"SINGLE_CHOICE","options":["A. 数组","B. 链表"],"correctAnswer":"B","content":"...","referenceAnswer":"...","scorePoints":"关键词,关键词"}` |
| 返回 | 201 + 新增对象 |
| 说明 | 简答题只填 `referenceAnswer/scorePoints`；客观题必须填 `options/correctAnswer`，判断题 options 可省略，后端默认 A. 对 / B. 错 |

### 8. PUT /api/questions/{id} （教师）
| 项 | 内容 |
|---|---|
| 入参 | 同上，body 里带 id |
| 返回 | 200 + 更新后对象 |

### 9. DELETE /api/questions/{id} （教师）
| 项 | 内容 |
|---|---|
| 返回 | `{"code":200,"message":"ok"}` |

### 10. POST /api/questions/import （教师）
| 项 | 内容 |
|---|---|
| 入参 | multipart：`file`（**仅 JSON**，≤5MB，单次 ≤200 条）、`directionId`（导入到该方向） |
| JSON 结构 | 顶层为数组：`[{"content":"题干","category":"基础","difficulty":2,"questionType":"SHORT_ANSWER","referenceAnswer":"...","scorePoints":"a,b"}]`；也接受 `{"questions":[...]}` |
| 逐行校验 | `content` 必填；`category` 缺省「综合」、最长 30 字；`difficulty` 只能 1/2/3，缺省 2；客观题 `options` 支持数组或文本，`correctAnswer` 必须能解析为选项字母；简答题 `scorePoints` 最长 255 字；失败行跳过，不影响其他行 |
| 返回 | `{"imported":12,"failed":1,"failedRows":[3],"errors":[{"row":3,"reason":"题干不能为空"}]}`；同时写 `question_import_log`（操作人、文件名、成功条数） |
| 错误码 | 400 文件为空/非 .json/JSON 解析失败/方向不存在/超过 200 条；401 未登录；403 非教师 |

---

## 四、面试流程（5 条）

### 11. POST /api/interviews/start
| 项 | 内容 |
|---|---|
| 入参 | `{"directionId":1,"roundNo":1}` |
| 返回 | `{"sessionId":5,"totalQuestions":10,"firstQuestion":{"id":1,"sequenceNo":1,"content":"...","difficulty":1,"questionType":"SHORT_ANSWER","options":[]}}` |
| 说明 | 会话 `status=1`（进行中）。第 1 轮按方向题库抽题；第 2 轮起读取同一学生、同方向、上一轮已评分会话的总分与最弱维度：总分 <60 从难度 1 起、60–79 从难度 2 起、≥80 从难度 3 起；最弱是「专业知识/岗位匹配」优先客观题，是「语言表达/逻辑思维」优先简答且难度不超过 2，是「应变能力」难度至少 2 |

### 12. GET /api/interviews/{sessionId}/next?currentSeq=1
| 项 | 内容 |
|---|---|
| 入参 | 路径 sessionId；query 当前题序号 |
| 返回 | `{"question":{"id":2,"sequenceNo":2,"content":"...","difficulty":2,"questionType":"SINGLE_CHOICE","options":["A. ...","B. ..."]},"isLast":false}` |
| 错误 | 404 会话不存在；400 会话已结束 |
| 说明 | 下一题优先读本场题目计划；计划不存在时按上一题答题质量即时调整目标难度，避免旧会话打不开 |

### 13. POST /api/interviews/{sessionId}/answer
| 项 | 内容 |
|---|---|
| 入参 | `{"questionId":1,"answerText":"...","sequenceNo":1,"answerSeconds":85}`；客观题 `answerText` 直接填字母，如 `B` 或 `A,C` |
| 返回 | `{"saved":true,"followUp":{"content":"那你知道链表转红黑树的条件吗？"},"nextQuestionId":2}` |
| 说明 | 命中追问关键词才返回 `followUp`，否则为 null。每答完一题用单题质量决定下一题难度：质量 ≥0.75 升一档，≤0.45 降一档，否则保持；每场最多 10 题 |

### 14. POST /api/interviews/{sessionId}/finish
| 项 | 内容 |
|---|---|
| 入参 | 无（或 `{"abort":false}`） |
| 返回 | `{"sessionId":5,"status":3,"totalScore":78.5,"reportId":5}` |
| 说明 | 中途结束 `abort=true`，会话仍算已完成，未答题目不计分 |

### 15. GET /api/interviews/{sessionId}/detail
| 项 | 内容 |
|---|---|
| 返回 | `{"session":{...},"answers":[{questionId,content,answerText,sequenceNo}],"evaluation":{...}}` |

---

## 五、报告与统计（4 条）

### 16. GET /api/interviews/{sessionId}/report
| 项 | 内容 |
|---|---|
| 返回 | 见下方结构 |
| 说明 | 报告是 M3 的核心，前端雷达图直接读 `items` |

```json
{
  "sessionId": 5,
  "totalScore": 78.5,
  "summary": "基础较好，表达偏简略",
  "suggestions": ["补充时间复杂度", "先结论后原因", "结合项目举例"],
  "items": [
    { "dimension": "专业知识", "score": 17.0, "fullScore": 20, "reason": "命中 4 个评分要点" },
    { "dimension": "逻辑思维", "score": 15.0, "fullScore": 20, "reason": "有结论但层次不清" },
    { "dimension": "语言表达", "score": 14.5, "fullScore": 20, "reason": "句子过短" },
    { "dimension": "岗位匹配", "score": 16.0, "fullScore": 20, "reason": "方向正确" },
    { "dimension": "应变能力", "score": 16.0, "fullScore": 20, "reason": "追问能补充" }
  ],
  "keyIssues": [
    { "questionId": 2, "issue": "HashMap 扩容机制未提及", "score": 6.0 }
  ]
}
```

### 17. GET /api/interviews/history
| 项 | 内容 |
|---|---|
| 入参 | query：`pageNum`、`pageSize`；教师可加 `userId` |
| 返回 | 分页对象，`records`：`{sessionId,directionName,roundNo,totalScore,startTime,status}` |

### 18. GET /api/stats/trend
| 项 | 内容 |
|---|---|
| 入参 | query：`userId`（学生本人可省略）、`directionId`（可空） |
| 返回 | `{"dates":["11-10","11-17"],"scores":[76.5,82.0],"dimensions":{"专业知识":[16,17.5],...}}` |

### 19. GET /api/stats/class （教师）
| 项 | 内容 |
|---|---|
| 入参 | query：`className`（可空）、`directionId`（可空） |
| 返回 | `{"studentCount":5,"avgScore":79.2,"dimensionAvg":{"专业知识":16.8,...},"distribution":[{"range":"60以下","count":0},...]}` |

### 20. GET /api/stats/questions/top （教师，可选）
| 项 | 内容 |
|---|---|
| 返回 | `[{"questionId":2,"content":"HashMap...","avgScore":12.3,"answerCount":8}]` |
| 说明 | 用于“关键问题定位”，属于加分项，时间够再做 |

---

## 六、学生管理（4 条，教师）

### 21. GET /api/users/page
| 项 | 内容 |
|---|---|
| 入参 | query：`keyword`（登录名/姓名，可空）、`className`（可空）、`status`（1 在读 / 0 毕业，可空）、`pageNum=1`、`pageSize=10` |
| 返回 | 分页对象，`records` 每项：`id,username,realName,className,status,createdAt` |
| 权限 | 教师 |

### 22. POST /api/users
| 项 | 内容 |
|---|---|
| 入参 | `{"username":"student06","password":"123456","realName":"新同学","className":"26演示软件1班"}` |
| 校验 | `username` 3–50 位字母/数字/下划线且唯一；`password` 6–100 位；`realName` 必填；班级可空；只能创建 `role=2` 学生 |
| 返回 | 新增学生对象（含 `status=1`） |
| 错误 | 400 参数不合法；409 登录名重复；403 非教师 |

### 23. PUT /api/users/{id}/status?status=1|0
| 项 | 内容 |
|---|---|
| 入参 | 路径 id；query `status`：1 恢复在读 / 0 毕业或停用 |
| 返回 | 更新后的学生对象 |
| 说明 | 毕业学生不能登录；JWT 拦截器每次受保护请求会复查状态；班级统计人数/均分只统计 `status=1` |

### 24. GET /api/users/classes
| 项 | 内容 |
|---|---|
| 入参 | 无 |
| 返回 | `["26演示软件1班","26演示软件2班"]`，只返回当前在读学生的班级 |
| 用途 | 班级统计页班级下拉、学生管理筛选 |

---

## 前端对接约定

| 场景 | 约定 |
|---|---|
| Token 存放 | `localStorage.setItem('token', token)`；登录后同时存 `role` |
| 401 处理 | 清 token，跳 `/#/login` |
| 路由 | `/#/login`、`/#/home`、`/#/interview`、`/#/history`、`/#/report/:sessionId`、`/#/question-bank`、`/#/students`、`/#/class-report` |
| 角色菜单 | 教师：题库管理、学生管理、班级统计；学生：开始面试、我的记录 |
| 图表 | 雷达图/折线图用 ECharts，数据直接取接口返回 |

## 变更记录

| 日期 | 变更 | 谁 |
|---|---|---|
| 2026-11-24 | 初稿，20 条 | 林知远 |
| 2026-11-26 | 第 14 条 `finish` 改为自动评分（status=3）；实现第 16 条报告、第 17 条历史、第 15 条详情 | 林知远 |
| 2026-12-07 | v2：题型字段/客观题判分、自适应出题、跨轮策略、学生管理 4 条（21–24）、毕业状态拦截 | 林知远 |
