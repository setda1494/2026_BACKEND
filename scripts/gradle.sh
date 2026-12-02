#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
if [ -z "${JAVA_HOME:-}" ]; then
  for candidate in "$PWD"/.tools/zulu*/Contents/Home "$PWD"/.tools/jdk-*/Contents/Home; do
    if [ -x "$candidate/bin/java" ]; then JAVA_HOME="$candidate"; export JAVA_HOME; break; fi
  done
fi
export GRADLE_USER_HOME="$PWD/.gradle-user-home"
if [ -x ./gradlew ]; then exec ./gradlew "$@"; fi
exec ./.tools/gradle-8.14.3/bin/gradle "$@"
