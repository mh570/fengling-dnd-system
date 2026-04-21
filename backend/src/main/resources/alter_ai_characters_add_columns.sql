-- ============================================================
-- ai_characters 表结构补全脚本（MySQL 8.0 兼容版）
-- 不使用 IF NOT EXISTS，用存储过程避免重复添加
-- 2026-04-16
-- ============================================================

-- 使用存储过程安全添加列
DROP PROCEDURE IF EXISTS add_column_if_missing;
DELIMITER //
CREATE PROCEDURE add_column_if_missing(
    IN tbl VARCHAR(100),
    IN col VARCHAR(100),
    IN col_def VARCHAR(500)
)
BEGIN
    SET @sql = (SELECT IF(
        NOT EXISTS(SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=tbl AND COLUMN_NAME=col),
        CONCAT('ALTER TABLE `', tbl, '` ADD COLUMN `', col, '` ', col_def),
        'SELECT 1'
    ));
    PREPARE stmt FROM @sql;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
END //
DELIMITER ;

-- 1. 基础信息字段
CALL add_column_if_missing('ai_characters', 'initial_relation', "VARCHAR(30) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'age', "VARCHAR(30) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'gender', "VARCHAR(10) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'occupation', "VARCHAR(100) DEFAULT NULL");

-- 2. 外貌描述字段
CALL add_column_if_missing('ai_characters', 'appearance_prompt', "TEXT DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'body_size', "VARCHAR(20) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'height', "VARCHAR(20) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'weight', "VARCHAR(20) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'chest_size', "VARCHAR(20) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'chest_cup', "VARCHAR(10) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'waist_size', "VARCHAR(20) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'hip_size', "VARCHAR(20) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'skin_tone', "VARCHAR(20) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'body_feature', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'face_shape', "VARCHAR(50) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'eye_color', "VARCHAR(100) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'eye_detail', "VARCHAR(100) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'hair_color', "VARCHAR(50) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'hair_style', "VARCHAR(100) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'hair_detail', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'special_features', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'main_outfit', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'outfit_style', "VARCHAR(30) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'outfit_color', "VARCHAR(100) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'legwear', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'accessories', "VARCHAR(255) DEFAULT NULL");

-- 3. 性格设定字段
CALL add_column_if_missing('ai_characters', 'personality_tags', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'inner_personality', "TEXT DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'contradiction', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'motivation', "TEXT DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'growth_arc', "TEXT DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'speaking_style', "VARCHAR(100) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'catchphrase', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'speaking_habit', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'tone_of_voice', "VARCHAR(30) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'language_style', "VARCHAR(100) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'likes', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'dislikes', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'hobbies', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'favorite_food', "VARCHAR(100) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'taboos', "VARCHAR(255) DEFAULT NULL");

-- 4. 背景故事字段
CALL add_column_if_missing('ai_characters', 'birthplace', "VARCHAR(100) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'current_location', "VARCHAR(100) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'faction', "VARCHAR(100) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'religion', "VARCHAR(100) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'exotic_languages', "VARCHAR(255) DEFAULT NULL");

-- 5. AI Prompt 字段
CALL add_column_if_missing('ai_characters', 'front_prompt', "TEXT DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'back_prompt', "TEXT DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'greeting_message', "TEXT DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'example_dialogue', "TEXT DEFAULT NULL");

-- 6. 装备字段
CALL add_column_if_missing('ai_characters', 'shield_type', "VARCHAR(50) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'shield_bonus', "INT DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_head', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_face', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_neck', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_shoulders', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_outer_torso', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_inner_torso', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_torso_armor', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_waist', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_legs', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_undergarments', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_socks', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_feet', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_ring_left', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_ring_right', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_hand_left', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_hand_right', "VARCHAR(255) DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_ac_bonus', "INT DEFAULT 0");
CALL add_column_if_missing('ai_characters', 'equip_saving_throw_bonus', "INT DEFAULT 0");
CALL add_column_if_missing('ai_characters', 'equip_resistances', "TEXT DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'equip_other_bonus', "INT DEFAULT 0");
CALL add_column_if_missing('ai_characters', 'equip_special_abilities', "TEXT DEFAULT NULL");

-- 7. 背包字段
CALL add_column_if_missing('ai_characters', 'silver', "BIGINT DEFAULT 0");
CALL add_column_if_missing('ai_characters', 'copper', "BIGINT DEFAULT 0");
CALL add_column_if_missing('ai_characters', 'gems', "BIGINT DEFAULT 0");
CALL add_column_if_missing('ai_characters', 'inventory_items', "TEXT DEFAULT NULL");

-- 8. DM 专属字段
CALL add_column_if_missing('ai_characters', 'world_setting', "TEXT DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'narrative_style', "TEXT DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'dice_rules', "TEXT DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'combat_flow', "TEXT DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'dm_conditions', "TEXT DEFAULT NULL");
CALL add_column_if_missing('ai_characters', 'dm_principles', "TEXT DEFAULT NULL");

-- 清理存储过程
DROP PROCEDURE IF EXISTS add_column_if_missing;

SELECT CONCAT('Migration complete. Total columns: ', COUNT(*)) AS result FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ai_characters';
