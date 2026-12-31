#!/usr/bin/env bash
# Offline speaker-only JNI. The archive cache is separate from source control.
set -euo pipefail
cd "$(dirname "$0")/../.."
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
ndk="${DENWA_SPEAKER_NDK:-$sdk/ndk/27.2.12479018}"
grep -q 'Pkg.Revision = 27.2.12479018' "$ndk/source.properties"
export PATH="$sdk/cmake/3.22.1/bin:$ndk/toolchains/llvm/prebuilt/darwin-x86_64/bin:$PATH"
: "${DENWA_SPEAKER_CACHE:?Set the folder containing the pinned speaker archives}"
mkdir -p build/native
tmp=$(mktemp -d "$PWD/build/speaker.XXXXXX")
trap 'rm -rf "$tmp"' EXIT
src="$tmp/input"
mkdir "$src"
while read -r digest name url; do
  archive="$DENWA_SPEAKER_CACHE/$name.src"
  if [[ "${1:-}" == --fetch && ! -f "$archive" ]]; then
    mkdir -p "$DENWA_SPEAKER_CACHE"
    curl -fsSL --retry 2 "$url" -o "$tmp/part"
    echo "$digest  $tmp/part" | shasum -a 256 -c -
    mv "$tmp/part" "$archive"
  fi
  echo "$digest  $archive" | shasum -a 256 -c -
  mkdir "$src/$name"
  tar -xf "$archive" --strip-components 1 -C "$src/$name"
done < native/speaker/sources.lock
# Use only the locally built ONNX Runtime, never a vendor static binary.
cp -R "${DENWA_ORT_DIR:?Set DENWA_ORT_DIR to the output of native/ort/build.sh}" "$src/ort"
cmake -G Ninja -S native/speaker -B "$tmp/obj" -DINPUT="$src" \
  -DCMAKE_TOOLCHAIN_FILE="$ndk/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-24 -DCMAKE_BUILD_TYPE=Release
cmake --build "$tmp/obj" -j "${JOBS:-6}"
ninja -C "$tmp/obj" -t deps > "$tmp/obj/headers.txt"
python3 native/speaker/verify.py "$tmp/obj"
cp "$tmp/obj"/{speaker.map,headers.txt,libsherpa-onnx-jni.so} build/native/
