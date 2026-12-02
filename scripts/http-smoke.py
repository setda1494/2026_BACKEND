#!/usr/bin/env python3
"""Local-only HTTP persistence check. The state contains disposable test credentials; never commit it."""
import argparse
import html
import http.cookiejar
import json
import os
from pathlib import Path
import re
import secrets
import urllib.parse
import urllib.request

parser = argparse.ArgumentParser()
parser.add_argument('phase', choices=['create', 'verify'])
parser.add_argument('--url', default='http://127.0.0.1:8080')
parser.add_argument('--state', default='output/http-smoke.json')
args = parser.parse_args()
url = urllib.parse.urlparse(args.url)
if url.scheme != 'http' or url.hostname not in ('127.0.0.1', 'localhost') or url.path not in ('', '/') or url.username or url.password:
    parser.error('Only a local HTTP server is allowed.')
base = args.url.rstrip('/')
state_path = Path(args.state)
if '.git' in state_path.parts:
    parser.error('Do not store test state in Git metadata.')
opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))

def get(path):
    with opener.open(base + path, timeout=10) as response:
        assert response.status == 200, path
        return response.read().decode('utf-8')

def post(path, data, token_page):
    match = re.search(r'name="_csrf" value="([^"]+)"', token_page)
    assert match, 'CSRF token missing'
    fields = {**data, '_csrf': html.unescape(match.group(1))}
    request = urllib.request.Request(base + path, urllib.parse.urlencode(fields).encode(), method='POST')
    with opener.open(request, timeout=10) as response:
        assert response.status == 200, path
        return response.read().decode('utf-8')

if args.phase == 'create':
    if state_path.exists():
        parser.error('State file already exists. Use a new --state path to preserve the previous run.')
    suffix = secrets.token_hex(6)
    state = {'email': 'smoke-' + suffix + '@example.com', 'password': secrets.token_urlsafe(20), 'title': '재시작 저장 확인 ' + suffix}
    post('/register', {'email': state['email'], 'name': 'HTTP 검증 계정', 'password': state['password']}, get('/register'))
else:
    state = json.loads(state_path.read_text())
page = post('/login', {'username': state['email'], 'password': state['password']}, get('/login'))
assert 'HTTP 검증 계정' in page, 'Real session login failed'
if args.phase == 'create':
    from datetime import datetime, timedelta
    post('/items', {'kind': 'TODO', 'title': state['title'], 'dueAt': (datetime.now() + timedelta(days=2)).strftime('%Y-%m-%dT18:00'), 'priority': 'HIGH', 'status': 'PLANNED', 'notes': '독립 HTTP 요청과 파일 DB 재시작 검증'}, get('/items/new?kind=TODO'))
    state_path.parent.mkdir(parents=True, exist_ok=True)
    descriptor = os.open(state_path, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
    with os.fdopen(descriptor, 'w') as target:
        json.dump(state, target)
assert state['title'] in get('/items?kind=TODO'), 'Saved item missing'
print('PASS:', args.phase, 'real session and file-backed item persistence')
