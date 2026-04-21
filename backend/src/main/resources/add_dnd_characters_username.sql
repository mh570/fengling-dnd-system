-- 添加 dnd_characters 表缺失的 username 列
-- MySQL 执行方式：

ALTER TABLE dnd_characters ADD COLUMN username VARCHAR(255);
