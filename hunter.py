"""Masterline Hunter: shows which Fisch fish and rods are still missing for the Masterline Rod."""
import ctypes
import json
import math
import os
import re
import sys
import time
import winsound
from collections import Counter
from difflib import SequenceMatcher
from concurrent.futures import ThreadPoolExecutor
from ctypes import wintypes
from pathlib import Path

from PySide6.QtCore import (QAbstractNativeEventFilter, QEasingCurve, QObject, QPointF, QRect, QRectF, QSize, Qt, QTimer, QUrl,
                            QVariantAnimation, Signal)
from PySide6.QtGui import (QColor, QDesktopServices, QFont, QGuiApplication, QIcon, QImage, QLinearGradient, QPainter, QPixmap, QPolygonF,
                           QRadialGradient)
from PySide6.QtWidgets import (QApplication, QCheckBox, QComboBox, QGraphicsOpacityEffect, QHBoxLayout, QLabel, QLineEdit, QListWidget, QListWidgetItem,
                               QPushButton, QScrollArea, QStyle, QStyledItemDelegate, QVBoxLayout, QWidget)

import game
import keys
import mastery
import scan
import splash
from check import JOINED, Check, Halt
from pictures import Pictures

VERSION = "0.2.8-beta"
HERE = Path(__file__).resolve().parent
DATA = Path(os.environ["APPDATA"]) / "MasterlineHunter"
WIKI = "https://fischipedia.org/wiki/"
DATA.mkdir(parents=True, exist_ok=True)
# base and the three glows (centre, below left, above right) paint the window; box is the overlay's gradient.
THEMES = {
    "Schwarz": dict(dark=True, ink="#eef4f7", muted="#93a3ad", accent="#6fd0f7", strong="#8fdcfb", warm="#ffb98a", line="#2b3338",
                    field="#14181b", panel="rgba(255,255,255,10)", alt="rgba(255,255,255,9)", select="#17455a", popup="#14181b",
                    base="#000000", glows=("#0a0d0f", "#0b2a38", "#33200f"),
                    box=("rgba(7,24,32,240)", "rgba(5,6,8,240)", "rgba(36,22,12,240)")),
    "Masterline": dict(dark=False, ink="#12384a", muted="#486774", accent="#6fd0f7", strong="#0f7f9c", warm="#b8602c", line="#b5dbea",
                       field="rgba(255,255,255,170)", panel="rgba(255,255,255,120)", alt="rgba(190,230,246,70)", select="#a9e2fa",
                       popup="#ffffff", base="#e3f3fa", glows=("#ffffff", "#8fd8f8", "#ffc9a3"),
                       box=("rgba(178,226,247,242)", "rgba(240,248,251,242)", "rgba(255,214,184,242)")),
    "Mitternacht": dict(dark=True, ink="#e9ecff", muted="#9aa3cf", accent="#8f9bff", strong="#b3bbff", warm="#ff9ad5", line="#2f3763",
                        field="#171c3a", panel="rgba(255,255,255,12)", alt="rgba(255,255,255,10)", select="#333f86", popup="#171c3a",
                        base="#0b0e22", glows=("#12173a", "#1c2a6b", "#43205a"),
                        box=("rgba(22,30,78,240)", "rgba(12,15,36,240)", "rgba(54,26,72,240)")),
}
T = dict(THEMES["Schwarz"])
WIKI_INFO = {"sources": {}, "routes": {}, "hidden": set(), "colours": {}, "have": lambda i, item: 0, "ways": {}, "own": lambda rod: False, "obtainable": set(), "fish": {}, "progress": lambda i, q: (0, q["total"], False)}  # filled by Store: where items come from, ways, "???" places
MASTERY = mastery.load()  # "rods": quests of every rod, "ways": what gives their mutations
GERMAN = json.loads((HERE / "german.json").read_text(encoding="utf-8"))  # "texts": whole sentences, "words": weather, sources …
GERMAN_WORDS = re.compile("|".join(rf"(?<!\w){re.escape(w)}(?!\w)" for w in sorted(GERMAN["words"], key=len, reverse=True)))
# Sunken Chests: every 70 minutes for 10 minutes. The wiki's coordinates of where they can lie.
CHESTS = {
    "Moosewood": ("936, 130, -159", "693, 130, -362", "613, 130, 498", "285, 130, 564", "283, 130, -159"),
    "Roslit Bay": ("-1179, 130, 565", "-1217, 130, 201", "-1967, 130, 980", "-2444, 130, 266", "-2444, 130, -37"),
    "Sunstone Island": ("-852, 130, -1560", "-1000, 130, -751", "-1500, 130, -750", "-1547, 130, -1080", "-1618, 130, -1560"),
    "Terrapin Island": ("798, 130, 1667", "562, 130, 2455", "393, 130, 2435", "-1, 130, 1632", "-190, 130, 2450"),
    "Mushgrove Swamp": ("2890, 130, -997", "2729, 130, -1098", "2410, 130, -1110", "2266, 130, -721"),
    "Forsaken Shores": ("-2460, 130, 2047",)}
CHEST_STAYS, CHEST_EVERY = 600, 4200  # seconds
# Fisch's rarity colours, and darker ones that stay readable on a light theme.
RARITY = {"trash": ("#a5adb3", "#6b7075"), "common": ("#a3c6d1", "#4a7480"), "uncommon": ("#8fe08f", "#2f8a3c"),
          "unusual": ("#cf9cec", "#8a4fb0"), "rare": ("#9ba6ff", "#4756d6"), "legendary": ("#f5bd66", "#b0700a"),
          "mythic": ("#ff6a86", "#d0214a"), "exotic": ("#ffbdf0", "#b8409a"), "relic": ("#7dffc8", "#0e8a63"),
          "fragment": ("#ffa066", "#c2571a"), "gemstone": ("#6fd8ff", "#1583ad"), "seed": ("#bfe672", "#648018")}


def readable(tint):
    """The wiki's colour, only lightened or darkened as far as the theme's background needs it."""
    c = QColor(tint)

    def light():
        parts_ = [x / 12.92 if x <= 0.04045 else ((x + 0.055) / 1.055) ** 2.4 for x in (c.redF(), c.greenF(), c.blueF())]
        return 0.2126 * parts_[0] + 0.7152 * parts_[1] + 0.0722 * parts_[2]
    for _ in range(40):
        if T["dark"] and light() < 0.1 or not T["dark"] and light() > 0.24:
            h, s, l, _a = c.getHslF()
            c.setHslF(max(h, 0), s, min(1, max(0, l + (0.02 if T["dark"] else -0.02))))
    return c.name()


def tinted(name, tints):
    """A name in its wiki colours; a gradient runs over its letters."""
    if not tints:
        return name
    if len(tints) == 1:
        return f"<span style='color:{readable(tints[0])}'>{name}</span>"
    out = ""
    for n, letter in enumerate(name):
        at = n / max(1, len(name) - 1) * (len(tints) - 1)
        k = min(int(at), len(tints) - 2)
        a, b = QColor(tints[k]), QColor(tints[k + 1])
        mix = QColor(*(round(x + (y - x) * (at - k)) for x, y in zip(a.getRgb()[:3], b.getRgb()[:3])))
        out += f"<span style='color:{readable(mix.name())}'>{letter}</span>"
    return out


def tinted_mutations(mutation):
    """"Shiny Noxious": each one in its own colour."""
    known, words, out = WIKI_INFO["colours"], mutation.split(), []
    while words:
        size = next((k for k in range(len(words), 0, -1) if " ".join(words[:k]) in known), 1)
        name, words = " ".join(words[:size]), words[size:]
        out.append(tinted(name, known.get(name)))
    return " ".join(out)


def color(i, other="strong"):
    if i.get("colours"):
        return readable(i["colours"][0])
    pair = RARITY.get(i.get("rarity"))
    return pair[0 if T["dark"] else 1] if pair else T[other]


KEYS = {1: (0, 0x71), 2: (0, 0x76), 3: (4, 0x76), 4: (0, 0x79)}  # F2 scan, F7 next, Shift+F7 back, F10 overlay
STYLE = """
QWidget {{ color: {ink}; font: 10pt 'Segoe UI'; }}
QLabel, QCheckBox {{ background: transparent; }}
QDialog {{ background: {base}; }}
QLineEdit, QComboBox, QPushButton {{ background: {field}; border: 1px solid {line}; border-radius: 4px; padding: 7px 11px; }}
QPushButton:hover, QComboBox:hover, QLineEdit:focus, QPushButton:focus {{ border-color: {strong}; }}
QPushButton:checked {{ background: {select}; border-color: {strong}; font-weight: 600; }}
QPushButton#main {{ background: qlineargradient(x1:0,y1:0,x2:1,y2:0, stop:0 {accent}, stop:0.75 #c4ecfb, stop:1 #ffd2b0);
    color: #0b2a38; font-weight: 600; border: none; }}
QComboBox QAbstractItemView {{ background: {popup}; selection-background-color: {select}; selection-color: {ink}; }}
QComboBox::drop-down {{ border: none; width: 22px; }}
QListWidget {{ background: transparent; border: none; outline: none; }}
#detail {{ background: {panel}; border-left: 2px solid {line}; }}
#tab {{ background: transparent; border: none; border-bottom: 3px solid transparent; border-radius: 0; padding: 4px 2px 8px 2px;
    font: 15pt 'Bahnschrift'; color: {muted}; }}
#tab:hover {{ color: {ink}; }}
#tab:checked {{ color: {ink}; border-bottom-color: {accent}; }}
#smalltab {{ background: transparent; border: none; border-bottom: 2px solid transparent; border-radius: 0; padding: 2px 1px 4px 1px;
    font: 11.5pt 'Bahnschrift'; color: {muted}; }}
#smalltab:hover {{ color: {ink}; }}
#smalltab:checked {{ color: {ink}; border-bottom-color: {accent}; }}
#keys {{ color: {muted}; font-size: 8.5pt; }}
#share {{ font: 26pt 'Bahnschrift'; }}
#window, #close {{ background: transparent; border: none; color: {muted}; font-size: 12pt; padding: 0; }}
#window:hover {{ background: {field}; color: {ink}; }}
#close:hover {{ background: #c42b3c; color: #ffffff; }}
#quiet {{ background: transparent; border-color: transparent; color: {muted}; padding: 7px 8px; }}
#quiet:hover, #quiet:focus {{ color: {ink}; border-color: {line}; }}
QScrollBar:vertical {{ background: transparent; width: 12px; margin: 0; border: none; }}
QScrollBar::handle:vertical {{ background: {line}; border-radius: 4px; min-height: 36px; margin: 2px; }}
QScrollBar::handle:vertical:hover {{ background: {strong}; }}
QScrollBar::add-line, QScrollBar::sub-line, QScrollBar::add-page, QScrollBar::sub-page {{ background: transparent; border: none; height: 0; }}
QCheckBox::indicator {{ width: 15px; height: 15px; border: 1px solid {strong}; border-radius: 4px; background: {field}; }}
QCheckBox::indicator:checked {{ background: {strong}; }}
QToolTip {{ background: {popup}; color: {ink}; border: 1px solid {line}; }}
#muted {{ color: {muted}; }}
#box {{ background: qlineargradient(x1:0,y1:1,x2:1,y2:0, stop:0 {box[0]}, stop:0.5 {box[1]}, stop:0.8 {box[1]}, stop:1 {box[2]});
    border: 1px solid {line}; border-radius: 10px; }}
#alert {{ background: #ffb98a; color: #3a1a06; border-radius: 6px; padding: 8px 10px; }}
#catch {{ background: {field}; border: 1px solid {line}; border-left: 3px solid {accent}; border-radius: 6px; }}
"""


def look(app, theme="Schwarz"):
    T.update(THEMES.get(theme, THEMES["Schwarz"]))
    app.setStyle("Fusion")
    app.styleHints().setColorScheme(Qt.ColorScheme.Dark if T["dark"] else Qt.ColorScheme.Light)
    app.setStyleSheet(STYLE.format(**T))


LEVELS = ("Leicht", "Mittel", "Schwer", "Sehr schwer")


def variant_of(i):
    """"Bloomspire" for "Bloomspire: Twisted Toxins": an own entry in the journal, but only for who has the plain rod."""
    base, colon, _ = i["name"].partition(": ")
    return base if colon and i["kind"] == "rod" else ""


def effort(i):
    """(difficulty 0-3, finer order within it)"""
    if i["kind"] == "fish":
        order = ("trash", "common", "uncommon", "unusual", "rare", "legendary", "mythic", "seed", "fragment", "gemstone", "relic", "exotic")
        rank = order.index(i["rarity"]) if i["rarity"] in order else len(order)
        return min(3, (0, 0, 0, 1, 1, 2, 2, 2, 2, 2)[rank] if rank < 10 else 3), rank
    if i["name"] == "Masterline Rod":  # the goal itself
        return 3, float("inf")
    if variant_of(i):  # after the plain rod, and only with a full bestiary of its region
        return 3, i["xp"] * 100 + i["level"] * 5000
    by_level = sum(i["level"] > x for x in (100, 400, 800))
    by_price = sum(i["price"] > x for x in (100_000, 1_000_000, 5_000_000))
    by_xp = sum(i["xp"] > x for x in (500, 2500, 6000))  # what the Rod Journal pays: the game's own idea of effort
    text = " ".join(i["how"]).lower()
    reward = re.search(r"([\d,]+) xp", text) if "quest" in text else None
    by_way = (3 if "rarely" in text or "chance to be found" in text or reward and int(reward[1].replace(",", "")) >= 50_000
              else 2 if "quest" in text or "100%" in i["source"] or any("Mutation" in WIKI_INFO["sources"].get(x.split("×")[0].strip(), "") for x in i["needs"])
              else 1 if i["needs"] or not i["price"] else 0)
    return max(by_level, by_price, by_xp, by_way), i["xp"] * 100 + i["level"] * 5000 + i["price"]


