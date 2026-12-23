"""The fishing macro: looks at Fisch's reel bar and holds or lets go of the left mouse button.

It only sees the screen and only sends mouse and keyboard input, see game.py. Angler decides and knows neither, so it
can be tested with made-up bars and a made-up clock; Macro is the thread that connects it to the game.
"""
import ctypes
import threading
import time
from collections import namedtuple
from concurrent.futures import ThreadPoolExecutor

import mss
import mss.tools
import numpy as np

import game

# In 1080p: the track spans x 585-1362 and y 908-940; the bar is a little taller, the fish's line taller still.
# ponytail: other window sizes are scaled from that; if Fisch places its UI differently there, search for the track.
LEFT, TOP, WIDTH, HEIGHT = 585, 904, 777, 48
POWER = 760, 380, 420, 400  # left, top, width, height of where the power bar can be next to you
FPS = (30, 60, 120)
Reel = namedtuple("Reel", "bar fish width")  # centre of the bar, x of the fish or None, width of the bar


def runs(mask, gap=0):
    """[[start, end]] of the True stretches, joined over gaps of up to `gap`."""
    edges = np.flatnonzero(np.diff(np.concatenate(([0], mask.view(np.int8), [0]))))
    out = []
    for a, b in zip(edges[::2], edges[1::2]):
        if out and a - out[-1][1] <= gap:
            out[-1][1] = b
        else:
            out.append([a, b])
    return out


