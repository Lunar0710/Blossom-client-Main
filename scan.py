"""Reads one screenshot of the open Bestiary: which page it is and which entries have a name.

Caught entries show their name, missing ones only a "?". So what a region has according to the wiki, minus the names
on its page, is what is missing; check.py does that sum and compares it with the percentage the game shows.
Only looks at pixels, with the text recognition built into Windows.
"""
import difflib
import re
from collections import namedtuple

from PySide6.QtCore import QRect, Qt
from PySide6.QtGui import QImage, QPainter
from winrt.windows.graphics.imaging import BitmapPixelFormat, SoftwareBitmap
from winrt.windows.media.ocr import OcrEngine
from winrt.windows.storage.streams import DataWriter

# kind "fish"/"rod" (or "search", see _searching); places {name: y} of the entries with a readable name; gifts: those of
# them with the gift icon, which the percentage leaves out; region and percent as the page shows them;
# sidebar [(text, x, y)]; tabs {kind: (x, y)}; side and grid: points over the two lists; height of the grid;
# guessed: rods known only by their place between two others, never sure on their own
Page = namedtuple("Page", "kind places gifts region percent sidebar tabs side grid height guessed", defaults=(frozenset(),))

_window = None  # where the Bestiary was last seen; reading only that part is faster and more exact


def ocr(img, k=0):
    """[(text, x, y, w, h)] per word group; words further apart than a space are separate groups."""
    k = k or 3 if img.width() < 900 else k or 2 if img.width() <= 2600 else 1
    big = img.scaled(img.width() * k, img.height() * k, Qt.IgnoreAspectRatio, Qt.SmoothTransformation)
    big = big.convertToFormat(QImage.Format_RGB32)
    writer = DataWriter()
    writer.write_bytes(bytes(big.constBits()))
    bitmap = SoftwareBitmap.create_copy_from_buffer(writer.detach_buffer(), BitmapPixelFormat.BGRA8, big.width(), big.height())
    engine = OcrEngine.try_create_from_user_profile_languages()
    if engine is None:
        raise RuntimeError("Windows-Texterkennung fehlt (Einstellungen > Zeit und Sprache > Sprache)")
    groups = []
    for line in engine.recognize_async(bitmap).get().lines:
        prev = None
        for word in line.words:
            r = word.bounding_rect
            x, y, w, h = r.x / k, r.y / k, r.width / k, r.height / k
            # Chat text shines through the menu; it must not become the beginning of a search field.
            if prev and x - (prev[1] + prev[3]) < 1.2 * max(h, prev[4]) and not key(word.text).startswith("search"):
                top = min(prev[2], y)
                prev[:] = [prev[0] + " " + word.text, prev[1], top, x + w - prev[1], max(prev[2] + prev[4], y + h) - top]
            else:
                prev = [word.text, x, y, w, h]
                groups.append(prev)
    return groups


def key(name):
    return re.sub(r"[^a-z0-9]", "", name.lower())


def padded(img, k):
    """Enlarged; the caller divides by k. Small pieces are read best at two to four times their size."""
    return img.scaled(img.width() * k, img.height() * k, Qt.IgnoreAspectRatio, Qt.SmoothTransformation)


_slots = 9  # how many slots the hotbar has; it is centred, so this decides where the first one is


def rod_in_hand(img, rods, skins={}):
    """The rod in the first hotbar slot, without its enchantments ("Starforged Spirit Fabulous Rod"), or None.
    skins: skin -> rod, in case the slot carries the name of the skin."""
    global _slots
    s = img.height() / 1080
    slot = img.copy(int(img.width() / 2 - _slots * 34.5 * s), int(1022 * s), int(68 * s), int(46 * s))
    lookup = {key(s): r for s, r in skins.items()} | {key(r): r for r in rods}
    for k in (3, 4):
        big = padded(slot, k)
        frame = QImage(big.width() + 120, big.height() + 120, QImage.Format_RGB32)
        frame.fill(0xFF000000)
        p = QPainter(frame)
        p.drawImage(60, 60, big)
        p.end()
        words = " ".join(g[0] for g in sorted(ocr(frame), key=lambda g: g[2])).split()
        tries = [best(" ".join(words[a:b]), lookup, 0.86) for a in range(len(words)) for b in range(a + 1, len(words) + 1)
                 if len(key(" ".join(words[a:b]))) > 6]
        top = max(tries, default=(0, None))
        if top[1]:
            return top[1]
    _slots = {9: 10, 10: 8, 8: 7, 7: 6, 6: 9}[_slots]
    return None


