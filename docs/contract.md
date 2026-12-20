# 素材制作站 · 接口契约

> 本文件是接口、字段、枚举、错误码、状态机与前端轮询约定的**唯一权威来源**。
> `docs/schema.sql` 与 `docs/seed.sql` 是数据库结构的唯一权威来源。
> 任何窗口需要变更契约时，必须先修改本文件，写明影响面与需要同步的窗口，再改代码，并在 `docs/progress.md` 记录。

## 1. 系统组成与职责边界

| 组成 | 技术 | 职责 |
|---|---|---|
| 前端 | Next.js 15（App Router）+ React 19 + TypeScript 5（strict）+ Tailwind CSS | 页面渲染、表单与上传交互、任务状态轮询与展示；通过同源代理访问 Java 接口 |
| 后端 | Java 17 + Spring Boot 3.3.x + MyBatis + MySQL 8 | 身份鉴权、模板读取、素材校验与落盘、任务受理与异步执行、状态持久化、静态资源映射 |
| 数据库 | MySQL 8 | 用户、会话、模板、上传素材、制作任务及其素材关联 |

边界纪律：

- 前端只做页面与代理，**不承载业务状态机**；不得用定时器伪造阶段推进。
- 任务状态、当前阶段、失败阶段、失败原因、结果地址一律由 Java 服务端写入 MySQL。
- 查询接口只读：查询不会推进任务、不会修改任务状态。
- 前端所有请求经统一封装 `src/lib/api.ts` 发出，不散落裸 `fetch`。

## 2. 通用约定

- 接口前缀：`/api`。
- 请求/响应体：`application/json; charset=utf-8`；上传接口为 `multipart/form-data`。
- 鉴权：除标注「公开」的接口外，均需携带 Cookie `STUDIO_SESSION=<token>`。
- 时间：服务器本地时区 `Asia/Shanghai`，JSON 中为 ISO-8601 本地时间字符串，形如 `2026-12-20T10:30:00.123`（毫秒可能省略）。
- ID：用户为自增整数；素材、任务为 UUID 字符串（36 位，含连字符）；模板为可读字符串 ID。
- 金额：本项目无金额字段。

## 3. 接口清单

| 方法 | 路径 | 鉴权 | 用途 | 成功状态 |
|---|---|---|---|---|
| POST | `/api/auth/login` | 公开 | 登录 | 200 |
| POST | `/api/auth/logout` | 需要 | 退出登录 | 204 |
| GET | `/api/auth/me` | 需要 | 当前用户 | 200 |
| GET | `/api/templates` | 公开 | 模板列表 + 分类 | 200 |
| GET | `/api/templates/{id}` | 公开 | 模板详情 | 200 |
| POST | `/api/assets` | 需要 | 上传素材 | 201 |
| GET | `/api/assets/{assetId}/content` | 需要（仅所有者） | 素材内容 | 200 |
| POST | `/api/tasks` | 需要 | 提交制作任务 | 202 |
| GET | `/api/tasks/{taskId}` | 需要（仅所有者） | 任务详情 | 200 |
| GET | `/api/tasks` | 需要 | 当前用户任务列表 | 200 |
| GET | `/api/dev/simulation` | 需要 | 读取模拟配置 | 200 |
| PUT | `/api/dev/simulation` | 需要 | 修改模拟配置 | 200 |

### 3.1 POST /api/auth/login（公开）

请求：

```json
{ "username": "demo", "password": "demo1234" }
```

响应 200：

```json
{ "userId": 1, "username": "demo", "displayName": "演示用户" }
```

同时下发响应头：

```
Set-Cookie: STUDIO_SESSION=<uuid-token>; HttpOnly; Path=/; SameSite=Lax; Max-Age=86400
```

规则：

- 登录失败（用户不存在或密码错误）统一返回 `401 INVALID_CREDENTIALS`，不区分原因。
- 会话有效期 24 小时，服务端存储于 `user_session`。
- 密码与 token 不得写入日志。

### 3.2 POST /api/auth/logout

