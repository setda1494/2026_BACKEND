#!/usr/bin/env python3
"""Local-only recovery-code HTTP smoke; creates one disposable user and never prints secrets."""
import argparse
import html
import http.cookiejar
import re
import secrets
import urllib.error
import urllib.parse
import urllib.request

parser = argparse.ArgumentParser()
parser.add_argument('--url', default='http://127.0.0.1:8080')
args = parser.parse_args()
url = urllib.parse.urlparse(args.url)
if url.scheme != 'http' or url.hostname not in ('127.0.0.1', 'localhost') or url.path not in ('', '/') or url.username or url.password:
    parser.error('Only local HTTP is allowed.')
base = args.url.rstrip('/')

class Session:
    def __init__(self):
        self.opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
    def get(self, path):
        with self.opener.open(base + path, timeout=10) as response:
            self.last_url = response.url
            return response.read().decode()
    def post(self, path, data, page):
        token = html.unescape(re.search(r'name="_csrf" value="([^"]+)"', self.get(page)).group(1))
        request = urllib.request.Request(base + path, urllib.parse.urlencode({**data, '_csrf': token}).encode())
        with self.opener.open(request, timeout=10) as response:
            self.last_url = response.url
            return response.read().decode()

email = 'recovery-' + secrets.token_hex(8) + '@example.com'
password, replacement = secrets.token_urlsafe(18), secrets.token_urlsafe(18)
owner, old_session, recovery = Session(), Session(), Session()
owner.post('/register', {'email': email, 'name': '복구 HTTP 검증', 'password': password}, '/register')
for session in (owner, old_session):
    session.post('/login', {'username': email, 'password': password}, '/login')
page = owner.post('/profile/recovery', {'currentPassword': password}, '/profile/recovery')
code = re.search(r'id="recovery-code"[^>]*>([^<]+)', page).group(1).strip()
assert len(code) == 43
assert email in recovery.post('/account/find-email', {'code': code}, '/account/find-email')
print('PASS: real-session code issuance and verified email lookup')
recovery.post('/account/reset-with-code', {'code': code, 'password': replacement, 'confirmPassword': replacement}, '/account/reset-with-code')
old_session.get('/profile')
assert '/login' in old_session.last_url
try:
    recovery.post('/account/find-email', {'code': code}, '/account/find-email')
    raise AssertionError('Consumed code remained usable')
except urllib.error.HTTPError as error:
    assert error.code == 400
fresh = Session()
fresh.post('/login', {'username': email, 'password': replacement}, '/login')
assert '복구 HTTP 검증' in fresh.get('/profile')
print('PASS: one-use password reset, old-session invalidation and new-password login')
print('PASS: local recovery smoke (no SMTP or external messages sent)')
