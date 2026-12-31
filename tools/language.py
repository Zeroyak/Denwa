"""Generate the Android language profile and list assets required by this native backend."""
import json
import re
import sys
from pathlib import Path

profile = json.loads(Path(sys.argv[1]).read_text())
# The current JNI readers use fixed paths. Reject a different layout until they support it.
if [profile[k] for k in ('source','target','recognizer','voiceActivity','translator')] != [
    'ja','ru','ja.tzf','silero.onnx','ja_ru'
]:
    raise ValueError("Unsupported language or native model layout")
for k in ('speakerModel','refinement'):
    if not re.fullmatch(r'[a-zA-Z0-9_-]+\.[a-z0-9]+',profile[k]):
        raise ValueError(k)
if not re.fullmatch(r'[a-f0-9]{64}', profile['speakerSha256']):
    raise ValueError('speakerSha256')
if not re.fullmatch(r'[a-f0-9]{64}', profile['refinementSha256']):
    raise ValueError('Invalid refinement digest')
fields = {
    'SHORT_LABEL': profile['source'].upper() + ' → ' + profile['target'].upper(),
    'DISPLAY_NAME': profile['displayName'],
    'SPEAKER_MODEL': profile['speakerModel'],
    'SPEAKER_SHA256': profile['speakerSha256'],
    'HY_MODEL': profile['refinement'],
    'HY_SHA256': profile['refinementSha256'],
}
with Path(sys.argv[2]).open('w', encoding='utf8') as out:
    print('package jp.denwa.miccheck;\nfinal class LanguagePair {', file=out)
    for key, value in fields.items():
        print(f'  static final String {key} = {json.dumps(value,ensure_ascii=False)};', file=out)
    print('}',file=out)
for k in ('translator','recognizer','voiceActivity'):
    print('assets/models/'+profile[k])
