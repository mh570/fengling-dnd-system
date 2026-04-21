-- DndCharacters 表字段补充迁移
-- 执行时间: 2026-04-21
-- 说明: 为 dnd_characters 表添加缺失的 body_feature 和 personality_trait 字段

-- 检查并添加 body_feature 字段
SET @exist := (SELECT COUNT(*) FROM information_schema.columns 
               WHERE table_name = 'dnd_characters' AND column_name = 'body_feature');
SET @sql := IF(@exist = 0, 'ALTER TABLE dnd_characters ADD COLUMN body_feature TEXT COMMENT "身体特征"', 'SELECT "body_feature 字段已存在"');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 检查并添加 personality_trait 字段
SET @exist := (SELECT COUNT(*) FROM information_schema.columns 
               WHERE table_name = 'dnd_characters' AND column_name = 'personality_trait');
SET @sql := IF(@exist = 0, 'ALTER TABLE dnd_characters ADD COLUMN personality_trait TEXT COMMENT "性格特质(D&D 5e)"', 'SELECT "personality_trait 字段已存在"');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 验证字段添加结果
SELECT column_name, data_type, column_comment 
FROM information_schema.columns 
WHERE table_name = 'dnd_characters' 
AND column_name IN ('body_feature', 'personality_trait');