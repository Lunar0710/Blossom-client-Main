"""Rod Mastery: the quests of every rod and how far they are, read from the game's mastery window.

python mastery.py  builds mastery.json from the wiki (fischipedia.org, CC BY-NC-SA 4.0).
"""
import json
import re
from pathlib import Path

HERE = Path(__file__).resolve().parent

# What no rule can translate, and the riddles with the answers the wiki gives. rod -> quest -> text
TEXTS = {
    "Kings Rod": {2: "Verkauf 3 Great White Shark, 3 Whale Shark und 3 Great Hammerhead Shark"},
    "Celestial Rod": {2: "Hol oder erneuere den Celestial-Buff 42-mal"},
    "Depthseeker Rod": {1: "Fang 150 Fische in Atlantis mit der Depthseeker Rod"},
    "Abyssal Specter Rod": {1: "Benutz die Conception Conch 50-mal", 2: "Fang 200 Fische mit dem Crab Cage"},
    "Ethereal Prism Rod": {1: "Verkauf 350 Stück von Shimmering Silverside, Crystal Corydoras, Ruby Rasbora oder Prismatic Parrotfish"},
    "Castbound": {3: "Besitz diese fünf Rods: Igneous Rupturer, Tidemourner, Verdant Oath, Wind Elemental und Zeus's Thundermaul"},
    "Crew Rod": {1: "Komm auf eine eigene Crew-Wertung von 2.500"},
    "Halibut Harpoon": {
        1: "Fang 5 Limited-Fische mit der Halibut Harpoon. Der Harpoon Mode zählt nicht.",
        2: "Fang je einen Greenland Halibut, Halibut und Hoarfrost Halibut mit Mutation Hadal mit der Halibut Harpoon. Der Harpoon Mode zählt nicht.",
        3: "Fang einen Wyvern mit Mutation Hadal mit der Halibut Harpoon",
        4: "Schaff die Terminus Challenge mit der Halibut Harpoon, ohne Companions und ohne Gloves. Du startest sie mit dem Item Terminus (drei Terminus Fragments aus den Quests davor) "
           "und fängst 25 Fische nacheinander: Frostwyrm, Livyatan, Scylla, Plesiosaur, Colossal Ethereal Dragon, Ancient Goldwraith, Bloop Fish, Wyvern, Ancestral Pliosaur, Elder Mossjaw, "
           "Awakened Omnithal, Profane Leviathan, Colossus Reef Titan, Ancient Kraken, Skeletal Leviathan, Ancestral Abaia, Veiled Charybdis, Photic Terrosunder, Tidecrasher Archon, Helios Sunray, "
           "Kerauno Wyrm, Legionnaire Lamprey, Styx Angler, Skolopendra, Olympian Devil. Köder werden dabei nicht verbraucht."},
    "Black Fairy": {3: "Hol 8-mal 888.888 C$ aus Lost Soul Orbs bei einem einzigen Fisch", 4: "Triff das Messer von Soul Judgement 188-mal"},
    "Magnet Rod": {3: "Benutz 50 Magnets als Köder"},
    "Midas Rod": {1: "Fang 25 Mythical- oder Legendary-Fische mit Mutation Midas mit der Midas Rod"},
    "Onirifalx": {1: "Fang 🐋, 🦈, 🦑, 🐡 oder 🐟 mit der Onirifalx"},
    "Random Rod": {3: "Fang 100 Fische unter der Erde", 5: "Fang 100 Fische, während du in einem Boot sitzt"},
    "Requiem": {1: "Fang alle Hunts von Tidefall mit Mutation Husk, alle mit Perfect Catch",
                2: "Fang mit Requiem einen davon: Colossus Reef Titan mit Mutation Requies, Awakened Omnithal, Ancestral Pliosaur oder Ancient Goldwraith"},
    "Masterline Rod": {1: "Schaff ein Drittel aller anderen Mastery-Quests", 2: "Schaff zwei Drittel aller anderen Mastery-Quests", 3: "Schaff alle anderen Mastery-Quests"},
    "Pinion's Aria": {2: "Fang 142 Exotic-, Secret- oder Apex-Fische mit Pinion's Aria, ohne eine Note zu verfehlen",
                      3: "Fang einen Wyvern mit Mutation Harmonized mit Pinion's Aria, ohne eine Note zu verfehlen"},
    "Plaguereaver": {3: "Trag mit Plaguereaver 25.000 Disturbance bei"},
    "Olympian Godbreaker": {1: "Fang 197 Fische mit Perfect Catch, während War Surge läuft", 2: "Fang 196 Fische in den Lichtstrahlen (Light Beams)",
                            3: "Fang 196 Fische während Storm Flood oder in Poseidons Whirlpools", 4: "Fang 196 Fische in voll aufgeladenem Wasser",
                            5: "Fang 196 Fische in Soul Pools, Wisp Haunts oder während Soul Scourge"},
    "Lullaby": {
        1: "Halt 180 Sekunden lang alle fünf Effekte gleichzeitig: Resistant, Quickening, Strengthening, Fortuitous und Prismatic",
        2: "Bei Starfall 20 Fische mit Perfect Catch und ohne eine Metronom-Note zu verfehlen. Eins davon reicht: Prismatic bei Above The Clouds oder Abyssal Zenith, "
           "Rainbow in Sunken Depths oder The Depths, Mythical in der Kraken Lair. Mindestens eine Note musst du treffen.",
        3: "Fang diese sechs: Harmonic Dove, Ancient Depth Serpent und Mythic Fish mit Mutation Prismatic, dazu Voidglow Ghostfish, Ancient Kraken und Anglerfish mit Mutation Rainbow",
        4: "Erst die drei anderen Quests. Dann bei Above The Clouds mit einem Fisch aus The Collection in der Hand links klicken, durch das Portal gehen und die Treppe hoch. "
           "Die Einstellung VFX Visibility muss an sein, sonst siehst du das Portal nicht."},
    "Noiseform": {
        1: "Fang diese fünf mit Mutation Rhythmic: Megalodon, The Kraken, Shimmering Silverside, Scylla und Styx Angler",
        2: "Fang einen Mossjaw oder Mosslurker, der Sparkling ist und Mutation Rhythmic hat", 3: "Fang einen Olympian Devil mit Mutation Soultorn",
        4: "Fang einen Flower Guardian, der Shiny ist und Mutation Flowed hat"},
    "Lemonade Serenade": {4: "Fang 333 Tropfen im Minispiel der Lemonade Serenade"},
    "Record Breaker": {1: "Bleib insgesamt 30 Minuten im Status Locked In", 2: "Fang 100 Fische mit Mutation Rewind und 50 mit Mutation Wired mit Record Breaker",
                       4: "Lös mit Record Breaker 50-mal einen CRIT aus"},
    "Trident Rod": {2: "Benutz 120 Seaweed als Köder", 3: "Fang 3 Sea Mines mit Crab Cages"},
    "Summit Rod": {1: "Benutz 1 Avalanche Totem", 2: "Fang 75 Stück von Icebeard Shark oder Borealis Snapper mit der Summit Rod"},
    "Aurora Rod": {3: "Benutz 3 Aurora Totems"},
    "Zeus Rod": {1: "Fang 25 Zeus' Herald mit der Zeus Rod und dem Köder Rapid Catcher", 2: "Benutz 3 Zeus Storm Totems"},
    "Wind Elemental": {4: "Bring den vier Kristallen auf dem Gipfel der Northern Expedition: einen Wyvern mit Mutation Breezed, einen Flower Guardian mit Terra, einen Magma Leviathan mit Ignited und einen Blue Whale mit Stormy"},
    "Rod of the Singularity": {1: "Fang 30 Fische, die mehr als 186.000 kg wiegen, mit der Rod of the Singularity", 2: "Lös 3-mal die Verdreifachung der Rod of the Singularity aus",
                               4: "Sammle mit der Rod of the Singularity insgesamt 2.870 % Forced Progress Speed"},
    "Stellarwave Melody": {1: "Klick 88-mal in einem Minispiel 4-mal hintereinander das richtige Sternzeichen", 4: "Fang 24 Spectral Serpent direkt, mit Mutation Synth oder Melody",
                           6: "Fang 108 Aurora Gar oder Aurora Trout direkt mit der Stellarwave Melody"},
}
SIZES = ("Shiny", "Sparkling", "Big", "Giant", "Small")  # attributes, not mutations


