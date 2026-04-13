-- ============================================
-- DND跑团系统 - 数据库表结构完善
-- 包含：物品库、职业特性、种族特性、角色物品关联、同步日志
-- ============================================

-- 1. 物品数据库
CREATE TABLE IF NOT EXISTS dnd_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    item_id VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    type VARCHAR(50) NOT NULL COMMENT 'WEAPON/ARMOR/POTION/SCROLL/TOOL/WAND/GEAR/CURRENCY/OTHER',
    subtype VARCHAR(50) COMMENT '子类型',
    rarity VARCHAR(20) DEFAULT 'COMMON' COMMENT 'COMMON/UNCOMMON/RARE/VERY_RARE/LEGENDARY',
    weight DECIMAL(6,2) DEFAULT 0 COMMENT '重量（磅）',
    value INT DEFAULT 0 COMMENT '价格（铜币）',
    damage VARCHAR(20) COMMENT '伤害骰（如1d8）',
    damage_type VARCHAR(30) COMMENT '伤害类型：挥砍/穿刺/钝击/...',
    armor_class INT COMMENT '护甲值（护甲专用）',
    armor_type VARCHAR(20) COMMENT '护甲类型：LIGHT/MEDIUM/HEAVY/SHIELD',
    range VARCHAR(30) COMMENT '射程',
    long_range VARCHAR(30) COMMENT '长射程',
    properties TEXT COMMENT '属性JSON：重量/双手/灵活/...',
    description TEXT,
    requires_attunement BOOLEAN DEFAULT FALSE COMMENT '是否需要同调',
    source VARCHAR(30) DEFAULT 'PHB' COMMENT '来源：PHB/DMG/XGE/TCOE/CUSTOM',
    is_magical BOOLEAN DEFAULT FALSE COMMENT '是否魔法物品',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_type (type),
    INDEX idx_rarity (rarity),
    INDEX idx_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. 职业特性表
