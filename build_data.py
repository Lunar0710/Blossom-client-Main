"""Builds data.json from public pages of the Fisch wiki (fischipedia.org, CC BY-NC-SA 4.0).

Run again after a Fisch update:  python build_data.py
"""
import html
import json
import re
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

BASE = "https://fischipedia.org/wiki/"
# Masterline Rod journal hint: these don't count. Relics neither: the percentages in the game leave them out.
FISH_OPTIONAL = {"secret", "apex", "divine-secret", "event", "limited-plus", "special", "extinct", "relic"}
RODS_OPTIONAL = {"Brick Rod", "Crew Rod", "Dave Rod", "Shady Rod", "Moonlit Rod", "Masterline Rod"}

# What the wiki only says in sentences: rod -> its items. The colours are the pedestals in The Keeper's Secret.
PEDESTALS = {"Hexed": "roten", "Crystalized": "orangen", "Greedy": "gelben", "Translucent": "grünen", "Atlantean": "cyanfarbenen", "Fossilized": "magentafarbenen", "Mosaic": "rosa"}
NEEDS = {
    "Rod Of The Exalted One": [f"{m} Enchant Relic ×1" for m in PEDESTALS],
    "Bloomspire: Blooming Splendor": ["Living Lotus ×1"],
    "Bloomspire: Twisted Toxins": ["Toxic Lotus ×1"],
    "Gemstone Rod": ["Dry Ice ×5", "Frozen Radiant Crystal ×1", "Glacial Log ×2", "Chilled Iron Chunk ×3", "Snowy Glacial Fragment ×1", "Cryogenic Crystal ×1"],
    "Nevermoor": ["Nevermoor Cloak ×1", "Skull of Nevermoor ×1", "FrostFormed Spinal-cord ×1"],
}
SOURCES = {
    **{f"{m} Enchant Relic": f"Enchant Relic mit Mutation {m}, für den {c} Sockel" for m, c in PEDESTALS.items()},
    "Dry Ice": "Frozen Furnace: nachts bei Wind im Winter, mit Ice Flakes", "Frozen Radiant Crystal": "Radiant Crystal mit Mutation Frozen, in der Mineshaft",
    "Glacial Log": "Log mit Mutation Glacial, mit Magnet", "Chilled Iron Chunk": "Iron Chunk mit Mutation Chilled, in der Mineshaft mit Magnet",
    "Snowy Glacial Fragment": "Glacial Fragment mit Mutation Snowy, im Snowburrow auf Snowcap Island", "Cryogenic Crystal": "Corbin in Boreal Pines aus dem Eis befreien und ansprechen",
    "Living Lotus": "Living Seed im Living Garden pflanzen", "Toxic Lotus": "Rotted Seed im Living Garden pflanzen",
    "Nevermoor Cloak": "Quest von Yorick in Nevermoor", "Skull of Nevermoor": "Quest von Yorick in Nevermoor", "FrostFormed Spinal-cord": "Quest von Yorick in Nevermoor",
}
# Where a rod is handed out, if its page only links there; the arrow leads to it.
PLACES = {"Rod Of The Exalted One": "Eingang: ein andersfarbiger Felsen hinten im Mushgrove Swamp, durch den du durchlaufen kannst (GPS 2730, 130, -825). Der Aufzug dahinter führt zu den sieben Sockeln.",
          "Gemstone Rod": "Drei Quests beim Frost-Born Smith im Frozen Furnace: erst Reflame Smith's Fire, dann die sechs Materialien hier, dann Edelsteine (Ruby, Lapis Lazuli, Amethyst, Opal, Ashen Gem, Radiant Crystal, ein Moonstone oder Cinder Crystal und Glass Diamonds). Danach kostet das Bauen 1.500.000 C$.",
          "Fallen Divinity": "Drei Prüfungen bei Sno, ganz oben auf Snowcap Island. Für die erste brauchst du den Halo of Divinity aus Above the Clouds (GPS 1450, 2600, -1725)."}
# Said before the wiki's own words about a region.
FIRST = {"Frozen Furnace": [
    "Rein: Bring Dr. Isbert (GPS 19708, 143, 5300) einen heißen Fisch, einer davon reicht: Solarblaze Inferno Hide, Ember Inferno Wood, Igneous String oder Scorched Resin. Dafür gibt es Inferno Gloves und den Drill.",
    "Anziehen: Inferno Gloves und ein Oxygen Tank, dazu etwas Warmes wie eine warme Laterne.",
    "Angeln: Erst mit dem Drill ein Loch ins Eis bohren. Es friert wieder zu, wenn du länger weg bist."]}