def de(text):
    """A wiki text in German. Only for showing: the data stays English, because the checks look for its words."""
    if text in GERMAN["texts"]:
        return GERMAN["texts"][text]
    text = GERMAN_WORDS.sub(lambda m: GERMAN["words"][m[0]], text)
    return re.sub(r"(?<=\d),(?=\d{3}\b)", ".", text)


def money(i):
    return f"{i['price']:,} C$".replace(",", ".") if i["price"] else ""


def spots(i, limit=99):
    """Where exactly within its region, without what the region's name already says."""
    inside = [s[len(i["location"]) + 2:] for s in i["spots"] if s.startswith(i["location"] + ": ")]
    found = list(dict.fromkeys(inside or i["spots"]))
    found = [s for s in found if not any(s != other and s.startswith(other) for other in found)]
    return "<br>".join([de(s) for s in found[:limit]] + (["…"] if len(found) > limit else []))


def directions(i, limit=99):
    """How to get to an entry's region; for the "???" ones that is the first thing to know."""
    r = WIKI_INFO["routes"].get(i["location"], {})
    gps = [f"GPS {r['gps']}" + (f" ({r['in']})" if r.get("in") else "")] if r.get("gps") else []
    return "<br>".join(gps + [x for x in map(de, r.get("way", [])) if x][:limit])


def place_of(i):
    """For a fish without coordinates of its own: its water, or at least its region."""
    return i.get("pin") or WIKI_INFO["routes"].get(i["location"], {}).get("inside", "")


def parts(i):
    """What a rod is crafted from: [(item, how many)]"""
    found = (re.match(r"(.+?)\s*×\s*(\d+)", x) for x in i.get("needs", []))
    return [(m[1], int(m[2])) for m in found if m]


def way_to(i, item):
    """The best way to an item's mutation: a rod you have or an enchantment, else a rod you could get, else luck."""
    mutation = re.search(r"mit Mutation ([^,]+)", WIKI_INFO["sources"].get(item, ""))
    ways = WIKI_INFO["ways"].get(mutation[1], []) if mutation else []
    mine = [w for w in ways if w[0].startswith("Enchantment ") or WIKI_INFO["own"](w[0])]
    others = [w for w in ways if w[0] in WIKI_INFO["obtainable"] and w[0] != i["name"]]  # crafting it cannot need itself
    found = mine or others or [w for w in ways if not w[0]]
    if not found:
        return ""
    name, chance, at_best = found[0]
    chance = f"{'bis ' if at_best else ''}{chance:g} %".replace(".", ",")
    return f"{name or 'Glück mit jeder Rod'}, {chance}" + (" (fehlt dir noch)" if name and not mine else "")


def needs_rows(i, have, sources=False):
    """The items of a rod with a counter each; + and − are links the labels hand to Main.count_item."""
    lines = []
    for item, total in parts(i):
        n = min(have(i, item), total)
        plus, minus = (f"<a href='{sign}{item}' style='color:{T['strong']}; text-decoration:none; font: 700 14pt Bahnschrift'>&nbsp;{sign}&nbsp;</a>" for sign in "+−")
        mutation = re.search(r"mit Mutation ([^,]+)", WIKI_INFO["sources"].get(item, ""))
        shown = tinted_mutations(mutation[1]) + item[len(mutation[1]):] if mutation and item.startswith(mutation[1]) else item
        name = f"<b>{shown}</b>" if n < total else f"<span style='color:{T['muted']}'>✓ {item}</span>"
        source = "<br>".join(x for x in (de(WIKI_INFO["sources"].get(item, "")) if sources else "", way_to(i, item) if n < total else "") if x)
        lines.append(f"{name}&nbsp; {n}/{total} {plus if n < total else ''}{minus if n else ''}"
                     + (f"<br><span style='color:{T['muted']}'>{source}</span>" if source else ""))
    if lines and all(have(i, item) >= total for item, total in parts(i)):
        craft = "craft" in i["source"].lower()
        lines.append(f"<b style='color:{T['warm']}'>Alles da, du kannst sie {'craften' if craft else 'holen'}.</b><br>"
                     f"<a href='made' style='color:{T['strong']}; font: 700 11pt Bahnschrift'>{'Gecraftet' if craft else 'Hab sie'}, weiter</a>")
    return "<br>".join(lines)


def mastery_done(i):
    """(finished quests, all quests) of a rod."""
    quests = MASTERY["rods"][i["name"]]["quests"]
    return sum(WIKI_INFO["progress"](i, q)[2] for q in quests), len(quests)


def quest_order(i, q):
    """What is nearly finished first, then what is not started (the small ones first), done at the end."""
    have, total, done = WIKI_INFO["progress"](i, q)
    return done, -(have / total if total else 0), total or 10 ** 9


def quest_tint(i, q):
    """Green: done. Orange: started. Blue: still to do."""
    have, _total, done = WIKI_INFO["progress"](i, q)
    return RARITY["uncommon"][0 if T["dark"] else 1] if done else T["warm"] if have else T["strong"]


def marked(i, text):
    """A quest's text with its numbers, fish, mutations and the rod in their colours."""
    text = re.sub(r"(?<![\d.])(\d{1,3})(\d{3})(?![\d.])", r"\1.\2", text)
    fish, muts = WIKI_INFO["fish"], WIKI_INFO["colours"]
    names = {i["name"]} | {n for n in fish if n in text} | {m for m in muts if m in text and m not in mastery.SIZES}

    def paint(m):
        word = m[0]
        if word == i["name"]:
            return f"<b>{tinted(word, i.get('colours'))}</b>"
        if word in fish:
            return f"<b style='color:{color(fish[word])}'>{word}</b>"
        return f"<b>{tinted(word, muts[word])}</b>" if word in muts else f"<b style='color:{T['warm']}'>{word}</b>"
    words = "|".join(map(re.escape, sorted(names, key=len, reverse=True)))
    return re.sub(rf"(?<!\w)(?:{words}|\d[\d.]*(?:-mal| %| C\$)?)(?!\w)", paint, text)


def bar(share, tint, height=5):
    """A progress bar for a label's rich text."""
    full = max(0, min(100, round(share * 100)))
    cells = "".join(f"<td width='{w}%' bgcolor='{c}' style='font-size:{height}px; line-height:{height}px'>&nbsp;</td>" for w, c in ((full, tint), (100 - full, T["line"])) if w)
    return f"<table width='100%' cellspacing='0' cellpadding='0' style='margin-top:6px; margin-bottom:2px'><tr>{cells}</tr></table>"


def quest_help(i, q, most):
    """[(label, value)]: where the fish of a quest are and what gives its mutations."""
    rows = []
    for name in q["fish"] if len(q["fish"]) <= most else ():
        f = WIKI_INFO["fish"].get(name)
        if f:
            spot = spots(f, 1).split("<br>")[0]
            where = ", ".join(x for x in (de(f["location"]), spot if spot != f["location"] else "") if x)
            likes = ", ".join(x for x in (f["bait"] and "Köder " + f["bait"], de(f["weather"]), de(f["time"]), de(f["season"]), f["gps"] and "GPS " + f["gps"]) if x)
            rows.append((f"<b style='color:{color(f)}'>{name}</b>", where + (f"<br><span style='color:{T['muted']}'>{likes}</span>" if likes else "")))
    for m in q["mutations"]:
        ways = sorted((w for w in MASTERY["ways"].get(m, []) if w[0]), key=lambda w: not w[0].startswith("Enchantment "))  # an enchantment works on the rod the quest asks for
        percent = lambda w: f"{w[1]:g} %".replace(".", ",")
        self_made = next((w for w in ways if w[0] == i["name"]), None) if i["name"] in q["text"] else None
        if ways:
            rows.append((f"<b>{tinted_mutations(m)}</b>", f"macht die Rod selbst, {percent(self_made)}" if self_made else "<br>".join(f"{w[0]}, {percent(w)}" for w in ways[:3])))
    return rows


def quest_card(i, q, short=False):
    """One quest with its colour at the edge: what to do, how far it is, and what helps."""
    have, total, done = WIKI_INFO["progress"](i, q)
    tint, link = quest_tint(i, q), f"<a href='{{}}:{q['name']}' style='color:{T['strong']}; text-decoration:none'>{{}}</a>"
    number = lambda n: f"{n:,}".replace(",", ".")
    if done:
        body = f"<span style='color:{tint}'>✓&nbsp; <b>{q['name']}</b></span>" + ("" if short else f"&nbsp;&nbsp; {link.format('undone', 'Doch nicht')}")
        room = "4px 12px"
    else:
        count = f"<td align='right' style='white-space:nowrap'><b style='font: 700 12pt Bahnschrift; color:{tint}'>{number(have)}/{number(total)}</b></td>" if total > 1 else ""
        body = f"<table width='100%' cellspacing='0' cellpadding='0'><tr><td><b style='font: 700 12pt Bahnschrift'>{q['name']}</b></td>{count}</tr></table>"
        body += (bar(have / total, tint) if total > 1 else "") + f"<div style='margin-top:6px'>{marked(i, q['text'])}</div>"
        if have and total > have:
            body += f"<div style='margin-top:4px; color:{tint}'><b>Noch {number(total - have)}</b></div>"
        rows = quest_help(i, q, 3 if short else 8)
        if rows:
            body += "<table cellspacing='0' cellpadding='0' style='margin-top:8px'>" + "".join(f"<tr><td style='padding:2px 14px 4px 0'>{a}</td><td style='padding:2px 0 4px 0'>{b}</td></tr>" for a, b in rows) + "</table>"
        if not short:
            body += "<div style='margin-top:8px'>" + (f"<span style='color:{T['muted']}'>Belohnung: {q['reward']}</span>&nbsp;&nbsp; " if q["reward"] else "") + link.format("done", "Erledigt") + "</div>"
        room = "8px 12px 10px 12px"
    return (f"<table width='100%' cellspacing='0' cellpadding='0' style='margin-top:{4 if done else 10 if short else 16}px'><tr><td width='4' bgcolor='{tint}'></td>"
            f"<td style='padding:{room}'>{body}</td></tr></table>")


def mastery_details(i):
    """How far the rod is, then its quests as cards, sorted by what is closest to done."""
    m = MASTERY["rods"][i["name"]]
    done, of = mastery_done(i)
    green = RARITY["uncommon"][0 if T["dark"] else 1]
    own = WIKI_INFO["own"](i["name"])
    top = (f"<div style='margin-top:4px'><b style='font: 700 13pt Bahnschrift; color:{green if done == of else T['warm'] if done else T['ink']}'>{done} von {of}</b> Quests fertig</div>{bar(done / of, green, 7)}"
           f"<div style='margin-top:4px; color:{green if own else T['muted']}'>{'✓ Du hast diese Rod' if own else 'Diese Rod fehlt dir noch'}{f', ab Level {m['level']}' if m['level'] else ''}</div>")
    return (top + "".join(quest_card(i, q) for q in sorted(m["quests"], key=lambda q: quest_order(i, q)))
            + (f"<div style='margin-top:12px'><b style='color:{T['warm']}'>Belohnung für alle zusammen</b><br>{m['grand']}</div>" if m["grand"] else ""))


# What gives bait, as in the wiki: price, how to say where it is sold, GPS.
CRATES = {"Bait Crate": (120, "Moosewood, am Hafen", "374, 138, 281"), "Quality Bait Crate": (525, "Terrapin Island, am Hafen", "-220, 134, 1890"),
          "Tropical Bait Crate": (150, "Sunstone Island, am Hafen", "-924, 131, -1103"), "Coral Geode": (300, "Desolate Deep, beim Merchant", "-1645, -210, -2855"),
          "Volcanic Geode": (900, "Scoria Reach, beim Merchant", "-5080, 145, -1510"), "Metal Strongbox": (2250, "Tidefall", "3151, -1094, 807"),
          "Aquatic Tackle Box": (750, "Outer Deep", "-432, -2388, -12665")}


def bait_from(name):
    """Where to get a bait: the crate that gives the most of it for the money, else the wiki's first way."""
    ways = WIKI_INFO["baits"].get(name, [])
    crates = [(float(m[2]) / CRATES[m[1]][0], m[1]) for m in (re.match(r"(.+?) \(~?([\d.]+)%\)", w) for w in ways) if m and m[1] in CRATES]
    if crates:
        crate = max(crates)[1]
        price, where, gps = CRATES[crate]
        return f"aus {crate}, {price:,} C$, {where}, GPS {gps}".replace(f"{price:,}", f"{price:,}".replace(",", "."))
    way = ways[0] if ways else ""
    for english, german in (("Purchasable from ", "kaufen bei "), ("Purchasable at the ", "kaufen in "), ("Purchasable at ", "kaufen in "), ("Fishing in ", "angeln in "), ("Harvesting from Cacti in ", "von Kakteen in "), ("Bait Catching", "selbst fangen (Bait Catching)"),
                            ("Codes", "mit Codes"), ("Catching ", "vom Fang: "), (" for ", " für "), ("C$", " C$"), (",000", ".000")):
        way = way.replace(english, german)
    return "" if not way else way if way.startswith(("kaufen", "angeln", "von", "selbst", "mit")) else f"aus {way}"


