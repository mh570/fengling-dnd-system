-- 补齐 ai_characters 表缺失列（非高级属性）
-- 生成时间：2026-04-16

-- 基础描述
ALTER TABLE ai_characters ADD COLUMN age VARCHAR(50) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN gender VARCHAR(20) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN occupation VARCHAR(100) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN role_type VARCHAR(20) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN initial_relation VARCHAR(20) DEFAULT NULL;

-- 外貌描述
ALTER TABLE ai_characters ADD COLUMN overall_appearance TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN appearance_prompt TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN body_size VARCHAR(20) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN height VARCHAR(20) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN weight VARCHAR(20) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN chest_size VARCHAR(20) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN chest_cup VARCHAR(5) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN waist_size VARCHAR(20) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN hip_size VARCHAR(20) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN skin_tone VARCHAR(20) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN body_feature VARCHAR(500) DEFAULT NULL;

-- 面部特征
ALTER TABLE ai_characters ADD COLUMN face_shape VARCHAR(30) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN eye_color VARCHAR(50) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN eye_detail VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN hair_color VARCHAR(50) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN hair_style VARCHAR(100) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN hair_detail VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN special_features VARCHAR(500) DEFAULT NULL;

-- 穿着打扮
ALTER TABLE ai_characters ADD COLUMN main_outfit VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN outfit_style VARCHAR(50) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN outfit_color VARCHAR(50) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN legwear VARCHAR(100) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN accessories VARCHAR(500) DEFAULT NULL;

-- 性格设定
ALTER TABLE ai_characters ADD COLUMN personality_tags VARCHAR(500) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN surface_personality TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN inner_personality TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN contradiction TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN motivation TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN growth_arc TEXT DEFAULT NULL;

-- 说话风格
ALTER TABLE ai_characters ADD COLUMN speaking_style VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN catchphrase VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN speaking_habit VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN tone_of_voice VARCHAR(50) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN language_style VARCHAR(100) DEFAULT NULL;

-- 兴趣爱好
ALTER TABLE ai_characters ADD COLUMN likes TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN dislikes TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN hobbies TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN favorite_food VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN taboos TEXT DEFAULT NULL;

-- 背景故事
ALTER TABLE ai_characters ADD COLUMN birthplace VARCHAR(100) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN current_location VARCHAR(100) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN faction VARCHAR(100) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN religion VARCHAR(100) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN exotic_languages VARCHAR(200) DEFAULT NULL;

-- AI Prompt 补充
ALTER TABLE ai_characters ADD COLUMN front_prompt TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN back_prompt TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN greeting_message TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN example_dialogue TEXT DEFAULT NULL;

-- 装备系统
ALTER TABLE ai_characters ADD COLUMN shield_type VARCHAR(100) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN shield_bonus INT DEFAULT NULL;

-- 装备槽位
ALTER TABLE ai_characters ADD COLUMN equip_head VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_face VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_neck VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_shoulders VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_outer_torso VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_inner_torso VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_torso_armor VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_waist VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_legs VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_undergarments VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_socks VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_feet VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_ring_left VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_ring_right VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_hand_left VARCHAR(200) DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_hand_right VARCHAR(200) DEFAULT NULL;

-- 装备效果
ALTER TABLE ai_characters ADD COLUMN equip_ac_bonus INT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_saving_throw_bonus INT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_resistances TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_other_bonus INT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN equip_special_abilities TEXT DEFAULT NULL;

-- 背包系统补充
ALTER TABLE ai_characters ADD COLUMN silver BIGINT DEFAULT 0;
ALTER TABLE ai_characters ADD COLUMN copper BIGINT DEFAULT 0;
ALTER TABLE ai_characters ADD COLUMN gems BIGINT DEFAULT 0;
ALTER TABLE ai_characters ADD COLUMN inventory_items TEXT DEFAULT NULL;

-- 关系系统
ALTER TABLE ai_characters ADD COLUMN is_lover TINYINT(1) DEFAULT NULL;

-- DM 专属
ALTER TABLE ai_characters ADD COLUMN world_setting TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN narrative_style TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN dice_rules TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN combat_flow TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN dm_conditions TEXT DEFAULT NULL;
ALTER TABLE ai_characters ADD COLUMN dm_principles TEXT DEFAULT NULL;
