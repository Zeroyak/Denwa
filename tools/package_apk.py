"""Assemble only pinned inputs. Normalize archive times, permissions and order."""
import hashlib
from pathlib import Path
import sys
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED, ZIP_STORED

directory = Path(sys.argv[1])
runtime = Path(sys.argv[2])
pins = {}
for line in Path("config/runtime.sha256").read_text().splitlines():
    digest, name = line.split("  ")
    if name == "assets/models/voice.onnx":
        raise SystemExit("Voice embeddings model must be installed separately")
    pins[name] = digest


def put(name, data, compress=False):
    item = ZipInfo(name, (2000, 1, 1, 0, 0, 0))
    item.external_attr = 0o100644 << 16
    item.compress_type = ZIP_DEFLATED if compress else ZIP_STORED
    apk.writestr(item, data)


with ZipFile(runtime) as source, ZipFile(directory / "resources.apk") as res, \
        ZipFile(directory / "package.apk", "x") as apk:
    for name in sorted(res.namelist()):
        put(name, res.read(name), res.getinfo(name).compress_type == ZIP_DEFLATED)
    put("classes.dex", (directory / "classes.dex").read_bytes(), True)
    for name, digest in pins.items():
        data = source.read(name)
        if hashlib.sha256(data).hexdigest() != digest:
            raise SystemExit(f"SHA-256 mismatch for {name}")
        put(name, data, name.startswith("lib/"))
    for file in sorted(Path("notices").glob("*")):
        if file.suffix not in (".txt", ".html") or file.is_symlink():
            raise SystemExit(f"Unexpected notice {file}")
        put("assets/notices/" + file.name, file.read_bytes(), True)
    for name in ("LICENSE", "THIRD_PARTY_NOTICES.md", "THIRD_PARTY_NOTICES.en.md"):
        put("assets/notices/" + name, Path(name).read_bytes(), True)
