"""Licence keys. The app only opens with a key, and only the owner can make keys.

A key is signed: 1 byte version, 4 bytes end (0 = never), 8 random bytes, 64 bytes Ed25519 signature. The first PC that uses it
gets it for good: server/index.js remembers which one. Version 2 had a PC code inside, which no longer matters; version 1 is
no longer accepted. The app knows only the public half, so nothing in it can be used to make keys. The private half is owner.key in the owner's data folder.
Once, for a new owner: python keys.py --new-owner, then put the printed line into PUBLIC. All older keys stop working then.
"""
import base64
import hashlib
import json
import os
import re
import struct
import sys
import time
import urllib.request
import winreg
from datetime import datetime
from pathlib import Path

from cryptography.exceptions import InvalidSignature
from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PrivateKey, Ed25519PublicKey
from PySide6.QtCore import Qt
from PySide6.QtWidgets import (QApplication, QButtonGroup, QDialog, QHBoxLayout, QLabel, QLineEdit, QListWidget, QPushButton, QVBoxLayout)

PUBLIC = "2d0a52725e6eee58aaceb7f7ec7d6dca9e6063e6ef6d4769305a6c2da9883779"
SERVER = "https://hunter-keys.nexora-server-worker.workers.dev"
DATA = Path(os.environ["APPDATA"]) / "MasterlineHunter"
DAY = 86400
SPANS = (("1 Tag", DAY), ("7 Tage", 7 * DAY), ("1 Monat", 30 * DAY), ("Permanent", 0))


def _raw_public(private):
    return private.public_key().public_bytes(serialization.Encoding.Raw, serialization.PublicFormat.Raw).hex()


def owner(folder=DATA, public=None):
    """The private half, or None on everybody else's computer."""
    try:
        private = Ed25519PrivateKey.from_private_bytes(bytes.fromhex((folder / "owner.key").read_text().strip()))
    except (OSError, ValueError):
        return None
    return private if _raw_public(private) == (public or PUBLIC) else None


def pc():
    """This PC's code, "ABCD-EFGH": from the id Windows gives itself when installed, which cannot be read back out of it."""
    with winreg.OpenKey(winreg.HKEY_LOCAL_MACHINE, r"SOFTWARE\Microsoft\Cryptography", 0, winreg.KEY_READ | winreg.KEY_WOW64_64KEY) as k:
        guid = winreg.QueryValueEx(k, "MachineGuid")[0]
    code = base64.b32encode(hashlib.sha256(b"MasterlineHunter" + guid.encode()).digest()[:5]).decode()
    return f"{code[:4]}-{code[4:]}"


def make(private, seconds, now=None):
    """A new key that ends so many seconds from now; 0 = never."""
    data = struct.pack(">BI8s", 3, int((now or time.time()) + seconds) if seconds else 0, os.urandom(8))
    return "MH-" + base64.urlsafe_b64encode(data + private.sign(data)).decode().rstrip("=")


def clean(key):
    return re.sub(r"\s", "", key)  # chats break long lines


def opened(key, public=None):
    """The end of a key, 0 = never; None if the owner did not make it."""
    key = clean(key).removeprefix("MH-")
    try:
        raw = base64.b64decode(key + "=" * (-len(key) % 4), altchars=b"-_", validate=True)
        version, end = struct.unpack(">BI", raw[:5])
        size = {2: 14, 3: 13}.get(version, 0)
        Ed25519PublicKey.from_public_bytes(bytes.fromhex(public or PUBLIC)).verify(raw[size:], raw[:size])
    except (ValueError, struct.error, InvalidSignature):
        return None
    return end if size else None


def problem(key, public=None):
    """Why a key does not open the app, or "" if it does."""
    # ponytail: trusts the computer's clock after the first use and knows no recall of single keys.
    end = opened(key, public)
    if end is None:
        return "Dieser Key stimmt nicht. Kopiere ihn komplett, er fängt mit MH- an."
    return "Dieser Key ist abgelaufen." if end and end <= time.time() else ""


def _mark(key):
    """Written next to a key once the server gave it to this PC; copied to another PC it does not fit."""
    return hashlib.sha256((clean(key) + pc()).encode()).hexdigest()


def redeem(key, public=None, server=None):
    """Binds a key to this PC and saves it. Returns why it did not work, or ""."""
    wrong = problem(key, public)
    if wrong:
        return wrong
    ask = urllib.request.Request(server or SERVER, json.dumps({"key": clean(key), "pc": pc()}).encode(),
                                 {"Content-Type": "application/json", "User-Agent": "MasterlineHunter"})
    try:
        with urllib.request.urlopen(ask, timeout=10) as r:
            answer = json.load(r)
    except (OSError, ValueError):
        return "Der Key-Server ist gerade nicht erreichbar. Beim ersten Einlösen brauchst du Internet, versuch es gleich nochmal."
    if answer.get("ok") is not True:
        return "Dieser Key ist abgelaufen." if answer.get("why") == "expired" else "Dieser Key wird schon auf einem anderen PC benutzt."
    DATA.mkdir(parents=True, exist_ok=True)
    (DATA / "key.txt").write_text(f"{clean(key)}\n{_mark(key)}", encoding="utf-8")
    return ""