def bait_row(i):
    """A fish's favourite baits, each with where it comes from."""
    lines = []
    for name in filter(None, i["bait"].split(", ")):
        source = bait_from(name)
        lines.append(f"<b>{name}</b>" + (f"<br><span style='color:{T['muted']}'>{source}</span>" if source else ""))
    return "<br>".join(lines) or "egal"


def cage_only(i):
    return "kg" in i and not re.search("Fishing Rod|Spear|Harpoon", i["source"])


def cage_steps(i):
    """What to do for a fish from a crab cage: which cage, which bait goes in, where to put it, how long to wait."""
    if "kg" not in i:  # no cage, or an event fish the wiki has no numbers for
        return ""
    if i["cage"] and all("Roslit Volcano" in s for s in i["cage"]):
        cage, wait = "<b>Reinforced Crab Cage</b> kaufen (1.000 C$, Boreal Pines, GPS 21912, 137, 4159). Nur der und der Relic gehen in Lava.", 10
    elif i["kg"][0] > 100:  # a cage only holds fish up to its own limit
        cage, wait = f"<b>Reinforced Crab Cage</b> kaufen (1.000 C$, Boreal Pines, GPS 21912, 137, 4159). Der normale hält nur 100 kg, der Fisch wiegt ab {i['kg'][0]:,.0f} kg.".replace(f"{i['kg'][0]:,.0f}", f"{i['kg'][0]:,.0f}".replace(",", ".")), 10
    else:
        cage, wait = "Normalen <b>Crab Cage</b> kaufen (45 C$, Moosewood, GPS 465, 150, 235).", 5
    bait = i["bait"].split(", ")[0]
    put = f"<b>{bait}</b> als Köder ausrüsten, dann erst den Käfig setzen. So kommt der Köder mit rein." if bait else "Kein guter Köder nötig, der Fisch hat keinen Lieblingsköder. Nimm einen billigen, er wird mit verbraucht."
    # The fish's own region first; the rest of the list is long for what lives everywhere.
    own = [s for s in i["cage"] if s.startswith("Moosewood")] or [s for s in i["cage"] if s.startswith(i["location"])] or i["cage"]  # Moosewood is where everyone starts
    inside = [s[len(i["location"]) + 2:] for s in own if s.startswith(i["location"] + ": ")]
    where = de(i["location"]) + (f" ({', '.join(map(de, inside[:3]))})" if inside and i["location"] not in own else "") if i["location"] in own or inside or not own else " oder ".join(map(de, own[:3]))
    steps = [cage, put, f"Ins Wasser setzen: <b>{where}</b>.", f"Nach {wait} Minuten leeren, dann von vorn."]
    if "Lava" in cage:
        steps[2] = f"In die Lava setzen: <b>{where}</b>."
    return "<br>".join(f"{n}. {s}" for n, s in enumerate(steps, 1))


def shorten(value, length):
    return value if len(value) <= length else value[:length].rsplit(" ", 1)[0] + " …"


def facts(i):
    """The (label, value) lines for one entry; empty ones are left out."""
    if i["kind"] == "fish":
        rows = [("Fangen mit", f"<b>{de(i['source']) or 'steht nicht im Wiki'}</b>"), ("Ort", de(i["location"])), ("Genaue Stelle", spots(i, 3)), ("Lieblingsköder", bait_row(i)), ("Wetter", de(i["weather"]) or "egal"),
                ("Uhrzeit", de(i["time"]) or "egal"), ("Jahreszeit", de(i["season"]) or "egal"), ("GPS", i["gps"] or (f"{place_of(i)} (ungefähr)" if place_of(i) else "")),
                ("So geht's", cage_steps(i)) if cage_only(i) else ("Tipp", GERMAN["texts"].get(i.get("hint"), ""))]
        if i["location"] in WIKI_INFO["hidden"]:
            rows.insert(1, ("Noch „???“", f"<b>{i['location']}</b> hast du noch nicht entdeckt.<br>" + shorten(directions(i, 1), 340)))
    else:
        how = de(i["how"][-1] if len(i["how"]) == 2 else i["how"][0]) if i["how"] else ""
        rows = [("Variante", f"Zählt im Journal extra. Du brauchst zuerst die normale <b>{variant_of(i)}</b>." if variant_of(i) else ""),
                ("Ort", de(i["location"])), ("Level", f"ab {i['level']}" if i["level"] else ""), ("Preis", money(i)),
                ("Du brauchst", needs_rows(i, WIKI_INFO["have"])),
                ("So geht's", "" if len(parts(i)) > 4 else how if len(how) < 260 else how[:250].rsplit(" ", 1)[0] + " …")]
    return [r for r in rows if r[1]]


def details(i):
    if i["kind"] == "fish":
        extra = [("Oder mit Käfig", "" if cage_only(i) else cage_steps(i)), ("Schwierigkeit", LEVELS[effort(i)[0]]), ("Seltenheit", i["rarity"].title()), ("Alle Stellen", spots(i) if len(i["spots"]) > 3 else ""), ("Auch aus" if "%" in i.get("also", "") else "Achtung", i.get("also", "")), ("Rod-Tipp im Wiki", i.get("rod", "")), ("Hinkommen", directions(i))]
    else:
        way = [de(x) for x in i["how"] if x not in i["needs"] and not x.startswith(("Ingredients:", "Level Requirement:", "Price:"))]
        return [("Du brauchst", needs_rows(i, WIKI_INFO["have"], sources=True)), ("Level", f"ab {i['level']}" if i["level"] else ""),
                ("Preis", money(i)), ("Ort", de(i["location"])), ("Schwierigkeit", LEVELS[effort(i)[0]]),
                ("So geht's", "<br><br>".join(filter(None, way)))] + [
            r for r in (("Lure Speed", i["lure"]), ("Luck", i["luck"]), ("Control", i["control"]),
                 ("Resilience", i["resilience"]), ("Max Kg", i["max_kg"])) if r[1]]
    return facts(i) + [r for r in extra if r[1]]


def html_rows(rows):
    """Label and value side by side; lists and steps get the whole width, in a table of their own so they don't push the columns apart."""
    out, open_ = "", False
    for a, b in rows:
        wide = a in ("Du brauchst", "So geht's", "Oder mit Käfig")
        if not b:
            continue
        if open_ and wide:
            out, open_ = out + "</table>", False
        if wide:
            out += f"<table cellspacing=0 cellpadding=4><tr><td><span style='color:{T['muted']}'>{a}</span><br>{b}</td></tr></table>"
            continue
        if not open_:
            out, open_ = out + "<table cellspacing=0 cellpadding=4>", True
        out += f"<tr><td style='color:{T['muted']};padding-right:12px'>{a}</td><td>{b}</td></tr>"
    return out + ("</table>" if open_ else "")


def load(path, default):
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except FileNotFoundError:
        return default
    except ValueError:  # keep the broken file instead of overwriting the progress
        path.replace(path.with_suffix(".broken.json"))
        return default


class Store(QObject):
    """Progress: id -> True caught, False missing; not in there = not read yet."""

    def __init__(self, folder=DATA):
        super().__init__()
        folder.mkdir(parents=True, exist_ok=True)
        self.path = folder / "progress.json"
        data = json.loads((HERE / "data.json").read_text(encoding="utf-8"))
        self.items, self.mutations, self.skins = data["items"], data["mutations"], data["skins"]
        WIKI_INFO.update(sources=data["sources"], ways=data["ways"], obtainable={i["name"] for i in self.items if i.get("obtainable")}, own=lambda rod: self.state.get(f"rod:{rod}") is True, routes=data["routes"], baits=data["baits"], colours=data["colours"], have=self.have,
                         fish={i["name"]: i for i in self.items if i["kind"] == "fish"}, progress=self.progress)
        self.state = load(self.path, {})
        self.places()

    @staticmethod
    def id(i):
        return f"{i['kind']}:{i['name']}"

    def get(self, i):
        return self.state.get(self.id(i))

    def set(self, i, caught):
        self.state[self.id(i)] = caught
        self.save()

    def have(self, i, item):
        """How many of a rod's item you have, kept as "item:<rod>:<item>"."""
        return self.state.get(f"item:{i['name']}:{item}", 0)

    def add(self, i, item, by):
        self.state[f"item:{i['name']}:{item}"] = max(0, min(dict(parts(i))[item], self.have(i, item) + by))
        self.save()

    def progress(self, i, q):
        """(have, total, done) of a mastery quest, kept as "mastery:<rod>:<quest>": [have, total]."""
        have, total = self.state.get(f"mastery:{i['name']}:{q['name']}", (0, q["total"]))
        return have, total, bool(total) and have >= total

    def set_progress(self, rod, quests):
        self.state.update({f"mastery:{rod}:{name}": list(n) for name, n in quests.items()})
        self.save()

    def places(self):
        """Regions that are still "???" in the Bestiary are kept as "place:<name>"."""
        WIKI_INFO["hidden"] = {k[6:] for k in self.state if k.startswith("place:")}

    def merge(self, kind, names):
        """Entries whose name is readable in the Bestiary are caught."""
        self.state.update({f"{kind}:{name}": True for name in names})
        self.save()

    def save(self):
        tmp = self.path.with_suffix(".tmp")
        tmp.write_text(json.dumps(self.state, ensure_ascii=False), encoding="utf-8")
        tmp.replace(self.path)


def font(size, family="Segoe UI", weight=QFont.Normal):
    f = QFont(family, 10, weight)
    f.setPointSizeF(size)
    return f


MOTION = {"on": True}


def animate(owner, start, end, ms, step, curve=QEasingCurve.OutCubic):
    """Runs step(value) from start to end, or jumps to the end when animations are off."""
    old = getattr(owner, "_motion", None)
    if old:
        old.stop()
    if not MOTION["on"] or not owner.isVisible():
        step(end)
        return
    owner._motion = QVariantAnimation(owner, startValue=float(start), endValue=float(end), duration=ms, easingCurve=curve)
    owner._motion.valueChanged.connect(step)
    owner._motion.start()


def windows_wants_motion():
    """Windows has its own switch for less motion (Settings, Accessibility, Visual effects)."""
    on = wintypes.BOOL(True)
    ctypes.windll.user32.SystemParametersInfoW(0x1042, 0, ctypes.byref(on), 0)  # SPI_GETCLIENTAREAANIMATION
    return bool(on.value)


