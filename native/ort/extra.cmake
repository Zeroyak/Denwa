
# Denwa: arm64 fp16_conv requires this helper even with contrib registration off.
target_sources(onnxruntime_providers PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}/../onnxruntime/contrib_ops/cpu/fused_activation.cc")
