"""Compile the supplied SVG artwork into Android Canvas layers; no raster assets.

Run again after replacing the source SVGs. Filters are omitted; paths, colours,
opacity, pupils, highlights, eyelids, brows and mouth geometry are preserved.
"""
from pathlib import Path
import json
import re
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'MILO-face design' / 'state'
DEST = ROOT / 'app/src/main/assets/face-design.json'
NS = '{http://www.w3.org/2000/svg}'
HREF = '{http://www.w3.org/1999/xlink}href'


def compile_state(file):
    root = ET.parse(file).getroot()
    ids = {e.get('id'): e for e in root.iter() if e.get('id')}
    shapes = []

    def flatten(e, opacity=1, layer=None):
        tag = e.tag.removeprefix(NS)
        if tag in ('defs', 'mask', 'filter'):
            return
        opacity *= float(e.get('opacity', 1))
        if tag == 'g':
            children = list(e)
            first = children[0] if children else e
            if first.tag == NS + 'use':
                d = ids[first.get(HREF)[1:]].get('d')
                side = 'right' if float(re.findall(r'-?\d+(?:\.\d+)?', d)[0]) > 1300 else 'left'
                layer = side + ('Pupil' if first.get('fill') == 'black' else 'White')
            for child in children:
                flatten(child, opacity, layer)
            return
        attrs = dict(e.attrib)
        if tag == 'use':
            ref = ids[attrs[HREF][1:]]
            tag = ref.tag.removeprefix(NS)
            attrs = {**ref.attrib, **attrs}
        if tag not in ('path', 'circle', 'ellipse', 'rect'):
            raise ValueError(f'Unsupported SVG element: {tag}')
        # Discard the artboard and the thin screen framing guide.
        if attrs.get('width') == '2500' or attrs.get('d', '').startswith('M0.5 710.5'):
            return
        if not layer:
            if tag == 'circle':
                layer = ('left' if float(attrs['cx']) < 1300 else 'right') + 'Pupil'
            elif attrs.get('stroke') == '#3B2921' and attrs.get('stroke-width') == '34':
                layer = 'brow'
            elif attrs.get('fill') == '#F5D4B5' or attrs.get('stroke') == '#D9A885':
                x = float(re.findall(r'-?\d+(?:\.\d+)?', attrs['d'])[0])
                layer = ('left' if x < 1300 else 'right') + 'Lid'
            elif attrs.get('fill') in ('#FDA994', '#9ED9F5'):
                layer = 'decoration'
            elif attrs.get('stroke-width') == '30':
                x = float(re.findall(r'-?\d+(?:\.\d+)?', attrs['d'])[0])
                layer = ('left' if x < 1300 else 'right') + 'Closed'
            else:
                layer = 'mouth'
        result = {'type': tag, 'layer': layer, 'alpha': opacity}
        for key in ('d', 'cx', 'cy', 'r', 'rx', 'ry', 'x', 'y', 'width', 'height',
                    'fill', 'fill-opacity', 'stroke', 'stroke-width', 'stroke-linecap'):
            if key in attrs:
                result[key] = attrs[key]
        shapes.append(result)

    for element in root:
        flatten(element)
    return shapes


if __name__ == '__main__':
    states = {p.stem: compile_state(p) for p in sorted(SOURCE.glob('*.svg'))}
    assert len(states) == 14
    states.update({p.stem: compile_state(p) for p in sorted((SOURCE.parent/'New Expressions').glob('*.svg'))})
    DEST.write_text(json.dumps({'source': 'MILO-face design/state', 'states': states}, separators=(',', ':')), encoding='utf-8')
    print(f'Compiled {len(states)} expressions, {sum(map(len, states.values()))} vector shapes: {DEST}')