class RodBar(QWidget):
    """The progress as the Masterline Rod itself (picture from the Fisch wiki): grey at first, it gets its colours up to
    where you are."""
    POMMEL, TIP, WIDTH, HEIGHT = 30, 788, 828, 132  # in masterline_bar.png

    def __init__(self, height=100, alive=False):
        super().__init__()
        self.share = self.shown = 0.0
        self.flare, self.phase, self.made_for, self.colored_for = 0.0, 0.0, None, None
        self.setFixedHeight(height)
        self.timer = QTimer(self, interval=50, timeout=self.tick)
        if alive:  # only in the window; the overlay lies over the game and stays still unless something happens
            self.timer.start()

    def tick(self):
        if MOTION["on"] and self.window().isActiveWindow():  # rests while you play
            self.phase += 0.05
            self.update()

    def set(self, share):
        if share != self.share:
            self.share = share
            self.setAccessibleName(f"{100 * share:.1f} Prozent")
            animate(self, self.shown, share, 900, self.move_light)

    def move_light(self, value):
        self.shown = value
        self.update()

    def flash(self):
        """The light flares up for a catch."""
        if MOTION["on"]:
            self.burst = QVariantAnimation(self, startValue=1.0, endValue=0.0, duration=1100, easingCurve=QEasingCurve.OutQuad)
            self.burst.valueChanged.connect(self.glow)
            self.burst.start()

    def glow(self, value):
        self.flare = value
        self.update()

    def pictures(self):
        """Grey and coloured rod in the size and theme needed now."""
        ratio = self.devicePixelRatioF()
        key = (self.size(), ratio, T["dark"])
        if key != self.made_for:
            rod = QImage(str(HERE / "masterline_bar.png")).convertToFormat(QImage.Format_ARGB32)
            grey = rod.convertToFormat(QImage.Format_Grayscale8).convertToFormat(QImage.Format_ARGB32)
            grey.setAlphaChannel(rod.convertToFormat(QImage.Format_Alpha8))
            size = min(self.width() / self.WIDTH, self.height() / self.HEIGHT)
            box = QSize(round(self.WIDTH * size * ratio), round(self.HEIGHT * size * ratio))
            self.made_for, self.size_of_rod = key, size
            self.grey, self.lit = (QPixmap.fromImage(x.scaled(box, Qt.IgnoreAspectRatio, Qt.SmoothTransformation)) for x in (grey, rod))
            for x in (self.grey, self.lit):
                x.setDevicePixelRatio(ratio)
        return self.grey, self.lit, self.size_of_rod

    def gleam_at(self, x):
        at = -60 + (self.phase % 6) / 2.4 * (x + 120)
        return at if MOTION["on"] and self.phase and at < x + 45 else None

    def paintEvent(self, _):
        grey, lit, size = self.pictures()
        p = QPainter(self)
        p.setRenderHint(QPainter.Antialiasing)
        top, mid = (self.height() - self.HEIGHT * size) / 2, self.height() / 2
        # The last tenth gets a fifth of the rod: near the end one has to see that something is still missing.
        part = self.shown / 0.9 * 0.8 if self.shown < 0.9 else 0.8 + (self.shown - 0.9) * 2
        x = (self.POMMEL + (self.TIP - self.POMMEL) * part) * size
        p.setOpacity(0.42 if T["dark"] else 0.5)
        p.drawPixmap(QPointF(0, top), grey)
        p.setOpacity(1)
        if self.shown > 0:
            whole = QRectF(0, 0, self.WIDTH * size, self.HEIGHT * size)
            if self.colored_for != (self.made_for, self.shown):
                self.colored_for, self.colored = (self.made_for, self.shown), QPixmap(lit)
                if self.shown < 1:  # the colours fade out into the grey part
                    q = QPainter(self.colored)
                    soft = QLinearGradient(x - 22 * size, 0, x, 0)
                    soft.setColorAt(0, QColor(0, 0, 0, 255))
                    soft.setColorAt(1, QColor(0, 0, 0, 0))
                    q.setCompositionMode(QPainter.CompositionMode_DestinationIn)
                    q.fillRect(whole, soft)
                    q.end()
            p.drawPixmap(QPointF(0, top), self.colored)
            at = self.gleam_at(x)
            if at is not None:  # a gleam runs along the coloured part every few seconds
                strip = QRectF(at - 45, 0, 90, self.HEIGHT * size)
                ratio = self.colored.devicePixelRatio()
                layer = self.colored.copy(QRectF(strip.x() * ratio, 0, 90 * ratio, strip.height() * ratio).toRect())
                q = QPainter(layer)
                gleam = QLinearGradient(0, 0, 90, 0)
                for place, alpha in ((0, 0), (0.5, 190), (1, 0)):
                    gleam.setColorAt(place, QColor(255, 255, 255, alpha))
                q.setCompositionMode(QPainter.CompositionMode_SourceAtop)
                q.fillRect(QRectF(0, 0, 90, strip.height()), gleam)
                q.end()
                p.drawPixmap(QPointF(strip.x(), top), layer)
        if self.shown <= 0 or self.shown >= 1:
            return
        p.setPen(Qt.NoPen)
        breath = 0.88 + 0.12 * math.sin(self.phase * 2.2) if self.phase else 1
        reach = (6 + 14 * size) * breath * (1 + 0.6 * self.flare)
        p.setClipRect(QRectF(0, 0, x + 2.5, self.height()))  # shines back on what is done, never over what is missing
        glow = QRadialGradient(x, mid, reach)
        for place, tint in ((0, QColor(255, 255, 255, 235)), (0.25, QColor(143, 220, 251, 150)), (1, QColor(143, 220, 251, 0))):
            glow.setColorAt(place, tint)
        p.setBrush(glow)
        p.drawEllipse(QPointF(x, mid), reach, reach)
        if MOTION["on"] and (self.phase or self.flare):  # sparks drift off the light
            for k in range(6):
                life = (self.phase * 0.45 + k / 6) % 1 if self.phase else 1 - self.flare
                far = (10 + 5 * (k % 3)) * life * (1 + 2.2 * self.flare)
                angle = math.pi + 1.3 * math.sin(k * 2.4 + 0.6 * self.phase)
                p.setBrush(QColor(*((255, 185, 138) if k % 2 else (143, 220, 251)), int(220 * (1 - life))))
                p.drawEllipse(QPointF(x + far * math.cos(angle) * 1.6, mid + far * math.sin(angle)), 1.7, 1.7)


def draw_marks(p, x, bottom, level):
    """Difficulty as four rising bars."""
    p.setPen(Qt.NoPen)
    for k in range(4):
        p.setBrush(QColor(("#7fd6a2", "#8fdcfb", "#ffb98a", "#ff7a8a")[level] if k <= level else T["line"]))
        p.drawRoundedRect(QRectF(x + 10 * k, bottom - 7 - 4 * k, 6, 7 + 4 * k), 1.5, 1.5)


class Marks(QWidget):
    def __init__(self):
        super().__init__()
        self.level = 0
        self.setFixedSize(38, 26)

    def set(self, level):
        self.level = level
        self.setToolTip(LEVELS[level])
        self.setAccessibleName(LEVELS[level])
        self.update()

    def paintEvent(self, _):
        p = QPainter(self)
        p.setRenderHint(QPainter.Antialiasing)
        draw_marks(p, 0, 22, self.level)


def bearing(a, b):
    """Direction from a to b in degrees, clockwise from north. In Fisch east is +x and south is +z."""
    return math.degrees(math.atan2(b[0] - a[0], a[2] - b[2])) % 360


def distance(a, b):
    return math.hypot(b[0] - a[0], b[2] - a[2])


def spot_of(text):
    """The first "x, y, z" in a text."""
    m = re.search(r"(-?\d+)(?:\.\d+)?, ?(-?\d+)(?:\.\d+)?, ?(-?\d+)", text or "")
    return tuple(float(n) for n in m.groups()) if m else None


class Arrow(QWidget):
    """Points to a target, seen from the way you are moving; until you move it can only name the direction."""

    def __init__(self):
        super().__init__()
        self.setFixedHeight(62)
        self.turn, self.title, self.line = None, "", ""
        self.hide()

    def aim(self, title, line, turn):
        self.title, self.line, self.turn = title, line, turn
        self.setAccessibleName(f"{title}: {line}")
        self.update()

    def paintEvent(self, _):
        p = QPainter(self)
        p.setRenderHint(QPainter.Antialiasing)
        p.setPen(Qt.NoPen)
        p.setBrush(QColor(T["select"]))
        p.drawEllipse(QPointF(30, 31), 27, 27)
        p.save()
        p.translate(30, 31)
        p.setBrush(QColor("#ffb98a"))
        if self.turn is None:
            p.drawEllipse(QPointF(0, 0), 6, 6)
        else:
            p.rotate(self.turn)
            p.drawPolygon(QPolygonF([QPointF(0, -20), QPointF(12, 13), QPointF(0, 6), QPointF(-12, 13)]))
        p.restore()
        for y, value, f, tint in ((8, self.title, font(12.5, "Bahnschrift"), T["ink"]), (31, self.line, font(10), T["muted"])):
            p.setFont(f)
            p.setPen(QColor(tint))
            box = QRect(70, y, self.width() - 72, 22)
            p.drawText(box, Qt.AlignLeft | Qt.AlignVCenter, p.fontMetrics().elidedText(value, Qt.ElideRight, box.width()))


class Portrait(QWidget):
    """Picture of a fish or rod in front of a glow in its colour; in the window it floats gently."""

    def __init__(self, pictures, width, height, alive=False):
        super().__init__()
        self.pictures, self.item, self.phase, self.pop, self.scaled_for = pictures, None, 0.0, 1.0, None
        self.setFixedHeight(height)
        if width:
            self.setFixedWidth(width)
        pictures.ready.connect(lambda name: self.item and self.item["name"] == name and self.appear())
        self.timer = QTimer(self, interval=50, timeout=self.tick)
        if alive:
            self.timer.start()

    def tick(self):
        if MOTION["on"] and self.item and self.window().isActiveWindow():
            self.phase += 0.05
            self.update()

    def show_item(self, i):
        if i is not self.item:
            self.item = i
            self.appear()

    def appear(self):
        animate(self, 0.75, 1, 420, self.grow, QEasingCurve.OutBack)

    def grow(self, value):
        self.pop = value
        self.update()

    def paintEvent(self, _):
        if not self.item:
            return
        p = QPainter(self)
        p.setRenderHints(QPainter.Antialiasing | QPainter.SmoothPixmapTransform)
        middle, tint = QPointF(self.width() / 2, self.height() / 2), QColor(color(self.item))
        glow = QRadialGradient(middle, min(self.width(), self.height()) / 2)
        for at, alpha in ((0, 95 if T["dark"] else 70), (1, 0)):
            tint.setAlpha(alpha)
            glow.setColorAt(at, tint)
        p.fillRect(self.rect(), glow)
        picture = self.pictures.get(self.item["name"])
        if not picture:
            return
        if self.pop == 1:  # at rest: turned copies of a picture that already has the right size are cheap
            key = (self.item["name"], self.size(), self.devicePixelRatioF())
            if key != self.scaled_for:
                box = QSize(round(self.width() * 0.96 * key[2]), round(self.height() * 0.86 * key[2]))
                self.scaled_for, self.scaled = key, picture.scaled(box, Qt.KeepAspectRatio, Qt.SmoothTransformation)
            picture = self.scaled
        room_w, room_h = self.width() * 0.96, self.height() * 0.86
        size = min(room_w / picture.width(), room_h / picture.height()) * self.pop
        w, h = picture.width() * size, picture.height() * size
        p.translate(middle.x(), middle.y() + 3.5 * math.sin(self.phase * 1.6))
        p.rotate(2.2 * math.sin(self.phase * 1.1))
        p.drawPixmap(QRectF(-w / 2, -h / 2, w, h), picture, QRectF(picture.rect()))


