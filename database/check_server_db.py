import paramiko
import os

# 连接信息
host = '8.210.58.98'
port = 22
username = 'root'

# 连接服务器
ssh = paramiko.SSHClient()
ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
key = paramiko.RSAKey.from_private_key_file(os.path.expanduser('~/.ssh/id_rsa'))
ssh.connect(host, port=port, username=username, pkey=key)

# 查询数据库
stdin, stdout, stderr = ssh.exec_command(
    'mysql -u root -ppassword fengling -e "SELECT character_id, name FROM ai_characters WHERE name LIKE \'%银月%\' OR character_id = \'SILVER_MAGE_001\';"'
)
result = stdout.read().decode()
print("服务器数据库结果:")
print(result)

if '银月' not in result and 'SILVER_MAGE' not in result:
    print("\n服务器没有银月角色，需要插入...")
    # 插入角色
    insert_cmd = '''mysql -u root -ppassword fengling -e "INSERT INTO ai_characters (character_id, name, source, category, character_type, race, character_class, level, alignment, strength, dexterity, constitution, intelligence, wisdom, charisma, max_hp, armor_class, speed, description, personality, backstory, abilities, equipment, known_spells, is_active, created_by) VALUES ('SILVER_MAGE_001', '银月·夜爪', 'PRESET', '术士', 'PARTNER', '提夫林(猫灵变体)', '术士', 5, '混乱中立', 8, 14, 12, 12, 10, 18, 28, 13, '30ft.', '【体态】身高约165cm，身形纤细修长...', '【性格】神秘莫测、慵懒优雅...', '【背景】...', '[\"猫之敏捷\",\"暗影步\"]', '[\"红宝石吊坠\"]', '[\"FIRE_BOLT\",\"MAGIC_MISSILE\"]', true, 'SYSTEM');"'''
    stdin, stdout, stderr = ssh.exec_command(insert_cmd)
    print(stdout.read().decode())
    print(stderr.read().decode())
else:
    print("角色已存在！")

ssh.close()
