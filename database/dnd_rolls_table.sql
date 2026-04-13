-- DND 骰子系统数据库表
-- 执行前请确保在正确的数据库中

-- 创建 dnd_rolls 表
CREATE TABLE IF NOT EXISTS `dnd_rolls` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `session_id` VARCHAR(64) NOT NULL COMMENT '会话ID',
    `character_id` VARCHAR(64) COMMENT '角色ID',
    `character_name` VARCHAR(100) COMMENT '角色名称',
    `username` VARCHAR(100) NOT NULL COMMENT '用户名',
    `expression` VARCHAR(100) NOT NULL COMMENT '骰子表达式，如 2d6+3',
    `total_result` INT COMMENT '最终结果',
    `roll_details` VARCHAR(500) COMMENT '详细投掷结果',
    `roll_type` VARCHAR(50) COMMENT '投掷类型: ATTACK, DAMAGE, SAVE, CHECK, INITIATIVE, SKILL, OTHER',
    `dnd_action` VARCHAR(200) COMMENT '动作名称',
    `modifier` INT COMMENT '调整值',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX `idx_session_id` (`session_id`),
    INDEX `idx_username` (`username`),
    INDEX `idx_character_id` (`character_id`),
    INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DND骰子投掷记录表';