class Overlay(QWidget):
    def __init__(self, app):
        super().__init__(None, Qt.FramelessWindowHint | Qt.WindowStaysOnTopHint | Qt.Tool | Qt.WindowDoesNotAcceptFocus)
        self.setAttribute(Qt.WA_TranslucentBackground)
        self.setAttribute(Qt.WA_ShowWithoutActivating)
        self.box = box = QWidget(self, objectName="box")
        QVBoxLayout(self).addWidget(box)
        lay = QVBoxLayout(box)
        lay.setContentsMargins(16, 8, 16, 10)
        lay.setSpacing(6)
        self.rod, self.marks = RodBar(50), Marks()
        self.catch, self.head, self.body = QLabel(), QLabel(), QLabel()
        self.catch_box, self.catch_picture = QWidget(objectName="catch"), Portrait(app.pictures, 74, 58)
        self.catch_box.setAttribute(Qt.WA_StyledBackground)
        inside = QHBoxLayout(self.catch_box)
        inside.setContentsMargins(6, 4, 8, 4)
        inside.addWidget(self.catch_picture)
        inside.addWidget(self.catch, 1)
        self.picture = Portrait(app.pictures, 84, 66)
        self.foot = QLabel(objectName="muted", alignment=Qt.AlignCenter)
        self.keys = QLabel(objectName="keys", alignment=Qt.AlignCenter)
        self.alert, self.arrow = QLabel(objectName="alert"), Arrow()
        for w in (self.alert, self.catch, self.head, self.body):
            w.setWordWrap(True)
        self.alert.hide()
        self.body.linkActivated.connect(app.count_item)
        self.catch_box.hide()
        tabs = QHBoxLayout()
        tabs.setSpacing(18)
        self.tabs = [QPushButton(label, objectName="smalltab", checkable=True, autoExclusive=True) for label in ("Fische", "Rods", "Mastery")]
        for n, b in enumerate(self.tabs):
            b.clicked.connect(lambda _=False, n=n: app.kind.setCurrentIndex(n))
            tabs.addWidget(b)
        tabs.addStretch(1)
        title = QHBoxLayout()
        title.addWidget(self.picture, 0, Qt.AlignTop)
        title.addWidget(self.head, 1)
        title.addWidget(self.marks, 0, Qt.AlignTop)
        row = QHBoxLayout()
        self.buttons = [QPushButton(label, objectName="quiet") for label in ("‹  Zurück", "Weiter  ›")]
        for b, by in zip(self.buttons, (-1, 1)):
            b.clicked.connect(lambda _=False, by=by: app.step(by))
        row.addWidget(self.buttons[0])
        row.addWidget(self.foot, 1)
        row.addWidget(self.buttons[1])
        lay.addWidget(self.rod)
        lay.addLayout(tabs)
        lay.addWidget(self.alert)
        lay.addWidget(self.arrow)
        lay.addWidget(self.catch_box)
        lay.addLayout(title)
        lay.addWidget(self.body)
        lay.addLayout(row)
        lay.addWidget(self.keys)
        self.setFixedWidth(350)
        self.drag = self.item = None

    def show_item(self, i, pos, total):
        exact = spots(i, 2) if i["kind"] == "fish" else ""
        self.head.setText(f"<div style='font: 17pt Bahnschrift; color:{color(i)}'>{tinted(i['name'], i.get('colours'))}</div>"
                          f"<div style='font-size:11pt'>{i['location']}</div>"
                          + (f"<div style='color:{T['muted']}'>{exact}</div>" if exact and exact != i["location"] else ""))
        # Only what matters for this one: no line for bait, weather or time that make no difference.
        rows = [(a, b) for a, b in facts(i) if a not in ("Ort", "Genaue Stelle") and b != "egal"]
        if i["kind"] == "fish" and len(rows) == 1:
            rows.append(("Sonst", "Köder, Wetter und Zeit egal"))
        self.body.setText(html_rows(rows))
        self.marks.set(effort(i)[0])
        self.picture.show_item(i)
        self.foot.setText(f"{pos} von {total}")
        self.finish(True)
        if i is not self.item:
            self.item = i
            animate(self, 0.45, 1, 220, self.setWindowOpacity)

    def show_mastery(self, i, pos=0, total=0):
        done, of = mastery_done(i)
        self.head.setText(f"<div style='font: 17pt Bahnschrift; color:{color(i)}'>{tinted(i['name'], i.get('colours'))}</div>"
                          f"<div style='font-size:11pt'>Mastery, {done} von {of} Quests fertig</div>")
        open_ = sorted((q for q in MASTERY["rods"][i["name"]]["quests"] if not WIKI_INFO["progress"](i, q)[2]), key=lambda q: quest_order(i, q))
        rest = f"<div style='margin-top:8px; color:{T['muted']}'>und {len(open_) - 3} weitere</div>" if len(open_) > 3 else ""
        self.body.setText("".join(quest_card(i, q, short=True) for q in open_[:3]) + rest or "Alles geschafft.")
        self.picture.show_item(i)
        self.foot.setText(f"{pos} von {total}" if total else "")
        self.finish(True)
        self.marks.hide()
        self.item = None

    def show_catch(self, mutation, value, i, new, target, item=""):
        self.catch.setText(
            f"<span style='color:{T['muted']}'>{'Gesuchten Fisch gefangen' if target else 'Gerade gefangen'}</span>"
            + (f"  <b style='color:{T['warm']}'>Neu!</b>" if new else "")
            + f"<div style='font: 13pt Bahnschrift; color:{color(i)}'>{i['name']}</div>"
            + "<div>" + (f"<b style='font-size:11.5pt'>{tinted_mutations(mutation)}</b>{' (' + value + ')' if value else ''}" if mutation else "Ohne Mutation") + "</div>"
            + (f"<div style='color:{T['warm']}'>{item}</div>" if item else ""))
        tint = (WIKI_INFO["colours"].get(mutation) or [color(i)])[0]
        self.catch_box.setStyleSheet(f"#catch {{ border-left-color: {readable(tint)}; }}")  # the mutation's colour at the edge
        self.show_catch_box(i)

    def show_catch_box(self, i):
        self.catch_box.show()
        self.fit()
        self.catch_picture.item = None  # pops up for a second one of the same, too
        self.catch_picture.show_item(i)
        self.rod.flash()

    def show_new_rod(self, i):
        self.catch.setText(f"<span style='color:{T['muted']}'>Neue Rod erkannt</span>"
                           f"<div style='font: 13pt Bahnschrift; color:{color(i)}'>{i['name']}</div>")
        self.catch_box.setStyleSheet("")
        self.show_catch_box(i)

    def show_text(self, title, text):
        self.head.setText(f"<div style='font: 15pt Bahnschrift'>{title}</div>")
        self.body.setText(text)
        self.finish(False)

    def finish(self, entry):
        self.keys.setText("F7 weiter    F10 ausblenden" if entry else "F2 Check starten oder beenden    F10 ausblenden")
        for w in (*self.buttons, self.foot, self.marks, self.picture):
            w.setVisible(entry)
        self.fit()

    def fit(self):
        """Takes on the size of the new content in the same step; doing it afterwards flickers."""
        self.setUpdatesEnabled(False)
        for lay in (self.box.layout(), self.layout()):
            lay.invalidate()
            lay.activate()
        self.setFixedHeight(max(self.layout().totalHeightForWidth(self.width()), 60))
        self.setUpdatesEnabled(True)

    def show_arrow(self, on):
        if on == self.arrow.isHidden():
            self.arrow.setVisible(on)
            self.fit()

    def show_alert(self, text):
        if text != self.alert.text():
            self.alert.setText(text)
            self.alert.setVisible(bool(text))
            self.fit()

    def mousePressEvent(self, e):
        self.drag = e.globalPosition().toPoint() - self.pos()

    def mouseMoveEvent(self, e):
        if self.drag:
            self.move(e.globalPosition().toPoint() - self.drag)

    def mouseReleaseEvent(self, _):
        self.drag = None


class Hotkeys(QAbstractNativeEventFilter):
    def __init__(self, handler):
        super().__init__()
        self.handler = handler
        self.failed = [k for k, (mod, vk) in KEYS.items() if not ctypes.windll.user32.RegisterHotKey(None, k, mod, vk)]

    def nativeEventFilter(self, _type, message):
        msg = wintypes.MSG.from_address(int(message))
        if msg.message == 0x0312:  # WM_HOTKEY
            self.handler(msg.wParam)
        return False, 0


class Rows(QStyledItemDelegate):
    """One entry: name and place on the left, how to get it in the middle, difficulty as four marks on the right."""

    def __init__(self, app):
        super().__init__(app.list)
        self.app = app

    def sizeHint(self, _option, index):
        return QSize(0, 42 if index.data(Qt.UserRole) is None else 58)

    def paint(self, p, option, index):
        area, n = option.rect, index.data(Qt.UserRole)
        p.save()
        p.setRenderHint(QPainter.Antialiasing)
        if n is None:  # heading of a group
            title, count = index.data(Qt.UserRole + 1)
            p.setFont(font(12.5, "Bahnschrift"))
            p.setPen(QColor(T["ink"]))
            box = area.adjusted(14, 12, -14, 0)
            p.drawText(box, Qt.AlignLeft | Qt.AlignVCenter, title)
            wide = p.fontMetrics().horizontalAdvance(title)
            p.setPen(QColor(T["muted"]))
            p.setFont(font(10))
            p.drawText(box.adjusted(wide + 10, 1, 0, 0), Qt.AlignLeft | Qt.AlignVCenter, str(count))
            p.restore()
            return
        i = self.app.rows[n]
        if option.state & QStyle.State_Selected:
            p.fillRect(area, QColor(T["select"]))
            p.fillRect(QRect(area.left(), area.top(), 3, area.height()), QColor(T["accent"]))
        elif option.state & QStyle.State_MouseOver:
            p.fillRect(area, QColor(T["field"]) if T["dark"] else QColor(255, 255, 255, 120))
        half, marks = int(area.width() * 0.5), 62
        picture = self.app.pictures.get(i["name"])  # asked for only when its row is really on screen
        if picture:
            size = min(52 / picture.width(), 46 / picture.height())
            w, h = picture.width() * size, picture.height() * size
            p.setRenderHint(QPainter.SmoothPixmapTransform)
            p.setOpacity(1 if self.app.store.get(i) or option.state & (QStyle.State_Selected | QStyle.State_MouseOver) else 0.82)
            p.drawPixmap(QRectF(area.left() + 36 - w / 2, area.center().y() - h / 2, w, h), picture, QRectF(picture.rect()))
            p.setOpacity(1)
        first = QRect(area.left() + 72, area.top() + 9, half - 82, 22)
        second = first.translated(0, 21)
        middle = QRect(area.left() + half, first.top(), area.width() - half - marks - 12, 22)

        def write(box, value, f, tint):
            p.setFont(f)
            p.setPen(QColor(tint))
            p.drawText(box, Qt.AlignLeft | Qt.AlignVCenter, p.fontMetrics().elidedText(value, Qt.ElideRight, box.width()))
        mark = {True: "✓  ", None: "?  "}.get(self.app.store.get(i), "")
        write(first, mark + i["name"], font(12, "Bahnschrift"), color(i, "ink"))
        if i["kind"] == "fish":
            exact = spots(i, 1).split("<br>")[0]
            write(second, i["location"] + (f", {exact}" if exact and exact != i["location"] else ""), font(9.5), T["muted"])
            write(middle, de(i["source"]), font(10), T["ink"])
            likes = [x for x in (i["bait"], *(de(i[k]) for k in ("weather", "time", "season"))) if x]
            write(middle.translated(0, 21), "   ".join(likes) or "Köder und Wetter egal", font(9.5), T["muted"])
        else:
            if self.app.kind.currentData() == "mastery":
                quests = MASTERY["rods"][i["name"]]["quests"]
                left = sorted((q for q in quests if not self.app.store.progress(i, q)[2]), key=lambda q: quest_order(i, q))
                ready = len(quests) - len(left)
                write(second, "✓ gehört dir" if self.app.store.get(i) is True else i["location"], font(9.5), RARITY["uncommon"][0 if T["dark"] else 1] if self.app.store.get(i) is True else T["muted"])
                write(QRect(area.right() - 62, first.top(), 50, 22), f"{ready}/{len(quests)}", font(11, "Bahnschrift"), RARITY["uncommon"][0 if T["dark"] else 1] if not left else T["warm"] if ready else T["muted"])
                # One piece per quest: green done, orange as far as it is, the rest empty.
                x, wide = middle.left(), (area.right() - 74 - middle.left() - 4 * (len(quests) - 1)) / len(quests)
                p.setPen(Qt.NoPen)
                for q in sorted(quests, key=lambda q: quest_order(i, q) if not self.app.store.progress(i, q)[2] else (False, -2, 0)):
                    have, total, done = self.app.store.progress(i, q)
                    piece = QRectF(x, first.top() + 8, wide, 6)
                    p.setBrush(QColor(T["line"]))
                    p.drawRoundedRect(piece, 3, 3)
                    if done or have:
                        p.setBrush(QColor(quest_tint(i, q)))
                        p.drawRoundedRect(QRectF(piece.left(), piece.top(), max(6, wide * (1 if done else have / total)), 6), 3, 3)
                    x += wide + 4
                write(QRect(middle.left(), second.top(), area.right() - middle.left() - 12, 22), left[0]["text"] if left else "Alles geschafft", font(9.5), T["muted"])
                p.restore()
                return
            write(second, i["location"], font(9.5), T["muted"])
            write(middle, "   ".join(x for x in (f"Level {i['level']}" if i["level"] else "", money(i)) if x) or de(i["source"]), font(10), T["ink"])
            write(middle.translated(0, 21), ", ".join(f"{x} {min(self.app.store.have(i, x), n)}/{n}" for x, n in parts(i)) or de((i["how"] or [i["source"]])[0]), font(9.5), T["muted"])
        draw_marks(p, area.right() - marks + 14, area.center().y() + 10, effort(i)[0])
        p.restore()


