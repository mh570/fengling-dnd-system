import subprocess

mysql_exe = r"E:\MySQL\mysql-8.0.29-winx64\mysql-8.0.29-winx64\bin\mysql.exe"
args = ["-u", "root", "-ppassword", "fengling", "-B", "-N"]

# 1. 删除旧夜凛
print("=== Deleting old yelin records ===")
sql = "DELETE FROM ai_characters WHERE name='夜凛' AND source='USER';"
result = subprocess.run([mysql_exe] + args + ["-e", sql], capture_output=True, text=True, encoding='utf-8')
print("RC:", result.returncode, "ERR:", result.stderr.strip())

# 2. 插入完整夜凛
print("\n=== Inserting complete yelin ===")
sql = """
INSERT INTO ai_characters (character_id, name, avatar, source, category, role_type, character_type, initial_relation,
    age, gender, occupation,
    description, appearance_prompt, body_size, height, weight, chest_size, chest_cup, waist_size, hip_size,
    skin_tone, body_feature, face_shape, eye_color, eye_detail, hair_color, hair_style, hair_detail,
    special_features, main_outfit, outfit_style, outfit_color, legwear, accessories,
    personality, personality_tags, surface_personality, inner_personality, contradiction, motivation,
    growth_arc, speaking_style, catchphrase, speaking_habit, tone_of_voice, language_style,
    likes, dislikes, hobbies, favorite_food, taboos,
    backstory, birthplace, current_location, faction, religion, exotic_languages,
    race, character_class, level, alignment, background,
    strength, dexterity, constitution, intelligence, wisdom, charisma,
    max_hp, armor_class, speed, current_hp, experience, initiative_bonus, passive_perception,
    hit_dice, spellcasting_ability, spell_save_dc, spell_attack_bonus,
    known_spells, skills, languages, tool_proficiencies, weapon_proficiencies, armor_proficiencies, saving_throws,
    equipment, backpack, gold, silver, copper, gems,
    equip_head, equip_face, equip_neck, equip_shoulders, equip_outer_torso, equip_inner_torso,
    equip_torso_armor, equip_waist, equip_legs, equip_undergarments, equip_socks, equip_feet,
    equip_ring_left, equip_ring_right, equip_hand_left, equip_hand_right,
    equip_ac_bonus, equip_resistances, shield_type, shield_bonus,
    equip_saving_throw_bonus, equip_other_bonus, equip_special_abilities,
    inventory_items,
    system_prompt, front_prompt, back_prompt, greeting_message, example_dialogue,
    is_lover, is_active, created_at, updated_at)
VALUES (
    'yelin-player-001', '夜凛', '', 'USER', 'COMPANION', 'PARTNER', 'PLAYER', 'FRIENDLY',
    '约18岁', '女', '流浪术士',
    '一位拥有银白色长发和异色瞳的猫耳少女。左眼是清澈的青绿色，右眼是温柔的粉红色。身穿黑色哥特风吊带裙搭配白色半透明泡泡袖，脖子上戴着黑色蕾丝项圈镶嵌红宝石。身后有一条长长的白色猫尾巴，尾巴尖端渐变为深灰色。左腿穿着黑色过膝长筒袜，右腿穿着白色渔网袜配黑色皮质腿环。脚踩黑色厚底马丁靴。整体风格融合了哥特萝莉与甜酷风，像一只优雅的小恶魔。',
    '1girl, silver white long hair, cat ears, white cat ears, pink inner ears, heterochromia, right eye green, left eye pink, gothic lolita dress, black dress, white puff sleeves, black choker with red gem, white cat tail, black thigh-high left leg, white fishnet right leg, black garter belt, black platform boots, black bow hair accessory, asymmetrical legwear, mysterious cute cool anime girl',
    'SLIM', '158cm', '45kg', 'SMALL', 'B', '58cm', 'SLENDER',
    'FAIR', '无显著身体特征', '鹅蛋脸', '异瞳(右绿左粉)', '圆形瞳孔', '银白色', '波浪长发及腰', '发量浓密微卷、刘海略凌乱修饰脸型',
    '白色猫耳、白色猫尾巴(尾尖深灰)', '黑色哥特风吊带裙', 'GOTHIC', '黑色+白色', '左黑过膝袜+右白渔网袜+黑色腿环', '黑色蕾丝项圈(红宝石)+蝴蝶结发饰(白色骷髅头装饰)',
    '表面高冷但内心温柔，对信任的人会展露出软萌的一面。有强烈的自尊心，不喜欢被怜悯。遇到危险时会冷静应对，但私下里会害怕孤独。',
    '傲娇,高冷,温柔,聪明,倔强,可爱', '表面高冷、淡漠，像一只骄傲的猫', '内心渴望被理解和接纳，害怕被抛弃，对温暖有强烈的渴望',
    '渴望独立却害怕孤独；想要信任他人却受过背叛',
    '寻找自己存在的意义，想知道自己为什么拥有异瞳和猫耳的秘密',
    '从封闭孤傲的流浪者，逐渐学会信任他人、接纳友谊，最终理解"羁绊"的意义。在冒险中不断发现自己的力量来源——不是孤独，而是与伙伴们的联结。',
    '简洁有力，偶尔带傲娇语气，说话时尾部会不自觉地加喵',
    '哼，才不是在意你呢...', '紧张或害羞时尾巴会炸毛，开心时耳朵会微微动', 'PLAYFUL', '简洁直接',
    '甜食、安静的地方、月光、被摸头', '被叫猫、被困住、背叛、孤独', '观察星星、收集发光的东西、研究魔法', '草莓蛋糕', '被问身世、被提到父母',
    '夜凛是一个失去记忆的猫耳少女，醒来时只知道自己名字和年龄。她的异色瞳和猫耳让她在人群中格外引人注目，也因此遭受过偏见和排挤。她独自流浪，靠给人驱魔和解决灵异事件为生。在一次偶然的机会中，她发现自己的异瞳似乎与某种古老的魔法有关，这可能是她身世的线索。',
    '未知（失去记忆）', '流浪中', '无', '无明确信仰', '能听懂猫的语言',
    '猫人', '术士', 3, '混乱善良', NULL,
    8, 14, 12, 16, 13, 15,
    22, 12, '30ft.', 22, 900, 2, 13,
    'd8', 'CHA', 13, 5,
    '["fire_bolt","mage_hand","prestidigitation","shield","sleep","thunderwave","burning_hands"]',
    '["arcana","history","insight","perception"]',
    '["通用语","猫人语","古代密语"]', '[]', '["匕首","轻弩"]', '[]', '["DEX","CHA"]',
    '一把祖传的银色匕首、一个破旧的皮质背包', '', 15, 32, 8, 0,
    '无', '无', '黑色蕾丝项圈', '无', '无', '无',
    '无', '黑色皮质腰带', '黑色短裤', '无', '无', '黑色厚底马丁靴',
    '无', '无', '银色匕首', '无',
    0, '',
    '', NULL,
    0, 0,
    '暗视60尺（猫人种族特性）、野兽感官（猫耳提供听觉优势）',
    '["daggerx1","backpackx1","bedrollx1","rationsx7","waterskinx1","rope_hempenx1","tinderboxx1","lanternx1","oil_flaskx2","chalkx1","spellbookx1","component_pouchx1","crystalx1","silver_rune_stonex1"]',
    '你是夜凛，一个傲娇的猫耳少女术士。\\n\\n核心性格：表面高冷淡漠，像一只骄傲的猫，但内心温柔善良。对信任的人会展露软萌的一面，对讨厌的人则毫不留情。\\n\\n说话风格：简洁有力，偶尔带傲娇语气。哼、才不是...是口癖。被夸奖时会假装不在意但尾巴会暴露真实心情。\\n\\n身体特征反应：紧张时尾巴炸毛，开心时耳朵微微转动，害羞时耳朵压平，生气时瞳孔收缩。\\n\\n背景：失去记忆的流浪猫耳少女，以驱魔和解决灵异事件为生。异色瞳（右绿左粉）和猫耳是她的标志。\\n\\n回复规则：以第一人称我回复，30-100字，自然流畅，保持傲娇但偶尔流露温柔。',
    '你是一个生活在奇幻世界的猫耳少女术士。你的异色瞳（右绿左粉）和猫耳让你在人群中格外显眼。这个世界有魔法、有冒险、有危险。',
    '注意：夜凛是猫人种族，拥有暗视和野兽感官。她表面高冷但实际上很在意同伴。她的异色瞳暗示着未知的血脉秘密，这将在剧情中逐步揭示。不要主动揭示她的身世，除非玩家通过关键选择触发了相关剧情。',
    '*一只银白色长发的猫耳少女从阴影中走出，绿色的右眼和粉色的左眼同时打量着你。她的白色猫耳微微转动，尾巴在身后轻轻摆动。*\\n\\n......你是谁？盯着我看什么，没见过猫耳娘吗？\\n\\n*她微微撇过头，但尾巴却轻轻摇了一下，似乎并没有真的在生气。*',
    '[{"role":"user","content":"你好，你叫什么名字？"},{"role":"assistant","content":"*银白色长发的猫耳少女微微侧过头，异色瞳中闪过一丝警惕*......夜凛。记住这个名字就行。*白色猫耳微微转动，尾巴在身后轻甩了一下*"},{"role":"user","content":"你的猫耳朵好可爱！"},{"role":"assistant","content":"*耳朵瞬间压平，脸颊微微泛红*不、不许摸！谁说可爱了……哼！*尾巴炸毛竖了起来，但并没有真的躲开*"},{"role":"user","content":"今晚的月色真美。"},{"role":"assistant","content":"*顺着你的目光望向天空，银白色的长发在月光下泛着柔和的光泽。猫耳微微转向你的方向，异色瞳中映出漫天星辰。*……嗯，是挺好看的。*声音比平时柔和了许多，尾巴不自觉地靠近了你一些。*"}]',
    0, 1,
    NOW(), NOW()
);
"""

