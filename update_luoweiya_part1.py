import pymysql
import json

conn = pymysql.connect(host='localhost', user='root', password='password', database='fengling', charset='utf8mb4')
cursor = conn.cursor()

# 检查角色是否存在
cursor.execute("SELECT character_id, name, type FROM dnd_characters WHERE character_id = 'luoweiya-001'")
result = cursor.fetchone()
print(f"当前状态: {result}")

# 分组1 - 基础信息
sql1 = """
UPDATE dnd_characters SET
    name = '霜焰术士·洛薇娅',
    source = 'USER',
    category = 'NPC',
    role_type = 'AI_CHARACTER',
    character_type = 'PLAYER',
    initial_relation = '中立',
    age = '24',
    gender = '女',
    occupation = '霜焰术士',
    race = '人类',
    character_class = '术士',
    level = 5,
    alignment = '中立善良',
    background = '学院学者',
    subrace = '人类',
    subclass = 'Sorcerer-Wild Magic（术士-异变源）',
    experience = 6500
WHERE character_id = 'luoweiya-001'
"""
print("\n[分组1] 基础信息 - 执行中...")
cursor.execute(sql1)
conn.commit()
print("[分组1] 完成")

cursor.close()
conn.close()
print("\n✓ 分组1更新成功")
