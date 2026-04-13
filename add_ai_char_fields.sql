-- 检查并添加 ai_characters 表的新字段
SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'fengling' AND TABLE_NAME = 'ai_characters' AND COLUMN_NAME = 'backpack');
SET @sqlstmt := IF(@exist > 0, 'SELECT 1', 'ALTER TABLE ai_characters ADD COLUMN backpack TEXT COMMENT ''背包物品''');
PREPARE stmt FROM @sqlstmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'fengling' AND TABLE_NAME = 'ai_characters' AND COLUMN_NAME = 'gold');
SET @sqlstmt := IF(@exist > 0, 'SELECT 1', 'ALTER TABLE ai_characters ADD COLUMN gold BIGINT DEFAULT 0 COMMENT ''金币数量''');
PREPARE stmt FROM @sqlstmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'fengling' AND TABLE_NAME = 'ai_characters' AND COLUMN_NAME = 'current_hp');
SET @sqlstmt := IF(@exist > 0, 'SELECT 1', 'ALTER TABLE ai_characters ADD COLUMN current_hp INT COMMENT ''当前HP''');
PREPARE stmt FROM @sqlstmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @exist := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'fengling' AND TABLE_NAME = 'ai_characters' AND COLUMN_NAME = 'experience');
SET @sqlstmt := IF(@exist > 0, 'SELECT 1', 'ALTER TABLE ai_characters ADD COLUMN experience BIGINT DEFAULT 0 COMMENT ''经验值''');
PREPARE stmt FROM @sqlstmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;