def pink(img, rect):
    """How much of a spot has the colour of the gift icon."""
    part = img.copy(rect).convertToFormat(QImage.Format_RGB888)
    raw, step = bytes(part.constBits()), part.bytesPerLine()
    dots = [raw[y * step + 3 * x:y * step + 3 * x + 3] for y in range(part.height()) for x in range(part.width())]
    return sum(r > 180 and g < 90 and 40 < b < 160 for r, g, b in dots) / max(1, len(dots))


def unclaimed(img, rect):
    """How much of a spot has the colour of the dot on rods whose reward was not collected; only owned ones have it."""
    part = img.copy(rect).convertToFormat(QImage.Format_RGB888)
    raw, step = bytes(part.constBits()), part.bytesPerLine()
    dots = [raw[y * step + 3 * x:y * step + 3 * x + 3] for y in range(part.height()) for x in range(part.width())]
    return sum(r > 200 and 70 < g < 150 and 70 < b < 150 for r, g, b in dots) / max(1, len(dots))


def contrast(img, rect):
    """How far the text on a spot stands out. The game shines through the menu: before a bright sky even "???" is bright."""
    return bright(img, rect) - bright(img, rect, 0.5)


def bright(img, rect, share=0.97):
    part = img.copy(rect).convertToFormat(QImage.Format_RGB888)
    raw, step = bytes(part.constBits()), part.bytesPerLine()
    dots = sorted(max(raw[y * step + 3 * x:y * step + 3 * x + 3]) for y in range(part.height()) for x in range(part.width()))
    return dots[int(len(dots) * share)] if dots else 0


def percentage(text):
    """"95.6%" is often read as "9S.6Y", "95.68" or "1008"."""
    text = text.replace("'+", "4").translate(str.maketrans("SsOolI*+,B&ß", "55001144.888"))
    m = re.match(r"[(\[|. ]*(\d{1,3})(?:\.(\d))?", text)  # another sign in front may be a lost digit: then rather nothing
    if not m:
        return None
    whole = int(m[1])
    if whole > 100:  # the % sign was taken for a digit
        whole //= 10
    return whole + int(m[2] or 0) / 10


def read(img, names):
    """names: {"fish": {region: [names]}, "rod": {region: [names]}}. Returns a Page, or None when no Bestiary is open."""
    global _window
    if _window:
        page = _read(img.copy(_window), names, _window.x(), _window.y())
        if page:
            return page
        _window = None
    groups = ocr(img)
    found = _anchors(groups)
    if not found:
        return _searching(groups)
    x, y, x2, unit, _ = found
    _window = QRect(int(x - 0.15 * unit), int(y - 0.35 * unit), int(4.5 * unit), int(2.35 * unit)).intersected(img.rect())
    return _read(img.copy(_window), names, _window.x(), _window.y())


def _searching(groups):
    """The menu is open but something is typed into a search field: a Page of kind "search" with both fields in its tabs."""
    last = next((g for g in groups if key(g[0]) == "companions"), None)
    first = next((g for g in groups if last and key(g[0]) == "fish" and abs(g[2] - last[2]) < last[4] and g[1] < last[1]), None)
    if not first:
        return None
    unit = 1.39 * (last[1] - first[1])  # as in _anchors: the distance between the two fields
    row = first[2] + 0.23 * unit
    return Page("search", {}, set(), None, None, [], {"side": (first[1] - 2.8 * unit, row), "grid": (first[1] - 1.8 * unit, row)}, None, None, 0)


