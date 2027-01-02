"""Two single cherry branches that reach into the website's page: python dev/font/branches.py [folder] (needs PySide6, run in launcher/)."""
import os, sys
OUT_DIR = sys.argv[1] if len(sys.argv) > 1 else '../website/blossom'
src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'background.py'), encoding='utf-8').read()
exec(src[:src.index("img = QImage(W")] + src[src.index("def branch("):src.index("p.setOpacity(.75)")])
W, H = 1300, 900
for name, seed, moon, roots in (
    ('branch-a', 9, (760, 300), [(1330, 250, 176, 760, 30), (1330, 90, 160, 380, 17)]),
    ('branch-b', 31, (700, 420), [(1330, 420, 188, 640, 26), (1330, 640, 200, 330, 15)])):
    R = random.Random(seed); MOON = QPointF(*moon)
    img = layer(); p = painter(img)
    p.setOpacity(.7); p.drawImage(0, 0, tree([(1330, r[1] - 60, r[2] + 12, r[3] * .7, r[4] * .6) for r in roots[:1]], 14, 3)); p.setOpacity(1)
    p.drawImage(0, 0, tree(roots, 23, 0)); p.end()
    print(name, img.save(os.path.join(OUT_DIR, name + '.webp'), 'webp', 82))