def read(img):
    """img: (HEIGHT, WIDTH, 3). None when no reel is on screen. Rods recolour the bar, so only contrast counts."""
    # Seven rows of the inside, the middle value of each column; a full median takes too long for 120 looks a second.
    inner = np.sort(img[9:34:4].max(axis=2), axis=0)[3].astype(np.int16)
    levels = np.sort(inner)
    track, bright = levels[WIDTH // 8], levels[WIDTH * 85 // 100]  # the bar is always more than 15 % wide
    if track > 125 or bright - track < 32:
        return None
    lit = inner > (track + bright) / 2
    wide = [r for r in runs(lit, gap=46) if 0.07 * WIDTH < r[1] - r[0] < 0.92 * WIDTH]  # arrows and line cut into it
    if len(wide) != 1:
        return None
    a, b = wide[0]
    outside = np.concatenate((lit[:max(0, a - 4)], lit[b + 4:]))
    if lit[a:b].mean() < 0.62 or (outside.size > 20 and outside.mean() > 0.12):
        return None
    # On the bar the fish is a line of another colour from top to bottom. Arrows and ornaments do not go all the way.
    rows = img[18:39:4, a:b].astype(np.int16)
    off = np.sort(np.abs(rows - np.median(rows[:, ::4], axis=1)[:, None]).max(axis=2), axis=0)[1]
    odd = off > 18
    odd[:7] = odd[-7:] = False
    marks = [r for r in runs(odd, gap=3) if 3 <= r[1] - r[0] <= 26]
    fish = None
    if marks:
        m = max(marks, key=lambda r: off[r[0]:r[1]].sum())
        fish = a + (m[0] + m[1]) / 2
    else:
        for r in runs(np.abs(inner - track) > 22):  # off the bar: a line on the track
            if 3 <= r[1] - r[0] <= 22 and (r[1] < a - 3 or r[0] > b + 3):
                fish = (r[0] + r[1]) / 2
    return Reel((a + b) / 2, fish, b - a)


def power(img, near=None):
    """How full the power bar is (0-1) and its x, or None. A thin box: black outline, green mark on top, white fill."""
    x0 = 0 if near is None else max(0, near - 40)
    part = img[:, x0:] if near is None else img[:, x0:near + 40]
    dark = part[::3].max(axis=2) < 48
    n = np.zeros(dark.shape[1], np.int16)
    best, end = n.copy(), n.copy()
    for y, row in enumerate(dark):  # the longest dark stretch of every column
        n = (n + 1) * row
        more = n > best
        best[more], end[more] = n[more], y
    lines = np.flatnonzero((best >= 24) & (best < 90))
    if len(lines) > 60:  # dark everywhere: no use, and slow
        return None
    for x in lines:
        for r in lines[(lines > x + 4) & (lines < x + 14)]:
            if abs(best[x] - best[r]) > 5 or abs(end[x] - end[r]) > 2 or best[x + 2:r - 1].max(initial=0) > 0.7 * best[x]:
                continue
            bottom, top = 3 * int(end[x]), 3 * int(end[x] - best[x] + 1)
            if not 9 < (bottom - top) / (r - x) < 32:
                continue
            mark = part[max(0, top - 12):top + 3, x + 3:r - 1].astype(np.int16)
            if (mark[..., 1] - np.maximum(mark[..., 0], mark[..., 2])).max(initial=0) < 25:
                continue
            white = np.median(part[top:bottom, x + 3:r - 1].min(axis=2), axis=1) > 135
            up = np.flatnonzero(~white[:-6])
            return (1 - (up[-1] + 1) / len(white) if len(up) else 1.0), x0 + int(x)
    return None


ARC = 205  # the strip that is looked at while reeling starts this far above the metronome's middle, which is at y 909
_turn = np.radians(np.arange(1, 180, 2))
_ring = [((ARC - r * np.sin(_turn)).round().astype(int), (WIDTH / 2 - r * np.cos(_turn)).round().astype(int)) for r in (137, 145, 153)]


class Metronome:
    """Lullaby: a pendulum over the reel. A click counts while it is over a light section of the black arc, else it costs.

    It swings like a real one, angle = 90 - 90 cos(phase). So from where it crosses the black, its beat is worked out and
    the click goes to the middle of its time over a section, as far from a miss as possible.
    """
    LAG = 0.04  # until a click arrives
    TURN = 2 * np.pi
    SPEEDS = np.arange(3, 13, 0.1)  # one swing takes 0.66 or 1.3 s
    CIRCLE = np.arange(0, 2 * TURN, 0.02)
    WINDOW, SURE = 1.6, 0.9

    def __init__(self):
        self.seen, self.points, self.last, self.before, self.hit = [], [], None, None, 0

    def look(self, img, now):
        """img: ARC rows above the middle and more below. None: no metronome. "hit": click now. "out": a click would miss."""
        light = np.sort([img[y, x].max(axis=1) for y, x in _ring], axis=0)[1] > 60
        self.seen = self.seen[-59:] + [light.copy()]
        section = np.mean(self.seen, axis=0) > 0.6  # the pendulum only comes by, a section stays
        section[:4], section[-6:] = section[4], section[-7]  # the reel's frame shines through at both ends
        moon = img[ARC - 90:ARC - 20:9, WIDTH // 2 - 55:WIDTH // 2 + 55:9].max(axis=2).mean()  # bright, inside the arc
        if len(self.seen) < 12 or not 0.35 < 1 - section.mean() < 0.9 or moon < 90:
            return None
        light[:4] = light[-6:] = False
        self.track(np.flatnonzero(light & ~np.convolve(section, np.ones(3), "same").astype(bool)), now)
        if len(self.points) < 8:
            return "out"
        # The beat that fits best to where it was seen. A stun fits none, then no click until it swings evenly again.
        t, phases = np.array(self.points).T
        fits = np.exp(1j * (phases - self.SPEEDS[:, None] * (t - now))).mean(axis=1)
        best = int(np.abs(fits).argmax())
        if t[-1] - t[0] < 0.3 or abs(fits[best]) < self.SURE:
            return "out"
        speed = self.SPEEDS[best]
        phase = np.angle(fits[best]) + speed * self.LAG
        over = section[(90 - 90 * np.cos(self.CIRCLE)).astype(int) // 2 % len(section)]
        middles = [self.CIRCLE[(a + b) // 2] for a, b in runs(over) if a > 0 and b < len(over)]
        since = min(now - self.before, 0.1) if self.before else 0
        passed = any((phase - m) % self.TURN < speed * since for m in middles)  # since the last look
        self.before = now
        if not passed or now - self.hit < 0.15:
            return "out"
        self.hit = now
        return "hit"

    def track(self, where, now):
        """Notes the phase when the pendulum is over the black and its direction is known."""
        if not len(where) or where[-1] - where[0] > 12:
            return
        at = 2 * where.mean() + 1
        before, self.last = self.last, (now, at)
        if not before or now - before[0] > 0.1 or abs(at - before[1]) < 0.5:
            return
        phase = np.arccos(1 - at / 90)
        if at < before[1]:
            phase = self.TURN - phase
        self.points = [p for p in self.points if now - p[0] < self.WINDOW] + [(now, phase)]


class Angler:
    """cast -> wait -> reel -> rest -> cast. step() returns what to do: "down", "up", "again" (up and down), "enter", "stop"."""
    CAST, CAST_MAX = 0.8, 1.5    # the power bar fills in 0.78 s; hold this long when it cannot be read, at most when it can
    PERFECT, FILL = 0.99, 1.25   # let go so that it stops there; how much it fills per second
    REST = 0.3                   # pause after a catch
    SHAKE_AFTER, SHAKE = 1.5, 0.06  # an instant bite shows its reel about 1.1 s after the cast; later it is a shake
    NO_BITE, TRIES = 15, 4       # cast again after this long; give up after so many in a row
    LOST, LONGEST = 0.45, 90     # the reel is over once unseen for this long; no fish takes longer than that
    SMOOTH = 0.012
    MIN_HOLD = 0.05              # Fisch ignores shorter taps

    def __init__(self, now, speeds=None, fps=60):
        self.lead = 0.07 + 2.5 / fps  # screen and input delay to make up for, tried out in the simulation
        self.fps, self.notes, self.beat = fps, [], None  # what happened, for the log
        self.held, self.held_at, self.freed_at = False, now, now
        self.push, self.pull = speeds or (3.0, 1.9)  # how fast the bar speeds up, track widths per s², learned while reeling
        self.empty, self.reels = 0, 0
        self.enter("cast", now)

    def enter(self, state, now):
        self.state, self.since, self.good, self.last = state, now, 0, None
        self.fill, self.looks, self.on, self.hits = 0.0, 0, 0, 0

    def hold(self, on, now):
        if on == self.held or (not on and self.state == "reel" and now - self.held_at < self.MIN_HOLD):
            return []
        self.held = on
        if on:
            self.held_at = now
        else:
            self.freed_at = now
        return ["down" if on else "up"]

    def step(self, now, seen):
        """seen: what read() says, while casting what power() says of the bar (0-1), or None."""
        return getattr(self, "_" + self.state)(now, seen, now - self.since)

    def _cast(self, now, fill, passed):
        if fill is not None:
            self.good, self.fill = self.good + 1, fill
        full = self.good >= 3 and fill is not None and fill + self.FILL * (0.03 + 0.5 / self.fps) >= self.PERFECT
        if not full and passed < (self.CAST_MAX if self.good >= 3 else self.CAST):
            return self.hold(True, now)
        self.notes.append(f"cast after {passed:.2f} s, " + (f"bar at {self.fill:.0%}" if self.good >= 3 else "bar not seen"))
        self.enter("wait", now)
        self.shaken = now
        return self.hold(False, now)

    def _wait(self, now, reel, passed):
        # Every reel starts with the fish in the middle of the bar in the middle of the track. Scenery does not.
        middle = reel and reel.fish and abs(reel.bar - WIDTH / 2) < 0.06 * WIDTH and abs(reel.fish - reel.bar) < 0.06 * WIDTH
        self.good = self.good + 1 if middle else 0
        if self.good >= 3:
            self.enter("reel", now)
            self.width, self.seen, self.fish = reel.width, now, reel.fish
            self.bar_v = self.fish_v = 0.0
            self.strange = 0
            self.notes.append(f"reel after {passed:.2f} s, bar {reel.width} px")
            return []
        if passed > self.NO_BITE:
            self.empty += 1
            self.notes.append("no bite")
            if self.empty >= self.TRIES:
                return ["stop"]
            self.enter("cast", now)
            return []
        if passed > self.SHAKE_AFTER and now - self.shaken > self.SHAKE:
            self.shaken = now
            return ["enter"]
        return []

    def _reel(self, now, reel, passed):
        if reel and abs(reel.width - self.width) > 0.35 * self.width:
            reel = None  # something else that looks like a bar
        if not reel:
            if now - self.seen < self.LOST and passed < self.LONGEST:
                return self.hold(False, now)
            self.empty, self.reels = 0, self.reels + 1
            self.notes.append(f"reel over after {passed:.1f} s, fish on the bar {self.on / max(1, self.looks):.0%}, {self.looks / max(0.1, passed):.0f} looks/s" + (f", {self.hits} beats" if self.hits else ""))
            self.enter("rest", now)
            return self.hold(False, now)
        self.seen, self.width = now, 0.9 * self.width + 0.1 * reel.width
        if reel.fish is not None:
            self.strange = self.strange + 1 if abs(reel.fish - self.fish) > 60 else 0
            if self.strange in (0, 3):  # a leap in a single picture is an arrow taken for the fish
                self.fish, self.strange = reel.fish, 0
        fish = self.fish
        self.looks, self.on = self.looks + 1, self.on + (abs(fish - reel.bar) <= reel.width / 2)
        if self.last and now > self.last[0]:
            t, bar, before = self.last
            dt, old = now - t, self.bar_v
            trust = 1 - 2 ** (-dt / self.SMOOTH)  # fewer looks: rely more on each
            self.bar_v += trust * ((reel.bar - bar) / dt - self.bar_v)
            self.fish_v += trust * ((fish - before) / dt - self.fish_v)
            self.learn((self.bar_v - old) / dt / WIDTH, reel, now)
        self.last = now, reel.bar, fish
        if not 0.06 < fish / WIDTH < 0.94:  # at a wall there is nothing to overshoot
            return self.steer(fish > WIDTH / 2, reel, now)
        # Where both are once the input arrives, and where the bar would stop if it braked from then on.
        speed = self.bar_v - self.fish_v
        brake = (self.pull if speed > 0 else self.push) * WIDTH
        gap = fish - reel.bar - speed * self.lead - speed * abs(speed) / (2 * brake)
        return self.steer(gap > 0 if abs(gap) > max(2, 0.04 * reel.width) else self.held, reel, now)

    def steer(self, on, reel, now):
        if self.beat is None:
            return self.hold(on, now)
        if self.beat == "hit":
            self.hits += 1
            was, self.held, self.held_at = self.held, True, now
            return ["again" if was else "down"]
        if on and not self.held and abs(self.fish - reel.bar) < 0.4 * reel.width:
            return []  # this click would miss the beat, and the fish can wait for the next one
        return self.hold(on, now)

    def learn(self, speedup, reel, now):
        if reel.bar - reel.width / 2 <= 3 or reel.bar + reel.width / 2 >= WIDTH - 3:
            return  # stopped by a wall
        if self.held and now - self.held_at > 0.08 and speedup > 0.9:
            self.push = min(max(self.push + 0.04 * (speedup - self.push), 1.2), 7.5)
        elif not self.held and now - self.freed_at > 0.08 and -speedup > 0.6:
            self.pull = min(max(self.pull + 0.04 * (-speedup - self.pull), 0.8), 4.7)

    def _rest(self, now, _reel, passed):
        if passed > self.REST:
            self.enter("cast", now)
        return []


def take(screen, area):
    img = np.asarray(screen.grab(area))[:, :, :3]
    return time.perf_counter(), img


class Macro(threading.Thread):
    """Fishes until stop() is called, Roblox is not in front any more or nothing bites. Then calls done(why)."""

    def __init__(self, done, speeds=None, fps=60, log=None):
        super().__init__(daemon=True)
        self.done, self.speeds, self.fps, self.log, self.ended = done, speeds, fps, log, threading.Event()
        self.reeling = False

    def stop(self):
        self.ended.set()

    def write(self, line):
        if self.log:
            with open(self.log, "a", encoding="utf-8") as f:
                f.write(f"{time.strftime('%H:%M:%S')} {line}\n")

    def run(self):
        why = "Macro aus."
        try:
            x, y, w, h = game.client()
            game.move(x + w / 2, y + h * 0.4)  # away from the overlay, or the clicks would land on it
            ctypes.windll.kernel32.SetThreadPriority(ctypes.c_void_p(-2), 2)  # this thread may not wait for the text recognition
            left, top, wide, high = POWER
            power_area = {"left": x + round(left * w / 1920), "top": y + round(top * h / 1080),
                          "width": round(wide * w / 1920), "height": round(high * h / 1080)}
            near = None
            high = TOP - 909 + ARC + HEIGHT
            area = {"left": x + round(LEFT * w / 1920), "top": y + round((909 - ARC) * h / 1080),
                    "width": round(WIDTH * w / 1920), "height": round(high * h / 1080)}
            rows = np.arange(high) * area["height"] // high
            columns = np.arange(WIDTH) * area["width"] // WIDTH
            angler = Angler(time.perf_counter(), self.speeds, self.fps)
            # A picture takes until the screen's next refresh. At 120 the next one is on its way while this one is read.
            with mss.MSS() as screen, ThreadPoolExecutor(1) as camera:
                shot = None
                while not self.ended.is_set():
                    begun = time.perf_counter()
                    if not game.active():
                        why = "Macro aus, weil Roblox nicht mehr vorne ist."
                        break
                    casting = angler.state == "cast"
                    want = power_area if casting else area
                    now, img = shot[1].result() if shot and shot[0] is want else take(screen, want)
                    shot = (want, camera.submit(take, screen, want)) if self.fps > 60 else None
                    if casting:
                        found = power(img, near)
                        near = found and found[1]
                        seen = found and found[0]
                    else:
                        if img.shape[:2] != (high, WIDTH):
                            img = img[rows][:, columns]
                        seen = read(img[TOP - 909 + ARC:])
                        if angler.state != "reel":
                            metronome = Metronome()
                        elif seen:
                            angler.beat = metronome.look(img, now)
                    todo = angler.step(now, seen)
                    self.reeling = angler.state == "reel"
                    for what in todo:
                        if what == "again":
                            game.hold(False)
                            time.sleep(0.02)
                            game.hold(True)
                        elif what in ("down", "up"):
                            game.hold(what == "down")
                        elif what != "stop":
                            game.press_enter()
                    if "stop" in todo:
                        why = f"Macro aus: {Angler.TRIES} Mal nichts gebissen. Hast du die Rod in der Hand und stehst am Wasser?"
                        break
                    for note in angler.notes:
                        self.write(note)
                        if note == "no bite" and self.log:  # to see afterwards what was in the way
                            full = camera.submit(screen.grab, screen.monitors[0]).result()
                            mss.tools.to_png(full.rgb, full.size, output=str(self.log.with_name("macro_no_bite.png")))
                    angler.notes.clear()
                    time.sleep(max(0.001, 1 / self.fps - (time.perf_counter() - begun)))  # finer than Event.wait
                if angler.reels:
                    self.speeds = [round(angler.push, 2), round(angler.pull, 2)]
        except Exception as e:
            why = f"Macro aus, Fehler: {e}"
        finally:
            game.hold(False)
            self.write(why)
            self.done(why)
