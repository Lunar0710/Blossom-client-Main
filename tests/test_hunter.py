"""python -m unittest discover -s tests"""
import http.server
import json
import os
import sys
import tempfile
import threading
import time
import unittest
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from unittest import mock

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT))
os.environ["APPDATA"] = tempfile.mkdtemp()  # never touch the real progress
os.environ["QT_QPA_PLATFORM"] = "offscreen"  # no windows popping up over a game
from PySide6.QtCore import QRect, Qt  # noqa: E402
from PySide6.QtGui import QColor, QFont, QImage, QPainter  # noqa: E402
from PySide6.QtWidgets import QApplication  # noqa: E402

import hunter  # noqa: E402
import keys  # noqa: E402
import mastery  # noqa: E402
import scan  # noqa: E402
from check import JOINED, Check  # noqa: E402

app = QApplication([])
hunter.winsound.PlaySound = lambda *_: None
POOL = ThreadPoolExecutor(1)  # like the app: text recognition must not run on the window thread


def read(img):
    return POOL.submit(scan.read, img, NAMES).result()


DATA = json.loads((ROOT / "data.json").read_text(encoding="utf-8"))
NAMES = {"fish": {}, "rod": {}}
for i in DATA["items"]:
    if i["kind"] == "rod" and not i["required"]:
        continue
    NAMES[i["kind"]].setdefault(i["location"], []).append(i["name"])
NAMES["fish"].update({r: [n for p in parts for n in NAMES["fish"][p]] for r, parts in JOINED.items()})
FISH, MUT = {scan.key(n): n for r in NAMES["fish"].values() for n in r}, {scan.key(n): n for n in DATA["mutations"]}


class Mastery(unittest.TestCase):
    RODS = mastery.load()["rods"]

    def test_window_is_read(self):
        img = QImage(str(ROOT / "tests/mastery.png"))
        got = POOL.submit(lambda: mastery.read(scan.ocr(img), self.RODS, scan.best)).result()
        self.assertEqual(got, ("Midas Rod", {"Touch of Gold": [0, 25], "Golden Perfection": [0, 50]}))
        for other in ("bestiary.png", "ocean.jpg", "rods.jpg"):
            self.assertIsNone(POOL.submit(lambda: mastery.read(scan.ocr(QImage(str(ROOT / "tests" / other))), self.RODS, scan.best)).result())

    def test_progress(self):
        self.assertEqual(mastery.progress("Catch 25 fish 12/25"), (12, 25))
        self.assertEqual(mastery.progress("1,250 / 10,000"), (1250, 10000))
        self.assertIsNone(mastery.progress("Catch 25 fish"))

    def test_every_quest_is_german_and_shown(self):
        for rod, m in self.RODS.items():
            self.assertTrue(m["quests"], rod)
            for q in m["quests"]:
                self.assertNotRegex(q["text"], r"^(Catch|Perfect Catch|Sell|Appraise|Use)\b| fish\b", rod)

    def test_tab_search_and_check(self):
        main = hunter.Main(hunter.Store(Path(tempfile.mkdtemp())))
        main.kind.setCurrentIndex(2)
        self.assertEqual(len(main.rows), len(self.RODS))
        main.search.setText("midas rod")
        self.assertEqual(main.rows[0]["name"], "Midas Rod")
        main.select(0)
        self.assertIn("0/25", main.info.text())
        main.mastery_until = time.monotonic() + 60
        main.on_mastery(("Midas Rod", {"Touch of Gold": [25, 25], "Golden Perfection": [12, 50]}))
        self.assertEqual(main.current["name"], "Midas Rod")
        self.assertIn("Noch 38", main.info.text())
        self.assertNotIn("Touch of Gold", main.overlay.body.text())
        self.assertIn("Golden Perfection", main.overlay.body.text())
        main.mastery_until = 0
        main.count_item("done:Golden Perfection")
        self.assertEqual(hunter.mastery_done(main.rods["Midas Rod"]), (2, 2))
        for n in range(len(main.rows)):  # every rod can be shown, in the window and in the overlay
            main.select(n)
        main.grab()
        main.kind.setCurrentIndex(1)
        self.assertTrue(main.status.isVisibleTo(main))
        main.close()