def load():
    return json.loads((HERE / "mastery.json").read_text(encoding="utf-8"))


# ---- reading the window ----
def progress(text):
    """The last "12/25" in a text: (12, 25)."""
    found = re.findall(r"([\dOoIlSB][\dOoIlSB.,]*)\s*[/|]\s*([\dOoIlSB][\dOoIlSB.,]*)", text)
    if not found:
        return None
    number = lambda s: int(re.sub(r"\D", "", s.translate(str.maketrans("OoIlSB", "001158"))) or 0)
    have, total = map(number, found[-1])
    return (min(have, total), total) if total else None


def read(groups, rods, best):
    """groups: scan.ocr of the whole picture. (rod, {quest: [have, total]}) of the open mastery window, else None."""
    names = {re.sub(r"[^a-z0-9]", "", (r + "mastery").lower()): r for r in rods}
    titles = [(best(g[0], names, 0.82), g) for g in groups if re.search(r"mast", g[0], re.I)]
    (ratio, rod), title = max(titles, key=lambda t: (t[0][0], t[1][4]), default=((0, None), None))
    if not rod:
        return None
    quests = {re.sub(r"[^a-z0-9]", "", q["name"].lower()): q for q in rods[rod]["quests"]}
    below = sorted((g for g in groups if g[2] > title[2] + title[4]), key=lambda g: g[2])
    heads = []
    for g in below:
        ratio, quest = best(g[0], quests, 0.78)
        if quest and all(quest is not h[1] for h in heads):
            heads.append((g, quest))
    found = {}
    for n, (g, quest) in enumerate(heads):
        end = heads[n + 1][0][2] if n + 1 < len(heads) else g[2] + 9 * g[4]
        # Only its own column: the chat and the rod's values stand beside it.
        lines = [x for x in below if g[2] + 0.6 * g[4] < x[2] < min(end - 0.3 * g[4], g[2] + 9 * g[4]) and g[1] - 2 * g[4] < x[1] < g[1] + 22 * g[4]]
        block = " ".join(x[0] for x in lines)
        seen = progress(block)
        if seen and quest["totals"] and seen[1] not in quest["totals"]:  # a misread digit must not count
            seen = None
        for total in quest["totals"] or () if not seen else ():  # "0/25" read as "0125"
            slash = re.search(rf"(?<!\S)(\d+)[1lI|]{total}\W*$", block)
            if slash and int(slash[1]) <= total:
                seen = int(slash[1]), total
        if seen:
            found[quest["name"]] = list(seen)
        elif re.search(r"\b(completed|claimed)\b", block, re.I):
            found[quest["name"]] = [quest["total"] or 1] * 2
    return rod, found


