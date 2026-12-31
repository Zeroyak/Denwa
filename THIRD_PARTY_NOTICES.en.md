# Third-party components in Denwa

[Русский](THIRD_PARTY_NOTICES.md) · **English**

The [Apache-2.0 license](LICENSE) covers Denwa’s own code. Third-party authors retain their rights. Copies of licenses and notices are in [notices](notices/) and in `assets/notices` inside the APK. Full toolchain notices may also list libraries that the app does not include.

## Speech recognition and speaker labeling

| Component | Terms and modifications |
| --- | --- |
| [TinyASR](https://github.com/dkaraush/tinyasr/tree/c2e03f26442ab2e4b9e14c3919a85eede2f86d84) and [Japanese weights](https://huggingface.co/TelegramMessenger/TinyASR/tree/0b8ad96c026b90e3d47e20fa2b3d7b0c87a68239) | Apache-2.0. Denwa’s patch adds an independent voice activity detector in `src/ffi.rs`. See `native/tinyasr/proof.json` for revisions and archive SHA-256 checksums. |
| [Silero VAD](https://github.com/snakers4/silero-vad) | MIT, Silero Team. Separate terms apply to `silero.onnx`. |
| [CAM++](https://modelscope.cn/models/iic/speech_campplus_sv_zh_en_16k-common_advanced) | Speaker labels require an optional CAM++ file. No CAM++ weights are included. If you already have permission to use the matching model, place it at `Android/media/jp.denwa.jaru/voice.onnx` and restart the process. Denwa verifies the SHA-256 in `config/ja-ru.json`. Recognition and translation work without this file. |
| [sherpa-onnx 1.12.23](https://github.com/k2-fsa/sherpa-onnx/tree/v1.12.23) | Apache-2.0. Denwa builds a speaker-only JNI library with a custom stream and CAM++ factory. It excludes speech synthesis and built-in diarization. [ONNX Runtime 1.17.1](https://github.com/microsoft/onnxruntime/tree/v1.17.1) is a static input under MIT with its own third-party notices. Built from source using native/ort with EIGEN_MPL2_ONLY. See notices/ORT-source-dependencies.txt. |
| Speaker features | Kaldi Native Fbank 1.22.3 (Apache-2.0), Kiss FFT (BSD-3-Clause), unchanged [Eigen 3.4.0 source](https://gitlab.com/libeigen/eigen/-/archive/3.4.0/eigen-3.4.0.tar.gz) under MPL-2.0 and permissive terms using EIGEN_MPL2_ONLY. See notices/Denwa-speaker.txt for sources and credits. |

## Translation

- [OPUS-MT ja-ru](https://huggingface.co/Helsinki-NLP/opus-mt-ja-ru/tree/a6c096d3caf5f4506aaf7e8a398f5f59c773a522) by Helsinki-NLP, Apache-2.0. Converted to CTranslate2 INT8. The APK includes the original model card.
- [CTranslate2 4.6.0](https://github.com/OpenNMT/CTranslate2/tree/v4.6.0), MIT. Denwa disables `pthread_setaffinity_np` in `thread_pool.cc` for Android. Dependencies include ruy (Apache-2.0), cpuinfo (BSD-2-Clause), spdlog 1.14.1 and fmt (MIT). Notices also cover [BS thread pool](https://github.com/bshoshany/thread-pool) (MIT) and neon_mathfun (zlib).
- [SentencePiece 0.2.0](https://github.com/google/sentencepiece/tree/v0.2.0), Apache-2.0. The notices include terms for Abseil, Darts-clone, esaxx and Protobuf Lite.
- [llama.cpp b13747](https://github.com/ggml-org/llama.cpp/tree/b13747), MIT, including ggml. The nlohmann/json license is included separately. Rust standard library and Android NDK notices cover statically linked components.
- [HY-MT1.5-1.8B-GGUF](https://huggingface.co/tencent/HY-MT1.5-1.8B-GGUF) is available separately. The [Tencent HY Community License](https://huggingface.co/tencent/HY-MT1.5-1.8B-GGUF/raw/main/License.txt) excludes the EU, the United Kingdom and South Korea from its territory. Japan is within the territory. The agreement also restricts use and imposes distribution requirements. The repository, runtime archive and APK exclude HY-MT weights. Anyone installing the model must separately accept the applicable terms.

## Before release

Verify binary versions and origins, transitive dependencies, model weight licenses and all required notices. A source review alone does not establish permission to redistribute every combination of models. Review notices and checksums whenever libraries change.