# Coordinates the wiki gives for a place in a region, for the fish without their own.
PINS = {
    "Moosewood: Freshwater Pond": "525, 145, 310", "Moosewood: Docks": "365, 135, 275",
    "Roslit Bay: Freshwater Pond": "-1775, 150, 680", "Snowcap Island: Freshwater Pond": "2800, 280, 2565", "Snowcap Island: Snowburrow": "2865, 141, 2557",
    "Ancient Isle: Freshwater Pond": "6010, 190, 331", "Ancient Isle: Waterfall": "6000, 230, 591", "Terrapin Island: Olm Cave": "160, 125, 1970",
    "Boreal Pines: Cave": "21698, 136, 3929", "Astral Observatory: Boreal Hollow": "21310, 255, 3780", "Astral Observatory: Boreal Pines - Astral Cavern": "21875, 110, 4255",
    "Astral Observatory: Everturn Forest - Astral Cavern": "2520, 140, -2480", "Astral Observatory: Cryogenic Canal - Astral Cavern": "20095, 520, 5415",
    "Astral Observatory: Snowcap Island - Astral Cavern": "2674, 145, 2578", "Astral Observatory: Abyssal Zenith - Astral Cavern": "-13800, -11230, 165"}
# Where a region really is; routes[…]["gps"] is the way in, often far away or on the surface.
INSIDE = {
    "Volcanic Vents": "-2745, -2325, 865", "Challenger's Deep": "-2630, -3830, 755", "Abyssal Zenith": "-13515, -11050, 175", "Calm Zone": "-4145, -11210, 1395",
    "Veil of the Forsaken": "-1659, -12355, -83", "Obsidian Trench": "-1659, -12355, -83",
    "Ethereal Abyss": "-4107, -603, 1823", "Poseidon Temple": "-4299, -604, 1587", "Kraken Lair": "-4295, -991, 1792", "Sunken Depths": "-4606, -594, 1843", "Zeus's Sanctuary": "-4295, -583, 2021",
    "Bellona's Frenzy of War": "-8634, -2345, 626", "Apollo's Song of Light": "-8802, -2905, 741", "Poseidon's Storm of Floods": "-8824, -3166, 589",
    "Zeus's Thunder of Chaos": "-8756, -3495, 689", "Hades' Underworld of Indefinite": "-7678, -4260, 363", "Olympian Fissure": "-8830, -4243, -147",
    "Overgrowth Caves": "20301, 272, 5470", "Frigid Cavern": "20301, 272, 5470", "Cryogenic Canal": "19937, 636, 5709", "Glacial Grotto": "20000, 1042, 5717", "Frozen Furnace": "19713, 144, 5311",
    "Toxic Grove": "-2688, -313, -2182", "Living Garden": "-2397, -316, -2756", "Nectar Den": "-2081, -288, -3343", "Carrot Garden": "2672, 131, -652",
    "Brine Pool": "-1725, -175, -3125", "Crimson Cavern": "-1066, -309, -4979", "Luminescent Cavern": "-928, -335, -4180", "Mineshaft": "-314, -864, -81",
    "Roslit Volcano": "-1969, 182, 274", "Snowburrow": "2865, 141, 2557", "Coral Bastion": "2515, -1102, 764", "Tidefall": "3169, -1096, 786",
    "Crystal Cove": "1302, -701, 1604", "Outer Deep": "-432, -2388, -12665"}


def page(name):
    req = urllib.request.Request(BASE + name, headers={"User-Agent": "MasterlineHunter data build"})
    return urllib.request.urlopen(req, timeout=60).read().decode("utf-8")


def text(fragment):
    fragment = re.sub(r'<span style="display: ?none;">.*?</span>', "", fragment, flags=re.S)
    fragment = re.sub(r"<style.*?</style>", "", fragment, flags=re.S)
    fragment = re.sub(r"<[^>]+>", " ", fragment)
    out = " ".join(html.unescape(fragment).split())
    out = re.sub(r"File:.*?\.(?:png|gif|webp|jpe?g)\s*", "", out)  # pictures missing in the wiki
    return "" if out in ("—", "-") else re.sub(r"\s+([,)])", r"\1", out).replace("( ", "(")


