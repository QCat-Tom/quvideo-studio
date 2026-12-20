-- =============================================================================
-- 容器初始化副本：与 docs/schema.sql 保持一致，修改表结构时两处同步。
-- =============================================================================
-- =============================================================================
-- 素材制作站 · 数据库结构（MySQL 8）
-- 库名：quvideo_studio，字符集 utf8mb4，排序规则 utf8mb4_0900_ai_ci
--
-- 可重复执行策略：使用 DROP TABLE IF EXISTS，按外键依赖逆序删除后重建。
-- 本脚本会清空全部业务数据，仅用于初始化/重置开发与测试库。
-- 执行：mysql -u <user> -p < docs/schema.sql
-- =============================================================================

CREATE DATABASE IF NOT EXISTS quvideo_studio
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE quvideo_studio;

SET NAMES utf8mb4;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS task_asset;
DROP TABLE IF EXISTS creation_task;
DROP TABLE IF EXISTS uploaded_asset;
DROP TABLE IF EXISTS user_session;
DROP TABLE IF EXISTS template;
DROP TABLE IF EXISTS template_category;
DROP TABLE IF EXISTS app_user;
SET FOREIGN_KEY_CHECKS = 1;

-- 用户
CREATE TABLE app_user (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户主键',
  username      VARCHAR(64)     NOT NULL COMMENT '登录名',
  password_hash VARCHAR(100)    NOT NULL COMMENT 'BCrypt 口令散列',
  display_name  VARCHAR(64)     NOT NULL COMMENT '展示名',
  created_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_app_user_username (username)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '应用用户';

-- 会话
CREATE TABLE user_session (
  token      CHAR(36)        NOT NULL COMMENT '会话 Token（UUID）',
  user_id    BIGINT UNSIGNED NOT NULL COMMENT '所属用户',
  expires_at DATETIME(3)     NOT NULL COMMENT '过期时间',
  created_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (token),
  KEY idx_user_session_user (user_id),
  KEY idx_user_session_expires (expires_at),
  CONSTRAINT fk_user_session_user FOREIGN KEY (user_id) REFERENCES app_user (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '登录会话';

-- 模板分类
CREATE TABLE template_category (
  code       VARCHAR(32) NOT NULL COMMENT '分类编码',
  name       VARCHAR(32) NOT NULL COMMENT '分类中文名',
  sort_order INT         NOT NULL DEFAULT 0 COMMENT '排序值，升序',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '模板分类';

-- 模板
CREATE TABLE template (
  id                   VARCHAR(64)        NOT NULL COMMENT '模板 ID（可读字符串）',
  title                VARCHAR(128)       NOT NULL COMMENT '模板标题',
  category             VARCHAR(32)        NOT NULL COMMENT '分类编码',
  cover_url            VARCHAR(500)       NOT NULL COMMENT '封面地址，如 /demo/templates/xxx.png',
  description          VARCHAR(1000)      NOT NULL DEFAULT '' COMMENT '模板描述',
  required_image_count TINYINT UNSIGNED   NOT NULL COMMENT '所需素材张数',
  accepted_mime_types  VARCHAR(255)       NOT NULL COMMENT '允许的 MIME，逗号分隔',
  max_file_size_bytes  BIGINT UNSIGNED    NOT NULL COMMENT '单张素材大小上限（字节）',
  sort_order           INT                NOT NULL DEFAULT 0 COMMENT '排序值，升序',
  enabled              TINYINT(1)         NOT NULL DEFAULT 1 COMMENT '是否启用：1 启用，0 禁用',
  created_at           DATETIME(3)        NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at           DATETIME(3)        NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_template_category (category),
  CONSTRAINT fk_template_category FOREIGN KEY (category) REFERENCES template_category (code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '制作模板';

-- 上传素材
CREATE TABLE uploaded_asset (
  id                CHAR(36)        NOT NULL COMMENT '素材 ID（UUID）',
  user_id           BIGINT UNSIGNED NOT NULL COMMENT '上传用户',
  template_id       VARCHAR(64)     NOT NULL COMMENT '所属模板',
  original_filename VARCHAR(255)    NOT NULL COMMENT '客户端原始文件名',
  stored_path       VARCHAR(500)    NOT NULL COMMENT '相对存储根的路径，如 uploads/1/uuid.jpg',
  mime_type         VARCHAR(100)    NOT NULL COMMENT 'MIME 类型',
  size_bytes        BIGINT UNSIGNED NOT NULL COMMENT '文件字节数',
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_uploaded_asset_user_created (user_id, created_at),
  KEY idx_uploaded_asset_template (template_id),
  CONSTRAINT fk_uploaded_asset_user FOREIGN KEY (user_id) REFERENCES app_user (id),
  CONSTRAINT fk_uploaded_asset_template FOREIGN KEY (template_id) REFERENCES template (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '上传素材';

-- 制作任务
CREATE TABLE creation_task (
  id             CHAR(36)     NOT NULL COMMENT '任务 ID（UUID）',
  user_id        BIGINT UNSIGNED NOT NULL COMMENT '所属用户',
  template_id    VARCHAR(64)  NOT NULL COMMENT '模板 ID',
  status         VARCHAR(16)  NOT NULL COMMENT 'QUEUED / PROCESSING / SUCCEEDED / FAILED',
  current_stage  VARCHAR(16)  NULL COMMENT 'CHECK / GENERATE / FINALIZE / FINISHED；QUEUED 时为 NULL',
  failure_stage  VARCHAR(16)  NULL COMMENT '失败阶段：CHECK / GENERATE / FINALIZE',
  failure_reason VARCHAR(500) NULL COMMENT '失败原因（中文）',
  result_url     VARCHAR(500) NULL COMMENT '结果地址，如 /results/{taskId}.png',
  created_at     DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at     DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  finished_at    DATETIME(3)  NULL COMMENT '完成时间（成功或失败）',
  PRIMARY KEY (id),
  KEY idx_creation_task_user_created (user_id, created_at),
  KEY idx_creation_task_status (status),
  KEY idx_creation_task_template (template_id),
  CONSTRAINT fk_creation_task_user FOREIGN KEY (user_id) REFERENCES app_user (id),
  CONSTRAINT fk_creation_task_template FOREIGN KEY (template_id) REFERENCES template (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '制作任务';

-- 任务与素材关联
CREATE TABLE task_asset (
  task_id    CHAR(36) NOT NULL COMMENT '任务 ID',
  asset_id   CHAR(36) NOT NULL COMMENT '素材 ID',
  slot_index INT      NOT NULL COMMENT '槽位序号，从 0 开始，与请求顺序一致',
  PRIMARY KEY (task_id, asset_id),
  UNIQUE KEY uk_task_asset_slot (task_id, slot_index),
  KEY idx_task_asset_asset (asset_id),
  CONSTRAINT fk_task_asset_task FOREIGN KEY (task_id) REFERENCES creation_task (id) ON DELETE CASCADE,
  CONSTRAINT fk_task_asset_asset FOREIGN KEY (asset_id) REFERENCES uploaded_asset (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '任务素材关联';