# ---- building mastery.json ----
def plain(source):
    """Wiki source as the words the page shows."""
    def one(m):
        name, *more = [x.strip() for x in m[1].split("|")]
        given = dict(x.split("=", 1) for x in more if "=" in x)
        words = [x for x in more if "=" not in x]
        shown = given.get("text") or (words[0] if words else "")
        if name == "C$":
            return f"{int(re.sub(r"[^0-9]", "", shown) or 0):,} C$".replace(",", ".")
        if name == "Fish":
            attrs = given.get("attrs", "").strip().replace(",", " ")
            return (f"{given['x']} " if "x" in given else "") + " ".join(f"{attrs} {shown}".split())
        return (f"{given['x']} " if "x" in given else "") + shown + (given.get("ts", ""))
    source = re.sub(r"<ref.*?</ref>|<ref[^>]*/>", "", source)
    for _ in range(3):
        source = re.sub(r"\{\{([^{}]*)\}\}", one, source)
    source = re.sub(r"\[\[(?:[^\]|]*\|)?([^\]]*)\]\]", r"\1", source)
    return " ".join(re.sub(r"<[^>]+>|'''", " ", source).replace("&times;", "×").split())


def german(text, rod):
    """The regular ones: "Perfect Catch 50 Midas fish with the Midas Rod"."""
    m = re.fullmatch(r"(Perfect Catch|Catch|Sell|Appraise) (.+?)(?: with (?:the )?" + re.escape(rod) + r")?\.?", text)
    if not m:
        return None
    what = m[2]
    what = re.sub(r",? or ", " oder ", re.sub(r",? and ", " und ", what))
    what = re.sub(r"\bfish\b", "Fische", what)
    what = re.sub(r"\b(Mythical|Legendary|Exotic|Secret), (?=(?:Mythical|Legendary|Exotic|Secret)\b)", r"\1 oder ", what)
    what = re.sub(r"(\d),(\d{3})\b", r"\1.\2", what)
    way = f" mit {'der ' if re.search(chr(92) + "bRod" + chr(92) + "b", rod) else ''}{rod}" if "with" in text[len(m[1]):] and text.rstrip(".").endswith(rod) else ""
    return {"Perfect Catch": f"Fang {what}{way}, alle mit Perfect Catch", "Catch": f"Fang {what}{way}", "Sell": f"Verkauf {what}",
            "Appraise": f"Lass {what} schätzen (Appraiser)"}[m[1]]