class Main(QWidget):
    scanned = Signal(object)
    caught = Signal(object)
    chest_seen = Signal(str)
    rod_seen = Signal(str)
    rod_told = Signal(str)
    moved = Signal(object)
    got_something = Signal()
    looked = Signal()
    mastery_read = Signal(object)

    def __init__(self, store):
        super().__init__(None, Qt.Window | Qt.FramelessWindowHint | Qt.WindowSystemMenuHint | Qt.WindowMinMaxButtonsHint)
        self.setMouseTracking(True)
        self.store, self.rows, self.current = store, [], None
        self.names = {"fish": {}, "rod": {}}
        for i in store.items:
            if i["kind"] == "rod" and not i["required"]:  # not in the journal, only good for mixing names up
                continue
            self.names[i["kind"]].setdefault(i["location"], []).append(i["name"])
        self.names["fish"].update({r: [n for p in parts for n in self.names["fish"][p]] for r, parts in JOINED.items()})
        self.settings = load(DATA / "settings.json", {})
        self.pictures = Pictures(DATA / "pictures", online=os.environ.get("QT_QPA_PLATFORM") != "offscreen")
        self.pool, self.busy, self.seen = ThreadPoolExecutor(1, initializer=game.go_second), False, set()
        self.setWindowTitle(f"Masterline Hunter {VERSION}")
        self.resize(1180, 780)
        self.setMinimumSize(860, 560)

        self.scan_btn = QPushButton("Check Bestiary (F2)", objectName="main")
        self.scan_btn.clicked.connect(self.toggle_scan)
        overlay_btn = QPushButton("Overlay (F10)", objectName="quiet")
        overlay_btn.clicked.connect(self.toggle_overlay)
        self.kind = QComboBox()
        self.kind.addItem("Fische", "fish")
        self.kind.addItem("Rods", "rod")
        self.kind.addItem("Mastery", "mastery")
        self.status = QComboBox()
        for label, value in (("Fehlt noch", "missing"), ("Noch nicht gelesen", "unread"), ("Hab ich", "caught"), ("Alle", "all")):
            self.status.addItem(label, value)
        self.area = QComboBox()
        self.order = QComboBox()
        self.order.addItems(["Leichte zuerst", "Nach Ort", "Schwere zuerst"])
        self.search = QLineEdit(placeholderText="Name, Köder, Wetter oder Crab Cage suchen", clearButtonEnabled=True)
        self.optional = QCheckBox("Auch Limited und Secret")
        self.optional.setToolTip("Fische, die nicht für die Masterline Rod zählen, und Rods, die man zurzeit nicht bekommt")
        self.bar, self.share = RodBar(alive=True), QLabel(objectName="share")
        self.tabs = [QPushButton(objectName="tab", checkable=True, autoExclusive=True, cursor=Qt.PointingHandCursor) for _ in range(3)]
        for n, b in enumerate(self.tabs):
            b.clicked.connect(lambda _=False, n=n: self.kind.setCurrentIndex(n))
        self.list = QListWidget(mouseTracking=True, verticalScrollMode=QListWidget.ScrollPerPixel, horizontalScrollBarPolicy=Qt.ScrollBarAlwaysOff)
        self.list.setItemDelegate(Rows(self))
        self.pictures.ready.connect(lambda _name: self.list.viewport().update())
        self.portrait = Portrait(self.pictures, None, 150, alive=True)
        self.info = QLabel(wordWrap=True, alignment=Qt.AlignTop, textInteractionFlags=Qt.TextBrowserInteraction)
        self.info.linkActivated.connect(self.count_item)
        self.fade, self.shown_item = QGraphicsOpacityEffect(self.info, opacity=1.0), None
        self.info.setGraphicsEffect(self.fade)
        self.tick_btn, wiki_btn = QPushButton("Hab ich"), QPushButton("Im Wiki öffnen", objectName="quiet")
        self.tick_btn.clicked.connect(self.tick)
        wiki_btn.clicked.connect(lambda: self.current and QDesktopServices.openUrl(
            QUrl.fromEncoded((WIKI + self.current["page"]).encode())))
        self.message = QLabel(wordWrap=True, text="In Fisch F2 drücken: Die App geht im Bestiary erst die Rods und dann alle Regionen durch. Im Rods-Tab nur die Rods. Maus so lange loslassen.")
        self.message.setObjectName("muted")

        rod = QHBoxLayout()
        self.bar.setMinimumWidth(round(self.bar.height() * RodBar.WIDTH / RodBar.HEIGHT))
        rod.addWidget(self.bar)
        rod.addWidget(self.share)
        rod.addStretch(1)
        if keys.owner():
            keys_btn = QPushButton("Keys", objectName="quiet")
            keys_btn.clicked.connect(lambda: keys.Maker(keys.owner(), self).exec())
            rod.addWidget(keys_btn)
        rod.addWidget(overlay_btn)
        rod.addWidget(self.scan_btn)
        rod.addSpacing(16)
        for sign, name, act in (("–", "Minimieren", self.showMinimized), ("✕", "Schließen", self.close)):
            b = QPushButton(sign, objectName="close" if act == self.close else "window", toolTip=name, accessibleName=name)
            b.setFixedSize(34, 30)
            b.clicked.connect(act)
            rod.addWidget(b, 0, Qt.AlignTop)
        top = QHBoxLayout()
        top.setSpacing(26)
        for b in self.tabs:
            top.addWidget(b)
        self.unread = QLabel(objectName="muted")
        top.addWidget(self.unread)
        top.addStretch(1)
        filters = QHBoxLayout()
        filters.addWidget(self.search, 1)
        for w in (self.status, self.area, self.order, self.optional):
            filters.addWidget(w)
        self.area.setMaximumWidth(210)
        detail = QWidget(objectName="detail")
        detail.setAttribute(Qt.WA_StyledBackground)
        scroll = QScrollArea(widgetResizable=True, frameShape=QScrollArea.NoFrame, horizontalScrollBarPolicy=Qt.ScrollBarAlwaysOff)
        scroll.setStyleSheet("background: transparent")
        scroll.setWidget(self.info)
        side = QVBoxLayout(detail)
        side.setContentsMargins(20, 14, 14, 12)
        side.addWidget(self.portrait)
        side.addWidget(scroll, 1)
        side.addWidget(self.tick_btn)
        side.addWidget(wiki_btn)
        self.mid = mid = QHBoxLayout()
        mid.setSpacing(0)
        mid.addWidget(self.list, 13)
        mid.addWidget(detail, 8)
        credit = QLabel("Daten und Bilder: Official Fisch Wiki (fischipedia.org), CC BY-NC-SA 4.0. Fanprojekt, nicht von Fisch oder Roblox.")
        credit.setObjectName("muted")
        self.theme = QComboBox()
        self.theme.addItems(THEMES)
        self.theme.setCurrentText(self.settings.get("theme", "Schwarz"))
        self.theme.currentTextChanged.connect(self.change_theme)
        bottom = QHBoxLayout()
        bottom.addWidget(credit, 1)
        self.motion = QCheckBox("Animationen", checked=self.settings.get("motion", windows_wants_motion()))
        MOTION["on"] = self.motion.isChecked()
        self.motion.toggled.connect(self.change_motion)
        bottom.addWidget(self.motion)
        bottom.addSpacing(14)
        bottom.addWidget(QLabel("Theme"))
        bottom.addWidget(self.theme)
        lay = QVBoxLayout(self)
        lay.setContentsMargins(22, 14, 22, 12)
        lay.setSpacing(10)
        for x in (rod, top, filters):
            lay.addLayout(x)
        lay.addLayout(mid, 1)
        lay.addWidget(self.message)
        lay.addLayout(bottom)

        self.check = self.pressed = None
        self.mastery_until, self.mastery_rod = 0, None
        self.mastery_read.connect(self.on_mastery)
        self.ground, self.ground_theme = QPixmap(), ""
        self.overlay = Overlay(self)
        self.overlay.move(*self.settings.get("overlay", [40, 160]))
        self.scanned.connect(self.on_scanned)
        self.fish = {i["name"]: i for i in store.items if i["kind"] == "fish"}
        self.recent = {}
        self.caught.connect(self.on_caught)
        self.looked.connect(self.rest)
        self.live = QTimer(self, interval=500, timeout=self.watch)
        self.live.start()
        self.looks, self.chest = 0, load(DATA / "chest.json", {"at": 0, "place": ""})
        self.chest_seen.connect(self.on_chest)
        self.rod_seen.connect(self.on_rod)
        self.rod_told.connect(self.new_rod)
        self.moved.connect(self.on_position)
        self.got_something.connect(self.on_received)
        self.overlay.alert.linkActivated.connect(self.chest_done)
        self.here, self.heading, self.lost, self.visited = None, None, 0, set()
        self.last_rod = ""
        self.rods = {i["name"]: i for i in store.items if i["kind"] == "rod"}
        self.chest_timer = QTimer(self, interval=5000, timeout=self.show_chest)
        self.chest_timer.start()
        self.kind.currentIndexChanged.connect(self.fill_areas)
        for signal in (self.order.currentIndexChanged, self.status.currentIndexChanged, self.area.currentIndexChanged, self.search.textChanged, self.optional.toggled):
            signal.connect(self.refresh)
        self.list.currentItemChanged.connect(self.on_select)
        self.fill_areas()

    # ---- list ----
    def fill_areas(self):
        self.area.blockSignals(True)
        self.area.clear()
        self.area.addItem("Alle Orte", "")
        for a in sorted({i["location"] for i in self.store.items if i["kind"] == self.kind.currentData() and i["location"]}):
            self.area.addItem(a, a)
        self.area.blockSignals(False)
        self.refresh()

    def refresh(self):
        kind, status, area, words = (self.kind.currentData(), self.status.currentData(), self.area.currentData(),
                                     self.search.text().lower().split())
        for w in (self.area, self.order, self.optional, self.status, self.tick_btn):  # mastery has its own order: started ones first
            w.setVisible(kind != "mastery")
        if kind == "mastery":
            text = lambda i: " ".join([i["name"]] + [f"{q['name']} {q['text']}" for q in MASTERY["rods"][i["name"]]["quests"]]).lower()
            self.rows = [i for i in self.store.items if i["kind"] == "rod" and i["name"] in MASTERY["rods"] and all(w in text(i) for w in words)]
        else:
            pool = [i for i in self.store.items if i["kind"] == kind and (i["required"] or i.get("obtainable") or self.optional.isChecked())]
            wanted = {"missing": (False,), "unread": (None,), "caught": (True,), "all": (True, False, None)}[status]
            self.rows = [i for i in pool if self.store.get(i) in wanted and (not area or i["location"] == area)
                         and all(w in " ".join(map(str, i.values())).lower() for w in words)]
        # Same difficulty: one place after the other, so there is less travelling. "Nach Ort" starts with the easy ones there.
        order = self.order.currentIndex()
        self.rows.sort(key=lambda i: (i["location"], effort(i)) if order == 1 else
                       (effort(i)[0] * (-1 if order else 1), i["location"], effort(i)[1]))
        group = (lambda i: i["location"]) if order == 1 else (lambda i: LEVELS[effort(i)[0]])
        if kind == "mastery":
            names = ("Angefangen", "Deine Rods", "Noch nicht deine", "Fertig")
            begun = {i["name"]: sum(min(1, h / t) if t else 0 for h, t, _ in (self.store.progress(i, q) for q in MASTERY["rods"][i["name"]]["quests"])) / len(MASTERY["rods"][i["name"]]["quests"]) for i in self.rows}
            at = lambda i: 3 if mastery_done(i)[0] == mastery_done(i)[1] else 0 if begun[i["name"]] else 1 if self.store.get(i) is True else 2
            asked = " ".join(words)
            self.rows.sort(key=lambda i: (at(i), asked not in i["name"].lower(), -begun[i["name"]], i["name"].lower()))
            group = lambda i: names[at(i)]
        keep, row = self.current, max(self.row(), 0)
        for tabs in (self.tabs, self.overlay.tabs):
            tabs[self.kind.currentIndex()].setChecked(True)
        counts = Counter(map(group, self.rows))
        self.list.blockSignals(True)
        self.list.clear()
        self.at = []  # position in the list of every entry; the headings of the groups are in between
        for n, i in enumerate(self.rows):
            if n == 0 or group(i) != group(self.rows[n - 1]):
                head = QListWidgetItem()
                head.setData(Qt.UserRole + 1, (group(i), counts[group(i)]))
                head.setFlags(Qt.NoItemFlags)
                self.list.addItem(head)
            entry = QListWidgetItem()
            entry.setData(Qt.UserRole, n)
            entry.setData(Qt.AccessibleTextRole, f"{i['name']}, {i['location']}, {LEVELS[effort(i)[0]]}")
            self.at.append(self.list.count())
            self.list.addItem(entry)
        self.list.blockSignals(False)
        for k, label, tab in (("fish", "Fische", 0), ("rod", "Rods", 1)):
            req = [i for i in self.store.items if i["kind"] == k and i["required"]]
            have, unread = sum(self.store.get(i) is True for i in req), sum(self.store.get(i) is None for i in req)
            self.tabs[tab].setText(f"{label}  {have} von {len(req)}")
            if k == kind:  # like the game: fish and rods each have their own percentage
                self.show_percent()
                self.unread.setText(f"{unread} noch nicht gelesen, mach den Check mit F2 zu Ende" if unread else "")
        ready = [mastery_done(i) for i in self.store.items if i["kind"] == "rod" and i["name"] in MASTERY["rods"]]
        self.tabs[2].setText(f"Mastery  {sum(a for a, _ in ready)} von {sum(b for _, b in ready)}")
        if kind == "mastery":
            self.show_percent()
            self.unread.setText("")
        self.search.setPlaceholderText("Rod, Quest oder Fisch suchen" if kind == "mastery" else "Name, Köder, Wetter oder Crab Cage suchen")
        self.scan_btn.setText("Check beenden (F2)" if self.check or self.mastery_until else "Check Mastery (F2)" if kind == "mastery" else "Check Bestiary (F2)")
        # Caught or filtered out: go on with the one that moved up into its place.
        self.select(self.rows.index(keep) if keep in self.rows else min(row, len(self.rows) - 1))

    def select(self, row):
        if self.rows:
            item = self.list.item(self.at[row % len(self.rows)])
            self.list.setCurrentItem(item)
            if row % len(self.rows) == 0:
                self.list.scrollToTop()  # with the heading above it
            else:
                self.list.scrollToItem(item)
        self.on_select()

    def row(self):
        item = self.list.currentItem()
        n = item.data(Qt.UserRole) if item else None
        return -1 if n is None else n

    def on_select(self, *_):
        row = self.row()
        self.current = self.rows[row] if 0 <= row < len(self.rows) else None
        i = self.current
        quests = self.kind.currentData() == "mastery"  # the quests need the room more than the picture does
        self.portrait.setFixedHeight(84 if quests else 150)
        self.mid.setStretch(0, 11 if quests else 13)
        self.mid.setStretch(1, 9 if quests else 8)
        if i and quests:
            self.info.setText(f"<div style='font: 20pt Bahnschrift; color:{color(i)}'>{tinted(i['name'], i.get('colours'))}</div>{mastery_details(i)}")
            self.portrait.show_item(i)
            self.shown_item = i
            if not self.check:
                self.overlay.show_mastery(i, row + 1, len(self.rows))
        elif i:
            why = "Zurzeit nicht zu bekommen." if i.get("obtainable") is False else "" if i["required"] else "Zählt nicht für die Masterline Rod."
            note = f"<p style='color:{T['warm']}'>{why}</p>"
            more = f"<p style='font: 14pt Bahnschrift'>Mastery</p>{mastery_details(i)}" if i["kind"] == "rod" and i["name"] in MASTERY["rods"] else ""
            self.info.setText(f"<div style='font: 20pt Bahnschrift; color:{color(i)}'>{tinted(i['name'], i.get('colours'))}</div>{html_rows(details(i))}{note}{more}")
            self.tick_btn.setText("Doch nicht" if self.store.get(i) else "Hab ich")
            self.portrait.show_item(i)
            if i is not self.shown_item:
                self.shown_item = i
                animate(self.info, 0.15, 1, 260, self.fade.setOpacity)
            if not self.check:
                self.overlay.show_item(i, row + 1, len(self.rows))
        else:
            # An empty list must not look like "you have them all" while some were never read.
            unread = sum(i["kind"] == self.kind.currentData() and i["required"] and self.store.get(i) is None for i in self.store.items)
            left = f"{unread} sind noch nicht gelesen. Mach den Check mit F2 ganz zu Ende, dann steht hier, was dir fehlt."
            self.info.setText("Dazu gibt es nichts. Lösch die Suche oder ändere die Filter." if self.search.text() else
                              left if unread else "Hier ist nichts. Mach den Check mit F2 oder ändere die Filter.")
            if not self.check:
                self.overlay.show_text("Check nicht fertig" if unread else "Nichts in der Liste",
                                       left if unread else "Mach den Check mit F2 oder ändere den Filter in der App.")

    def step(self, by):
        if self.rows:
            self.select(self.row() + by)

    def tick(self):
        if self.current:
            self.store.set(self.current, not self.store.get(self.current))
            self.refresh()

    # ---- scan ----
    # ---- mastery: reads whatever mastery window is open, until F2 or for three minutes ----
    def toggle_mastery(self):
        if self.mastery_until:
            self.mastery_until = 0
            self.refresh()
            return
        self.mastery_until, self.mastery_rod = time.monotonic() + 180, None
        self.scan_btn.setText("Check beenden (F2)")
        self.message.setText("Öffne in Fisch die Mastery einer Rod und scroll einmal bis unten. F2 beendet den Check.")
        self.showMinimized()  # would cover the game
        self.overlay.show()
        self.overlay.show_text("Mastery-Check läuft", "Öffne in Fisch die Mastery einer Rod und scroll einmal bis unten. Danach kannst du gleich die nächste öffnen.")
        self.look_mastery()

    def look_mastery(self):
        if not self.mastery_until:
            return
        if time.monotonic() > self.mastery_until:
            self.toggle_mastery()
            return
        QTimer.singleShot(700, self.look_mastery)
        if self.busy or not game.active():
            return
        self.busy = True

        def work():
            try:
                self.mastery_read.emit(mastery.read(scan.ocr(game.picture()), MASTERY["rods"], scan.best))
            except Exception as e:
                self.mastery_read.emit(e)
        self.pool.submit(work)

    def on_mastery(self, found):
        self.busy = False
        if isinstance(found, Exception):
            self.mastery_until = 0
            self.overlay.show_text("Mastery-Check geht nicht", str(found))
            self.refresh()
        elif found and self.mastery_until:
            rod, quests = found
            i = self.rods[rod]
            fresh = {n: v for n, v in quests.items() if self.store.state.get(f"mastery:{rod}:{n}") != v}
            if not fresh and rod == self.mastery_rod:
                return
            self.mastery_rod, self.mastery_until = rod, time.monotonic() + 180
            self.store.set_progress(rod, fresh)
            self.search.clear()
            self.refresh()
            if i in self.rows:
                self.select(self.rows.index(i))
            self.overlay.show_mastery(i)

    def toggle_scan(self):
        if self.mastery_until or self.kind.currentData() == "mastery" and not self.check:
            self.toggle_mastery()
            return
        if self.check:
            self.stop_check("Check abgebrochen.")
            return
        self.seen, self.shots = set(), 0
        self.search.clear()
        only = "rod:" if self.kind.currentData() == "rod" else ""  # what is missing is found out anew
        self.store.state = {k: v for k, v in self.store.state.items() if v or only and not k.startswith(only)}
        folder = DATA / "last_check"
        folder.mkdir(exist_ok=True)
        for old in folder.glob("*.jpg"):
            old.unlink()
        self.check = Check(game, self.store.items, self.store.get, self.store.set, self.on_total,
                           only_rods=self.kind.currentData() == "rod")
        self.check.origin = game.monitor()
        self.walk = self.check.steps()
        self.scan_btn.setText("Check beenden (F2)")
        self.showMinimized()  # would cover the Bestiary
        self.overlay.show()
        self.overlay.show_text("Check startet", "Maus und Tastatur kurz loslassen.")
        self.advance(None)

    def on_total(self, kind, percent):
        """The game's own percentage. Entries caught later are added to it, see percent()."""
        self.store.state[f"percent:{kind}"] = percent
        self.store.state.pop(f"base:{kind}", None)
        self.store.save()
        self.show_percent()

    def percent(self, kind):
        if kind == "mastery":
            done = [mastery_done(self.rods[name]) for name in MASTERY["rods"]]
            return 100 * sum(a for a, _ in done) / sum(b for _, b in done)
        req = [i for i in self.store.items if i["kind"] == kind and i["required"]]
        have, seen = sum(self.store.get(i) is True for i in req), self.store.state.get(f"percent:{kind}")
        if seen is None:
            return 100 * have / len(req)
        return min(100, seen + 100 * max(0, have - self.store.state.get(f"base:{kind}", have)) / len(req))

    def show_percent(self):
        value = self.percent(self.kind.currentData())
        self.bar.set(value / 100)
        self.overlay.rod.set(value / 100)
        self.share.setText(f"{value:.1f} %".replace(".", ","))

    def advance(self, page):
        """One step of the automatic check, then the next look after the wait it asks for."""
        try:
            expected = self.check.expected
            if expected and max(abs(a - b) for a, b in zip(game.cursor(), expected)) > 40:
                raise Halt("Du hast die Maus bewegt. F2 startet nochmal.")
            if self.check.expected and not game.active():
                raise Halt("Roblox ist nicht mehr vorne. F2 startet nochmal.")
            wait = self.walk.send(page)
        except StopIteration:
            self.stop_check("Check fertig.")
        except Halt as e:
            self.stop_check(str(e))
        else:
            QTimer.singleShot(int(wait * 1000), self.capture)

    def stop_check(self, why):
        check, self.check = self.check, None
        self.scan_btn.setText("Check Bestiary (F2)")
        unsure = [r["region"] for r in check.report if not r["sure"] and r["kind"] == "fish"]
        found = {p for _, p in check.regions}
        hidden = set(WIKI_INFO["hidden"]) if check.only_rods else check.hidden | {p for r, parts in JOINED.items() if r in found for p in parts if p not in found}
        self.store.state.update({f"place:{p}": False for p in hidden})
        for k in ("fish", "rod"):  # from here on every new catch adds to the game's percentage
            self.store.state[f"base:{k}"] = sum(self.store.get(i) is True for i in self.store.items if i["kind"] == k and i["required"])
        self.store.save()
        self.store.places()
        text = f"{why} {len(self.seen)} gefunden in {len(check.regions)} Regionen."
        if check.gifts:
            text += " Nur geschenkt, zählt im Spiel nicht zu den Prozent: " + ", ".join(sorted(check.gifts)) + "."
        if hidden:
            text += " Noch nicht entdeckt („???“): " + ", ".join(sorted(hidden)) + "."
        if unsure:
            text += (f" In {len(unsure)} Regionen passt es nicht genau zu den Prozent im Spiel, schau dort selbst nach: "
                     + ", ".join(unsure[:5]) + (" …" if len(unsure) > 5 else ""))
        self.message.setText(text)
        (DATA / "check.json").write_text(json.dumps(
            {"why": why, "not_found": sorted({i["location"] for i in self.store.items if i["kind"] == "fish" and i["required"]} - found),
             "gifts": sorted(check.gifts), "report": check.report, "notch": check.notch}, ensure_ascii=False), encoding="utf-8")
        self.refresh()
        self.overlay.show_text("Check beendet", text)
        self.showNormal()

    def capture(self):
        if self.busy or not self.check:
            return
        self.busy = True
        in_front = game.active()

        def work():
            try:
                img = game.picture()
                page = scan.read(img, self.names)
                if page and page.kind != "search":  # only the Bestiary itself, for finding out why something was misread
                    self.shots += 1
                    img.copy(scan._window).save(str(DATA / "last_check" / f"{self.shots:03}_{page.kind}_{page.region}.jpg"), quality=90)
                elif in_front:
                    img.save(str(DATA / "last_check" / "unread.jpg"), quality=88)
                self.scanned.emit(page)
            except Exception as e:  # shown to the user
                self.scanned.emit(e)
        self.pool.submit(work)

    def on_scanned(self, page):
        self.busy = False
        if not self.check:
            return
        if isinstance(page, Exception):
            self.stop_check(f"Check geht nicht: {page}")
            return
        if page and page.kind != "search":
            self.store.merge(page.kind, page.places)
            self.check.gifts |= page.gifts
            self.check.guessed |= page.guessed
            self.seen |= {(page.kind, n) for n in page.places}
            missing = f", {sum(len(r['unnamed']) for r in self.check.report)} fehlen dir" if self.check.report else ""
            place = ("Rods: " if page.kind == "rod" else "") + (page.region or "Bestiary")
            self.overlay.show_text(f"Check: {place}", f"{len(self.check.regions)} Regionen, {len(self.seen)} hast du{missing}."
                                   f"<br>Maus bewegen oder F2 bricht ab.")
        self.advance(page)

    # ---- live catches ----
    def watch(self):
        if self.busy or self.check or self.mastery_until or not game.active():
            return
        self.busy = True
        self.looks += 1
        look_up, look_down = self.looks % 2 == 0, self.looks % 10 == 1  # not everything in every look, a game is running
        look_around = self.looks % (2 if self.here is not None else 4) == 1

        def work():
            try:
                img = game.picture()
                self.caught.emit(scan.catches(img, self.fish, self.store.mutations))
                if scan.received:
                    self.got_something.emit()
                if look_around:
                    self.moved.emit(scan.position(img))
                if look_down:
                    self.rod_seen.emit(scan.rod_in_hand(img, self.rods, self.store.skins) or "")
                if look_up:
                    rows = scan.screen_rows(img)
                    rod = scan.new_rod_in(rows, self.rods)
                    if rod:
                        self.rod_told.emit(rod)
                    place = scan.chest_in(" ".join(rows), CHESTS) if self.wants_chest() else None
                    if place is not None:
                        self.chest_seen.emit(place)
            except Exception as e:
                self.caught.emit(e)
            finally:
                self.looked.emit()
        self.pool.submit(work)

    def count_item(self, link):
        what, _, quest = link.partition(":")
        if what in ("done", "undone") and self.current:
            q = next(q for q in MASTERY["rods"][self.current["name"]]["quests"] if q["name"] == quest)
            total = self.store.progress(self.current, q)[1] or 1
            self.store.set_progress(self.current["name"], {quest: [total if what == "done" else 0, total]})
            self.refresh()
            return
        if link == "made" and self.current:
            self.new_rod(self.current["name"])
        elif self.current and link[1:] in dict(parts(self.current)):
            self.store.add(self.current, link[1:], 1 if link[0] == "+" else -1)
            self.on_select()

    def caught_item(self, mutation, name):
        """Counts a catch for every missing rod that is crafted from it. Returns what to say about it."""
        said = []
        for i in self.rods.values():
            if not i["obtainable"] or self.store.get(i) is True:
                continue
            for item, total in parts(i):
                wanted = item[:-len(name)].split() if item == name or item.endswith(" " + name) else None
                if wanted is not None and set(wanted) <= set(mutation.split()) and self.store.have(i, item) < total:
                    self.store.add(i, item, 1)
                    said.append(f"{item} für {i['name']}: {self.store.have(i, item)}/{total}")
        return "<br>".join(said)

    def on_rod(self, name):
        """A rod in the first slot is yours. It has to be read twice in a row, one misreading must not tick anything."""
        if not name:  # the hotbar is hidden while reeling
            return
        again, self.last_rod = name == self.last_rod, name
        if again:
            self.new_rod(name)

    def new_rod(self, name):
        if self.store.get(self.rods[name]) is not True:
            self.store.set(self.rods[name], True)
            self.overlay.show_new_rod(self.rods[name])
            self.refresh()

    # ---- the arrow: works while the GPS item is in hand ----
    def target(self):
        """(title, (x, y, z)): the nearest unchecked spot of a Sunken Chest, else the entry you are after."""
        if self.chest_open():
            places = [self.chest["place"]] if self.chest["place"] else list(CHESTS)
            spots_left = [(p, spot_of(s)) for p in places for s in CHESTS[p] if s not in self.visited]
            if spots_left:
                place, spot = min(spots_left, key=lambda s: distance(self.here, s[1]))
                return f"Sunken Chest, {place}", spot
        i = self.current
        if not i:
            return None
        spot = spot_of(i.get("gps")) or spot_of(i.get("pin")) or (spot_of(" ".join(i["how"])) if i["kind"] == "rod" else None)
        if spot:
            return i["name"], spot
        spot = spot_of(directions(i, 0))
        inside = spot_of(WIKI_INFO["routes"].get(i["location"], {}).get("inside"))
        if inside and (not spot or math.dist(self.here, inside) < math.dist(self.here, spot)):  # first the way in, then the place itself
            spot = inside
        return (i["location"], spot) if spot else None

    def on_position(self, here):
        if not here:
            self.lost += 1
            if self.lost > 4:  # put away; single looks may fail
                self.here = self.heading = None
                self.overlay.show_arrow(False)
            return
        if self.here and distance(self.here, here) > 1500 and self.lost < 3:  # misread, or a teleport: then it stays
            self.lost += 1
            return
        self.lost = 0
        if self.here and distance(self.here, here) > 6:
            self.heading = bearing(self.here, here)
        self.here = here
        goal = self.target()
        if goal:
            title, spot = goal
            far, way = distance(here, spot), bearing(here, spot)
            if far < 60 and title.startswith("Sunken Chest"):  # nothing here? then on to the next spot
                self.visited |= {s for spots_ in CHESTS.values() for s in spots_ if spot_of(s) == spot}
            compass = ("Norden", "Nordosten", "Osten", "Südosten", "Süden", "Südwesten", "Westen", "Nordwesten")[round(way / 45) % 8]
            deep = spot[1] - here[1]
            line = "Du bist da" if far < 60 else f"{far:,.0f} Studs nach {compass}".replace(",", ".")
            if abs(deep) > 60:
                line += f", {abs(deep):.0f} {'höher' if deep > 0 else 'tiefer'}"
            self.overlay.arrow.aim(title, line, None if self.heading is None else way - self.heading)
        elif self.current:
            self.overlay.arrow.aim(self.current["name"], "Fester Ort unbekannt" + (f" ({self.current['location']})" if self.current["location"] else ""), None)
        else:
            self.overlay.arrow.aim("GPS erkannt", "Wähl einen Fisch oder eine Rod aus", None)
        self.overlay.show_arrow(True)

    # ---- Sunken Chests: the only way to the Auric Rod and to the Dead Man's Tentacle ----
    def wants_chest(self):
        return any(self.store.state.get(f"rod:{name}") is not True for name in ("Dead Man's Rod", "Auric Rod"))

    def on_chest(self, place):
        now = time.time()
        if now - self.chest["at"] > CHEST_STAYS:  # the announcement is seen several times
            self.chest, self.visited = {"at": now, "place": place}, set()
            self.overlay.show()
            winsound.PlaySound("SystemExclamation", winsound.SND_ALIAS | winsound.SND_ASYNC)
        elif place and not self.chest["place"]:
            self.chest["place"] = place
        else:
            return
        (DATA / "chest.json").write_text(json.dumps(self.chest), encoding="utf-8")
        self.show_chest()

    def chest_open(self):
        return self.wants_chest() and not self.chest.get("done") and time.time() - self.chest["at"] < CHEST_STAYS

    def on_received(self):
        """Something was received right at a chest: that was it. Elsewhere it is just bait from fishing."""
        if self.chest_open() and self.here and any(
                distance(self.here, spot_of(s)) < 120 for p in ([self.chest["place"]] if self.chest["place"] else CHESTS) for s in CHESTS[p]):
            self.chest_done()

    def chest_done(self, _link=""):
        self.chest["done"] = True
        (DATA / "chest.json").write_text(json.dumps(self.chest), encoding="utf-8")
        self.show_chest()
        if self.here:
            self.on_position(self.here)

    def show_chest(self):
        age, place, text = time.time() - self.chest["at"], self.chest["place"], ""
        if self.chest_open():
            text = (f"<b>Sunken Chest{' bei ' + place if place else ''}!</b> Noch {max(1, int((CHEST_STAYS - age) / 60))} min.<br>"
                    + ("Mögliche Stellen: " + "; ".join(CHESTS[place]) if place else "Der Ort steht im Spiel in der Ansage.")
                    + ("" if self.here else "<br>Nimm das GPS in die Hand, dann zeigt dir ein Pfeil den Weg.")
                    + "<br><a href='done' style='color:#3a1a06; font-weight:600'>Erledigt</a>")
        elif self.wants_chest() and 0 < CHEST_EVERY - age < 180:
            text = f"<b>Nächste Sunken Chest</b> in etwa {int((CHEST_EVERY - age) / 60) + 1} min."
        self.overlay.show_alert(text)

    def is_new(self, catch, now):
        """Two of the same fish in a row differ in weight. One odd reading is not enough, it has to come twice."""
        key, digits = catch[:2], catch[2] if len(catch) > 2 else ""
        seen = self.recent.get(key)
        if not seen or now - seen["at"] > 8:
            self.recent[key] = {"at": now, "weights": [digits] if digits else [], "odd": Counter()}
            return True
        seen["at"] = now
        if not digits or any(SequenceMatcher(None, digits, w).ratio() > 0.7 for w in seen["weights"]):
            return False
        seen["odd"][digits] += 1
        if not seen["weights"]:  # the first look could not read it
            seen["weights"].append(digits)
        elif seen["odd"][digits] == 2:
            seen["weights"].append(digits)
            return True
        return False

    def rest(self):
        """The whole look is over, not just the catches: otherwise the next ones pile up on a slow PC."""
        self.busy = False

    def on_caught(self, result):
        if isinstance(result, Exception):
            self.message.setText(f"Live-Anzeige geht nicht: {result}")
            return
        self.live.setInterval(900 if result else 500)  # while a message is up it says the same for seconds
        # A message stays on screen for several looks and is not readable in every one.
        now = time.monotonic()
        target = self.current
        fresh = [c[:2] for c in result if self.is_new(c, now)]
        for mutation, name in fresh:
            i = self.fish[name]
            new, item = not self.store.get(i), self.caught_item(mutation, name)
            if new:
                self.store.set(i, True)
            if (mutation, name) == result[-1][:2]:  # the lowest message is the newest
                self.overlay.show_catch(mutation, self.store.mutations.get(mutation), i, new, new and i is target, item)
        if fresh:
            self.refresh()

    # ---- window ----
    def paintEvent(self, _):
        """The Masterline Rod's glow: lightning blue from below left, copper from the tip above right."""
        if self.ground.size() != self.size() or self.ground_theme != T["base"]:  # painted once, the animation only copies it
            self.ground, self.ground_theme = QPixmap(self.size()), T["base"]
            self.paint_ground(QPainter(self.ground))
        QPainter(self).drawPixmap(0, 0, self.ground)

    def paint_ground(self, p):
        p.fillRect(self.rect(), QColor(T["base"]))
        size = max(self.width(), self.height())
        for (x, y, reach), tint in zip(((0.45, 0.4, 0.5), (0, 1, 0.75), (1, 0, 0.6)), T["glows"]):
            glow = QRadialGradient(self.width() * x, self.height() * y, size * reach)
            glow.setColorAt(0, QColor(tint))
            clear = QColor(tint)
            clear.setAlpha(0)
            glow.setColorAt(1, clear)
            p.fillRect(self.rect(), glow)

    # Without Windows' own title bar: the background moves the window, its edges resize it, a double click maximises.
    def edges(self, at):
        found, near = Qt.Edges(), 7
        if not self.isMaximized():
            for hit, edge in ((at.x() < near, Qt.LeftEdge), (at.x() > self.width() - near, Qt.RightEdge),
                              (at.y() < near, Qt.TopEdge), (at.y() > self.height() - near, Qt.BottomEdge)):
                if hit:
                    found |= edge
        return found

    def mousePressEvent(self, e):
        if e.button() == Qt.LeftButton:
            edges = self.edges(e.position())
            if edges:
                self.windowHandle().startSystemResize(edges)
            else:  # moved only once the mouse is dragged: a plain click must not put Windows into its move mode
                self.pressed = e.position()

    def mouseReleaseEvent(self, _):
        self.pressed = None

    def mouseDoubleClickEvent(self, _):
        self.pressed = None
        self.showNormal() if self.isMaximized() else self.showMaximized()

    def mouseMoveEvent(self, e):
        if self.pressed and e.buttons() & Qt.LeftButton:
            if (e.position() - self.pressed).manhattanLength() > QApplication.startDragDistance():
                self.pressed = None
                self.windowHandle().startSystemMove()
            return
        edges = self.edges(e.position())
        across, up = bool(edges & (Qt.LeftEdge | Qt.RightEdge)), bool(edges & (Qt.TopEdge | Qt.BottomEdge))
        slash = edges in (Qt.LeftEdge | Qt.TopEdge, Qt.RightEdge | Qt.BottomEdge)
        self.setCursor((Qt.SizeFDiagCursor if slash else Qt.SizeBDiagCursor) if across and up else
                       Qt.SizeHorCursor if across else Qt.SizeVerCursor if up else Qt.ArrowCursor)

    def showEvent(self, _):
        round_corners = ctypes.c_int(2)  # Windows 11 rounds and shades the window; older ones ignore it
        ctypes.windll.dwmapi.DwmSetWindowAttribute(ctypes.c_void_p(int(self.winId())), 33, ctypes.byref(round_corners), 4)

    def change_motion(self, on):
        MOTION["on"] = on
        self.bar.phase = 0.0
        self.bar.update()
        self.save_settings()

    def change_theme(self, name):
        look(QApplication.instance(), name)
        self.save_settings()
        self.overlay.catch_box.hide()  # its text still has the old colours
        self.refresh()

    def toggle_overlay(self):
        self.overlay.setVisible(not self.overlay.isVisible())

    def hotkey(self, k):
        {1: self.toggle_scan, 2: lambda: self.step(1), 3: lambda: self.step(-1), 4: self.toggle_overlay}[k]()

    def save_settings(self):
        p = self.overlay.pos()
        saved = {"overlay": [p.x(), p.y()], "theme": self.theme.currentText(),
                 "motion": self.motion.isChecked()}
        (DATA / "settings.json").write_text(json.dumps(saved), encoding="utf-8")

    def closeEvent(self, _):
        self.save_settings()
        QApplication.quit()


