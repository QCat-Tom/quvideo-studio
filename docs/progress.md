# 阶段进度与验证记录

> 每个窗口结束必须追加记录：窗口编号、完成内容、验证命令与结论、遗留问题、契约变更。
> 新窗口开始先读本文件，再读 `docs/contract.md`。

## 记录格式

| 字段 | 说明 |
|---|---|
| 窗口 | 阶段编号（P0–P8） |
| 完成内容 | 实际交付物 |
| 验证 | 命令 + 真实结论 |
| 遗留问题 | 未完成、待确认、环境限制 |
| 契约变更 | 是否修改 `docs/contract.md` 及影响面 |

---

## P0 · 契约、数据库与演示素材

- 状态：已完成
- 完成内容：
  - 目录骨架：`docs/`、`assets/templates/`、`assets/samples/`、`scripts/`、`frontend/`、`backend/storage/{uploads,results}/`、`docker/mysql/init/`、`.github/workflows/`。
  - 根 `.gitignore`：依赖、构建产物、`backend/storage/`、`.env`、日志、IDE。
  - `backend/.env.example`：`DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`SERVER_PORT`、`STORAGE_ROOT`，仅占位符；真实连接信息写入 `backend/.env`（gitignore 排除）。
  - `docs/contract.md`：系统边界、12 个接口（与附录 A 一致）、枚举、状态机、统一错误体与 12 个错误码、前端轮询约定、静态资源映射、环境变量。
  - `docs/schema.sql`：`quvideo_studio` 库，7 张表，`utf8mb4_0900_ai_ci`，`DATETIME(3)`，可重复执行（DROP + 重建）。
  - `docs/seed.sql`：4 分类、8 模板（覆盖 1/2/3 张素材）、2 演示用户（口令散列为占位符）。
  - `scripts/make-demo-assets.ps1`：生成本地演示素材并读回校验。
  - `scripts/dev-backend.ps1`：加载 `backend/.env` 后启动后端；`scripts/dev-frontend.ps1`：启动前端开发服务。
  - `README.md` 骨架（各章节以 `TODO(Px)` 标注）。
- 验证：
  - `powershell -ExecutionPolicy Bypass -File scripts\make-demo-assets.ps1`
    - 生成 8 张 1200×800 PNG + 2 张 1600×1200 JPG，读回尺寸全部 OK，文件数 `templates=8，samples=2`。
  - `Get-ChildItem -Recurse assets`：8 张封面 + 2 张示例图，文件名与模板 id 对应。
  - 三个 PowerShell 脚本经语法解析（`Parser::ParseFile`）均 0 错误，UTF-8 BOM 已写入以正确显示中文。
  - 本机 MySQL 8.0.45（服务 `MySQL80`，端口 3306）执行 `docs/schema.sql`、`docs/seed.sql`：
    - `schema.sql` 与 `seed.sql` 各执行两次，退出码均为 0，可重复执行。
    - `SHOW TABLES`：`app_user`、`user_session`、`template_category`、`template`、`uploaded_asset`、`creation_task`、`task_asset` 共 7 张。
    - 数据：分类 4、模板 8、用户 2；模板素材张数分布 1 张 ×3、2 张 ×3、3 张 ×2。
    - 中文数据读回正常（`创意图片`、`夏日明信片` 等无乱码）。
    - 索引 `idx_creation_task_user_created`、`idx_creation_task_status`、`idx_user_session_expires` 均存在。
- 遗留问题：
  - `seed.sql` 的 `password_hash` 为 `__BCRYPT_HASH__`，登录不可用，P2 用 BCrypt 生成后回填。
  - `.github/workflows/ci.yml`、`docker/docker-compose.yml` 属后续窗口交付物，当前仅有目录占位。
  - 本机无 Docker，容器相关交付 P8 实现且无法本机验证。
- 契约变更：初始建立，影响 P1–P8 全部窗口。

---

## P1 · 后端骨架与模板接口

- 状态：已完成
- 完成内容：
  - Maven 工程：`spring-boot-starter-parent` 3.3.5、Java 17、`mybatis-spring-boot-starter` 3.0.4、`mysql-connector-j`、`spring-security-crypto`（仅引入）、`spring-boot-starter-test`；主类 `com.quvideo.studio.StudioApplication`。
  - 配置：`application.yml`（端口 `${SERVER_PORT:8080}`、数据源 `${DB_URL}/${DB_USERNAME}/${DB_PASSWORD}`、MyBatis 驼峰与 mapper 位置、上传 10MB/40MB）；`application-local.yml` 通过 `spring.config.import: optional:file:./.env[.properties]` 读取 `backend/.env`，默认 profile 为 `local`。
  - `common`：`ApiError`、`BusinessException`、`GlobalExceptionHandler`（参数校验、业务异常、404、500）。
  - `config`：`StudioProperties`（`studio.assets-root` 默认 `../assets`、`studio.storage-root` 默认 `storage`）、`WebConfig`（`/demo/**` 静态映射到 assets，CORS 允许 `http://localhost:3000` 且 `allowCredentials=true`）、`StorageInitializer`（启动创建 `storage/uploads`、`storage/results`）。
  - `template`：`TemplateCategoryMapper` / `TemplateMapper` + XML，SQL 只查 `enabled = 1` 并按 `sort_order` 升序；`TemplateService` 完成 MIME 逗号串转数组；`TemplateController` 提供 `GET /api/templates`、`GET /api/templates/{id}`。
- 验证（真实执行）：
  - `mvn -B -DskipTests package`：BUILD SUCCESS，产出 `target/studio-backend-0.1.0-SNAPSHOT.jar`。
  - `GET /api/templates`：分类 4、模板 8，字段与契约一致。
  - `GET /api/templates?category=pet`：返回 2 条且均为 `pet`；`category=all` 返回 8 条；`category=unknown` 返回 200 + `templates: []`。
  - `GET /api/templates/demo-postcard`：`requiredImageCount=2`、`acceptedMimeTypes=["image/jpeg","image/png"]`、`maxFileSizeBytes=5242880`。
  - `GET /api/templates/not-exist`：`404` + `{"code":"TEMPLATE_NOT_FOUND","message":"模板不存在或已禁用"}`。
  - `GET /demo/templates/demo-postcard.png`：`200`，下载文件读回 `1200x800` 有效 PNG。
  - CORS 预检：`Access-Control-Allow-Origin: http://localhost:3000`、`Access-Control-Allow-Credentials: true`。
  - 启动端口 8080，Hikari 成功连接 `quvideo_studio`；`storage/uploads`、`storage/results` 已自动创建。
- 遗留问题：
  - 模板接口按要求暂不鉴权，P2 接入 Session 拦截器时需保持模板接口公开。
  - `/results/**` 静态映射按计划留到 P3。
  - 上传、任务相关错误码与异常仅在契约中定义，尚未有代码使用。
- 契约变更：新增通用 404 错误码 `NOT_FOUND`（未匹配路由/静态资源兜底）；澄清分类无启停字段、按 `sort_order` 全量返回。均已写入 `docs/contract.md` 变更记录；不影响既有字段与枚举。

---

## P2 · 后端登录鉴权与素材上传

- 状态：已完成
- 完成内容：
  - 演示口令散列：用 `spring-security-crypto` 的 `BCryptPasswordEncoder`（cost=10）为 `demo1234`、`alice1234` 生成 BCrypt 散列，回填 `docs/seed.sql`（替换 `__BCRYPT_HASH__`），并执行 `seed.sql` 同步到本机 `quvideo_studio`。
  - 鉴权：`auth` 包新增 `CurrentUser`、`UserContext`（ThreadLocal，请求结束清理）、`UserEntity`、`UserMapper`/`UserSessionMapper` + XML、`AuthService`、`AuthController`、`SessionAuthInterceptor`。
    - `POST /api/auth/login`：BCrypt 校验，失败统一 `401 INVALID_CREDENTIALS`；成功生成 UUID token 写入 `user_session`（24h），响应 `{ userId, username, displayName }` 并下发 `Set-Cookie: STUDIO_SESSION=<token>; Path=/; Max-Age=86400; HttpOnly; SameSite=Lax`。
    - `POST /api/auth/logout`：按 Cookie 删除会话记录、清 Cookie，返回 `204`。
    - `GET /api/auth/me`：返回当前用户；未登录 `401 UNAUTHORIZED`。
    - `WebConfig` 注册拦截器：拦截 `/api/**`，放行 `/api/auth/login`、`/api/auth/logout`、`/api/templates`、`/api/templates/**`；`OPTIONS` 预检直接放行；`afterCompletion` 清理 ThreadLocal。
  - 素材：`asset` 包新增 `UploadedAssetEntity`、`UploadedAssetMapper` + XML、`AssetUploadResponse`、`AssetService`、`AssetController`。
    - `POST /api/assets`（`file`、`templateId`）：依次校验模板存在（404 `TEMPLATE_NOT_FOUND`）、空文件（400 `EMPTY_FILE`）、扩展名与 MIME 一致且 MIME 在模板白名单（415 `FILE_TYPE_NOT_ALLOWED`）、大小不超过模板上限（413 `FILE_TOO_LARGE`）；落盘 `storage/uploads/{userId}/{uuid}.{ext}` 并写 `uploaded_asset`；返回 201 `{ assetId, url, mimeType, sizeBytes, originalFilename }`。
    - `GET /api/assets/{assetId}/content`：按 `id + user_id` 查询，非所有者/不存在均 `404 ASSET_NOT_FOUND`；响应头 `Cache-Control: private, max-age=3600` 与正确 `Content-Type`。
    - 文件名只用服务端 UUID + 校验后的扩展名；落盘前校验目标路径位于 storage 根目录内；`backend/storage/` 已在 `.gitignore`。
  - `GlobalExceptionHandler` 补充：缺失 multipart part / 缺失请求参数 / JSON 不可解析 → `400 VALIDATION_FAILED`；multipart 超限 → `413 FILE_TOO_LARGE`。
- 演示账号（仅本地演示）：
  - `demo` / `demo1234`（userId=1，显示名「演示用户」）
  - `alice` / `alice1234`（userId=2，显示名「爱丽丝」）
- Cookie 名称：`STUDIO_SESSION`；会话表 `user_session`，有效期 24 小时。
- 存储路径规则：上传文件 `backend/storage/uploads/{userId}/{uuid}.{ext}`（相对 `studio.storage-root`），数据库 `uploaded_asset.stored_path` 存相对路径。
- 验证（真实执行）：
  - `mvn -B -DskipTests package`：BUILD SUCCESS（32 个源文件）。
  - `docs/seed.sql` 执行退出码 0；读回 `demo`、`alice` 的 `password_hash` 均以 `$2a$10$` 开头、长度 60。
  - 登录 `demo`：`200` + `{"userId":1,"username":"demo","displayName":"演示用户"}`，`Set-Cookie: STUDIO_SESSION=...; Path=/; Max-Age=86400; HttpOnly; SameSite=Lax`。
  - `GET /api/auth/me`（带 Cookie）：`200`，字段一致；无 Cookie：`401 {"code":"UNAUTHORIZED"}`。
  - `POST /api/assets`（`sample-01.jpg` + `demo-postcard`）：`201`，`assetId=f269f939-9829-4a25-80e3-0830a76aa6ad`，`mimeType=image/jpeg`，`sizeBytes=116874`，`url=/api/assets/{assetId}/content`；数据库 `uploaded_asset.stored_path=uploads/1/{assetId}.jpg`，磁盘文件存在。
  - `POST /api/assets`（`README.md`）：`415 {"code":"FILE_TYPE_NOT_ALLOWED"}`。
  - `GET /api/assets/{assetId}/content`：无 Cookie `401 UNAUTHORIZED`；demo 本人 `200`，`Content-Type: image/jpeg`、`Cache-Control: private, max-age=3600`，下载 116874 字节且 SHA256 与源图一致。
  - 越权：`alice` 访问 `demo` 的 assetId → `404 {"code":"ASSET_NOT_FOUND"}`。
  - 其他校验：空文件 `400 EMPTY_FILE`；6MB jpg `413 FILE_TOO_LARGE`；未知模板 `404 TEMPLATE_NOT_FOUND`；缺 `templateId` `400 VALIDATION_FAILED`；错误口令 `401 INVALID_CREDENTIALS`。
  - `POST /api/auth/logout`：`204` + 清 Cookie（`Max-Age=0`），随后同 Cookie 访问 `/api/auth/me` 返回 `401`；数据库 `user_session` 中该 token 已删除。
  - `GET /api/templates/demo-postcard` 无 Cookie 仍返回 `200`（模板接口保持公开）。
- 遗留问题：
  - 本机仓库路径含中文（`D:\Desk_file\小影笔试`），`mvn spring-boot:run` 的插件 fork JVM 在解析类路径时出现 `ClassNotFoundException: com.quvideo.studio.StudioApplication`；已确认与代码无关：通过 `subst X: <仓库路径>` 以纯 ASCII 路径执行 `mvn spring-boot:run` 可正常启动（上述验收即在该方式下完成），`java -jar target\studio-backend-0.1.0-SNAPSHOT.jar` 在原路径也可正常启动。后续窗口建议统一用 `scripts\dev-backend.ps1`/`java -jar` 或在 ASCII 路径下运行。
  - 退出登录按 P2 提示词从鉴权拦截器放行，因此未登录调用 `/api/auth/logout` 也返回 `204`（无副作用）；`docs/contract.md` 3.2 的鉴权列标注为「需要」，属表述差异，未改变请求/响应契约。若后续要求严格鉴权，从 `WebConfig` 排除列表移除该路径即可。
  - 上传校验只做「扩展名 ↔ 声明 MIME ↔ 模板白名单」一致性，未做文件头魔术字节校验（题目未要求）。
  - 过期会话不做定时清理（仅查询时以 `expires_at > NOW(3)` 过滤）。
  - README 中「演示账号仅用于演示」的说明按提示词留待后续窗口补充。
- 契约变更：无（接口路径、字段名、状态与阶段枚举、表结构均未改动）。

---

## P3 · 后端任务受理、异步三阶段与模拟开关

- 状态：已完成
- 完成内容：
  - `task` 包新增：
    - `TaskController`：`POST /api/tasks`（202）、`GET /api/tasks/{taskId}`（仅所有者，否则 404）、`GET /api/tasks`（按 `created_at DESC`，只读）。
    - `TaskService`：受理校验（模板启用 404 `TEMPLATE_NOT_FOUND`；`assetIds` 缺失/为空/含空串 400 `VALIDATION_FAILED`；去重后数量 ≠ `requiredImageCount` 400 `ASSET_COUNT_MISMATCH`；任一素材不存在/非本人/非该模板 400 `ASSET_INVALID`），去重保持请求顺序。
    - `TaskAcceptanceService`：`creation_task`（`status=QUEUED`、`current_stage=NULL`）+ `task_asset`（`slot_index` 从 0 起，与请求顺序一致）同事务落库，提交后才投递线程池，保证异步线程能读到任务行。
    - `TaskExecutionService`：固定 `CHECK → GENERATE → FINALIZE`；失败即中断，异常不吞、按 taskId + 阶段记录日志。
    - `TaskStateService`：所有状态写入为条件更新，受影响行数为 0 时放弃并 `WARN`。
    - `TaskStartupRecovery`（`ApplicationRunner`）：启动时把残留 `QUEUED`/`PROCESSING` 置为 `FAILED` + `failureStage=CHECK` + `failureReason=服务重启导致任务中断` + `finished_at`。
    - `mapper/CreationTaskMapper.xml`、`mapper/TaskAssetMapper.xml`：详情/列表 JOIN `template` 取 `templateTitle`、`templateCoverUrl`；`CHECK` 阶段按 `slot_index` 读素材相对路径。
  - `simulation` 包新增：`SimulationProperties`（`enabled` 默认 true、`delays.check/generate/finalize`）、`SimulationSettings`（不可变快照）、`SimulationService`（内存态、`volatile` 整体替换、`synchronized` 更新）、`SimulationController`（`@ConditionalOnProperty`，`enabled=false` 时整个 `/api/dev/**` 返回 404）。
  - `TaskExecutorConfig`：`ThreadPoolTaskExecutor`，core=4、max=4、queue=100、线程名前缀 `task-worker-`。
  - `WebConfig`：新增 `/results/**` → `storage/results` 静态映射。
  - `application.yml`：新增 `studio.simulation` 默认值（`CHECK=2000`、`GENERATE=6000`、`FINALIZE=2000`）。
- 线程池配置：核心 4 / 最大 4 / 队列 100 / 前缀 `task-worker-`；队列满后拒绝，受理方捕获 `TaskRejectedException` 并写入 `FAILED` + `failureStage=CHECK` + `failureReason=任务调度失败`。
- 状态条件更新策略：`updateStage`、`updateSucceeded`、`updateFailed` 全部带 `WHERE id = ? AND status IN ('QUEUED','PROCESSING')`；成功写入同时清空 `failure_stage`/`failure_reason`，失败写入保留 `current_stage` 作为失败所处阶段；阶段推进返回 0 行时抛内部 `TaskAbortedException` 直接停止后续阶段，不会把终态任务改回 `PROCESSING`。
- 模拟接口用法：
  - `GET /api/dev/simulation` 读取当前值；`PUT` 支持 `delaysMs`（未知阶段、负数或超 600000ms → 400 `VALIDATION_FAILED`）、`failStage`（`CHECK`/`GENERATE`/`FINALIZE`/`null`）、`failReason`。
  - 显式传 `"failStage": null` 关闭失败模拟并清空 `failReason`；未传字段保持当前值。
  - 配置在**任务受理时**取快照，修改只影响之后新建任务。
- 重启降级策略：不恢复未完成任务；启动时统一置失败，模拟配置恢复 `application.yml` 默认值。
- 验证（真实执行，后端以 `java -jar` 在仓库原路径启动，curl 工作目录为 `%TEMP%\studio-p3`）：
  - `mvn -B -DskipTests package`：BUILD SUCCESS（57 个源文件）。
  - 正常链路：`POST /api/tasks` 返回 `202 {"taskId":"19ac4769-…","status":"QUEUED","currentStage":null,"createdAt":"2026-12-20T15:23:37.676"}`；高频轮询（500ms）观察到 `CHECK updatedAt=15:24:06.146` → `GENERATE 15:24:08.162`（+2s）→ `FINALIZE 15:24:14.185`（+6s）→ `SUCCEEDED 15:24:16.212`（+2s），`resultUrl=/results/{taskId}.png`。
  - 结果静态资源：`GET /results/19ac4769-….png` → `200`、`Content-Type: image/png`、`Content-Length: 175556`。
  - 指定阶段失败：`PUT failStage=GENERATE, failReason=模拟生成服务超时` 后新建任务，`15:24:27.591` 受理，`15:24:35.642` 落为 `FAILED`、`currentStage=GENERATE`、`failureStage=GENERATE`、`failureReason=模拟生成服务超时`、`resultUrl=null`、`finishedAt` 非空；`FINALIZE` 从未出现。
  - 终态稳定：已完成任务连续查询 10 次、失败任务连续查询 5 次，`status`/`currentStage`/`updatedAt`/`finishedAt` 均无变化；同阶段内多次查询 `updatedAt` 不变，证明查询不推进任务。
  - 越权：`alice` 查询 `demo` 的 taskId → `404 {"code":"TASK_NOT_FOUND","message":"任务不存在或无权访问"}`；`alice` 任务列表 `{"items":[]}`；未登录查询 → `401 UNAUTHORIZED`。
  - 数量不符：只传 1 个 assetId → `400 {"code":"ASSET_COUNT_MISMATCH","message":"素材数量与模板要求不符，需要 2 张"}`。
  - 任务列表：`GET /api/tasks` 返回 3 条且按 `createdAt` 倒序，字段与 `TaskSummary` 一致。
  - 槽位顺序：数据库 `task_asset` 中请求第 1 张 `slot_index=0`、第 2 张 `slot_index=1`。
  - 重启降级：`delays.GENERATE=30000` 时提交任务，`15:25:01.205` 处于 `GENERATE` 后强杀进程；重启日志 `WARN … TaskStartupRecovery : 服务重启：1 个未完成任务已置为失败`，查询该任务为 `FAILED`、`failureStage=CHECK`、`failureReason=服务重启导致任务中断`、`finishedAt=2026-12-20T15:25:15.963`；同时 `GET /api/dev/simulation` 恢复默认 `2000/6000/2000`。
  - 关闭模拟开关：以 `--studio.simulation.enabled=false` 启动后 `GET /api/dev/simulation` → `404 {"code":"NOT_FOUND"}`，模板接口仍 `200`。
- 遗留问题：
  - `GENERATE` 阶段不落中间标记（题目允许「可写入中间标记」但不强制），仅记录日志；如需更细的生成进度，P4 可在状态机内补充，不改表结构。
  - `CHECK` 阶段只校验磁盘存在与非 0 字节，不重新校验 MIME（受理时已校验上传）。
  - 重启降级只能识别「启动瞬间仍为 `QUEUED`/`PROCESSING`」的记录；若进程在任务提交事务与线程池投递之间崩溃，任务仍会以残留状态被下一次启动清理。
  - 本机验证未使用 Docker；测试均直接连本机 MySQL 8。
- 契约变更：无（接口路径、字段名、状态与阶段枚举、表结构均未改动；`/results/**` 映射与模拟开关均按 P0 契约实现）。

---

## P4 · 后端自动化测试

- 状态：已完成
- 完成内容：
  - 测试环境：
    - `backend/src/test/resources/application-test.yml`：`@ActiveProfiles("test")` 时连接 `quvideo_studio_test`；`spring.sql.init` 执行 `classpath:sql/schema-test.sql` 与 `seed-test.sql`；`studio.simulation.delays.*=0`；`studio.storage-root=target/test-storage`（测试产物不进入 `backend/storage`）；`studio.assets-root=../assets`。
    - 数据库连接：默认 `jdbc:mysql://127.0.0.1:3306/quvideo_studio_test`，账号复用 `backend/.env` 的 `DB_USERNAME` / `DB_PASSWORD`；可用 `TEST_DB_URL` / `TEST_DB_USERNAME` / `TEST_DB_PASSWORD` 覆盖（CI 用）。
    - `backend/src/test/resources/sql/schema-test.sql`、`seed-test.sql`：`docs/schema.sql` / `docs/seed.sql` 的等价副本，去掉 `CREATE DATABASE` / `USE`，由测试启动时重建表并写入 2 用户 + 8 模板。
    - `pom.xml` 新增 `org.awaitility:awaitility`（test scope，版本由 Spring Boot BOM 管理）。
  - 测试基类 `com.quvideo.studio.support.AbstractApiIntegrationTest`：`@SpringBootTest` + `@AutoConfigureMockMvc` + `@ActiveProfiles("test")`；每个用例前按外键顺序清理 `task_asset` → `creation_task` → `uploaded_asset` → `user_session`，重建 demo/alice 会话并清空测试存储目录；提供上传、提交任务、查询、Awaitility 等待终态（≤10s）等辅助方法。
  - 新增测试类与用例（15 个，全部通过）：
    - `TaskExecutionFlowTest`（`@SpyBean TaskStateService` 记录阶段写入顺序，未改生产表结构）
      1. `normalTaskRunsStagesInOrderAndSucceeds`：正常任务最终 `SUCCEEDED`、`currentStage=FINISHED`、`resultUrl` 非空且结果文件/`/results/**` 可访问。
      2. `stageUpdatesStrictlyFollowCheckGenerateFinalize`：`markStage` 严格按 `CHECK → GENERATE → FINALIZE` 各一次，随后 `markSucceeded`，不跳步、不重排。
      3. `failAtGenerateStopsBeforeFinalize`：`failStage=GENERATE` 时 `FAILED`、`failureStage=GENERATE`、原因入库、`resultUrl` 为空、`FINALIZE` 与 `markSucceeded` 从未调用。
      4. `failAtCheckNeverRunsGenerateOrFinalize`：`failStage=CHECK` 时 `GENERATE`、`FINALIZE` 均未执行。
      5. `queryingSucceededTaskKeepsStatusStable`：成功任务再查询 5 次，`status` / `currentStage` / `updatedAt` 不变。
    - `TaskQueryIsolationTest`
      6. `userCannotReadAnotherUsersTask`：demo 查询 alice 任务返回 `404 TASK_NOT_FOUND`，alice 本人可读。
      7. `taskListContainsOnlyCurrentUserOrderedByCreatedAtDesc`：列表只含当前用户记录且按 `created_at DESC`。
    - `AssetUploadApiTest`
      8. `uploadAcceptsJpeg`（201 + 可按 url 取回原字节）、`uploadRejectsTxtWith415`、`uploadRejectsFileOverTemplateLimitWith413`（6MB > 5MB）、`uploadRejectsEmptyFileWith400`。
    - `TemplateApiTest`
      9. `templateDetailNotFoundReturns404`：404 + `TEMPLATE_NOT_FOUND`。
    - `AuthenticationGuardTest`
      10. `protectedEndpointsWithoutSessionReturn401`：`/api/tasks`、`/api/tasks/{id}`、`/api/auth/me`、`/api/assets/{id}/content`、`POST /api/tasks` 均 401 + `UNAUTHORIZED`。
    - `TaskAcceptanceValidationTest`
      11. `taskCreationRejectsAssetCountMismatch`（400 `ASSET_COUNT_MISMATCH`）、`taskCreationRejectsAssetOwnedByAnotherUser`（使用他人 asset 或混合时 400 `ASSET_INVALID`，且不落库任务）。
- 测试库与命令：
  - 测试库：`quvideo_studio_test`（已在本机 MySQL 8 创建，字符集 `utf8mb4` / `utf8mb4_0900_ai_ci`）。
  - 建库命令：`mysql -u <user> -p -e "CREATE DATABASE IF NOT EXISTS quvideo_studio_test DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"`
  - 测试命令：
    ```powershell
    $env:JAVA_HOME='D:\Environment\Java\jdk-17.0.18'; $env:Path="$env:JAVA_HOME\bin;$env:Path"
    cd backend
    mvn test
    ```
  - CI 所需环境变量：`TEST_DB_URL`（默认本地测试库）、`TEST_DB_USERNAME`、`TEST_DB_PASSWORD`；CI 先执行上述建库命令（或由 MySQL service 预建库）。
- 验证（真实执行，连续两次）：
  - 第 1 次：`Tests run: 15, Failures: 0, Errors: 0, Skipped: 0`，`Total time: 10.628 s`，BUILD SUCCESS。
  - 第 2 次（不清理 `target`、不重置测试库）：`Tests run: 15, Failures: 0, Errors: 0, Skipped: 0`，`Total time: 8.452 s`，BUILD SUCCESS。
  - 清理测试代码后的复跑：`Tests run: 15, Failures: 0, Errors: 0, Skipped: 0`，`Total time: 9.395 s`，BUILD SUCCESS。
  - `target/surefire-reports/TEST-*.xml` 中可看到上述 15 个用例名称（`uploadAcceptsJpeg`、`stageUpdatesStrictlyFollowCheckGenerateFinalize` 等）。
  - 测试实际连接 `quvideo_studio_test`（Hikari 日志与 `spring.sql.init` 建表成功），存储写入 `backend/target/test-storage`，未污染 `backend/storage`。
- 遗留问题：
  - `.github/workflows/ci.yml` 属 P8 交付物，当前仍为占位；P8 需在 backend job 中先建 `quvideo_studio_test`，再以 `TEST_DB_URL` / `TEST_DB_USERNAME` / `TEST_DB_PASSWORD` 注入并执行 `mvn -B test`。
  - `src/test/resources/sql/*.sql` 是 `docs/schema.sql` / `seed.sql` 的副本，后续若改表结构需同步两处；本窗口未改动表结构。
  - 阶段顺序断言依赖 `@SpyBean TaskStateService`（提示词允许的替代方案），未新增 `task_stage_log` 生产表。
  - 测试依赖本机 MySQL 8，未使用 Testcontainers（本机无 Docker）。
- 契约变更：无。

---

## P5 · 前端骨架、设计系统、登录与模板列表

- 状态：已完成
- 完成内容：
  - 新增依赖版本与工程配置（手写，无交互式脚手架）：
    - `frontend/package.json`：`next 15.5.31`、`react / react-dom 19.2.9`、`typescript 5.9.3`（strict）、`tailwindcss 4.3.5` + `@tailwindcss/postcss 4.3.5`、`zustand 5.1.0`。
    - 开发依赖：`eslint 9.39.5`、`eslint-config-next 15.5.31`、`@eslint/eslintrc 3.3.7`、`@types/node 24.19.5`、`@types/react 19.2.18`、`@types/react-dom 19.2.7`。
    - 脚本：`dev`（next dev）、`build`、`start`、`lint`（`eslint .`，Next 15.5 已弃用 `next lint`）、`typecheck`（`tsc --noEmit`）。
    - `tsconfig.json` 开启 `strict`，路径别名 `@/* → src/*`；`eslint.config.mjs` 使用 FlatCompat 接入 `next/core-web-vitals` + `next/typescript`；`package-lock.json` 已生成。
  - 代理配置（`next.config.ts`）：
    - `/api/:path*` → `http://127.0.0.1:8080/api/:path*`
    - `/demo/:path*` → `http://127.0.0.1:8080/demo/:path*`
    - `/results/:path*` → `http://127.0.0.1:8080/results/:path*`
    - 浏览器侧同源，`STUDIO_SESSION` Cookie 正常生效。
  - 设计令牌（`src/app/globals.css`，Tailwind v4 `@theme`）：
    - 背景 `#0E0F11`、卡片 `#16181B`、卡片悬浮 `#1D2024`、边框 `#262A2F`、品牌绿 `#7BA300`、品牌绿悬浮 `#8CB800`、正文 `#F5F6F7`、次要文字 `#9AA0A6`、危险 `#E5484D`、警告 `#F5A524`。
    - 卡片圆角 `--radius-card: 14px`；字体栈 `PingFang SC / Noto Sans SC / Microsoft YaHei / system-ui`；全局 `:focus-visible` 品牌绿描边。
  - 公共组件（`src/components/`）：`AppHeader`、`CategoryTabs`、`TemplateCard`、`Skeleton`（含 `TemplateCardSkeleton`）、`EmptyState`、`ErrorState`（含「重新加载」）、`Button`、`StatusBadge`。
  - 数据层：
    - `src/lib/api.ts`：`apiFetch<T>` 统一 `credentials: 'include'`、JSON 解析、204 处理；非 2xx 抛 `ApiError { status, code, message, fieldErrors }`；401（登录接口除外）清空登录态并跳转 `/login`。
    - `src/lib/types.ts`：`AuthUser`、`TemplateCategory`、`TemplateSummary`、`TemplateDetail`、`TemplateListResponse`、`TaskStatus`、`TaskStage`、`FailureStage`、`TaskSummary`、`TaskDetail`、`TaskListResponse`，字段与契约一致。
    - `src/stores/authStore.ts`：`user`、`loading`、`initialized`、`login()`、`logout()`、`restore()`；监听 401 事件清空登录态。
  - 路由：`(auth)/login`、`(main)/layout`（AppHeader + 登录守卫）、`(main)/page`（模板列表）、`(main)/templates/[id]`（占位）、`(main)/history`（占位）。
  - 页面行为：登录失败按 `INVALID_CREDENTIALS` 显示「用户名或密码错误」；提交中禁用；已登录访问 `/login` 直接回列表；列表按 `category` 参数请求接口，骨架 8 张、空态、错误态与重试、封面加载失败占位底色；退出登录调用 `/api/auth/logout` 并回登录页。
- 验证（真实执行）：
  - `cd frontend; npm ci`：退出码 0，`added 328 packages in 12s`。
  - `npm run lint`：退出码 0，无告警/错误输出。
  - `npm run typecheck`：退出码 0。
  - `npm run build`：成功；路由 `/`、`/history`、`/login` 为静态预渲染，`/templates/[id]` 为动态路由；共享 First Load JS 103 kB。
  - `npm run dev`：`Next.js 15.5.31`，`Ready`，`http://localhost:3000`。
  - 浏览器验收（后端 `java -jar` 运行于 8080）：
    - 未登录访问 `/` → 跳转 `/login`，显示用户名/密码表单。
    - 错误口令 → 提示「用户名或密码错误」；`demo / demo1234` 登录成功 → `/` 显示 8 个模板卡片、5 个分类胶囊（全部 + 创意图片/婚纱写真/萌宠/节日祝福），卡片封面经 `/demo/**` 代理加载成功。
    - 切换「萌宠」→ 仅剩 2 个卡片，选中态与接口结果一致。
    - 停掉后端后切换分类 → 显示错误态（`加载失败 / 请求失败（500）/ 重新加载`）；重启后端点击「重新加载」→ 恢复 8 个卡片与 4 个分类。
    - 退出登录 → 返回 `/login`；再次访问 `/` 仍跳转登录页；已登录状态访问 `/login` → 自动回到 `/`。
- 遗留问题：
  - 后端停机时 Next `rewrites` 代理返回 HTTP 500（`ECONNREFUSED`），因此错误态文案为「请求失败（500）」；`NETWORK_ERROR` 文案仅在浏览器 `fetch` 自身失败时出现。错误态与重试行为正常。
  - 模板详情页、历史页按 P5 范围仅提供占位；`StatusBadge` 已实现但本阶段无任务数据使用（P7 接入）。
  - 空分类无 UI 入口（契约中未知 `category` 返回空列表），`EmptyState` 已就绪。
  - AppHeader 按 P5 清单仅含 logo、站点名、当前用户名、退出登录，未添加历史页导航。
  - 工作目录尚未初始化 Git 仓库（`git status` 报 `not a git repository`），`package-lock.json` 已生成但未提交。
- 契约变更：无（接口路径、字段、枚举、表结构均未改动）。

---

## P6 · 前端模板详情、素材上传与提交

- 状态：已完成
- 完成内容：
  - `src/components/UploadSlot.tsx`：素材上传槽位，四态 `idle` / `uploading` / `uploaded` / `failed`。
    - `idle`：虚线框 + 上传图标 + 「点击上传 / 第 N 张」，`<label>` 包裹 `sr-only` 的 `<input type="file" accept="image/jpeg,image/png">`。
    - `uploading`：object URL 缩略图 + 半透明遮罩 + 转圈 + 「上传中…」，`role="status"`。
    - `uploaded`：以服务端 `url` 作为预览源，底部「替换」（label + 隐藏 input）与「移除」按钮。
    - `failed`：`role="alert"` 错误文案 + 「重试」；本地校验失败时重试重新打开文件选择器，网络/服务端失败时重试复用保留的 `File`。
    - 所有文件输入带 `aria-label`（`上传第 N 张素材` / `替换第 N 张素材` / `重新选择第 N 张素材`），按钮带 `移除第 N 张素材` / `重试第 N 张素材`；label/按钮通过 `has-[:focus-visible]` 或全局 `:focus-visible` 保留焦点描边。
  - `src/components/TaskCard.tsx`：任务卡片，展示状态徽标、任务号前 8 位、模板标题、创建时间（`YYYY-MM-DD HH:mm`），并预留 `currentStage`（中文阶段）、`failureStage` + `failureReason`（危险色）、`resultUrl`（「查看结果」链接）展示位；P7 直接复用。
  - `src/app/(main)/templates/[id]/page.tsx`：
    - 详情加载：骨架 → 成功 / 404（`TEMPLATE_NOT_FOUND` → 「模板不存在」+ 返回列表）/ 其他错误（`ErrorState` + 「重新加载」）。
    - 两栏布局：桌面 `lg:grid-cols-[minmax(0,1fr)_380px]`，小屏单列堆叠；左栏返回、标题、4:3 封面、描述、素材要求（需要 N 张 · 支持 JPG/PNG · 单张 ≤ X MB）、上传区、主按钮；右栏「我的制作」本会话任务区（`lg:sticky`）。
  - `src/lib/types.ts`：新增 `AssetUploadResponse`（对齐契约 3.6）与 `TaskAccepted`（对齐契约 3.8 的 202 响应）。
- 上传状态设计：
  - 每个槽位独立保存 `status`、`previewUrl`、`objectUrl`、`file`、`fileName`、`assetId`、`errorMessage`，并发上传互不影响。
  - 选择文件后先本地校验（MIME 是否在模板 `acceptedMimeTypes`、`size === 0`、`size > maxFileSizeBytes`），不通过只在该槽位显示错误，**不发请求**；通过后立即 `POST /api/assets`（`FormData`: `file`、`templateId`）。
  - 预览：上传前用 `URL.createObjectURL(file)` 即时预览；上传成功/失败、移除、替换、提交成功清空槽位时均 `URL.revokeObjectURL`，并用 `Set` 记录未释放的 object URL，组件卸载时统一 revoke。
  - 「替换」直接覆盖当前槽位并重新上传；旧 asset 不删除（契约不要求清理）。「移除」清空为 `idle`，可重新选择。
  - 提交成功后**清空槽位**（二选一方案），避免用户误以为同样素材会再次提交；素材记录保留在服务端，未做删除。
  - 每槽位单文件模型天然保证不会超过 `requiredImageCount`，未额外实现「已选满」分支。
- 上传/提交错误码映射：
  | 错误码 | 槽位/提交文案 |
  |---|---|
  | `FILE_TYPE_NOT_ALLOWED` | 仅支持 JPG/PNG 图片 |
  | `FILE_TOO_LARGE` | 图片超过 {模板上限} MB |
  | `EMPTY_FILE` | 图片内容为空，请重新选择 |
  | `TEMPLATE_NOT_FOUND` | 上传：「模板不存在或已下线」；提交：「模板不存在或已下线，请返回列表重新选择」 |
  | `ASSET_COUNT_MISMATCH` | 素材数量与模板要求不符，请重新上传后再提交 |
  | `ASSET_INVALID` | 部分素材已失效，请重新上传后再提交 |
  | `VALIDATION_FAILED` | 提交参数有误，请检查素材后重试 |
  | `UNAUTHORIZED` | 登录已失效，请重新登录（并走 `apiFetch` 统一 401 跳转） |
  | `NETWORK_ERROR` | 上传失败，请重试 / 提交失败，请检查网络后重试 |
  | 其他 5xx、未知错误 | 上传失败，请重试 / 提交失败，请稍后重试 |
- 提交交互：
  - 仅当槽位数量等于 `requiredImageCount` 且全部 `uploaded` 时可提交；否则按钮禁用并提示「还需上传 N 张素材」。
  - 提交中按钮文案「提交中…」并禁用，`aria` 语义为普通 button；202 返回后立即结束提交中状态，按「槽位顺序」把 `assetIds` 传给接口。
  - 成功后右栏插入状态为 `QUEUED`（等待处理）的卡片，展示 `#任务号前8位` 与创建时间；不轮询、不查询详情（P7 实现）。
  - 400/404/401 显示对应文案，按钮恢复可点击，已上传素材保留。
- 验证（真实执行）：
  - `cd frontend; npm run lint`：退出码 0，无输出。
  - `npm run typecheck`：退出码 0。
  - `npm run build`：成功；`/templates/[id]` 为动态路由 6.42 kB / First Load JS 118 kB；`/`、`/history`、`/login` 静态预渲染。
  - 浏览器手工验收（后端 `java -jar`，前端 `npm run dev`，`demo / demo1234`）：
    1. `/templates/demo-postcard` 上传 `sample-01.jpg`、`sample-02.jpg` → 计数 `2 / 2` → 点击「立即制作」→ 提示「制作任务已受理，可在右侧查看」，右栏出现「等待处理 #59d2c293 · 夏日明信片 · 创建于 2026-12-20 15:50」，按钮恢复「立即制作」；数据库 `creation_task` 该任务 `template_id=demo-postcard`，`task_asset` 两条 `slot_index=0/1` 与上传顺序一致（该任务随后由 P3 后台执行至 `SUCCEEDED`）。
    2. 上传 `note.txt` → 槽位显示「仅支持 JPG/PNG 图片」，Network 中 `/api/assets` 请求数未增加（1 → 1），数据库无 `note.txt` 记录。
    3. 上传 5,359,754 字节的 `big.jpg` → 槽位显示「图片超过 5 MB」，未产生上传记录。
    4. 只上传 1 张 → 计数 `1 / 2`，「立即制作」禁用，提示「还需上传 1 张素材」。
    5. 访问 `/templates/not-exist` → 「模板不存在」+「返回模板列表」，点击回到 `/` 并显示模板卡片。
    6. 后端停机后从列表客户端跳转详情 → 「加载失败 / 请求失败（500）/ 重新加载」；重启后端点击「重新加载」→ 正常显示模板详情与 2 个槽位。
    7. Tab 依次可达：已上传槽位的 `替换`（文件输入）→ `移除` → 第 2 槽 `上传` → `立即制作`，焦点描边可见。
- 遗留问题：
  - 本阶段不轮询：任务卡片停留在 `QUEUED`，刷新页面后右栏任务清空（P7 接 `taskStore` + 轮询 + 历史页）。
  - 后端完全停机时整页刷新会被 P5 登录守卫（`/api/auth/me` 失败 → `user=null` → `/login`）拦到登录页，因此验收第 6 条用应用内从列表跳转详情的方式验证；P7 若需区分「网络异常」与「未登录」，应调整 `authStore.restore()` 对非 401 错误的处理。
  - 本地类型校验依赖浏览器给出的 `file.type`，未按扩展名兜底；服务端仍会二次校验。
  - 选择「替换」会直接上传新素材，旧素材按契约保留在 `uploaded_asset` 中，无清理入口。
  - `next dev` 与 `next build` 共用 `frontend/.next`：dev 运行期间执行 build 会导致 dev 运行时缺少 vendor chunk（`Cannot find module './vendor-chunks/*'`）。本次验证为先执行 build、再清空 `.next` 并重启 dev；后续建议分开执行。
- 契约变更：无（接口路径、字段名、状态/阶段枚举、表结构均未改动；新增的前端类型仅对齐既有契约）。

---

## P7 · 前端多任务跟踪、历史页与刷新恢复

- 状态：已完成
- 完成内容：
  - `src/stores/taskStore.ts`（zustand）：
    - `tasksById`、`order`（按 `createdAt` 倒序）、`lastFetchedAtById`、`queryErrorById`，以及 `upsertTask`、`replaceTasks`、`setQueryError`、`clearAll`、`selectActiveTaskCount`。
    - `lastFetchedAt` 与 `queryError` 均按任务 id 独立存放，没有任何跨任务的全局错误字段。
    - 契约中 `GET /api/tasks` 只返回 `TaskSummary`（无 `updatedAt`/`finishedAt`），故 store 元素类型为 `TrackedTask = TaskSummary & Partial<Pick<TaskDetail, "updatedAt" | "finishedAt">>`；详情接口返回时补齐，未改动既有契约类型。
  - `src/hooks/useTaskPolling.ts`：
    - 间隔 `1500ms`；`activeTaskCount === 0` 时不启动定时器、不发任何请求。
    - 每轮开始时从 store 重新读取活跃任务（`QUEUED` / `PROCESSING`），只请求它们的 `GET /api/tasks/{id}`；终态任务下一轮自动移除。
    - 每轮一个 `AbortController` 并在模块级登记：卸载、`userId` 变化、页面隐藏、轮次被替换时 `abort()`；响应回写前校验 `signal.aborted` 丢弃过期结果。
    - 查询失败只 `setQueryError(taskId, "状态刷新失败，正在重试")`，不修改 `status` / `currentStage`；401 交由 `apiFetch` 统一跳转，不算查询异常。
    - `visibilitychange`：隐藏时清定时器并 abort 当前轮，恢复时立即拉一轮。
    - `authStore.user.userId` 变化：abort 全部在途请求 → `clearAll()` → `GET /api/tasks` 重新拉取；离开 main 分组（布局卸载）同样 abort + `clearAll()`。
    - 导出 `fetchTaskDetail` / `fetchTaskList` / `refreshTask`，供历史页和卡片「立即刷新」复用，请求全部经 `src/lib/api.ts`。
  - `(main)/layout.tsx`：挂载一次 `useTaskPolling()`，进入任意主页面都能恢复跟踪。
  - `TaskCard` 重写：结果缩略图（成功任务且传入 `onPreview` 时为按钮）或状态占位、模板标题、创建时间、状态徽标、处理中当前阶段、失败阶段与原因（危险色）、结果地址；卡片底部按任务显示警告色的查询异常条 + 「立即刷新」。
  - 历史页 `(main)/history/page.tsx`：挂载 `GET /api/tasks` → `replaceTasks`；加载骨架、空态、错误态可重试；筛选「全部 / 进行中 / 已完成 / 失败」并显示数量；成功任务点击缩略图打开预览弹窗（Esc 关闭、关闭后焦点回到缩略图）；失败任务只显示原因、无预览。
  - 详情页右栏改为同一 store + 同一 `TaskCard`，按 `templateId` 过滤，删除本地 `sessionTasks`，不重复实现轮询。
  - `src/lib/task.ts`：阶段中文映射、终态判定、`YYYY-MM-DD HH:mm` 本地化时间，供卡片与历史页共用。
- 轮询间隔与清理策略：
  - 间隔 `1500ms`；只有非终态任务参与轮询，全部终态后定时器停止且不产生请求。
  - 清理点：组件卸载、退出登录/切换用户（`userId` 变化）、页面隐藏、组件切换导致轮次重建，均 `abort()` 在途请求；用户变化时先 abort 再 `clearAll()` 再重新拉列表，避免旧响应回写。
  - 页面隐藏暂停轮询，恢复可见时立即拉一次后继续按 1500ms 轮询。
- 查询异常与任务失败的区分：
  - 查询异常：只写 `queryErrorById[taskId]`，任务 `status`/`currentStage` 保持服务端最后一次返回值；界面用警告色 `#F5A524` 显示「状态刷新失败，正在重试」+「立即刷新」。
  - 任务失败：服务端写入 `status=FAILED`，界面用危险色 `#E5484D` 显示「失败阶段 + 失败原因」。
  - 列表接口失败同样不触碰任何任务状态，只在列表区域显示可重试的错误态。
- 验证（真实执行）：
  - `cd frontend; npm run lint`：退出码 0，无输出。
  - `npm run typecheck`：退出码 0。
  - `npm run build`：成功（`✓ Compiled successfully`）；`/` 3.33 kB / 115 kB、`/history` 2.54 kB / 119 kB、`/login` 2.96 kB / 106 kB 为静态预渲染，`/templates/[id]` 为动态路由 4.63 kB / 121 kB。
  - 浏览器端到端验收（真实 Chrome + `playwright-core`，脚本与截图临时放在 `%TEMP%\studio-p7`，未进入仓库；后端 `java -jar`，前端 `npm run dev`）：
    1. 在详情页通过 UI 连续提交 3 个任务（每轮上传 `sample-01.jpg` + `sample-02.jpg` → 「立即制作」）。第 1 个任务受理前 `PUT /api/dev/simulation` 设 `failStage=GENERATE`，第 2、3 个任务前改回 `failStage=null` 并把耗时调为 `CHECK=4000 / GENERATE=30000 / FINALIZE=4000`。
       历史页三张卡片：任务 1「失败 · 模拟生成失败：模拟生成服务超时」；任务 2/3「处理中 · 当前阶段：素材检查 / 模拟生成」；任务 2/3 不含任务 1 的错误文案，任务 1 不同时显示处理中。→ PASS
    2. 处理中刷新 `/history`：三张卡片由 `GET /api/tasks` 恢复，任务 2 仍为「处理中 · 当前阶段：模拟生成」，随后自行推进至终态。→ PASS
    3. 全部任务终态后清空请求记录并等待 10s：`GET /api/tasks/{id}` 请求数为 0。→ PASS
    4. 另建 `GENERATE=90000` 的任务，在页面处理中时停掉后端 5s：
       - 卡片出现「状态刷新失败，正在重试」+「立即刷新」，状态仍为「处理中」且不显示失败原因；异常提示计算色 `rgb(245, 165, 36)`（警告），同一页面失败原因计算色 `rgb(229, 72, 77)`（危险）。→ PASS
       - 停服期间点击「立即刷新」：确实发出 `GET /api/tasks/{id}` 且失败，卡片仍为处理中并保留提示。
       - 重启后端后（P3 启动降级把残留任务置为 `FAILED` + `素材检查失败：服务重启导致任务中断`），轮询在 1.5s 内自动清除提示并显示服务端最新状态，未出现状态错乱。→ PASS
    5. 退出 demo 并登录 alice 后进入 `/history`：页面不含 demo 三个任务短号，也不含 demo 的失败原因；控制台除停服期间的资源加载失败（9 条）外无其他错误。→ PASS
    6. 点击成功任务缩略图：弹窗打开且焦点在「关闭预览」；按 Esc 弹窗关闭，`document.activeElement` 的 `aria-label` 回到「预览夏日明信片的制作结果」。→ PASS
- 遗留问题：
  - 后端完全停机时整页刷新仍会被登录守卫带去 `/login`（`/api/auth/me` 失败 → 未登录），「查询异常」提示只在页面已打开时可见；P6 遗留项本窗口未处理。
  - 查询异常对 404（任务不存在/不属于当前用户）会持续重试并保持提示，不会自动移出活跃集合。
  - 已登录进入 `/history` 时，layout 的用户恢复与历史页各请求一次 `GET /api/tasks`（同一时刻 2 个只读请求），数据一致，未做请求去重。
  - 页面隐藏暂停后恢复的「立即拉一次」由浏览器事件驱动；自动化验收只覆盖了可见/终态/停服场景，未单独模拟标签页隐藏。
  - 浏览器验收脚本依赖本机 Chrome 与临时目录中的 `playwright-core`，未纳入仓库与 CI。
- 契约变更：无（接口路径、字段名、状态/阶段枚举、表结构均未改动）。

---

## P8 · CI、Docker Compose、README 完稿与交付自检

- 状态：已完成（容器启动未验证）
- 完成内容：
  - `.github/workflows/ci.yml`：任意分支 `push` / `pull_request` 触发。
    - `frontend` job：Node 24 + `actions/setup-node` 缓存 npm → `npm ci` → `npm run lint` → `npm run typecheck` → `npm run build`。
    - `backend` job：Temurin JDK 17 + `mysql:8` service（`MYSQL_DATABASE=quvideo_studio_test`，`mysqladmin ping` healthcheck）→ `mvn -B test` → `mvn -B -DskipTests package`；测试连接由 `TEST_DB_URL` / `TEST_DB_USERNAME` / `TEST_DB_PASSWORD` 注入。
  - 容器交付：
    - `backend/Dockerfile`：`maven:3.9-eclipse-temurin-17` 构建 → `eclipse-temurin:17-jre` 运行；非 root 用户 `studio`；`STORAGE_ROOT=/data/storage`、`STUDIO_ASSETS_ROOT=/app/assets`；暴露 8080；`assets/` 随镜像分发以保证 `/demo/**` 可用。
    - `frontend/Dockerfile`：`node:22-alpine` 三段（deps / build / runtime）；`output: "standalone"`；非 root 用户 `nextjs`；`BACKEND_ORIGIN` 作为构建参数注入 `rewrites`；暴露 3000。
    - `frontend/next.config.ts`：新增 `output: "standalone"`；后端地址改为 `process.env.BACKEND_ORIGIN ?? "http://127.0.0.1:8080"`。
    - `frontend/package.json`：`start` 改为 `node .next/standalone/server.js`；新增 `postbuild` 调用 `frontend/scripts/copy-standalone.mjs`，把 `.next/static` 与 `public`（若存在）复制进 standalone 目录。
    - `docker/docker-compose.yml`：`mysql:8`（初始化挂载、healthcheck、数据卷）+ `backend`（`depends_on: service_healthy`、连 `mysql` 服务、`backend-storage` 卷）+ `frontend`（依赖 backend、`BACKEND_ORIGIN=http://backend:8080`）。
    - `docker/.env.example`：`MYSQL_ROOT_PASSWORD`、`DB_USERNAME`、`DB_PASSWORD`；真实值写 `docker/.env`（gitignore）。
    - `docker/mysql/init/01-schema.sql`、`02-seed.sql`：`docs/schema.sql`、`docs/seed.sql` 的容器初始化副本，文件头注明需同步。
    - 根 `.dockerignore`：排除 `node_modules`、`.next`、`target`、`storage`、`.env`、日志与临时文件。
  - Bug 修复（交付缺口）：
    - `scripts/dev-backend.ps1` 由 `mvn spring-boot:run` 改为「`mvn -B -DskipTests package` + `$JAVA_HOME\bin\java.exe -jar`」，规避中文路径下插件 fork JVM 的类路径解析失败。
    - Next 15 的 `next start` 不支持 `output: standalone`（访问页面 500，日志为 `clientReferenceManifest` InvariantError），改为运行 standalone `server.js` 并补齐静态资源复制。
    - Node 24.11 + Windows 下 `fs.cpSync` 递归复制会以 `0xC0000409` 异常退出，改为手写递归复制脚本。
  - README 完稿：技术版本与选型、目录结构、本地/Compose 启动、配置项、数据库与素材、接口一览、状态机与真实时间线、7 类演示步骤、身份方案、CI、完成度与限制、部署回滚、AI 工作流（含 standalone 报错的真实定位示例）、素材与依赖许可证、R-01~R-14 自检表。
  - 工作区清理：删除 `backend/backend-run.log`、`backend/backend-run.err.log`、`frontend/tsconfig.tsbuildinfo`、`.screenshots`；`.gitignore` 增加 `*.tsbuildinfo`。
- 验证（真实执行）：
  - 后端测试：`mvn -B test` → `Tests run: 15, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`，`Total time: 8.821 s`（真实 MySQL `quvideo_studio_test`）。
  - 后端打包：`mvn -B -DskipTests package` → `BUILD SUCCESS`。
  - 前端：`npm run lint` 退出码 0；`npm run typecheck` 退出码 0；`npm run build` 退出码 0（`✓ Compiled successfully`，`/`、`/history`、`/login`、`/_not-found` 静态预渲染，`/templates/[id]` 动态；`postbuild` 复制成功后 `.next/standalone/.next/static` 存在）。
  - 前端构建产物启动：`npm start`（standalone）后 `/login`、`/`、`/history` 均 `200`；`/_next/static/chunks/webpack-*.js` `200`；代理 `/api/templates` `200` 且 `templates=8`；`/demo/templates/demo-postcard.png` `200 image/png`。
  - 后端 `java -jar` 启动后 `GET /api/templates` → `200 templates=8`。
  - 端到端（PowerShell + curl.exe，真实输出）：
    - 成功链路任务 `72f4334a-465f-48de-aeb2-c0c4d02e3359`：`16:23:59.005 QUEUED（currentStage=null）` → `16:23:59.017 PROCESSING/CHECK` → `16:24:01.030 GENERATE` → `16:24:07.043 FINALIZE` → `16:24:09.072 SUCCEEDED/FINISHED`；`GET /results/72f4334a-....png` → `200 image/png 175556` 字节。
    - 指定阶段失败任务 `6ad8938a-e5ae-4606-916f-8953e28aa530`：`QUEUED` → `CHECK` → `GENERATE` → `16:24:18.009 FAILED`，`failureStage=GENERATE`、`failureReason=模拟生成服务超时`、`resultUrl=null`，`FINALIZE` 未出现。
    - 查询只读：终态任务连续查询 3 次，`status`、`currentStage`、`updatedAt`、`finishedAt` 完全一致。
    - 多任务：`f03b038a-...` 与 `ec60e7f5-...` 同时推进至 `SUCCEEDED/FINISHED`，各自 `resultUrl` 独立。
    - 身份隔离：`alice` 查询 `demo` 任务 → `404 TASK_NOT_FOUND`，任务列表 `{"items":[]}`。
    - 上传校验：README 文本上传 → `415 FILE_TYPE_NOT_ALLOWED`。
  - YAML：`npx --yes yaml-lint .github\workflows\ci.yml docker\docker-compose.yml` → `[success] YAML Lint successful.`。
  - 配置结构核对（PyYAML 解析）：compose `services=[mysql, backend, frontend]`，`mysql` 镜像 `mysql:8`，初始化脚本挂载到 `/docker-entrypoint-initdb.d/01-schema.sql`、`02-seed.sql`，`backend.depends_on.mysql.condition=service_healthy`，`backend.STORAGE_ROOT=/data/storage`，`frontend.build.args.BACKEND_ORIGIN=http://backend:8080`；CI `jobs=[frontend, backend]`，`backend` 使用 `mysql:8` service，步骤名称与要求一致。
  - Docker：本机 `docker --version` / `docker compose version` 均报「无法将 docker 项识别为 cmdlet」，确认未安装；未伪造 `docker compose up` 成功。
- 遗留问题：
  - **容器启动未在本机验证**：仅完成 YAML 语法校验、服务依赖/变量替换/挂载路径/端口逐行核对；`docker compose up --build` 需在安装 Docker 的环境执行。
  - **CI 未在 GitHub 远端实际运行**：本地没有远端仓库；工作流中的每条命令已在本地等价执行。
  - **前端无自动化测试**：多任务、查询异常、刷新恢复、键盘操作均为浏览器手工验收，未纳入 CI（R-12 标注为部分通过）。
  - 参考截图未收录，界面按提示词描述实现，未逐像素对照 UI-01/02/03。
  - 工作区**未初始化 Git 仓库**（`git status` 报 `not a git repository`），因此无验收 commit hash；是否 `git init` 并提交待用户确认。
  - 为保持工作区干净，验收后已删除 `frontend/.next`、`backend/target` 等构建产物；重新运行时按 README §4 重新构建。
- 契约变更：无（接口路径、字段名、状态/阶段枚举、表结构、错误码均未改动；仅新增交付与构建配置）。

---

## P9（交付后补充）：前端自动化测试与 Compose 根目录化

- 背景：P8 自检中 R-12「前端无自动化测试」为缺口，R-14 的 Compose 位于 `docker/` 子目录，评估者在根目录执行 `docker compose up --build` 会失败。
- 改动：
  - 前端测试栈：`vitest` + `jsdom` + `@testing-library/react` + `jest-dom`；`frontend/vitest.config.ts` 配置 `@` 别名与 jsdom，`src/test/setup.ts` 负责 cleanup。
  - 新增 14 个用例：`taskStore.test.ts`（多任务互不覆盖、查询异常隔离、状态不变、列表刷新清理异常、活跃计数、clearAll）、`taskPolling.test.tsx`（查询失败不改状态、单任务刷新不影响其他任务、无活跃任务不轮询、终态停止跟踪）、`taskCard.test.tsx`（失败阶段与原因、成功结果链接、查询异常不改变状态）。
  - `package.json` 增加 `npm test`；CI 的 `frontend` job 在 typecheck 与 build 之间加入 `Test` 步骤。
  - Compose 上移至仓库根目录 `docker-compose.yml`，挂载改为 `./docker/mysql/init/...`，构建上下文改为 `.`；新增根 `.env.example`；删除 `docker/docker-compose.yml` 与 `docker/.env.example`。
  - `.gitignore` 移除已失效的 `docker/.env`（根 `.env` 已忽略）。
  - README 同步：§3 目录树、§4.3 启动命令（根目录 `docker compose up --build`，自动读取 `.env`）、§11 CI 与等价命令、§12 完成度、§13.1 部署、§16 R-12/R-14。
- 验证（真实执行）：
  - `npm test` → `Test Files 3 passed | Tests 14 passed`。
  - `npm run lint` 退出码 0（无 warning）；`npm run typecheck` 退出码 0；`npm run build` 成功（6 个路由预渲染/按需渲染，`postbuild` 正常）。
  - `docker-compose.yml` 通过 PyYAML 解析：`services=[mysql, backend, frontend]`、初始化脚本挂载指向 `./docker/mysql/init/`、`backend.build.context=.`、`frontend.build.args.BACKEND_ORIGIN=http://backend:8080`。
  - GitHub Actions：P8 基线 run #1 已实际运行通过（用户确认全绿）；P9 提交后由新 run 复核。
- 遗留问题：
  - **容器仍未经真实启动验证**：本机没有 Docker，`docker compose up --build` 需在安装 Docker 的环境执行。
  - 前端未引入端到端浏览器测试（题目不要求）。

---

## 全部窗口汇总（P0–P9）

| 窗口 | 内容 | 状态 | 关键验证 |
|---|---|---|---|
| P0 | 契约、数据库、演示素材、目录骨架 | 已完成 | SQL 可重复执行；8 + 2 素材尺寸校验通过 |
| P1 | 后端骨架、模板/分类接口、静态素材 | 已完成 | `GET /api/templates`、详情 404、封面 PNG |
| P2 | 登录鉴权、素材上传与访问 | 已完成 | Cookie 登录、上传/越权/类型/大小校验 |
| P3 | 任务受理、异步三阶段、查询、模拟开关 | 已完成 | 阶段时间线、指定阶段失败、重启降级 |
| P4 | 后端自动化测试 | 已完成 | `mvn test` 15/15，连续两次全绿 |
| P5 | 前端骨架、设计系统、登录、模板列表 | 已完成 | lint / typecheck / build + 浏览器验收 |
| P6 | 模板详情、上传交互、提交 | 已完成 | 7 条手工验收 + 构建通过 |
| P7 | 多任务跟踪、历史页、刷新恢复 | 已完成 | 3 任务隔离、终态停轮询、停服查询异常 |
| P8 | CI、Docker、README、端到端回归 | 已完成（容器未验证） | 15 测试、四条前端命令、E2E 链路、YAML lint |
| P9 | 前端 Vitest 测试、CI 加测试步骤、Compose 上移根目录 | 已完成（容器未验证） | `npm test` 14/14、lint/typecheck/build、compose YAML 解析 |

- 验收 commit：以 `main` 最新提交为准；P8 基线为 `4c1c437`。
- 全局遗留：容器启动未验证、CI 未在远端运行、前端交互无自动化测试、参考截图未收录。



