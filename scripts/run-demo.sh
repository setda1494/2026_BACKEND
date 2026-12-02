#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
if [ -z "${DEMO_PASSWORD:-}" ]; then
    read -r -s -p '시연 계정 비밀번호 (10자 이상): ' DEMO_PASSWORD
    printf '\n'
fi
export DEMO_PASSWORD
export SPRING_PROFILES_ACTIVE=demo
printf '%s\n' '시연 계정: demo.owner@example.com / demo.member@example.com' '전용 data/demo DB를 사용하며 시작할 때 두 시연 계정의 비밀번호를 갱신합니다.'
exec ./scripts/gradle.sh bootRun
