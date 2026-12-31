"""Make a local runtime archive from verified model files and compiled JNI libraries."""
import argparse
import gzip
import hashlib
import json
from pathlib import Path
from zipfile import ZipFile, ZipInfo

parser = argparse.ArgumentParser()
parser.add_argument("deps", type=Path)
parser.add_argument("output", type=Path)
parser.add_argument("--propose", action="store_true", help="write candidate hashes to build/")
args = parser.parse_args()
proof = json.loads(Path("native/tinyasr/proof.json").read_text())
pins = Path("config/runtime.sha256").read_text()
entries = {}
for line in pins.splitlines():
    expected, key = line.split("  ")
    name = Path(key).name
    if name in ("ja.tzf", "silero.onnx"):
        source = "ja.tzf.gz" if name == "ja.tzf" else "silero_vad.onnx.gz"
        data = (args.deps / source).read_bytes()
        if hashlib.sha256(data).hexdigest() != proof["files"]["models/" + source]:
            raise SystemExit(f"Wrong archive {source}")
        data = gzip.decompress(data)
    elif name == "voice.onnx":
        data = (args.deps / "3dspeaker_speech_campplus_sv_zh_en_16k-common_advanced.onnx").read_bytes()
    elif name == "libsherpa-onnx-jni.so":
        data = (args.deps / name).read_bytes()
    elif key.startswith("lib/"):
        data = (Path("build/native") / name).read_bytes()
    else:
        data = (args.deps / Path(key).relative_to("assets/models")).read_bytes()
    if b"/Users/" in data or (b"/home/" in data and name != "libsherpa-onnx-jni.so"):
        raise SystemExit(f"Personal path in {key}")
    if hashlib.sha256(data).hexdigest() != expected:
        if not args.propose or not key.startswith("lib/") or name.startswith("libsherpa"):
            raise SystemExit(f"Digest mismatch for {key}")
    entries[key] = data
if args.propose:
    Path("build/runtime.sha256").write_text("".join(
        f"{hashlib.sha256(data).hexdigest()}  {key}\n" for key, data in sorted(entries.items())))
with ZipFile(args.output, "x") as archive:
    for key, data in sorted(entries.items()):
        archive.writestr(ZipInfo(key), data)
