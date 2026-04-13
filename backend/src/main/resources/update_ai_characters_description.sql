-- 为 ai_characters 表添加 description 字段（外貌描述）
-- 执行前请备份数据库

ALTER TABLE ai_characters ADD COLUMN IF NOT EXISTS description TEXT COMMENT '外貌描述';

-- 为现有预设角色添加外貌描述
UPDATE ai_characters SET description = '一位银发碧眼的高等精灵，身着绣有星座图案的深蓝色法师长袍，手持镶嵌星辰碎片的橡木法杖。举止优雅，举手投足间散发着知识分子的气质。' WHERE character_id = 'preset_aelawyn';

UPDATE ai_characters SET description = '一位身材魁梧的矮人战士，满脸蓬松红棕色胡须，头戴精金锻造的头盔，穿着厚重的秘银板甲。战锤挂在腰间，锤头上刻有矮人符文。目光坚毅沉稳。' WHERE character_id = 'preset_brok';

UPDATE ai_characters SET description = '一位身姿矫健的半精灵女性，浅绿色皮肤，墨绿色长发编成利落的辫子。身穿暗色调的皮甲，背负精钢长弓。眼神警惕如林中猎豹，嘴角带着不羁的笑意。' WHERE character_id = 'preset_selwyn';

UPDATE ai_characters SET description = '一位金发碧眼的高阶祭司女性，身着银色链甲外罩白色祭袍，头戴太阳神徽。目光慈祥却透着威严，举止端庄稳重。腰间挂着精致的钉头锤。' WHERE character_id = 'preset_lillian';

UPDATE ai_characters SET description = '一位体型壮硕的半兽人男性，绿色皮肤上有旧日战疤，剃光的头颅上有图腾刺青。下身穿着兽皮短裤和战靴，腰间别着巨大的战斧。表情粗犷但眼神中偶有温柔。' WHERE character_id = 'preset_rekxa';

UPDATE ai_characters SET description = '一位苍白消瘦的中年男子，黑袍遮蔽全身，兜帽下露出锐利而冷漠的眼睛。手中握着散发幽暗光芒的骨制法杖。身上散发着淡淡的死亡气息。' WHERE character_id = 'preset_victor';

UPDATE ai_characters SET description = '一位矮小结实的半身人老者，头戴褪色的宽檐帽，身穿花哨的旧外套，胸前挂着六弦琴。满脸皱纹却眼神狡黠，胡须用彩色丝带编成小辫。' WHERE character_id = 'preset_toby';

UPDATE ai_characters SET description = '一位沉默的蒙面女性，穿着深灰色刺客装束，双手戴着露指手套。面具遮住了大半张脸，只露出一双锐利的银色眼睛。动作轻盈无声，像影子一样难以捉摸。' WHERE character_id = 'preset_margaret';
