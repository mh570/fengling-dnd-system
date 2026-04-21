-- DND 角色系统完善 - 新增字段迁移脚本
-- 日期: 2026-04-16
-- 对应表: ai_characters
-- 注意: MySQL 8.0 不支持 IF NOT EXISTS，需要用存储过程安全添加列

DELIMITER $$

CREATE PROCEDURE safe_add_column(
    IN tbl_name VARCHAR(100),
    IN col_name VARCHAR(100),
    IN col_def VARCHAR(500)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
        AND TABLE_NAME = tbl_name
        AND COLUMN_NAME = col_name
    ) THEN
        SET @sql = CONCAT('ALTER TABLE `', tbl_name, '` ADD COLUMN `', col_name, '` ', col_def);
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
        SELECT CONCAT('Added column: ', tbl_name, '.', col_name) AS result;
    ELSE
        SELECT CONCAT('Column already exists: ', tbl_name, '.', col_name) AS result;
    END IF;
END$$

DELIMITER ;

-- 执行新增列
CALL safe_add_column('ai_characters', 'subrace', 'VARCHAR(100) COMMENT "亚种"');
CALL safe_add_column('ai_characters', 'subclass', 'VARCHAR(100) COMMENT "子职业"');
CALL safe_add_column('ai_characters', 'temp_hp', 'INT DEFAULT 0 COMMENT "临时生命值"');
CALL safe_add_column('ai_characters', 'proficiency_bonus', 'INT COMMENT "熟练加值"');
CALL safe_add_column('ai_characters', 'spell_slot_1', 'INT COMMENT "1环法术位"');
CALL safe_add_column('ai_characters', 'spell_slot_2', 'INT COMMENT "2环法术位"');
CALL safe_add_column('ai_characters', 'spell_slot_3', 'INT COMMENT "3环法术位"');
CALL safe_add_column('ai_characters', 'spell_slot_4', 'INT COMMENT "4环法术位"');
CALL safe_add_column('ai_characters', 'spell_slot_5', 'INT COMMENT "5环法术位"');
CALL safe_add_column('ai_characters', 'spell_slot_6', 'INT COMMENT "6环法术位"');
CALL safe_add_column('ai_characters', 'spell_slot_7', 'INT COMMENT "7环法术位"');
CALL safe_add_column('ai_characters', 'spell_slot_8', 'INT COMMENT "8环法术位"');
CALL safe_add_column('ai_characters', 'spell_slot_9', 'INT COMMENT "9环法术位"');
CALL safe_add_column('ai_characters', 'weapon_two_handed', 'VARCHAR(200) COMMENT "双手武器"');
CALL safe_add_column('ai_characters', 'equip_wrist', 'VARCHAR(200) COMMENT "护腕"');
CALL safe_add_column('ai_characters', 'attuned_items', 'INT DEFAULT 0 COMMENT "已同调奇物数量"');
CALL safe_add_column('ai_characters', 'max_attuned', 'INT DEFAULT 3 COMMENT "最大同调数"');
CALL safe_add_column('ai_characters', 'class_features', 'TEXT COMMENT "职业特性(JSON)"');
CALL safe_add_column('ai_characters', 'race_features', 'TEXT COMMENT "种族特性(JSON)"');
CALL safe_add_column('ai_characters', 'background_features', 'TEXT COMMENT "背景特性"');
CALL safe_add_column('ai_characters', 'background_languages', 'VARCHAR(500) COMMENT "背景语言"');
CALL safe_add_column('ai_characters', 'personality_trait', 'TEXT COMMENT "性格特质"');
CALL safe_add_column('ai_characters', 'ideal', 'TEXT COMMENT "理想"');
CALL safe_add_column('ai_characters', 'bond', 'TEXT COMMENT "牵绊"');
CALL safe_add_column('ai_characters', 'flaw', 'TEXT COMMENT "缺点"');

-- 清理存储过程
DROP PROCEDURE IF EXISTS safe_add_column;

-- 完成
SELECT 'Migration completed successfully' AS status;
