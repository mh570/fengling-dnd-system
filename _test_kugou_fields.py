import requests, json, sys
sys.stdout.reconfigure(encoding='utf-8')

# Check actual field names from kugou API
r = requests.get('https://mobileservice.kugou.com/api/v3/search/song', params={
    'keyword': '欢乐颂', 'page': 1, 'pagesize': 2, 'plat': 0, 'version': 11666
}, timeout=10)
data = r.json()
info = data.get('data', {}).get('info', [])
if info:
    song = info[0]
    print('=== First song fields ===')
    for key in song.keys():
        val = song[key]
        if isinstance(val, str) and len(val) > 50:
            val = val[:50] + '...'
        print(f'  {key}: {val}')
    print(f'\n singername field: {song.get("singername", "MISSING")}')
    print(f' songname field: {song.get("songname", "MISSING")}')
    print(f' hash field: {song.get("hash", "MISSING")}')
    print(f' duration field: {song.get("duration", "MISSING")}')
    print(f' album_id field: {song.get("album_id", "MISSING")}')
else:
    print('No results')
