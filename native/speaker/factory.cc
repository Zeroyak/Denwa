#include "sherpa-onnx/csrc/speaker-embedding-extractor-general-impl.h"

namespace sherpa_onnx {
// The sole pinned voice model is CAM++ (3D-Speaker).
std::unique_ptr<SpeakerEmbeddingExtractorImpl> SpeakerEmbeddingExtractorImpl::Create(
    const SpeakerEmbeddingExtractorConfig &config) {
  return std::make_unique<SpeakerEmbeddingExtractorGeneralImpl>(config);
}
}
