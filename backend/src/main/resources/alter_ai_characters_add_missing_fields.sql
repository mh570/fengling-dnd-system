-- 为 ai_characters 表添加前端表单中缺失的字段
-- 执行时间: 2026-04-16

-- 外貌描述相关
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS body_feature VARCHAR(255);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS eye_detail VARCHAR(255);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS hair_detail VARCHAR(255);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS outfit_color VARCHAR(100);

-- 性格相关
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS speaking_habit VARCHAR(255);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS tone_of_voice VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS language_style VARCHAR(255);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS favorite_food VARCHAR(255);

-- D&D 背景人格特质
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS personality_trait TEXT;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS ideal TEXT;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS bond TEXT;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS flaw TEXT;

-- 装备相关
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_leg_accessory VARCHAR(255);

-- AI模型偏好
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS preferred_model VARCHAR(50);

-- 为 dnd_characters 表删除 beauty 和 physique，保留 exhibitionism 和 xenophilia
-- 注意：删除字段前请确认数据已备份或不再需要
-- ALTER TABLE dnd_characters DROP COLUMN IF EXISTS beauty;
-- ALTER TABLE dnd_characters DROP COLUMN IF EXISTS physique;