def first_one(name="MasterlineHunter"):
    """Only one at a time, from the start screen on: False if one is already open, and that one comes to the front."""
    kernel, user = ctypes.WinDLL("kernel32", use_last_error=True), ctypes.windll.user32
    kernel.CreateMutexW(None, False, "Local\\" + name)  # Windows takes it back when this process ends, even after a crash
    if ctypes.get_last_error() != 183:  # ERROR_ALREADY_EXISTS
        return True

    @ctypes.WINFUNCTYPE(wintypes.BOOL, ctypes.c_void_p, wintypes.LPARAM)
    def visit(hwnd, _):
        title, hwnd = ctypes.create_unicode_buffer(64), ctypes.c_void_p(hwnd)
        user.GetWindowTextW(hwnd, title, 64)
        if re.fullmatch(r"Masterline Hunter( \d.*)?", title.value) and user.IsWindowVisible(hwnd):
            user.ShowWindow(hwnd, 9 if user.IsIconic(hwnd) else 5)
            user.SetForegroundWindow(hwnd)
        return True
    user.EnumWindows(visit, 0)
    return False


def close_older():
    """Versions before 0.2.1 do not know first_one(): asks them to close, as their X would."""
    user = ctypes.windll.user32

    def others():
        found = []

        @ctypes.WINFUNCTYPE(wintypes.BOOL, ctypes.c_void_p, wintypes.LPARAM)
        def visit(hwnd, _):
            title = ctypes.create_unicode_buffer(64)
            user.GetWindowTextW(ctypes.c_void_p(hwnd), title, 64)
            if re.fullmatch(r"Masterline Hunter \d.*", title.value):
                found.append(hwnd)
            return True
        user.EnumWindows(visit, 0)
        return found
    for hwnd in others():
        user.PostMessageW(ctypes.c_void_p(hwnd), 0x0010, 0, 0)  # WM_CLOSE: it still saves its settings
    end = time.time() + 5
    while others() and time.time() < end:  # its hotkeys have to be free before the new ones are registered
        time.sleep(0.1)