class Keys(unittest.TestCase):
    def test_only_the_owners_keys_work_and_they_end(self):
        mine, other = keys.Ed25519PrivateKey.generate(), keys.Ed25519PrivateKey.generate()
        public = keys._raw_public(mine)
        check = lambda key: keys.problem(key, public)
        for _, seconds in keys.SPANS:
            self.assertEqual(check(keys.make(mine, seconds)), "")
            self.assertIn("stimmt nicht", check(keys.make(other, seconds)))
        week = keys.make(mine, 7 * keys.DAY)
        self.assertAlmostEqual(keys.opened(week, public) - time.time(), 7 * keys.DAY, delta=2)
        self.assertEqual(check(f" {week[:50]}\n{week[50:]} "), "")  # broken by a chat
        self.assertIn("abgelaufen", check(keys.make(mine, keys.DAY, now=time.time() - 2 * keys.DAY)))
        longer = week[:5] + ("A" if week[5] != "A" else "B") + week[6:]  # another end under the same signature
        signed = lambda data: "MH-" + keys.base64.urlsafe_b64encode(data + mine.sign(data)).decode().rstrip("=")
        self.assertEqual(check(signed(keys.struct.pack(">BI4s5s", 2, 0, b"abcd", b"12345"))), "")  # 0.2.0 to 0.2.2, with a PC code
        for bad in (longer, signed(keys.struct.pack(">BI4s", 1, 0, b"abcd")), week[:-4], "", "MH-", "ä" * 98, "hallo"):
            self.assertIn("stimmt nicht", check(bad), bad)

    def test_a_key_belongs_to_the_first_pc(self):
        """Against a stand-in for server/index.js; server/test.py runs the real one."""
        mine, first = keys.Ed25519PrivateKey.generate(), {}
        public = keys._raw_public(mine)

        class Server(http.server.BaseHTTPRequestHandler):
            def do_POST(self):
                ask = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
                self.send_response(200)
                self.end_headers()
                self.wfile.write(json.dumps({"ok": first.setdefault(ask["key"], ask["pc"]) == ask["pc"], "why": "other"}).encode())

            def log_message(self, *_):
                pass
        server = http.server.HTTPServer(("127.0.0.1", 0), Server)
        threading.Thread(target=server.serve_forever, daemon=True).start()
        at, key = f"http://127.0.0.1:{server.server_port}", keys.make(mine, 0)
        with tempfile.TemporaryDirectory() as folder, mock.patch.object(keys, "DATA", Path(folder)), mock.patch.object(keys, "owner", lambda: None):
            with mock.patch.object(keys, "pc", lambda: "AAAA-AAAA"):
                (Path(folder) / "key.txt").write_text(key)  # saved, but never bound
                self.assertFalse(keys.allowed(public))
                self.assertIn("nicht erreichbar", keys.redeem(key, public, "http://127.0.0.1:9"))
                self.assertEqual(keys.redeem(f"{key[:40]}\n{key[40:]}", public, at), "")
                self.assertTrue(keys.allowed(public))
                self.assertEqual(keys.redeem(key, public, at), "")  # again on the same PC
            with mock.patch.object(keys, "pc", lambda: "BBBB-BBBB"):
                self.assertFalse(keys.allowed(public))  # the copied folder
                self.assertIn("anderen PC", keys.redeem(key, public, at))
        server.shutdown()
        server.server_close()

    def test_nobody_else_is_owner(self):
        with tempfile.TemporaryDirectory() as folder:
            self.assertIsNone(keys.owner(Path(folder)))
            (Path(folder) / "owner.key").write_text(keys.Ed25519PrivateKey.generate().private_bytes_raw().hex())
            self.assertIsNone(keys.owner(Path(folder)))


class OnlyOne(unittest.TestCase):
    def test_the_second_start_gives_way(self):
        self.assertTrue(hunter.first_one("HunterTest"))
        self.assertFalse(hunter.first_one("HunterTest"))


