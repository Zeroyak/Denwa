"""Check the native link inputs and public ABI independently of APK packaging."""
from pathlib import Path
import re
import subprocess
import sys

obj = Path(sys.argv[1])
so = obj / 'libsherpa-onnx-jni.so'
expected = set(re.findall(r'Java_\w+', Path(__file__).with_name('exports.map').read_text()))
symbols = subprocess.check_output(['llvm-nm', '-D', '--defined-only', so], text=True)
exports = {row.split()[-1] for row in symbols.splitlines() if row.strip()}
if len(expected) != 7 or exports != expected:
    raise SystemExit(f'JNI export mismatch: {exports ^ expected}')
dynamic = subprocess.check_output(['llvm-readelf', '-d', so], text=True)
needed = set(re.findall(r'Shared library: \[(.*?)\]', dynamic))
if not needed <= {'libc.so', 'libm.so', 'libdl.so', 'libandroid.so', 'liblog.so'}:
    raise SystemExit(f'Unexpected dynamic dependency: {needed}')
link = (obj / 'speaker.map').read_bytes()
for required in (b'libonnxruntime.a', b'kiss_fft.c.o', b'feature-fbank.cc.o',
                 b'speaker-embedding-extractor-model.cc.o'):
    if required not in link:
        raise SystemExit(f'Missing link evidence: {required}')
for data in (link, (obj / 'headers.txt').read_bytes(), so.read_bytes()):
    hit = re.search(rb'espeak[-_]|piper[-_]|phonemize|hclust|fastcluster|kaldifst|openfst|offline[-_]?tts|speaker[-_]?diarization|kaldi-decoder', data, re.I)
    if hit:
        raise SystemExit(f'Unexpected component: {hit.group()}')
if b'/Users/' in so.read_bytes():
    raise SystemExit('Local user path in native binary')
print('Verified 7 JNI exports, system dependencies and link map:', so.stat().st_size)
