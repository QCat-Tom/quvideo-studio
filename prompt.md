# 小影科技 2027 校招 · 全栈开发笔试 —— 分阶段执行提示词

本文件把「素材制作站」整个交付拆成 9 个阶段（阶段 0 ~ 阶段 8）。每个阶段对应一个**独立对话窗口**，窗口之间不共享上下文，全部依赖仓库里的契约文件与进度文件交接。

---

## 0. 使用说明

### 0.1 阶段总表与依赖

| 阶段 | 内容 | 前置阶段 | 主要产出 | 关键验收 |
|---|---|---|---|---|
| P0 | 契约、目录骨架、数据库、演示素材 | 无 | `docs/contract.md`、`docs/schema.sql`、`docs/seed.sql`、`assets/**`、README 骨架 | SQL 可在 MySQL 执行；素材文件可访问 |
| P1 | 后端骨架 + 模板/分类接口 + 静态素材 | P0 | `backend/**` 可启动，`/api/templates` 可用 | `mvn package` + curl 通过 |
| P2 | 后端登录鉴权 + 素材上传 | P1 | `/api/auth/*`、`/api/assets*` | curl 登录/上传/非法文件校验通过 |
| P3 | 后端任务受理 + 异步三阶段 + 查询 + 模拟开关 | P2 | `/api/tasks*`、`/api/dev/simulation` | 状态机按顺序推进、指定阶段失败即中断 |
| P4 | 后端自动化测试 | P3 | `backend/src/test/**` | `mvn test` 全绿 |
| P5 | 前端骨架 + 设计系统 + 登录 + 模板列表 | P1 | `frontend/**`：登录页、列表页 | lint / tsc / build 通过 |
| P6 | 前端模板详情 + 上传交互 + 提交 | P2、P5 | 详情页、上传槽位、提交 | 手测 + build 通过 |
| P7 | 前端多任务跟踪 + 历史页 + 刷新恢复 | P3、P6 | 任务中心、历史页、轮询生命周期 | 多任务不串扰、查询异常不误判失败 |
| P8 | CI + Docker Compose + README 完稿 + 交付自检 | P4、P7 | `.github/workflows/ci.yml`、`docker/**`、README 完成版 | 全部命令可复现、R-01~R-14 自检表齐全 |

依赖关系（箭头 = 必须先完成）：

```
P0 ──> P1 ──> P2 ──> P3 ──> P4
        │              │
        └──> P5 ──> P6 ─┘──> P7 ──> P8
```

推荐按 P0→P1→P2→P3→P4→P5→P6→P7→P8 串行执行；P4 与 P5 无相互依赖，可以并行开两个窗口。

### 0.2 每个窗口的开场操作

1. 新开一个对话窗口（不要复用上一个阶段的窗口）。
2. 先粘贴 **§1 通用上下文块**（每个窗口都要贴，里面是跨窗口不变的事实）。
3. 再粘贴该阶段的提示词（从 `⟦提示词开始⟧` 到 `⟦提示词结束⟧` 整段）。
4. 窗口结束时确认它已经更新 `docs/progress.md`，再开下一个窗口。

### 0.3 窗口之间的上下文如何传递

不在提示词里堆砌所有代码，而是让仓库承担上下文：

- `docs/contract.md`：接口、字段、枚举、错误码、状态机、前端轮询约定的**唯一权威来源**。任何窗口发现契约需要改动，必须先改这个文件并写明影响面。
- `docs/schema.sql` / `docs/seed.sql`：表结构与初始数据，后续窗口只读不改（新增字段走「契约变更」流程）。
- `docs/progress.md`：已完成窗口、验证结论、遗留问题、契约变更记录。每个窗口开始先读它，结束必须追加。
- 每个阶段提示词里的「必读文件」清单，明确本窗口只需要读哪几个文件，避免无意义地全量扫描代码。

---

## 1. 通用上下文块（所有窗口都要粘贴）

**⟦通用上下文开始⟧**

你是一名资深全栈工程师，正在完成小影科技 2027 校招全栈开发笔试：一个可独立运行的「素材制作站」。用户浏览模板、上传图片、提交制作任务，任务在 Java 后台异步处理，用户可继续操作并查看历史结果。

