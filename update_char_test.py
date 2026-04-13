import requests
import json

# 登录获取 Token
login_url = "http://8.210.58.98:8080/api/auth/login"
login_data = {"username": "admin", "password": "admin123"}

try:
    resp = requests.post(login_url, json=login_data, timeout=5)
    print(f"登录状态: {resp.status_code}")
    result = resp.json()
    print(f"登录响应: {json.dumps(result, ensure_ascii=False)}")
    
    if result.get("code") == 200 and result.get("data"):
        token = result["data"].get("token")
        print(f"\n获取到 Token: {token[:50]}...")
        
        # 更新银月角色
        update_url = "http://8.210.58.98:8080/api/ai-characters/SILVER_MAGE_001"
        headers = {"Authorization": f"Bearer {token}"}
        
        update_data = {
            "characterType": "PLAYER",
            "level": 3,
            "skills": '["奥术", "欺瞒", "游说"]',
            "knownSpells": '["FIRE_BOLT", "MAGIC_MISSILE", "SLEEP", "DISGUISE_SELF", "MIRROR_IMAGE", "SCORCHING_RAY", "SHATTER", "COUNTERSPELL"]',
            "description": "【体态】身高约165cm，身形纤细修长，站立时呈A字姿态，双臂自然展开约170cm，五指张开如绽放的花瓣。肌肤呈苍白色调，透着淡淡的银光。\n\n【发色】银灰色波浪长发，发丝如液态月光般流动，长度及腰，发梢微微卷曲。发间隐约闪烁微光，如同星尘点缀。\n\n【猫耳】一对黑色的猫耳位于头顶，耳朵内侧呈粉红色，毛绒绒的质感，在情绪激动时会轻轻颤动。\n\n【着装】黑色露肩礼服，剪裁贴身勾勒出纤细腰线。裙摆及膝，两侧开衩。礼服上有红色线条装饰，勾勒出神秘的魔法纹路。金色滚边装饰领口、袖口和裙摆。黑色颈圈紧贴锁骨，中央镶嵌一颗血红色的红宝石吊坠。\n\n【腿部】左腿穿着黑色过膝袜，右腿穿着白色过膝袜，形成鲜明对比。脚穿黑色长靴，靴筒高至膝下。\n\n【背景】纯净的翠绿色背景，如同幽暗森林的光斑。\n\n【AI设定】作为主角的你是一位拥有提夫林血脉的术士，你的魔法源自血脉中的混沌之力。你性格慵懒优雅，带着猫科动物特有的好奇心和傲娇。在战斗中你偏好远程法术攻击，擅长使用火系和幻术魔法。你的猫耳不仅是装饰，还能感知周围的魔法波动。"
        }
        
        resp = requests.put(update_url, json=update_data, headers=headers, timeout=5)
        print(f"\n更新角色状态: {resp.status_code}")
        print(f"更新响应: {json.dumps(resp.json(), ensure_ascii=False)}")
    else:
        print("登录失败")
        
except Exception as e:
    print(f"错误: {e}")
