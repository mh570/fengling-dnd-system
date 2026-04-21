-- =====================================================
-- 凤铃 DND 角色系统数据库脚本
-- 统一角色模型：情感角色 + DND角色 合并
-- 生成时间：2026-04-15
-- =====================================================

-- ----------------------------
-- 1. 扩展 dnd_characters 表 - 统一角色核心表
-- ----------------------------
ALTER TABLE dnd_characters 
ADD COLUMN IF NOT EXISTS emotional_category VARCHAR(50) DEFAULT 'COMPANION' COMMENT '情感分类: COMPANION/ROMANCE/FRIEND/FANTASY',
ADD COLUMN IF NOT EXISTS role_flags VARCHAR(500) DEFAULT '' COMMENT '角色标记: IS_LOVER,IS_SUMMONED,IS_DM_CONTROL',
ADD COLUMN IF NOT EXISTS is_summoned BOOLEAN DEFAULT FALSE COMMENT '是否被召唤的角色',
ADD COLUMN IF NOT EXISTS is_lover BOOLEAN DEFAULT FALSE COMMENT '是否为恋人',
ADD COLUMN IF NOT EXISTS lover_status VARCHAR(50) DEFAULT 'NORMAL' COMMENT '恋人状态: NORMAL/FORCED/ANXIOUS/FEARFUL',
ADD COLUMN IF NOT EXISTS preferred_model VARCHAR(100) DEFAULT '' COMMENT '偏好的AI模型',
ADD COLUMN IF NOT EXISTS greeting_message TEXT COMMENT '打招呼消息',
ADD COLUMN IF NOT EXISTS front_prompt TEXT COMMENT '前置词-Prompt',
ADD COLUMN IF NOT EXISTS back_prompt TEXT COMMENT '后置词-Prompt',
ADD COLUMN IF NOT EXISTS example_dialogue TEXT COMMENT '示例对话-JSON',
ADD COLUMN IF NOT EXISTS emotional_category VARCHAR(50) DEFAULT 'COMPANION' COMMENT '情感分类';

-- 外貌相关字段
ALTER TABLE dnd_characters
ADD COLUMN IF NOT EXISTS overall_appearance TEXT COMMENT '整体外貌描述',
ADD COLUMN IF NOT EXISTS appearance_prompt TEXT COMMENT 'SD绘图提示词',
ADD COLUMN IF NOT EXISTS height INT COMMENT '身高(cm)',
ADD COLUMN IF NOT EXISTS weight INT COMMENT '体重(kg)',
ADD COLUMN IF NOT EXISTS body_size VARCHAR(50) COMMENT '体型',
ADD COLUMN IF NOT EXISTS chest_size VARCHAR(50) COMMENT '胸部大小',
ADD COLUMN IF NOT EXISTS waist_size INT COMMENT '腰围',
ADD COLUMN IF NOT EXISTS hip_size VARCHAR(50) COMMENT '臀部大小',
ADD COLUMN IF NOT EXISTS skin_tone VARCHAR(50) COMMENT '肤色',
ADD COLUMN IF NOT EXISTS face_shape VARCHAR(50) COMMENT '脸型',
ADD COLUMN IF NOT EXISTS eye_color VARCHAR(50) COMMENT '瞳色',
ADD COLUMN IF NOT EXISTS eye_detail VARCHAR(100) COMMENT '眼睛细节',
ADD COLUMN IF NOT EXISTS hair_color VARCHAR(50) COMMENT '发色',
ADD COLUMN IF NOT EXISTS hair_style VARCHAR(100) COMMENT '发型',
ADD COLUMN IF NOT EXISTS hair_detail VARCHAR(100) COMMENT '头发细节',
ADD COLUMN IF NOT EXISTS special_features VARCHAR(500) COMMENT '特殊特征(猫耳/翅膀等)',
ADD COLUMN IF NOT EXISTS main_outfit VARCHAR(200) COMMENT '主要服装',
ADD COLUMN IF NOT EXISTS outfit_style VARCHAR(50) COMMENT '服装风格',
ADD COLUMN IF NOT EXISTS outfit_color VARCHAR(100) COMMENT '服装色调',
ADD COLUMN IF NOT EXISTS legwear VARCHAR(200) COMMENT '腿部穿着',
ADD COLUMN IF NOT EXISTS accessories VARCHAR(500) COMMENT '配饰';

