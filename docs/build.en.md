# Building Denwa locally

[Русский](build.md) · **English**

The verified environment uses macOS arm64, Bash, Python 3.10.6, JDK 17, Android SDK Platform 33 and Build Tools 33.0.0. The minimum API level is 31 and the target is 34. The scripts run offline without Gradle. Use absolute paths in environment variables.

## Build from pinned inputs

Set `JAVA_HOME`, `ANDROID_HOME` and `DENWA_RUNTIME`. The last variable points to a local copy of `runtime-0293.zip`. Its SHA-256 for this snapshot is `309a633258d6431cdb8fc34261f9929c0456968d09a555b2eb068611ec6221fc`. The build checks all eight model files and four libraries against `config/runtime.sha256`. You can also use an APK containing byte-identical inputs. APKs from before the JNI rebuild have different hashes.

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
export ANDROID_HOME="$HOME/Library/Android/sdk"
export DENWA_RUNTIME="$HOME/denwa-deps/runtime-0293.zip"
bash build.sh
shasum -a 256 build/Denwa-unsigned.apk
```

Installation requires a signed APK. Use the original signing key for upgrades or your own test key on a separate device. The script expects one key pair in the keystore and the same password for both the key and the keystore. Run these commands in Bash.

```bash
export DENWA_KEYSTORE="$HOME/denwa-signing/local.jks"
read -rs -p 'Keystore password ' DENWA_KEYSTORE_PASSWORD
export DENWA_KEYSTORE_PASSWORD
bash build.sh && "$ANDROID_HOME/platform-tools/adb" install -r build/Denwa.apk
unset DENWA_KEYSTORE_PASSWORD
```

To check reproducibility, build two clean clones with identical inputs and compare the unsigned APKs with `cmp`. Signing changes the APK bytes. Changes to the JDK, Build Tools, Python, zlib or NDK configuration may also affect the result.

## Recreate the runtime archive

Keep the dependency sources, model files and `native-deps.sha256` checksum list outside Git. The native build requires CMake 3.22.1 and NDK 25.0.8775105 from the Android SDK, Rust 1.101.0 with the `aarch64-linux-android` target, Cargo and `patch`. Use paths without spaces for the dependency sources and SDK.

```bash
export DENWA_DEPS="$HOME/denwa-deps/native-deps"
(cd "$DENWA_DEPS" && shasum -a 256 -c ../native-deps.sha256)
bash native/build.sh
export DENWA_SPEAKER_CACHE="$HOME/denwa-deps/speaker"
export DENWA_ORT_WORK="$HOME/denwa-deps/ort-1.17.1"
export DENWA_ORT_DIR="$DENWA_ORT_WORK/dist"
# CMake 4.0.3, NDK 27.2.12479018, macOS arm64
bash native/ort/build.sh --fetch
bash native/speaker/build.sh --fetch
python3 tools/runtime.py "$DENWA_DEPS" "$PWD/build/runtime.zip"
export DENWA_RUNTIME="$PWD/build/runtime.zip"
bash build.sh
```

Choose an unused archive filename for `runtime.py`. When intentionally changing the native build, use `--propose` to write candidate checksums to `build/runtime.sha256`. Review the differences and library origins before updating `config/runtime.sha256`. The flag keeps model and sherpa-onnx checks enabled.

Place the following inputs in `DENWA_DEPS`. See the [third-party notices](../THIRD_PARTY_NOTICES.en.md) for versions and terms.

- `upstream` — unpatched TinyASR files from the revision in `native/tinyasr/proof.json`. Include Cargo.toml, include, src, README.md and LICENSE. The build patches a temporary copy.
- `CTranslate2-4.6.0` — place spdlog 1.14.1 and google/ruy under third_party, with pytorch/cpuinfo under ruy/third_party. In `src/thread_pool.cc`, add `|| defined(__ANDROID__)` to the `!defined(__linux__)` condition in `set_thread_affinity`. Use the archived ruy and cpuinfo source trees for exact reproduction.
- `sentencepiece-0.2.0` and `llama.cpp-b13747` — extracted sources of these versions.
- `ja.tzf.gz` and `silero_vad.onnx.gz` — archives from the models directory of the pinned TinyASR weights revision.
- `ja_ru` — the converted OPUS-MT model. To repeat the conversion, use Python 3.10, torch 2.7.1, transformers 4.48.3, ctranslate2 4.6.0, sentencepiece and numpy 1.26.4. Run `ct2-transformers-converter --model opus --output_dir ja_ru/model --quantization int8` on the local snapshot, then copy source.spm, target.spm and README.md into ja_ru. Byte-for-byte reproducibility of this conversion has not been verified.
Speaker labels require an optional CAM++ file. No CAM++ weights are included. If you already have permission to use the matching model, place it at `Android/media/jp.denwa.jaru/voice.onnx` and restart the process. Denwa verifies the SHA-256 in `config/ja-ru.json`. Recognition and translation work without this file.

The speaker build needs NDK 27.2.12479018 (override with DENWA_SPEAKER_NDK). Run `bash native/speaker/build.sh --fetch` once with the cache variable set to download and verify the four pinned archives. Subsequent builds work offline. Use the resulting JNI file from build/native. The older vendor JNI includes speech synthesis and cannot be substituted.

## Optional refinement

After reviewing Tencent’s terms, install `HY-MT1.5-1.8B-Q4_K_M.gguf` separately as `Android/media/jp.denwa.jaru/hy15.gguf` on the phone and restart the app process. The required SHA-256 is in `config/ja-ru.json`. The primary translator works without this model.
