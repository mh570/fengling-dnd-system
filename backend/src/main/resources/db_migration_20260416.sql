-- AiCharacter 表新增字段迁移脚本
-- 生成日期: 2026-04-16
-- 说明: 为 ai_characters 表添加前端表单需要但后端缺失的字段（排除高级属性）

-- ========== 基础描述字段 ==========
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS age VARCHAR(50);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS gender VARCHAR(20);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS occupation VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS initial_relation VARCHAR(20) DEFAULT 'FRIENDLY';

-- ========== 外貌描述字段 ==========
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS appearance_prompt TEXT;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS body_size VARCHAR(20);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS height VARCHAR(20);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS weight VARCHAR(20);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS chest_size VARCHAR(20);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS chest_cup VARCHAR(5);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS waist_size VARCHAR(20);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS hip_size VARCHAR(20);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS skin_tone VARCHAR(20);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS body_feature VARCHAR(200);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS face_shape VARCHAR(50);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS eye_color VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS eye_detail VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS hair_color VARCHAR(50);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS hair_style VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS hair_detail VARCHAR(200);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS special_features VARCHAR(200);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS main_outfit VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS outfit_style VARCHAR(30);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS outfit_color VARCHAR(50);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS legwear VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS accessories VARCHAR(200);

-- ========== 性格设定字段 ==========
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS personality_tags VARCHAR(500);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS inner_personality TEXT;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS contradiction VARCHAR(500);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS motivation VARCHAR(500);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS growth_arc TEXT;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS speaking_style VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS catchphrase VARCHAR(200);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS speaking_habit VARCHAR(200);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS tone_of_voice VARCHAR(20);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS language_style VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS likes VARCHAR(500);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS dislikes VARCHAR(500);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS hobbies VARCHAR(500);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS favorite_food VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS taboos VARCHAR(500);

-- ========== 背景故事字段 ==========
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS birthplace VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS current_location VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS faction VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS religion VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS exotic_languages VARCHAR(200);

-- ========== AI Prompt 字段 ==========
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS front_prompt TEXT;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS back_prompt TEXT;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS greeting_message TEXT;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS example_dialogue TEXT;

-- ========== 装备系统字段 ==========
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS shield_type VARCHAR(50);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS shield_bonus INT DEFAULT 0;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_head VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_face VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_neck VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_shoulders VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_outer_torso VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_inner_torso VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_torso_armor VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_waist VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_legs VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_undergarments VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_socks VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_feet VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_ring_left VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_ring_right VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_hand_left VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_hand_right VARCHAR(100);
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_ac_bonus INT DEFAULT 0;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_saving_throw_bonus INT DEFAULT 0;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_resistances TEXT;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_other_bonus INT DEFAULT 0;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS equip_special_abilities TEXT;

-- ========== 背包系统字段 ==========
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS silver BIGINT DEFAULT 0;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS copper BIGINT DEFAULT 0;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS gems BIGINT DEFAULT 0;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS inventory_items TEXT;

-- ========== DM 专属字段 ==========
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS world_setting TEXT;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS narrative_style TEXT;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS dice_rules TEXT;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS combat_flow TEXT;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS dm_conditions TEXT;
ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS dm_principles TEXT;
