#!/usr/bin/env python3
"""Save this project's service settings locally without echoing secrets."""
import argparse
import getpass
import json
import os
from pathlib import Path
import re
import tempfile

parser = argparse.ArgumentParser()
choice = parser.add_mutually_exclusive_group(required=True)
choice.add_argument('--mail', action='store_true', help='Configure Gmail SMTP interactively')
choice.add_argument('--tunnel', action='store_true', help='Save a Cloudflare Tunnel token interactively')
choice.add_argument('--kasi', action='store_true', help='Save the public-data holiday key without echoing it')
args = parser.parse_args()
root = Path(__file__).resolve().parent.parent
private = root / '.runtime'
if private.is_symlink():
    parser.error('Refusing a symlink settings directory.')
private.mkdir(mode=0o700, exist_ok=True)
private.chmod(0o700)

def save(target, text):
    if target.is_symlink():
        parser.error('Refusing a symlink settings file.')
    descriptor, name = tempfile.mkstemp(dir=private)
    try:
        with os.fdopen(descriptor, 'w') as output:
            output.write(text)
        os.chmod(name, 0o600)
        os.replace(name, target)
    finally:
        if os.path.exists(name):
            os.unlink(name)

if args.mail:
    email = input('메일을 발송할 Gmail/Google 계정 이메일: ').strip()
    if len(email) > 254 or not re.fullmatch(r'[^\s@]+@[^\s@]+\.[^\s@]+', email):
        parser.error('이메일 형식을 확인하세요.')
    password = getpass.getpass('Google 앱 비밀번호 16자리 (화면에 표시되지 않음): ').replace(' ', '')
    if not re.fullmatch(r'[A-Za-z0-9]{16}', password):
        parser.error('일반 계정 비밀번호가 아닌 16자리 앱 비밀번호를 입력하세요.')
    save(private / 'mail.json', json.dumps({'SMTP_HOST': 'smtp.gmail.com', 'SMTP_PORT': '587', 'SMTP_USERNAME': email, 'SMTP_FROM': email, 'SMTP_PASSWORD': password, 'RECOVERY_MAIL_ENABLED': 'true'}, indent=2) + '\n')
    print('SMTP 설정을 프로젝트 전용 비공개 파일(0600)에 저장했습니다. 서버 재시작 후 적용됩니다.')
elif args.tunnel:
    token = getpass.getpass('Cloudflare Tunnel 토큰 값만 입력 (명령 전체를 붙이지 마세요): ').strip()
    if not re.fullmatch(r'[A-Za-z0-9._~+/=\-]{20,4096}', token):
        parser.error('토큰 형식을 확인하세요. 토큰을 채팅에 보내지 마세요.')
    save(private / 'cloudflare-token', token + '\n')
    print('Tunnel 토큰을 프로젝트 전용 비공개 파일(0600)에 저장했습니다. 터널은 아직 연결하지 않았습니다.')
else:
    key = getpass.getpass('특일정보 일반 인증키(Decoding)를 입력하세요 (화면에 표시되지 않음): ').strip()
    if not re.fullmatch(r'[A-Za-z0-9%+/=_~.\-]{20,2048}', key):
        parser.error('인증키 값만 입력하세요. 키를 채팅에 보내지 마세요.')
    save(private / 'kasi-key', key + '\n')
    print('특일정보 키를 프로젝트 비공개 파일(0600)에 저장했습니다. 실제 연결 검증은 별도로 진행합니다.')