def build():
    import build_data
    import urllib.parse
    import urllib.request
    ask = urllib.parse.urlencode({"action": "query", "list": "categorymembers", "cmlimit": 500, "cmtitle": "Category:Fishing Rods with Mastery", "format": "json"})
    req = urllib.request.Request("https://fischipedia.org/w/api.php?" + ask, headers={"User-Agent": "MasterlineHunter data build"})
    names = [m["title"] for m in json.load(urllib.request.urlopen(req, timeout=60))["query"]["categorymembers"] if m["ns"] == 0]
    data = json.loads((HERE / "data.json").read_text(encoding="utf-8"))
    fish = {i["name"] for i in data["items"] if i["kind"] == "fish"}
    rods, english, used = {}, [], set()
    for rod, page in sorted(build_data.wikitext(names).items()):
        section = re.search(r"\n==\s*Mastery\s*==(.*?)(?=\n==[^=]|\Z)", page, re.S)[1]
        field = lambda key: (m := re.search(rf"^\|{key}[ \t]*=[ \t]*(.*?)(?=\n\||\n\}}\}}|\Z)", section, re.S | re.M)) and m[1].strip() or ""
        quests = []
        for n in range(1, 9):
            if not field(f"name{n}"):
                continue
            source = field(f"desc{n}")
            text = plain(source)
            own = TEXTS.get(rod, {}).get(n)
            said = own or german(text, rod)
            if not said:
                english.append((rod, n, text))
            whole = own if rod in ("Lullaby", "Noiseform", "Halibut Harpoon") else text
            numbers = [int(x.replace(",", "")) for x in re.findall(r"(?<![\w.])\d[\d,]*", text)]
            here, rest = [], re.sub("|".join(map(re.escape, (rod, "Above The Clouds", "Abyssal Zenith", "Sunken Depths", "Crab Cage", "Seaweed", "vier Kristallen"))), " ", whole)
            for f in sorted(fish, key=len, reverse=True):  # the longest first, so "Ancient Orca" is not also an "Orca"
                rest, hits = re.subn(rf"(?<!\w){re.escape(f)}s?(?!\w)", "#", rest)
                here += [f] if hits else []
            if rod == "Lullaby" and n == 1:  # an effect, not the mutation
                rest = ""
            muts = [x for x in data["mutations"] if x not in SIZES and re.search(rf"(?<!\w){re.escape(x)}(?!\w)", rest)
                    and (re.search(r"\{\{[Mm]utation\|[^}]*" + re.escape(x), source) or re.search(r"attrs\s*=[^|}]*" + re.escape(x), source) or own == whole)]
            muts = [x for x in muts if not any(x != o and x in o for o in muts)]
            used |= set(muts)
            reward = plain(field(f"reward{n}"))
            quests.append({"name": plain(field(f"name{n}")), "text": said or text, "total": numbers[0] if len(numbers) == 1 else 0, "totals": numbers and sorted({*numbers, sum(numbers)}),
                           "fish": here, "mutations": muts, "reward": reward})
        level = re.sub(r"\D", "", field("level"))
        rods[rod] = {"level": int(level or 0), "grand": plain(field("reward_grand")), "quests": quests}
    print("still English, add to TEXTS:", *english, sep="\n  ")
    every = [i["name"] for i in data["items"] if i["kind"] == "rod"]
    print("not a rod of data.json:", [r for r in rods if r not in every])
    ways = {}
    for m in sorted(used):
        try:
            ways[m] = build_data.ways(m, every)
        except Exception as e:
            print("no page:", m, e)
    print("mutations without a way:", [m for m, w in ways.items() if not w])
    (HERE / "mastery.json").write_text(json.dumps({"rods": rods, "ways": ways}, ensure_ascii=False, indent=0), encoding="utf-8")
    print(len(rods), "rods,", sum(len(r["quests"]) for r in rods.values()), "quests")


if __name__ == "__main__":
    build()
