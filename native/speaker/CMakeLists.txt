cmake_minimum_required(VERSION 3.22)
project(DenwaSpeaker LANGUAGES C CXX)
set(CMAKE_CXX_STANDARD 17)
set(S "${INPUT}/sherpa/sherpa-onnx")
set(K "${INPUT}/knf/kaldi-native-fbank/csrc")
set(F "${INPUT}/kiss")
# Explicit source list. Deliberately bypass upstream's full JNI target.
add_library(sherpa-onnx-jni SHARED
  factory.cc
  ${S}/jni/speaker-embedding-extractor.cc ${S}/jni/online-stream.cc
  ${S}/csrc/speaker-embedding-extractor.cc ${S}/csrc/speaker-embedding-extractor-model.cc
  ${S}/csrc/features.cc ${S}/csrc/resample.cc ${S}/csrc/file-utils.cc
  ${S}/csrc/onnx-utils.cc ${S}/csrc/provider.cc ${S}/csrc/session.cc
  ${K}/feature-fbank.cc ${K}/feature-functions.cc ${K}/feature-mfcc.cc
  ${K}/feature-raw-audio-samples.cc ${K}/feature-window.cc ${K}/kaldi-math.cc
  ${K}/mel-computations.cc ${K}/online-feature.cc ${K}/rfft.cc ${K}/whisper-feature.cc
  ${F}/kiss_fft.c ${F}/kiss_fftr.c)
target_include_directories(sherpa-onnx-jni PRIVATE include ${INPUT}/sherpa
  ${INPUT}/knf ${F} ${INPUT}/ort/include ${INPUT}/eigen)
target_compile_definitions(sherpa-onnx-jni PRIVATE
  SHERPA_ONNX_ENABLE_TTS=0 SHERPA_ONNX_ENABLE_SPEAKER_DIARIZATION=0 EIGEN_MPL2_ONLY)
target_compile_options(sherpa-onnx-jni PRIVATE -ffunction-sections -fdata-sections
  "-ffile-prefix-map=${INPUT}=/src" "-ffile-prefix-map=${CMAKE_CURRENT_SOURCE_DIR}=/speaker"
  "-ffile-prefix-map=${CMAKE_ANDROID_NDK}=/ndk")
target_link_options(sherpa-onnx-jni PRIVATE -Wl,--gc-sections -Wl,--exclude-libs,ALL
  "-Wl,--version-script=${CMAKE_CURRENT_SOURCE_DIR}/exports.map"
  -Wl,--no-undefined -Wl,-z,max-page-size=16384 -Wl,-Map=speaker.map -s)
target_link_libraries(sherpa-onnx-jni PRIVATE ${INPUT}/ort/lib/libonnxruntime.a android log)
