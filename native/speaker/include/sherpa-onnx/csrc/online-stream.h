#pragma once
#include "onnxruntime_cxx_api.h"
#include "sherpa-onnx/csrc/features.h"
#include "sherpa-onnx/csrc/macros.h"

// Denwa owns one stream per synchronized embed() call. No decoder or graph state.
namespace sherpa_onnx {
class OnlineStream : public FeatureExtractor {
 public:
  explicit OnlineStream(const FeatureExtractorConfig &config) : FeatureExtractor(config) {}
  int32_t &GetNumProcessedFrames() { return processed_; }
 private:
  int32_t processed_ = 0;
};
}
