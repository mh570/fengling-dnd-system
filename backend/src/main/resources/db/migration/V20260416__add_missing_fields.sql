-- 为 ai_characters 表添加前端表单中缺失的字段
-- 执行时间: 2026-04-16

-- AI模型偏好
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS preferred_model VARCHAR(50);

-- 为 dnd_characters 表删除 beauty 和 physique（如果存在数据请先备份）
-- ALTER TABLE dnd_characters DROP COLUMN IF EXISTS beauty;
-- ALTER TABLE dnd_characters DROP COLUMN IF EXISTS physique;
