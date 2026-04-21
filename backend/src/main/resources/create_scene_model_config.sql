-- 创建场景模型配置表
CREATE TABLE IF NOT EXISTS scene_model_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    scene_type VARCHAR(50) NOT NULL UNIQUE,
    scene_name VARCHAR(100),
    scene_description VARCHAR(500),
    provider_key VARCHAR(50) NOT NULL,
    model_name VARCHAR(100),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT NULL,
    created_by VARCHAR(50),
    updated_by VARCHAR(50)
);

-- 插入默认配置
INSERT INTO scene_model_config (scene_type, scene_name, scene_description, provider_key, model_name, is_active, sort_order) VALUES
('EMOTIONAL', '情感对话', '普通情感角色对话场景', 'qwen', '通义千问', TRUE, 1),
('ROMANCE', '浪漫场景', '恋人/暧昧角色对话场景', 'ollama-local', 'qwen2.5-1.5b-sex', TRUE, 2),
('ADULT', '成人场景', '成人内容对话场景', 'ollama-local', 'qwen2.5-1.5b-sex', TRUE, 3),
('DND', 'DND冒险', 'DND角色扮演场景', 'qwen', '通义千问', TRUE, 4),
('DM', 'DM模式', '地下城主模式', 'qwen', '通义千问', TRUE, 5),
('NORMAL', '普通对话', '普通AI对话场景', 'qwen', '通义千问', TRUE, 6),
('DEFAULT', '默认', '默认场景回退', 'qwen', '通义千问', TRUE, 99)
ON DUPLICATE KEY UPDATE 
    scene_name = VALUES(scene_name),
    provider_key = VALUES(provider_key),
    is_active = VALUES(is_active);