**工作目录**：`d:\Desk_file\小影笔试`（仓库根目录；前端在 `frontend\`，后端在 `backend\`）。

**技术栈基线（不得擅自更换大版本）**

- 前端：Next.js 15（App Router）+ React 19 + TypeScript 5（strict）+ Tailwind CSS。
- 后端：Java 17 + Spring Boot 3.3.x + MyBatis（mybatis-spring-boot-starter 3.0.x）+ MySQL 8。
- 工具：npm 11 / Node 24 / Maven 3.9.13 / Git 2.52。
- 不引入 Redis、消息队列、对象存储、SSE/WebSocket 之外的非必要基础设施；题目不要求的一律不做。

**本机环境事实**

- `JAVA_HOME` 当前仍指向 JDK 8。执行任何 Maven / Java 命令前先设置：
  ```powershell
  $env:JAVA_HOME='D:\Environment\Java\jdk-17.0.18'; $env:Path="$env:JAVA_HOME\bin;$env:Path"
  ```
- Maven 3.9.13 已安装并在 PATH 中。
- 本机 MySQL 8 服务名为 `MySQL80`，端口 3306。连接信息只允许来自 `backend\.env`（或环境变量 `DB_URL` / `DB_USERNAME` / `DB_PASSWORD`），**不得写死在源码、SQL、README 或提示词里，也不要把真实密码提交到仓库**。若 `.env` 不存在或连不上数据库，直接停下来向用户索要，不要猜密码。
- 本机**没有安装 Docker**。Compose / Dockerfile 仍然必须交付（R-14），但 README 要如实标注「未在本机容器内验证」。
- 端口约定：前端 3000，后端 8080，MySQL 3306。

**目录结构约定（P0 建立，后续窗口遵守）**

```
d:\Desk_file\小影笔试\
├─ README.md
├─ .gitignore
├─ .github\workflows\ci.yml
├─ docs\            contract.md / schema.sql / seed.sql / progress.md
├─ assets\          templates\*.png（模板封面）、samples\*.jpg（演示上传图）
├─ scripts\         make-demo-assets.ps1、dev-backend.ps1、dev-frontend.ps1
├─ backend\         Maven 工程，包名 com.quvideo.studio
│  └─ storage\      uploads\、results\（运行期产物，gitignore）
├─ frontend\        Next.js 工程（src 目录）
└─ docker\          docker-compose.yml、mysql\init\*.sql
```

**契约纪律（最重要）**

- `docs/contract.md`、`docs/schema.sql`、`docs/seed.sql` 是唯一契约来源，动手前先读。
- 本窗口**不得擅自变更**接口路径、请求/响应字段名、状态与阶段枚举、表结构。确实必须变更时：先改 `docs/contract.md` 并写明影响面与需要同步的窗口，再改代码，最后在 `docs/progress.md` 记录。
- 任务状态、当前阶段、失败原因、结果地址必须由 Java 服务端写入 MySQL；前端**不得用定时器伪造阶段推进**。
- 查询接口只读，不允许因为「被查询」而推进任务。

**编码规范**

- 类名、方法名、字段名、变量名一律英文且见名知意；用户可见文案用中文。
- 只在逻辑不直观处写简短中文注释，不给未改动的代码补注释。
- 前端所有请求走统一封装的 `src/lib/api.ts`，不散落裸 `fetch`。

**范围纪律**

- 只实现本窗口列出的任务。不提前实现后续阶段的功能，不顺手重构其他模块，不添加题目未要求的扩展（幂等、断点续跑、自动重试、真实 AI、支付、会员等）。
- 遇到需求不明确、契约冲突或环境条件不足（缺密码、缺依赖、版本不兼容），**先提问，不要自行推测后硬写**。

**每个窗口收尾必须做三件事**

1. 执行本窗口「验收」里的命令，贴出真实输出（失败就修到通过，不要口头声称通过）。
2. 更新 `docs/progress.md`：窗口编号、完成内容、验证命令与结论、遗留问题、契约变更。
3. 汇报：改动文件清单、验证结果、未解决问题、下一窗口需要知道的事项。

**⟦通用上下文结束⟧**

---

## 2. 分阶段提示词

### 阶段 0 · 契约、数据库与演示素材

> 依赖：无。本阶段不写业务代码，只固化契约与素材，避免后续窗口各自发挥。

**⟦提示词开始⟧**

本轮任务：为「素材制作站」建立仓库骨架、接口契约、数据库结构与初始数据、全部本地演示素材，以及 README 骨架。**不要实现任何业务逻辑代码**（不写 Controller/Service/页面）。

一、目录与工程骨架

1. 按通用上下文里的目录结构创建空目录与占位文件（`.gitkeep`）。
2. 编写根目录 `.gitignore`：`node_modules/`、`.next/`、`out/`、`target/`、`backend/storage/`、`.env`、`*.log`、IDE 目录。
3. 创建 `backend\.env.example`（含 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`SERVER_PORT=8080`、`STORAGE_ROOT=storage`，值用占位符，不含真实密码）。

二、`docs\contract.md`（本次最重要产出）

必须包含以下章节，内容与附录 A 一致，可补充说明但不得改变字段名与枚举：

1. 系统组成与职责边界（Next.js 只做页面与代理，业务与持久化在 Java）。
2. 接口清单：方法、路径、鉴权要求、请求字段、响应字段、HTTP 状态码、错误码。
3. 枚举定义：任务状态 `QUEUED / PROCESSING / SUCCEEDED / FAILED`；阶段 `CHECK / GENERATE / FINALIZE / FINISHED`；失败阶段取前三者之一。
4. 状态机：允许的迁移，明确「终态不可回退」。
5. 统一错误体 `{ code, message, fieldErrors? }` 与错误码表。
6. 前端轮询约定：只轮询未完成任务、任务进入终态即停止、查询失败不等于任务失败。
7. 文件与静态资源约定：`/demo/**` 映射演示素材，`/results/**` 映射制作结果。
8. 环境变量与端口约定。

三、数据库脚本

1. `docs\schema.sql`：MySQL 8，`utf8mb4_0900_ai_ci`，库名 `quvideo_studio`。建表：`app_user`、`user_session`、`template_category`、`template`、`uploaded_asset`、`creation_task`、`task_asset`。要求：
   - 主键与唯一键明确，必要索引：`creation_task(user_id, created_at)`、`creation_task(status)`、`user_session(expires_at)`。
   - 金额/时间用 `DATETIME(3)`；所有表带 `created_at`，可变表带 `updated_at`。
   - 脚本可重复执行（`DROP TABLE IF EXISTS` 按外键逆序，或使用 `CREATE TABLE IF NOT EXISTS`，自行选一种并在文件头注释说明）。
2. `docs\seed.sql`：
   - 4 个分类：`creative`（创意图片）、`wedding`（婚纱写真）、`pet`（萌宠）、`festival`（节日祝福）。
   - 8 个模板，覆盖 1/2/3 张图三种素材数量要求，字段与附录 A 一致。
   - 2 个演示用户：`demo` / `demo1234`、`alice` / `alice1234`，`password_hash` 先写占位符 `__BCRYPT_HASH__`，并在文件头注释说明「阶段 2 会用 BCrypt 生成后回填」。
3. 在本机 MySQL 执行 `schema.sql` 与 `seed.sql` 验证语法（需要连接信息时向用户索要；若用户暂不提供，把脚本写到可执行状态并明确列为待验证项，不要伪造「执行成功」）。

四、演示素材（全部本地生成，不依赖外部服务）

1. 编写 `scripts\make-demo-assets.ps1`，用 PowerShell + `System.Drawing` 生成：
   - `assets\templates\` 下 8 张 1200×800 PNG 封面，每张含渐变色块、模板中文名、分类标签，文件名与模板 id 对应（如 `demo-postcard.png`）。
   - `assets\samples\` 下 2 张 1600×1200 JPG 演示上传图（`sample-01.jpg`、`sample-02.jpg`）。
2. 执行脚本，确认 8 + 2 个文件真实存在且尺寸正确（用 `System.Drawing.Image` 读回校验并打印结果）。
3. 约定：后端静态映射 `/demo/templates/**`、`/demo/samples/**` 指向 `assets` 目录（阶段 1 实现），`seed.sql` 的 `cover_url` 直接写 `/demo/templates/xxx.png`。

五、README 骨架与进度文件

1. 在根目录已有的空 `README.md` 里写完整章节标题（内容可用 `TODO(Px)` 占位）：项目简介、技术版本、目录结构、环境要求、启动/测试命令、数据库初始化、配置项、接口一览、任务状态与后台执行、演示脚本、身份方案、CI、Docker、已完成/未完成、部署与回滚、AI 工作流、素材来源。
2. 创建 `docs\progress.md`，写入表头与 P0 记录。

验收（逐条执行并贴输出）

- `Get-ChildItem -Recurse assets` 能看到 8 张封面 + 2 张示例图。
- 用 PowerShell 读回每张图尺寸并打印。
- `docs\schema.sql`、`docs\seed.sql` 已在本机 MySQL 执行（或明确列为「待用户提供连接信息」）。
- `docs\contract.md` 的接口与附录 A 一致，枚举无遗漏。
- 目录结构与上文约定完全一致。

结束时按通用上下文要求更新 `docs\progress.md` 并汇报。

**⟦提示词结束⟧**

---

### 阶段 1 · 后端骨架与模板接口

> 依赖：P0。

**⟦提示词开始⟧**

本轮任务：搭建 Spring Boot 后端骨架，跑通「分类 + 模板」读取接口与演示素材静态访问。只做这些，不实现登录、上传、任务。

必读：`docs\contract.md`、`docs\schema.sql`、`docs\seed.sql`、`docs\progress.md`。

一、工程搭建

1. `backend\pom.xml`：`spring-boot-starter-parent` 3.3.x，Java 17；依赖 `spring-boot-starter-web`、`spring-boot-starter-validation`、`mybatis-spring-boot-starter` 3.0.x、`mysql-connector-j`、`spring-security-crypto`（本阶段仅引入，不配置 Security 过滤链）、`lombok`（可选，若用则配置注解处理器）、`spring-boot-starter-test`。
2. 主类 `com.quvideo.studio.StudioApplication`。
3. `application.yml`：端口 `${SERVER_PORT:8080}`，数据源读 `DB_URL` / `DB_USERNAME` / `DB_PASSWORD`，MyBatis `map-underscore-to-camel-case: true`、`mapper-locations: classpath:mapper/*.xml`，文件上传 `max-file-size: 10MB`、`max-request-size: 40MB`。
4. 提供 `application-local.yml`（从 `.env` 风格读取本地连接）并在 `README` 里写清启动方式；**不要**把密码写进 yml。

二、基础设施

1. `common` 包：统一响应/错误体 `ApiError { code, message, fieldErrors }`、`BusinessException(code, status, message)`、`GlobalExceptionHandler`（覆盖参数校验、业务异常、404、500，返回契约里的错误码）。
2. `config` 包：`WebConfig` 实现 `WebMvcConfigurer`，把 `/demo/templates/**`、`/demo/samples/**` 映射到仓库 `assets` 目录（路径用配置项 `studio.assets-root`，默认 `../assets`，Windows 下注意 `file:` URI 写法）；同时配置开发期 CORS 允许 `http://localhost:3000`（`allowCredentials=true`）。
3. `storage` 根目录配置项 `studio.storage-root`（默认 `storage`），启动时自动创建 `uploads`、`results` 子目录。

三、模板接口

1. `TemplateCategoryMapper` / `TemplateMapper` + `resources/mapper/*.xml`，SQL 只查 `enabled = 1`，按 `sort_order` 排序。
2. `GET /api/templates?category=all|creative|wedding|pet|festival`：返回 `{ categories: [...], templates: [...] }`。`category` 为空或 `all` 返回全部；未知分类返回空列表而不是 500。
3. `GET /api/templates/{id}`：返回详情；不存在或已禁用返回 404 + `TEMPLATE_NOT_FOUND`。
4. `acceptedMimeTypes` 在库中用逗号分隔存储，出参转成数组；`requiredImageCount`、`maxFileSizeBytes` 原样返回数字类型。
5. 本阶段所有接口暂不需要登录（P2 接入鉴权后仍保持模板接口公开）。

四、验收

```powershell
$env:JAVA_HOME='D:\Environment\Java\jdk-17.0.18'; $env:Path="$env:JAVA_HOME\bin;$env:Path"
cd backend
mvn -q -DskipTests package
mvn spring-boot:run
# 另开终端：
curl.exe http://127.0.0.1:8080/api/templates
curl.exe "http://127.0.0.1:8080/api/templates?category=pet"
curl.exe http://127.0.0.1:8080/api/templates/demo-postcard
curl.exe -i http://127.0.0.1:8080/api/templates/not-exist
curl.exe -o cover.png http://127.0.0.1:8080/demo/templates/demo-postcard.png
```

要求：分类筛选生效；详情字段与契约一致；不存在模板返回 404 且错误码正确；封面能下载为有效 PNG。

结束时更新 `docs\progress.md`，记录后端启动端口、静态素材映射方式、遗留项。

**⟦提示词结束⟧**

---

### 阶段 2 · 后端登录鉴权与素材上传

> 依赖：P1。本阶段完成后，后端才允许出现「用户归属」语义。

**⟦提示词开始⟧**

本轮任务：实现轻量登录（用户名 + 密码 + 服务端 Session Token）、个人身份接口、图片上传与访问，并完成素材的服务端校验与落盘。不实现任务接口。

必读：`docs\contract.md`、`docs\schema.sql`、`docs\seed.sql`、`docs\progress.md`，以及 P1 的 `WebConfig`、全局异常处理。

一、身份与鉴权

1. 用 `spring-security-crypto` 的 `BCryptPasswordEncoder` 校验密码，**不要**引入完整 Spring Security 过滤链。
2. 生成两个演示用户的 BCrypt hash，回填 `docs\seed.sql` 的 `__BCRYPT_HASH__`，并同步到本机数据库；README 后续注明账号口令仅用于演示。
3. `POST /api/auth/login`：校验成功后生成 UUID token 写入 `user_session`（有效期 24h），响应体返回 `{ userId, username, displayName }`，同时 `Set-Cookie: STUDIO_SESSION=<token>; HttpOnly; Path=/; SameSite=Lax; Max-Age=86400`。
4. `POST /api/auth/logout`：删除会话记录并清 Cookie，返回 204。
5. `GET /api/auth/me`：返回当前用户，未登录 401 + `UNAUTHORIZED`。
6. `SessionAuthInterceptor` + `WebConfig` 注册：拦截 `/api/**`，放行 `/api/auth/login`、`/api/auth/logout` 与模板接口；把当前用户放入 `UserContext`（`ThreadLocal`，请求结束清理）。
7. 登录失败统一返回 401 + `INVALID_CREDENTIALS`，不区分「用户不存在」与「密码错误」。密码与 token 不写日志。

二、素材上传

1. `POST /api/assets`（`multipart/form-data`，字段 `file`、`templateId`）：
   - 校验模板存在（否则 `TEMPLATE_NOT_FOUND`）；
   - 校验 MIME 在模板 `acceptedMimeTypes` 内（否则 415 + `FILE_TYPE_NOT_ALLOWED`），同时校验扩展名与 MIME 一致；
   - 校验大小 ≤ 模板 `maxFileSizeBytes`（否则 413 + `FILE_TOO_LARGE`），空文件返回 400 + `EMPTY_FILE`；
   - 落盘 `storage/uploads/{userId}/{uuid}.{ext}`，写 `uploaded_asset` 记录（含 `user_id`、`template_id`、原始文件名、MIME、字节数、存储相对路径）；
   - 返回 201 `{ assetId, url, mimeType, sizeBytes, originalFilename }`，`url` 为 `/api/assets/{assetId}/content`。
2. `GET /api/assets/{assetId}/content`：仅资源所有者可访问，越权返回 404（不要返回 403，避免探测）；响应带正确 `Content-Type` 与 `Cache-Control: private, max-age=3600`。
3. 上传目录必须在 `.gitignore` 内；文件名使用服务端生成的 UUID，禁止直接使用客户端文件名拼接路径。

三、验收（PowerShell，真实执行并贴输出）

```powershell
$env:JAVA_HOME='D:\Environment\Java\jdk-17.0.18'; $env:Path="$env:JAVA_HOME\bin;$env:Path"
cd backend; mvn spring-boot:run
# 另开终端，用 curl.exe 带 cookie jar：
curl.exe -i -c cookies.txt -H "Content-Type: application/json" -d '{\"username\":\"demo\",\"password\":\"demo1234\"}' http://127.0.0.1:8080/api/auth/login
curl.exe -b cookies.txt http://127.0.0.1:8080/api/auth/me
curl.exe -b cookies.txt -F "file=@..\assets\samples\sample-01.jpg" -F "templateId=demo-postcard" http://127.0.0.1:8080/api/assets
curl.exe -i -b cookies.txt -F "file=@..\README.md" -F "templateId=demo-postcard" http://127.0.0.1:8080/api/assets
curl.exe -i http://127.0.0.1:8080/api/assets/<assetId>/content
```

要求：登录成功下发 Cookie；未登录访问受保护接口 401；jpg 上传成功且能按 url 取回；txt 被拒（415）；未登录取素材 401；错误码与契约一致。补充验证「用户 alice 用 demo 的 assetId 访问返回 404」。

结束时更新 `docs\progress.md`，写明演示账号、Cookie 名称、存储路径规则、遗留项。

**⟦提示词结束⟧**

---

### 阶段 3 · 后端任务受理、异步三阶段与模拟开关

> 依赖：P2。本阶段是整题的核心，重点在服务端状态机与失败中断。

**⟦提示词开始⟧**

本轮任务：实现制作任务的受理、Java 后台异步执行「素材检查 → 模拟生成 → 结果整理」三阶段、状态与阶段持久化、任务/历史查询，以及可重复的阶段失败与耗时模拟开关。不写前端。

必读：`docs\contract.md`、`docs\schema.sql`、`docs\progress.md`、P2 的上传与鉴权实现。

一、任务受理

1. `POST /api/tasks`，body `{ templateId, assetIds: string[] }`，返回 202 `{ taskId, status: "QUEUED", currentStage: null, createdAt }`。
2. 受理时完成全部必要校验（缺一不可）：
   - 模板存在且启用；
   - `assetIds` 去重后数量等于 `requiredImageCount`（否则 400 + `ASSET_COUNT_MISMATCH`）；
   - 每个 asset 存在、属于当前用户、属于该模板（否则 400 + `ASSET_INVALID`）。
3. 校验通过后落库：`creation_task`（`status=QUEUED`、`current_stage=NULL`）+ `task_asset`（带 `slot_index`，顺序与请求一致），然后**立即返回**，不等待制作。

二、异步执行

1. 用 `ThreadPoolTaskExecutor`（核心 4、队列 100、线程名前缀 `task-worker-`）+ `@Async` 或显式 `executor.execute(...)` 提交任务；提交失败时把任务置为 `FAILED` + `failure_stage=CHECK`、`failure_reason=任务调度失败`。
2. 任务执行顺序固定为 `CHECK → GENERATE → FINALIZE`，每一步都要：
   - 先把 `current_stage` 更新为该阶段并提交事务（保证外部轮询能观察到独立边界）；
   - 再按模拟耗时 sleep（默认 `CHECK=2000ms`、`GENERATE=6000ms`、`FINALIZE=2000ms`，读配置项 `studio.simulation.delays.*`）；
   - 检查模拟失败开关，命中则抛业务异常进入失败流程。
3. 三阶段职责（可用简单实现，但要有真实边界）：
   - `CHECK`：核对任务关联素材文件在磁盘上存在且大小非 0；
   - `GENERATE`：不调用真实 AI，仅记录模拟生成完成（可写入中间标记）；
   - `FINALIZE`：把模板封面复制到 `storage/results/{taskId}.png`，写入 `result_url=/results/{taskId}.png`。
4. 失败处理：任一步失败立即停止后续步骤，事务内写 `status=FAILED`、`failure_stage=<失败阶段>`、`failure_reason=<可理解的中文原因>`、`finished_at`；异常不得吞掉，日志记录 taskId 与阶段。
5. 成功：写 `status=SUCCEEDED`、`current_stage=FINISHED`、`result_url`、`finished_at`。
6. 状态更新必须防止回退：所有状态写入使用条件更新，例如 `UPDATE creation_task SET ... WHERE id = ? AND status IN ('QUEUED','PROCESSING')`；受影响行数为 0 时放弃更新并记录日志。终态不可被任何后续请求改写。
7. 服务重启不恢复未完成任务（题目不要求）：启动时把残留的 `QUEUED/PROCESSING` 标记为 `FAILED`、`failure_stage=CHECK`、`failure_reason=服务重启导致任务中断`，并在 README 说明。

三、查询接口

1. `GET /api/tasks/{taskId}`：仅任务所有者可读，否则 404；返回契约中的 `TaskDetail`（含 `templateTitle`、`templateCoverUrl`、`status`、`currentStage`、`failureStage`、`failureReason`、`resultUrl`、`createdAt`、`updatedAt`、`finishedAt`）。
2. `GET /api/tasks`：返回当前用户全部任务，按 `created_at DESC`，字段为 `TaskSummary`。**只读**，不得触发任何状态推进。
3. `/results/**` 静态映射到 `storage/results`（`WebConfig` 补充），结果图片可直接预览。

四、模拟开关（开发用，不进正式页面）

1. `SimulationProperties`：`enabled`（默认 true）、三阶段耗时、`failStage`（`CHECK/GENERATE/FINALIZE/null`）、`failReason`。
2. `GET /api/dev/simulation` 返回当前配置；`PUT /api/dev/simulation` 修改配置，**只对之后新创建的任务生效**，可反复设置与清除（`failStage=null` 关闭）。
3. `studio.simulation.enabled=false` 时 `/api/dev/**` 返回 404，README 说明生产配置下关闭。
4. 配置存内存即可（单实例），README 明确「重启后恢复默认」。

五、验收（真实执行，贴输出）

```powershell
# 1) 正常链路：提交后立即查询，应看到 QUEUED/CHECK，随后逐阶段推进到 SUCCEEDED
curl.exe -b cookies.txt -H "Content-Type: application/json" -d '{\"templateId\":\"demo-postcard\",\"assetIds\":[\"<id1>\",\"<id2>\"]}' http://127.0.0.1:8080/api/tasks
# 2) 指定阶段失败：PUT failStage=GENERATE 后提交新任务，应停在 GENERATE 且后续不进入 FINALIZE
# 3) 终态稳定：对已完成任务连续查询 10 次，状态不得变化
# 4) 越权：用 alice 的 Cookie 查询 demo 的 taskId，应 404
# 5) 数量不符：assetIds 只传 1 个，应 400 + ASSET_COUNT_MISMATCH
```

要求：能观察到三个独立阶段边界；失败阶段与原因入库并可查询；查询不会推进任务；时间线可通过 `updated_at` 佐证。

结束时更新 `docs\progress.md`，写明线程池配置、状态条件更新策略、模拟接口用法、重启降级策略。

**⟦提示词结束⟧**

---

### 阶段 4 · 后端自动化测试

> 依赖：P3。只写测试，除非为了可测性需要极小重构（重构须在汇报中单列）。

**⟦提示词开始⟧**

本轮任务：为后端核心行为编写自动化测试，重点覆盖「步骤顺序」「失败中断」「查询不改状态」「用户数据隔离」「上传校验」。不写前端，不扩大功能范围。

必读：`docs\contract.md`、`docs\progress.md`、P3 的任务执行器与 `SimulationProperties`。

一、测试环境

1. 新建 `backend\src\test\resources\application-test.yml`：数据源指向 `quvideo_studio_test`（库名可用环境变量 `TEST_DB_URL` 覆盖），`studio.simulation.delays.*=0`。
2. 用 `spring.sql.init` 在测试启动时执行 `docs\schema.sql` 与 `docs\seed.sql` 的等价脚本（把 SQL 复制到 `src\test\resources\sql\`，避免测试依赖仓库相对路径）。
3. CI 兼容：测试通过环境变量读取数据库连接，默认值仅用于本地。

二、必须覆盖的用例

**任务编排（可用 `@SpringBootTest` + 真实执行器，延迟置 0）**
1. 正常任务按 `CHECK → GENERATE → FINALIZE` 顺序推进，最终 `SUCCEEDED` 且 `result_url` 非空。
2. 阶段顺序断言：用 `task_stage_log`（若未建此表，改为在测试中订阅阶段更新或用 `@SpyBean`/事件记录顺序，不要为此改动生产表结构）验证顺序严格递增，不跳步、不重排。
3. `failStage=GENERATE` 时任务 `FAILED`，`failure_stage=GENERATE`，且 `FINALIZE` 从未执行、`result_url` 为空。
4. `failStage=CHECK` 时 `GENERATE`、`FINALIZE` 均未执行。
5. 已成功任务再查询 5 次，`status` 与 `current_stage` 不变。

**查询与隔离**
6. 用户 A 无法查询用户 B 的任务（404）。
7. `GET /api/tasks` 只返回当前用户记录，且按创建时间倒序。

**上传与模板**
8. 上传合法 jpg 成功；`.txt` 返回 415；超过模板大小限制返回 413；空文件 400。
9. 不存在模板详情返回 404 + `TEMPLATE_NOT_FOUND`。
10. 未登录访问受保护接口返回 401。

**受理校验**
11. `assetIds` 数量不符返回 `ASSET_COUNT_MISMATCH`；使用他人 asset 返回 `ASSET_INVALID`。

三、约束

- 不引入 Testcontainers（本机无 Docker）；测试只依赖本机 MySQL，README 与 CI 都需给出建库命令。
- 测试之间必须可重复执行：每个用例前清理 `creation_task`、`task_asset`、`uploaded_asset`、`user_session`，保留用户与模板种子。
- 异步断言用 `Awaitility` 或「轮询 + 超时（≤10s）」，禁止 `Thread.sleep` 硬等。
- 不为了让测试通过而削弱生产代码的校验逻辑。

四、验收

```powershell
$env:JAVA_HOME='D:\Environment\Java\jdk-17.0.18'; $env:Path="$env:JAVA_HOME\bin;$env:Path"
cd backend
mvn test
```

要求：`mvn test` 全绿，输出中能看到上述用例名称；连续执行两次仍全绿（验证可重复性）。汇报中列出用例清单与总耗时。

结束时更新 `docs\progress.md`，写明测试库名、测试命令、CI 所需环境变量。

**⟦提示词结束⟧**

---

### 阶段 5 · 前端骨架、设计系统、登录与模板列表

> 依赖：P1。视觉参考：深色主题、顶部导航、胶囊分类、卡片网格（见 `docs\reference\` 下的截图，若未收录则以本提示词描述为准）。

**⟦提示词开始⟧**

本轮任务：搭建 Next.js 前端工程与设计系统，实现登录页与模板列表页（分类筛选、卡片、加载/空/错误状态），通过代理调用 Java 接口。不实现详情页与任务逻辑。

必读：`docs\contract.md`、`docs\progress.md`、`backend\.env.example`（了解端口）。仅需读后端模板接口相关代码，不要通读后端。

一、工程搭建（不使用交互式脚手架，手写配置避免卡在交互提示）

1. `frontend\package.json`：`next@15.x`、`react@19.x`、`react-dom@19.x`、`typescript`、`@types/*`、`tailwindcss@4` + `@tailwindcss/postcss`、`zustand`。脚本：`dev`、`build`、`start`、`lint`（`next lint` 或 `eslint .`，与 Next 15 兼容为准）、`typecheck`（`tsc --noEmit`）。
2. `tsconfig.json` 开启 `strict`、路径别名 `@/*` → `src/*`。
3. `next.config.ts`：`rewrites` 把 `/api/:path*` 代理到 `http://127.0.0.1:8080/api/:path*`，`/demo/:path*` 与 `/results/:path*` 同样代理到 Java，使浏览器同源、Cookie 生效。
4. 提交 `package-lock.json`。

二、设计系统（对齐参考截图，中文文案）

1. Tailwind 主题变量：背景 `#0E0F11`、卡片 `#16181B`、卡片悬浮 `#1D2024`、边框 `#262A2F`、主色（品牌绿）`#7BA300`、主色悬浮 `#8CB800`、正文 `#F5F6F7`、次要文字 `#9AA0A6`、危险 `#E5484D`、警告 `#F5A524`。
2. 圆角 12–16px，卡片阴影克制；字体 `PingFang SC / Noto Sans SC / Microsoft YaHei`。
3. 公共组件：`AppHeader`（logo、站点名、当前用户名、退出登录）、`CategoryTabs`、`TemplateCard`、`Skeleton`、`EmptyState`、`ErrorState`（含重试按钮）、`Button`、`StatusBadge`。
4. 语义与可访问性：按钮用 `<button>`/`<a>`，图标按钮必须有 `aria-label`，保留键盘 `:focus-visible` 描边，上传区使用 `<input type="file">` 并关联 `<label>`。

三、数据层

1. `src/lib/api.ts`：`apiFetch<T>(path, options)` 统一处理 `credentials: 'include'`、JSON 解析、非 2xx 抛 `ApiError { status, code, message }`；`401` 时清空登录态并跳转 `/login`。
2. `src/lib/types.ts`：模板、分类、任务的 TypeScript 类型，字段与契约一一对应（任务类型可先声明，P7 使用）。
3. `src/stores/authStore.ts`（zustand）：`user`、`loading`、`login()`、`logout()`、`restore()`（调用 `/api/auth/me`）。
4. 路由分组：`src/app/(auth)/login/page.tsx`、`src/app/(main)/layout.tsx`（含 AppHeader 与登录守卫）、`src/app/(main)/page.tsx`（模板列表）、`src/app/(main)/templates/[id]/page.tsx`（本阶段先放占位，P6 实现）、`src/app/(main)/history/page.tsx`（占位）。

四、页面行为

1. 登录页：用户名/密码、提交中禁用、错误提示（`INVALID_CREDENTIALS` 显示「用户名或密码错误」）、成功后跳转列表页；已登录访问直接跳转。
2. 列表页：进入即请求 `/api/templates`；分类胶囊默认「全部」，切换后按 `category` 参数请求（或前端过滤，但必须以接口数据为准）；卡片展示封面、标题、分类、素材张数；点击进入 `/templates/{id}`。
3. 状态：首次加载显示骨架（至少 8 个占位卡片）；空数据显示 EmptyState；请求失败显示 ErrorState + 「重新加载」；图片加载失败用占位底色兜底。
4. 退出登录调用 `/api/auth/logout` 后回到登录页，并清空前端缓存。

五、验收

```powershell
cd frontend
npm ci
npm run lint
npm run typecheck
npm run build
npm run dev
```

要求：以上命令全部通过；浏览器打开 `http://localhost:3000` 未登录跳转登录页；登录后能看到 8 个模板卡片与 4 个分类；切换分类结果变化；停掉后端后刷新列表出现错误态与重试按钮（验证完再恢复后端）。

结束时更新 `docs\progress.md`，记录设计令牌、代理配置、新增依赖版本。

**⟦提示词结束⟧**

---

### 阶段 6 · 前端模板详情、素材上传与提交

> 依赖：P2、P5。视觉参考：左侧大封面 + 上传区 + 底部「立即制作」，右侧历史/任务区。

**⟦提示词开始⟧**

本轮任务：实现模板详情页与素材上传交互，完成提交前的全部校验与状态反馈，提交成功后把任务交给任务区展示。任务跟踪逻辑留给 P7，本阶段只需「受理成功后立即可见任务卡片（等待处理）」。

必读：`docs\contract.md`、`docs\progress.md`、`src/lib/api.ts`、`src/lib/types.ts`、`src/components/**`、P2 上传接口与 P3 任务接口的契约。不要通读后端代码。

一、详情页数据

1. `GET /api/templates/{id}`：加载中显示骨架；404 显示「模板不存在」并给返回列表入口；其他错误显示可重试错误态。
2. 布局（桌面端两栏，小屏单栏堆叠）：
   - 左栏：返回按钮、模板标题、大封面预览（比例 4:3 或 16:10，圆角）、描述、素材要求（需要 N 张、支持 JPG/PNG、单张 ≤ X MB）。
   - 左栏下方：「上传素材」区，按 `requiredImageCount` 渲染 N 个上传槽位；再下方为品牌绿主按钮「立即制作」。
   - 右栏：「我的制作」任务区（本阶段展示本次会话新提交的任务，P7 扩展为历史与轮询）。

二、上传槽位交互

1. 每个槽位状态：`idle`（虚线框 + 图标 + 「点击上传」）、`uploading`（缩略图 + 进度/加载遮罩）、`uploaded`（缩略图 + 「替换」「移除」）、`failed`（错误文案 + 「重试」）。
2. 选择文件后先做本地校验（类型、大小、是否已选满），不通过直接在该槽位提示，不发请求；通过后立即调用 `POST /api/assets`（`FormData`: `file`、`templateId`），成功后保存 `assetId` 与后端 `url`。
3. 预览使用 `URL.createObjectURL` 做即时预览，上传成功后以服务端 `url` 为准；**移除或替换时必须 `revokeObjectURL`**，避免内存泄漏。
4. 支持「替换」直接覆盖该槽位（旧 asset 不删除，服务端不要求清理）；「移除」清空槽位并允许重新选择。
5. 上传失败按后端错误码映射中文文案：`FILE_TYPE_NOT_ALLOWED` → 「仅支持 JPG/PNG 图片」；`FILE_TOO_LARGE` → 「图片超过 X MB」；网络错误 → 「上传失败，请重试」。
6. 全部槽位的 `<input type="file">` 必须带 `aria-label`（如「上传第 1 张素材」），图标按钮带 `aria-label`。

三、提交

1. 提交条件：所有槽位均为 `uploaded` 且无进行中的上传；否则按钮禁用并提示「还需上传 N 张素材」。
2. 点击后：按钮进入「提交中…」并禁用（防重复点击）；调用 `POST /api/tasks`，body `{ templateId, assetIds }`，顺序与槽位一致。
3. 202 成功：**立即结束「提交中」状态**，清空槽位（或保留并标记已提交，二选一并说明），在右侧任务区插入一条 `等待处理` 任务卡片，展示任务 ID 简短形式与创建时间。
4. 失败处理：`400/404/401` 分别给出可理解文案，按钮恢复可点击，素材保留不丢；`401` 走统一登录跳转。
5. 不实现轮询（P7 实现），但任务卡片组件需预留 `status`、`currentStage`、`failureReason`、`resultUrl` 的展示位。

四、验收

```powershell
cd frontend
npm run lint; npm run typecheck; npm run build
```

手工验收清单（逐条执行并记录结果）：
1. 正常上传 2 张图 → 提交成功 → 右侧出现「等待处理」任务，按钮不再是「提交中」。
2. 上传 txt → 槽位内报类型错误，且没有发出请求（Network 面板确认）。
3. 上传超过 5MB 的 jpg → 报大小错误。
4. 只上传 1 张时提交按钮禁用并提示还差 1 张。
5. 访问 `/templates/not-exist` → 模板不存在页面。
6. 停掉后端后进入详情页 → 错误态 + 重试。
7. 键盘 Tab 可以走完上传、替换、移除、提交。

结束时更新 `docs\progress.md`，写明上传状态设计、错误码映射、已知限制（本阶段不轮询）。

**⟦提示词结束⟧**

---

### 阶段 7 · 前端多任务跟踪、历史页与刷新恢复

> 依赖：P3、P6。这是前端最容易出问题的部分，重点在多任务隔离与查询生命周期。

**⟦提示词开始⟧**

你是一名资深全栈工程师，正在完成小影科技 2027 校招全栈开发笔试：一个可独立运行的「素材制作站」。用户浏览模板、上传图片、提交制作任务，任务在 Java 后台异步处理，用户可继续操作并查看历史结果。

**工作目录**：`d:\Desk_file\小影笔试`（仓库根目录；前端在 `frontend\`，后端在 `backend\`）。

**技术栈基线（不得擅自更换大版本）**

- 前端：Next.js 15（App Router）+ React 19 + TypeScript 5（strict）+ Tailwind CSS。
- 后端：Java 17 + Spring Boot 3.3.x + MyBatis（mybatis-spring-boot-starter 3.0.x）+ MySQL 8。
- 工具：npm 11 / Node 24 / Maven 3.9.13 / Git 2.52。
- 不引入 Redis、消息队列、对象存储、SSE/WebSocket 之外的非必要基础设施；题目不要求的一律不做。

**本机环境事实**

- `JAVA_HOME` 当前仍指向 JDK 8。执行任何 Maven / Java 命令前先设置：
  ```powershell
  $env:JAVA_HOME='D:\Environment\Java\jdk-17.0.18'; $env:Path="$env:JAVA_HOME\bin;$env:Path"
  ```
- Maven 3.9.13 已安装并在 PATH 中。
- 本机 MySQL 8 服务名为 `MySQL80`，端口 3306。连接信息只允许来自 `backend\.env`（或环境变量 `DB_URL` / `DB_USERNAME` / `DB_PASSWORD`），**不得写死在源码、SQL、README 或提示词里，也不要把真实密码提交到仓库**。若 `.env` 不存在或连不上数据库，直接停下来向用户索要，不要猜密码。
- 本机**没有安装 Docker**。Compose / Dockerfile 仍然必须交付（R-14），但 README 要如实标注「未在本机容器内验证」。
- 端口约定：前端 3000，后端 8080，MySQL 3306。

**目录结构约定（P0 建立，后续窗口遵守）**

```
d:\Desk_file\小影笔试\
├─ README.md
├─ .gitignore
├─ .github\workflows\ci.yml
├─ docs\            contract.md / schema.sql / seed.sql / progress.md
├─ assets\          templates\*.png（模板封面）、samples\*.jpg（演示上传图）
├─ scripts\         make-demo-assets.ps1、dev-backend.ps1、dev-frontend.ps1
├─ backend\         Maven 工程，包名 com.quvideo.studio
│  └─ storage\      uploads\、results\（运行期产物，gitignore）
├─ frontend\        Next.js 工程（src 目录）
└─ docker\          docker-compose.yml、mysql\init\*.sql
```

**契约纪律（最重要）**

- `docs/contract.md`、`docs/schema.sql`、`docs/seed.sql` 是唯一契约来源，动手前先读。
- 本窗口**不得擅自变更**接口路径、请求/响应字段名、状态与阶段枚举、表结构。确实必须变更时：先改 `docs/contract.md` 并写明影响面与需要同步的窗口，再改代码，最后在 `docs/progress.md` 记录。
- 任务状态、当前阶段、失败原因、结果地址必须由 Java 服务端写入 MySQL；前端**不得用定时器伪造阶段推进**。
- 查询接口只读，不允许因为「被查询」而推进任务。

**编码规范**

- 类名、方法名、字段名、变量名一律英文且见名知意；用户可见文案用中文。
- 只在逻辑不直观处写简短中文注释，不给未改动的代码补注释。
- 前端所有请求走统一封装的 `src/lib/api.ts`，不散落裸 `fetch`。

**范围纪律**

- 只实现本窗口列出的任务。不提前实现后续阶段的功能，不顺手重构其他模块，不添加题目未要求的扩展（幂等、断点续跑、自动重试、真实 AI、支付、会员等）。
- 遇到需求不明确、契约冲突或环境条件不足（缺密码、缺依赖、版本不兼容），**先提问，不要自行推测后硬写**。

**每个窗口收尾必须做三件事**

1. 执行本窗口「验收」里的命令，贴出真实输出（失败就修到通过，不要口头声称通过）。
2. 更新 `docs/progress.md`：窗口编号、完成内容、验证命令与结论、遗留问题、契约变更。

**⟦提示词结束⟧**

---

### 阶段 8 · CI、Docker Compose、README 完稿与交付自检

> 依赖：P4、P7。

**⟦提示词开始⟧**

本轮任务：补齐工程交付物——GitHub Actions、Dockerfile 与 docker compose、完整 README、逐条需求自检表，并做一次端到端回归。此阶段允许修改前序代码，但只修 Bug 与交付缺口，不新增功能。

必读：`docs\contract.md`、`docs\progress.md`、根 `README.md`（骨架）、`backend\pom.xml`、`frontend\package.json`。

一、CI（`.github\workflows\ci.yml`）

1. 触发：`push` 与 `pull_request` 到任意分支。
2. `frontend` job：Node 22/24 + `npm ci` → `npm run lint` → `npm run typecheck` → `npm run build`，缓存 npm。
3. `backend` job：JDK 17（`actions/setup-java`）+ `mysql:8` service（healthcheck，初始化 `docs/schema.sql`、`docs/seed.sql`）+ `mvn -B test` + `mvn -B -DskipTests package`；通过环境变量注入测试库连接。
4. 两个 job 都要能在无 Docker 的开发者机器之外独立通过；检查 YAML 语法（可用 `npx yaml-lint` 或人工逐行核对缩进）。
5. README 中贴出 CI 检查项与本地等价命令。

二、容器交付

1. `backend\Dockerfile`：多阶段（`maven:3.9-eclipse-temurin-17` 构建 → `eclipse-temurin:17-jre` 运行），非 root 用户，暴露 8080，`STORAGE_ROOT=/data/storage`。
2. `frontend\Dockerfile`：多阶段（`node:22-alpine` 构建 → 运行），Next 使用 `output: 'standalone'`，暴露 3000，`NEXT_PUBLIC_*` 不需要时不要引入。
3. `docker\docker-compose.yml`：
   - `mysql:8`（`MYSQL_DATABASE=quvideo_studio`，挂载 `docker/mysql/init/01-schema.sql`、`02-seed.sql`，healthcheck）；
   - `backend`（`depends_on: mysql: condition: service_healthy`，环境变量指向 `mysql` 服务，volume 持久化 `storage`）；
   - `frontend`（`depends_on: backend`，代理目标改为 `http://backend:8080`，通过环境变量 `BACKEND_ORIGIN` 控制）。
   - 变量集中到 `docker\.env.example`，真实密码不提交。
4. 根目录补 `.dockerignore`（`node_modules`、`.next`、`target`、`storage`）。
5. 本机无 Docker：**不要伪造 `docker compose up` 成功**。用 `docker compose config` 无法执行时，改为逐行核对 YAML + 变量替换 + Dockerfile 指令，并在 README 与 progress 里标注「未在本机验证容器启动」。

三、README 完稿（覆盖 R-13 全部条目）

按以下顺序写实：
1. 项目简介与完成度概览（一句话结论 + 功能清单）。
2. 技术版本表（Next/React/TS/Spring Boot/MyBatis/MySQL/Node/Maven）与选择理由。
3. 项目结构（目录树 + 各目录职责）。
4. 环境要求与启动命令：本地（MySQL 建库导入、后端、前端）与 Compose 两套，逐条命令可复制。
5. 配置项表：变量名、含义、示例值（不含真实密码）。
6. 数据库初始化、种子数据、演示素材生成（`scripts/make-demo-assets.ps1`）。
7. 接口一览表：方法/路径/用途/主要字段/错误码，与 `docs/contract.md` 保持一致。
8. 任务状态机、三阶段执行、失败中断、查询只读、重启降级策略；附一段「状态时间线」示意。
9. 演示步骤：成功链路、指定阶段失败（`PUT /api/dev/simulation` 的完整 curl）、调整耗时、多任务、刷新恢复、两个账号切换。
10. 用户身份与个人记录方案（轻量登录、Session Token、数据归属、演示账号）。
11. CI 说明（检查项、触发条件、本地等价命令）。
12. 已完成 / 未完成 / 已知限制（明确列出：服务重启不恢复执行、素材不清理、单实例内存模拟配置、Docker 未本机验证）。
13. 部署与回滚基本步骤。
14. AI 工作流说明：如何拆解（指向本 `prompt.md`）、如何提供上下文（契约文件 + 进度文件）、如何验证与修正；举 1 个具体例子（例如「阶段 3 用 curl 时间线发现阶段被跳步，如何定位并修正」），不提交私人聊天记录。
15. 素材与第三方来源（自生成素材需说明脚本生成；引用开源库需列名称与许可证）。
16. 需求自检表：R-01 ~ R-14 逐条列出「实现位置（文件/接口）+ 验证方式 + 结论」。

四、回归与交付

1. 完整跑一遍：`mvn test`、`npm run lint`、`npm run typecheck`、`npm run build`、后端启动 + 前端构建产物启动。
2. 端到端演示一遍 README 的演示步骤，记录实际输出（任务 ID、状态时间线、失败原因）。
3. 核对交付物：前后端源码、`package-lock.json`、`pom.xml`（或依赖清单）、`docs/schema.sql` + `seed.sql`、`.github/workflows/ci.yml`、`docker/**`、README、`.env.example`。确认压缩包排除 `node_modules`、`.next`、`target`、`storage`。
4. 在 `docs\progress.md` 汇总全部窗口的完成情况与遗留问题，并标注验收 commit（若已初始化 Git，提交并记录 hash；未初始化则说明）。

验收

- 四条前端命令 + 两条 Maven 命令全部通过，贴真实输出。
- README 自检表 R-01~R-14 无空缺，未实现项如实标注。
- `docs\progress.md` 覆盖 P0~P8 全部记录。
- 工作区干净（无临时脚本、无密码、无构建产物）。

结束时汇报：交付物清单、自检结论、仍存在的风险与未验证项。

**⟦提示词结束⟧**

---

## 3. 窗口间交接与返工

### 3.1 交接检查（每阶段结束前自查）

- [ ] `docs\progress.md` 已追加本阶段记录（完成内容 / 验证命令与结果 / 遗留问题 / 契约变更）。
- [ ] 契约若变更，`docs\contract.md` 已先行更新，并写明受影响的后续阶段。
- [ ] 没有把真实密码、临时文件、构建产物留在工作区。
- [ ] 下一阶段所需的接口已能真实跑通（不是只写了代码）。

### 3.2 后续窗口发现前序问题的修复模板

新开窗口时使用下面这段，避免带着「上一个窗口的结论」猜：

```text
修复窗口：上一阶段遗留问题

现象：<具体现象，含请求/响应或截图描述>
复现步骤：<命令或页面操作>
预期：<按 docs/contract.md 的哪一条>
已排除：<已经验证过、不成立的假设>
范围：只修这个问题，不改接口契约、不重构无关代码。
完成后：说明根因、改动文件、验证命令与结果，并更新 docs/progress.md。
```

### 3.3 明确的人工介入点

| 时机 | 需要用户提供/确认 |
|---|---|
| P0、P1、P2、P4 | 本机 MySQL 的连接账号与密码（写入 `backend\.env`，不提交） |
| P5 完成后 | 视觉走查：深色主题、间距、信息层级是否可接受 |
| P6 完成后 | 上传交互手感（替换/移除/失败重试）确认 |
| P7 完成后 | 多任务与刷新恢复的演示确认 |
| P8 | 是否初始化 Git 仓库并提交验收 commit |

---

## 4. 执行顺序速查（按窗口复制）

| 窗口 | 粘贴内容 |
|---|---|
| 1 | §1 通用上下文 + 阶段 0 |
| 2 | §1 通用上下文 + 阶段 1 |
| 3 | §1 通用上下文 + 阶段 2 |
| 4 | §1 通用上下文 + 阶段 3 |
| 5 | §1 通用上下文 + 阶段 4 |
| 6 | §1 通用上下文 + 阶段 5 |
| 7 | §1 通用上下文 + 阶段 6 |
| 8 | §1 通用上下文 + 阶段 7 |
| 9 | §1 通用上下文 + 阶段 8 |

---

## 附录 A · 契约基线（阶段 0 据此生成 `docs\contract.md`）

### A.1 接口清单

所有接口前缀 `/api`，除标注「公开」外均需 `STUDIO_SESSION` Cookie。

| 方法 | 路径 | 说明 | 关键请求字段 | 关键响应字段 |
|---|---|---|---|---|
| POST | `/api/auth/login` | 公开，登录 | `username`, `password` | `userId`, `username`, `displayName`；Set-Cookie |
| POST | `/api/auth/logout` | 退出 | — | 204 |
| GET | `/api/auth/me` | 当前用户 | — | `userId`, `username`, `displayName` |
| GET | `/api/templates` | 公开，模板列表 | query `category` | `categories[]`, `templates[]` |
| GET | `/api/templates/{id}` | 公开，模板详情 | — | 模板全字段 |
| POST | `/api/assets` | 上传素材（multipart） | `file`, `templateId` | `assetId`, `url`, `mimeType`, `sizeBytes`, `originalFilename` |
| GET | `/api/assets/{assetId}/content` | 素材内容（仅所有者） | — | 图片二进制 |
| POST | `/api/tasks` | 提交制作任务 | `templateId`, `assetIds[]` | 202：`taskId`, `status`, `currentStage`, `createdAt` |
| GET | `/api/tasks/{taskId}` | 任务详情（仅所有者） | — | TaskDetail |
| GET | `/api/tasks` | 当前用户任务列表 | — | `items[]`（TaskSummary） |
| GET | `/api/dev/simulation` | 读取模拟配置 | — | `enabled`, `delaysMs`, `failStage`, `failReason` |
| PUT | `/api/dev/simulation` | 修改模拟配置 | `delaysMs`, `failStage`, `failReason` | 同上 |

### A.2 数据字段

`TemplateSummary`：`id`, `title`, `category`, `coverUrl`, `description`, `requiredImageCount`
`TemplateDetail`：上面全部 + `acceptedMimeTypes: string[]`, `maxFileSizeBytes: number`
`TaskSummary`：`id`, `templateId`, `templateTitle`, `templateCoverUrl`, `status`, `currentStage`, `failureStage`, `failureReason`, `resultUrl`, `createdAt`
`TaskDetail`：上面全部 + `updatedAt`, `finishedAt`

### A.3 枚举

- `status`：`QUEUED`（等待处理）→ `PROCESSING`（处理中）→ `SUCCEEDED`（成功）/ `FAILED`（失败）。终态不可回退。
- `currentStage`：`CHECK`（素材检查）、`GENERATE`（模拟生成）、`FINALIZE`（结果整理）、`FINISHED`（全部完成）；`QUEUED` 时为 `null`。
- `failureStage`：`CHECK` / `GENERATE` / `FINALIZE` / `null`。

### A.4 错误码

| HTTP | code | 场景 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 参数缺失或格式错误 |
| 400 | `ASSET_COUNT_MISMATCH` | 素材数量与模板要求不符 |
| 400 | `ASSET_INVALID` | 素材不存在、不属于当前用户或模板 |
| 400 | `EMPTY_FILE` | 空文件 |
| 401 | `UNAUTHORIZED` | 未登录或会话过期 |
| 401 | `INVALID_CREDENTIALS` | 用户名或密码错误 |
| 404 | `TEMPLATE_NOT_FOUND` | 模板不存在或已禁用 |
| 404 | `TASK_NOT_FOUND` | 任务不存在或不属于当前用户 |
| 404 | `ASSET_NOT_FOUND` | 素材不存在或无权访问 |
| 413 | `FILE_TOO_LARGE` | 超过模板允许大小 |
| 415 | `FILE_TYPE_NOT_ALLOWED` | MIME/扩展名不在白名单 |
| 500 | `INTERNAL_ERROR` | 未预期异常 |

### A.5 表结构要点

| 表 | 关键字段 |
|---|---|
| `app_user` | `id`, `username`(uniq), `password_hash`, `display_name`, `created_at` |
| `user_session` | `token`(PK), `user_id`, `expires_at`, `created_at` |
| `template_category` | `code`(PK), `name`, `sort_order` |
| `template` | `id`(PK, varchar), `title`, `category`, `cover_url`, `description`, `required_image_count`, `accepted_mime_types`, `max_file_size_bytes`, `sort_order`, `enabled` |
| `uploaded_asset` | `id`(PK, uuid), `user_id`, `template_id`, `original_filename`, `stored_path`, `mime_type`, `size_bytes`, `created_at` |
| `creation_task` | `id`(PK, uuid), `user_id`, `template_id`, `status`, `current_stage`, `failure_stage`, `failure_reason`, `result_url`, `created_at`, `updated_at`, `finished_at` |
| `task_asset` | `task_id`, `asset_id`, `slot_index`，联合主键 |

### A.6 前端轮询约定

- 间隔 1500ms，只请求非终态任务。
- 任务进入 `SUCCEEDED` / `FAILED` 后停止请求该任务；无活跃任务时停止定时器。
- 单次查询失败只影响该任务的「刷新状态」，不修改任务状态，不显示为任务失败。
- 卸载、切换用户、退出登录时 `abort()` 所有在途请求并清理订阅。

---

## 附录 B · 演示与自测脚本（写入 README，阶段 8 核对）

1. 成功链路：登录 → 上传 2 张图 → 提交 → 观察 `QUEUED → CHECK → GENERATE → FINALIZE → SUCCEEDED` → 打开 `resultUrl`。
2. 指定阶段失败：
   ```powershell
   curl.exe -b cookies.txt -X PUT -H "Content-Type: application/json" `
     -d '{"failStage":"GENERATE","failReason":"模拟生成服务超时"}' `
     http://127.0.0.1:8080/api/dev/simulation
   ```
   再提交任务，确认停在 `GENERATE` 且不再进入 `FINALIZE`，失败原因入库可查。清除：
   ```powershell
   curl.exe -b cookies.txt -X PUT -H "Content-Type: application/json" -d '{"failStage":null}' http://127.0.0.1:8080/api/dev/simulation
   ```
3. 调整耗时：`PUT` 时传 `{"delaysMs":{"CHECK":5000,"GENERATE":20000,"FINALIZE":5000}}`，用于观察处理中与多任务排队。
4. 多任务：连续提交 3 个任务（其中 1 个制造失败），验证状态互不串扰。
5. 刷新恢复：处理中刷新页面，历史页恢复记录并继续跟踪到终态。
6. 查询异常：处理中停掉后端，确认界面显示「状态刷新失败」而非任务失败；恢复后可继续更新。
7. 身份隔离：demo 与 alice 互相看不到对方任务与素材。