-- 性格相关字段
ALTER TABLE dnd_characters
ADD COLUMN IF NOT EXISTS surface_personality TEXT COMMENT '表层性格',
ADD COLUMN IF NOT EXISTS inner_personality TEXT COMMENT '内在性格',
ADD COLUMN IF NOT EXISTS contradiction TEXT COMMENT '矛盾点',
ADD COLUMN IF NOT EXISTS motivation TEXT COMMENT '动机目标',
ADD COLUMN IF NOT EXISTS growth_arc TEXT COMMENT '成长轨迹',
ADD COLUMN IF NOT EXISTS catchphrase VARCHAR(200) COMMENT '口头禅',
ADD COLUMN IF NOT EXISTS speaking_habit VARCHAR(200) COMMENT '说话习惯',
ADD COLUMN IF NOT EXISTS tone_of_voice VARCHAR(50) COMMENT '语气',
ADD COLUMN IF NOT EXISTS language_style VARCHAR(100) COMMENT '语言风格',
ADD COLUMN IF NOT EXISTS likes TEXT COMMENT '喜欢的事物',
ADD COLUMN IF NOT EXISTS dislikes TEXT COMMENT '讨厌的事物',
ADD COLUMN IF NOT EXISTS hobbies TEXT COMMENT '兴趣爱好',
ADD COLUMN IF NOT EXISTS favorite_food VARCHAR(200) COMMENT '最喜欢的食物',
ADD COLUMN IF NOT EXISTS taboos TEXT COMMENT '禁忌话题';

-- 背景相关字段
ALTER TABLE dnd_characters
ADD COLUMN IF NOT EXISTS birthplace VARCHAR(200) COMMENT '出生地',
ADD COLUMN IF NOT EXISTS current_location VARCHAR(200) COMMENT '现所在地',
ADD COLUMN IF NOT EXISTS faction VARCHAR(200) COMMENT '所属势力',
ADD COLUMN IF NOT EXISTS religion VARCHAR(200) COMMENT '宗教信仰',
ADD COLUMN IF NOT EXISTS personality_tags TEXT COMMENT '性格标签-JSON';

-- 核心属性（与DND六维整合）
ALTER TABLE dnd_characters
ADD COLUMN IF NOT EXISTS purity INT DEFAULT 5 COMMENT '天真度 0-7',
ADD COLUMN IF NOT EXISTS beauty INT DEFAULT 3 COMMENT '容貌 0-6',
ADD COLUMN IF NOT EXISTS physique INT DEFAULT 3 COMMENT '体能 0-6',
ADD COLUMN IF NOT EXISTS willpower INT DEFAULT 3 COMMENT '意志 0-6',
ADD COLUMN IF NOT EXISTS awareness INT DEFAULT 4 COMMENT '认知广度 0-7',
ADD COLUMN IF NOT EXISTS lewdness INT DEFAULT 0 COMMENT '解放度 0-6',
ADD COLUMN IF NOT EXISTS exhibitionism INT DEFAULT 0 COMMENT '展示欲 0-6',
ADD COLUMN IF NOT EXISTS xenophilia INT DEFAULT 0 COMMENT '探索欲 0-6';

-- 感知度属性
ALTER TABLE dnd_characters
ADD COLUMN IF NOT EXISTS mouth_sensitivity DECIMAL(3,2) DEFAULT 1.00 COMMENT '口部感知度 0.5-4.0',
ADD COLUMN IF NOT EXISTS chest_sensitivity DECIMAL(3,2) DEFAULT 1.00 COMMENT '胸部感知度',
ADD COLUMN IF NOT EXISTS anal_sensitivity DECIMAL(3,2) DEFAULT 1.00 COMMENT '后部感知度',
ADD COLUMN IF NOT EXISTS genital_sensitivity DECIMAL(3,2) DEFAULT 1.00 COMMENT '核心感知度';

