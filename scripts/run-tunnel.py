#!/usr/bin/env python3
"""Run the explicitly configured project Tunnel; never registers a system service or changes DNS."""
import os
from pathlib import Path
import sys
root = Path(__file__).resolve().parent.parent
binary = root / '.tools/cloudflared-2026.10.7/cloudflared'
token = root / '.runtime/cloudflare-token'
if not binary.is_file():
    sys.exit('이 Mac용 cloudflared가 준비되지 않았습니다. docs/EXTERNAL_ACCESS.md를 확인하세요.')
if token.parent.is_symlink() or token.is_symlink() or not token.is_file():
    sys.exit('먼저 python3 scripts/configure-access.py --tunnel 로 토큰을 저장하세요.')
if token.stat().st_mode & 0o077:
    sys.exit('Tunnel 토큰 파일은 0600 권한이어야 합니다.')
os.chdir(root)
print('프로젝트 전용 Tunnel을 연결합니다. 종료는 Ctrl+C. 자동 실행 서비스는 등록하지 않습니다.', flush=True)
os.execv(str(binary), [str(binary), '--no-autoupdate', 'tunnel', 'run', '--token-file', str(token)])
