import requests, json, sys
sys.stdout.reconfigure(encoding='utf-8')

base = 'http://localhost:8080/api'
r = requests.post(f'{base}/auth/login', json={'username': 'admin', 'password': 'admin123'})
token = r.json()['data']['token']
h = {'Authorization': f'Bearer {token}'}

# Test DND chat again and capture full output
r2 = requests.get(f'{base}/dnd/sessions', headers=h, timeout=10)
sessions = r2.json()['data']
sid = sessions[0]['sessionId']
print(f'Session: {sid}')

r3 = requests.post(f'{base}/dnd/chat', headers=h, json={
    'sessionId': sid, 'message': '你好'
}, timeout=60, stream=True)
print(f'Status: {r3.status_code}')
full = ''
for line in r3.iter_lines():
    if line:
        decoded = line.decode('utf-8', 'replace')
        full += decoded
        if '[DONE]' not in decoded:
            print(f'  << {decoded[:200]}')

# Check if it's local fallback
if '如需完整 AI 体验' in full or '请在 application.yml 中配置' in full:
    print('\n*** DND is using LOCAL FALLBACK (AI API not working) ***')
else:
    print('\n*** DND is using AI API ***')

# Test qwen directly
print('\n=== Direct qwen test ===')
r4 = requests.post(f'{base}/chat/stream', headers=h, json={
    'message': '说你好', 'conversationId': 'test-dnd-check', 'provider': 'qwen'
}, timeout=30, stream=True)
for line in r4.iter_lines():
    if line:
        decoded = line.decode('utf-8', 'replace')
        if 'data:' in decoded and '[DONE]' not in decoded:
            print(f'  << {decoded[:200]}')
