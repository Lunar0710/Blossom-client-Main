"""The start screen: a turning Masterline Rod while the updater looks for a new version."""
import math
import sys
import threading
import time
from pathlib import Path

from PySide6.QtCore import QPointF, QRect, QRectF, Qt, QTimer, Signal
from PySide6.QtGui import QColor, QPainter, QPixmap, QRadialGradient
from PySide6.QtWidgets import QWidget

import updater

SHOW_AT_LEAST = 1.6  # seconds, so it does not just flash up


def glow(p, x, y, size, tint, strength):
    g = QRadialGradient(x, y, size)
    c = QColor(tint)
    for at, share in ((0, 1), (0.35, 0.45), (1, 0)):
        c.setAlpha(int(strength * share))
        g.setColorAt(at, c)
    p.setBrush(g)
    p.drawEllipse(QPointF(x, y), size, size)


class Splash(QWidget):
    progress = Signal(int)
    checked = Signal(object)  # None: start; "update": close, the new version takes over; a text: what went wrong

    def __init__(self, version, then, moving=True):
        super().__init__(None, Qt.FramelessWindowHint | Qt.WindowStaysOnTopHint | Qt.SplashScreen)
        self.setAttribute(Qt.WA_TranslucentBackground)
        self.setAttribute(Qt.WA_ShowWithoutActivating)
        self.setFixedSize(340, 400)
        self.rod = QPixmap(str(Path(__file__).resolve().parent / "masterline.png"))  # from the Fisch wiki
        self.version, self.then, self.moving = version, then, moving
        self.text, self.begun = "Suche nach Updates", time.monotonic()
        self.progress.connect(lambda percent: self.say(f"Neue Version, {percent} %"))
        self.checked.connect(self.finish)
        self.timer = QTimer(self, interval=16, timeout=self.update)
        if moving:
            self.timer.start()
        threading.Thread(target=self.work, daemon=True).start()

    def work(self):
        result = None
        try:
            info = updater.check(self.version) if getattr(sys, "frozen", False) else None  # from source there is nothing to replace
            if info:
                self.progress.emit(0)
                updater.install(info, self.progress.emit)
                result = "update"
        except Exception as e:  # a failed update must never keep the app from starting
            result = f"Update ging nicht ({e}). Ich starte die alte Version."
        self.checked.emit(result)

    def say(self, text):
        self.text = text
        self.update()

    def finish(self, result):
        wait = max(0.0, SHOW_AT_LEAST - (time.monotonic() - self.begun))
        if result == "update":
            self.say("Starte die neue Version")
        elif result:
            self.say(result)
            wait = 3
        QTimer.singleShot(int(wait * 1000), lambda: self.then(result == "update"))

    def paintEvent(self, _):
        p = QPainter(self)
        p.setRenderHint(QPainter.Antialiasing)
        t = time.monotonic() - self.begun if self.moving else 0.0
        middle = QPointF(self.width() / 2, 172)
        p.setPen(Qt.NoPen)
        p.setBrush(QColor(5, 9, 12, 215))
        p.drawRoundedRect(QRectF(8, 8, self.width() - 16, self.height() - 16), 18, 18)
        for k in range(10):  # sparks thrown off by the turning tip
            life = (t * 0.7 + k / 10) % 1 if self.moving else 0.5
            angle = math.radians(200 * (t - life * 0.5) + 36 * k)
            far = 118 + 34 * life
            p.setBrush(QColor(*((255, 185, 138) if k % 2 else (143, 220, 251)), int(230 * (1 - life))))
            p.drawEllipse(QPointF(middle.x() + far * math.sin(angle), middle.y() - far * math.cos(angle)), 2.2, 2.2)
        p.save()
        p.translate(middle)
        p.setRenderHint(QPainter.SmoothPixmapTransform)
        p.rotate(200 * t)
        glow(p, 0, 0, 130, "#6fd0f7", 46 + 14 * math.sin(t * 4))
        p.drawPixmap(QRectF(-59, -150, 118, 300), self.rod, QRectF(self.rod.rect()))
        p.restore()
        for y, text, size, tint in ((322, "Masterline Hunter", 15, "#eef4f7"), (350, self.text, 10, "#93a3ad")):
            f = p.font()
            f.setFamily("Bahnschrift" if size > 12 else "Segoe UI")
            f.setPointSizeF(size)
            p.setFont(f)
            p.setPen(QColor(tint))
            p.drawText(QRect(20, y, self.width() - 40, 34), Qt.AlignHCenter | Qt.AlignTop | Qt.TextWordWrap, text)