CREATE TABLE IF NOT EXISTS dnd_class_features (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    class_name VARCHAR(50) NOT NULL COMMENT '职业：Barbarian/Bard/Cleric/Druid/Fighter/Monk/Paladin/Ranger/Rogue/Sorcerer/Warlock/Wizard',
    level INT NOT NULL,
    feature_name VARCHAR(100) NOT NULL,
    feature_desc TEXT,
    is_spell BOOLEAN DEFAULT FALSE,
    spell_level INT COMMENT '法术等级（如果是法术）',
    spellcasting_type VARCHAR(20) COMMENT '施法类型：PREPARED/ATWILL/SPELLSLOT',
    prerequisites TEXT COMMENT '前置条件',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_class_level (class_name, level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. 种族特性表
CREATE TABLE IF NOT EXISTS dnd_races (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    race_name VARCHAR(50) NOT NULL,
    subrace_name VARCHAR(50),
    ability_bonus TEXT COMMENT '属性加成JSON：{"STR":+2,"CHA":+1}',
    size VARCHAR(20) DEFAULT 'MEDIUM',
    base_speed INT DEFAULT 30,
    speed_type VARCHAR(20) DEFAULT 'WALK' COMMENT 'WALK/FLY/SWIM/BURROW',
    traits TEXT COMMENT '种族特性JSON数组',
    languages TEXT COMMENT '语言列表',
    darkvision INT COMMENT '黑暗视野距离（尺）',
    weapon_proficiencies TEXT COMMENT '武器熟练JSON',
    armor_proficiencies TEXT COMMENT '护甲熟练JSON',
    tool_proficiencies TEXT COMMENT '工具熟练JSON',
    skill_proficiencies TEXT COMMENT '技能熟练JSON',
    description TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_race (race_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. 种族子特性表（用于存储每个种族特性的详细描述）
CREATE TABLE IF NOT EXISTS dnd_race_traits (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    race_name VARCHAR(50) NOT NULL,
    trait_name VARCHAR(100) NOT NULL,
    trait_desc TEXT,
    trait_type VARCHAR(50) COMMENT 'ABILITY_BONUS/SPEED/SENSE/LANGUAGE/RESISTANCE/IMMUNITY/OTHER',
    effect_json TEXT COMMENT '效果JSON',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_race_trait (race_name, trait_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 5. 角色物品关联表（背包）
CREATE TABLE IF NOT EXISTS dnd_character_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    character_id VARCHAR(50) NOT NULL,
    item_id VARCHAR(50) NOT NULL COMMENT '关联dnd_items.item_id',
    quantity INT DEFAULT 1,
    equipped BOOLEAN DEFAULT FALSE,
    equipped_slot VARCHAR(30) COMMENT '装备槽位：MAINHAND/OFFHAND/HEAD/CHEST/LEGS/FEET/ARMS/RING1/RING2',
    is_magical BOOLEAN DEFAULT FALSE,
    custom_name VARCHAR(100) COMMENT '自定义名称（魔法物品）',
    custom_properties TEXT COMMENT '自定义属性JSON',
    attuned BOOLEAN DEFAULT FALSE COMMENT '是否已同调',
    condition VARCHAR(50) COMMENT '物品状态：NORMAL/DAMAGED/BROKEN/RECHARGING',
    charges INT COMMENT '充能次数',
    max_charges INT COMMENT '最大充能',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_character (character_id),
    INDEX idx_equipped (character_id, equipped)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 6. 角色已获特性表
CREATE TABLE IF NOT EXISTS dnd_character_features (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    character_id VARCHAR(50) NOT NULL,
    feature_name VARCHAR(100) NOT NULL,
    feature_desc TEXT,
    feature_type VARCHAR(50) COMMENT 'CLASS_FEATURE/RACE_TRAIT/FEAT/ITEM_PROPERTY',
    source_class VARCHAR(50) COMMENT '来源职业',
    source_level INT COMMENT '来源等级',
    source_race VARCHAR(50) COMMENT '来源种族',
    source_item VARCHAR(100) COMMENT '来源物品',
    acquired_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    session_id VARCHAR(50) COMMENT '获得时的会话',
    notes TEXT COMMENT '备注',
    INDEX idx_character_feature (character_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 7. 同步日志表
CREATE TABLE IF NOT EXISTS dnd_sync_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sync_type VARCHAR(20) NOT NULL COMMENT 'AI_TO_SYSTEM/SYSTEM_TO_AI',
    entity_type VARCHAR(50) NOT NULL COMMENT 'CHARACTER/ITEM/COMBAT/CONDITION',
    entity_id VARCHAR(50),
    change_type VARCHAR(30) NOT NULL COMMENT 'CREATE/UPDATE/DELETE',
    field_name VARCHAR(50),
    old_value TEXT,
    new_value TEXT,
    reason TEXT COMMENT '变更原因/剧情描述',
    session_id VARCHAR(50),
    username VARCHAR(50),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_session (session_id),
    INDEX idx_entity (entity_type, entity_id),
    INDEX idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 8. 角色等级记录表
CREATE TABLE IF NOT EXISTS dnd_level_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    character_id VARCHAR(50) NOT NULL,
    old_level INT,
    new_level INT NOT NULL,
    hit_dice_used VARCHAR(50) COMMENT '使用的生命骰',
    hp_increased INT COMMENT 'HP增加量',
    features_gained TEXT COMMENT '获得的新特性',
    reason VARCHAR(200) COMMENT '升级原因',
    session_id VARCHAR(50),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_character_level (character_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================
-- 扩展现有dnd_characters表
-- ============================================
ALTER TABLE dnd_characters 
ADD COLUMN IF NOT EXISTS proficiency_bonus INT DEFAULT 2 COMMENT '熟练加值',
ADD COLUMN IF NOT EXISTS hit_dice VARCHAR(20) COMMENT '生命骰（如1d8）',
ADD COLUMN IF NOT EXISTS hit_dice_remaining VARCHAR(100) COMMENT '各等级剩余生命骰JSON',
ADD COLUMN IF NOT EXISTS proficiency_json TEXT COMMENT '熟练项JSON：{"weapons":[" longsword"],"armor":["chain mail"],"tools":[],"languages":[]}',
ADD COLUMN IF NOT EXISTS saving_throws_json TEXT COMMENT '豁免熟练JSON：[{"ability":"STR","proficient":true}]',
ADD COLUMN IF NOT EXISTS spellcasting_ability VARCHAR(10) COMMENT '施法关键属性',
ADD COLUMN IF NOT EXISTS spell_save_dc INT COMMENT '法术豁免DC',
ADD COLUMN IF NOT EXISTS spell_attack_bonus INT COMMENT '法术攻击加值',
ADD COLUMN IF NOT EXISTS languages VARCHAR(200) COMMENT '语言（逗号分隔）',
ADD COLUMN IF NOT EXISTS death_save_success INT DEFAULT 0 COMMENT '死亡豁免成功次数',
ADD COLUMN IF NOT EXISTS death_save_fail INT DEFAULT 0 COMMENT '死亡豁免失败次数',
ADD COLUMN IF NOT EXISTS exhaustion_level INT DEFAULT 0 COMMENT '力竭等级0-6',
ADD COLUMN IF NOT EXISTS inspiration BOOLEAN DEFAULT FALSE COMMENT '是否有灵感',
ADD COLUMN IF NOT EXISTS temp_hp INT DEFAULT 0 COMMENT '临时生命值',
ADD COLUMN IF NOT EXISTS carry_capacity INT COMMENT '负重上限',
ADD COLUMN IF NOT EXISTS current_weight DECIMAL(8,2) DEFAULT 0 COMMENT '当前携带重量';

-- ============================================
-- 基础数据：种族
-- ============================================
INSERT INTO dnd_races (race_name, subrace_name, ability_bonus, size, base_speed, languages, darkvision, traits, description) VALUES
('人类', NULL, '{"STR":1,"DEX":1,"CON":1,"INT":1,"WIS":1,"CHA":1}', 'MEDIUM', 30, '通用语', NULL, '[]', '最常见的种族，代表可能性与多样性。'),
('人类', '变异人类', '{"STR":1,"DEX":2,"CON":1,"INT":1,"WIS":1,"CHA":-1}', 'MEDIUM', 30, '通用语', NULL, '[]', '拥有龙裔血统的人类变种。'),
('精灵', NULL, '{"DEX":2,"INT":1}', 'MEDIUM', 30, '通用语,精灵语', 60, '[{"name":"血统直觉","desc":"感知+5"},{"name":"变形大师","desc":"可学变形法术"}]', '优雅的长寿种族，与自然和魔法有着深厚联系。'),
('精灵', '高等精灵', '{"DEX":2,"INT":1}', 'MEDIUM', 30, '通用语,精灵语,任意一门自选语言', 60, '[{"name":"精类魔法的亲和","desc":"可学一个附魔系法术"}]', '精灵中的一支，以魔法天赋著称。'),
('精灵', '卓尔', '{"DEX":2,"CHA":1}', 'MEDIUM', 30, '通用语,精灵语,黑暗语', 120, '[{"name":"黑暗视觉","desc":"120尺黑暗视觉"},{"name":"日照敏感","desc":"在日光下攻击劣势"}]', '黑暗精灵，生活在幽暗地域。'),
(' 矮人', NULL, '{"CON":2,"WIS":1}', 'MEDIUM', 25, '通用语,矮人语', 60, '[{"name":"武器熟练","desc":"shortsword,longsword,handaxe,throwing hammer"},{"name":"石头底蕴","desc":"对抗毒素，抗力"}]', '坚韧的山地居民，以锻造和战斗闻名。'),
(' 矮人', '丘陵矮人', '{"CON":2,"CHA":1}', 'MEDIUM', 25, '通用语,矮人语', 60, '[{"name":"矮人狡黠","desc":"感知+1"},{"name":"双语","desc":"魅力检定+1"}]', '居住在平原丘陵地带的矮人。'),
(' 矮人', '山岭矮人', '{"CON":2,"STR":2}', 'MEDIUM', 25, '通用语,矮人语', 60, '[{"name":"矮人甲胄训练","desc":"重甲熟练"}]', '高大强壮的矮人，居住在山区。'),
('半身人', NULL, '{"DEX":2,"CHA":1}', 'SMALL', 25, '通用语', NULL, '[{"name":"幸运","desc":"骰出1时重投"},{"name":"勇气","desc":"对恐惧免疫"}]', '小巧灵活的种族，以幸运和勇气著称。'),
('半身人', '轻足半身人', '{"DEX":2,"CHA":1}', 'SMALL', 30, '通用语', NULL, '[{"name":"无声移动","desc":"潜行无声+5"}]', '身手敏捷的半身人。'),
('半身人', '强心半身人', '{"CON":1,"CHA":2}', 'SMALL', 25, '通用语', NULL, '[{"name":"矮人回避","desc":"反应+2AC"}]', '意志坚定的半身人。'),
('龙裔', NULL, '{"STR":2,"CHA":1}', 'MEDIUM', 30, '通用语,龙语', NULL, '[{"name":"龙息","desc":"喷吐伤害(5尺)"}]', '拥有龙之血脉的古老种族。'),
('提夫林', NULL, '{"CHA":2,"INT":1}', 'MEDIUM', 30, '通用语,深渊语/炼狱语', 60, '[{"name":"黑暗视觉","desc":"60尺黑暗视觉"},{"name":"地狱坚韧","desc":"生命值+1/LV"},{"name":"炎息","desc":"火焰伤害喷吐"}]', '拥有炼狱血统的种族。'),
('半精灵', NULL, '{"CHA":2}', 'MEDIUM', 30, '通用语,精灵语,任选1门', 60, '[{"name":"全技能半熟练","desc":"任选两项技能熟练"}]', '人类与精灵的混血后代。'),
('半兽裔', NULL, '{"STR":2,"CON":1}', 'MEDIUM', 30, '通用语,兽人语', NULL, '[{"name":"狂暴","desc":"短剑熟练+凶蛮化"}]', '拥有兽人血统的强壮种族。'),
('侏儒', NULL, '{"INT":2,"DEX":1}', 'SMALL', 25, '通用语,侏儒语', 60, '[{"name":"矮人回避","desc":"反应+2AC"}]', '小巧智慧的种族，擅长发明和机关。'),
('侏儒', '森林侏儒', '{"INT":2,"DEX":1}', 'SMALL', 30, '通用语,侏儒语,木侏儒语', 60, '[{"name":"自然共鸣","desc":"可学德鲁伊法术"}]', '与自然和谐共处的侏儒。'),
('半身人', '半身人', '{"DEX":2,"CHA":1}', 'SMALL', 25, '通用语', NULL, '[]', '半身人'),
('吉斯洋基人', NULL, '{"STR":1,"DEX":2}', 'MEDIUM', 30, '通用语,吉斯语', NULL, '[{"name":"洋基刀术","desc":"弯刃刀熟练"}]', '来自星界的战士种族。');

-- ============================================
-- 基础数据：战士职业特性（示例）
-- ============================================
INSERT INTO dnd_class_features (class_name, level, feature_name, feature_desc) VALUES
-- 战士1-3级
('Fighter', 1, '战斗风格', '选择一种战斗风格：弓箭手/防御/决斗/伟大武器/盾牌/双武器'),
('Fighter', 1, '二次攻击', '每回合可发动两次攻击（装备单手武器时）'),
('Fighter', 2, '行动如风', '获得一次额外动作，可用于：冲刺/撤离/躲藏/攻击'),
('Fighter', 3, '战斗抉择', '选择一个战斗抉择，每短息可切换'),
('Fighter', 4, '属性值提升', '可提升两点属性值或学习一个专长'),
('Fighter', 5, '额外攻击(2)', '每回合攻击次数+1（共3次）'),
-- 战士6-10级
('Fighter', 6, '属性值提升', '可提升两点属性值或学习一个专长'),
('Fighter', 7, '战斗抉择增强', '战斗抉择获得强化效果'),
('Fighter', 8, '属性值提升', '可提升两点属性值或学习一个专长'),
('Fighter', 9, '不屈(1)', '生命值降为0时，可投掷1次生命骰保留结果'),
('Fighter', 10, '战斗抉择增强', '战斗抉择获得强化效果'),

-- 法师1-3级
('Wizard', 1, '奥术记忆', '每等级结束时，可准备当日施展的法术列表'),
('Wizard', 1, '法术书', '记录已知法术，每等级可学两个法术'),
('Wizard', 2, '仪祭长', '可献祭法术换取创造法器'),
('Wizard', 3, '精通仪祭', '法器使用次数提升'),
('Wizard', 4, '属性值提升', '可提升两点属性值或学习一个专长'),
('Wizard', 5, '穿透魔法(1)', '法术豁免DC+1'),

-- 牧师1-3级
('Cleric', 1, '引导神力', '短息可恢复2d8+智力调整值生命值'),
('Cleric', 1, '神术', '准备法术列表'),
('Cleric', 2, '神力引导增强', '引导神力伤害类型可选'),
('Cleric', 3, '引导神力(2d8)', '引导神力伤害/治疗提升'),
('Cleric', 4, '属性值提升', '可提升两点属性值或学习一个专长'),
('Cleric', 5, '驱散不死生物', '可驱散不死生物和妖灵'),

-- 盗贼1-3级
('Rogue', 1, '专家之手', '技能加成+2，选定2个技能获得熟练'),
('Rogue', 1, '偷袭(1d6)', '偷袭伤害+1d6'),
('Rogue', 2, '敏捷如风', '获得一次额外附赠动作'),
('Rogue', 3, '诡术学派', '选择专精方向：刺客/诡术师/影武者/窃贼'),
('Rogue', 4, '属性值提升', '可提升两点属性值或学习一个专长'),
('Rogue', 5, '躲避出击', '反应消耗+AC'),

-- 游侠1-3级
('Ranger', 1, 'Preferred Enemy', '选择一种敌人类型，对该类型攻击+2'),
('Ranger', 1, '自然行者', '在野外不会迷路'),
('Ranger', 2, '战斗风格', '弓箭手/双武器/防御/远程'),
('Ranger', 3, '范尔斯', '选择自然之魂/死亡行者/猎人'),
('Ranger', 4, '属性值提升', '可提升两点属性值或学习一个专长'),
('Ranger', 5, '额外攻击(2)', '每回合攻击次数+1');

-- ============================================
-- 基础数据：物品（示例）
-- ============================================
INSERT INTO dnd_items (item_id, name, type, rarity, weight, value, damage, damage_type, description, source) VALUES
-- 武器
('weapon_longsword', '长剑', 'WEAPON', 'COMMON', 3, 15, '1d8', '挥砍', '经典的单手直剑，可双手使用(1d10)', 'PHB'),
('weapon_shortsword', '短剑', 'WEAPON', 'COMMON', 2, 10, '1d6', '穿刺', '轻巧的短刃剑', 'PHB'),
('weapon_greatsword', '巨剑', 'WEAPON', 'COMMON', 6, 50, '2d6', '挥砍', '双手重武器', 'PHB'),
('weapon_bow_long', '长弓', 'WEAPON', 'COMMON', 2, 50, '1d8', '穿刺', '远程武器，射程150/600', 'PHB'),
('weapon_crossbow_hand', '手弩', 'WEAPON', 'COMMON', 3, 75, '1d6', '穿刺', '远程，可附赠动作射击，射程30/120', 'PHB'),
('weapon_dagger', '匕首', 'WEAPON', 'COMMON', 1, 2, '1d4', '穿刺', '轻型，可投掷(20/60)', 'PHB'),
('weapon_staff', '法杖', 'WEAPON', 'COMMON', 4, 5, '1d6', '钝击', '可作为法术施展法器', 'PHB'),
('weapon_warhammer', '战锤', 'WEAPON', 'COMMON', 5, 15, '1d8', '钝击', '单手，可双手(1d10)', 'PHB'),
('weapon_axe_battle', '战斧', 'WEAPON', 'COMMON', 4, 30, '1d8', '挥砍', '单手，可双手(1d10)', 'PHB'),
('weapon_mace', '钉锤', 'WEAPON', 'COMMON', 4, 5, '1d6', '钝击', '简单的钝器', 'PHB'),

-- 护甲
('armor_leather', '皮甲', 'ARMOR', 'COMMON', 10, 10, NULL, NULL, '轻型护甲，AC11+敏捷', 'PHB'),
('armor_chainmail', '链甲', 'ARMOR', 'COMMON', 55, 75, NULL, NULL, '中型护甲，AC16，敏捷上限+2', 'PHB'),
('armor_splint', '板条甲', 'ARMOR', 'COMMON', 45, 200, NULL, NULL, '重型护甲，AC17，敏捷0，力量15', 'PHB'),
('armor_plate', '胸甲', 'ARMOR', 'COMMON', 65, 1500, NULL, NULL, '重型护甲，AC18，敏捷0，力量15', 'PHB'),
('armor_shield', '盾牌', 'ARMOR', 'COMMON', 6, 10, NULL, NULL, 'AC+2', 'PHB'),

-- 消耗品
('potion_healing', '治疗药水', 'POTION', 'COMMON', 0.5, 50, NULL, NULL, '恢复2d4+2生命值', 'PHB'),
('potion_healing_greater', '高等治疗药水', 'POTION', 'UNCOMMON', 0.5, 150, NULL, NULL, '恢复4d4+4生命值', 'PHB'),
('potion_invisibility', '隐形药水', 'POTION', 'VERY_RARE', 0.5, 50000, NULL, NULL, '隐形的药水，持续1小时', 'PHB'),
('scroll_fireball', '火球术卷轴', 'SCROLL', 'RARE', 0, 400, NULL, NULL, '8d6火焰伤害', 'PHB'),
('scroll_cure_wounds', '治疗伤口卷轴', 'SCROLL', 'UNCOMMON', 0, 100, NULL, NULL, '恢复1d8+施法调整值HP', 'PHB'),

-- 工具
('tool_thieves', '盗贼工具', 'TOOL', 'COMMON', 1, 25, NULL, NULL, '开锁、解谜', 'PHB'),
('tool_herbalism', '草药学工具', 'TOOL', 'COMMON', 3, 5, NULL, NULL, '识别草药，配置治疗药水', 'PHB'),
('tool_musical_instrument', '乐器', 'TOOL', 'COMMON', 2, 30, NULL, NULL, '吟游诗人乐器', 'PHB'),

-- 其他
('gear_backpack', '背包', 'GEAR', 'COMMON', 5, 2, NULL, NULL, '可装60磅物品', 'PHB'),
('gear_rope', '绳索(50尺)', 'GEAR', 'COMMON', 10, 1, NULL, NULL, '麻绳', 'PHB'),
('gear_torch', '火把', 'GEAR', 'COMMON', 1, 1, NULL, NULL, '照明1小时', 'PHB'),
('gear_lantern_hooded', '罩灯', 'GEAR', 'COMMON', 2, 5, NULL, NULL, '照明6小时/12小时(遮盖)', 'PHB'),
('gear_rations', '口粮(1天)', 'GEAR', 'COMMON', 2, 5, NULL, NULL, '干粮', 'PHB'),
('gear_tent', '帐篷(2人)', 'GEAR', 'COMMON', 5, 1, NULL, NULL, '野外露营', 'PHB'),
('gear_waterskin', '水袋', 'GEAR', 'COMMON', 5, 2, NULL, NULL, '装4品脱水', 'PHB'),
('gear_crowbar', '撬棍', 'GEAR', 'COMMON', 5, 2, NULL, NULL, '优势力量检定，撬门+2', 'PHB'),

-- 货币
('currency_gold', '金币', 'CURRENCY', 'COMMON', 0.02, 1, NULL, NULL, '标准货币', 'PHB'),
('currency_silver', '银币', 'CURRENCY', 'COMMON', 0.02, 1, NULL, NULL, '1金币=10银币', 'PHB'),
('currency_copper', '铜币', 'CURRENCY', 'COMMON', 0.02, 1, NULL, NULL, '1银币=10铜币', 'PHB');

SELECT '数据库表创建完成' AS status;