请求体：无。删除服务端会话记录并清除 Cookie。响应 `204`，无响应体。

### 3.3 GET /api/auth/me

响应 200：

```json
{ "userId": 1, "username": "demo", "displayName": "演示用户" }
```

未登录或会话过期：`401 UNAUTHORIZED`。

### 3.4 GET /api/templates（公开）

Query 参数：

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `category` | string | 否 | `all` 或分类 code；缺省/空/`all` 返回全部；未知分类返回空列表（不是 500） |

响应 200：

```json
{
  "categories": [
    { "code": "creative", "name": "创意图片", "sortOrder": 1 },
    { "code": "wedding", "name": "婚纱写真", "sortOrder": 2 },
    { "code": "pet", "name": "萌宠", "sortOrder": 3 },
    { "code": "festival", "name": "节日祝福", "sortOrder": 4 }
  ],
  "templates": [
    {
      "id": "demo-postcard",
      "title": "夏日明信片",
      "category": "creative",
      "coverUrl": "/demo/templates/demo-postcard.png",
      "description": "把两张照片排成一张明信片，适合旅行与日常记录。",
      "requiredImageCount": 2
    }
  ]
}
```

模板只返回 `enabled = 1` 的记录；分类表无启停字段，按 `sort_order` 全量返回。两者均按 `sort_order` 升序。

### 3.5 GET /api/templates/{id}（公开）

响应 200（`TemplateDetail`，即 `TemplateSummary` + 两个字段）：

```json
{
  "id": "demo-postcard",
  "title": "夏日明信片",
  "category": "creative",
  "coverUrl": "/demo/templates/demo-postcard.png",
  "description": "把两张照片排成一张明信片，适合旅行与日常记录。",
  "requiredImageCount": 2,
  "acceptedMimeTypes": ["image/jpeg", "image/png"],
  "maxFileSizeBytes": 5242880
}
```

不存在或已禁用：`404 TEMPLATE_NOT_FOUND`。

字段说明：`acceptedMimeTypes` 在库中以逗号分隔存储，出参为数组；`requiredImageCount`、`maxFileSizeBytes` 为数字类型。

### 3.6 POST /api/assets

`multipart/form-data`，字段：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `file` | file | 是 | 图片文件 |
| `templateId` | string | 是 | 所属模板 |

校验顺序与错误：

| 场景 | HTTP | code |
|---|---|---|
| 模板不存在或已禁用 | 404 | `TEMPLATE_NOT_FOUND` |
| 文件为空（0 字节） | 400 | `EMPTY_FILE` |
| 扩展名与 MIME 不一致，或 MIME 不在模板白名单 | 415 | `FILE_TYPE_NOT_ALLOWED` |
| 超过模板 `maxFileSizeBytes` | 413 | `FILE_TOO_LARGE` |

落盘规则：`storage/uploads/{userId}/{uuid}.{ext}`，文件名由服务端生成，禁止使用客户端文件名拼接路径。

响应 201：

```json
{
  "assetId": "0b9f0f8e-6b7a-4c2b-9b6e-2f0c1d3a4b5c",
  "url": "/api/assets/0b9f0f8e-6b7a-4c2b-9b6e-2f0c1d3a4b5c/content",
  "mimeType": "image/jpeg",
  "sizeBytes": 1834221,
  "originalFilename": "sample-01.jpg"
}
```

### 3.7 GET /api/assets/{assetId}/content

- 仅素材所有者可访问；不存在或不属于当前用户一律返回 `404 ASSET_NOT_FOUND`（不返回 403，避免探测）。
- 响应头：`Content-Type: <mimeType>`、`Cache-Control: private, max-age=3600`；响应体为图片二进制。

### 3.8 POST /api/tasks

请求：

```json
{ "templateId": "demo-postcard", "assetIds": ["<assetId1>", "<assetId2>"] }
```

受理校验（全部通过才落库）：