def rod_page(name):
    """A rod's own page, kept in build/wiki so a rebuild does not fetch 170 pages again (delete the folder to refresh)."""
    file = Path("build/wiki") / (urllib.parse.quote(name, safe="") + ".html")
    if not file.exists():
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_text(page(name), encoding="utf-8")
        time.sleep(0.5)
    return file.read_text(encoding="utf-8")


def obtaining(src):
    """How to get a rod: the lines of the page's Obtainment section, the items it takes, level and price."""
    part = re.search(r'<h2[^>]*id="Obtainment".*?</h2>(.*?)(?:<h2|<div class="mw-heading mw-heading2")', src, flags=re.S)
    part = part[1] if part else ""
    part = re.sub(r"<(style|figure|script)\b.*?</\1>", "", part, flags=re.S)
    part = re.sub(r'<div class="(?:thumb|gallery)[^>]*>.*?</div>', "", part, flags=re.S)
    lines = [text(x) for x in re.split(r"<br[^>]*>|</?(?:p|li|ul|ol|div|tr|dd|dl|h3|h4)\b[^>]*>", part)]
    lines = [x for x in lines if x and x not in ("???", "Journal Hint", "Location context") and "in the Rod Journal" not in x]
    level = re.search(r"Level (?:Requirement: ?)?([\d,]+)", " ".join(lines))
    price = re.search(r"(?:for|Price:) ([\d,]{3,})\s*C\$", " ".join(lines))  # others are rewards
    number = lambda m: int(m[1].replace(",", "")) if m else 0
    return {"how": lines, "needs": [x for x in lines if re.search(r"×\s*\d", x) and len(x) < 90], "level": number(level), "price": number(price)}


def item_source(name, fish, muts):
    """Where a crafting item comes from: a fish (maybe with a mutation), or what its own page says."""
    known = {i["name"]: i for i in fish}
    base = next((n for n in sorted(known, key=len, reverse=True) if name == n or name.endswith(" " + n) and name[:-len(n) - 1] in muts), None)
    if base:
        i = known[base]
        extra = "" if base == name else f"{base} mit Mutation {name[:-len(base) - 1]}, "
        return extra + ", ".join(x for x in (i["location"], i["source"]) if x)
    try:
        src = rod_page(name.replace(" ", "_"))
    except urllib.error.HTTPError:  # no page of its own
        return ""
    for row in re.findall(r"<tr\b.*?</tr>", src, flags=re.S):  # most items share one page with a big table: name, source
        c = [text(x) for x in cells(row)]
        if name in c[:1] and len(c) > 1 and c[1]:
            return c[1][:260]
    title = text(re.search(r"<h1[^>]*>(.*?)</h1>", src, flags=re.S)[1])
    if title != name:
        return f"Zutat aus {title}, Details im Wiki" if title != "Items" else ""
    lines = [x for x in obtaining(src)["how"] if len(x) > 12]
    if not lines:  # short pages only have the box: "Source"
        box = re.search(r">\s*(?:Source|Obtainment)\s*<.*?(?:<td|<div)[^>]*>(.*?)</(?:td|div)>", src, flags=re.S)
        lines = [text(box[1])] if box else []
    return " ".join(lines[:2])[:260]


def route(region):
    """How to get to a region: coordinates, the larger place it lies in, and what the wiki writes about the way."""
    try:
        src = rod_page(region.replace(" ", "_"))
    except urllib.error.HTTPError:
        return {}
    body = src[src.find("mw-parser-output"):]
    title = text(re.search(r"<h1[^>]*>(.*?)</h1>", src, flags=re.S)[1])
    prose = lambda part: [t for t in (text(x) for x in re.findall(r"<(?:p|li)\b[^>]*>(.*?)</(?:p|li)>", part, flags=re.S)) if len(t) > 30]
    intro = prose(body[:body.find('id="mw-toc-heading"')] if 'id="mw-toc-heading"' in body else body[:20000])[:3]
    own = re.search(r'<h[2-4][^>]*id="' + re.escape(html.escape(region.replace(" ", "_"))) + r'".*?</h[2-4]>(.*?)<h[2-4]', body, flags=re.S)
    section = prose(own[1])[:4] if own else []
    if title != region and not section:  # a smaller place that is only mentioned
        section = [t for t in prose(body) if region in t][:3]
    gps = re.search(r"GPS (-?\d+, ?-?\d+, ?-?\d+)", text(body[:60000]))
    return {"in": title if title != region else "", "gps": gps[1] if gps else "", "way": list(dict.fromkeys(section + intro))}


