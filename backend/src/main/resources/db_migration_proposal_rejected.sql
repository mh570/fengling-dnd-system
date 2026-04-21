-- 告白被拒绝系统迁移脚本
-- 添加字段：proposal_rejected, rejected_count, rejected_at, in_healing_period
-- 执行时间：2026-04-16

-- 检查并添加 proposal_rejected 字段
SET @column_exists = (
    SELECT COUNT(*) 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'character_relations' 
    AND COLUMN_NAME = 'proposal_rejected'
);

SET @sql = IF(@column_exists = 0, 
    'ALTER TABLE character_relations ADD COLUMN proposal_rejected BOOLEAN DEFAULT FALSE',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 检查并添加 rejected_count 字段
SET @column_exists = (
    SELECT COUNT(*) 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'character_relations' 
    AND COLUMN_NAME = 'rejected_count'
);

SET @sql = IF(@column_exists = 0, 
    'ALTER TABLE character_relations ADD COLUMN rejected_count INT DEFAULT 0',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 检查并添加 rejected_at 字段
SET @column_exists = (
    SELECT COUNT(*) 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'character_relations' 
    AND COLUMN_NAME = 'rejected_at'
);

SET @sql = IF(@column_exists = 0, 
    'ALTER TABLE character_relations ADD COLUMN rejected_at DATETIME DEFAULT NULL',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 检查并添加 in_healing_period 字段
SET @column_exists = (
    SELECT COUNT(*) 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'character_relations' 
    AND COLUMN_NAME = 'in_healing_period'
);

SET @sql = IF(@column_exists = 0, 
    'ALTER TABLE character_relations ADD COLUMN in_healing_period BOOLEAN DEFAULT FALSE',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 验证字段已添加
SELECT COLUMN_NAME, DATA_TYPE, COLUMN_DEFAULT 
FROM information_schema.COLUMNS 
WHERE TABLE_SCHEMA = DATABASE() 
AND TABLE_NAME = 'character_relations' 
AND COLUMN_NAME IN ('proposal_rejected', 'rejected_count', 'rejected_at', 'in_healing_period');