| 场景 | HTTP | code |
|---|---|---|
| 模板不存在或已禁用 | 404 | `TEMPLATE_NOT_FOUND` |
| `assetIds` 缺失/为空/存在空串 | 400 | `VALIDATION_FAILED` |
| 去重后数量 ≠ `requiredImageCount` | 400 | `ASSET_COUNT_MISMATCH` |
| 任一素材不存在、不属于当前用户或不属于该模板 | 400 | `ASSET_INVALID` |

响应 202（立即返回，不等待制作）：

```json
{
  "taskId": "5f0c2c9e-8a1d-4a3e-9f2b-7c6d5e4f3a2b",
  "status": "QUEUED",
  "currentStage": null,
  "createdAt": "2026-12-20T10:30:00.123"
}
```

### 3.9 GET /api/tasks/{taskId}

仅任务所有者可读；不存在或不属于当前用户返回 `404 TASK_NOT_FOUND`。
查询只读，不得推进任务状态。

响应 200（`TaskDetail`）：

```json
{
  "id": "5f0c2c9e-8a1d-4a3e-9f2b-7c6d5e4f3a2b",
  "templateId": "demo-postcard",
  "templateTitle": "夏日明信片",
  "templateCoverUrl": "/demo/templates/demo-postcard.png",
  "status": "PROCESSING",
  "currentStage": "GENERATE",
  "failureStage": null,
  "failureReason": null,
  "resultUrl": null,
  "createdAt": "2026-12-20T10:30:00.123",
  "updatedAt": "2026-12-20T10:30:08.456",
  "finishedAt": null
}
```

### 3.10 GET /api/tasks

返回当前用户全部任务，按 `created_at` 倒序。

响应 200：

```json
{
  "items": [
    {
      "id": "5f0c2c9e-8a1d-4a3e-9f2b-7c6d5e4f3a2b",
      "templateId": "demo-postcard",
      "templateTitle": "夏日明信片",
      "templateCoverUrl": "/demo/templates/demo-postcard.png",
      "status": "SUCCEEDED",
      "currentStage": "FINISHED",
      "failureStage": null,
      "failureReason": null,
      "resultUrl": "/results/5f0c2c9e-8a1d-4a3e-9f2b-7c6d5e4f3a2b.png",
      "createdAt": "2026-12-20T10:30:00.123"
    }
  ]
}
```

`TaskSummary` 字段：`id`、`templateId`、`templateTitle`、`templateCoverUrl`、`status`、`currentStage`、`failureStage`、`failureReason`、`resultUrl`、`createdAt`。
`TaskDetail` 为上述全部字段 + `updatedAt`、`finishedAt`。

### 3.11 /api/dev/simulation

开发期模拟开关，`studio.simulation.enabled=false` 时整个 `/api/dev/**` 返回 404。

GET 响应 200 / PUT 响应 200：

```json
{
  "enabled": true,
  "delaysMs": { "CHECK": 2000, "GENERATE": 6000, "FINALIZE": 2000 },
  "failStage": null,
  "failReason": null
}
```

PUT 请求体（字段均可选，未传字段保持当前值）：

```json
{
  "delaysMs": { "CHECK": 5000, "GENERATE": 20000, "FINALIZE": 5000 },
  "failStage": "GENERATE",
  "failReason": "模拟生成服务超时"
}
```

规则：

- 修改**只对之后新创建的任务生效**，不影响执行中的任务。
- `failStage` 取 `CHECK` / `GENERATE` / `FINALIZE` / `null`，传 `null` 表示关闭失败模拟。
- 配置存内存（单实例），服务重启恢复默认。

## 4. 枚举定义

任务状态 `status`：

| 值 | 中文 | 说明 |
|---|---|---|
| `QUEUED` | 等待处理 | 已受理，尚未开始执行 |
| `PROCESSING` | 处理中 | 正在执行三阶段之一 |
| `SUCCEEDED` | 已完成 | 终态，结果地址非空 |
| `FAILED` | 失败 | 终态，失败阶段与原因非空 |

当前阶段 `currentStage`：

| 值 | 中文 |
|---|---|
| `CHECK` | 素材检查 |
| `GENERATE` | 模拟生成 |
| `FINALIZE` | 结果整理 |
| `FINISHED` | 全部完成 |