def link(fragment):
    m = re.search(r'href="/wiki/([^"]+)"', fragment)
    return html.unescape(m[1]) if m else ""


def cells(row):
    return re.findall(r"<td[^>]*>(.*?)</td>", row, flags=re.S)


def fish(src, more):
    """src: "All Fish" (every fish), more: "Fish" (same rows, plus sources and exact spots)."""
    extra = {text(c[0]): c[5] for c in map(cells, re.findall(r'<tr class="[^"]*rarity-.*?</tr>', more, flags=re.S)) if len(c) > 5}
    for rarity, row in re.findall(r'<tr class="[^"]*rarity-([a-z-]+)[^"]*">(.*?)</tr>', src, flags=re.S):
        c = cells(row)
        hidden = [html.unescape(h) for h in re.findall(r'<span style="display: ?none;">(.*?)</span>', extra.get(text(c[0]), ""), flags=re.S)]
        spots = [s.strip().replace("/", ": ") for h in hidden if "source-" not in h for s in h.split(";")]
        area = text(c[5])
        yield {
            "kind": "fish", "name": text(c[0]), "page": link(c[0]), "rarity": rarity,
            "weather": text(c[1]), "time": text(c[2]), "season": text(c[3]), "bait": text(c[4]),
            "location": area, "spots": sorted({s for s in spots if s and s != area}), "gps": text(c[6]),
            "source": ", ".join(s.replace("-", " ").title() for h in hidden for s in re.findall(r"source-([a-z-]+)", h)),
            "required": rarity not in FISH_OPTIONAL,
        }


def rods(src):
    for row in re.findall(r'<tr><td class="name">.*?</tr>', src, flags=re.S):
        c = cells(row)
        name, area = text(c[0]), re.sub(r"\s*\(.*", "", text(c[1]))
        xp = re.search(r"([\d,]+) ?XP", text(c[1]))
        obtainable = bool(re.search(r'class="obtainable[^"]*"[^>]*title="Yes"', row))
        way = obtaining(rod_page(link(c[0].split("item-text")[-1]))) if obtainable else {"how": [], "needs": [], "level": 0, "price": 0}
        level = re.search(r"Level ([\d,]+)", text(c[2]))
        price = re.search(r"([\d,]{3,})\s*C\$", text(c[2]))  # the big table is the better source for both
        way["level"] = int(level[1].replace(",", "")) if level else way["level"]
        way["price"] = int(price[1].replace(",", "")) if price else way["price"]
        way["needs"] = way["needs"] or NEEDS.get(name, [])
        way["how"] += [PLACES[name]] if name in PLACES else []
        yield {
            **way, "colours": colours(c[0]), "xp": int(xp[1].replace(",", "")) if xp else 0, "kind": "rod", "name": name, "page": link(c[0].split("item-text")[-1]), "location": area, "source": text(c[2]),
            "lure": text(c[3]), "luck": text(c[4]), "control": text(c[5]), "resilience": text(c[6]), "max_kg": text(c[7]),
            "obtainable": obtainable,
            "required": obtainable and area not in ("Limited", "Removed") and name not in RODS_OPTIONAL,
        }



def wikitext(titles):
    """title -> the source text of its page, fifty at a time."""
    out = {}
    for n in range(0, len(titles), 50):
        ask = urllib.parse.urlencode({"action": "query", "prop": "revisions", "rvprop": "content", "rvslots": "main", "format": "json", "formatversion": 2, "titles": "|".join(titles[n:n + 50])})
        req = urllib.request.Request("https://fischipedia.org/w/api.php?" + ask, headers={"User-Agent": "MasterlineHunter data build"})
        for p in json.load(urllib.request.urlopen(req, timeout=60))["query"]["pages"]:
            if "revisions" in p:
                out[p["title"]] = p["revisions"][0]["slots"]["main"]["content"]
        time.sleep(0.5)
    return out


def title(i):
    return urllib.parse.unquote(i["page"]).split("#")[0].replace("_", " ")