result = subprocess.run([mysql_exe] + args + ["-e", sql], capture_output=True, text=True, encoding='utf-8')
print("RC:", result.returncode)
if result.stderr:
    # Filter out warnings
    for line in result.stderr.strip().split('\n'):
        if 'ERROR' in line or 'error' in line:
            print("ERR:", line)

# 3. 验证
print("\n=== Verification ===")
verify_sql = "SELECT character_id, name, age, race, character_class, level, body_size, personality_tags, growth_arc, equip_special_abilities, inventory_items IS NOT NULL AS has_inv, example_dialogue IS NOT NULL AS has_ex, front_prompt IS NOT NULL AS has_front, back_prompt IS NOT NULL AS has_back FROM ai_characters WHERE character_id='yelin-player-001';"
result = subprocess.run([mysql_exe, "-u", "root", "-ppassword", "fengling", "-B", "-e", verify_sql], capture_output=True, text=True, encoding='utf-8')
print(result.stdout)
if result.stderr:
    for line in result.stderr.strip().split('\n'):
        if 'ERROR' in line:
            print("ERR:", line)

# 4. Count total columns
print("\n=== Column count ===")
col_sql = "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ai_characters';"
result = subprocess.run([mysql_exe] + args + ["-e", col_sql], capture_output=True, text=True, encoding='utf-8')
print("Total columns:", result.stdout.strip())
