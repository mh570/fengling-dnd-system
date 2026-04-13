import pymysql

conn = pymysql.connect(host='localhost', user='root', password='password', database='fengling', charset='utf8mb4')
cursor = conn.cursor()

# 读取SQL文件
with open('c:/Users/mh570/Desktop/fengling/backend/src/main/resources/schema-ai-characters.sql', 'r', encoding='utf-8') as f:
    sql_content = f.read()

# 执行每条SQL
for statement in sql_content.split(';'):
    statement = statement.strip()
    if statement:
        try:
            cursor.execute(statement)
            conn.commit()
            print(f"执行成功: {statement[:60]}...")
        except Exception as e:
            print(f"执行失败: {e}")

# 验证
cursor.execute("SELECT character_id, name, character_type, race, level FROM ai_characters")
results = cursor.fetchall()
print(f"\n已创建 {len(results)} 个AI角色:")
for r in results:
    print(f"  - {r[1]} ({r[2]}) - {r[3]} LVL {r[4]}")

cursor.close()
conn.close()
