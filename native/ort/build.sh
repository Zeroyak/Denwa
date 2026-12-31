#!/usr/bin/env bash
# macOS arm64. All dependency downloads are pinned. Build in an empty directory.
set -euo pipefail
recipe=$(cd "$(dirname "$0")" && pwd)
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
ndk="${DENWA_SPEAKER_NDK:-$sdk/ndk/27.2.12479018}"
export PATH="$sdk/cmake/3.22.1/bin:$PATH"
mkdir -p "${DENWA_ORT_WORK:?Use an empty absolute build path}"
cd "$DENWA_ORT_WORK"
test ! -e b && test ! -e ort || { echo 'Use a clean directory'; exit 1; }
while read -r digest archive url; do
  if [[ ! -f "$archive" && "${1:-}" == --fetch ]]; then
    curl -fsSL --retry 2 "$url" -o "$archive"
  fi
  echo "$digest  $archive" | shasum -a 256 -c -
done < "$recipe/sources.lock"
mkdir ort eig1
tar xf ort.tgz -C ort --strip-components 1
tar xf eigen.zip -C eig1 --strip-components 1
python3 - <<'PY'
from pathlib import Path
p = Path("ort/cmake/deps.txt")
lines = []
for line in p.read_text().splitlines():
    if line and not line.startswith("#") and ";" in line:
        name, url, digest = line.split(";")
        archive = Path(name + ".zip")
        if archive.is_file() and name != "eigen":
            line = f"{name};{archive.resolve().as_uri()};{digest}"
    lines.append(line)
p.write_text("\n".join(lines) + "\n")
PY
python3 "$recipe/sanitize.py"
cat "$recipe/extra.cmake" >> ort/cmake/CMakeLists.txt
flags="-ffile-prefix-map=$PWD=/ort -ffile-prefix-map=$HOME=/build \
  -DEIGEN_MPL2_ONLY -Wno-error"
export CMAKE_POLICY_VERSION_MINIMUM=3.5
"${ORT_CMAKE:-/usr/local/bin/cmake}" -S ort/cmake -B b -G Ninja \
  -DCMAKE_POLICY_VERSION_MINIMUM=3.5 \
  -DCMAKE_TOOLCHAIN_FILE="$ndk/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=arm64-v8a \
  -DANDROID_PLATFORM=android-24 \
  -DCMAKE_BUILD_TYPE=MinSizeRel \
  -DCMAKE_CXX_FLAGS="$flags" \
  -DCMAKE_C_FLAGS="$flags" \
  -Donnxruntime_USE_PREINSTALLED_EIGEN=ON \
  -Deigen_SOURCE_PATH="$PWD/eig1" \
  -Donnxruntime_BUILD_UNIT_TESTS=OFF \
  -Donnxruntime_BUILD_SHARED_LIB=OFF \
  -Donnxruntime_DISABLE_ML_OPS=ON \
  -Donnxruntime_DISABLE_CONTRIB_OPS=ON \
  -Donnxruntime_DISABLE_RTTI=OFF \
  -Donnxruntime_USE_XNNPACK=OFF \
  -Donnxruntime_USE_FULL_PROTOBUF=OFF \
  -Donnxruntime_ENABLE_CPUINFO=ON \
  -Donnxruntime_BUILD_BENCHMARKS=OFF \
  -Donnxruntime_RUN_ONNX_TESTS=OFF >cfg.log 2>&1 || { tail -24 cfg.log;exit 1; }
ninja -C b -j "${JOBS:-6}" all re2 flatbuffers
bash "$recipe/merge.sh"
