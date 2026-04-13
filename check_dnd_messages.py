# 检查 DND 消息是否有重复
import requests
import json

session_id = "dnd-c9449242"
url = f"http://localhost:8080/api/dnd/sessions/{session_id}/messages"

try:
    resp = requests.get(url, timeout=10)
    data = resp.json()

    if data.get("code") == 200:
        messages = data.get("data", [])

        # 按 characterId 和 content 分组查找完全相同的消息
        seen = {}
        duplicates = []

        for i, msg in enumerate(messages):
            key = (msg.get("characterId"), msg.get("characterName"), msg.get("content"))
            if key in seen:
                duplicates.append({
                    "index": i,
                    "prev_index": seen[key],
                    "characterId": msg.get("characterId"),
                    "characterName": msg.get("characterName"),
                    "content_preview": msg.get("content", "")[:100]
                })
            else:
                seen[key] = i

        print(f"总消息数: {len(messages)}")
        print(f"重复消息数: {len(duplicates)}")

        if duplicates:
            print("\n重复消息列表:")
            for dup in duplicates[:10]:  # 只显示前10个
                print(f"  索引 {dup['index']} 与 索引 {dup['prev_index']} 重复: {dup['characterName']} - {dup['content_preview'][:50]}...")

        # 显示最近10条消息
        print("\n最近10条消息:")
        for i, msg in enumerate(messages[-10:]):
            actual_index = len(messages) - 10 + i
            print(f"  [{actual_index}] {msg.get('characterName')} ({msg.get('characterType')}): {msg.get('content', '')[:60]}...")
    else:
        print(f"API 错误: {data}")

except Exception as e:
    print(f"请求失败: {e}")
