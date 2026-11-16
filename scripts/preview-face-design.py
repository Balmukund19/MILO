"""Render the supplied vector references as a contact sheet for design review."""
from pathlib import Path
from playwright.sync_api import sync_playwright
import re
import sys

root = Path(__file__).resolve().parents[1]
out = root / '.tools/android-verification'
out.mkdir(parents=True, exist_ok=True)
cards = []
source=root/'MILO-face design'/('New Expressions' if '--new' in sys.argv else 'state')
for file in sorted(source.glob('*.svg')):
    svg = file.read_text(encoding='utf-8')
    svg = svg.replace('viewBox="0 0 2500 2500"', 'viewBox="480 740 1640 1000"')
    # All exports use reused IDs; each SVG is isolated in an image document.
    import base64
    url = 'data:image/svg+xml;base64,' + base64.b64encode(svg.encode()).decode()
    cards.append(f'<section><img src="{url}"><div>{file.stem}</div></section>')
html = '<style>body{margin:0;background:#262626;color:#eee;font:16px sans-serif;display:grid;grid-template-columns:repeat(4,1fr);gap:12px;padding:12px}section{background:#333}img{width:100%;height:192px;object-fit:contain;background:#f5d4b5}div{padding:10px}</style>' + ''.join(cards)
with sync_playwright() as p:
    browser = p.chromium.launch(headless=True, channel='chrome')
    page = browser.new_page(viewport={'width': 1400, 'height': 1040}, device_scale_factor=1)
    page.set_content(html)
    page.screenshot(path=str(out / ('new-expression-reference-sheet.png' if '--new' in sys.argv else 'face-reference-sheet.png')), full_page=True)
    browser.close()
print(out / 'face-reference-sheet.png')
