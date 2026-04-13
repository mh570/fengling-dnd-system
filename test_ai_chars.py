import requests
import json

# 登录获取token
resp = requests.post('http://localhost:8080/api/auth/login', json={'username': 'admin', 'password': 'admin123'})
print('登录响应:', resp.status_code, resp.text[:200])
token = resp.json().get('data', {}).get('token', '')
if not token:
    token = resp.json().get('token', '')
print('Token:', token[:30] if token else 'None')
headers = {'Authorization': f'Bearer {token}'}

# 获取AI角色列表
print()
print('获取AI角色列表...')
resp = requests.get('http://localhost:8080/api/ai-characters', headers=headers)
print(f'状态码: {resp.status_code}')
print('响应:', resp.text[:500])
