-- 关系系统扩展：印象值 + 恋人状态
-- 执行时间：2026-04-15

-- 添加关系类型字段
ALTER TABLE character_relations ADD COLUMN IF NOT EXISTS relation_type VARCHAR(20) DEFAULT 'FRIEND';

-- 添加恋人状态字段
ALTER TABLE character_relations ADD COLUMN IF NOT EXISTS lover_status VARCHAR(20) DEFAULT 'NORMAL';

-- 添加印象值字段
ALTER TABLE character_relations ADD COLUMN IF NOT EXISTS impression INT DEFAULT 0;

-- 添加印象等级字段
ALTER TABLE character_relations ADD COLUMN IF NOT EXISTS impression_level VARCHAR(20) DEFAULT '相识';

-- 添加是否曾被强迫升级标记
ALTER TABLE character_relations ADD COLUMN IF NOT EXISTS was_forced BOOLEAN DEFAULT FALSE;

-- 添加恶劣行为次数（循环斯德哥尔摩计数）
ALTER TABLE character_relations ADD COLUMN IF NOT EXISTS cruel_count INT DEFAULT 0;

-- 添加友好行为次数
ALTER TABLE character_relations ADD COLUMN IF NOT EXISTS kind_count INT DEFAULT 0;

-- 添加印象历史记录（JSON格式）
ALTER TABLE character_relations ADD COLUMN IF NOT EXISTS impression_history TEXT;

-- 更新现有记录：初始化印象值和印象等级
UPDATE character_relations
SET impression = 20,
    impression_level = CASE
        WHEN intimacy >= 80 THEN '挚友'
        WHEN intimacy >= 50 THEN '好友'
        WHEN intimacy >= 20 THEN '熟识'
        ELSE '相识'
    END
WHERE impression IS NULL OR impression = 0;

-- 更新关系名称
UPDATE character_relations
SET relation_name = impression_level
WHERE relation_name IS NULL OR relation_name = '初识';
