"""Licence keys. The app only opens with a key, and only the owner can make keys.

A key is signed: 1 byte version, 4 bytes end (0 = never), 4 random bytes, 64 bytes Ed25519 signature. The app knows only the
public half, so nothing in it can be used to make keys. The private half is owner.key in the owner's data folder.
Once, for a new owner: python keys.py --new-owner, then put the printed line into PUBLIC. All older keys stop working then.
"""
import base64
import json
import os
import re
import struct
import sys
import time
from datetime import datetime
from pathlib import Path

from cryptography.exceptions import InvalidSignature
from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PrivateKey, Ed25519PublicKey
from PySide6.QtCore import Qt
from PySide6.QtWidgets import (QApplication, QButtonGroup, QDialog, QHBoxLayout, QLabel, QLineEdit, QListWidget, QPushButton, QVBoxLayout)

PUBLIC = "2d0a52725e6eee58aaceb7f7ec7d6dca9e6063e6ef6d4769305a6c2da9883779"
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


def make(private, seconds, now=None):
    """A new key that ends so many seconds from now; 0 = never."""
    data = struct.pack(">BI4s", 1, int((now or time.time()) + seconds) if seconds else 0, os.urandom(4))
    return "MH-" + base64.urlsafe_b64encode(data + private.sign(data)).decode().rstrip("=")


def end_of(key, public=None):
    """When a key ends (0 = never), or None if the owner did not make it."""
    key = re.sub(r"\s", "", key).removeprefix("MH-")  # chats break long lines
    try:
        raw = base64.b64decode(key + "=" * (-len(key) % 4), altchars=b"-_", validate=True)
        version, end, _ = struct.unpack(">BI4s", raw[:9])
        Ed25519PublicKey.from_public_bytes(bytes.fromhex(public or PUBLIC)).verify(raw[9:], raw[:9])
    except (ValueError, struct.error, InvalidSignature):
        return None
    return end if version == 1 else None


def valid(key, public=None):
    # ponytail: trusts the computer's clock and knows no recall of single keys; both would need a server.
    end = end_of(key, public)
    return end is not None and (end == 0 or time.time() < end)


def until(end):
    return "läuft nie ab" if end == 0 else f"bis {datetime.fromtimestamp(end):%d.%m.%Y, %H:%M} Uhr"


def saved(folder=DATA):
    try:
        return (folder / "key.txt").read_text(encoding="utf-8")
    except (OSError, UnicodeDecodeError):
        return ""


def allowed():
    return bool(owner()) or valid(saved())


class Ask(QDialog):
    """Shown instead of the app until a valid key is entered."""

    def __init__(self):
        super().__init__()
        self.setWindowTitle("Masterline Hunter")
        self.setFixedWidth(460)
        title = QLabel("Key eingeben")
        title.setStyleSheet("font: 18pt 'Bahnschrift'")
        old = end_of(saved())
        self.note = QLabel("Dein Key ist abgelaufen. Mit einem neuen geht es weiter." if old else
                           "Ohne Key startet der Hunter nicht. Du bekommst ihn von Lunar.", wordWrap=True, objectName="muted")
        self.field = QLineEdit(placeholderText="MH-…", clearButtonEnabled=True, accessibleName="Key")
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
        for w in (title, self.note, self.field):
            lay.addWidget(w)
        lay.addLayout(row)

    def enter(self):
        key = self.field.text()
        if valid(key):
            (DATA / "key.txt").write_text(key.strip(), encoding="utf-8")
            self.accept()
        else:
            self.note.setText("Dieser Key ist abgelaufen." if end_of(key) else "Dieser Key stimmt nicht. Kopiere ihn komplett, er fängt mit MH- an.")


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
        self.note = QLabel("Die Zeit läuft ab dem Erstellen.", objectName="muted", wordWrap=True)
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
            end = end_of(k["key"])
            state = "ungültig" if end is None else "abgelaufen" if end and end < time.time() else until(end)
            self.list.addItem(f"{k['name'] or 'Ohne Namen'}: {k['span']}, {state}")

    def create(self):
        label, seconds = SPANS[self.spans.checkedId()]
        key = make(self.private, seconds)
        (DATA / "keys_made.json").write_text(json.dumps(
            self.made() + [{"key": key, "name": self.name.text().strip(), "span": label}], ensure_ascii=False, indent=1), encoding="utf-8")
        self.name.clear()
        self.show_made()
        QApplication.clipboard().setText(key)
        self.note.setText(f"Key für {label} kopiert, {until(end_of(key))}. Mit Strg+V verschicken.")

    def copy(self, item):
        QApplication.clipboard().setText(self.keys[self.list.row(item)]["key"])
        self.note.setText("Key nochmal kopiert.")


if __name__ == "__main__" and sys.argv[1:] == ["--new-owner"]:
    new = Ed25519PrivateKey.generate()
    with open(DATA / "owner.key", "x") as f:  # never over an existing one
        f.write(new.private_bytes_raw().hex())
    print(f'PUBLIC = "{_raw_public(new)}"')
