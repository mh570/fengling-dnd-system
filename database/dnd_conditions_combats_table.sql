-- =====================================================
-- DND 条件状态和战斗系统数据库表
-- 执行前请先确保已创建 dnd_sessions 和 dnd_characters 表
-- =====================================================

-- 条件状态表
CREATE TABLE IF NOT EXISTS `dnd_conditions` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `session_id` VARCHAR(50) NOT NULL COMMENT '所属会话ID',
    `character_id` VARCHAR(50) NOT NULL COMMENT '角色ID',
    `character_name` VARCHAR(100) DEFAULT NULL COMMENT '角色名称',
    `condition_type` VARCHAR(50) NOT NULL COMMENT '状态类型',
    `condition_name` VARCHAR(100) NOT NULL COMMENT '状态名称(中文)',
    `source_name` VARCHAR(100) DEFAULT NULL COMMENT '状态来源名称',
    `source_character_id` VARCHAR(50) DEFAULT NULL COMMENT '来源角色ID',
    `duration_rounds` INT DEFAULT -1 COMMENT '持续轮数(-1表示永久)',
    `remaining_rounds` INT DEFAULT NULL COMMENT '剩余轮数',
    `level` INT DEFAULT 1 COMMENT '状态等级/层数',
    `description` VARCHAR(500) DEFAULT NULL COMMENT '状态描述',
    `effects` TEXT DEFAULT NULL COMMENT '额外效果参数(JSON)',
    `tags` VARCHAR(200) DEFAULT NULL COMMENT '状态标签',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX `idx_session_character` (`session_id`, `character_id`),
    INDEX `idx_condition_type` (`condition_type`),
    INDEX `idx_remaining_rounds` (`remaining_rounds`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DND角色状态效果表';

-- 战斗会话表
CREATE TABLE IF NOT EXISTS `dnd_combats` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `session_id` VARCHAR(50) NOT NULL COMMENT '所属会话ID(唯一)',
    `combat_name` VARCHAR(200) DEFAULT NULL COMMENT '战斗名称',
    `status` VARCHAR(20) NOT NULL DEFAULT 'INACTIVE' COMMENT '战斗状态: INACTIVE/ACTIVE/PAUSED/ENDED',
    `current_round` INT DEFAULT 0 COMMENT '当前回合数',
    `current_turn_index` INT DEFAULT 0 COMMENT '当前行动者索引',
    `initiative_order` TEXT DEFAULT NULL COMMENT '先攻顺序JSON',
    `combat_type` VARCHAR(50) DEFAULT 'NORMAL' COMMENT '战斗类型: NORMAL/AMBUSH/BOSS',
    `difficulty` VARCHAR(20) DEFAULT NULL COMMENT '难度: EASY/MEDIUM/HARD/DEADLY',
    `description` TEXT DEFAULT NULL COMMENT '战斗描述',
    `variants` VARCHAR(500) DEFAULT NULL COMMENT '战斗变体规则',
    `started_at` DATETIME DEFAULT NULL COMMENT '开始时间',
    `ended_at` DATETIME DEFAULT NULL COMMENT '结束时间',
    `downed_record` TEXT DEFAULT NULL COMMENT '重伤/死亡记录',
    `total_rolls` INT DEFAULT 0 COMMENT '总投掷次数',
    `total_damage` INT DEFAULT 0 COMMENT '总伤害量',
    `created_by` VARCHAR(50) NOT NULL COMMENT '创建者',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE INDEX `idx_session_id` (`session_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_current_round` (`current_round`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DND战斗会话表';

-- =====================================================
-- 预设状态类型参考:
-- =====================================================
-- 伤害类: POISONED(中毒), DISEASED(染病), BURNING(燃烧)
-- 控制类: PARALYZED(麻痹), PETRIFIED(石化), STUNNED(眩晕),
--         INCAPACITATED(无力化), CHARMED(魅惑), FRIGHTENED(恐惧)
-- 感知类: BLINDED(目盲), DEAFENED(耳聋), UNCONSCIOUS(昏迷)
-- 移动类: PRONE(倒地), RESTRAINED(束缚), GRAPPLED(擒抱),
--         EXHAUSTION(力竭1-6级), INVISIBLE(隐形), FLYING(飞行)
-- 魔法类: CONCENTRATION(专注)
-- 特殊类: BLESSED(祝福), CURSED(诅咒), HASTED(加速), SLOWED(减速),
--         INSPIRATION(灵感), RAGING(狂暴)
-- =====================================================
