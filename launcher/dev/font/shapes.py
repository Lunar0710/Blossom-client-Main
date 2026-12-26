"""Smooth corners and icons for the menus in game: python dev/font/shapes.py (needs PySide6, run in launcher/).

shape/c<r>.png  a filled circle of radius r GUI pixels, shape/o<r>.png its 1px outline, shape/glow.png a soft spot.
icon/<name>.png and icon/<name>_s.png are Lucide icons (ISC licence) in white, 64 and 32 pixels wide."""
import json, math, re, sys
from pathlib import Path
from PySide6.QtCore import QByteArray, Qt
from PySide6.QtGui import QImage, QPainter
from PySide6.QtSvg import QSvgRenderer

OUT = Path('../client/src/main/resources/assets/crystal/textures/gui')
LUCIDE = Path('node_modules/lucide-react/dist/esm/icons')
S = 4  # texture pixels per GUI pixel
ICONS = ('search settings arrow-left x lock star chevron-left chevron-right user crosshair zoom-in eye clock heart shield keyboard '
         'swords message-square globe sun sparkles map-pin chevrons-right bar-chart-3 shirt image volume-2 compass lightbulb box move ellipsis layers').split()

def save(alpha, n, path):
    data = bytearray(b'\xff\xff\xff\x00' * (n * n))
    for i, a in enumerate(alpha): data[i * 4 + 3] = max(0, min(255, round(a * 255)))
    QImage(bytes(data), n, n, n * 4, QImage.Format_RGBA8888).save(str(path))
    Path(str(path) + '.mcmeta').write_text('{ "texture": { "blur": true, "clamp": true } }\n')

for r in range(2, 34):
    n, R = 2 * r * S, r * S
    d = [math.hypot(x + .5 - R, y + .5 - R) for y in range(n) for x in range(n)]
    cover = lambda rad: [max(0, min(1, rad - v + .5)) for v in d]
    full = cover(R)
    save(full, n, OUT / f'shape/c{r}.png')
    save([a - b for a, b in zip(full, cover(R - S))], n, OUT / f'shape/o{r}.png')
n = 128
save([max(0, 1 - math.hypot(x - 63.5, y - 63.5) / 64) ** 1.6 for y in range(n) for x in range(n)], n, OUT / 'shape/glow.png')

def svg(name):
    text = (LUCIDE / f'{name}.js').read_text(encoding='utf8')
    m = re.search(r"export \{ default \} from '\./(.+?)\.js'", text)
    if m: return svg(m[1])
    body = text[text.index('createLucideIcon("'):]
    parts = ''
    for tag, attrs in re.findall(r'\[\s*"(\w+)",\s*\{(.*?)\}\s*\]', body, re.S):
        parts += f'<{tag} ' + ' '.join(f'{k}="{v}"' for k, v in re.findall(r'(\w+): "([^"]*)"', attrs) if k != 'key') + '/>'
    assert parts, name
    fill = 'white' if name == 'star' else 'none'
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="{fill}" stroke="white" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">{parts}</svg>'

PETAL = '<svg xmlns="http://www.w3.org/2000/svg" viewBox="28 4 44 44"><path fill="white" d="M50 47C44 40 33 30 36 17C37 11 42 7 45.5 5L50 11.5L54.5 5C58 7 63 11 64 17C67 30 56 40 50 47Z"/></svg>'

for name in ICONS + ['petal']:
    for n, tail in ((64, ''), (32, '_s')):
        img = QImage(n, n, QImage.Format_ARGB32_Premultiplied); img.fill(Qt.transparent)
        p = QPainter(img); p.setRenderHint(QPainter.Antialiasing); QSvgRenderer(QByteArray((PETAL if name == 'petal' else svg(name)).encode())).render(p); p.end()
        save([img.pixelColor(x, y).alphaF() for y in range(n) for x in range(n)], n, OUT / f'icon/{name.replace("-", "_")}{tail}.png')