def more(fish, pages):
    """What only a fish's own page says: the bestiary's hint, a rod that suits it, crates it comes from, and where to go if it has no coordinates."""
    known = {}
    for i in fish:
        for s in i["spots"] if i["gps"] and i["location"] != "Ocean" else []:  # the sea is the same everywhere
            if not re.search("Hunt|Event|Migration", s):
                known.setdefault((i["location"], s), i["gps"])
    for i in fish:
        src = re.sub(r"\[\[(?:[^\]|]*\|)?([^\]]*)\]\]", r"\1", pages.get(title(i), ""))
        src = re.sub(r"\{\{(?:Coordinates|GPS)\|([^{}]*)\}\}", lambda m: "GPS " + ", ".join(m[1].split("|")[:3]), src)
        for _ in range(2):
            src = re.sub(r"\{\{(?!Description|Fish Avail)[^{}|]*\|([^{}|]*)[^{}]*\}\}", r"\1", src)
        hint = re.search(r"\{\{Description\|([^{}]*)\|Bestiary Hint", src)
        rod = re.search(r"\|recommended\s*=\s*([^\n;}|]+)", src)
        crates = re.findall(r"(?:from|or|,) (?:an? )?([A-Z][\w ]+?) at an? ~?([\d.]+)% chance", src.replace("'''", ""))
        only = " can only be obtained with Spears or Harpoon Guns" in src.replace("'''", "")
        gps = re.search(r"GPS (-?\d+), ?(-?\d+), ?(-?\d+)", src)
        i["hint"] = " ".join(hint[1].replace("'''", "").split()) if hint else ""
        i["rod"] = rod[1].strip() if rod else ""
        i["also"] = "Nur mit Speer oder Harpoon Gun" if only else ", ".join(f"{c} ({p.replace('.', ',')} %)" for c, p in dict(crates).items() if re.search(r"(?<!Cosmetic )(Crate|Barrel|Geode|Strongbox)$", c))
        i["pin"] = "" if i["gps"] else next((g for p, g in PINS.items() if any(s == p for s in i["spots"]) and p.startswith(i["location"] + ":")), "") \
            or next((known[i["location"], s] for s in i["spots"] if s.startswith(i["location"] + ":") and (i["location"], s) in known), "") or (", ".join(gps.groups()) if gps else "")


def cages(fish, pages):
    """For fish that go into a crab cage: the lightest and heaviest one in kg, and the waters where a cage gets it."""
    for i in fish:
        if "Crab Cage" not in i["source"]:
            continue
        src = pages.get(title(i), "")
        base, by = (float(re.search(rf"\|\s*{k}\s*=\s*([\d.]+)", src)[1]) for k in ("base_weight", "weight_range"))
        spots = re.search(r"\|\s*crab_cages\s*=\s*([^|}]*)", src)
        i["kg"] = [round(base - by, 2), round(base + by, 2)]
        i["cage"] = [s.strip().replace("/", ": ") for s in spots[1].split("\n") if s.strip()] if spots else []


def baits(src):
    """bait -> where it comes from, as the wiki lists it, e.g. ["Bait Crate (~5.882%)"]"""
    table = [t for t in re.findall(r"<table.*?</table>", src, flags=re.S) if 'class="obtainment"' in t][-1]
    out = {}
    for row in re.findall(r"<tr.*?</tr>", table, flags=re.S):
        c = re.findall(r"<t[hd][^>]*>.*?</t[hd]>", row, flags=re.S)
        if len(c) > 7 and text(c[0]) != "Name":
            out[text(c[0])] = [text(x).replace(" 's", "'s").rstrip(" .") for x in re.split(r"</li>|<br[^>]*>", c[2]) if text(x)]
    return out


def colours(fragment):
    """The colours the wiki writes a name in: one, or several for a gradient. A nearly black one comes with its light outline."""
    style = re.search(r"--text-(?:color|gradient):[^\"]*", fragment)
    if not style:
        return []
    inside, _, stroke = style[0].partition("--text-stroke-color:")
    found = re.findall(r"#[0-9a-fA-F]{6}\b", inside)
    if stroke and found and sum(int(found[0][n:n + 2], 16) for n in (1, 3, 5)) < 150:
        found = re.findall(r"#[0-9a-fA-F]{6}\b", stroke)[:1]
    return found


def mutations(src, tints):
    """name -> value multiplier, e.g. {"Chilled": "6×"}"""
    table = src[src.index('id="mutation-table-1"'):]
    table = table[:table.index("</table>")]
    out = {}
    for row in re.findall(r"<tr>.*?</tr>", table, flags=re.S):
        name = re.search(r'<td class="name">(.*?)</td>', row, flags=re.S)
        value = re.search(r'<td class="value"[^>]*>(?:<span class="sortkey".*?</span>)?(.*?)</td>', row, flags=re.S)
        if name:
            out[text(name[1])] = text(value[1]) if value else ""
            tints[text(name[1])] = colours(name[1])
    for attribute in ("Shiny", "Sparkling", "Big", "Giant", "Alpha", "Glitched", "Possessed"):
        out.setdefault(attribute, "")
    return out