if __name__ == "__main__":
    if not first_one():
        sys.exit()
    close_older()
    ctypes.windll.shell32.SetCurrentProcessExplicitAppUserModelID("Lunar.MasterlineHunter")  # own icon in the taskbar
    app = QApplication(sys.argv)
    app.setQuitOnLastWindowClosed(False)
    app.setWindowIcon(QIcon(str(HERE / "icon.png")))
    chosen = load(DATA / "settings.json", {})
    look(app, chosen.get("theme"))
    parts_of_app = []  # keeps them alive

    def begin(updated):
        if updated:  # the helper is waiting for this one to close
            app.quit()
            return
        if not keys.allowed():
            intro.hide()
            if not keys.unlock():
                app.quit()
                return
        window = Main(Store())

        def still_allowed():
            if keys.allowed() or window.check:  # a running check may finish
                return
            guard.stop()
            window.hide()
            window.overlay.hide()
            if not keys.unlock():
                window.close()
                return
            window.show()
            window.overlay.show()
            guard.start()
        guard = QTimer(window, interval=60_000)
        guard.timeout.connect(still_allowed)
        guard.start()
        hotkeys = Hotkeys(window.hotkey)
        app.installNativeEventFilter(hotkeys)
        if hotkeys.failed:
            window.message.setText("Ein Hotkey ist schon von einem anderen Programm belegt. Die Knöpfe hier gehen trotzdem.")
        parts_of_app.extend((window, hotkeys))
        window.show()
        window.overlay.show()
        intro.close()
    intro = splash.Splash(VERSION, begin, chosen.get("motion", windows_wants_motion()))
    intro.show()
    code = app.exec()
    # Everything is saved by now. Leaving at once: taking down Qt and the text recognition thread by thread can crash.
    os._exit(code)
