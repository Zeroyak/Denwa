#!/usr/bin/env bash
# Offline build from extracted dependencies. Requires macOS and Android NDK.
set -euo pipefail
cd "$(dirname "$0")/.."
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
ndk="$sdk/ndk/25.0.8775105"
bin="$ndk/toolchains/llvm/prebuilt/darwin-x86_64/bin"
export PATH="$sdk/cmake/3.22.1/bin:$PATH"
deps="${DENWA_DEPS:?Set DENWA_DEPS to the absolute dependency directory}"
mkdir -p build/native
out="$PWD/build/native"
ct="$deps/CTranslate2-4.6.0"
sp="$deps/sentencepiece-0.2.0"
llama="$deps/llama.cpp-b13747"
common=(-static-libstdc++ -std=c++17 -fPIC -O3 -shared -Wl,--no-undefined -Wl,--gc-sections -Wl,--exclude-libs,ALL -s)
compile_library() {
  local source=$1 dir=$2 target=$3 api=$4 arch=$5
  shift 5
  local remap="-ffile-prefix-map=$source=/src/$dir -ffile-prefix-map=$(cd "$source" && pwd -P)=/src/$dir -ffile-prefix-map=$out=/build -ffile-prefix-map=$sdk=/sdk"
  cmake -G Ninja -S "$source" -B "$out/$dir" \
    -DCMAKE_TOOLCHAIN_FILE="$ndk/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM="android-$api" \
    -DCMAKE_BUILD_TYPE=Release -DCMAKE_POSITION_INDEPENDENT_CODE=ON \
    -DBUILD_SHARED_LIBS=OFF -DCMAKE_C_FLAGS="-O3 $remap" \
    -DCMAKE_CXX_FLAGS="-O3 $arch $remap" "$@"
  cmake --build "$out/$dir" --target "$target" -j "${JOBS:-6}"
}
compile_library "$sp" sp sentencepiece-static 29 "" -DSPM_ENABLE_SHARED=OFF
compile_library "$ct" ct ctranslate2 29 "-march=armv8.2-a+dotprod+fp16" \
  -DWITH_MKL=OFF -DWITH_RUY=ON -DOPENMP_RUNTIME=NONE -DBUILD_CLI=OFF -DENABLE_CPU_DISPATCH=OFF
libs=()
while IFS= read -r lib; do libs+=("$lib"); done < <(find "$out/ct" -name '*.a' | LC_ALL=C sort)
"$bin/aarch64-linux-android29-clang++" "${common[@]}" -march=armv8.2-a+dotprod+fp16 \
  -I"$ct/include" -I"$sp/src" offline.cpp -Wl,--start-group "${libs[@]}" \
  "$out/sp/src/libsentencepiece.a" -Wl,--end-group -llog -landroid -latomic -o "$out/libdenwa.so"
compile_library "$llama" llama llama 31 "" -DGGML_NATIVE=OFF \
  -DGGML_CPU_ARM_ARCH=armv8.2-a+dotprod+fp16 -DGGML_OPENMP=OFF -DGGML_LLAMAFILE=OFF \
  -DGGML_CPU_KLEIDIAI=OFF -DLLAMA_BUILD_COMMON=OFF -DLLAMA_BUILD_TESTS=OFF \
  -DLLAMA_BUILD_TOOLS=OFF -DLLAMA_BUILD_EXAMPLES=OFF -DLLAMA_BUILD_SERVER=OFF -DLLAMA_BUILD_APP=OFF
"$bin/aarch64-linux-android31-clang++" "${common[@]}" -I"$llama/include" -I"$llama/ggml/include" \
  hy.cpp -Wl,--start-group "$out/llama/src/libllama.a" "$out"/llama/ggml/src/*.a \
  -Wl,--end-group -llog -ldl -latomic -o "$out/libdenwahy.so"
crate=$(mktemp -d "$out/crate.XXXXXX")
trap 'rm -rf "$crate"' EXIT
cp -R "$deps/upstream/." "$crate/"
patch --batch -d "$crate" -p1 < native/tinyasr/0001-add-independent-vad-gate.patch
cp native/tinyasr/Cargo.lock "$crate/"
RUSTFLAGS="--remap-path-prefix=$crate=/src/tinyasr --remap-path-prefix=$HOME=/home/build" \
  cargo build --manifest-path "$crate/Cargo.toml" --offline --locked --release --features c-api --target aarch64-linux-android
"$bin/aarch64-linux-android29-clang++" "${common[@]}" -I"$crate/include" tiny.cpp \
  "$crate/target/aarch64-linux-android/release/libtinyasr.a" -ldl -lm -llog -landroid -latomic -o "$out/libtinydenwa.so"
