import subprocess, sys

mysql_exe = r"E:\MySQL\mysql-8.0.29-winx64\mysql-8.0.29-winx64\bin\mysql.exe"

# 1. 执行 ALTER TABLE 添加缺失列
print("=== Step 1: Adding missing columns ===")
with open(r"C:\Users\mh570\Desktop\fengling\backend\src\main\resources\alter_ai_characters_add_columns.sql", "r", encoding="utf-8") as f:
    sql_content = f.read()

result = subprocess.run(
    [mysql_exe, "-u", "root", "-ppassword", "fengling"],
    input=sql_content, capture_output=True, text=True, encoding='utf-8'
)
print("STDERR:", result.stderr.strip())
print("RC:", result.returncode)

# 2. 执行 UPDATE 补全夜凛数据
print("\n=== Step 2: Updating yelin data ===")
with open(r"C:\Users\mh570\Desktop\fengling\backend\src\main\resources\update_yelin_complete.sql", "r", encoding="utf-8") as f:
    sql_content = f.read()

result = subprocess.run(
    [mysql_exe, "-u", "root", "-ppassword", "fengling"],
    input=sql_content, capture_output=True, text=True, encoding='utf-8'
)
print("STDERR:", result.stderr.strip())
print("RC:", result.returncode)

# 3. 验证
print("\n=== Step 3: Verification ===")
result = subprocess.run(
    [mysql_exe, "-u", "root", "-ppassword", "fengling",
     "-e", "SELECT name, age, body_size, personality_tags, growth_arc, equip_special_abilities, inventory_items IS NOT NULL AS has_inventory, front_prompt IS NOT NULL AS has_front, back_prompt IS NOT NULL AS has_back, example_dialogue IS NOT NULL AS has_example FROM ai_characters WHERE character_id='yelin-player-001'"],
    capture_output=True, text=True, encoding='utf-8'
)
print("STDOUT:", result.stdout.strip())
print("STDERR:", result.stderr.strip())
print("RC:", result.returncode)
