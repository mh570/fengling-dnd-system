-- D&D 角色技能和法术字段升级
-- 添加熟练技能和已知法术字段

ALTER TABLE dnd_characters
ADD COLUMN IF NOT EXISTS proficient_skills TEXT COMMENT '熟练技能ID列表（逗号分隔）' AFTER skills,
ADD COLUMN IF NOT EXISTS known_spells TEXT COMMENT '已知法术ID列表（JSON数组格式）' AFTER proficient_skills;

-- 更新示例：将现有角色设置为拥有一些默认技能
-- UPDATE dnd_characters SET proficient_skills = 'ATHLETICS,PERCEPTION' WHERE type != 'DM';
