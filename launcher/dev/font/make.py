"""Blossom Pixel, our own pixel font: uv run --no-project --with fonttools --with brotli python make.py <output folder>
Every glyph is 7 rows above the baseline, more rows go below it. Bold makes each pixel half a pixel wider."""
import sys
from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen

G = {}
def add(text):
    for line in text.strip().splitlines():
        c, rows = line.split(None, 1); G[c] = rows.strip().split('/')
add('''
A #####/#...#/#...#/#####/#...#/#...#/#...#
B ####./#...#/#...#/####./#...#/#...#/####.
C #####/#..../#..../#..../#..../#..../#####
D ####./#...#/#...#/#...#/#...#/#...#/####.
E #####/#..../#..../####./#..../#..../#####
F #####/#..../#..../####./#..../#..../#....
G #####/#..../#..../#.###/#...#/#...#/#####
H #...#/#...#/#...#/#####/#...#/#...#/#...#
I #/#/#/#/#/#/#
J ....#/....#/....#/....#/....#/#...#/#####
K #...#/#...#/#..#./###../#..#./#...#/#...#
L #..../#..../#..../#..../#..../#..../#####
M #####/#.#.#/#.#.#/#.#.#/#...#/#...#/#...#
N #...#/##..#/##..#/#.#.#/#..##/#..##/#...#
O #####/#...#/#...#/#...#/#...#/#...#/#####
P #####/#...#/#...#/#####/#..../#..../#....
Q #####/#...#/#...#/#...#/#.#.#/#..#./###.#
R ####./#...#/#...#/####./#.#../#..#./#...#
S #####/#..../#..../#####/....#/....#/#####
T #####/..#../..#../..#../..#../..#../..#..
U #...#/#...#/#...#/#...#/#...#/#...#/#####
V #...#/#...#/#...#/#...#/#...#/.#.#./..#..
W #...#/#...#/#...#/#.#.#/#.#.#/#.#.#/#####
X #...#/#...#/.#.#./..#../.#.#./#...#/#...#
Y #...#/#...#/#...#/#####/..#../..#../..#..
Z #####/....#/...#./..#../.#.../#..../#####
a ...../...../####./....#/#####/#...#/#####
b #..../#..../#####/#...#/#...#/#...#/#####
c ..../..../####/#.../#.../#.../####
d ....#/....#/#####/#...#/#...#/#...#/#####
e ...../...../#####/#...#/#####/#..../####.
f .###/.#../####/.#../.#../.#../.#..
g ...../...../#####/#...#/#...#/#...#/#####/....#/####.
h #..../#..../#####/#...#/#...#/#...#/#...#
i #/./#/#/#/#/#
j ..#/.../..#/..#/..#/..#/..#/..#/###
k #.../#.../#..#/#.#./##../#.#./#..#
l #/#/#/#/#/#/#
m ...../...../#####/#.#.#/#.#.#/#.#.#/#.#.#
n ...../...../#####/#...#/#...#/#...#/#...#
o ...../...../#####/#...#/#...#/#...#/#####
p ...../...../#####/#...#/#...#/#...#/#####/#..../#....
q ...../...../#####/#...#/#...#/#...#/#####/....#/....#
r ..../..../####/#.../#.../#.../#...
s ...../...../#####/#..../#####/....#/#####
t .#../.#../####/.#../.#../.#../.###
u ...../...../#...#/#...#/#...#/#...#/#####
v ...../...../#...#/#...#/#...#/.#.#./..#..
w ...../...../#.#.#/#.#.#/#.#.#/#.#.#/#####
x ...../...../#...#/.#.#./..#../.#.#./#...#
y ...../...../#...#/#...#/#...#/#...#/#####/....#/####.
z ...../...../#####/...#./..#../.#.../#####
ß ####./#...#/#...#/#.##./#...#/#...#/#.##.
0 #####/#...#/#..##/#.#.#/##..#/#...#/#####
1 .#./##./.#./.#./.#./.#./###
2 #####/....#/....#/#####/#..../#..../#####
3 #####/....#/....#/.####/....#/....#/#####
4 #...#/#...#/#...#/#####/....#/....#/....#
5 #####/#..../#..../#####/....#/....#/#####
6 #####/#..../#..../#####/#...#/#...#/#####
7 #####/....#/....#/...#./..#../..#../..#..
8 #####/#...#/#...#/#####/#...#/#...#/#####
9 #####/#...#/#...#/#####/....#/....#/#####
. ././././././#
, ../../../../../.#/.#/#.
: ././#/././#/.
; ../../.#/../../.#/.#/#.
! #/#/#/#/#/./#
? #####/....#/....#/..###/..#../...../..#..
- ..../..../..../####/..../..../....
+ ...../...../..#../..#../#####/..#../..#..
* ...../#.#.#/.###./#####/.###./#.#.#/.....
/ ....#/....#/...#./..#../.#.../#..../#....
\\ #..../#..../.#.../..#../...#./....#/....#
( .#/#./#./#./#./#./.#
) #./.#/.#/.#/.#/.#/#.
[ ##/#./#./#./#./#./##
] ##/.#/.#/.#/.#/.#/##
{ .##/.#./.#./#../.#./.#./.##
} ##./.#./.#./..#/.#./.#./##.
< ...#/..#./.#../#.../.#../..#./...#
> #.../.#../..#./...#/..#./.#../#...
= ..../..../####/..../####/..../....
_ ...../...../...../...../...../...../#####
| #/#/#/#/#/#/#/#
# .#.#./.#.#./#####/.#.#./#####/.#.#./.#.#.
% ##..#/##..#/...#./..#../.#.../#..##/#..##
& .##../#..#./#..#./.##../#..##/#..#./.##.#
$ ..#../#####/#.#../#####/..#.#/#####/..#..
@ #####/#...#/#.###/#.#.#/#.###/#..../#####
" #.#/#.#/.../.../.../.../...
' #/#/./././././.
` #./.#/../../../../..
^ ..#../.#.#./#...#/...../...../...../.....
~ ...../...../.#..#/#.##./...../...../.....
€ .####/.#.../####./.#.../####./.#.../.####
° ###/#.#/###/.../.../.../...
× ...../...../#...#/.#.#./..#../.#.#./#...#
· ./././#/././.
– ...../...../...../#####/...../...../.....
… ...../...../...../...../...../...../#.#.#
„ ..../..../..../..../..../#..#/#..#
“ #..#/#..#/..../..../..../..../....
” #..#/#..#/..../..../..../..../....
’ #/#/./././././.
§ .###/#.../###./#..#/.###/...#/###.
''')
# Accents sit two rows above the letter; negative rows are above the capital height.
marks = {'"': '.#.#.', "'": '...#.', '`': '.#...', '~': '.###.'}
extra = {}
for base, mark, chars in [(b, m, c) for b, m, c in zip('AOUaoueaeaoaucn', '""""""\'\'``\'\'\'\'~', 'ÄÖÜäöüéáèàóáúćñ')]:
    extra[chars] = (base, marks[mark])

