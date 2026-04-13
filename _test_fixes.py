import requests, json, sys
sys.stdout.reconfigure(encoding='utf-8')

# 1. Login
r = requests.post('http://localhost:8080/api/auth/login', json={'username':'admin','password':'admin123'})
token = json.loads(r.text)['data']['token']
print(f'=== 1. Login: {r.status_code} OK ===')

h = {'Authorization': f'Bearer {token}'}

# 2. DND sessions (correct path /api/dnd/sessions)
r2 = requests.get('http://localhost:8080/api/dnd/sessions', headers=h)
print(f'=== 2. DND sessions: {r2.status_code} - {r2.text[:100]} ===')

# 3. DND characters
r3 = requests.get('http://localhost:8080/api/dnd/characters', headers=h)
print(f'=== 3. DND characters: {r3.status_code} - {r3.text[:100]} ===')

# 4. AI chat with qwen (should NOT return local fallback)
r4 = requests.post('http://localhost:8080/api/chat/stream',
    headers={**h, 'Content-Type':'application/json'},
    json={'message':'1+1=?','conversationId':'test-verify-2','provider':'qwen'},
    stream=True, timeout=30)
lines = [l for l in r4.iter_lines() if l]
print(f'=== 4. AI chat (qwen): status={r4.status_code}, lines={len(lines)} ===')
for l in lines[:5]:
    print(f'  {l.decode("utf-8","replace")[:120]}')

# 5. Verify old broken path returns 404
r5 = requests.get('http://localhost:8080/api/api/dnd/sessions', headers=h)
print(f'=== 5. Old broken path /api/api/dnd: {r5.status_code} (should be 404) ===')
