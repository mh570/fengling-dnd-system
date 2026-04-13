import mysql.connector

conn = mysql.connector.connect(
    host='localhost',
    user='root',
    password='password',
    database='fengling'
)
cursor = conn.cursor(dictionary=True)

print("=== 所有 PRESET 角色 ===")
cursor.execute("SELECT character_id, name, race, character_class, level, character_type, is_active FROM ai_characters WHERE source = 'PRESET' ORDER BY character_id")
results = cursor.fetchall()

for r in results:
    print(f"  {r['character_id']}: {r['name']} ({r['race']} {r['character_class']} Lv.{r['level']}) - {r['character_type']} - active={r['is_active']}")

print(f"\n总计: {len(results)} 个预设角色")

cursor.close()
conn.close()
