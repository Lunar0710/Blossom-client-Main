"""Minecraft's own text fields, check boxes, scroll bars, tabs and spare buttons in Blossom's look:
python dev/font/widgets.py (needs PySide6, run in launcher/). Drawn four times finer than the originals."""
import json
from pathlib import Path
from PySide6.QtCore import QPointF, QRectF, Qt
from PySide6.QtGui import QColor, QImage, QPainter, QPen

OUT = Path('../client/src/main/resources/assets/minecraft/textures/gui/sprites/widget'); OUT.mkdir(parents=True, exist_ok=True)
S = 4
CARD, HOVER, OFF, FIELD = '#cc17171a', '#e62e2e34', '#80101012', '#d9080809'
LINE, HOT, PINK, INK, DIM = '#38383e', '#c23f84', '#ff4fab', '#f4f3f5', '#6c6a72'

def box(name, w, h, fill, line, r=6, nine=None, art=None):
    img = QImage(w * S, h * S, QImage.Format_ARGB32_Premultiplied); img.fill(Qt.transparent)
    p = QPainter(img); p.setRenderHint(QPainter.Antialiasing); p.scale(S, S)
    p.setPen(QPen(QColor(line), 1) if line else Qt.NoPen); p.setBrush(QColor(fill)); i = .5 if line else 0
    p.drawRoundedRect(QRectF(i, i, w - 2 * i, h - 2 * i), r, r)
    if art: art(p)
    p.end(); img.save(str(OUT / f'{name}.png'))
    if nine: (OUT / f'{name}.png.mcmeta').write_text(json.dumps({'gui': {'scaling': {'type': 'nine_slice', 'width': w, 'height': h, 'border': nine}}}) + '\n')

def lines(col, *paths, width=1.6):
    def art(p):
        p.setPen(QPen(QColor(col), width, Qt.SolidLine, Qt.RoundCap, Qt.RoundJoin)); p.setBrush(Qt.NoBrush)
        for path in paths: p.drawPolyline([QPointF(*q) for q in path])
    return art

for state, fill, line in (('', CARD, LINE), ('_highlighted', HOVER, HOT), ('_disabled', OFF, '#1c1c1f')): box('button' + state, 200, 20, fill, line, nine=7)
for state, line in (('', LINE), ('_highlighted', PINK)):
    box('text_field' + state, 200, 20, FIELD, line, nine=7)
    box('checkbox' + state, 17, 17, FIELD if not state else HOVER, line if state else HOT, 4.5)
    box('checkbox_selected' + state, 17, 17, PINK if not state else '#ff7cc2', None, 4.5, art=lines('#1c0411', ((4.6, 8.8), (7.4, 11.6), (12.6, 5.6)), width=2))
    box('slider' + state, 200, 20, CARD if not state else HOVER, LINE if not state else HOT, nine=7)
    box('slider_handle' + state, 8, 20, PINK if not state else '#ff7cc2', None, 4, nine={'left': 4, 'right': 3, 'top': 4, 'bottom': 4})
    box('tab' + state, 130, 24, '#b3101012' if not state else HOVER, LINE if not state else HOT, nine=7)
    box('tab_selected' + state, 130, 24, HOVER, PINK, nine=7)
    box('cross_button' + state, 14, 14, CARD if not state else HOVER, LINE if not state else HOT, 4, art=lines(INK, ((4.7, 4.7), (9.3, 9.3)), ((9.3, 4.7), (4.7, 9.3)), width=1.3))
for name, shackle in (('locked', ((7.2, 9.5), (7.2, 7), (8.4, 5.4), (11.6, 5.4), (12.8, 7), (12.8, 9.5))), ('unlocked', ((7.2, 9.5), (7.2, 5.6), (8.4, 4), (11.6, 4), (12.8, 5.6)))):
    for state, fill, line in (('', CARD, LINE), ('_highlighted', HOVER, HOT), ('_disabled', OFF, '#1c1c1f')):
        col = DIM if state == '_disabled' else PINK if name == 'locked' else INK
        def art(p, col=col, shackle=shackle):
            lines(col, shackle, width=1.4)(p); p.setPen(Qt.NoPen); p.setBrush(QColor(col)); p.drawRoundedRect(QRectF(5.6, 9, 8.8, 6.6), 1.6, 1.6)
        box(f'{name}_button{state}', 20, 20, fill, line, art=art)
box('scroller', 6, 32, PINK, None, 3, nine=3)
box('scroller_background', 6, 32, '#33ffffff', None, 3, nine=3)
print(len(list(OUT.glob('*.png'))), 'sprites')
