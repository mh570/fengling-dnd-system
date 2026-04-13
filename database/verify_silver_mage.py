import mysql.connector

conn = mysql.connector.connect(
    host='localhost',
    user='root',
    password='password',
    database='fengling'
)
cursor = conn.cursor(dictionary=True)

cursor.execute("SELECT character_id, name, race, character_class, level, alignment, charisma, max_hp FROM ai_characters WHERE character_id = 'SILVER_MAGE_001'")
result = cursor.fetchone()

if result:
    print("=== 银月·夜爪 角色确认 ===")
    for key, value in result.items():
        print(f"  {key}: {value}")
else:
    print("角色未找到！")

cursor.close()
conn.close()
