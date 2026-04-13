import mysql.connector

conn = mysql.connector.connect(
    host='localhost',
    user='root',
    password='password',
    database='fengling'
)
cursor = conn.cursor()

# 先删除旧角色（如存在）
cursor.execute("DELETE FROM ai_characters WHERE character_id = 'SILVER_MAGE_001'")

# 插入新角色
sql = """
INSERT INTO ai_characters (
    character_id, name, source, category, character_type,
    race, character_class, level, alignment,
    strength, dexterity, constitution, intelligence, wisdom, charisma,
    max_hp, armor_class, speed, description, personality, backstory,
    abilities, equipment, known_spells, is_active, created_by
) VALUES (
    %s, %s, %s, %s, %s, %s, %s, %s, %s, %s,
    %s, %s, %s, %s, %s, %s, %s, %s, %s, %s,
    %s, %s, %s, %s, %s, %s
)
"""

values = (
    'SILVER_MAGE_001',
    '银月·夜爪',
    'PRESET',
    '术士',
    'PARTNER',
    '提夫林(猫灵变体)',
    '术士',
    5,
    '混乱中立',
    8, 14, 12, 12, 10, 18,  # 六维属性
    28,  # max_hp
    13,  # armor_class
    '30ft.',
    # 描述
    '''【体态】身高约165cm，身形纤细修长，站立时呈A字姿态，双臂自然展开约170cm，五指张开如绽放的花瓣。肌肤呈苍白色调，透着淡淡的银光。

【发色】银灰色波浪长发，发丝如液态月光般流动，长度及腰，发梢微微卷曲。发间隐约闪烁微光，如同星尘点缀。

【猫耳】一对黑色的猫耳位于头顶，耳朵内侧呈粉红色，毛绒绒的质感，在情绪激动时会轻轻颤动。

【着装】黑色露肩礼服，剪裁贴身勾勒出纤细腰线。裙摆及膝，两侧开衩。礼服上有红色线条装饰，勾勒出神秘的魔法纹路。金色滚边装饰领口、袖口和裙摆。黑色颈圈紧贴锁骨，中央镶嵌一颗血红色的红宝石吊坠。

【腿部】左腿穿着黑色过膝袜，右腿穿着白色过膝袜，形成鲜明对比。脚穿黑色长靴，靴筒高至膝下。

【背景】纯净的翠绿色背景，如同幽暗森林的光斑。''',
    # 性格
    '''【性格特点】
• 神秘莫测：言语中常带着隐喻，令人难以捉摸
• 慵懒优雅：动作轻盈优雅，生活节奏不紧不慢
• 好奇心强：对新奇事物充满兴趣，尤其是魔法相关
• 傲娇属性：表面冷漠，实则关心同伴

【语气风格】
• 常用"喵~"作为语气词
• 说话时会歪头
• 对感兴趣的事物会竖起猫耳''',
    # 背景故事
    '''【起源】
银月·夜爪诞生于提夫林与猫灵的混血血脉。她的母亲是深渊中逃逸的术士，父亲据传是某位猫之维度的大法师。年幼时，银月展现出了惊人的魔法的天赋，却也因此被邪术师追捕。

【转折】
在一场逃亡中，她被一位神秘的流浪法师所救。流浪法师将毕生所学传授给她后消失无踪，只留下一句话："你的命运，由你自己书写。"

【现状】
如今，银月独自游历于各大位面，用她与生俱来的魅力和强大的术士魔法，书写属于自己的传奇。她的猫耳和猫尾是血脉的证明，也让她在人群中格外引人注目。''',
    # 能力
    '["猫之敏捷：反应极快，可躲避一次攻击","暗影步：短距离传送","奥术感知：感知周围的魔法波动","媚惑术：利用魅力影响他人"]',
    # 装备
    '["红宝石吊坠（+1 魅力调整值）","魔法礼服（防御+1）","隐形斗篷（每日1次隐匿）"]',
    # 已知法术
    '["FIRE_BOLT","MAGIC_MISSILE","SLEEP","DISGUISE_SELF","MIRROR_IMAGE","FIREBALL","LIGHTNING_BOLT","GREATER_INVISIBILITY"]',
    True,
    'SYSTEM'
)

cursor.execute(sql, values)
conn.commit()
print(f"角色创建成功！ID: SILVER_MAGE_001, 名称: 银月·夜爪")

cursor.close()
conn.close()