def _anchors(groups):
    """The two search fields; everything in the window is placed and sized relative to them."""
    fields = [(g, best(g[0], {"searchlocations": "side", "searchfish": "fish", "searchrods": "rod"}, 0.75)[1]) for g in groups]
    side = next((g for g, what in fields if what == "side"), None)
    grid = next(((g, what) for g, what in fields if side and what in ("fish", "rod") and abs(g[2] - side[2]) < side[4]
                 and g[1] > side[1]), None)
    return (side[1], side[2], grid[0][1], grid[0][1] - side[1], grid[1]) if grid else None


def _read(img, names, dx, dy):
    groups = ocr(img)
    anchors = _anchors(groups)
    if not anchors:
        return None
    x, y, x2, unit, kind = anchors
    top, bottom, cell = y + 0.12 * unit, y + 1.77 * unit, 0.51 * unit
    # "72.7% Completed [Frozen Furnace]"; long names continue on a second line.
    line = " ".join(g[0] for g in sorted(groups, key=lambda g: (round(g[2] / (0.08 * unit)), g[1]))
                    if g[2] > y + 1.7 * unit and x2 - 0.1 * unit < g[1] < x2 + 0.78 * unit)
    line = re.search(r"(\S+)\s+[CG]omp\S*\s*[\[(]?\s*(.*?)[\])]*$", line)
    regions = {key(r): r for r in names[kind]}
    region = None
    if line:
        said = line[2]
        region = "All" if key(said) == "all" else place(said, regions)
    everything = {key(n): n for r in names[kind].values() for n in r}
    here = {key(n): n for n in names[kind].get(region, ())}
    if line and percentage(line[1]) != 100:  # something is missing here, so every name counts: look again at another size
        gx, gy, k = int(x2 - 0.06 * unit), int(top), 0.75
        part = img.copy(gx, gy, int(2.1 * unit), int(bottom - top))
        part = part.scaled(int(part.width() * k), int(part.height() * k), Qt.IgnoreAspectRatio, Qt.SmoothTransformation)
        groups = groups + [[g[0], gx + g[1] / k, gy + g[2] / k, g[3] / k, g[4] / k] for g in ocr(part)]
    places, gifts, columns = {}, set(), {}
    left = x2 - 0.04 * unit
    for text, gx, gy, w, _ in groups:
        column = (gx + w / 2 - left) / cell
        if not (0 < column < 4 and top < gy < bottom) or len(key(text)) < 3:
            continue
        # Long names are tiny and read badly, but among the few of this region the right one still stands out.
        name = best(text, everything, 0.84)[1] or best(text, here, 0.6)[1]
        if name:
            places.setdefault(name, gy)
            columns.setdefault(name, int(column))
            corner = QRect(int(left + (int(column) + 0.74) * cell), int(gy - 0.77 * cell), int(0.2 * cell), int(0.22 * cell))
            if corner.top() > top and pink(img, corner) > 0.12:
                gifts.add(name)
    guessed = set()
    if kind == "rod":
        more, guessed = _tiles(img, places, columns, sorted(everything.values(), key=str.lower), left, top, bottom, cell)
        places.update(more)
    elif line and percentage(line[1]) != 100:
        # The longest names are too tiny to read, but the page is sorted: an unreadable name between two known ones is the
        # entry the list has between them. "???" stands out little (by up to 50 of 255), real names a lot (by 100 and more).
        rows, order, cells = [], [n for n in dict.fromkeys(names[kind].get(region, ()))], {}
        for name, gy in sorted(places.items(), key=lambda p: p[1]):
            if not rows or gy - rows[-1] > cell / 2:
                rows.append(gy)
            cells[len(rows) - 1, columns[name]] = name
        for spot in range(1, 4 * len(rows) - 1):
            at, before, after = divmod(spot, 4), cells.get(divmod(spot - 1, 4)), cells.get(divmod(spot + 1, 4))
            if at in cells or before not in order or after not in order:
                continue
            between = order[order.index(before) + 1:order.index(after)]
            strip = QRect(int(left + (at[1] + 0.03) * cell), int(rows[at[0]]), int(0.86 * cell), int(0.17 * cell))
            if len(between) == 1 and contrast(img, strip) > 80:
                places[between[0]] = rows[at[0]]
    sidebar = [(place(g[0], regions) or g[0], dx + g[1] + g[3] / 2, dy + g[2] + g[4] / 2) for g in sorted(groups, key=lambda g: g[2])
               if g[1] + g[3] < x + 0.85 * unit and top < g[2] < y + 1.82 * unit and len(key(g[0])) > 2]
    # Now and then an entry is not read, or not understood. Look again, enlarged, wherever the list has such a hole.
    known = [s[2] - dy for s in sidebar if s[0] in names[kind]]
    ends = [top - 0.02 * unit] + [at + 0.075 * unit for at in known]
    starts = [at - 0.075 * unit for at in known] + [y + 1.86 * unit]
    for begin, end in zip(ends, starts):
        if end - begin > 0.1 * unit:
            strip = QRect(int(x - 0.03 * unit), int(begin), int(0.88 * unit), int(end - begin))
            for k in (2, 3):
                missed = [(place(g[0], regions), dx + strip.x() + g[1] / k + g[3] / k / 2, dy + strip.y() + g[2] / k + g[4] / k / 2)
                          for g in ocr(padded(img.copy(strip), k))]
                missed = [m for m in missed if m[0]]
                if missed:
                    sidebar += missed
                    break
    sidebar.sort(key=lambda s: s[2])
    spot = lambda fx, fy: (dx + x2 + fx * unit, dy + y + fy * unit)
    return Page(kind, places, gifts, region, percentage(line[1]) if line else None, sidebar,
                {"fish": spot(2.14, -0.17), "rod": spot(2.5, -0.17), "all": (dx + x + 0.4 * unit, dy + y + 0.2 * unit)}, (dx + x + 0.4 * unit, dy + y + unit), spot(1, 1), bottom - top, guessed)


