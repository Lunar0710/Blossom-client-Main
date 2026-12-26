"""Draws LITE for Blossom Lite's main menu in the block letters of logo.png: lite.png, and lite_shine.png (the letters'
front in white, for the light that runs over them). Run: python launcher/scripts/lite-logo.py (needs Pillow)."""
import os
from PIL import Image, ImageDraw, ImageFilter

OUT = os.path.join(os.path.dirname(__file__), '../../client/src/main/resources/assets/crystal/textures/gui/')
W, H, CELL, SS, DEPTH, EDGE = 640, 214, 20, 3, 28, 6
FONT = {  # seven cells high, like the letters above
    '!': ['...##', '..##.', '.##..', '#####', '..##.', '.##..', '##...'],
    'L': ['##..', '##..', '##..', '##..', '##..', '####', '####'],
    'I': ['##'] * 7,
    'T': ['######', '######', '..##..', '..##..', '..##..', '..##..', '..##..'],
    'E': ['#####', '#####', '##...', '####.', '##...', '#####', '#####'],
}
FRONT = {'bolt': ['#fff6c9', '#ffef9e', '#ffe678', '#ffdb57', '#ffce3d', '#ffbf2b', '#f5ab1c'],
         'text': ['#ffffff', '#fff5fa', '#ffe6f2', '#ffd3e8', '#ffbddd', '#ffa6d1', '#ff8dc4']}
SIDE = {'bolt': ('#9a5a0c', '#6d3c06'), 'text': ('#b01f70', '#7a1050')}

cells, x = [], 0
for ch in '!LITE':
    for row, line in enumerate(FONT[ch]):
        cells += [(x + i, row, 'bolt' if ch == '!' else 'text') for i, c in enumerate(line) if c == '#']
    x += len(FONT[ch][0]) + 1
total = (x - 1) * CELL
ox, oy = (W - total) / 2, 16

def box(cx, cy, k=0.0):
    """A cell's square, k pixels into the depth: lower, and drawn in towards the middle."""
    s = 1 - k * 0.0022
    left, right = ox + cx * CELL, ox + (cx + 1) * CELL
    return [round(v * SS) for v in (W / 2 + (left - W / 2) * s, oy + cy * CELL + k, W / 2 + (right - W / 2) * s, oy + (cy + 1) * CELL + k)]

im = Image.new('RGBA', (W * SS, H * SS))
d = ImageDraw.Draw(im)
for k in range(DEPTH * 2, 0, -1):
    for cx, cy, kind in cells:
        d.rectangle(box(cx, cy, k / 2), fill=SIDE[kind][1 if k > DEPTH else 0])
solid = im.getchannel('A').filter(ImageFilter.MaxFilter(EDGE * SS * 2 - 1 | 1))
filled = {(cx, cy) for cx, cy, _ in cells}
shine = Image.new('L', im.size)
for cx, cy, kind in cells:
    b = box(cx, cy)
    d.rectangle(b, fill=FRONT[kind][cy])
    ImageDraw.Draw(shine).rectangle(b, fill=255)
    if (cx, cy - 1) not in filled: d.rectangle([b[0], b[1], b[2], b[1] + 5 * SS], fill='#ffffff')
back = Image.new('RGBA', im.size, '#1a0410')
back.putalpha(solid)
back.alpha_composite(im)
back.resize((W, H), Image.LANCZOS).save(OUT + 'lite.png', optimize=True)
white = Image.new('RGBA', im.size, '#ffffff')
white.putalpha(shine)
white.resize((W, H), Image.LANCZOS).save(OUT + 'lite_shine.png', optimize=True)
for name in ('lite', 'lite_shine'):
    open(OUT + name + '.png.mcmeta', 'w', newline='\n').write('{ "texture": { "blur": true, "clamp": true } }\n')
