"""Pictures of fish and rods from the Fisch wiki: fetched when first shown, then kept on disk."""
import hashlib
from collections import deque
from urllib.parse import quote

from PySide6.QtCore import QObject, QUrl, Signal
from PySide6.QtGui import QPixmap
from PySide6.QtNetwork import QNetworkAccessManager, QNetworkReply, QNetworkRequest

BASE = "https://static.wikitide.net/fischwiki/"


def addresses(name):
    """Small version first; the wiki has none when the original is small already."""
    file = name.replace(" ", "_") + ".png"
    h, safe = hashlib.md5(file.encode()).hexdigest(), quote(file)
    path = f"{h[0]}/{h[:2]}/{safe}"
    return [f"{BASE}thumb/{path}/250px-{safe}", BASE + path]


class Pictures(QObject):
    ready = Signal(str)

    def __init__(self, folder, online=True):
        super().__init__()
        folder.mkdir(parents=True, exist_ok=True)
        self.folder, self.online = folder, online
        self.net, self.known, self.waiting, self.running = QNetworkAccessManager(self), {}, deque(), 0

    def get(self, name):
        """The picture, or None while it is on its way (or does not exist)."""
        if name not in self.known:
            self.known[name] = None
            file = self.file(name)
            picture = QPixmap(str(file)) if file.exists() else QPixmap()
            if not picture.isNull():
                self.known[name] = picture
            elif self.online:
                self.waiting.appendleft((name, addresses(name)))  # what was asked for last is on screen now
                self.next()
        return self.known[name]

    def file(self, name):
        return self.folder / (hashlib.md5(name.encode()).hexdigest() + ".png")

    def next(self):
        while self.waiting and self.running < 3:
            name, urls = self.waiting.popleft()
            request = QNetworkRequest(QUrl.fromEncoded(urls[0].encode()))
            request.setHeader(QNetworkRequest.UserAgentHeader, "MasterlineHunter")
            request.setTransferTimeout(15000)
            reply = self.net.get(request)
            self.running += 1
            reply.finished.connect(lambda r=reply, n=name, rest=urls[1:]: self.arrived(r, n, rest))

    def arrived(self, reply, name, rest):
        self.running -= 1
        data = bytes(reply.readAll()) if reply.error() == QNetworkReply.NoError else b""
        reply.deleteLater()
        picture = QPixmap()
        if data and len(data) < 5_000_000 and picture.loadFromData(data):
            self.known[name] = picture
            self.file(name).write_bytes(data)
            self.ready.emit(name)
        elif rest:
            self.waiting.append((name, rest))
        self.next()
