#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
if [ "$(uname -sm)" != 'Darwin arm64' ]; then
    echo '이 선택적 설치 스크립트는 Apple Silicon macOS 전용입니다. Java 21을 직접 준비해 JAVA_HOME을 지정하세요.' >&2
    exit 1
fi
mkdir -p .tools
if [ ! -x .tools/zulu21.54.109-ca-jdk21.0.13.0.3-macosx_aarch64/Contents/Home/bin/java ]; then
    curl -fL --connect-timeout 15 --max-time 240 'https://cdn.azul.com/zulu/bin/zulu21.54.109-ca-jdk21.0.13.0.3-macosx_aarch64.tar.gz' -o .tools/zulu.tar.gz
    echo '3fb0c7b00d48e833ad7a1ab1001c9d44cd130be20c198a4744f318592d83af40  .tools/zulu.tar.gz' | shasum -a 256 -c -
    tar -xzf .tools/zulu.tar.gz -C .tools
fi
printf '%s\n' '프로젝트 전용 Java 21 준비 완료. ./scripts/gradle.sh test bootJar 로 확인하세요.'