PX, UPM = 100, 1000
def cells(ch):
    base, mark = extra.get(ch, (ch, None))
    rows = G[base]
    out = {(x, 6 - y) for y, r in enumerate(rows) for x, k in enumerate(r) if k == '#'}
    if mark: out |= {(x, 8 if base.isupper() else 6) for x, k in enumerate(mark[:len(rows[0])]) if k == '#'}
    return out, len(rows[0])

def glyph(px, bold):
    """Outline around all pixels together, so no thin lines show between neighbours."""
    half = {(2 * x + i, y) for x, y in px for i in range(3 if bold else 2)}
    edges = {}
    for x, y in half:
        for near, a, b in (((x, y + 1), (x, y + 1), (x + 1, y + 1)), ((x + 1, y), (x + 1, y + 1), (x + 1, y)), ((x, y - 1), (x + 1, y), (x, y)), ((x - 1, y), (x, y), (x, y + 1))):
            if near not in half: edges.setdefault(a, []).append(b)
    pen = TTGlyphPen(None)
    while edges:
        a = start = next(iter(edges)); path = [a]; way = None
        while True:
            nexts = edges[a]
            # Where two pixels only touch at a corner, turn right so they stay separate shapes.
            nexts.sort(key=lambda b: 0 if way is None else -((b[1] - a[1]) * way[0] * -1 + (b[0] - a[0]) * way[1]))
            b = nexts.pop(0)
            if not nexts: del edges[a]
            way = (b[0] - a[0], b[1] - a[1]); a = b
            if a == start: break
            path.append(a)
        n = len(path)
        corners = [p for i, p in enumerate(path) if (p[0] - path[i - 1][0], p[1] - path[i - 1][1]) != (path[(i + 1) % n][0] - p[0], path[(i + 1) % n][1] - p[1])]
        pts = [(x * PX // 2, y * PX) for x, y in corners]
        pen.moveTo(pts[0]); [pen.lineTo(p) for p in pts[1:]]; pen.closePath()
    return pen.glyph()

def build(bold, folder):
    chars = list(G) + [c for c in extra if c not in G]
    order, cmap, glyphs, metrics = ['.notdef', 'space'], {32: 'space', 160: 'space'}, {}, {}
    box = {(x, y) for x in range(5) for y in range(7) if x in (0, 4) or y in (0, 6)}
    glyphs['.notdef'], metrics['.notdef'] = glyph(box, bold), (600, 0)
    glyphs['space'], metrics['space'] = TTGlyphPen(None).glyph(), (400, 0)
    for c in chars:
        name = f'uni{ord(c):04X}'; px, w = cells(c)
        order.append(name); cmap[ord(c)] = name; glyphs[name] = glyph(px, bold)
        metrics[name] = ((w + 1) * PX + (PX // 2 if bold else 0), min(x for x, _ in px) * PX)
    style = 'Bold' if bold else 'Regular'
    f = FontBuilder(UPM, isTTF=True)
    f.setupGlyphOrder(order); f.setupCharacterMap(cmap); f.setupGlyf(glyphs); f.setupHorizontalMetrics(metrics)
    f.setupHorizontalHeader(ascent=950, descent=-250); f.setupOS2(sTypoAscender=950, sTypoDescender=-250, usWinAscent=950, usWinDescent=250, usWeightClass=700 if bold else 400, sCapHeight=700, sxHeight=500)
    f.setupNameTable({'familyName': 'Blossom Pixel', 'styleName': style, 'uniqueFontIdentifier': 'BlossomPixel-' + style, 'fullName': 'Blossom Pixel ' + style, 'psName': 'BlossomPixel-' + style, 'version': 'Version 1.0'}); f.setupPost()
    f.save(f'{folder}/blossompixel-{style.lower()}.ttf'); f.font.flavor = 'woff2'; f.save(f'{folder}/blossompixel-{style.lower()}.woff2')

if __name__ == '__main__':
    for c, rows in G.items():
        assert len({len(r) for r in rows}) == 1 and len(rows) in (7, 8, 9), c
    for bold in (False, True): build(bold, sys.argv[1])
    print(len(G) + len(extra), 'characters')
