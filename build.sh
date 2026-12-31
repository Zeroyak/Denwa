#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
export PATH="${JAVA_HOME:?Set JAVA_HOME to JDK 17}/bin:$PATH"
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
b="$sdk/build-tools/33.0.0"
jar="$sdk/platforms/android-33/android.jar"
: "${DENWA_RUNTIME:?Set DENWA_RUNTIME to the runtime ZIP or compatible APK}"
mkdir -p build
out=$(mktemp -d "$PWD/build/app.XXXXXX")
trap 'rm -rf "$out"' EXIT
bash core/build.sh
core=core/build/denwa-core.jar
python3 tools/language.py config/ja-ru.json "$out/LanguagePair.java" > "$out/models"
classes="$out/classes"
mkdir "$classes"
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$jar:$b/core-lambda-stubs.jar" \
  -classpath "$core" -d "$classes" "$out/LanguagePair.java" \
  shared-android/src/main/java/jp/denwa/miccheck/*.java \
  shared-android/src/main/java/com/k2fsa/sherpa/onnx/*.java \
  app/src/main/java/jp/denwa/miccheck/*.java
"$b/d8" --min-api 31 --lib "$jar" --output "$out" "$core" \
  "$classes"/jp/denwa/miccheck/*.class "$classes"/com/k2fsa/sherpa/onnx/*.class
"$b/aapt2" compile --dir app/src/main/res -o "$out/resources.zip"
"$b/aapt2" link "$out/resources.zip" -I "$jar" --manifest app/src/main/AndroidManifest.xml -o "$out/resources.apk"
python3 tools/package_apk.py "$out" "$DENWA_RUNTIME"
"$b/zipalign" -f 4 "$out/package.apk" "$out/aligned.apk"
"$b/zipalign" -c 4 "$out/aligned.apk"
"$b/aapt" dump badging "$out/aligned.apk" > "$out/info"
head -1 "$out/info"
mv "$out/aligned.apk" build/Denwa-unsigned.apk
if [[ -n "${DENWA_KEYSTORE:-}" ]]; then
  : "${DENWA_KEYSTORE_PASSWORD:?Missing keystore password}"
  "$b/apksigner" sign --ks "$DENWA_KEYSTORE" --ks-pass env:DENWA_KEYSTORE_PASSWORD \
    --v4-signing-enabled false --out "$out/signed.apk" build/Denwa-unsigned.apk
  "$b/apksigner" verify "$out/signed.apk"
  mv "$out/signed.apk" build/Denwa.apk
  echo "Signed build/Denwa.apk"
else
  echo "Unsigned build/Denwa-unsigned.apk"
fi