def until(end):
    return "läuft nie ab" if end == 0 else f"bis {datetime.fromtimestamp(end):%d.%m.%Y, %H:%M} Uhr"


def saved():
    """(key, mark); no mark yet if the key is from before 0.2.3."""
    try:
        key, _, mark = (DATA / "key.txt").read_text(encoding="utf-8").strip().partition("\n")
        return key, mark.strip()
    except (OSError, UnicodeDecodeError):
        return "", ""


def allowed(public=None):
    key, mark = saved()
    return bool(owner()) or not problem(key, public) and mark == _mark(key)


class Ask(QDialog):
    """Shown instead of the app until a valid key is entered."""

    def __init__(self, why=""):
        super().__init__()
        self.setWindowTitle("Masterline Hunter")
        self.setFixedWidth(460)
        title = QLabel("Key eingeben")
        title.setStyleSheet("font: 18pt 'Bahnschrift'")
        self.note = QLabel(why or "Beim Einlösen gehört der Key fest zu diesem PC.", wordWrap=True, objectName="muted")
        self.field = QLineEdit(saved()[0], placeholderText="MH-…", clearButtonEnabled=True, accessibleName="Key")
        go, leave = QPushButton("Freischalten", objectName="main"), QPushButton("Beenden", objectName="quiet", autoDefault=False)
        go.setDefault(True)
        go.clicked.connect(self.enter)
        leave.clicked.connect(self.reject)
        row = QHBoxLayout()
        row.addStretch(1)
        row.addWidget(leave)
        row.addWidget(go)
        lay = QVBoxLayout(self)
        lay.setContentsMargins(24, 20, 24, 20)
        lay.setSpacing(12)
        lay.addWidget(title)
        lay.addWidget(self.note)
        lay.addWidget(self.field)
        lay.addLayout(row)

    def enter(self):
        wrong = redeem(self.field.text())
        self.note.setText(wrong)
        if not wrong:
            self.accept()


def unlock():
    """True once the app may open: asks for a key if there is none that works here."""
    if allowed():
        return True
    key = saved()[0]
    why = redeem(key) if key else ""  # from before 0.2.3: gets bound without asking
    return bool(key and not why) or bool(Ask(why).exec())


class Maker(QDialog):
    """The owner's window: makes keys and remembers them."""

    def __init__(self, private, parent=None):
        super().__init__(parent)
        self.private = private
        self.setWindowTitle("Keys")
        self.resize(560, 460)
        self.spans, row = QButtonGroup(self), QHBoxLayout()
        for n, (label, _) in enumerate(SPANS):
            b = QPushButton(label, checkable=True, checked=n == 0, autoDefault=False)
            self.spans.addButton(b, n)
            row.addWidget(b, 1)
        self.name = QLineEdit(placeholderText="Für wen? (nur für dich, steht nicht im Key)", accessibleName="Für wen")
        make_btn = QPushButton("Key erstellen und kopieren", objectName="main")
        make_btn.setDefault(True)
        make_btn.clicked.connect(self.create)
        self.note = QLabel("Der Key gehört dem PC, auf dem er zuerst eingelöst wird. Die Zeit läuft ab dem Erstellen.", objectName="muted", wordWrap=True)
        self.list = QListWidget(wordWrap=True)
        self.list.itemClicked.connect(self.copy)
        lay = QVBoxLayout(self)
        lay.setContentsMargins(24, 20, 24, 20)
        lay.setSpacing(12)
        lay.addLayout(row)
        for w in (self.name, make_btn, self.note):
            lay.addWidget(w)
        lay.addWidget(self.list, 1)
        self.show_made()

    def made(self):
        try:
            return json.loads((DATA / "keys_made.json").read_text(encoding="utf-8"))
        except (OSError, ValueError):
            return []

    def show_made(self):
        self.list.clear()
        self.keys = self.made()[::-1]
        for k in self.keys:
            end = opened(k["key"])
            state = "alter Key, geht nicht mehr" if end is None else "abgelaufen" if end and end < time.time() else until(end)
            self.list.addItem(f"{k['name'] or 'Ohne Namen'}: {k['span']}, {state}")

    def create(self):
        label, seconds = SPANS[self.spans.checkedId()]
        key = make(self.private, seconds)
        (DATA / "keys_made.json").write_text(json.dumps(
            self.made() + [{"key": key, "name": self.name.text().strip(), "span": label}], ensure_ascii=False, indent=1), encoding="utf-8")
        self.name.clear()
        self.show_made()
        QApplication.clipboard().setText(key)
        self.note.setText(f"Key für {label} kopiert, {until(opened(key))}. Mit Strg+V verschicken.")

    def copy(self, item):
        QApplication.clipboard().setText(self.keys[self.list.row(item)]["key"])
        self.note.setText("Key nochmal kopiert.")


if __name__ == "__main__" and sys.argv[1:] == ["--new-owner"]:
    new = Ed25519PrivateKey.generate()
    with open(DATA / "owner.key", "x") as f:  # never over an existing one
        f.write(new.private_bytes_raw().hex())
    print(f'PUBLIC = "{_raw_public(new)}"')
