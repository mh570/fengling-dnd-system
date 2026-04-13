import requests, json, sys, urllib.parse
sys.stdout.reconfigure(encoding='utf-8')

base = 'http://localhost:8080/api'
r = requests.post(f'{base}/auth/login', json={'username': 'admin', 'password': 'admin123'})
token = r.json()['data']['token']
h = {'Authorization': f'Bearer {token}'}

# Test URL-encoded Chinese
kw = '周杰伦'
encoded = urllib.parse.quote(kw)
print(f'Keyword: {kw} -> encoded: {encoded}')

# Direct call to kugou with same encoding
r2 = requests.get(f'https://mobileservice.kugou.com/api/v3/search/song?keyword={encoded}&page=1&pagesize=5&plat=0&version=11666', timeout=10)
data = r2.json()
songs = data.get('data', {}).get('info', [])
print(f'Kugou direct (URL-encoded): {len(songs)} songs')

# Call backend with Chinese
r3 = requests.get(f'{base}/music/search', params={'keyword': kw, 'page': 1, 'pageSize': 5}, headers=h, timeout=10)
data3 = r3.json()
print(f'Backend with Chinese param: {len(data3.get("data", []))} songs')

# Call backend with explicit UTF-8 encoding
r4 = requests.get(f'{base}/music/search', params={'keyword': '周杰伦'.encode('utf-8')}, headers=h, timeout=10)
data4 = r4.json()
print(f'Backend with bytes param: {len(data4.get("data", []))} songs')

# Check if backend receives correct keyword via GET
r5 = requests.get(f'{base}/music/search?keyword=%E5%91%A8%E6%9D%B0%E4%BC%A6&page=1&pageSize=5', headers=h, timeout=10)
data5 = r5.json()
print(f'Backend with raw URL-encoded: {len(data5.get("data", []))} songs')
