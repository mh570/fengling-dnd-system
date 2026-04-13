"""DND API功能测试"""
import requests
import json

base_url = 'http://localhost:8080/api'

# 登录
print('1. 登录测试...')
resp = requests.post(f'{base_url}/auth/login', json={'username': 'admin', 'password': 'admin123'})
print(f'   状态码: {resp.status_code}')
data = resp.json()
token = data.get('data', {}).get('token', '')
print(f'   Token获取成功: {token[:30]}...')

if not token:
    print('   Token获取失败!')
    exit(1)

headers = {'Authorization': f'Bearer {token}'}

# 测试DND会话列表
print('\n2. 获取DND会话列表...')
resp = requests.get(f'{base_url}/dnd/sessions', headers=headers)
print(f'   状态码: {resp.status_code}')
sessions = resp.json()
if isinstance(sessions, list):
    print(f'   会话数量: {len(sessions)}')
    for s in sessions:
        print(f'   - {s.get("name", "unnamed")} (ID: {s.get("sessionId", "?")})')
else:
    print(f'   响应: {sessions}')

# 测试角色列表
print('\n3. 获取角色列表...')
resp = requests.get(f'{base_url}/dnd/characters', headers=headers)
print(f'   状态码: {resp.status_code}')
chars = resp.json()
if isinstance(chars, list):
    print(f'   角色数量: {len(chars)}')
    for c in chars[:5]:
        print(f'   - {c.get("name", "unnamed")} (ID: {c.get("characterId", "?")})')
else:
    print(f'   响应: {chars}')

# 创建会话
print('\n4. 创建新会话...')
new_session = {
    'name': 'API测试会话',
    'dmId': 1,
    'description': '通过API创建的测试会话'
}
resp = requests.post(f'{base_url}/dnd/sessions', json=new_session, headers=headers)
print(f'   状态码: {resp.status_code}')
if resp.status_code in [200, 201]:
    new_data = resp.json()
    print(f'   创建成功: {json.dumps(new_data, ensure_ascii=False)[:200]}')
    session_id = new_data.get('sessionId') or new_data.get('id')
else:
    print(f'   响应: {resp.text}')
    session_id = None

# 测试地图列表（如果有会话）
if session_id:
    print(f'\n5. 获取会话 {session_id} 的地图...')
    resp = requests.get(f'{base_url}/dnd/maps/session/{session_id}', headers=headers)
    print(f'   状态码: {resp.status_code}')
    maps = resp.json()
    if isinstance(maps, list):
        print(f'   地图数量: {len(maps)}')
    else:
        print(f'   响应: {maps}')

print('\nAPI测试完成!')
