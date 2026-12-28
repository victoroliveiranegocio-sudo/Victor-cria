#!/bin/bash
# VICTOR CRIA — build manual portátil (sem Gradle, sem dependências externas).
# Uso: bash tools/build-apk.sh [versionCode] [versionName] [saida.apk]
# Pré-requisitos: JDK 17; Android SDK platform android-34 + build-tools 34.0.0
#   (JAVA_HOME / ANDROID_HOME, ou locais comuns).
# Assinatura opcional por ambiente (nunca grave senhas neste arquivo):
#   DRAWINGV_KEYSTORE, DRAWINGV_KEY_ALIAS,
#   DRAWINGV_KEYSTORE_PASSWORD, DRAWINGV_KEY_PASSWORD
# Sem isso assina com chave DEBUG local (~/.android/debug.keystore), que NÃO
# instala por cima da versão de release do dono. A chave de release original
# NÃO está neste zip de propósito: para atualizar sem perder dados, peça-a ao
# dono por canal seguro, nunca pelo chat.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
# Pasta com acento/espaco no nome exige UTF-8 no Java (senao javac quebra).
export LANG="${LANG:-C.UTF-8}" LC_ALL="${LC_ALL:-C.UTF-8}"
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8"
read -r DEF_CODE DEF_NAME < "$ROOT/tools/versao.txt"
VERSION_CODE="${1:-$DEF_CODE}"; VERSION_NAME="${2:-$DEF_NAME}"
OUT="${3:-$ROOT/VictorCria-$VERSION_NAME.apk}"
case "$OUT" in /*) ;; *) OUT="$PWD/$OUT" ;; esac
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
command -v javac >/dev/null || { echo "ERRO: javac nao encontrado (JDK 17 / JAVA_HOME)"; exit 1; }
command -v keytool >/dev/null || { echo "ERRO: keytool nao encontrado"; exit 1; }
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "$SDK" ]; then
  for c in "$HOME/Android/Sdk" "$HOME/Library/Android/sdk" "$HOME/workspace/android-sdk" "/opt/android-sdk" "/usr/lib/android-sdk"; do
    [ -d "$c/build-tools" ] && SDK="$c" && break
  done
fi
[ -n "$SDK" ] && [ -d "$SDK" ] || { echo "ERRO: Android SDK nao encontrado (ANDROID_HOME)"; exit 1; }
BT="$SDK/build-tools/34.0.0"; AJAR="$SDK/platforms/android-34/android.jar"
[ -x "$BT/aapt2" ] || { echo "ERRO: falta build-tools 34.0.0 em $SDK"; exit 1; }
[ -f "$AJAR" ] || { echo "ERRO: falta platform android-34 em $SDK"; exit 1; }
bash "$ROOT/tools/verificar.sh"
WORK="$(mktemp -d /tmp/victorcria-build.XXXXXX)"; trap 'rm -rf "$WORK"; rm -f "$ROOT/.sources.txt"' EXIT
mkdir -p "$WORK/gen" "$WORK/classes" "$WORK/dex" "$(dirname "$OUT")"
"$BT/aapt2" compile --dir "$ROOT/app/src/main/res" -o "$WORK/res.zip"
AAPT_ARGS=(-o "$WORK/unsigned.apk" -I "$AJAR" --manifest "$ROOT/app/src/main/AndroidManifest.xml" "$WORK/res.zip" --java "$WORK/gen" --custom-package com.victor.victorcria.novo --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" --min-sdk-version 26 --target-sdk-version 34)
if [ -d "$ROOT/app/src/main/assets" ] && [ -n "$(find "$ROOT/app/src/main/assets" -type f -print -quit)" ]; then AAPT_ARGS+=(-A "$ROOT/app/src/main/assets"); fi
"$BT/aapt2" link "${AAPT_ARGS[@]}"
# Caminhos relativos: a pasta pode ter acento/espaco no nome (ex.: "codigo raiz"
# com acento) e o arquivo de argumentos do javac nao aceita isso em UTF-8.
(cd "$ROOT" && find app/src/main/java -name '*.java' > "$ROOT/.sources.txt")
find "$WORK/gen" -name '*.java' >> "$ROOT/.sources.txt"
(cd "$ROOT" && javac -encoding UTF-8 -cp "$AJAR" -d "$WORK/classes" @"$ROOT/.sources.txt"); rm -f "$ROOT/.sources.txt"
"$BT/d8" --release --min-api 26 --lib "$AJAR" --output "$WORK/dex" $(find "$WORK/classes" -name '*.class')
(cd "$WORK/dex" && zip -q "$WORK/unsigned.apk" classes.dex)
"$BT/zipalign" -p -f 4 "$WORK/unsigned.apk" "$WORK/aligned.apk"
if [ -n "${DRAWINGV_KEYSTORE:-}" ]; then
  : "${DRAWINGV_KEY_ALIAS:?defina DRAWINGV_KEY_ALIAS}"
  : "${DRAWINGV_KEYSTORE_PASSWORD:?defina DRAWINGV_KEYSTORE_PASSWORD}"
  : "${DRAWINGV_KEY_PASSWORD:?defina DRAWINGV_KEY_PASSWORD}"
  "$BT/apksigner" sign --ks "$DRAWINGV_KEYSTORE" --ks-key-alias "$DRAWINGV_KEY_ALIAS" --ks-pass "pass:$DRAWINGV_KEYSTORE_PASSWORD" --key-pass "pass:$DRAWINGV_KEY_PASSWORD" --out "$OUT" "$WORK/aligned.apk"
  echo "Assinado com a chave de DRAWINGV_KEYSTORE."
else
  DEBUG_KS="$HOME/.android/debug.keystore"; mkdir -p "$HOME/.android"
  if [ ! -f "$DEBUG_KS" ]; then
    keytool -genkeypair -keystore "$DEBUG_KS" -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
  fi
  "$BT/apksigner" sign --ks "$DEBUG_KS" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out "$OUT" "$WORK/aligned.apk"
  echo "AVISO: chave DEBUG local; nao instala por cima da release do dono."
fi
"$BT/apksigner" verify --print-certs "$OUT" > "$WORK/certs.txt"; sed -n "1,2p" "$WORK/certs.txt"
"$BT/aapt2" dump badging "$OUT" > "$WORK/badging.txt"; sed -n "1p" "$WORK/badging.txt"
ls -lh "$OUT"; echo "OK: $OUT (versionCode $VERSION_CODE, versionName $VERSION_NAME)"
