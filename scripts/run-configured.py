#!/usr/bin/env python3
"""Run only this project, optionally restarting its recorded process and using its HTTPS domain."""
import argparse
import hashlib
import re
import shlex
import json
import os
from pathlib import Path
import signal
import subprocess
import time

parser = argparse.ArgumentParser()
parser.add_argument('--public', action='store_true', help='Use HTTPS campus.setda1494.dev behind local Cloudflare Tunnel')
parser.add_argument('--restart', action='store_true', help='Stop only the verified project process recorded in output/local-server.pid')
args = parser.parse_args()
root = Path(__file__).resolve().parent.parent
jar = root / 'build/libs/university-life-platform-0.1.0.jar'
if not jar.is_file():
    parser.error('실행 JAR가 없습니다. ./scripts/gradle.sh bootJar 를 실행하세요.')
private = root / '.runtime'
settings = private / 'mail.json'
environment = os.environ.copy()
if private.is_symlink() or settings.is_symlink():
    parser.error('Refusing symlink settings.')
if settings.exists():
    if settings.stat().st_mode & 0o077:
        parser.error('메일 설정 파일은 0600 권한이어야 합니다.')
    config = json.loads(settings.read_text())
    allowed = {'SMTP_HOST', 'SMTP_PORT', 'SMTP_USERNAME', 'SMTP_FROM', 'SMTP_PASSWORD', 'RECOVERY_MAIL_ENABLED'}
    if set(config) - allowed or not all(isinstance(value, str) for value in config.values()):
        parser.error('메일 설정 형식이 올바르지 않습니다.')
    environment.update(config)
holiday_key = private / 'kasi-key'
if holiday_key.is_symlink():
    parser.error('Refusing a symlink holiday key.')
if holiday_key.exists():
    if not holiday_key.is_file() or holiday_key.stat().st_mode & 0o077:
        parser.error('특일정보 키 파일은 일반 파일이며 0600 권한이어야 합니다.')
    value = holiday_key.read_text().strip()
    if not re.fullmatch(r'[A-Za-z0-9%+/=_~.\-]{20,2048}', value):
        parser.error('특일정보 키 파일 형식을 확인하세요. 값은 출력하지 않았습니다.')
    environment['KASI_SERVICE_KEY'] = value
if args.public:
    environment['SPRING_PROFILES_ACTIVE'] = 'public'
    environment['PUBLIC_URL'] = 'https://campus.setda1494.dev'
else:
    environment.pop('SPRING_PROFILES_ACTIVE', None)
    environment['PUBLIC_URL'] = 'http://localhost:8080'
record = root / 'output/local-server.pid'
if args.restart and record.exists():
    try:
        previous = int(record.read_text().strip())
    except ValueError:
        parser.error('기존 PID 기록을 확인하세요.')
    command = subprocess.run(['ps', '-p', str(previous), '-o', 'command='], capture_output=True, text=True)
    if command.returncode == 0:
        arguments = shlex.split(command.stdout)
        owned_jar = str(jar) in arguments or any(Path(argument).parent == root / '.runtime' and re.fullmatch(r'server-[0-9a-f]{64}\.jar', Path(argument).name) for argument in arguments)
        if not owned_jar or 'java' not in command.stdout:
            parser.error('PID가 이 프로젝트의 서버가 아니므로 중단하지 않았습니다.')
        os.kill(previous, signal.SIGTERM)
        for attempt in range(50):
            if subprocess.run(['ps', '-p', str(previous)], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL).returncode != 0:
                break
            time.sleep(0.1)
        else:
            parser.error('기존 서버 종료가 지연됩니다. 강제 종료하지 않았습니다.')
java = next((root / '.tools').glob('zulu*/Contents/Home/bin/java'), None)
if java is None:
    java_home = environment.get('JAVA_HOME')
    java = Path(java_home) / 'bin/java' if java_home else None
if java is None or not java.is_file():
    parser.error('Java 21을 먼저 준비하세요.')
# Run an immutable snapshot so a later Gradle build cannot corrupt the live archive.
private.mkdir(mode=0o700, exist_ok=True)
private.chmod(0o700)
archive = jar.read_bytes()
running_jar = private / ('server-' + hashlib.sha256(archive).hexdigest() + '.jar')
if running_jar.is_symlink():
    parser.error('Refusing a symlink runtime archive.')
if not running_jar.exists():
    descriptor = os.open(running_jar, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
    with os.fdopen(descriptor, 'wb') as output:
        output.write(archive)
elif hashlib.sha256(running_jar.read_bytes()).digest() != hashlib.sha256(archive).digest():
    parser.error('Runtime archive checksum mismatch.')
record.parent.mkdir(exist_ok=True)
record.write_text(str(os.getpid()) + '\n')
os.chdir(root)
print('서버 시작:', environment['PUBLIC_URL'], flush=True)
print('메일 설정:', '사용' if environment.get('RECOVERY_MAIL_ENABLED') == 'true' else '미설정 (복구 코드 사용 가능)', flush=True)
os.execve(str(java), [str(java), '-jar', str(running_jar)], environment)
