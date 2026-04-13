import requests, json, sys
sys.stdout.reconfigure(encoding='utf-8')

base = 'http://localhost:8080/api'
r = requests.post(f'{base}/auth/login', json={'username': 'admin', 'password': 'admin123'})
token = r.json()['data']['token']
h = {'Authorization': f'Bearer {token}'}

# Test with different keywords
for kw in ['周杰伦', 'jay', 'love', '1', 'test']:
    try:
        r2 = requests.get(f'{base}/music/search', params={'keyword': kw, 'page': 1, 'pageSize': 5}, headers=h, timeout=10)
        data = r2.json()
        print(f'  Search "{kw}": code={data["code"]}, songs={len(data.get("data", []))}')
    except Exception as e:
        print(f'  Search "{kw}": ERROR {e}')

# Also test play URL endpoint
print('\n=== Test play URL ===')
r3 = requests.get(f'{base}/music/play-url', params={'hash': '90a7ad0f993f07648560f81b162d144f'}, headers=h, timeout=10)
print(f'Play URL status: {r3.status_code}')
print(f'Play URL response: {json.dumps(r3.json(), ensure_ascii=False)[:500]}')