def ways(mutation, rods):
    """What gives a mutation: [name, percent, only at best], the best first. Name "" is by luck with any rod."""
    out = []
    part = re.search(r'id="Obtainment".*?</h2>(.*?)<h2', rod_page(mutation.replace(" ", "_")), flags=re.S)
    for li in re.findall(r"<li>(.*?)</li>", part[1] if part else "", flags=re.S):
        line = text(li)
        chance = re.search(r"([\d.]+) ?%", line)
        name = "" if "naturally" in line else next((n for n in sorted(rods, key=len, reverse=True) if line.startswith(n)), None)
        if name is None and "Enchantment" in line:
            name = "Enchantment " + line.split()[0]
        if chance and name is not None:
            out.append([name, float(chance[1]), "when" in line])
    return sorted(out, key=lambda w: -w[1])


def skins(src, names):
    """skin -> its rod. Names that belong to several rods, or are a rod themselves, say nothing."""
    out = {}
    for row in re.findall(r"<tr.*?</tr>", src, flags=re.S):
        c = [text(x) for x in re.findall(r"<t[dh][^>]*>(.*?)(?=<t[dh]|</tr)", row, flags=re.S)]
        if len(c) > 9 and c[3] in names and c[1] not in names:
            out.setdefault(c[1], set()).add(c[3])
    return {s: min(r) for s, r in sorted(out.items()) if len(r) == 1}


if __name__ == "__main__":
    items = list(fish(page("All_Fish"), page("Fish"))) + list(rods(page("Fishing_Rods")))
    wanted = [i for i in items if i["kind"] == "fish" and i["required"]]
    pages = wikitext(sorted({title(i) for i in wanted if i["page"]}))
    more(wanted, pages)
    cages(wanted, pages)
    bait = baits(page("Bait"))
    assert len(bait) > 60 and any("Bait Crate" in x for x in bait["Magnet"]), f"baits: {len(bait)}"
    n = {k: sum(i["kind"] == k and i["required"] for i in items) for k in ("fish", "rod")}
    assert n["fish"] > 900 and n["rod"] > 120, f"wiki layout changed? {n}"
    assert sum(bool(i.get("source")) for i in items if i["kind"] == "fish") > 900, "no sources found"
    muts = mutations(page("Mutations"), tints := {})
    assert len(muts) > 100 and "Chilled" in muts, f"mutations: {len(muts)}"
    base = lambda x: re.sub(r"\s*×.*", "", x)
    needed = sorted({base(x) for i in items if i["kind"] == "rod" for x in i["needs"]})
    sources = {n: item_source(n, [i for i in items if i["kind"] == "fish"], muts) for n in needed} | SOURCES
    wanted = sorted({m[1] for s in sources.values() if (m := re.search(r"mit Mutation ([^,]+)", s))})
    gives = {m: ways(m, [i["name"] for i in items if i["kind"] == "rod"]) for m in wanted}
    print("mutations without a way:", [m for m, w in gives.items() if not w])
    routes = {r: route(r) for r in sorted({i["location"] for i in items if i["kind"] == "fish" and i["required"]})}
    for r, steps in FIRST.items():
        routes[r]["way"] = steps + routes[r]["way"]
    for r, gps in INSIDE.items():
        routes[r]["inside"] = gps
    print("regions without a way:", [r for r, w in routes.items() if not w.get("way")])
    german = json.loads((Path(__file__).parent / "german.json").read_text(encoding="utf-8"))["texts"]
    print("still English, add to german.json:", [x for x in {x for i in items for x in i.get("how", [])} | {x for r in routes.values() for x in r.get("way", [])} if x not in german and re.search(r"\b(the|is|can|with|from)\b", x)])
    print("items without a source:", [n for n, s in sources.items() if not s])
    looks = skins(page("Skins"), {i["name"] for i in items if i["kind"] == "rod"})
    assert len(looks) > 400, f"skins: {len(looks)}"
    with open("data.json", "w", encoding="utf-8") as f:
        json.dump({"items": items, "mutations": muts, "colours": tints, "sources": sources, "ways": gives, "routes": routes, "skins": looks, "baits": bait}, f, ensure_ascii=False, indent=0)
    print(len(items), "entries, required:", n, len(muts), "mutations")
