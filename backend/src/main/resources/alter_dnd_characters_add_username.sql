-- DndCharacters 表添加 username 字段
-- 执行时间: 2026-04-21
-- 说明: 为 dnd_characters 表添加缺失的 username 字段

-- 检查并添加 username 字段
SET @exist := (SELECT COUNT(*) FROM information_schema.columns 
               WHERE table_name = 'dnd_characters' AND column_name = 'username');
SET @sql := IF(@exist = 0, 'ALTER TABLE dnd_characters ADD COLUMN username VARCHAR(50) COMMENT "用户名（兼容字段，与 created_by 相同）"', 'SELECT "username 字段已存在"');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 验证字段添加结果
SELECT column_name, data_type, column_comment 
FROM information_schema.columns 
WHERE table_name = 'dnd_characters' 
AND column_name = 'username';