- `QUEUED` 时 `currentStage` 为 `null`。
- `SUCCEEDED` 时 `currentStage` 为 `FINISHED`。
- `FAILED` 时 `currentStage` 保留失败时所处阶段（`CHECK` / `GENERATE` / `FINALIZE`）。

失败阶段 `failureStage`：`CHECK` / `GENERATE` / `FINALIZE` / `null`，只取三阶段之一，不含 `FINISHED`。

## 5. 状态机

```
                受理成功
                   │
                   ▼
                QUEUED  (currentStage = null)
                   │  执行线程拾取
                   ▼
              PROCESSING (currentStage = CHECK)
                   │
                   ▼
              PROCESSING (currentStage = GENERATE)
                   │
                   ▼
              PROCESSING (currentStage = FINALIZE)
                   │
        ┌──────────┴──────────┐
        ▼                     ▼
    SUCCEEDED             FAILED
 (FINISHED, resultUrl)  (failureStage, failureReason)
```

允许的迁移：

| 从 | 到 |
|---|---|
| `QUEUED` | `PROCESSING`、`FAILED` |
| `PROCESSING` | `PROCESSING`（阶段推进）、`SUCCEEDED`、`FAILED` |

约束：

- `SUCCEEDED`、`FAILED` 为终态，**不可回退、不可被任何后续请求改写**。
- 所有状态写入使用条件更新（例如 `UPDATE creation_task SET ... WHERE id = ? AND status IN ('QUEUED','PROCESSING')`），受影响行数为 0 时放弃更新并记录日志。
- 阶段严格按 `CHECK → GENERATE → FINALIZE` 顺序执行，失败即中断，不进入后续阶段。
- 服务重启不恢复未完成任务：启动时将残留 `QUEUED` / `PROCESSING` 置为 `FAILED`、`failureStage=CHECK`、`failureReason=服务重启导致任务中断`。

## 6. 统一错误体与错误码

所有非 2xx 响应体：

```json
{
  "code": "VALIDATION_FAILED",
  "message": "请求参数不合法",
  "fieldErrors": { "username": "不能为空" }
}
```

- `code`：稳定的机器可读错误码。
- `message`：可直接展示或映射的中文说明。
- `fieldErrors`：可选，仅在参数级校验失败时出现。

| HTTP | code | 场景 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 参数缺失或格式错误 |
| 400 | `ASSET_COUNT_MISMATCH` | 素材数量与模板要求不符 |
| 400 | `ASSET_INVALID` | 素材不存在、不属于当前用户或模板 |
| 400 | `EMPTY_FILE` | 空文件 |
| 401 | `UNAUTHORIZED` | 未登录或会话过期 |
| 401 | `INVALID_CREDENTIALS` | 用户名或密码错误 |
| 404 | `NOT_FOUND` | 请求路径或静态资源不存在（未匹配路由兜底，不用于业务实体） |
| 404 | `TEMPLATE_NOT_FOUND` | 模板不存在或已禁用 |
| 404 | `TASK_NOT_FOUND` | 任务不存在或不属于当前用户 |
| 404 | `ASSET_NOT_FOUND` | 素材不存在或无权访问 |
| 413 | `FILE_TOO_LARGE` | 超过模板允许大小 |
| 415 | `FILE_TYPE_NOT_ALLOWED` | MIME/扩展名不在白名单 |
| 500 | `INTERNAL_ERROR` | 未预期异常 |

## 7. 前端轮询约定

- 轮询间隔 `1500ms`。
- 只轮询非终态任务（`QUEUED`、`PROCESSING`）；`SUCCEEDED`、`FAILED` 为终态，立即移出轮询集合。
- 没有活跃任务时不发起任何请求，并停止定时器。
- 每轮只请求活跃任务的 `GET /api/tasks/{taskId}`。
- 请求带 `AbortController`；组件卸载、切换用户、退出登录、页面隐藏时 `abort()`；响应回写前校验 `signal.aborted`，丢弃过期响应。
- 单次查询失败只设置该任务的「刷新状态失败」，**不得修改任务状态**、不得置为 `FAILED`；界面以警告色显示「状态刷新失败，正在重试」并提供「立即刷新」按钮。
- 页面可见性：`document.visibilitychange` 隐藏时暂停轮询，恢复时立即拉取一次。
- 登录用户 `userId` 变化时清空任务状态并重新拉取。
- 刷新恢复：进入历史页或任务中心时先 `GET /api/tasks`，非终态任务自动纳入轮询。

