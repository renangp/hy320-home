#!/usr/bin/env bash
# Build manual da HY320 Home (Java puro, sem Gradle, sem dependencias).
# Requer: JDK 17, Android SDK com platforms;android-33 e build-tools;33.0.2
# em $ANDROID_HOME (padrao: ~/android-tools).
set -euo pipefail

cd "$(dirname "$0")"
ANDROID_HOME="${ANDROID_HOME:-$HOME/android-tools}"
BT="$ANDROID_HOME/build-tools/33.0.2"
ANDROID_JAR="$ANDROID_HOME/platforms/android-33/android.jar"
OUT="out"
APK="$OUT/HY320Home-v3.7.apk"
KEYSTORE="$OUT/debug.keystore"

for tool in "$BT/aapt2" "$BT/d8" "$BT/zipalign" "$BT/apksigner" "$ANDROID_JAR"; do
  if [ ! -e "$tool" ]; then
    echo "Faltando: $tool" >&2
    echo "Instale platforms;android-33 e build-tools;33.0.2 no SDK." >&2
    exit 1
  fi
done

rm -rf "$OUT/classes" "$OUT/dex" "$OUT/compiled-res.zip" \
       "$OUT/unsigned.apk" "$OUT/aligned.apk"
mkdir -p "$OUT/classes" "$OUT/dex"

# 1) Compila o Java contra o android.jar (API 33), bytecode Java 8.
find src -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 \
  -bootclasspath "$ANDROID_JAR" \
  -d "$OUT/classes" @"$OUT/sources.txt"

# 2) Compila e liga os recursos + manifesto.
"$BT/aapt2" compile --dir res -o "$OUT/compiled-res.zip"
"$BT/aapt2" link -o "$OUT/unsigned.apk" \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  --min-sdk-version 26 \
  --target-sdk-version 33 \
  --version-code 28 \
  --version-name 3.7 \
  -A assets \
  "$OUT/compiled-res.zip"

# 3) Dex (sem codigo nativo: APK universal, roda em armeabi-v7a).
# shellcheck disable=SC2046
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$OUT/dex" \
  $(find "$OUT/classes" -name '*.class')
(cd "$OUT/dex" && zip -q -X ../unsigned.apk classes.dex)

# 4) Alinha e assina com chave debug local (gerada se nao existir).
"$BT/zipalign" -p -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -keystore "$KEYSTORE" -storepass android \
    -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 \
    -validity 10000 -dname "CN=Android Debug,O=HY320 Home,C=BR" >/dev/null
fi
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:android \
  --key-pass pass:android --out "$APK" "$OUT/aligned.apk"

echo "APK: $APK"
"$BT/aapt2" dump badging "$APK" | head -20
"$BT/apksigner" verify --verbose --print-certs "$APK"
sha256sum "$APK"
ls -lh "$APK"
