"""Vendor the pinned official browser runtime; reuse the Android face model."""
import base64, hashlib, io, json, tarfile, urllib.request
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
VERSION = '0.10.35'
meta = json.load(urllib.request.urlopen('https://registry.npmjs.org/@mediapipe/tasks-vision/'+VERSION, timeout=30))
payload = urllib.request.urlopen(meta['dist']['tarball'], timeout=90).read()
assert meta['dist']['integrity'] == 'sha512-'+base64.b64encode(hashlib.sha512(payload).digest()).decode()
target = ROOT/'browser/public/vendor/mediapipe'
files = {}
with tarfile.open(fileobj=io.BytesIO(payload), mode='r:gz') as archive:
    for member in archive.getmembers():
        relative = Path(member.name).relative_to('package')
        if not member.isfile() or not (str(relative).replace('\\','/').startswith('wasm/') or relative.name in ('vision_bundle.mjs','LICENSE','package.json')):
            continue
        destination = (target/relative).resolve()
        assert destination.is_relative_to(target.resolve())
        data = archive.extractfile(member).read()
        destination.parent.mkdir(parents=True, exist_ok=True)
        destination.write_bytes(data)
        files[relative.as_posix()] = hashlib.sha256(data).hexdigest()
(target/'manifest.json').write_text(json.dumps({'version':VERSION,'integrity':meta['dist']['integrity'],'sha256':files},indent=2))
print('MediaPipe',VERSION,'downloaded:',len(files),'files')
