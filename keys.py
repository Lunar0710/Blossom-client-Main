"""Licence keys. The app only opens with a key, and only the owner can make keys.

A key is signed: 1 byte version, 4 bytes end (0 = never), 4 random bytes, 5 bytes PC code, 64 bytes Ed25519 signature. It only
works on the PC with that code; version 1 had none and is no longer accepted. The app knows only the
public half, so nothing in it can be used to make keys. The private half is owner.key in the owner's data folder.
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
import winreg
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


def pc():
    """This PC's code, "ABCD-EFGH": from the id Windows gives itself when installed, which cannot be read back out of it."""
    with winreg.OpenKey(winreg.HKEY_LOCAL_MACHINE, r"SOFTWARE\Microsoft\Cryptography", 0, winreg.KEY_READ | winreg.KEY_WOW64_64KEY) as k:
        guid = winreg.QueryValueEx(k, "MachineGuid")[0]
    code = base64.b32encode(hashlib.sha256(b"MasterlineHunter" + guid.encode()).digest()[:5]).decode()
    return f"{code[:4]}-{code[4:]}"


def _pc_bytes(code):
    """The five bytes of a PC code, or None if it is not one."""
    code = re.sub(r"[\s-]", "", code).upper()
    return base64.b32decode(code) if re.fullmatch("[A-Z2-7]{8}", code) else None


def make(private, seconds, code, now=None):
    """A new key for the PC with this code that ends so many seconds from now; 0 = never."""
    data = struct.pack(">BI4s5s", 2, int((now or time.time()) + seconds) if seconds else 0, os.urandom(4), _pc_bytes(code))
    return "MH-" + base64.urlsafe_b64encode(data + private.sign(data)).decode().rstrip("=")


def opened(key, public=None):
    """(end, PC bytes) of a key, end 0 = never; None if the owner did not make it."""
    key = re.sub(r"\s", "", key).removeprefix("MH-")  # chats break long lines
    try:
        raw = base64.b64decode(key + "=" * (-len(key) % 4), altchars=b"-_", validate=True)
        version, end, _, device = struct.unpack(">BI4s5s", raw[:14])
        Ed25519PublicKey.from_public_bytes(bytes.fromhex(public or PUBLIC)).verify(raw[14:], raw[:14])
    except (ValueError, struct.error, InvalidSignature):
        return None
    return (end, device) if version == 2 else None


def problem(key, public=None, code=None):
    """Why a key does not open the app, or "" if it does."""
    # ponytail: trusts the computer's clock and knows no recall of single keys; both would need a server.
    found = opened(key, public)
    if not found:
        return "Dieser Key stimmt nicht. Kopiere ihn komplett, er fängt mit MH- an."
    if found[1] != _pc_bytes(code or pc()):
        return "Dieser Key gehört zu einem anderen PC."
    return "Dieser Key ist abgelaufen." if found[0] and found[0] <= time.time() else ""


def until(end):
    return "läuft nie ab" if end == 0 else f"bis {datetime.fromtimestamp(end):%d.%m.%Y, %H:%M} Uhr"


def saved(folder=DATA):
    try:
        return (folder / "key.txt").read_text(encoding="utf-8")
    except (OSError, UnicodeDecodeError):
        return ""


def allowed():
    return bool(owner()) or not problem(saved())


class Ask(QDialog):
    """Shown instead of the app until a valid key is entered."""

    def __init__(self):
        super().__init__()
        self.setWindowTitle("Masterline Hunter")
        self.setFixedWidth(460)
        title = QLabel("Key eingeben")
        title.setStyleSheet("font: 18pt 'Bahnschrift'")
        self.note = QLabel(problem(saved()) if saved() else "Schick Lunar deinen PC-Code, dann bekommst du einen Key für diesen PC.",
                           wordWrap=True, objectName="muted")
        code, copy = QLabel(pc(), textInteractionFlags=Qt.TextSelectableByMouse), QPushButton("PC-Code kopieren", autoDefault=False)
        code.setStyleSheet("font: 16pt 'Bahnschrift'")
        copy.clicked.connect(lambda: (QApplication.clipboard().setText(pc()), copy.setText("Kopiert")))
        mine = QHBoxLayout()
        mine.addWidget(code, 1)
        mine.addWidget(copy)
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
        lay.addWidget(title)
        lay.addWidget(self.note)
        lay.addLayout(mine)
        lay.addWidget(self.field)
        lay.addLayout(row)

    def enter(self):
        key = self.field.text()
        wrong = problem(key)
        if not wrong:
            (DATA / "key.txt").write_text(key.strip(), encoding="utf-8")
            self.accept()
        else:
            self.note.setText(wrong)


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
        self.code = QLineEdit(placeholderText="PC-Code, zeigt der Hunter beim Start an (ABCD-EFGH)", accessibleName="PC-Code")
        make_btn = QPushButton("Key erstellen und kopieren", objectName="main")
        make_btn.setDefault(True)
        make_btn.clicked.connect(self.create)
        self.note = QLabel("Jeder Key geht nur auf dem PC mit diesem Code. Die Zeit läuft ab dem Erstellen.", objectName="muted", wordWrap=True)
        self.list = QListWidget(wordWrap=True)
        self.list.itemClicked.connect(self.copy)
        lay = QVBoxLayout(self)
        lay.setContentsMargins(24, 20, 24, 20)
        lay.setSpacing(12)
        lay.addLayout(row)
        for w in (self.code, self.name, make_btn, self.note):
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
            found = opened(k["key"])
            end = found and found[0]
            state = "alter Key, geht nicht mehr" if end is None else "abgelaufen" if end and end < time.time() else until(end)
            self.list.addItem(f"{k['name'] or 'Ohne Namen'}: {k['span']}, {state}")

    def create(self):
        label, seconds = SPANS[self.spans.checkedId()]
        if not _pc_bytes(self.code.text()):
            self.note.setText("Trag zuerst den PC-Code ein. Er hat acht Zeichen, zum Beispiel ABCD-EFGH.")
            self.code.setFocus()
            return
        key = make(self.private, seconds, self.code.text())
        (DATA / "keys_made.json").write_text(json.dumps(
            self.made() + [{"key": key, "name": self.name.text().strip(), "span": label}], ensure_ascii=False, indent=1), encoding="utf-8")
        self.name.clear()
        self.code.clear()
        self.show_made()
        QApplication.clipboard().setText(key)
        self.note.setText(f"Key für {label} kopiert, {until(opened(key)[0])}. Mit Strg+V verschicken.")

    def copy(self, item):
        QApplication.clipboard().setText(self.keys[self.list.row(item)]["key"])
        self.note.setText("Key nochmal kopiert.")


if __name__ == "__main__" and sys.argv[1:] == ["--new-owner"]:
    new = Ed25519PrivateKey.generate()
    with open(DATA / "owner.key", "x") as f:  # never over an existing one
        f.write(new.private_bytes_raw().hex())
    print(f'PUBLIC = "{_raw_public(new)}"')