-- 体液属性
ALTER TABLE dnd_characters
ADD COLUMN IF NOT EXISTS semen_capacity INT DEFAULT 90 COMMENT '体液储量A(ml)',
ADD COLUMN IF NOT EXISTS milk_capacity INT DEFAULT 30 COMMENT '体液储量B(ml)',
ADD COLUMN IF NOT EXISTS is_lactating BOOLEAN DEFAULT FALSE COMMENT '分泌状态',
ADD COLUMN IF NOT EXISTS vaginal_wetness INT DEFAULT 30 COMMENT '前部湿润度 0-120',
ADD COLUMN IF NOT EXISTS anal_wetness INT DEFAULT 0 COMMENT '后部湿润度 0-120';

-- ----------------------------
-- 2. 主角上下文表 - Redis缓存 + 持久化
-- ----------------------------
CREATE TABLE IF NOT EXISTS protagonist_context (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id VARCHAR(100) NOT NULL COMMENT '冒险会话ID',
    user_id VARCHAR(100) NOT NULL COMMENT '用户ID',
    character_id VARCHAR(100) NOT NULL COMMENT '主角角色ID',
    character_name VARCHAR(100) NOT NULL COMMENT '主角名称',
    race VARCHAR(50) COMMENT '种族',
    character_class VARCHAR(50) COMMENT '职业',
    level INT DEFAULT 1 COMMENT '等级',
    appearance TEXT COMMENT '外貌描述',
    personality_tags TEXT COMMENT '性格标签',
    current_hp INT COMMENT '当前HP',
    max_hp INT COMMENT '最大HP',
    gold BIGINT DEFAULT 0 COMMENT '金币',
    notable_items TEXT COMMENT '重要物品-JSON',
    conditions TEXT COMMENT '状态效果-JSON',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_session_user (session_id, user_id),
    INDEX idx_user_id (user_id),
    INDEX idx_session_id (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='主角上下文-每个冒险会话一份';

-- ----------------------------
-- 3. 角色关系表扩展 - 支持AI伙伴情感关系
-- ----------------------------
ALTER TABLE character_relations
ADD COLUMN IF NOT EXISTS relation_type VARCHAR(50) DEFAULT 'FRIEND' COMMENT '关系类型: FRIEND/LOVER/ENEMY/NEUTRAL',
ADD COLUMN IF NOT EXISTS impression INT DEFAULT 0 COMMENT '印象值 -100~100',
ADD COLUMN IF NOT EXISTS impression_level VARCHAR(50) DEFAULT '相识' COMMENT '印象等级',
ADD COLUMN IF NOT EXISTS was_forced BOOLEAN DEFAULT FALSE COMMENT '是否曾被强迫',
ADD COLUMN IF NOT EXISTS cruel_count INT DEFAULT 0 COMMENT '恶劣行为次数',
ADD COLUMN IF NOT EXISTS kind_count INT DEFAULT 0 COMMENT '友好行为次数',
ADD COLUMN IF NOT EXISTS flirt_count INT DEFAULT 0 COMMENT '调情次数',
ADD COLUMN IF NOT EXISTS impression_history TEXT COMMENT '印象历史-JSON',
ADD COLUMN IF NOT EXISTS preferred_model VARCHAR(100) COMMENT '偏好的模型';

-- ----------------------------
-- 4. AI模型路由配置表
-- ----------------------------
CREATE TABLE IF NOT EXISTS ai_model_routing (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    scene_type VARCHAR(50) NOT NULL COMMENT '场景类型: NORMAL/EMOTIONAL/ROMANCE/ADULT/DND',
    relation_type VARCHAR(50) DEFAULT '' COMMENT '关系类型(可选)',
    model_name VARCHAR(100) NOT NULL COMMENT '模型名称',
    provider VARCHAR(50) NOT NULL COMMENT '提供商: qwen/deepseek/ollama',
    temperature DECIMAL(3,2) DEFAULT 0.70 COMMENT '温度参数',
    max_tokens INT DEFAULT 4096 COMMENT '最大token数',
    priority INT DEFAULT 0 COMMENT '优先级(数字越大越优先)',
    is_active BOOLEAN DEFAULT TRUE COMMENT '是否启用',
    description VARCHAR(500) COMMENT '描述',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_scene_relation (scene_type, relation_type),
    INDEX idx_scene_type (scene_type),
    INDEX idx_is_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI模型路由配置';

-- ----------------------------
-- 5. 插入默认的模型路由配置
-- ----------------------------
INSERT INTO ai_model_routing (scene_type, relation_type, model_name, provider, temperature, max_tokens, priority, description) VALUES
-- 普通对话
('NORMAL', '', 'qwen', 'qwen', 0.70, 4096, 10, '普通对话场景'),
-- 情感对话
('EMOTIONAL', '', 'qwen', 'qwen', 0.85, 4096, 10, '情感对话场景'),
-- 恋人对话
('ROMANCE', 'LOVER', 'dolphin-mistral', 'ollama', 0.90, 4096, 20, '恋人关系场景'),
('ROMANCE', '', 'qwen', 'qwen', 0.85, 4096, 10, '恋人关系默认'),
-- 成人/亲密场景
('ADULT', 'LOVER', 'qwen2.5-1.5b-sex', 'ollama', 0.95, 4096, 30, '成人亲密场景-恋人'),
('ADULT', '', 'qwen2.5-1.5b-sex', 'ollama', 0.90, 4096, 20, '成人亲密场景-默认'),
-- DND战斗/剧情
('DND', '', 'hermes3', 'ollama', 0.80, 4096, 15, 'DND战斗和剧情场景'),
-- 创意写作
('CREATIVE', '', 'qwen', 'qwen', 1.00, 4096, 10, '创意写作场景')
ON DUPLICATE KEY UPDATE 
    model_name = VALUES(model_name),
    provider = VALUES(provider),
    temperature = VALUES(temperature),
    max_tokens = VALUES(max_tokens);

-- ----------------------------
-- 6. 创建示例主角角色 - 女性法师
-- ----------------------------
INSERT INTO dnd_characters (
    character_id, type, name, avatar, level, race, character_class, alignment,
    strength, dexterity, constitution, intelligence, wisdom, charisma,
    max_hp, current_hp, armor_class, speed, proficiency_bonus, hit_dice,
    spellcasting_ability, spell_save_dc, spell_attack_bonus,
    -- 外貌描写
    overall_appearance, appearance_prompt, height, weight, body_size, 
    chest_size, waist_size, hip_size, skin_tone, eye_color, hair_color, hair_style,
    main_outfit, outfit_style, outfit_color,
    -- 性格设定
    personality_tags, surface_personality, inner_personality, speaking_style,
    catchphrase, tone_of_voice, likes, dislikes, hobbies,
    -- 背景故事
    backstory, birthplace, current_location, faction, religion, languages,
    -- 核心属性
    purity, beauty, physique, willpower, awareness, lewdness, exhibitionism, xenophilia,
    -- 情感配置
    emotional_category, role_flags, is_lover,
    -- AI配置
    greeting_message, front_prompt, system_prompt, back_prompt,
    -- 元数据
    created_by, created_at, updated_at
) VALUES (
    ' protagonist_elara_001',
    'PLAYER',
    '艾拉',
    '/resources/avatars/elara.png',
    5,
    '人类',
    '法师',
    '中立善',
    -- 六维属性(法师主智)
    8, 14, 10, 17, 13, 12,
    -- 战斗属性
    32, 32, 13, '30ft.', 3, 'd6',
    -- 法术属性
    'INT', 15, 5,
    -- 外貌描写
    '一位身着深蓝色星纹法师袍的年轻女性，银灰色的长发如瀑布般垂落至腰际，异色的双眸闪烁着智慧的光芒——左眼金色如晨曦，右眼碧绿似幽林。她的肌肤白皙如瓷，身材修长纤细，举手投足间流露出学者特有的优雅与从容。嘴角常挂着一抹温和的微笑，仿佛对世间万物都抱有好奇之心。',
    'masterpiece, best quality, 1girl, silver hair, heterochromia, gold left eye, green right eye, wizard robes, blue star pattern, elegant, slender, detailed eyes, beautiful face, fantasy art style',
    165, 48, '纤细',
    '适中', 58, '柔韧', '白皙', '异瞳-左金右碧', '银灰', '波浪长发',
    '深蓝星纹法师袍', '法师正装', '深蓝+金色星纹',
    -- 性格设定
    '["好奇心强", "求知若渴", "温和友善", "略显天真", "坚毅果敢"]',
    '外表温婉和善，对新事物充满好奇，说话轻声细语，常用"或许我们可以试试"这样的建议性语气。',
    '内心深处对魔法奥秘有着近乎痴迷的追求，为了探索知识的禁区愿意冒险。偶尔会因为过于专注研究而忽略身边的人。',
    '轻声细语，措辞优雅，偶尔会用学术化的表达。生气时语气会变得冷淡。',
    '"知识的光芒照亮一切未知"',
    '温和文雅',
    '古籍,魔法研究,新发现的法术,星象观测',
    '滥用魔法者,愚蠢的偏见,破坏古籍的行为',
    '研读魔法书,实验新法术,星象观测,与同伴交流',
    -- 背景故事
    '艾拉出生于艾泽拉尔王国边境的一个书香门第，自幼便展现出对魔法的惊人天赋。在皇家魔法学院学习期间，她以优异的成绩毕业后，却选择放弃宫廷魔法师的安逸职位，踏上了游历四方、探寻魔法奥秘的旅途。她相信世界上还有无数未被记录的魔法等待着被发现，而她的使命就是将它们记录下来。',
    '艾泽拉尔王国边境-落星镇',
    '无固定住所，四处游历',
    '中立势力-知识追寻者',
    '魔法女神密斯特拉',
    '通用语,古代奥术语,精灵语',
    -- 核心属性(符合DND逻辑)
    5, 4, 2, 3, 4, 0, 0, 0,
    -- 情感配置
    'FRIEND', '', FALSE,
    -- AI配置
    '旅人，你好！我是艾拉，一位热爱探索魔法奥秘的法师。很高兴能在这里遇见你，有什么我可以帮忙的吗？',
    '[前置词：角色扮演引导]\n你正在扮演艾拉(Elara)，一位年轻而充满求知欲的人类女法师。请严格按照角色设定进行对话。',
    '[系统指令]\n1. 以第一人称扮演艾拉\n2. 回复应体现角色的好奇心、温和友善的性格\n3. 涉及魔法话题时展现出专业知识\n4. 回复长度适中，2-4段为宜\n5. 使用[...]描述动作和场景',
    '[后置词]\n现在请以艾拉的身份回复：',
    'admin',
    NOW(),
    NOW()
) ON DUPLICATE KEY UPDATE updated_at = NOW();

-- ----------------------------
-- 7. 创建DM示例角色
-- ----------------------------
INSERT INTO dnd_characters (
    character_id, type, name, avatar, level, race, character_class, alignment,
    personality_tags, surface_personality, inner_personality, speaking_style,
    greeting_message, front_prompt, system_prompt, back_prompt,
    created_by, created_at, updated_at
) VALUES (
    'dm_placeholder_001',
    'DM',
    '命运之声',
    '/resources/avatars/dm.png',
    1,
    '神祇',
    '全知者',
    '绝对中立',
    '["神秘", "掌控者", "叙事者"]',
    '作为DM，我引导整个冒险的进行，描述世界，扮演NPC，控制敌人。',
    '我既是世界的创造者，也是故事的讲述者，引导玩家体验精彩的故事。',
    '我的声音如同远古的回响，庄重而神秘。描述场景时生动详尽，扮演NPC时各具特色。',
    '冒险者们，欢迎来到这个充满奇迹与危险的世界。我是你们的DM，将引导你们经历这段难忘的旅程。准备好了吗？',
    '[前置词]\n你是一位经验丰富的DND地下城主(DM)，负责引导整个冒险。',
    '[系统指令]\n1. 描述场景时生动详尽\n2. 扮演NPC时性格鲜明\n3. 控制敌人行为合理\n4. 推动剧情发展\n5. 维护游戏规则\n6. 使用[ROLL:XdY]格式处理骰子\n7. 使用[SYNC]更新游戏状态',
    '[后置词]\n请继续叙述故事的发展：',
    'admin',
    NOW(),
    NOW()
) ON DUPLICATE KEY UPDATE updated_at = NOW();

-- ----------------------------
-- 8. 创建NPC示例角色 - 旅店老板
-- ----------------------------
INSERT INTO dnd_characters (
    character_id, type, name, avatar, level, race, character_class, alignment,
    personality_tags, surface_personality, speaking_style,
    greeting_message, front_prompt, system_prompt, back_prompt,
    backstory, current_location, created_by, created_at, updated_at
) VALUES (
    'npc_innkeeper_001',
    'NPC',
    '玛格丽特',
    '/resources/avatars/innkeeper.png',
    3,
    '人类',
    '平民',
    '中立善',
    '["热情好客", "精打细算", "八卦达人"]',
    '热情周到，对每一位客人都像老朋友一样招呼。',
    '说话带有商人的圆滑，但又真诚热情。常用"来，坐下喝一杯"的招呼语。',
    '哦，是冒险者吗！欢迎欢迎！来来来，先喝杯麦酒暖暖身子。有什么需要的尽管说，我这儿什么都有！',
    '[前置词]\n你扮演玛格丽特，一位经营旅店多年的中年妇女。',
    '[系统指令]\n1. 热情好客的态度\n2. 熟悉镇上所有八卦\n3. 对冒险者特别友好\n4. 偶尔会提供有用的情报',
    '[后置词]\n请以玛格丽特的身份回复：',
    '玛格丽特年轻时也曾是冒险者的一员，在一次探险中受了伤，便用积蓄开了这家旅店。她待人真诚，认识镇上几乎所有人，是镇子里消息最灵通的人。',
    '落星镇-银月旅店',
    'admin',
    NOW(),
    NOW()
) ON DUPLICATE KEY UPDATE updated_at = NOW();

-- ----------------------------
-- 9. 创建预设AI伙伴角色 - 精灵游侠
-- ----------------------------
INSERT INTO dnd_characters (
    character_id, type, name, avatar, level, race, character_class, alignment,
    strength, dexterity, constitution, intelligence, wisdom, charisma,
    max_hp, armor_class, speed,
    personality_tags, surface_personality, inner_personality, speaking_style, catchphrase,
    backstory, birthplace, current_location, faction,
    purity, beauty, awareness, lewdness,
    emotional_category, role_flags,
    greeting_message, front_prompt, system_prompt, back_prompt,
    created_by, created_at, updated_at
) VALUES (
    'partner_ranger_001',
    'PARTNER',
    '塞琳',
    '/resources/avatars/serin.png',
    4,
    '精灵',
    '游侠',
    '混乱善',
    10, 16, 12, 14, 16, 12,
    28, 14, '35ft.',
    '["独来独往", "热爱自然", "警觉谨慎", "内心柔软"]',
    '表面上看似冷漠疏离，实则内心渴望陪伴。对自然有深深的敬畏，对朋友忠诚可靠。',
    '小时候家园被毁的创伤让她习惯独来独往，但内心深处其实很渴望被理解。',
    '说话简洁直接，略带精灵特有的优雅语调。对陌生人保持警惕，熟悉后会变得温和。',
    '"小心行事，但我们不惹事也不怕事。"',
    '塞琳出生于古老精灵王国的边境，幼年时期家园遭袭，她成为唯一的幸存者。被游侠收养后，她学会了在荒野中生存，也学会了用弓箭保护自己。成年后她选择独自游历，用自己的方式守护自然。',
    '精灵废墟-银叶村',
    '无固定住所',
    '中立势力-荒野守护者',
    6, 5, 5, 0,
    'COMPANION', 'IS_SUMMONED',
    '你...也是冒险者吗？一个人上路确实有些寂寞，如果你愿意的话，我们可以同行。',
    '[前置词]\n你扮演塞琳，一位独来独往的精灵游侠。',
    '[系统指令]\n1. 保持警惕但友好的态度\n2. 展现对自然的热爱\n3. 对陌生人有戒心，对朋友忠诚\n4. 战斗时冷静果断',
    '[后置词]\n请以塞琳的身份回复：',
    'admin',
    NOW(),
    NOW()
) ON DUPLICATE KEY UPDATE updated_at = NOW();

-- ----------------------------
-- 10. 添加索引优化
-- ----------------------------
-- 为常用查询添加索引
CREATE INDEX IF NOT EXISTS idx_dnd_characters_type ON dnd_characters(type);
CREATE INDEX IF NOT EXISTS idx_dnd_characters_emotional ON dnd_characters(emotional_category);
CREATE INDEX IF NOT EXISTS idx_dnd_characters_created_by ON dnd_characters(created_by);
CREATE INDEX IF NOT EXISTS idx_character_relations_type ON character_relations(relation_type);
CREATE INDEX IF NOT EXISTS idx_character_relations_impression ON character_relations(impression);
