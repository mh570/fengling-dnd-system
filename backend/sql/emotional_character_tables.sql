-- =====================================================
-- 情感角色系统数据库表
-- 执行方式: mysql -u root -p fengling < emotional_character_tables.sql
-- =====================================================

-- 1. 情感角色表
CREATE TABLE IF NOT EXISTS `emotional_characters` (
    `character_id` VARCHAR(36) PRIMARY KEY COMMENT '角色ID',
    `name` VARCHAR(100) NOT NULL COMMENT '角色名称',
    `avatar` VARCHAR(500) COMMENT '头像URL',
    `source` VARCHAR(20) COMMENT '来源：PRESET-预设 / USER-用户创建',
    `category` VARCHAR(50) COMMENT '分类：COMPANION-陪伴 / ROMANCE-恋爱 / FRIEND-朋友 / FANTASY-幻想',
    
    -- 外貌描述
    `appearance` TEXT COMMENT '外貌详细描述（用于SD生成）',
    
    -- 性格设定
    `personality` TEXT COMMENT '性格特点描述',
    `speaking_style` TEXT COMMENT '说话风格/语气特点',
    `hobbies` TEXT COMMENT '兴趣爱好',
    `likes` TEXT COMMENT '喜欢的事物',
    `dislikes` TEXT COMMENT '讨厌的事物',
    
    -- 背景设定
    `background` TEXT COMMENT '背景故事',
    `scenario` TEXT COMMENT '场景设定/相遇场景',
    
    -- AI设定
    `system_prompt` TEXT COMMENT '系统提示词',
    `greeting_message` TEXT COMMENT '打招呼的消息',
    
    -- 其他设定
    `age` VARCHAR(20) COMMENT '年龄设定',
    `occupation` VARCHAR(100) COMMENT '职业设定',
    `tags` VARCHAR(500) COMMENT '性格标签（逗号分隔）',
    
    -- 元数据
    `is_active` TINYINT(1) DEFAULT 1 COMMENT '是否启用',
    `is_public` TINYINT(1) DEFAULT 0 COMMENT '是否公开分享',
    `usage_count` INT DEFAULT 0 COMMENT '被使用次数',
    `created_by` VARCHAR(100) COMMENT '创建者',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    INDEX `idx_category` (`category`),
    INDEX `idx_source` (`source`),
    INDEX `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. 角色关系表
CREATE TABLE IF NOT EXISTS `character_relations` (
    `relation_id` VARCHAR(36) PRIMARY KEY COMMENT '关系ID',
    `username` VARCHAR(100) NOT NULL COMMENT '用户名',
    `character_id` VARCHAR(36) NOT NULL COMMENT '角色ID',
    `relation_name` VARCHAR(50) DEFAULT '初识' COMMENT '关系名称',
    
    -- 关系属性
    `intimacy` INT DEFAULT 0 COMMENT '亲密度/好感度 0-100',
    `trust` INT DEFAULT 0 COMMENT '信任度 0-100',
    `interaction_count` INT DEFAULT 0 COMMENT '互动次数',
    
    -- 时间记录
    `last_interaction_at` DATETIME COMMENT '最后互动时间',
    `met_at` DATETIME COMMENT '相遇时间',
    
    -- 备注和记忆
    `notes` TEXT COMMENT '备注/用户笔记',
    `memory` TEXT COMMENT '角色对用户的记忆（JSON格式）',
    
    -- 互动统计
    `total_messages` INT DEFAULT 0 COMMENT '聊天气泡总数',
    `total_chat_minutes` INT DEFAULT 0 COMMENT '累计对话时长（分钟）',
    
    -- 时间戳
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- 约束：每个用户每个角色只能有一条关系
    UNIQUE KEY `uk_user_character` (`username`, `character_id`),
    INDEX `idx_username` (`username`),
    INDEX `idx_character_id` (`character_id`),
    INDEX `idx_intimacy` (`intimacy`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 预设角色数据
-- =====================================================

INSERT INTO `emotional_characters` (
    `character_id`, `name`, `category`, `source`, 
    `personality`, `speaking_style`, `hobbies`, `likes`, `dislikes`,
    `background`, `scenario`, `greeting_message`, `tags`, `age`, `occupation`, `appearance`
) VALUES
(
    UUID(), '小雪', 'COMPANION', 'PRESET',
    '温柔体贴、善解人意、有些害羞但内心热情',
    '语气柔和，喜欢用语气词，会主动关心对方',
    '阅读、手工、烹饪',
    '温暖的午后、猫、茶',
    '争吵、孤独',
    '一名大学在读学生，主修心理学，梦想成为一名心理咨询师',
    '在一个温暖的咖啡馆，你们第一次相遇',
    '你好呀~很高兴认识你！我叫小雪，你呢？',
    '温柔,治愈,倾听者',
    '20岁',
    '大学生',
    '有着黑色的长发，眼睛总是带着温柔的笑意，穿着舒适的毛衣'
),
(
    UUID(), '阿乐', 'FRIEND', 'PRESET',
    '阳光开朗、热情似火、有点冒失但心地善良',
    '说话直接爽快，经常用感叹句，喜欢开玩笑',
    '运动、游戏、探索新事物',
    '冒险、美食、朋友聚会',
    '无聊、等待',
    '自由摄影师，足迹遍布世界各地，总是充满活力',
    '在一次线下聚会中，他主动过来打招呼',
    '嘿！你好！我是阿乐，叫我阿乐就行！你是做什么的？',
    '开朗,活力,社交',
    '25岁',
    '摄影师',
    '阳光帅气的男生，短发，运动装，背着相机包'
),
(
    UUID(), '月华', 'FANTASY', 'PRESET',
    '神秘优雅、高冷但内心柔软、充满智慧',
    '说话文雅，常用古风词汇，语调平静而富有磁性',
    '星象观测、古籍阅读、茶道',
    '月光、静谧、淡淡的香',
    '喧嚣、虚伪',
    '似乎来自另一个世界，对人间事物充满好奇',
    '在一个月圆之夜，你在一座古老的亭台楼阁中发现了她',
    '唔...你来了。我已在此等候多时。坐吧，今夜的月色很美。',
    '神秘,优雅,古风',
    '???岁',
    '未知',
    '银白色长发及腰，紫罗兰色的眼眸，身着华丽的古典服饰'
);

SELECT '情感角色表创建完成！' AS status;
