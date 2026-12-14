#!/usr/bin/env bash
# Compile, test and (optionally) run without Maven.  Usage: ./build.sh [test|run [players] [seed]]
set -euo pipefail
cd "$(dirname "$0")"
JUNIT="${JUNIT_JAR:-/usr/share/java/junit-platform-console-standalone.jar}"
rm -rf out && mkdir -p out/main out/test
javac -d out/main $(find src/main -name '*.java')
case "${1:-test}" in
  run)  shift; java -cp out/main boomerang.Main "$@" ;;
  test) javac -cp "out/main:$JUNIT" -d out/test $(find src/test -name '*.java')
        java -jar "$JUNIT" --class-path "out/main:out/test" --scan-class-path out/test --details=summary ;;
esac
