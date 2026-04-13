import requests, json, sys
sys.stdout.reconfigure(encoding='utf-8')

base = 'http://localhost:8080/api'
r = requests.post(f'{base}/auth/login', json={'username': 'admin', 'password': 'admin123'})
token = r.json()['data']['token']
h = {'Authorization': f'Bearer {token}'}

# 1. Music search - Chinese keyword
print('=== 1. Music Search (Chinese) ===')
r1 = requests.get(f'{base}/music/search', params={'keyword': '周杰伦', 'page': 1, 'pageSize': 3}, headers=h, timeout=10)
data1 = r1.json()
songs = data1.get('data', [])
print(f'Status: {r1.status_code}, Code: {data1["code"]}, Songs: {len(songs)}')
for s in songs[:3]:
    print(f'  - {s.get("name","?")} / {s.get("artist","?")}')

# 2. Music search - English keyword (should still work)
print('\n=== 2. Music Search (English) ===')
r2 = requests.get(f'{base}/music/search', params={'keyword': 'love', 'page': 1, 'pageSize': 3}, headers=h, timeout=10)
data2 = r2.json()
songs2 = data2.get('data', [])
print(f'Songs: {len(songs2)}')
for s in songs2[:3]:
    print(f'  - {s.get("name","?")} / {s.get("artist","?")}')

# 3. CPU History
print('\n=== 3. CPU History ===')
r3 = requests.get(f'{base}/system/cpu-history', params={'limit': 5}, headers=h, timeout=10)
data3 = r3.json()
records = data3.get('data', [])
print(f'Records: {len(records)}')
for rec in records:
    print(f'  {rec.get("timestamp","?")} CPU={rec.get("cpuUsage","?")}% MEM={rec.get("memoryUsage","?")}%')

# 4. DND Chat
print('\n=== 4. DND Chat ===')
r4 = requests.get(f'{base}/dnd/sessions', headers=h, timeout=10)
sessions = r4.json()['data']
if sessions:
    sid = sessions[0]['sessionId']
    r5 = requests.post(f'{base}/dnd/chat', headers=h, json={
        'sessionId': sid, 'message': '你好，请继续'
    }, timeout=60, stream=True)
    print(f'Chat status: {r5.status_code}')
    content = ''
    is_local = False
    for line in r5.iter_lines():
        if line:
            decoded = line.decode('utf-8', 'replace')
            if '[DONE]' in decoded:
                break
            content += decoded
            if 'application.yml' in decoded:
                is_local = True
    if is_local:
        print('  Result: LOCAL FALLBACK')
    else:
        print(f'  Result: AI RESPONSE (length={len(content)})')
else:
    print('  No sessions')

print('\n=== ALL TESTS DONE ===')
