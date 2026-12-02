#!/usr/bin/env python3
"""Exercise the running local app through real sessions, SSE, notifications and optional local AI."""
import argparse
from datetime import datetime, timedelta
import html
import http.cookiejar
import json
import re
import secrets
import urllib.error
import urllib.parse
import urllib.request

parser = argparse.ArgumentParser()
parser.add_argument('--url', default='http://127.0.0.1:8080')
parser.add_argument('--ai', action='store_true', help='Also generate one real local Ollama recommendation')
args = parser.parse_args()
parsed = urllib.parse.urlparse(args.url)
if parsed.scheme != 'http' or parsed.hostname not in ('localhost', '127.0.0.1') or parsed.path not in ('', '/') or parsed.username or parsed.password:
    parser.error('Only a local application URL is allowed.')
base = args.url.rstrip('/')

class Session:
    def __init__(self, name):
        self.open = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
        self.email = secrets.token_hex(8) + '@example.com'
        password = secrets.token_urlsafe(18)
        self.post('/register', {'email': self.email, 'name': name, 'password': password}, '/register')
        self.post('/login', {'username': self.email, 'password': password}, '/login')

    def get(self, path):
        with self.open.open(base + path, timeout=10) as response:
            return response.read().decode()

    def post(self, path, fields, page, as_json=False, timeout=10):
        token = html.unescape(re.search(r'name="_csrf" value="([^"]+)"', self.get(page)).group(1))
        if as_json:
            data = json.dumps(fields).encode()
            headers = {'Content-Type': 'application/json', 'X-CSRF-TOKEN': token}
        else:
            data = urllib.parse.urlencode({**fields, '_csrf': token}).encode()
            headers = {'Content-Type': 'application/x-www-form-urlencoded'}
        with self.open.open(urllib.request.Request(base + path, data=data, headers=headers), timeout=timeout) as response:
            self.last_url = response.url
            return response.read().decode()

owner, member = Session('스모크 팀장'), Session('스모크 팀원')
page = owner.post('/teams', {'name': '실시간 검증 팀', 'deadline': '2026-12-31', 'description': '격리된 HTTP 검증 데이터'}, '/teams/new')
team = re.search(r'/teams/(\d+)$', owner.last_url).group(1)
code = re.search(r'class="invite-code">([^<]+)', page).group(1)
member.post('/teams/join', {'code': code}, '/teams')
chat_url = '/teams/' + team + '/chat'
stream = member.open.open(base + '/teams/' + team + '/events', timeout=10)
message = 'SSE 전송 확인 ' + secrets.token_hex(4)
saved = json.loads(owner.post('/teams/' + team + '/messages', {'body': message}, chat_url, as_json=True))
received = False
while not received:
    line = stream.readline().decode()
    if not line:
        raise AssertionError('SSE ended before receiving message')
    if line.startswith('data:'):
        try:
            rows = json.loads(line[5:])
        except json.JSONDecodeError:
            continue
        if isinstance(rows, list):
            received = any(row['body'] == message for row in rows)
assert saved['body'] == message
print('PASS: real two-session persisted chat and SSE delivery')
page = owner.get('/teams/' + team)
member_id = re.search(r'/members/(\d+)/remove', page).group(1)
owner.post('/teams/' + team + '/members/' + member_id + '/remove', {}, '/teams/' + team)
while True:
    line = stream.readline().decode()
    if 'event:access-revoked' in line:
        break
    if not line:
        raise AssertionError('Expected membership revocation event')
stream.close()
try:
    member.get('/teams/' + team + '/messages')
    raise AssertionError('Removed member retained access')
except urllib.error.HTTPError as error:
    assert error.code == 404
print('PASS: live membership revocation and subsequent HTTP 404')
owner.post('/items', {'kind': 'TODO', 'title': '내일 발표 자료 정리', 'dueAt': (datetime.now() + timedelta(hours=1)).strftime('%Y-%m-%dT%H:%M'), 'priority': 'HIGH', 'status': 'PLANNED'}, '/items/new')
feed = json.loads(owner.get('/notifications/feed'))
assert feed['unread'] >= 1
owner.post('/notifications/read-all', {}, '/notifications')
assert json.loads(owner.get('/notifications/feed'))['unread'] == 0
print('PASS: deadline notifications and persisted read-all')
if args.ai:
    result = owner.post('/recommendations', {}, '/recommendations', timeout=120)
    assert '추천 결과' in result and '제안 시간' in result
    print('PASS: real local qwen3:8b recommendation rendered from owned task')
print('PASS: local-only extended-feature smoke flow')