class Bestiary(unittest.TestCase):
    """tests/bestiary.png: the real menu at 1080p, page "All", everything on it caught."""

    def screen(self, w=1920, h=1080, scale=1.0):
        menu = QImage(str(ROOT / "tests" / "bestiary.png"))
        menu = menu.scaled(int(menu.width() * scale), int(menu.height() * scale), Qt.IgnoreAspectRatio, Qt.SmoothTransformation)
        img = QImage(w, h, QImage.Format_RGB32)
        img.fill(QColor(70, 110, 160))
        p = QPainter(img)
        p.drawImage((w - menu.width()) // 2, (h - menu.height()) // 2, menu)
        p.end()
        scan._window = None
        return img

    def test_real_menu(self):
        page = read(self.screen())
        self.assertEqual((page.kind, page.region, page.percent), ("fish", "All", 95.6))
        self.assertLessEqual({"Regionless", "Ancient Isle", "Ancient Archives", "Astral Observatory"}, {s[0] for s in page.sidebar})
        x, y = page.tabs["rod"]
        self.assertTrue(1220 < x < 1290 and 295 < y < 325, (x, y))

    def test_sizes(self):
        for w, h, scale in ((1920, 1080, 1.0), (2560, 1440, 1.33), (3840, 2160, 2.0)):
            self.assertGreaterEqual(len(read(self.screen(w, h, scale)).places), 10, (w, h))

    def test_region_pages(self):
        for file, region, percent, names in (("moosewood", "Moosewood", 100, {"Anchovy", "Trout"}),
                                             ("frozen_furnace", "Frozen Furnace", 72.7, {"Kokanee Salmon", "Dry Ice"}),
                                             ("drylands", "Drylands", 73.9, {"Ancient Coelacanth", "Terrosunder Skull"})):
            scan._window = None
            page = read(QImage(str(ROOT / "tests" / f"{file}.jpg")))
            self.assertEqual(page.region, region)
            self.assertLess(abs(page.percent - percent), 0.95)
            self.assertLessEqual(names, set(page.places))

    def page(self, file):
        scan._window = None
        return read(QImage(str(ROOT / "tests" / f"{file}.jpg")))

    def test_hole_in_the_region_list(self):  # there the first look misses Drylands
        self.assertIn("Drylands", {s[0] for s in self.page("no_drylands").sidebar})

    def test_rod_in_hand(self):
        img = QImage(1920, 1080, QImage.Format_RGB32)
        img.fill(QColor(40, 60, 90))
        p = QPainter(img)
        p.drawImage(640, 1000, QImage(str(ROOT / "tests" / "hotbar.png")))
        p.end()
        scan._slots = 9
        rods = [n for r in NAMES["rod"].values() for n in r]
        self.assertEqual(POOL.submit(scan.rod_in_hand, img, rods).result(), "Fabulous Rod")
        rods.remove("Fabulous Rod")  # the slot carries the name of a skin
        self.assertEqual(POOL.submit(scan.rod_in_hand, img, rods, {"Fabulous Rod": "Masterline Rod"}).result(), "Masterline Rod")

    def test_tiny_names(self):
        found = set(self.page("ocean").places) | set(self.page("ocean2").places)
        self.assertIn("Great Hammerhead Shark", found)
        self.assertEqual(found & {"Megamouth Shark", "Fin Whale", "Humpback Whale", "Sei Whale"}, set())  # the "???" ones

    def test_gift_icon(self):
        for file in ("skycrest", "skycrest2"):
            self.assertEqual(self.page(file).gifts, {"Pineapple Pufferfish"})
        self.assertEqual(self.page("the_deep").gifts | self.page("rods").gifts | self.page("moosewood").gifts, set())

    def test_rods_in_dark_or_tiny_letters(self):
        page = self.page("rods_dark")
        first, second = set(page.places) | page.guessed, set(self.page("rods_dark2").places)
        self.assertLessEqual({"Olympian Godbreaker", "Plaguereaver", "Precision Rod", "Random Rod"}, first)
        self.assertEqual(second, {"Summit Rod", "Sunken Rod", "Sweet-Stinger", "Tempest Rod", "Thalassar's Ruin", "The Boom Ball",
                                  "The Lost Rod", "Toxic Spire Rod", "Toxinburst Rod"})

    def test_the_deep_is_not_the_depths(self):
        page = self.page("the_deep")
        self.assertEqual(page.region, "The Deep")
        self.assertIn(page.percent, (None, 85.5))
        self.assertNotIn("The Depths", {s[0] for s in page.sidebar})
        self.assertEqual(self.page("rods").kind, "rod")

    def test_search_left_in_the_menu(self):
        img = self.screen()
        p = QPainter(img)
        p.fillRect(QRect(700, 340, 440, 30), QColor(12, 12, 14))
        p.setPen(QColor(230, 230, 230))
        p.setFont(QFont("Segoe UI", 12))
        p.drawText(708, 361, "cod")
        p.end()
        page = read(img)
        self.assertEqual(page.kind, "search")
        (x, y), (x2, y2) = page.tabs["side"], page.tabs["grid"]  # fields at 464-672 and 692-1165, shifted by the test screen
        self.assertTrue(470 < x < 660 and 700 < x2 < 1100 and 340 < y < 372 and y == y2, page.tabs)

    def test_misread_regions(self):
        regions = {scan.key(r): r for r in NAMES["fish"]}
        for text, want in (("Crand Reee", "Grand Reef"), ("erjlands", "Drylands"), ("Mariana's Veil", None), ("The Deep", "The Deep"), ("The Depths", "The Depths"), ("*ken Depths", "Sunken Depths"),
                           ("Moosewood Island", "Moosewood"), ("Northern Expedition", None), ("Atlantis", None)):
            self.assertEqual(scan.place(text, regions), want, text)

    def test_exact_spot(self):
        angel = next(i for i in DATA["items"] if i["name"] == "Sea Angel")
        self.assertEqual(hunter.spots(angel), "Everturn Forest - Astral Cavern")

    def test_percentage(self):
        for text, want in (("9S.6Y Completed", 95.6), ("95.68 Completed", 95.6), ("100% Completed", 100), ("1008 Completed", 100),
                           ("87.5% Completed", 87.5), ("9'+.7% Completed", 94.7), ("0% Completed", 0)):
            self.assertEqual(scan.percentage(text), want, text)

    def test_no_bestiary(self):
        img = QImage(800, 600, QImage.Format_RGB32)
        img.fill(0)
        self.assertIsNone(read(img))


class Catch(unittest.TestCase):
    def test_real_misreadings(self):  # rows as Windows read them from recordings of the game
        for row, want in (
            ("Yoo)ust caoght a Chilled Iceoerg Isopod at I 7kg! (2.900/0)", ("Chilled", "Iceberg Isopod")),
            ("Yoo)ust caught a Negative Poiar Prowler at 1,189.9kg!", ("Negative", "Polar Prowler")),
            ("YOU just caoght a Sparkling Chillf10 Chmaera at 2,337.3 kg!", ("Sparkling", "Chillfin Chimaera")),
            ("You)ust caught a Celestiaf Pe\ufffdarl Danio at O.lkg!", ("", "Celestial Pearl Danio")),
            ("Youjust caught a Chilled Fr,ostsc\ufffdle Fangtooth at 3 Skg!", ("Chilled", "Frostscale Fangtooth")),
            ("just caoght a Chilled \ufffdBiefangtooth at kg! (1.530/0)", None),
            ("Yoo)ust caoght a Chilled Fr;ostsi\ufffdl\ufffd Fangtooth 3.S at kg!", None),
            ("you)ust caoght a Fa \ufffdt{oth at 3fokg! (j.53%)", None),
            ("Your hook still has the Luminous Larva on it...", None),
        ):
            self.assertEqual(scan.parse_catch(row, FISH, MUT), want, row)


class FakeGame:
    """A Bestiary of 3 regions, 8 fish each (4 visible at a time), driven by the same clicks and wheel turns."""

    def __init__(self, items):
        by = {}
        for i in items:
            if i["kind"] == "fish" and i["required"]:
                by.setdefault(i["location"], []).append(i["name"])
        self.fish = {r: by[r] for r in ("Moosewood", "Blue Moon", "Calm Zone")}
        self.open, self.kind, self.region, self.top, self.over = False, "fish", "Moosewood", 0, "grid"
        self.dead, self.all = 1, False
        self.typed = True  # "cod" is still in the search field
        self.scrolled, self.side = set(), 1  # the list of regions starts scrolled down: Moosewood is out of sight

    def focus(self):
        return True

    def press_h(self):
        self.open = True

    def clear_field(self, x, y):
        self.typed = self.typed and x < 200

    def move(self, x, y):
        self.over = "side" if x < 100 else "grid"

    def click(self, x, y):
        self.move(x, y)
        if x > 900:
            self.all, self.kind, self.top = False, ("fish" if x < 950 else "rod"), 0
        elif y < 10:
            self.all = True
        elif y > 10 and self.dead:  # the first click on a region does nothing
            self.dead -= 1
        elif y > 10:
            self.all, self.region, self.top = False, list(self.fish)[int(y // 100) - 1 + self.side], 0

    def wheel(self, n):
        if self.over == "side":
            self.side = max(0, min(self.side - n, 1))
        if self.over == "grid" and self.kind == "fish":
            self.scrolled.add(self.region)
        if self.over == "grid":
            self.top = max(0, min(self.top - n, len(self.fish[self.region]) - 4))

    def page(self, missing):
        if not self.open:
            return None
        if self.typed:
            return scan.Page("search", {}, set(), None, None, [], {"side": (100, 5), "grid": (500, 5)}, None, None, 0)
        names = self.fish[self.region]
        shown = names[self.top:self.top + 4] if self.kind == "fish" else ["Carbon Rod"]
        have = 100 * sum(n not in missing for n in names) / len(names)
        return scan.Page(self.kind, {n: 100 * k for k, n in enumerate(shown) if n not in missing},
                         set(), "All" if self.all else self.region if self.kind == "fish" else "Moosewood",
                         (95.6 if self.kind == "fish" else 40.0) if self.all else have if self.kind == "fish" else 12.5,
                         [("All", 50, 5)] + [(r, 50, 100 * (k + 1)) for k, r in enumerate(list(self.fish)[self.side:self.side + 2])],
                         {"fish": (920, 5), "rod": (980, 5), "all": (50, 5)}, (50, 200), (500, 200), 400)


class AutoCheck(unittest.TestCase):
    def test_reads_everything_and_agrees_with_the_game(self):
        game = FakeGame(DATA["items"])
        everything = [n for names in game.fish.values() for n in names]
        missing, state = {everything[2], everything[-1]}, {}  # Moosewood and Calm Zone; Blue Moon is at 100 %
        check = Check(game, DATA["items"], lambda i: state.get(i["name"]), lambda i, caught: state.update({i["name"]: caught}),
                      lambda kind, percent: totals.update({kind: percent}))
        totals = {}
        walk, page, looks = check.steps(), None, 0
        with self.assertRaises(StopIteration):
            for _ in range(2000):
                walk.send(page)
                page = game.page(missing)
                looks += 1
                if page and looks % 3 == 0:  # as in the real menu: the line with region and percentage is not always readable
                    page = page._replace(region=None, percent=None)
                if page and page.kind != "search":
                    state.update(dict.fromkeys(page.places, True))
        self.assertEqual({n for n in everything if state.get(n) is False}, missing)
        self.assertIn("Drylands", check.hidden)  # has no page in this small Bestiary
        self.assertTrue(all(n in state for n in everything + ["Carbon Rod"]))
        self.assertEqual(totals, {"fish": 95.6, "rod": 40.0})
        self.assertEqual(game.scrolled, {"Moosewood", "Calm Zone"})
        fish = [r for r in check.report if r["kind"] == "fish"]
        self.assertEqual((sorted({r["region"] for r in fish}), all(r["sure"] for r in fish)), (["Blue Moon", "Calm Zone", "Moosewood"], True))

    def test_a_second_check_trusts_only_what_it_reads(self):
        """What is stored may be wrong: Moosewood says another fish is missing than really is, Blue Moon that all are there."""
        game = FakeGame(DATA["items"])
        everything = [n for names in game.fish.values() for n in names]
        moose, moon, calm = game.fish["Moosewood"], game.fish["Blue Moon"], game.fish["Calm Zone"]
        missing = {moose[0], moon[-1], calm[0]}
        state = {n: True for n in everything if n not in (moose[-1], calm[0])}
        check = Check(game, DATA["items"], lambda i: state.get(i["name"]), lambda i, c: state.update({i["name"]: c}))
        walk, page, opened = check.steps(), None, set()
        with self.assertRaises(StopIteration):
            for _ in range(2000):
                walk.send(page)
                page = game.page(missing)
                if page and page.kind != "search":
                    state.update(dict.fromkeys(page.places, True))
                    opened |= {page.region} if page.kind == "fish" else set()
        self.assertEqual(opened - {"All"}, {"Moosewood", "Blue Moon", "Calm Zone"})  # none is left out
        self.assertIs(state[moose[-1]], True)  # found, although the percentage already fitted before
        self.assertEqual(game.scrolled, {"Moosewood", "Blue Moon", "Calm Zone"})


class Chest(unittest.TestCase):
    def test_announcement(self):
        for text, want in (("A Sunken Chest has been spotted near Roslit Bay!", "Roslit Bay"), ("Sonken Treasure at Moosewood", "Moosewood"),
                           ("A Sonken (hest has spawned near Mushgrove Swarnp", "Mushgrove Swamp"), ("Sunken Chests have appeared", ""),
                           ("A Sei Whale is skimming the surface...", None), ("caught in the Sunken Depths near Moosewood", None)):
            self.assertEqual(scan.chest_in(text, hunter.CHESTS), want, text)

    def test_alert(self):
        w = hunter.Main(hunter.Store(Path(tempfile.mkdtemp())))
        w.live.stop()
        w.chest = {"at": 0, "place": ""}
        w.on_chest("Roslit Bay")
        self.assertIn("Roslit Bay", w.overlay.alert.text())
        self.assertIn("-1179, 130, 565", w.overlay.alert.text())
        w.chest["at"] -= 4200 - 100
        w.show_chest()
        self.assertIn("Nächste", w.overlay.alert.text())
        w.store.state.update({"rod:Dead Man's Rod": True, "rod:Auric Rod": True})
        w.show_chest()
        self.assertEqual(w.overlay.alert.text(), "")


class Way(unittest.TestCase):
    def test_reading_the_gps(self):
        img = QImage(1920, 1080, QImage.Format_RGB32)
        img.fill(QColor(60, 90, 70))
        p = QPainter(img)
        p.drawImage(820, 960, QImage(str(ROOT / "tests" / "gps.png")))  # the wiki's picture of it
        p.end()
        self.assertEqual(POOL.submit(scan.position, img).result(), (2958.6, 4267.6, 3042.7))
        line = QImage(str(ROOT / "tests" / "gps.png")).convertToFormat(QImage.Format_ARGB32)
        for y in range(line.height()):  # only its letters, in front of the sea and beside a fish's name
            for x in range(line.width()):
                line.setPixelColor(x, y, QColor(255, 255, 255, max(0, min(255, (line.pixelColor(x, y).value() - 60) * 255 // 170))))
        img.fill(QColor(85, 115, 190))
        p = QPainter(img)
        p.drawImage(0, 0, QImage(str(ROOT / "tests" / "ocean.jpg")))
        p.drawImage(820, 960, line)
        p.end()
        self.assertEqual(POOL.submit(scan.position, img).result(), (2958.6, 4267.6, 3042.7))
        for text, want in (("XYZ: -1179.0, 130.2, 565.4 | 12.0 s/s", (-1179.0, 130.2, 565.4)), ("XYZ: —36.5, 13O.1, —l2.0 | 0", (-36.5, 130.1, -12.0)),
                           ("xyz: 165.3, 8e.4, -O.5 | 18.4 s/s", (165.3, 80.4, -0.5)),
                           ("2958.6, 4267.6, 3042.7 | 00.0 s/s", (2958.6, 4267.6, 3042.7)), ("XYZ: 2958.6, 4267.6, 00.0 s/s", None), ("Current Bait: Worm", None), ("515,761,469 C$ 2.15.2.0", None)):
            self.assertEqual(scan.position_in(text), want)

    def test_arrow(self):
        w = hunter.Main(hunter.Store(Path(tempfile.mkdtemp())))
        w.live.stop()
        w.chest = {"at": 0, "place": ""}
        w.on_chest("Roslit Bay")
        w.on_position((-1179, 130, 1565))
        self.assertIsNone(w.overlay.arrow.turn)
        w.on_position((-1179, 130, 1465))  # going north, the nearest spot lies straight ahead
        self.assertAlmostEqual(w.overlay.arrow.turn, 0)
        self.assertEqual(w.overlay.arrow.line, "900 Studs nach Norden")
        w.on_position((-1079, 130, 1465))  # turned east: now it is to the left
        self.assertLess(w.overlay.arrow.turn % 360 - 360, -85)
        w.on_position((-1179, 130, 566))
        self.assertEqual(w.overlay.arrow.line, "Du bist da")
        w.on_position((-1179, 130, 560))  # looked there: on to the next one
        self.assertIn("Studs", w.overlay.arrow.line)
        for z in (1500, 2500, 3000):
            w.on_position((-1179, 130, z))
        w.on_received()  # bait from fishing, far away from any chest
        self.assertIn("Sunken Chest", w.overlay.alert.text())
        w.here = (-1179, 130, 570)
        w.on_received()
        self.assertEqual(w.overlay.alert.text(), "")
        self.assertFalse(w.overlay.arrow.isHidden())  # it says so when it has nowhere to point
        self.assertIsNone(w.overlay.arrow.turn)
        for _ in range(5):
            w.on_position(None)
        self.assertTrue(w.overlay.arrow.isHidden())


class Colours(unittest.TestCase):
    def test_as_in_the_wiki(self):
        hunter.T.update(hunter.THEMES["Schwarz"])
        hunter.Store(Path(tempfile.mkdtemp()))
        self.assertIn("#9425d9", hunter.tinted_mutations("Noxious"))
        both = hunter.tinted_mutations("Shiny Chilled")
        self.assertIn("#ace8e8", both)
        self.assertIn("Shiny", both)
        gradient = next(n for n, c in DATA["colours"].items() if len(c) > 1)
        self.assertGreater(hunter.tinted_mutations(gradient).count("<span"), 2)
        hunter.T.update(hunter.THEMES["Masterline"])
        self.assertNotIn("#ace8e8", hunter.tinted_mutations("Chilled"))  # too pale for a light ground
        hunter.T.update(hunter.THEMES["Schwarz"])


class Items(unittest.TestCase):
    def test_counter(self):
        w = hunter.Main(hunter.Store(Path(tempfile.mkdtemp())))
        w.live.stop()
        rod = w.rods["Riptide Rod"]
        item, total = next((x, n) for x, n in hunter.parts(rod) if x == "Atlantean Driftwood")
        w.store.set(rod, False)
        w.kind.setCurrentIndex(1)
        w.select(w.rows.index(rod))
        w.count_item("+" + item)
        self.assertIn(f"1/{total}", w.overlay.body.text())
        w.on_caught([("Atlantean", "Driftwood")])  # a caught one counts by itself
        self.assertEqual(w.store.have(rod, item), 2)
        self.assertIn(f"Atlantean Driftwood für Riptide Rod: 2/{total}", w.overlay.catch.text())
        w.on_caught([("Chilled", "Driftwood")])  # the wrong mutation does not
        self.assertEqual(w.store.have(rod, item), 2)
        for _ in range(9):
            w.count_item("+" + item)
        self.assertEqual(w.store.have(rod, item), total)
        w.count_item("−" + item)
        self.assertEqual(w.store.have(rod, item), total - 1)

    def test_relics_of_the_exalted_one(self):
        w = hunter.Main(hunter.Store(Path(tempfile.mkdtemp())))
        w.live.stop()
        rod = w.rods["Rod Of The Exalted One"]
        self.assertEqual(len(hunter.parts(rod)), 7)
        w.store.set(rod, False)
        w.kind.setCurrentIndex(1)
        w.select(w.rows.index(rod))
        self.assertIn("Trident Rod, 30 % (fehlt dir noch)", w.overlay.body.text())
        w.store.set(w.rods["Dead Man's Rod"], True)  # the weaker one, but yours
        w.on_select()
        self.assertIn("Dead Man's Rod, 20 %", w.overlay.body.text())
        self.assertNotIn("Vineweaver", hunter.way_to(w.rods["Vineweaver Rod"], "Vined Driftwood"))  # not from itself
        w.on_caught([("Hexed", "Enchant Relic")])
        w.on_caught([("Mythical", "Enchant Relic")])  # no pedestal for that one
        self.assertEqual([w.store.have(rod, x) for x, _ in hunter.parts(rod)], [1, 0, 0, 0, 0, 0, 0])
        self.assertEqual(hunter.spot_of(" ".join(rod["how"])), (2730, 130, -825))
        for item, _ in hunter.parts(rod)[1:]:
            w.count_item("+" + item)
        self.assertIn("Hab sie, weiter", w.overlay.body.text())


class Update(unittest.TestCase):
    def test_from_check_to_helper(self):
        import hashlib
        import zipfile
        import updater
        web, started, steps = Path(tempfile.mkdtemp()), [], []
        with zipfile.ZipFile(web / "a.zip", "w") as z:
            z.writestr("MasterlineHunter.exe", b"new")
        entry = {"version": "0.2.0-beta", "file": "a.zip", "sha256": hashlib.sha256((web / "a.zip").read_bytes()).hexdigest()}
        (web / "version.json").write_text(json.dumps(entry))
        old_url, old_popen = updater.DIST_URL, updater.subprocess.Popen
        updater.DIST_URL, updater.subprocess.Popen = web.as_uri() + "/", lambda *a, **k: started.append(a[0][-1])
        try:
            self.assertIsNone(updater.check("0.2.0-beta"))
            self.assertIsNone(updater.check("0.2.0"))  # a finished version beats its beta
            updater.install(updater.check("0.1.0-beta"), steps.append, "C:/O'Brien/App")
            self.assertEqual(steps[-1], 100)
            script = Path(started[0]).read_text("utf-8-sig")
            self.assertIn("O''Brien", script)
            with self.assertRaises(ValueError):  # damaged download: nothing is started
                updater.install({**entry, "sha256": "0" * 64}, steps.append, "C:/App")
            self.assertEqual(len(started), 1)
            updater.DIST_URL = (web / "missing").as_uri() + "/"
            self.assertIsNone(updater.check("0.1.0"))
        finally:
            updater.DIST_URL, updater.subprocess.Popen = old_url, old_popen


class NewRod(unittest.TestCase):
    def test_messages(self):
        rods = [n for r in NAMES["rod"].values() for n in r]
        for rows, want in ((["You obtained the Voyager Rod!"], "Voyager Rod"), (["New Rod", "Voyager Rod"], "Voyager Rod"),
                           (["Successfully crafted", "Riptlde Rod"], "Riptide Rod"), (["Purchase Voyager Rod for 5,000C$?"], None),
                           (["Voyager Rod"], None), (["You just caught a Void Wood at 5.2kg!"], None), (["Craft", "Voyager Rod", "Received x4 Maggot!"], None),
                           (["You have unlocked the Duskwire!"], "Duskwire"), (["Unlocked", "Voyager Rod", "You just caught a Void Wood at 5.2kg!"], "Voyager Rod"),
                           (["ROD UNLOCKED!", "", "Voyager Rod"], "Voyager Rod"), (["Unlocked at Level 80", "Voyager Rod"], None), (["Duskwire"], None)):
            self.assertEqual(scan.new_rod_in(rows, rods), want, rows)

    def test_made(self):
        w = hunter.Main(hunter.Store(Path(tempfile.mkdtemp())))
        w.live.stop()
        rod = w.rods["Voyager Rod"]
        w.store.set(rod, False)
        w.kind.setCurrentIndex(1)
        w.select(w.rows.index(rod))
        self.assertNotIn("Gecraftet", w.overlay.body.text())
        for item, total in hunter.parts(rod):
            for _ in range(total):
                w.count_item("+" + item)
        self.assertIn("Gecraftet", w.overlay.body.text())
        w.count_item("made")
        self.assertTrue(w.store.get(rod))

    def test_signs_are_no_fish(self):
        self.assertEqual(scan.best("- !", {scan.key("🦑"): "🦑"}, 0.8), (0, None))


class SameFishTwice(unittest.TestCase):
    def test_told_apart_by_weight(self):
        w = hunter.Main(hunter.Store(Path(tempfile.mkdtemp())))
        w.live.stop()
        rod = w.rods["Voyager Rod"]  # needs 3 Void Wood
        have = lambda: w.store.have(rod, "Void Wood")
        for kg in ("52", "", "52", "52"):  # one message, read four times
            w.on_caught([("", "Void Wood", kg)])
        self.assertEqual(have(), 1)
        for kg in ("61", "61", "61"):  # the next one right after it
            w.on_caught([("", "Void Wood", "52"), ("", "Void Wood", kg)])
        self.assertEqual(have(), 2)
        w.on_caught([("", "Void Wood", "87")])  # a single odd reading changes nothing
        self.assertEqual(have(), 2)

    def test_weight(self):
        for row, want in (("You just caught a Polar Prowler at 1,189.9kg! (0.24%)", "11899"), ("caught a Void Wood at S.2k9!", "52"),
                          ("Yoo)ust caoght a Chilled Fangtooth", "")):
            self.assertEqual(scan.weight(row), want)


class Percent(unittest.TestCase):
    def test_the_game_decides(self):
        w = hunter.Main(hunter.Store(Path(tempfile.mkdtemp())))
        w.live.stop()
        w.on_total("fish", 95.6)
        self.assertEqual(w.share.text(), "95,6 %")
        w.store.state["base:fish"] = 0
        w.store.set(next(i for i in w.store.items if i["name"] == "Carp"), True)
        w.refresh()
        self.assertEqual(w.share.text(), "95,7 %")  # one more of 978


class Motion(unittest.TestCase):
    def test_switch(self):
        w = hunter.Main(hunter.Store(Path(tempfile.mkdtemp())))
        w.live.stop()
        w.motion.setChecked(True)
        w.motion.setChecked(False)
        w.bar.show()
        w.bar.set(0.5)
        self.assertEqual(w.bar.shown, 0.5)  # no animation: there at once
        self.assertFalse(json.loads((hunter.DATA / "settings.json").read_text())["motion"])
        w.motion.setChecked(True)
        w.bar.tick()
        self.assertFalse(w.bar.grab().isNull())


class Gifts(unittest.TestCase):
    def test_owned_but_not_in_the_percentage(self):  # Scoria Reach as in the game: 14 named, 2 of them gifts, 57.1 %
        items = [i for i in DATA["items"] if i["kind"] == "fish" and i["required"] and i["location"] == "Scoria Reach"]
        have = {i["name"] for i in items[:14]}
        check = Check(None, DATA["items"], lambda i: i["name"] in have or None, lambda i, caught: None)
        check.percents = {57.1}
        page = scan.Page("fish", {}, set(), "Scoria Reach", 57.1, [], {}, None, None, 0)
        self.assertFalse(check.agrees(page))
        check.gifts = {i["name"] for i in items[:2]}
        self.assertTrue(check.agrees(page))


class OnlyRods(unittest.TestCase):
    def test_stops_after_the_rods(self):
        game, state = FakeGame(DATA["items"]), {}
        check = Check(game, DATA["items"], lambda i: state.get(i["name"]), lambda i, caught: state.update({i["name"]: caught}), only_rods=True)
        walk, page = check.steps(), None
        with self.assertRaises(StopIteration):
            for _ in range(500):
                walk.send(page)
                page = game.page(set())
                if page:
                    state.update(dict.fromkeys(page.places, True))
        self.assertEqual([r["kind"] for r in check.report], ["rod"])
        self.assertEqual((state["Carbon Rod"], state["Cryolash"]), (True, False))
        self.assertFalse(check.hidden)

    def owned(self, have, guessed=(), percent=None):
        """Which rods the check says a player has, on a page of four columns where everything else is "???"."""
        rods = sorted((i["name"] for i in DATA["items"] if i["kind"] == "rod" and i["required"]), key=str.lower)
        percent, state = 100 * len(have) / len(rods) if percent is None else percent, {}

        class Game:
            top, focus = 0, lambda self: True
            move = click = press_h = clear_field = lambda self, *_: None

            def wheel(self, n):
                self.top = max(0, min(self.top - 80 * n, 116 * -(-len(rods) // 4) - 400))
        game = Game()
        check = Check(game, DATA["items"], lambda i: state.get(i["name"]), lambda i, c: state.update({i["name"]: c}), only_rods=True)
        walk, page = check.steps(), None
        with self.assertRaises(StopIteration):
            for _ in range(500):
                walk.send(page)
                spots = {n: 116 * (k // 4) + 100 - game.top for k, n in enumerate(rods) if n in have}
                places = {n: y for n, y in spots.items() if 0 < y < 400}
                page = scan.Page("rod", places, set(), "All", percent, [], {k: (0, 0) for k in ("all", "rod", "fish")}, (0, 0), (0, 0), 400, set(guessed))
                state.update(dict.fromkeys(places, True))
                check.guessed |= page.guessed
        return {n for n, c in state.items() if c}, rods

    def test_many_unknown_ones_in_a_row_are_not_the_end(self):
        _, rods = self.owned(set())
        for have in ({rods[0], rods[1], rods[-1]}, {rods[-1]}, {rods[70]}, set(rods), set()):
            self.assertEqual(self.owned(have)[0], have)

    def test_guessed_rods_need_room_in_the_percentage(self):
        _, rods = self.owned(set())
        self.assertEqual(self.owned({rods[0]}, rods[1:])[0], {rods[0]})
        self.assertEqual(self.owned(set(rods[2:]), rods[:1], 100 * 145 / len(rods))[0], set(rods[2:]) | {rods[0]})


class App(unittest.TestCase):
    def test_flow(self):
        store = hunter.Store(Path(tempfile.mkdtemp()))
        w = hunter.Main(store)
        w.live.stop()
        store.merge("fish", ["Trout"])
        for i in store.items:
            if i["name"] in ("Carp", "Pike"):
                store.set(i, False)
        w.refresh()
        self.assertEqual({i["name"] for i in w.rows}, {"Carp", "Pike"})
        w.select(next(n for n, i in enumerate(w.rows) if i["name"] == "Carp"))
        w.on_caught([("Chilled", "Carp")])  # the one being hunted: ticked by itself, on to the next
        self.assertIn("Gesuchten Fisch gefangen", w.overlay.catch.text())
        self.assertEqual(w.current["name"], "Pike")
        self.assertTrue(store.state["fish:Carp"])
        self.assertIn("Chilled", w.overlay.catch.text())
        self.assertIn("Neu!", w.overlay.catch.text())
        w.on_caught([("Chilled", "Carp")])  # same message still on screen
        self.assertIn("Neu!", w.overlay.catch.text())
        self.assertEqual([i["name"] for i in w.rows], ["Pike"])
        w.tick()
        self.assertEqual(w.rows, [])
        self.assertEqual(hunter.Store(store.path.parent).state, store.state)
        w.on_rod("Scurvy Rod")
        self.assertIsNone(store.state.get("rod:Scurvy Rod"))  # seen once is not enough
        w.on_rod("Scurvy Rod")
        self.assertTrue(store.state["rod:Scurvy Rod"])
        self.assertIn("Scurvy Rod", w.overlay.catch.text())
        hard = {i["name"]: hunter.effort(i)[0] for i in store.items if i["kind"] == "rod" and i["obtainable"]}
        self.assertEqual([hard[n] for n in ("Carbon Rod", "Scurvy Rod", "Tranquility Rod", "Auric Rod", "Dead Man's Rod")], [0, 0, 3, 3, 3])
        rods = {i["name"]: i for i in store.items if i["kind"] == "rod"}
        plain, variant = rods["Bloomspire"], rods["Bloomspire: Twisted Toxins"]
        self.assertLess(hunter.effort(plain), hunter.effort(variant))  # first the plain rod
        self.assertIn("zuerst die normale <b>Bloomspire</b>", dict(hunter.facts(variant))["Variante"])
        self.assertNotIn("Variante", dict(hunter.facts(plain)))
        w.overlay.tabs[1].click()
        self.assertEqual(w.kind.currentData(), "rod")
        w.status.setCurrentIndex(1)
        self.assertGreater(len(w.rows), 100)
        self.assertTrue(all(i["obtainable"] for i in w.rows))


class German(unittest.TestCase):
    def test_wiki_texts(self):
        self.assertEqual(hunter.de("Purchasing 1,250,000 C$"), "Kaufen 1.250.000 C$")
        self.assertEqual(hunter.de("Fishing Rod, Crab Cage"), "Angel, Crab Cage")
        self.assertEqual(hunter.de("Autumn, Rain, Rainbow"), "Herbst, Regen, Rainbow")
        self.assertEqual(hunter.de("GPS: -1800, 98, 260"), "GPS: -1800, 98, 260")

    def test_mutation_colour_in_materials(self):
        store = hunter.Store(Path(tempfile.mkdtemp()))
        rod = next(i for i in store.items if i["name"] == "Vineweaver Rod")
        rows = hunter.needs_rows(rod, lambda i, item: 0)
        self.assertRegex(rows, r"<b><span style='color:#\w+'>Vined</span> Driftwood</b>")
        self.assertIn("<b>Vine Line</b>", rows)

    def test_more_about_fish(self):
        store = hunter.Store(Path(tempfile.mkdtemp()))
        fish = {i["name"]: i for i in store.items if i["kind"] == "fish"}
        shown = dict(hunter.facts(fish["Blue Tang"]))
        self.assertEqual(shown["Tipp"], "Im Korallenriff von Roslit Bay.")
        self.assertIn("Carbon Crate (4,55 %)", dict(hunter.details(fish["Amberjack"]))["Auch aus"])
        mine = dict(hunter.facts(fish["Sea Mine"]))  # from 200 kg on, too heavy for the normal cage
        self.assertIn("Reinforced Crab Cage", mine["So geht's"])
        self.assertIn("<b>Magnet</b> als Köder", mine["So geht's"])
        self.assertIn("aus Bait Crate, 120 C$", mine["Lieblingsköder"])
        self.assertNotIn("Tipp", mine)
        self.assertIn("Normalen <b>Crab Cage</b>", dict(hunter.facts(fish["Mussel"]))["So geht's"])
        self.assertTrue(all(hunter.cage_steps(i) for i in fish.values() if i["required"] and "Crab Cage" in i["source"]))
        w = hunter.Main(store)
        w.live.stop()
        w.chest, w.current = {**w.chest, "done": True}, next(i for i in fish.values() if i["location"] == "Kraken Lair" and i["required"] and not i["gps"])
        w.here = (-3000, 130, 500)  # on the sea: to the way in; down there: to the lair itself
        self.assertEqual(w.target()[1], (-4300, -580, 1800))
        w.here = (-4295, -950, 1790)
        self.assertEqual(w.target()[1], (-4295, -991, 1792))


if __name__ == "__main__":
    unittest.main()
