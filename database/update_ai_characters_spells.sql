-- AI角色库法术字段升级
-- 添加已知法术字段到 ai_characters 表

ALTER TABLE ai_characters
ADD COLUMN IF NOT EXISTS known_spells TEXT COMMENT '已知法术ID列表（JSON数组格式）';

-- 说明：
-- known_spells 字段用于存储角色已知的法术列表
-- 格式：JSON数组，如 ["FIREBALL", "LIGHTNING_BOLT"]
-- 与 dnd_characters.known_spells 字段保持一致
