"""The automatic check: opens the Bestiary, goes through every region and through the rods.

steps() is a generator: it yields how long to wait and gets back the next scan.Page (or None when no Bestiary is seen).
"""
from collections import Counter

import scan


# While its own places are undiscovered ("???"), The Deep is the only page that shows their fish.
JOINED = {"The Deep": ("Lower Deep", "Outer Deep", "Gloomy Crevice")}


class Halt(Exception):
    pass


class Check:
    def __init__(self, game, items, get, mark, total=lambda kind, percent: None, only_rods=False):
        self.game, self.items, self.get, self.mark, self.total = game, items, get, mark, total
        self.origin, self.expected, self.notch, self.percents = (0, 0), None, 0, set()
        self.only_rods = only_rods
        self.regions, self.report, self.hidden, self.gifts, self.guessed = [], [], set(), set(), set()
        self.places = {k: {i["location"] for i in items if i["kind"] == k} for k in ("fish", "rod")}
        self.places["fish"] |= set(JOINED)

    # ---- moving about ----
    def go(self, action, x, y):
        self.expected = (self.origin[0] + int(x), self.origin[1] + int(y))
        action(*self.expected)

    def look(self, wait=0.25, until=lambda page: True):
        for _ in range(12):
            page = yield wait
            if page and page.kind != "search" and until(page):
                return page
        raise Halt("Das Bestiary ist nicht mehr zu sehen.")

    def steps(self):
        if not self.game.focus():
            raise Halt("Roblox läuft nicht.")
        page = yield 0.5
        if not page:
            self.game.press_h()
            for _ in range(12):
                page = yield 0.4
                if page:
                    break
            else:
                raise Halt("Das Bestiary ging mit H nicht auf. Öffne es selbst und drück nochmal F2.")
        if page.kind == "search":  # a search left in the menu hides most of the entries
            for field in ("side", "grid"):
                self.go(self.game.clear_field, *page.tabs[field])
            page = yield from self.look(0.5)
        # The rods first: they take half a minute, the fish several, and those are what gets interrupted.
        if page.kind != "rod":
            page = yield from self.tab(page, "rod")
        page = yield from self.all_rods(page)
        if self.only_rods:
            return
        page = yield from self.tab(page, "fish")
        page = yield from self.open_all(page)
        clicked = set()
        page = yield from self.all_regions(page, clicked)
        yield from self.all_regions(page, clicked)  # once more for what was not readable the first time
        self.undiscovered()

    def tab(self, page, kind):
        self.go(self.game.click, *page.tabs[kind])
        return (yield from self.look(0.4, lambda p: p.kind == kind))

    def open_all(self, page):
        """Goes to "All" and takes over the percentage the game shows there."""
        self.go(self.game.move, *page.side)
        self.game.wheel(40)
        yield from self.look(0.4)
        self.go(self.game.click, *page.tabs["all"])
        for _ in range(5):
            page = yield from self.look(0.5)
            if page.region == "All" and page.percent is not None:
                self.total(page.kind, page.percent)
                break
        return page

    def all_rods(self, page):
        """The game sorts rods into other regions than the wiki, so they are read from the page with all of them."""
        page = yield from self.open_all(page)
        self.regions.append(("rod", "All"))
        page = yield from self.scroll_through(page._replace(region="All"), self.agrees)
        self.settle(page)
        return page

    def undiscovered(self):
        """Regions without a page of their own are the "???" ones: nothing caught there yet."""
        seen = {r for _, r in self.regions} | {p for r, parts in JOINED.items() if ("fish", r) in self.regions for p in parts}
        for i in self.items:
            if i["kind"] == "fish" and i["required"] and i["location"] not in seen and self.get(i) is not True:
                self.hidden.add(i["location"])
                self.mark(i, False)

    def all_regions(self, page, clicked):
        failed, stuck = Counter(), 0  # failed: clicked without effect, tried again before and after scrolling
        self.go(self.game.move, *page.side)  # the list may still be scrolled down from last time
        self.game.wheel(40)
        page = yield from self.look(0.5)
        while stuck < 2 and self.places[page.kind] - clicked:
            # Pages the wiki has no region for only sum up others (Atlantis, Northern Expedition).
            todo = min((s for s in page.sidebar if s[0] in self.places[page.kind] and s[0] not in clicked and failed[s[0]] < 2),
                       key=lambda s: failed[s[0]], default=None)
            if todo:
                name = todo[0]
                clicked.add(name)
                before, share = set(page.places), page.percent
                self.go(self.game.click, *todo[1:])
                for _ in range(4):
                    page = yield from self.look(0.4)
                    if page.region == name and page.percent is not None:
                        break
                common = len(before & set(page.places))
                changed = (page.region == name or common < 0.5 * max(len(before), len(page.places), 1)
                           or None not in (share, page.percent) and abs(share - page.percent) > 1)
                if not changed:
                    clicked.discard(name)
                    failed[name] += 1
                page = page._replace(region=name)  # "[Sunken Depths]" may be read as "Depths"; what was clicked is certain
                if changed and (page.kind, page.region) not in self.regions:
                    self.regions.append((page.kind, page.region))
                    if page.percent == 100:
                        self.percents = {100}
                        for i in self.items_of(page):
                            self.mark(i, True)
                    else:
                        page = yield from self.scroll_through(page, self.agrees)
                    self.settle(page)
                continue
            failed.clear()
            old = [s[0] for s in page.sidebar]
            self.go(self.game.move, *page.side)
            self.game.wheel(-2)
            page = yield from self.look(0.35)
            stuck = stuck + 1 if len(set(old) & {s[0] for s in page.sidebar}) > 0.8 * len(old) else 0
        return page

    def scroll_through(self, page, done):
        """Down to the end; and back up for a second look unless the game's own percentage already agrees."""
        region, percent = page.region, page.percent  # this line is not readable in every look, and not always read right
        self.percents = {percent}
        read = set(page.places)
        # The names read in this very check make up the game's percentage: nothing is left to find further down. What was
        # known before must not count, it may be wrong. One rod is too small a part of all of them to be sure like this.
        enough = lambda page: page.kind == "fish" and self.agrees(page, read)
        if enough(page):
            return page
        self.go(self.game.move, *page.grid)
        # Rows of only "???" look alike wherever they are, so without names the length of the list decides: four entries to
        # a row, a row is 0.31 of the visible height, and some room because the game may list more than the wiki.
        length = 0.31 * page.height * (len(self.items_of(page)) / 4 * 1.3 + 2)
        for way in (-1, 1):
            still, steps, gone = 0, 0, 0
            while still < 2 and steps < 150:  # one unchanged look may just be a slow frame
                steps += 1
                notches = max(1, int(0.65 * page.height / self.notch)) if self.notch else 1  # keeps a row in common
                self.game.wheel(way * notches)
                after = yield 0.25
                if not after:
                    after = yield from self.look()
                shifts = [abs(after.places[n] - page.places[n]) for n in after.places if n in page.places]
                # Names may come and go between looks without anything having moved.
                moved = sorted(shifts)[len(shifts) // 2] > 4 if shifts else bool(after.places and page.places)
                if moved and shifts:
                    self.notch = max(self.notch, max(shifts) / notches)  # the end of the page gives small ones
                gone += notches * (self.notch or 40)
                if not shifts and gone < length:
                    moved = True
                self.percents.add(after.percent)
                read |= set(after.places)
                still, page = 0 if moved else still + 1, after._replace(region=region, percent=percent)
                if enough(page):
                    return page
            if done(page):
                break
        return page

    # ---- comparing with the game ----
    def fish_of(self, region):
        return [i for i in self.items if i["kind"] == "fish" and i["required"] and i["location"] in JOINED.get(region, (region,))]

    def items_of(self, page):
        if page.kind == "rod":
            return [i for i in self.items if i["kind"] == "rod" and i["required"]]
        return self.fish_of(page.region)

    def agrees(self, page, read=None):
        """Do the names known by now (or only those in `read`) make up the percentage the game shows? It leaves out what was only a gift."""
        items, have = self.items_of(page), (lambda i: self.get(i) is True or i["name"] in self.guessed) if read is None else (lambda i: i["name"] in read)
        # Some regions count their relics, some do not.
        relics = [i for i in self.items if i.get("rarity") == "relic" and i["location"] == page.region]
        return any(abs(100 * sum(have(i) and i["name"] not in self.gifts for i in some) / len(some) - p) < 0.95  # one fish makes at least 1.6
                   for some in (items, items + relics) if some for p in self.percents if p is not None)

    def settle(self, page):
        """Every part of the page has been seen: entries without a readable name are the "?" ones."""
        items = self.items_of(page)
        # Rods only known by their place count if the game's percentage has room for them.
        have = sum(self.get(i) is True or i["name"] in self.guessed for i in items)
        shown = [p for p in self.percents if p is not None]
        if page.kind == "rod" and shown and 100 * have / len(items) < max(shown) + 2:
            for i in items:
                if i["name"] in self.guessed:
                    self.mark(i, True)
        self.guessed = set()
        sure = self.agrees(page)
        unnamed = [i for i in items if self.get(i) is not True]
        self.report.append({"kind": page.kind, "region": page.region, "game": sorted(p for p in self.percents if p is not None),
                            "sure": sure, "unnamed": [i["name"] for i in unnamed], "of": len(items)})
        for i in unnamed:
            self.mark(i, False)
