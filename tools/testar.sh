#!/bin/bash
# Testes automatizados (JVM pura, sem emulador).
set -e
cd "$(dirname "$0")/.."
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/javac" -encoding UTF-8 -d "$OUT" \
  app/src/main/java/com/victor/victorcria/AdBlock.java \
  app/src/main/java/com/victor/victorcria/OrderUtil.java \
  app/src/test/java/com/victor/victorcria/AdBlockTest.java \
  app/src/main/java/com/victor/victorcria/UrlUtil.java \
  app/src/test/java/com/victor/victorcria/OrderUtilTest.java \
  app/src/main/java/com/victor/victorcria/StudyUtil.java \
  app/src/main/java/com/victor/victorcria/FormatUtil.java \
  app/src/test/java/com/victor/victorcria/UrlUtilTest.java \
  app/src/main/java/com/victor/victorcria/TrashUtil.java \
  app/src/test/java/com/victor/victorcria/FormatUtilTest.java \
  app/src/test/java/com/victor/victorcria/StudyUtilTest.java \
  app/src/test/java/com/victor/victorcria/TrashUtilTest.java \
  app/src/main/java/com/victor/victorcria/FlingPhysics.java \
  app/src/test/java/com/victor/victorcria/FlingPhysicsTest.java \
  app/src/main/java/com/victor/victorcria/BackGuard.java \
  app/src/test/java/com/victor/victorcria/BackGuardTest.java \
  app/src/main/java/com/victor/victorcria/GridScrollRestore.java \
  app/src/test/java/com/victor/victorcria/GridScrollRestoreTest.java \
  app/src/main/java/com/victor/victorcria/SocialScrollGuard.java \
  app/src/test/java/com/victor/victorcria/SocialScrollGuardTest.java
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.AdBlockTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.OrderUtilTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.UrlUtilTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.FormatUtilTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.StudyUtilTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.TrashUtilTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.FlingPhysicsTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.BackGuardTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.GridScrollRestoreTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.SocialScrollGuardTest
