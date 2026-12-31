from pathlib import Path
p = Path("ort/onnxruntime/core/session/onnxruntime_c_api.cc")
s = p.read_text()
assert s.count("return ORT_BUILD_INFO;") == 1
p.write_text(s.replace("return ORT_BUILD_INFO;", """// Modified by Denwa: avoid embedding host-specific compiler paths.
  return "ONNX Runtime 1.17.1, Denwa arm64 Android MinSizeRel";"""))
