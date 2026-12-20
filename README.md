# 素材制作站 · Quvideo Studio

小影科技 2027 校招全栈开发笔试作品。用户浏览模板、上传图片并提交制作任务，任务由 Java 后端异步执行「素材检查 → 模拟生成 → 结果整理」三阶段；用户可在处理期间继续操作，并在任务中心与历史页查看状态、失败原因和制作结果。

> **完成度结论**：P0–P9 全部阶段已交付，本地成功链路、指定阶段失败、多任务隔离、刷新恢复与查询异常均已实际跑通；后端 15 个集成测试与前端 14 个 Vitest 用例全部通过，GitHub Actions 已实际运行通过；根目录可直接 `docker compose up --build`，但**容器启动未在本机验证**（本机没有安装 Docker）。逐条结论见 [§16 需求自检表](#16-需求自检表r-01--r-14)。

---

## 1. 项目简介与完成度概览

功能清单：

- 轻量登录：用户名 + 密码（BCrypt 校验）+ 服务端 Session Token（HttpOnly Cookie），演示账号 `demo` / `alice`。
- 模板列表：4 个分类、8 个模板，支持分类筛选，数据全部来自 Java 接口。
- 模板详情：封面、描述、素材要求；按模板要求渲染 1–3 个上传槽位，支持预览、替换、移除、上传中与失败反馈。
- 素材上传：客户端先做类型/大小校验，服务端二次校验并落盘到 `backend/storage/uploads/{userId}/`。
- 制作任务：`POST /api/tasks` 校验后立即返回 202；Java 线程池异步执行三阶段，状态、阶段、失败原因、结果地址全部持久化到 MySQL。
- 状态查询：任务详情与任务列表只读，查询不会推进任务；终态不可回退。
- 任务中心与历史：前端每 1500ms 只轮询未完成任务，多任务互不串扰；终态停止轮询；查询失败只显示「状态刷新失败」而不把任务标记为失败。
- 刷新恢复：刷新页面或重新登录后从 `GET /api/tasks` 恢复记录并继续跟踪。
- 结果预览：成功任务可打开结果图片预览，支持 Esc 关闭与焦点回归。
- 开发期模拟开关：可指定 `CHECK` / `GENERATE` / `FINALIZE` 失败，可调整三阶段耗时，只影响之后新建的任务。
- 工程交付：GitHub Actions（前端 lint/typecheck/测试/构建 + 后端测试/打包）、前端 14 个 Vitest 用例、后端/前端多阶段 Dockerfile、根目录 `docker compose up --build`、MySQL 初始化脚本、完整 README 与需求自检表。

项目主体分 9 个阶段（P0–P8）执行，交付后补充 P9（前端测试与 Compose 根目录化）；拆解与窗口约定见仓库根目录 [`prompt.md`](prompt.md)；每个阶段的完成内容、验证命令、真实输出与遗留问题见 [`docs/progress.md`](docs/progress.md)。

---

## 2. 技术版本与选型

| 层 | 技术 | 实际版本 | 选择理由 |
|---|---|---|---|
| 前端框架 | Next.js（App Router） | 15.5.31 | 题目指定 App Router；`rewrites` 可把 `/api`、`/demo`、`/results` 同源代理到 Java，浏览器 Cookie 直接生效，避免额外 CORS/跨域 Cookie 配置 |
| 前端视图 | React / React DOM | 19.2.9 | 与 Next 15 配套；函数组件 + Hooks 足够覆盖上传与轮询状态 |
| 前端语言 | TypeScript（strict） | 5.9.3 | 契约字段有编译期约束，前后端字段改名时能尽早暴露 |
| 前端样式 | Tailwind CSS | 4.3.5 | 深色主题与设计令牌集中在 `globals.css` 的 `@theme`，组件内直接使用语义类名 |
| 前端状态 | zustand | 5.1.0 | 任务状态需要跨页面共享（详情页右栏、历史页、布局轮询），轻量且无 Provider 嵌套 |
| 运行时 | Node.js / npm | 24.11.1 / 11.6.2 | 与 Next 15 兼容；CI 使用 Node 24 |
| 后端语言 | Java | 17 | 题目基线；Spring Boot 3.x 要求 17+ |
| 后端框架 | Spring Boot | 3.3.5 | Web、校验、线程池、静态资源映射开箱可用 |
| 持久层 | MyBatis（mybatis-spring-boot-starter） | 3.0.4 | 题目指定；状态条件更新需要精确控制 SQL，XML Mapper 比 ORM 更直观 |
| 数据库 | MySQL | 8.0.45（容器镜像 `mysql:8`） | 题目指定；`DATETIME(3)` 可观察毫秒级阶段边界 |
| 构建 | Maven | 3.9.13 | 题目基线 |
| 测试 | JUnit 5 + Spring Boot Test + Awaitility | BOM 管理 | 集成测试直接打真实 MySQL 与真实执行器；Awaitility 避免硬等待 |

前端未引入 UI 组件库、图表库或 SSE/WebSocket；后端未引入 Redis、消息队列、对象存储与完整 Spring Security 过滤链。异步执行使用进程内 `ThreadPoolTaskExecutor`，符合「不要求真正并行、不强制基础设施」的题意。

---

## 3. 项目结构

```
quvideo-studio\                     仓库根目录
├─ README.md                        本文件
├─ prompt.md                        分阶段执行提示词（AI 工作流拆解依据）
├─ .gitignore / .dockerignore
├─ .github\workflows\ci.yml         GitHub Actions：前端检查 + 后端测试/打包
├─ docs\
│  ├─ contract.md                   接口/字段/枚举/错误码/轮询约定（唯一权威）
│  ├─ schema.sql                    建库建表（可重复执行）
│  ├─ seed.sql                      4 分类、8 模板、2 演示用户
│  └─ progress.md                   P0–P8 完成内容、验证输出、遗留问题
├─ assets\
│  ├─ templates\                    8 张 1200×800 模板封面（脚本生成）
│  └─ samples\                      2 张 1600×1200 演示上传图（脚本生成）
├─ scripts\
│  ├─ make-demo-assets.ps1          生成并读回校验演示素材
│  ├─ dev-backend.ps1               加载 backend/.env → 打包 → java -jar
│  └─ dev-frontend.ps1              启动 Next 开发服务器
├─ backend\                         Spring Boot 工程，包名 com.quvideo.studio
│  ├─ src\main\java\...\auth\       登录、Session 拦截器、UserContext
│  ├─ src\main\java\...\template\   分类与模板读取
│  ├─ src\main\java\...\asset\      素材上传、校验、按所有者读取
│  ├─ src\main\java\...\task\       任务受理、异步执行、状态机、查询、重启降级
│  ├─ src\main\java\...\simulation\ 开发期模拟开关
│  ├─ src\main\java\...\config\     Web/静态映射/线程池/存储初始化
│  ├─ src\main\resources\mapper\    MyBatis XML
│  ├─ src\test\                     15 个集成测试用例与测试库脚本
│  ├─ storage\                      运行期上传与结果（gitignore）
│  ├─ Dockerfile                    多阶段构建，非 root 运行
│  └─ .env.example                  本地连接信息模板（真实值写 .env，不提交）
├─ frontend\                        Next.js 工程（src 目录）
│  ├─ src\app\(auth)\login\         登录页
│  ├─ src\app\(main)\               列表页、模板详情页、历史页、主布局
│  ├─ src\components\               卡片、状态徽标、上传槽位、任务卡片等
│  ├─ src\hooks\useTaskPolling.ts   轮询生命周期与清理
│  ├─ src\lib\api.ts                统一请求封装（credentials/错误码/401 跳转）
│  ├─ src\stores\                   authStore / taskStore
│  ├─ src\__tests__\                14 个 Vitest 用例（任务隔离/查询异常/失败区分/轮询生命周期）
│  ├─ src\test\                     测试 setup 与任务 fixture
│  ├─ vitest.config.ts              Vitest + jsdom + @ 别名
│  ├─ scripts\copy-standalone.mjs   构建后复制静态资源到 standalone 目录
│  └─ Dockerfile                    standalone 多阶段构建
├─ docker-compose.yml               mysql + backend + frontend（根目录直接 up --build）
├─ .env.example                     Compose 变量模板（真实密码写 .env，不提交）
└─ docker\
   └─ mysql\init\01-schema.sql      容器初始化副本（与 docs/schema.sql 同步）
                  02-seed.sql       容器初始化副本（与 docs/seed.sql 同步）
```

职责边界：Next.js 只负责页面、交互、同源代理与轮询；鉴权、素材校验与落盘、任务受理、三阶段执行、状态机持久化全部在 Java 服务端完成。

---

## 4. 环境要求与启动命令

### 4.1 环境要求

- Windows + PowerShell 5.1（演示素材脚本依赖 `System.Drawing`；其他命令跨平台等价）
- JDK 17（本机 `JAVA_HOME` 可能仍指向 JDK 8，执行 Maven/Java 前必须切换）
- Maven 3.9.13
- Node.js 24 / npm 11
- MySQL 8，服务名 `MySQL80`，端口 3306
- 端口：前端 3000、后端 8080、MySQL 3306
- Docker：**本机未安装**，Compose 配置仅做静态核对，未实际启动

### 4.2 本地启动

**第 1 步：初始化数据库**（详见 §6）

```powershell
mysql -u <your-mysql-username> -p < docs\schema.sql
mysql -u <your-mysql-username> -p quvideo_studio < docs\seed.sql
```

**第 2 步：配置后端连接**

```powershell
Copy-Item backend\.env.example backend\.env
# 编辑 backend\.env，填入 DB_URL / DB_USERNAME / DB_PASSWORD
```

`backend/.env` 已被 `.gitignore` 排除，禁止提交真实密码。

**第 3 步：启动后端（8080）**

```powershell
$env:JAVA_HOME='C:\Program Files\Java\jdk-17'  # 替换为本机 JDK 17 安装目录
$env:Path="$env:JAVA_HOME\bin;$env:Path"
powershell -ExecutionPolicy Bypass -File scripts\dev-backend.ps1
```

脚本会加载 `backend/.env`、执行 `mvn -B -DskipTests package`，再用 JDK 17 的 `java -jar` 启动。也可以手动执行：

```powershell
cd backend
mvn -B -DskipTests package
java -jar target\studio-backend-0.1.0-SNAPSHOT.jar
```

> 说明：仓库路径含中文时，`mvn spring-boot:run` 的插件 fork JVM 会在解析类路径时报 `ClassNotFoundException`，因此统一改为「打包 + `java -jar`」，与业务代码无关。

**第 4 步：启动前端（3000）**

```powershell
cd frontend
npm ci
npm run dev
```

浏览器打开 `http://localhost:3000`，未登录会跳转 `/login`；使用 `demo / demo1234` 登录。

**生产构建产物启动**（用于验证交付物，不是开发热更新）：

```powershell
cd frontend
npm run build
npm start
```

`next.config.ts` 使用 `output: "standalone"`，`npm start` 实际执行 `node .next/standalone/server.js`；`postbuild` 会把 `.next/static` 与 `public`（若存在）复制进 standalone 目录。**不要用 `next start`**：Next 15 明确提示 standalone 模式不支持该命令，页面会报 `clientReferenceManifest` 错误。

### 4.3 Docker Compose 启动

在仓库根目录执行（Compose 自动读取根目录 `.env`，无需 `--env-file`）：

```powershell
Copy-Item .env.example .env
# 编辑 .env：MYSQL_ROOT_PASSWORD、DB_USERNAME、DB_PASSWORD
# 注意 DB_USERNAME 不能是 root（MySQL 镜像禁止用 root 创建应用账号）
docker compose up --build
```

等价写法（显式指定配置文件时）：`docker compose --env-file .env up --build`。

启动后：

- 前端 `http://localhost:3000`
- 后端 `http://localhost:8080`
- MySQL 仅在 Compose 内部网络暴露给 `backend`，不映射到宿主机（避免与本机 3306 冲突）

**未验证声明**：本机没有 Docker，以上命令未实际执行。已完成的替代核对见 §11 与 §12。

---

## 5. 配置项

后端变量（来自 `backend/.env` 或进程环境变量）：

| 变量 | 含义 | 示例值 |
|---|---|---|
| `DB_URL` | JDBC 连接串 | `jdbc:mysql://127.0.0.1:3306/quvideo_studio?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true` |
| `DB_USERNAME` | 数据库用户名 | `<your-mysql-username>` |
| `DB_PASSWORD` | 数据库密码 | `<your-mysql-password>` |
| `SERVER_PORT` | 后端端口 | `8080` |
| `STORAGE_ROOT` | 运行期存储根目录（相对 backend 工作目录） | `storage` |
| `STUDIO_ASSETS_ROOT` | 演示素材目录，覆盖 `studio.assets-root` | `../assets` |
| `STUDIO_SIMULATION_ENABLED` | 是否注册 `/api/dev/**` | `true`（生产建议 `false`） |

测试变量（`backend/src/test/resources/application-test.yml`）：

| 变量 | 含义 | 默认值 |
|---|---|---|
| `TEST_DB_URL` | 测试库连接串 | `jdbc:mysql://127.0.0.1:3306/quvideo_studio_test?...` |
| `TEST_DB_USERNAME` | 测试库用户名 | 复用 `DB_USERNAME` |
| `TEST_DB_PASSWORD` | 测试库密码 | 复用 `DB_PASSWORD` |

前端变量：

| 变量 | 含义 | 示例值 |
|---|---|---|
| `BACKEND_ORIGIN` | Next `rewrites` 的后端地址，**构建时生效** | 本地默认 `http://127.0.0.1:8080`；容器内构建参数 `http://backend:8080` |
| `PORT` | standalone 服务器端口 | `3000` |

Compose 变量（`docker/.env`）：

| 变量 | 含义 | 示例值 |
|---|---|---|
| `MYSQL_ROOT_PASSWORD` | MySQL root 口令 | `<your-root-password>` |
| `DB_USERNAME` | 后端连接用的应用账号 | `quvideo` |
| `DB_PASSWORD` | 应用账号口令 | `<your-app-password>` |

---

## 6. 数据库初始化、种子数据与演示素材

### 6.1 初始化

```powershell
# 建库 + 建表（会清空 quvideo_studio 全部业务表）
mysql -u <user> -p < docs\schema.sql

# 种子数据（可重复执行，INSERT ... ON DUPLICATE KEY UPDATE）
mysql -u <user> -p quvideo_studio < docs\seed.sql
```

- 库名 `quvideo_studio`，字符集 `utf8mb4`，排序规则 `utf8mb4_0900_ai_ci`。
- 7 张表：`app_user`、`user_session`、`template_category`、`template`、`uploaded_asset`、`creation_task`、`task_asset`。
- `schema.sql` 使用 `DROP TABLE IF EXISTS` 后重建，仅用于初始化/重置。
- 种子数据包含 4 个分类（创意图片 / 婚纱写真 / 萌宠 / 节日祝福）、8 个模板（1 张素材 ×3、2 张 ×3、3 张 ×2）、2 个演示用户。
- 容器初始化脚本 `docker/mysql/init/01-schema.sql`、`02-seed.sql` 是上述两个文件的副本，修改时需要同步两处。

### 6.2 测试库

```powershell
mysql -u <user> -p -e "CREATE DATABASE IF NOT EXISTS quvideo_studio_test DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
```

`mvn test` 启动时通过 `spring.sql.init` 用 `backend/src/test/resources/sql/schema-test.sql`、`seed-test.sql` 重建测试库中的表并写入种子，**每次测试启动都会清空测试库**。不要将 `TEST_DB_URL` 指向开发库。

### 6.3 演示素材

```powershell
powershell -ExecutionPolicy Bypass -File scripts\make-demo-assets.ps1
```

脚本用 PowerShell + `System.Drawing` 本地生成：

- `assets/templates/*.png`：8 张 1200×800 封面，含渐变色块、模板中文名与分类标签，文件名与模板 id 对应。
- `assets/samples/sample-01.jpg`、`sample-02.jpg`：1600×1200 演示上传图。
- 生成后立即读回尺寸并打印校验结果，不依赖外部图片服务。

---

## 7. 接口一览

完整请求/响应示例、字段说明与错误码以 [`docs/contract.md`](docs/contract.md) 为准。所有接口前缀 `/api`；除「公开」外均需 Cookie `STUDIO_SESSION`。

| 方法 | 路径 | 鉴权 | 用途 | 主要请求字段 | 主要响应字段 | 主要错误 |
|---|---|---|---|---|---|---|
| POST | `/api/auth/login` | 公开 | 登录 | `username`, `password` | `userId`, `username`, `displayName` + Set-Cookie | 400 `VALIDATION_FAILED`、401 `INVALID_CREDENTIALS` |
| POST | `/api/auth/logout` | 需要 | 退出登录 | — | 204 无响应体 | — |
| GET | `/api/auth/me` | 需要 | 当前用户 | — | `userId`, `username`, `displayName` | 401 `UNAUTHORIZED` |
| GET | `/api/templates` | 公开 | 模板列表 + 分类 | query `category` | `categories[]`, `templates[]` | — |
| GET | `/api/templates/{id}` | 公开 | 模板详情 | — | `TemplateDetail` | 404 `TEMPLATE_NOT_FOUND` |
| POST | `/api/assets` | 需要 | 上传素材（multipart） | `file`, `templateId` | `assetId`, `url`, `mimeType`, `sizeBytes`, `originalFilename` | 400 `EMPTY_FILE`/`VALIDATION_FAILED`、404 `TEMPLATE_NOT_FOUND`、413 `FILE_TOO_LARGE`、415 `FILE_TYPE_NOT_ALLOWED` |
| GET | `/api/assets/{assetId}/content` | 仅所有者 | 素材内容 | — | 图片二进制 | 401 `UNAUTHORIZED`、404 `ASSET_NOT_FOUND` |
| POST | `/api/tasks` | 需要 | 提交制作任务 | `templateId`, `assetIds[]` | 202：`taskId`, `status`, `currentStage`, `createdAt` | 400 `VALIDATION_FAILED`/`ASSET_COUNT_MISMATCH`/`ASSET_INVALID`、404 `TEMPLATE_NOT_FOUND` |
| GET | `/api/tasks/{taskId}` | 仅所有者 | 任务详情（只读） | — | `TaskDetail` | 401 `UNAUTHORIZED`、404 `TASK_NOT_FOUND` |
| GET | `/api/tasks` | 需要 | 当前用户任务列表（只读） | — | `items[]`（`TaskSummary`，按 `createdAt` 倒序） | 401 `UNAUTHORIZED` |
| GET | `/api/dev/simulation` | 需要 | 读取模拟配置 | — | `enabled`, `delaysMs`, `failStage`, `failReason` | 401 `UNAUTHORIZED`；关闭时 404 `NOT_FOUND` |
| PUT | `/api/dev/simulation` | 需要 | 修改模拟配置 | `delaysMs`, `failStage`, `failReason` | 同上 | 400 `VALIDATION_FAILED`；关闭时 404 `NOT_FOUND` |

统一错误体：

```json
{ "code": "ASSET_COUNT_MISMATCH", "message": "素材数量与模板要求不符，需要 2 张" }
```

`fieldErrors` 仅在参数级校验失败时出现。

---

## 8. 任务状态机与后台执行

### 8.1 枚举

- `status`：`QUEUED`（等待处理）→ `PROCESSING`（处理中）→ `SUCCEEDED`（已完成）/ `FAILED`（失败）。
- `currentStage`：`CHECK`（素材检查）→ `GENERATE`（模拟生成）→ `FINALIZE`（结果整理）→ `FINISHED`（全部完成）；`QUEUED` 时为 `null`。
- `failureStage`：`CHECK` / `GENERATE` / `FINALIZE` / `null`，只取三阶段之一。

`SUCCEEDED` / `FAILED` 为终态，不可回退，也不允许被后续查询或任何请求改写。

### 8.2 受理与异步执行

1. `POST /api/tasks` 完成模板启用、素材数量、素材归属与模板匹配校验后，在同一事务写入 `creation_task`（`QUEUED`，`current_stage=NULL`）与 `task_asset`（按请求顺序写 `slot_index`），提交事务后立即返回 202。
2. 任务投递到 `ThreadPoolTaskExecutor`（核心 4 / 最大 4 / 队列 100 / 线程名前缀 `task-worker-`）。投递被拒绝时任务置为 `FAILED`、`failureStage=CHECK`、`failureReason=任务调度失败`。
3. 执行顺序固定为 `CHECK → GENERATE → FINALIZE`：
   - 每阶段先用独立事务写入 `current_stage`，再按 `studio.simulation.delays.*` 睡眠，因此外部轮询能观察到独立阶段边界；
   - `CHECK` 校验关联素材文件存在且大小非 0；
   - `GENERATE` 仅记录模拟生成完成，不调用真实 AI；
   - `FINALIZE` 把模板封面复制到 `storage/results/{taskId}.png`，写入 `resultUrl=/results/{taskId}.png`。
4. 任一步失败立即中断，写入 `FAILED`、`failureStage`、可读的 `failureReason`、`finishedAt`，不进入后续阶段；异常记录 taskId 与阶段，不吞异常。
5. 所有状态写入使用条件更新 `WHERE id = ? AND status IN ('QUEUED','PROCESSING')`；受影响行数为 0 时放弃并记录日志。
6. 查询接口只读：`GET /api/tasks` 与 `GET /api/tasks/{taskId}` 不会推进阶段，也不会修改状态。
7. 服务重启不恢复未完成任务：启动时把残留 `QUEUED` / `PROCESSING` 置为 `FAILED`、`failureStage=CHECK`、`failureReason=服务重启导致任务中断`，并写入 `finishedAt`。

### 8.3 状态时间线（P8 真实回归输出）

```text
2026-12-20T16:23:59.005  QUEUED      currentStage=null       （202 受理返回）
2026-12-20T16:23:59.017  PROCESSING  currentStage=CHECK
2026-12-20T16:24:01.030  PROCESSING  currentStage=GENERATE    （+2.0s）
2026-12-20T16:24:07.043  PROCESSING  currentStage=FINALIZE    （+6.0s）
2026-12-20T16:24:09.072  SUCCEEDED   currentStage=FINISHED    （+2.0s，resultUrl 已写入）
```

指定阶段失败的同类时间线：

```text
2026-12-20T16:24:09.969  PROCESSING  CHECK
2026-12-20T16:24:11.992  PROCESSING  GENERATE
2026-12-20T16:24:18.009  FAILED      GENERATE   failureReason=模拟生成服务超时
```

---

## 9. 演示步骤

以下命令在 PowerShell 5.1 中执行，默认后端运行在 `http://127.0.0.1:8080`。会话 Cookie 保存在当前目录 `cookies.txt`（已在 `.gitignore`），演示结束请删除。

### 9.1 准备：登录并上传两张素材

```powershell
curl.exe -i -c cookies.txt -H "Content-Type: application/json" -d '{\"username\":\"demo\",\"password\":\"demo1234\"}' http://127.0.0.1:8080/api/auth/login

$resp1 = curl.exe -s -b cookies.txt -F "file=@assets\samples\sample-01.jpg" -F "templateId=demo-postcard" http://127.0.0.1:8080/api/assets | ConvertFrom-Json
$resp2 = curl.exe -s -b cookies.txt -F "file=@assets\samples\sample-02.jpg" -F "templateId=demo-postcard" http://127.0.0.1:8080/api/assets | ConvertFrom-Json
$resp1.assetId
$resp2.assetId
```

实际输出示例：

```text
Set-Cookie: STUDIO_SESSION=...; Path=/; Max-Age=86400; HttpOnly; SameSite=Lax
{"userId":1,"username":"demo","displayName":"演示用户"}
asset1=da2ae0bb-e853-4ae3-823f-ef06df8aeba7 size=116874 mime=image/jpeg
asset2=6c59089a-e9b3-4219-8369-254ea2052b1a size=113447 mime=image/jpeg
```

### 9.2 成功链路

提交任务（用临时 JSON 文件避免 PowerShell 引号转义问题）：

```powershell
$body = @{ templateId = 'demo-postcard'; assetIds = @($resp1.assetId, $resp2.assetId) } | ConvertTo-Json -Compress
[IO.File]::WriteAllText("$PWD\task.json", $body, (New-Object Text.UTF8Encoding($false)))
$created = curl.exe -s -b cookies.txt -H "Content-Type: application/json" --data-binary "@task.json" http://127.0.0.1:8080/api/tasks | ConvertFrom-Json
$created
```

轮询并打印阶段变化：

```powershell
1..15 | ForEach-Object {
    Start-Sleep -Seconds 1
    $t = curl.exe -s -b cookies.txt "http://127.0.0.1:8080/api/tasks/$($created.taskId)" | ConvertFrom-Json
    "{0,2}s  {1,-10} {2,-8} {3}" -f $_, $t.status, $t.currentStage, $t.updatedAt
    if ($t.status -in 'SUCCEEDED','FAILED') { break }
}
$t.resultUrl
curl.exe -s -o NUL -w "%{http_code} %{content_type} %{size_download}" "http://127.0.0.1:8080$($t.resultUrl)"
```

实际输出（节选）：

```text
taskId=72f4334a-465f-48de-aeb2-c0c4d02e3359 status=QUEUED currentStage= createdAt=2026-12-20T16:23:59.005
t+ 1s  status=PROCESSING stage=CHECK    updatedAt=2026-12-20T16:23:59.017
t+ 2s  status=PROCESSING stage=GENERATE updatedAt=2026-12-20T16:24:01.030
t+ 8s  status=PROCESSING stage=FINALIZE updatedAt=2026-12-20T16:24:07.043
t+10s  status=SUCCEEDED  stage=FINISHED updatedAt=2026-12-20T16:24:09.072
resultUrl=/results/72f4334a-465f-48de-aeb2-c0c4d02e3359.png
GET result => 200 image/png 175556
```

浏览器中打开 `http://localhost:3000/history` 也能看到该任务卡片与结果缩略图。

### 9.3 指定阶段失败

```powershell
$json = '{"failStage":"GENERATE","failReason":"模拟生成服务超时"}'
[IO.File]::WriteAllText("$PWD\sim.json", $json, (New-Object Text.UTF8Encoding($false)))
curl.exe -s -b cookies.txt -X PUT -H "Content-Type: application/json" --data-binary "@sim.json" http://127.0.0.1:8080/api/dev/simulation
```

再按 9.2 提交一个新任务，实际输出：

```text
t+ 1s  status=PROCESSING stage=CHECK
t+ 2s  status=PROCESSING stage=GENERATE
t+ 8s  status=FAILED     stage=GENERATE
failureStage=GENERATE failureReason=模拟生成服务超时 resultUrl= finishedAt=2026-12-20T16:24:18.009
```

`FINALIZE` 从未出现，`resultUrl` 为空，失败原因已入库并可通过详情/历史查询读取。

清除失败模拟：

```powershell
[IO.File]::WriteAllText("$PWD\sim.json", '{"failStage":null}', (New-Object Text.UTF8Encoding($false)))
curl.exe -s -b cookies.txt -X PUT -H "Content-Type: application/json" --data-binary "@sim.json" http://127.0.0.1:8080/api/dev/simulation
```

### 9.4 调整处理耗时

```powershell
[IO.File]::WriteAllText("$PWD\sim.json", '{"delaysMs":{"CHECK":5000,"GENERATE":20000,"FINALIZE":5000}}', (New-Object Text.UTF8Encoding($false)))
curl.exe -s -b cookies.txt -X PUT -H "Content-Type: application/json" --data-binary "@sim.json" http://127.0.0.1:8080/api/dev/simulation
```

修改只对之后新建任务生效，已受理任务使用受理时的配置快照；服务重启恢复 `application.yml` 默认值（2000 / 6000 / 2000）。

### 9.5 多任务

保持 `failStage=null`，把耗时调为 `CHECK=2000 / GENERATE=3000 / FINALIZE=2000`，连续执行两次 9.2 的提交命令，分别记录 `taskId`，再用两个 `GET /api/tasks/{id}` 并行观察。实际输出：

```text
taskA=f03b038a-d3f5-4dfb-80e5-f20e16165ec9
taskB=ec60e7f5-c044-4865-a0ca-f71bd7afcb6c
t+3s  A status=PROCESSING stage=GENERATE | B status=PROCESSING stage=GENERATE
A final status=SUCCEEDED stage=FINISHED resultUrl=/results/f03b038a-....png
B final status=SUCCEEDED stage=FINISHED resultUrl=/results/ec60e7f5-....png
```

前端在 `/history` 页面会显示多张独立卡片，状态、阶段、失败原因与结果互不串扰。

### 9.6 刷新恢复

任务处理中刷新 `/history`：页面挂载时调用 `GET /api/tasks`，`replaceTasks` 恢复记录；未完成任务自动进入 1500ms 轮询，直到终态后停止。

### 9.7 查询异常

任务处理中停掉后端：卡片显示警告色「状态刷新失败，正在重试」+「立即刷新」，任务仍保持「处理中」而非「失败」；恢复后端后轮询在 1.5s 内自动恢复。视觉上警告色（`#F5A524`）与失败原因的危险色（`#E5484D`）明确不同。

### 9.8 两个账号切换

```powershell
curl.exe -s -b cookies.txt -X POST http://127.0.0.1:8080/api/auth/logout
curl.exe -s -i -c cookies-alice.txt -H "Content-Type: application/json" -d '{\"username\":\"alice\",\"password\":\"alice1234\"}' http://127.0.0.1:8080/api/auth/login
curl.exe -s -b cookies-alice.txt http://127.0.0.1:8080/api/tasks
```

实际输出：

```text
alice GET demo task => 404 {"code":"TASK_NOT_FOUND","message":"任务不存在或无权访问"}
{"items":[]}
```

浏览器中退出 `demo` 再登录 `alice`，历史页不显示 `demo` 的任何任务，切换时旧请求会被 abort 并清空 store。

---

## 10. 用户身份与个人记录方案

- 身份方式：用户名 + 密码，`spring-security-crypto` 的 `BCryptPasswordEncoder` 校验；不引入完整 Spring Security 过滤链。
- 会话：登录成功后生成 UUID token 写入 `user_session`（有效期 24 小时），通过 `Set-Cookie: STUDIO_SESSION=<token>; HttpOnly; Path=/; SameSite=Lax; Max-Age=86400` 下发。
- 鉴权：`SessionAuthInterceptor` 拦截 `/api/**`，放行登录、退出与模板接口；当前用户放入 `UserContext`（ThreadLocal，请求结束清理）。
- 数据归属：`uploaded_asset.user_id`、`creation_task.user_id` 绑定所有者；素材内容、任务详情、任务列表均按 `user_id` 过滤，越权统一返回 404（不返回 403，避免探测）。
- 演示账号（仅用于本地演示，口令不得用于真实环境）：
  - `demo` / `demo1234`（显示名「演示用户」）
  - `alice` / `alice1234`（显示名「爱丽丝」）
- 密码散列由 P2 用 BCrypt（cost=10）生成后回填 `docs/seed.sql`；仓库不保存明文以外的真实凭据。

---

## 11. CI

配置文件：[`.github/workflows/ci.yml`](.github/workflows/ci.yml)。触发条件：任意分支的 `push` 与 `pull_request`。

| Job | 检查项 |
|---|---|
| `frontend` | `actions/setup-node`（Node 24，缓存 npm）→ `npm ci` → `npm run lint` → `npm run typecheck` → `npm test` → `npm run build` |
| `backend` | `actions/setup-java`（Temurin 17，缓存 Maven）+ `mysql:8` service（healthcheck，`MYSQL_DATABASE=quvideo_studio_test`）→ `mvn -B test` → `mvn -B -DskipTests package` |

后端测试通过环境变量注入连接：`TEST_DB_URL`、`TEST_DB_USERNAME`、`TEST_DB_PASSWORD`；测试启动时由 `spring.sql.init` 重建表与种子，无需手工导入。

本地等价命令：

```powershell
# 前端
cd frontend
npm ci
npm run lint
npm run typecheck
npm test
npm run build

# 后端（需先建测试库 quvideo_studio_test）
$env:JAVA_HOME='C:\Program Files\Java\jdk-17'  # 替换为本机 JDK 17 安装目录
$env:Path="$env:JAVA_HOME\bin;$env:Path"
cd backend
mvn -B test
mvn -B -DskipTests package
```

YAML 校验：

```powershell
npx --yes yaml-lint .github\workflows\ci.yml docker-compose.yml
```

已在本机用 `yaml-lint` 校验 CI 配置，并用 PyYAML 解析根目录 `docker-compose.yml`，均通过。工作流已在 GitHub Actions 实际运行并通过（run #1，前端 lint / typecheck / build，后端 15 个集成测试与打包）。

---

## 12. 已完成 / 未完成 / 已知限制

### 已完成

- P0：契约、数据库脚本、演示素材、目录骨架。
- P1：Spring Boot 骨架、模板/分类接口、`/demo/**` 静态映射、统一错误体与全局异常处理。
- P2：登录鉴权、Session Token、素材上传校验与落盘、按所有者读取。
- P3：任务受理与异步三阶段、状态条件更新、查询、`/results/**`、模拟开关、重启降级。
- P4：15 个后端集成测试（阶段顺序、失败中断、查询不改状态、用户隔离、上传校验、受理校验）。
- P5：Next.js 工程、深色设计系统、登录页、模板列表页。
- P6：模板详情、上传槽位、提交前校验与错误映射。
- P7：多任务轮询、历史页、刷新恢复、查询异常与失败区分、账号切换清理。
- P8：CI、Dockerfile、Compose、README、端到端回归与自检表。
- P9：前端 Vitest 测试 14 个（多任务隔离、查询异常、失败区分、轮询生命周期），Compose 上移至仓库根目录，`docker compose up --build` 可直接执行。

### 未完成 / 未验证

- **容器启动未在本机验证**：本机没有 Docker。已逐行核对 Dockerfile 指令、Compose 服务依赖/变量替换/挂载路径，并用 `yaml-lint` 校验 YAML；实际 `docker compose up --build` 未执行。
- **参考截图未收录**：项目按提示词中的布局描述实现深色主题与三块主要界面，未逐像素对照 UI-01/02/03。

### 已知限制

- 服务重启不恢复执行：残留 `QUEUED` / `PROCESSING` 会被启动降级置为 `FAILED`（`failureStage=CHECK`、原因「服务重启导致任务中断」）。
- 上传素材与结果文件不清理：替换素材、提交成功清空槽位都只清理前端引用，服务端文件与 `uploaded_asset` 记录保留。
- 模拟配置存内存，单实例有效；服务重启恢复默认值；不支持多实例共享。
- 线程池为进程内实现（核心 4 / 队列 100），队列满后新任务直接失败，不重试。
- 前端整页刷新时若后端完全停机，登录守卫会把用户带到 `/login`（`/api/auth/me` 失败视为未登录）；「查询异常」提示只在页面已打开时可见。
- 任务查询返回 404（被删除或不属于当前用户）时，前端会持续显示查询异常并重试，不会自动移出活跃集合。
- `POST /api/auth/logout` 当前从鉴权拦截器放行：未登录调用也返回 204（无副作用），与契约「需要鉴权」的表述有差异，但不改变请求/响应结构。
- 上传校验为「扩展名 ↔ 声明 MIME ↔ 模板白名单」一致性校验，未做文件头魔术字节校验。
- 过期会话不做定时清理，仅查询时按 `expires_at > NOW(3)` 过滤。
- `next dev` 与 `npm run build` 共用 `frontend/.next`：开发服务器运行期间执行构建会导致开发态缺 chunk，建议分开执行。

---

## 13. 部署与回滚

### 13.1 部署（Compose，推荐）

```powershell
Copy-Item .env.example .env   # 填真实口令，不提交
docker compose up -d --build
```

- `mysql` 首次启动执行 `docker/mysql/init/01-schema.sql`、`02-seed.sql`；数据持久化在 `mysql-data` 卷。
- `backend` 等 `mysql` healthcheck 通过后启动，上传与结果持久化在 `backend-storage` 卷（容器内 `/data/storage`）。
- `frontend` 通过构建参数 `BACKEND_ORIGIN=http://backend:8080` 固化同源代理目标。
- 对外仅暴露 3000 与 8080；生产环境应在前端之前加反向代理与 HTTPS。

### 13.2 部署（裸机）

1. `mvn -B -DskipTests package` 得到后端 jar，用 JDK 17 运行；`STORAGE_ROOT` 指向持久化目录。
2. `npm ci && npm run build`，用 `node .next/standalone/server.js` 运行前端；`BACKEND_ORIGIN` 在构建前设置。
3. MySQL 独立部署，执行 `docs/schema.sql` 与 `docs/seed.sql`。

### 13.3 回滚

1. 应用回滚：保留上一版本的 jar / 镜像 tag / standalone 产物，停止当前实例后切回上一版本并重启。
2. 数据备份：发布前执行 `mysqldump -u <user> -p quvideo_studio > backup.sql`；`storage` 目录一并备份。
3. 数据回滚：仅在 schema 变更且不兼容时恢复备份；本项目没有迁移工具，`docs/schema.sql` 是破坏性初始化脚本，生产环境不应直接重跑。
4. 回滚后验证：`GET /api/templates`、登录、`GET /api/tasks`、历史页结果预览。

---

## 14. AI 工作流

### 14.1 拆解

整个交付按仓库根目录 [`prompt.md`](prompt.md) 拆成 P0–P8 九个阶段，每个阶段一个独立对话窗口。阶段之间不共享聊天上下文，只通过仓库文件交接：

- [`docs/contract.md`](docs/contract.md)：接口、字段、枚举、错误码、状态机、轮询约定的唯一权威来源；
- [`docs/schema.sql`](docs/schema.sql) / [`docs/seed.sql`](docs/seed.sql)：表结构与初始数据；
- [`docs/progress.md`](docs/progress.md)：已完成窗口、验证命令与真实结论、遗留问题、契约变更。

每个窗口开场先读契约与进度文件，结束时必须执行验收命令、贴真实输出、更新进度文件。这样可以避免后一个窗口凭记忆猜测前一个窗口的实现。

### 14.2 生成与验证

- 先契约后代码：接口路径、字段名、状态枚举先固化，再分别实现后端与前端。
- 后端每个窗口用 `mvn test` 与 curl 验证；前端每个窗口用 `npm run lint`、`npm run typecheck`、`npm run build` 与浏览器手工验收。
- 只修当前窗口的问题，不顺手重构；确实需要改契约时先改 `docs/contract.md` 并记录影响面。

### 14.3 一个具体的定位与修正例子（P8）

现象：给 `next.config.ts` 加上 `output: "standalone"` 后，`npm start`（当时仍是 `next start`）启动成功，但访问 `/login` 返回 500。查看 Next 服务端日志得到：

```text
⚠ "next start" does not work with "output: standalone" configuration.
⨯ [Error [InvariantError]: Expected clientReferenceManifest to be defined. This is a bug in Next.js.]
```

定位与修正：

1. 日志明确指出 standalone 模式不支持 `next start`，改为 `node .next/standalone/server.js`。
2. standalone 目录默认不包含 `.next/static`，增加 `postbuild` 将静态资源复制进去，否则页面 200 但 JS/CSS 404。
3. 首次用 `node -e "fs.cpSync(...)"` 复制时进程以 `0xC0000409` 异常退出（Node 24.11 + Windows），改为 `frontend/scripts/copy-standalone.mjs` 手写递归复制，构建退出码恢复为 0。
4. 重新验证：`/login`、`/`、`/history` 均 200，`/_next/static/**` 200，`/api/templates` 与 `/demo/**` 代理 200。

同一窗口还处理了「中文路径下 `mvn spring-boot:run` 类路径解析失败」：把 `scripts/dev-backend.ps1` 改为先 `package` 再 `java -jar`，并把该环境限制写入 README 与进度文件。

---

## 15. 素材与第三方来源

- 图片素材：`assets/templates/*.png`（8 张）与 `assets/samples/*.jpg`（2 张）全部由 [`scripts/make-demo-assets.ps1`](scripts/make-demo-assets.ps1) 使用 PowerShell + `System.Drawing` 本地生成，不含第三方图片、品牌素材或付费资源；生成过程与尺寸校验记录见 `docs/progress.md` P0。
- 模板文案、分类名称与演示账号均为自拟，仅用于演示。
- 使用的开源依赖及许可证：

| 依赖 | 许可证 |
|---|---|
| Next.js | MIT |
| React / React DOM | MIT |
| TypeScript | Apache-2.0 |
| Tailwind CSS / @tailwindcss/postcss | MIT |
| zustand | MIT |
| ESLint / eslint-config-next | MIT |
| Spring Boot / Spring Framework | Apache-2.0 |
| mybatis-spring-boot-starter / MyBatis | Apache-2.0 |
| spring-security-crypto | Apache-2.0 |
| mysql-connector-j | GPL-2.0（含 Universal FOSS Exception） |
| Awaitility | Apache-2.0 |
| MySQL Community Server | GPL-2.0 |
| Node.js | MIT |

未使用脚手架生成的模板代码（前端工程为手写配置），未拷贝其他项目的业务代码。

---

## 16. 需求自检表（R-01 ~ R-14）

| 编号 | 要求要点 | 实现位置 | 验证方式 | 结论 |
|---|---|---|---|---|
| R-01 | 技术栈与职责：Next.js App Router + Java/Spring Boot/MyBatis + MySQL；业务与持久化由 Java 完成 | [`frontend/package.json`](frontend/package.json)、[`backend/pom.xml`](backend/pom.xml)、[`TaskExecutionService.java`](backend/src/main/java/com/quvideo/studio/task/service/TaskExecutionService.java)、[`TaskStateService.java`](backend/src/main/java/com/quvideo/studio/task/service/TaskStateService.java) | 版本表见 §2；任务状态由 Java 写 MySQL，前端仅轮询展示；`mvn test` 断言状态与阶段 | 通过 |
| R-02 | 列表与模拟数据：分类、卡片、标题、封面、分类筛选、点击进详情，数据来自 Java 接口 | [`TemplateController.java`](backend/src/main/java/com/quvideo/studio/template/controller/TemplateController.java)、[`docs/seed.sql`](docs/seed.sql)、[`(main)/page.tsx`](<frontend/src/app/(main)/page.tsx>)、[`CategoryTabs.tsx`](frontend/src/components/CategoryTabs.tsx) | `GET /api/templates` 返回 4 分类 + 8 模板；P5 浏览器验收分类切换；P8 回归 `templates=8` | 通过 |
| R-03 | 详情、上传与提交前校验：标题/描述/封面/素材要求、上传位、预览/替换/移除、数量/类型/大小校验、服务端二次校验、防重复提交、异常界面 | [`templates/[id]/page.tsx`](<frontend/src/app/(main)/templates/[id]/page.tsx>)、[`UploadSlot.tsx`](frontend/src/components/UploadSlot.tsx)、[`AssetService.java`](backend/src/main/java/com/quvideo/studio/asset/service/AssetService.java) | P6 浏览器 7 条验收；P8 curl：txt → 415 `FILE_TYPE_NOT_ALLOWED`；单测覆盖 400/413/415 | 通过 |
| R-04 | 受理与异步执行：校验后创建任务并立即返回任务 ID，不等待制作；关闭页面不中断；多任务可排队 | [`TaskService.java`](backend/src/main/java/com/quvideo/studio/task/service/TaskService.java)、[`TaskAcceptanceService.java`](backend/src/main/java/com/quvideo/studio/task/service/TaskAcceptanceService.java)、[`TaskExecutorConfig.java`](backend/src/main/java/com/quvideo/studio/config/TaskExecutorConfig.java) | P8：`POST /api/tasks` 返回 202 `QUEUED`，随后后台推进；关闭浏览器不影响；连续提交 2 个任务均完成 | 通过 |
| R-05 | 多步骤状态与查询：检查 → 模拟生成 → 结果整理，独立可观察边界；状态/阶段/结果/失败原因持久化；查询只读；终态不回退 | [`TaskExecutionService.java`](backend/src/main/java/com/quvideo/studio/task/service/TaskExecutionService.java)、[`CreationTaskMapper.xml`](backend/src/main/resources/mapper/CreationTaskMapper.xml)、[`TaskController.java`](backend/src/main/java/com/quvideo/studio/task/controller/TaskController.java) | P8 时间线四个阶段边界；终态连续查询 3 次 `updatedAt`/`finishedAt` 不变；P4 单测断言严格顺序 | 通过 |
| R-06 | 失败与模拟控制：可重复触发指定阶段失败、失败即中断并保存阶段与原因；耗时可调 | [`SimulationController.java`](backend/src/main/java/com/quvideo/studio/simulation/controller/SimulationController.java)、[`SimulationService.java`](backend/src/main/java/com/quvideo/studio/simulation/service/SimulationService.java)、[`TaskExecutionService.java`](backend/src/main/java/com/quvideo/studio/task/service/TaskExecutionService.java) | P8：`failStage=GENERATE` → `FAILED`、`FINALIZE` 未出现、`resultUrl` 为空；`delaysMs` 调整后时间线变化；P4 单测覆盖 CHECK/GENERATE 失败 | 通过 |
| R-07 | 状态表达与请求异常：区分上传中、提交中、等待、处理中、成功、失败；查询不可用不能标记任务失败 | [`TaskCard.tsx`](frontend/src/components/TaskCard.tsx)、[`StatusBadge.tsx`](frontend/src/components/StatusBadge.tsx)、[`history/page.tsx`](<frontend/src/app/(main)/history/page.tsx>)、[`taskStore.ts`](frontend/src/stores/taskStore.ts) | P7 浏览器验收：停服时显示警告色「状态刷新失败」且状态保持处理中；失败原因用危险色；P8 回归复核 | 通过 |
| R-08 | 多任务与查询生命周期：多任务互不串扰；终态停止跟踪；无活跃任务不轮询；离开页面/切换用户清理请求 | [`useTaskPolling.ts`](frontend/src/hooks/useTaskPolling.ts)、[`taskStore.ts`](frontend/src/stores/taskStore.ts)、[`(main)/layout.tsx`](<frontend/src/app/(main)/layout.tsx>) | P7：3 个任务状态互不串扰；终态后 10s 内 `GET /api/tasks/{id}` 请求数 0；切换 alice 无旧数据回写；组件卸载/隐藏时 abort | 通过 |
| R-09 | 刷新恢复与结果记录：个人历史、创建时间、状态、成功结果/失败原因；刷新后恢复并继续跟踪；结果可预览 | [`history/page.tsx`](<frontend/src/app/(main)/history/page.tsx>)、`GET /api/tasks`、[`CreationTaskMapper.xml`](backend/src/main/resources/mapper/CreationTaskMapper.xml) | P7：处理中刷新后恢复并推进到终态；成功任务预览弹窗、Esc 关闭与焦点回归；P8：`GET /results/{taskId}.png` → 200 `image/png` | 通过 |
| R-10 | 用户身份与个人记录：自行设计身份方案并在 README 说明 | [`AuthController.java`](backend/src/main/java/com/quvideo/studio/auth/controller/AuthController.java)、[`SessionAuthInterceptor.java`](backend/src/main/java/com/quvideo/studio/auth/interceptor/SessionAuthInterceptor.java)、[`docs/schema.sql`](docs/schema.sql) | P8：登录下发 Cookie；未登录 401；alice 查询 demo 任务 404、列表为空；方案见 §10 | 通过 |
| R-11 | 参考界面与交互：布局/层级/间距/状态反馈；小屏可操作；语义标签、键盘焦点、上传与图标按钮标签 | [`globals.css`](frontend/src/app/globals.css)、[`AppHeader.tsx`](frontend/src/components/AppHeader.tsx)、[`UploadSlot.tsx`](frontend/src/components/UploadSlot.tsx) | P5/P6/P7 浏览器走查；Tab 可走完上传/替换/移除/提交；文件输入与图标按钮均带 `aria-label` | 通过（未收录参考截图，按提示词描述实现，未逐像素对照） |
| R-12 | CI 与关键测试：push/PR 自动执行前端 lint/类型检查/测试/构建 + Java 测试与构建；测试覆盖步骤顺序、失败中断、前端多任务与查询异常 | [`.github/workflows/ci.yml`](.github/workflows/ci.yml)、[`backend/src/test`](backend/src/test)、[`frontend/src/__tests__`](frontend/src/__tests__) | `yaml-lint` 通过；后端 `mvn test` 15 个用例、前端 `npm test` 14 个用例全绿；`npm run lint/typecheck/build` 通过；GitHub Actions run #1 实际运行通过 | 通过（前端覆盖 store 隔离、查询异常、失败展示与轮询生命周期；未做端到端浏览器测试，题目不要求） |
| R-13 | 提交材料与说明：前后端源码、依赖锁文件、数据库结构与初始化数据、CI、README；README 覆盖技术版本/结构/命令/配置/接口/演示/身份/完成度/限制/部署回滚/AI 工作流/素材来源 | 根 `README.md`、[`frontend/package-lock.json`](frontend/package-lock.json)、[`backend/pom.xml`](backend/pom.xml)、[`docs/`](docs) | 本文件 §1–§16 逐项核对；交付物清单见 §12；`.gitignore` 排除依赖、构建产物、`storage`、`.env` | 通过 |
| R-14 | 容器交付：`docker compose up --build` 可启动前端、后端、MySQL 及初始化数据；Dockerfile、非敏感配置示例、启动说明 | [`backend/Dockerfile`](backend/Dockerfile)、[`frontend/Dockerfile`](frontend/Dockerfile)、[`docker-compose.yml`](docker-compose.yml)、[`.env.example`](.env.example)、[`docker/mysql/init/`](docker/mysql/init) | 根目录可直接执行 `docker compose up --build`；逐行核对 YAML/指令/变量替换/挂载路径；`yaml-lint` 与 PyYAML 解析通过；**本机无 Docker，未实际启动** | 配置通过，运行未验证（本机无 Docker） |
