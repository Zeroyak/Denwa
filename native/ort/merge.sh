#!/usr/bin/env bash
# Combine the archives produced in this build only.
set -euo pipefail
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
ndk="${DENWA_SPEAKER_NDK:-$sdk/ndk/27.2.12479018}"
ar="$ndk/toolchains/llvm/prebuilt/darwin-x86_64/bin/llvm-ar"
mkdir -p dist/include dist/lib
cp ort/include/onnxruntime/core/session/*.h ort/include/onnxruntime/core/providers/cpu/cpu_provider_factory.h dist/include/
{
  echo 'CREATE dist/lib/libonnxruntime.a'
  find b -type f -name '*.a' | LC_ALL=C sort | sed 's/^/ADDLIB /'
  echo SAVE
  echo END
} > merge.mri
"$ar" -M < merge.mri
"$ar" t dist/lib/libonnxruntime.a > members.txt
grep -qx onnxruntime_c_api.cc.o members.txt
