import requests
import json

# SSH 隧道方式：使用本地代理
base_url = "http://localhost:8080"

# 登录获取 Token
login_url = f"{base_url}/api/auth/login"
login_data = {"username": "admin", "password": "admin123"}

try:
    resp = requests.post(login_url, json=login_data, timeout=10)
    print(f"登录状态: {resp.status_code}")
    result = resp.json()
    print(f"登录响应: {json.dumps(result, ensure_ascii=False)}")
    
    if result.get("code") == 200 and result.get("data"):
        token = result["data"].get("token")
        print(f"\n获取到 Token: {token[:50]}...")
        
        # 更新银月角色
        update_url = f"{base_url}/api/ai-characters/SILVER_MAGE_001"
        headers = {"Authorization": f"Bearer {token}"}
        
        update_data = {
            "characterType": "PLAYER",
            "level": 3,
            "skills": '["奥术", "欺瞒", "游说"]',
            "knownSpells": '["FIRE_BOLT", "MAGIC_MISSIILE", "SLEEP", "DISGUISE_SELF", "MIRROR_IMAGE", "SCORCHING_RAY", "SHATTER", "COUNTERSPELL"]',
            "description": "【体态】身高约165cm，身形纤细修长。银灰色长发及腰，黑色猫耳位于头顶。苍白色肌肤透着淡淡银光。\n【着装】黑色露肩礼服，红色魔法纹路，金色滚边。黑色颈圈配血红宝石吊坠。左黑右白过膝袜。\n【AI设定】拥有提夫林血脉的术士，魔法源自混沌之力。性格慵懒优雅，好奇心强且傲娇。擅长火系和幻术魔法。猫耳可感知魔法波动。"
        }
        
        resp = requests.put(update_url, json=update_data, headers=headers, timeout=10)
        print(f"\n更新角色状态: {resp.status_code}")
        print(f"更新响应: {json.dumps(resp.json(), ensure_ascii=False)}")
        
        # 验证更新
        resp = requests.get(f"{base_url}/api/ai-characters/SILVER_MAGE_001", headers=headers, timeout=10)
        if resp.status_code == 200:
            char = resp.json()
            print(f"\n验证角色信息:")
            print(f"  名称: {char.get('name')}")
            print(f"  类型: {char.get('characterType')}")
            print(f"  等级: {char.get('level')}")
            print(f"  技能: {char.get('skills')}")
    else:
        print("登录失败")
        
except Exception as e:
    print(f"错误: {e}")
