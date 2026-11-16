"""Extract the three lower talking mouths from the supplied talk.svg."""
from pathlib import Path
import json
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
source = ROOT / 'MILO-face design/talk.svg'
paths = ET.parse(source).getroot().findall('{http://www.w3.org/2000/svg}path')[-3:]
assert len(paths) == 3
frames = {}
for name, path, cx, bottom, width, height in zip(
    ('closed', 'small', 'wide'), paths, (340, 940, 1540),
    (660.75, 745, 745), (200, 200, 280), (41, 84, 124)):
    frames[name] = dict(path.attrib, cx=cx, bottom=bottom, width=width, height=height)
destination = ROOT / 'app/src/main/assets/talking-mouths.json'
destination.write_text(json.dumps(dict(source='MILO-face design/talk.svg', frames=frames), separators=(',', ':')), encoding='utf-8')
print(destination)
