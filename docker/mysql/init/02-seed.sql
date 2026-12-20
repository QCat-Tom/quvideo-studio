-- =============================================================================
-- 容器初始化副本：与 docs/seed.sql 保持一致，修改种子数据时两处同步。
-- =============================================================================
-- =============================================================================
-- 素材制作站 · 初始数据（MySQL 8）
-- 依赖 docs/schema.sql 先行执行。
--
-- password_hash 已由 P2 用 BCryptPasswordEncoder（cost=10）为演示口令生成并回填。
--   演示账号：demo / demo1234，alice / alice1234；口令仅用于本地演示，禁止用于真实环境。
--
-- 脚本可重复执行：全部使用 INSERT ... ON DUPLICATE KEY UPDATE。
-- =============================================================================

USE quvideo_studio;

SET NAMES utf8mb4;

-- 演示用户（口令仅用于本地演示）
INSERT INTO app_user (id, username, password_hash, display_name)
VALUES
  (1, 'demo',  '$2a$10$8IWOPkXm2tOZkBSJdOZiyud6LaIGDJY9iMUTWqWM9hz/Xslqe25Ny', '演示用户'),
  (2, 'alice', '$2a$10$gDfW.evHgPo0aNMOhxObzOsuvsty05N3FjhYR39qK1Jk2Mj0ZnKGa', '爱丽丝')
ON DUPLICATE KEY UPDATE
  password_hash = VALUES(password_hash),
  display_name  = VALUES(display_name);

-- 分类
INSERT INTO template_category (code, name, sort_order)
VALUES
  ('creative', '创意图片', 1),
  ('wedding',  '婚纱写真', 2),
  ('pet',      '萌宠',     3),
  ('festival', '节日祝福', 4)
ON DUPLICATE KEY UPDATE
  name       = VALUES(name),
  sort_order = VALUES(sort_order);

-- 模板：8 个，覆盖 1 / 2 / 3 张素材要求
INSERT INTO template (
  id, title, category, cover_url, description,
  required_image_count, accepted_mime_types, max_file_size_bytes, sort_order, enabled
)
VALUES
  ('demo-postcard', '夏日明信片', 'creative',
   '/demo/templates/demo-postcard.png',
   '把两张照片排成一张旅行明信片，适合记录日常与出游。',
   2, 'image/jpeg,image/png', 5242880, 1, 1),

  ('demo-cover', '杂志封面', 'creative',
   '/demo/templates/demo-cover.png',
   '单张人像一键生成杂志风封面，突出主体与标题排版。',
   1, 'image/jpeg,image/png', 5242880, 2, 1),

  ('demo-wedding-classic', '经典婚纱', 'wedding',
   '/demo/templates/demo-wedding-classic.png',
   '双人合照搭配柔光背景，生成经典婚纱写真。',
   2, 'image/jpeg,image/png', 5242880, 3, 1),

  ('demo-wedding-retro', '复古婚纱照', 'wedding',
   '/demo/templates/demo-wedding-retro.png',
   '三张照片拼贴成复古胶片婚纱相册，适合婚礼留念。',
   3, 'image/jpeg,image/png', 5242880, 4, 1),

  ('demo-pet-star', '萌宠明星', 'pet',
   '/demo/templates/demo-pet-star.png',
   '单张宠物照片生成明星海报，自动加入聚光灯效果。',
   1, 'image/jpeg,image/png', 5242880, 5, 1),

  ('demo-pet-festival', '萌宠贺卡', 'pet',
   '/demo/templates/demo-pet-festival.png',
   '两张宠物照片合成节日贺卡，适合分享给朋友。',
   2, 'image/jpeg,image/png', 5242880, 6, 1),

  ('demo-festival-spring', '新春祝福', 'festival',
   '/demo/templates/demo-festival-spring.png',
   '三张照片组成新春祝福长图，搭配红金配色与祝福语。',
   3, 'image/jpeg,image/png', 5242880, 7, 1),

  ('demo-festival-autumn', '中秋团圆', 'festival',
   '/demo/templates/demo-festival-autumn.png',
   '单张全家福生成中秋团圆贺卡，附带月光边框。',
   1, 'image/jpeg,image/png', 5242880, 8, 1)
ON DUPLICATE KEY UPDATE
  title                = VALUES(title),
  category             = VALUES(category),
  cover_url            = VALUES(cover_url),
  description          = VALUES(description),
  required_image_count = VALUES(required_image_count),
  accepted_mime_types  = VALUES(accepted_mime_types),
  max_file_size_bytes  = VALUES(max_file_size_bytes),
  sort_order           = VALUES(sort_order),
  enabled              = VALUES(enabled);
