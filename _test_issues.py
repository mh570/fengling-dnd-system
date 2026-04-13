import requests, json, sys
sys.stdout.reconfigure(encoding='utf-8')

base = 'http://localhost:8080/api'

# 1. Login
r = requests.post(f'{base}/auth/login', json={'username': 'admin', 'password': 'admin123'})
token = r.json()['data']['token']
h = {'Authorization': f'Bearer {token}'}

# 2. Test music search
print('=== Music Search Test ===')
try:
    r2 = requests.get(f'{base}/music/search', params={'keyword': '欢乐颂'}, headers=h, timeout=10)
    print(f'Status: {r2.status_code}')
    data = r2.json()
    print(f'Response code: {data.get("code")}')
    print(f'Message: {data.get("message", "")}')
    songs = data.get('data', [])
    print(f'Songs found: {len(songs)}')
    if songs:
        for s in songs[:3]:
            print(f'  - {s.get("name", "?")} / {s.get("artist", "?")}')
    else:
        print(f'Full response: {json.dumps(data, ensure_ascii=False)[:500]}')
except Exception as e:
    print(f'Error: {e}')

# 3. Test DND chat
print('\n=== DND Chat Test ===')
try:
    # First check sessions
    r3 = requests.get(f'{base}/dnd/sessions', headers=h, timeout=10)
    sessions = r3.json().get('data', [])
    print(f'Sessions: {len(sessions)}')
    if sessions:
        sid = sessions[0]['id']
        print(f'Using session: {sid}')
        r4 = requests.post(f'{base}/dnd/chat', headers=h, json={
            'sessionId': sid, 'message': '你好，我想探索这个房间'
        }, timeout=30, stream=True)
        print(f'Chat status: {r4.status_code}')
        print(f'Content-Type: {r4.headers.get("content-type", "")}')
        for line in r4.iter_lines():
            if line:
                print(f'  << {line.decode("utf-8", "replace")[:200]}')
    else:
        print('No sessions found, creating one...')
        r5 = requests.post(f'{base}/dnd/sessions', headers=h, json={'name': '测试会话'}, timeout=10)
        print(f'Create session: {r5.status_code} {r5.text[:200]}')
except Exception as e:
    print(f'Error: {e}')

# 4. Test music search with direct keyword
print('\n=== Music Search - direct API call ===')
try:
    r6 = requests.get('https://mobileservice.kugou.com/api/v3/search/song', params={
        'keyword': '欢乐颂', 'page': 1, 'pagesize': 5, 'plat': 0, 'version': 11666
    }, timeout=10)
    print(f'Kugou direct status: {r6.status_code}')
    data6 = r6.json()
    print(f'Kugou response: {json.dumps(data6, ensure_ascii=False)[:500]}')
except Exception as e:
    print(f'Kugou direct error: {e}')
