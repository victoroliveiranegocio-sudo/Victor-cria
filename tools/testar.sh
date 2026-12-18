#!/bin/bash
# Testes automatizados (JVM pura, sem emulador).
set -e
cd "$(dirname "$0")/.."
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/javac" -encoding UTF-8 -d "$OUT" \
  app/src/main/java/com/victor/victorcria/AdBlock.java \
  app/src/test/java/com/victor/victorcria/AdBlockTest.java
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.AdBlockTest
