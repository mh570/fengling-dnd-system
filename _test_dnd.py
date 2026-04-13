import requests, json, sys
sys.stdout.reconfigure(encoding='utf-8')

base = 'http://localhost:8080/api'
r = requests.post(f'{base}/auth/login', json={'username': 'admin', 'password': 'admin123'})
token = r.json()['data']['token']
h = {'Authorization': f'Bearer {token}'}

# Check sessions raw data
r2 = requests.get(f'{base}/dnd/sessions', headers=h, timeout=10)
print('Sessions raw:')
data = r2.json()
print(json.dumps(data, ensure_ascii=False, indent=2)[:2000])

sessions = data.get('data', [])
if sessions:
    sid = sessions[0].get('sessionId')
    print(f'\nUsing sessionId: {sid} (type={type(sid).__name__})')
    
    # Try with actual sessionId
    r3 = requests.post(f'{base}/dnd/chat', headers=h, json={
        'sessionId': sid, 'message': '你好'
    }, timeout=30, stream=True)
    print(f'\nChat with sessionId={sid}: status={r3.status_code}')
    for line in r3.iter_lines():
        if line:
            print(f'  << {line.decode("utf-8", "replace")[:300]}')
else:
    print('No sessions, checking DB...')
    # Check what sessions exist
    r4 = requests.get(f'{base}/dnd/characters', headers=h, timeout=10)
    print(f'Characters: {json.dumps(r4.json(), ensure_ascii=False)[:500]}')
