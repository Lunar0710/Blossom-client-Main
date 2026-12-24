"""The picture behind the menus in game: python dev/font/background.py [out.png] (needs PySide6, run in launcher/)."""
import math, random, sys
from PySide6.QtCore import QPointF, QRectF, Qt
from PySide6.QtGui import QColor, QImage, QLinearGradient, QPainter, QPainterPath, QPen, QRadialGradient

W, H = 1920, 1080
R = random.Random(20)
OUT = sys.argv[1] if len(sys.argv) > 1 else '../client/src/main/resources/assets/crystal/textures/gui/menu_background.png'

def layer():
    i = QImage(W, H, QImage.Format_ARGB32_Premultiplied); i.fill(Qt.transparent); return i
def painter(i):
    p = QPainter(i); p.setRenderHints(QPainter.Antialiasing | QPainter.SmoothPixmapTransform); p.setPen(Qt.NoPen); return p
def blur(i, n):
    for _ in range(2): i = i.scaled(W // n, H // n, Qt.IgnoreAspectRatio, Qt.SmoothTransformation).scaled(W, H, Qt.IgnoreAspectRatio, Qt.SmoothTransformation)
    return i
def mix(a, b, t): return QColor(*(round(x + (y - x) * t) for x, y in zip(a, b)))

# One notched cherry petal pointing up from 0,0, about one unit long.
PETAL = QPainterPath(); PETAL.moveTo(0, 0)
PETAL.cubicTo(-.17, -.17, -.5, -.42, -.42, -.76); PETAL.cubicTo(-.38, -.95, -.22, -1.04, -.11, -1.06); PETAL.lineTo(0, -.9)
PETAL.lineTo(.11, -1.06); PETAL.cubicTo(.22, -1.04, .38, -.95, .42, -.76); PETAL.cubicTo(.5, -.42, .17, -.17, 0, 0)

def flower(p, x, y, size, light, tilt=None):
    """light 0 (in the shade) to 1 (full moonlight)"""
    p.save(); p.translate(x, y); p.rotate(R.uniform(0, 360)); p.scale(size, size * (tilt or R.uniform(.62, 1)))
    outer, inner = mix((112, 22, 72), (255, 206, 230), light), mix((74, 8, 46), (255, 79, 171), light)
    for i in range(5):
        p.save(); p.rotate(i * 72 + R.uniform(-6, 6)); s = R.uniform(.92, 1.06); p.scale(s, s)
        g = QLinearGradient(0, 0, 0, -1); g.setColorAt(0, inner); g.setColorAt(.55, mix((inner.red(), inner.green(), inner.blue()), (outer.red(), outer.green(), outer.blue()), .7)); g.setColorAt(1, outer)
        p.setBrush(g); p.drawPath(PETAL); p.restore()
    p.setPen(QPen(mix((120, 30, 70), (255, 226, 190), light), .035, Qt.SolidLine, Qt.RoundCap))
    for i in range(9):
        a = i * 40 + R.uniform(-9, 9); d = R.uniform(.24, .42); e = QPointF(math.sin(math.radians(a)) * d, -math.cos(math.radians(a)) * d)
        p.drawLine(QPointF(0, 0), e); p.setBrush(p.pen().color()); p.drawEllipse(e, .035, .035)
    p.setPen(Qt.NoPen); p.restore()

img = QImage(W, H, QImage.Format_RGB32); p = painter(img)
g = QLinearGradient(0, 0, W * .25, H); g.setColorAt(0, QColor(9, 4, 9)); g.setColorAt(.55, QColor(30, 8, 26)); g.setColorAt(1, QColor(66, 14, 48)); p.fillRect(0, 0, W, H, g)
MOON = QPointF(1330, 470); MR = 270
for rad, a in ((1150, 90), (640, 120), (400, 110)):
    g = QRadialGradient(MOON, rad); g.setColorAt(0, QColor(255, 92, 170, a)); g.setColorAt(1, QColor(255, 79, 171, 0)); p.fillRect(0, 0, W, H, g)
for _ in range(110):
    p.setBrush(QColor(255, 226, 240, R.randint(30, 150))); s = R.uniform(.5, 1.5); p.drawEllipse(QPointF(R.uniform(0, W), R.uniform(0, H * .7)), s, s)
g = QRadialGradient(MOON + QPointF(-90, -110), MR * 1.7); g.setColorAt(0, QColor(255, 240, 246)); g.setColorAt(.5, QColor(255, 196, 224)); g.setColorAt(1, QColor(240, 108, 176))
p.setBrush(g); p.drawEllipse(MOON, MR, MR)
m = layer(); q = painter(m)
for x, y, s in ((-90, -40, 70), (40, 60, 95), (110, -90, 48), (-60, 120, 52), (-150, 70, 34)):
    q.setBrush(QColor(226, 92, 160, 60)); q.drawEllipse(MOON + QPointF(x, y), s, s * .82)
q.end(); p.drawImage(0, 0, blur(m, 14))

# Hills in the mist, each nearer one darker.
for k, (base, amp, col) in enumerate((((820), 46, (120, 28, 88)), (900, 58, (74, 14, 56)), (985, 40, (28, 6, 24)))):
    path = QPainterPath(QPointF(0, H)); f = R.uniform(0, 6)
    for x in range(0, W + 1, 12): path.lineTo(x, base + math.sin(x / 330 + f) * amp + math.sin(x / 141 + f * 2) * amp * .34)
    path.lineTo(W, H); g = QLinearGradient(0, base - amp, 0, base + 190); g.setColorAt(0, QColor(*col)); g.setColorAt(1, mix(col, (150, 40, 104), .32 if k < 2 else 0)); p.setBrush(g); p.drawPath(path)

def branch(p, x, y, angle, length, width, depth, tips, col):
    """Bent segments, thinner towards the end, with side twigs; collects where flowers sit."""
    n = max(4, int(length / 26)); step = length / n; bend = R.uniform(-1.4, 1.4)
    for i in range(n):
        angle += bend + R.uniform(-7, 7); nx, ny = x + math.cos(math.radians(angle)) * step, y + math.sin(math.radians(angle)) * step
        w = width * (1 - .72 * i / n); p.setPen(QPen(col, w, Qt.SolidLine, Qt.RoundCap)); p.drawLine(QPointF(x, y), QPointF(nx, ny))
        p.setPen(QPen(QColor(210, 84, 140, 80), max(.6, w * .16), Qt.SolidLine, Qt.RoundCap)); o = w * .32; p.drawLine(QPointF(x - o * .4, y - o), QPointF(nx - o * .4, ny - o))
        x, y = nx, ny
        if depth and i > 0 and R.random() < .5: branch(p, x, y, angle + R.choice((-1, 1)) * R.uniform(28, 62), length * R.uniform(.3, .52), w * .58, depth - 1, tips, col)
        if depth < 2 and R.random() < .4 or i == n - 1: tips.append((x, y, depth))
    p.setPen(Qt.NoPen)

def tree(roots, size, soft):
    l = layer(); q = painter(l); tips = []
    for r in roots: branch(q, *r, 2, tips, QColor(34, 9, 24))
    R.shuffle(tips); spots = []
    for x, y, d in tips:
        for _ in range(R.choice((1, 1, 2, 3))): spots.append((x + R.gauss(0, size * .8), y + R.gauss(0, size * .7)))
    for back in (True, False):
        for x, y in spots[::2] if back else spots[1::2]:
            near = max(0, 1 - math.hypot(x - MOON.x(), y - MOON.y()) / 900)
            flower(q, x, y, size * R.uniform(.7, 1.15) * (1 if back else .95), max(0, min(1, (.12 if back else .42) + near * .5 + R.uniform(-.1, .14))))
    q.end(); return blur(l, soft) if soft else l

p.setOpacity(.75); p.drawImage(0, 0, tree([(1990, 1010, 218, 620, 20), (1960, 60, 160, 520, 16)], 15, 3)); p.setOpacity(1)
p.drawImage(0, 0, tree([(1980, 250, 172, 830, 40), (1700, -40, 118, 430, 22), (1985, 700, 196, 560, 27)], 25, 0))
# Loose petals, and a few big blurred ones close to the eye.
for _ in range(34):
    p.save(); p.translate(R.uniform(620, W), R.uniform(80, H - 40)); p.rotate(R.uniform(0, 360)); s = R.uniform(7, 15); p.scale(s, s * R.uniform(.4, 1)); p.setBrush(QColor(255, R.randint(110, 190), 210, R.randint(110, 220))); p.drawPath(PETAL); p.restore()
f = layer(); q = painter(f)
for x, y, s in ((1800, 985, 150), (1560, 1050, 105), (1905, 620, 90)): flower(q, x, y, s, .5, .9)
q.end(); p.drawImage(0, 0, blur(f, 12))
# The left stays dark and calm: the buttons stand there.
g = QLinearGradient(0, 0, W * .52, 0); g.setColorAt(0, QColor(6, 2, 6, 205)); g.setColorAt(.5, QColor(6, 2, 6, 130)); g.setColorAt(1, QColor(6, 2, 6, 0)); p.fillRect(0, 0, W, H, g)
p.end(); print(img.save(OUT))