## 8. 文件与静态资源

| 路径 | 映射 | 说明 |
|---|---|---|
| `/demo/templates/**` | 仓库 `assets/templates/` | 模板封面；`seed.sql` 的 `cover_url` 直接写 `/demo/templates/xxx.png` |
| `/demo/samples/**` | 仓库 `assets/samples/` | 演示上传图 |
| `/results/**` | `backend/storage/results/` | 制作结果，形如 `/results/{taskId}.png` |
| `/api/assets/{assetId}/content` | `backend/storage/uploads/` | 上传素材内容（鉴权，仅所有者） |

- 上传文件落盘：`storage/uploads/{userId}/{uuid}.{ext}`。
- 结果文件落盘：`storage/results/{taskId}.png`。
- `storage/` 为运行期产物，已在 `.gitignore` 排除。

## 9. 环境变量与端口

| 变量 | 默认值 | 说明 |
|---|---|---|
| `DB_URL` | 无（必填） | JDBC 连接串，指向 `quvideo_studio` |
| `DB_USERNAME` | 无（必填） | 数据库用户名 |
| `DB_PASSWORD` | 无（必填） | 数据库密码 |
| `SERVER_PORT` | `8080` | 后端端口 |
| `STORAGE_ROOT` | `storage` | 运行期存储根目录（相对 backend 工作目录） |

连接信息只允许来自 `backend/.env` 或环境变量，不得写死在源码、SQL、README 或提示词中。

| 服务 | 端口 |
|---|---|
| 前端 | 3000 |
| 后端 | 8080 |
| MySQL | 3306 |

开发期 CORS 允许 `http://localhost:3000`；前端通过 Next.js `rewrites` 同源代理 `/api/**`、`/demo/**`、`/results/**` 到后端，浏览器侧 Cookie 生效。

## 10. 数据库表与字段映射

以 `docs/schema.sql` 为准，摘要：

| 表 | 关键字段 |
|---|---|
| `app_user` | `id`, `username`(uniq), `password_hash`, `display_name`, `created_at` |
| `user_session` | `token`(PK), `user_id`, `expires_at`, `created_at` |
| `template_category` | `code`(PK), `name`, `sort_order` |
| `template` | `id`(PK), `title`, `category`, `cover_url`, `description`, `required_image_count`, `accepted_mime_types`, `max_file_size_bytes`, `sort_order`, `enabled` |
| `uploaded_asset` | `id`(PK, uuid), `user_id`, `template_id`, `original_filename`, `stored_path`, `mime_type`, `size_bytes`, `created_at` |
| `creation_task` | `id`(PK, uuid), `user_id`, `template_id`, `status`, `current_stage`, `failure_stage`, `failure_reason`, `result_url`, `created_at`, `updated_at`, `finished_at` |
| `task_asset` | `task_id`, `asset_id`, `slot_index`（联合主键） |

## 11. 契约变更记录

| 日期 | 窗口 | 变更 | 影响面 |
|---|---|---|---|
| 2026-12-20 | P0 | 初始版本，建立全部接口、枚举、错误码与轮询约定 | 后续 P1–P8 全部窗口 |
| 2026-12-20 | P1 | 新增通用 404 错误码 `NOT_FOUND`，用于未匹配路由与静态资源兜底；业务实体 404 仍分别使用 `TEMPLATE_NOT_FOUND` / `TASK_NOT_FOUND` / `ASSET_NOT_FOUND` | 不改变既有接口字段与枚举；P5/P7 前端可将未知 404 作为通用错误提示 |
