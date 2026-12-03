#!/usr/bin/env bash
set -euo pipefail
# Procura a API do CryoMod dentro do repositório do launcher (clonado em ./launcher)
API=$(find launcher -type d -path '*com/russoviller/cryogenic/cmod/api' | head -n1)
if [ -z "$API" ]; then
  echo "ERRO: não achei a pasta da API do CryoMod no repositório do launcher."
  exit 1
fi
echo "API encontrada em: $API"
ANDROID_JAR="$ANDROID_HOME/platforms/android-34/android.jar"
D8="$ANDROID_HOME/build-tools/34.0.0/d8"
rm -rf build out
mkdir -p build/api build/classes build/dex out
javac -source 8 -target 8 -encoding UTF-8 -cp "$ANDROID_JAR" -d build/api "$API"/*.java
javac -source 8 -target 8 -encoding UTF-8 -cp "$ANDROID_JAR:build/api" -d build/classes $(find src -name '*.java')
jar cf build/mod.jar -C build/classes .
"$D8" --release --min-api 26 --lib "$ANDROID_JAR" --classpath build/api --output build/dex build/mod.jar
cp cmod.json build/dex/
[ -f icon.png ] && cp icon.png build/dex/ || true
(cd build/dex && zip -r ../../out/modos.cmod .)
echo "Pronto: out/modos.cmod"