def _tiles(img, places, columns, order, left, top, bottom, cell):
    """The rods the look at the whole page missed: {name: y} and the set of those only known by their place. Every tile is read on its own, enlarged and brightened,
    because names in dark colours or tiny letters are lost otherwise."""
    if not places:
        return {}, set()
    first = min(places.values())
    shifts = sorted((gy - first + cell / 2) % cell - cell / 2 for gy in places.values())
    row = first + shifts[len(shifts) // 2]
    row -= cell * int((row - top) / cell)
    tiles, lookup, new = [], {key(n): n for n in order}, {}
    while row < bottom - 0.15 * cell:
        for column in range(4):
            name = next((n for n, gy in places.items() if columns.get(n) == column and abs(gy - row) < 0.3 * cell), None)
            strip = QRect(int(left + column * cell), int(row - 0.05 * cell), int(0.99 * cell), int(0.26 * cell))
            light = bright(img, strip) if not name and row > top + 0.2 * cell else 0
            for k in (4, 3, 6) if light > 45 else ():  # "???" is nearly black
                name = best(" ".join(g[0] for g in sorted(ocr(_framed(img.copy(strip), k, light), 1), key=lambda g: g[1])), lookup, 0.75)[1]
                if name:
                    new[name] = row
                    break
            dot = QRect(int(left + (column + 0.1) * cell), int(row - 0.85 * cell), int(0.25 * cell), int(0.3 * cell))
            tiles.append((name, row, light > 45 and contrast(img, strip) > 80 or light and dot.top() > top and unclaimed(img, dot) > 0.03))
        row += cell
    # The page is sorted. Where as many tiles as rods lie between two names, a coloured one in between is known by its place.
    # Not in the lower part, where the game shows what was just caught.
    guessed = set()
    named = [(n, order.index(t[0])) for n, t in enumerate(tiles) if t[0]]
    for (a, i), (b, j) in zip(named, named[1:]):
        for n in range(a + 1, b) if b - a == j - i else ():
            if tiles[n][2] and tiles[n][1] < top + 0.7 * (bottom - top):
                guessed.add(order[i + n - a])
    return new, guessed - set(new)


def _framed(img, k, light):
    """Enlarged, as bright as if its text were white, with a black border: that is how single words are read best."""
    big = padded(img, k).convertToFormat(QImage.Format_RGB32)
    if light < 130:
        big = QImage(bytes(big.constBits()).translate(bytes(min(255, v * 230 // light) for v in range(256))),
                     big.width(), big.height(), big.bytesPerLine(), QImage.Format_RGB32).copy()
    frame = QImage(big.width() + 80, big.height() + 80, QImage.Format_RGB32)
    frame.fill(0xFF000000)
    p = QPainter(frame)
    p.drawImage(40, 40, big)
    p.end()
    return frame


def place(text, regions):
    """The wiki's name for a region as the game writes it ("Moosewood Island" is "Moosewood")."""
    k = key(text)
    return best(text, regions, 0.72)[1] or next((r for n, r in regions.items() if len(k) > 4 and (k.startswith(n) or n.startswith(k))), None)


def best(text, lookup, cutoff):
    if not key(text):  # only signs; there is a fish called "🦑" whose key is just as empty
        return 0, None
    hit = difflib.get_close_matches(key(text), lookup, n=1, cutoff=cutoff)
    return (difflib.SequenceMatcher(None, key(text), hit[0]).ratio(), lookup[hit[0]]) if hit else (0, None)


def parse_catch(row, fish, mutations):
    """"You just caught a Chilled Iceberg Isopod at 19.7kg!" -> ("Chilled", "Iceberg Isopod"), tolerant of misread letters.

    None when words before the fish make no sense: a half-read "Frostscale Fangtooth" must not count as a Fangtooth."""
    row = re.sub(r"[^\w\s'.:,!-]", "", row)
    m = re.search(r"c\w{0,3}\s?g?ht\s?an?\s*(.+)", row, flags=re.I)
    if not m:
        return None
    words = re.split(r"\sat\b|\s\d", m[1])[0].split()[:9]
    top = (0, None, 0)
    for i in range(len(words)):
        for j in range(i + 1, len(words) + 1):
            ratio, name = best(" ".join(words[i:j]), fish, 0.8)
            # "Fangtooth" may be what is left of "Frostscale Fangtooth": such names have to be read cleanly.
            if name and (ratio > 0.93 or not any(k != key(name) and k.endswith(key(name)) for k in fish)):
                top = max(top, (ratio + 0.03 * (j - i), name, i))
    if not top[1]:
        return None
    found, i = [], 0
    while i < top[2]:  # what stands before the fish are mutations, some of two words
        two, one = best(" ".join(words[i:i + 2]), mutations, 0.8), best(words[i], mutations, 0.8)
        if i + 2 <= top[2] and two[0] > one[0]:
            found.append(two[1])
            i += 2
        else:
            if not one[1]:
                return None
            found.append(one[1])
            i += 1
    return " ".join(found), top[1]


def weight(row):
    """The digits of "at 1,189.9kg" ("11899"), only for telling two catches of the same fish apart; "" if unreadable."""
    m = re.search(r"\bat\s*([\dOoIlSs+.,: ]{1,12}?)\s*k", row)
    return re.sub(r"\D", "", m[1].translate(str.maketrans("OoIlSs+", "0011554"))) if m else ""


_known_rows = {}
received = False  # whether the last catches() also saw a "Received x4 Maggot!" message, as chests give


def catches(img, fish, mutations):
    """The "You just caught a ..." messages on screen, newest last: [(mutation, fish, weight)]."""
    w, h = img.width(), img.height()
    area = img.copy(w // 5, h * 45 // 100, w * 3 // 5, h * 45 // 100)
    fish, mutations = {key(n): n for n in fish}, {key(n): n for n in mutations}
    global received
    received = False
    if white(img, 0.3, 0.55, 0.4, 0.35) < 500:  # without a message it is below 100, with one above 1400
        return []
    out = {}
    # The game's font reads differently at different sizes. Small is quick, so the larger looks are only for what it misses.
    smaller = lambda: ocr(area.scaled(area.width() * 3 // 4, area.height() * 3 // 4, Qt.IgnoreAspectRatio, Qt.SmoothTransformation))
    for groups, height in ((lambda: ocr(area, k=1), area.height()), (smaller, area.height() * 3 // 4), (lambda: ocr(area), area.height())):
        groups, open_rows = groups(), 0
        rows = []
        for g in sorted(groups, key=lambda g: g[2] + g[4] / 2):  # coloured words arrive as separate pieces
            mid = g[2] + g[4] / 2
            if rows and abs(rows[-1][0] - mid) < 0.5 * g[4]:
                rows[-1][1].append(g)
            else:
                rows.append((mid, [g]))
        for mid, row in rows:
            words = " ".join(g[0] for g in sorted(row, key=lambda g: g[1]))
            received = received or any(best(x, {"received": 1}, 0.8)[1] for x in words.split()[:2])
            if words not in _known_rows:  # a message stays for seconds and mostly reads the same again
                if len(_known_rows) > 300:
                    _known_rows.clear()
                _known_rows[words] = parse_catch(words, fish, mutations)
            hit = _known_rows[words]
            if not hit:
                open_rows += bool(re.search(r"c\w{0,3}\s?g?h[tl]|ght\s?a|\bjust\b|kg", words))
                continue
            line = next((y for y in out if abs(y - mid / height) < 0.025), mid / height)
            old = out.get(line, ("", "", ""))
            fuller = hit if len("".join(hit)) > len("".join(old[:2])) else old[:2]  # both looks read this line
            out[line] = (*fuller, old[2] or weight(words))
        if not open_rows:  # nothing (left) that looks like a catch
            break
    return [out[y] for y in sorted(out)]


GOT = ("obtained", "received", "purchased", "bought", "unlocked", "crafted", "acquired", "awarded", "rewarded", "claimed", "discovered", "discovery", "new")
NOT_YET = {"purchase", "obtain", "unlock", "craft", "claim", "buy", "requires", "need", "caught", "sell"}  # shops and hints


def new_rod_in(rows, rods):
    """A rod named in a message like "You obtained the Voyager Rod!"; a name alone (a shop, a hint) is not enough."""
    lookup, verbs = {key(r): r for r in rods}, {v: v for v in GOT}
    for n, row in enumerate(rows):
        near = " ".join(rows[max(0, n - 1):n + 2]).split()
        # "Unlocked" is what the game says for a new rod: then other words around it, or a name of one word, do not matter.
        around = " ".join(rows[max(0, n - 2):n + 3])
        unlocked = re.search(r"unl[o0]cked", around, flags=re.I) is not None
        if re.search(r"(not|be) unl[o0]cked|unl[o0]cked (at|by|after|when|with|from|\d)", around, flags=re.I):  # a hint, or a count
            continue
        if not unlocked and (any(key(x) in NOT_YET for x in near) or not any(best(x, verbs, 0.88)[1] for x in near)):
            continue
        words = row.split()
        top = max((best(" ".join(words[a:b]), lookup, 0.88) for a in range(len(words)) for b in range(a + (1 if unlocked else 2), min(len(words), a + 6) + 1)),
                  default=(0, None))
        if top[1]:
            return top[1]
    return None


def white(img, x, y, w, h):
    """How many (nearly) white pixels a part has, given in shares of the screen and counted as at 1080p. The game's messages
    are white, and counting takes a tenth of the time of reading."""
    iw, ih = img.width(), img.height()
    part = img.copy(int(x * iw), int(y * ih), int(w * iw), int(h * ih)).convertToFormat(QImage.Format_Grayscale8)
    return bytes(part.constBits()).translate(_WHITE).count(1) * (1080 / ih) ** 2


_WHITE = bytes(v >= 250 for v in range(256))


def screen_rows(img):
    """All text in the middle of the screen, line by line: where the game announces things. [] when there is none."""
    w, h = img.width(), img.height()
    if white(img, 0.2, 0.045, 0.6, 0.4) < 200 and white(img, 0.3, 0.55, 0.4, 0.35) < 200:  # a rod's name is coloured, only the rest is white
        return []
    rows = []
    for g in sorted(ocr(img.copy(w // 5, h // 40, w * 3 // 5, h * 7 // 8), k=1), key=lambda g: g[2] + g[4] / 2):
        mid = g[2] + g[4] / 2
        if rows and abs(rows[-1][0] - mid) < 0.5 * g[4]:
            rows[-1][1].append(g)
        else:
            rows.append((mid, [g]))
    return [" ".join(g[0] for g in sorted(row, key=lambda g: g[1])) for _, row in rows]


def chest_in(text, places):
    """The announcement of a Sunken Chest: its place, "" if that is unreadable, None without one."""
    words = text.split()
    at = next((n for n, x in enumerate(words) if best(x, {"sunken": 1}, 0.8)[1]), None)
    if at is None or not any(best(x, {"chest": 1, "chests": 1, "treasure": 1, "treasures": 1}, 0.75)[1] for x in words[at + 1:at + 4]):
        return None
    spots = {key(p): p for p in places}
    pairs = [" ".join(words[n:n + size]) for size in (2, 1) for n in range(at, len(words))]
    return next((found for found in (best(p, spots, 0.8)[1] for p in pairs) if found), "")


def position(img):
    """The player's (x, y, z) while the GPS item is in hand: "XYZ:  2958.6, 4267.6, 3042.7 | 00.0 s/s" above the hotbar.
    The sea and messages shine through behind it, so only what is white is read, then the picture as it is."""
    w, h = img.width(), img.height()
    part = img.copy(w * 3 // 10, h * 4 // 5, w * 2 // 5, h * 3 // 20)
    big = padded(part, 3).convertToFormat(QImage.Format_Grayscale8)
    for look in (_INK, _INK_FAINT, None):
        if look:
            clear = QImage(bytes(big.constBits()).translate(look), big.width(), big.height(), big.bytesPerLine(), QImage.Format_Grayscale8)
        rows = ocr(clear, k=1) if look else ocr(part)
        line = lambda g: g[2] + g[4] / 2
        for at in rows:  # everything on one height with it, left to right
            near = sorted((g for g in rows if abs(line(g) - line(at)) < 0.6 * max(g[4], at[4])), key=lambda g: g[1])
            found = position_in(" ".join(g[0] for g in near))
            if found:
                return found
        if look is not _INK and not any(re.search(r"\d ?[,.] ?\d|[xk][yv]z", g[0], flags=re.I) for g in rows):
            return None  # no numbers there: the GPS is not in hand, no need to look closer
    return None


_INK = bytes(255 - max(0, min(255, (v - 150) * 3)) for v in range(256))  # white becomes black ink on white paper
_INK_FAINT = bytes(255 - max(0, min(255, (v - 120) * 3)) for v in range(256))
_NUMBER = r"(-? ?[\doOlISseEB%]+ ?[.,] ?[\doOlISseEB])(?![\d.])"


def position_in(text):
    text = re.sub(r"[–—−~]", "-", text)
    three = r"[ ,;.]+".join([_NUMBER] * 3) + r"(?! ?[s5]/[s5])"  # the speed is not one of them
    m = re.search(r"[XK]\W?[YV]\W?Z\W*?" + three, text, flags=re.I) or re.search(r"(?<![\w.])" + three + r"\W+[\w.]+ ?[s5]/[s5]", text)
    if not m or any(not re.search(r"\d", n) for n in m.groups()):
        return None
    return tuple(float(n.translate(str.maketrans("oOeElISsB,", "000011558.")).replace("%", "0").replace(" ", "")) for n in m.groups())
