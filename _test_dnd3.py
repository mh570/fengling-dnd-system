import requests, json, sys, re
sys.stdout.reconfigure(encoding='utf-8')

base = 'http://localhost:8080/api'
r = requests.post(f'{base}/auth/login', json={'username': 'admin', 'password': 'admin123'})
token = r.json()['data']['token']
h = {'Authorization': f'Bearer {token}'}

# Get session
r2 = requests.get(f'{base}/dnd/sessions', headers=h, timeout=10)
sid = r2.json()['data'][0]['sessionId']

# Call DND chat - check if it uses real AI
r3 = requests.post(f'{base}/dnd/chat', headers=h, json={
    'sessionId': sid, 'message': '说一个笑话'
}, timeout=60, stream=True)

full_content = ''
character_info = ''
for line in r3.iter_lines():
    if line:
        decoded = line.decode('utf-8', 'replace')
        if '[DONE]' in decoded:
            break
        try:
            # Extract JSON from data: prefix
            json_str = decoded.replace('data:', '').strip()
            obj = json.loads(json_str)
            content = obj.get('content', '')
            character_info = f"{obj.get('characterName','')}({obj.get('characterType','')})"
            full_content += content
        except:
            pass

print(f'Character: {character_info}')
print(f'Full content length: {len(full_content)}')
print(f'Content:\n{full_content}')
print(f'\nIs local fallback: {"application.yml" in full_content}')
