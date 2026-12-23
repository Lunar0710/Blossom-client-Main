"""The fishing macro: looks at Fisch's reel bar and holds or lets go of the left mouse button.

It only sees the screen and only sends mouse and keyboard input, see game.py. Angler decides and knows neither, so it
can be tested with made-up bars and a made-up clock; Macro is the thread that connects it to the game.
"""
import threading
import time
from collections import namedtuple

import mss
import numpy as np

import game

# In 1080p: the track spans x 585-1362 and y 908-940; the bar is a little taller, the fish's line taller still.
# ponytail: other window sizes are scaled from that; if Fisch places its UI differently there, search for the track.
LEFT, TOP, WIDTH, HEIGHT = 585, 904, 777, 48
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
    px = img.astype(np.int16)
    light = px.max(axis=2)
    inner = np.median(light[8:34], axis=0)
    track = np.percentile(inner, 12)
    if track > 105:
        return None
    lit = inner > max(track + 45, 1.6 * track)
    wide = [r for r in runs(lit, gap=46) if 0.07 * WIDTH < r[1] - r[0] < 0.92 * WIDTH]  # arrows and line cut into it
    if len(wide) != 1:
        return None
    a, b = wide[0]
    outside = np.concatenate((inner[:max(0, a - 4)], inner[b + 4:]))
    if lit[a:b].mean() < 0.62 or (outside.size > 20 and (outside > track + 45).mean() > 0.12):
        return None
    # On the bar the fish is a narrow line of another colour. The arrows are too, but they do not reach the bar's edge.
    band = px[34:38, a:b].mean(axis=0)
    usual = np.median(band, axis=0)
    off = np.abs(band - usual).max(axis=1)
    odd = off > 26
    odd[:7] = odd[-7:] = False
    marks = [r for r in runs(odd, gap=3) if 3 <= r[1] - r[0] <= 22]
    fish = None
    if marks:
        m = max(marks, key=lambda r: off[r[0]:r[1]].sum())
        fish = a + (m[0] + m[1]) / 2
    else:
        for r in runs(np.median(light[10:32], axis=0) > track + 22):  # off the bar: a lighter line on the track
            if 3 <= r[1] - r[0] <= 22 and (r[1] < a - 3 or r[0] > b + 3):
                fish = (r[0] + r[1]) / 2
    return Reel((a + b) / 2, fish, b - a)


class Angler:
    """cast -> wait -> reel -> rest -> cast. step() returns what to do: "down", "up", "enter", "navigation", "stop"."""
    CAST, REST = 0.42, 0.7       # hold this long, the power bar is about full; pause after a catch
    SHAKE_AFTER, SHAKE = 2.5, 0.06  # good rods bite at once and need no shaking
    NO_BITE, TRIES = 25, 4       # cast again after this long; give up after so many in a row
    LOST, LONGEST = 0.45, 90     # the reel is over once unseen for this long; no fish takes longer than that
    LEAD, MIN_HOLD = 0.09, 0.05  # screen and input delay to make up for; Fisch ignores shorter taps

    def __init__(self, now, speeds=None):
        self.held, self.held_at, self.freed_at = False, now, now
        self.push, self.pull = speeds or (3.0, 1.9)  # how fast the bar speeds up, track widths per s², learned while reeling
        self.navigation, self.empty, self.reels = False, 0, 0
        self.enter("cast", now)

    def enter(self, state, now):
        self.state, self.since, self.good, self.last = state, now, 0, None

    def hold(self, on, now):
        if on == self.held or (not on and self.state == "reel" and now - self.held_at < self.MIN_HOLD):
            return []
        self.held = on
        if on:
            self.held_at = now
        else:
            self.freed_at = now
        return ["down" if on else "up"]

    def leave_navigation(self):
        was, self.navigation = self.navigation, False
        return ["navigation"] if was else []

    def step(self, now, reel):
        return getattr(self, "_" + self.state)(now, reel, now - self.since)

    def _cast(self, now, _reel, passed):
        if passed < self.CAST:
            return self.hold(True, now)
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
            return self.leave_navigation()  # its keys would get in the way
        if passed > self.NO_BITE:
            self.empty += 1
            if self.empty >= self.TRIES:
                return self.leave_navigation() + ["stop"]
            self.enter("cast", now)
            return self.leave_navigation()
        if passed > self.SHAKE_AFTER and now - self.shaken > self.SHAKE:
            self.shaken = now
            if not self.navigation:
                self.navigation = True
                return ["navigation"]
            return ["enter"]
        return []

    def _reel(self, now, reel, passed):
        if reel and abs(reel.width - self.width) > 0.35 * self.width:
            reel = None  # something else that looks like a bar
        if not reel:
            if now - self.seen < self.LOST and passed < self.LONGEST:
                return self.hold(False, now)
            self.empty, self.reels = 0, self.reels + 1
            self.enter("rest", now)
            return self.hold(False, now)
        self.seen, self.width = now, 0.9 * self.width + 0.1 * reel.width
        fish = self.fish = self.fish if reel.fish is None else reel.fish
        if self.last and now > self.last[0]:
            t, bar, before = self.last
            dt, old = now - t, self.bar_v
            self.bar_v += 0.5 * ((reel.bar - bar) / dt - self.bar_v)
            self.fish_v += 0.5 * ((fish - before) / dt - self.fish_v)
            self.learn((self.bar_v - old) / dt / WIDTH, reel, now)
        self.last = now, reel.bar, fish
        if not 0.06 < fish / WIDTH < 0.94:  # at a wall there is nothing to overshoot
            return self.hold(fish > WIDTH / 2, now)
        # Where both are once the input arrives, and where the bar would stop if it braked from then on.
        speed = self.bar_v - self.fish_v
        brake = (self.pull if speed > 0 else self.push) * WIDTH
        gap = fish - reel.bar - speed * self.LEAD - speed * abs(speed) / (2 * brake)
        return self.hold(gap > 0, now) if abs(gap) > max(2, 0.04 * reel.width) else []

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


class Macro(threading.Thread):
    """Fishes until stop() is called, Roblox is not in front any more or nothing bites. Then calls done(why)."""

    def __init__(self, done, speeds=None):
        super().__init__(daemon=True)
        self.done, self.speeds, self.ended = done, speeds, threading.Event()

    def stop(self):
        self.ended.set()

    def run(self):
        why = "Macro aus."
        try:
            x, y, w, h = game.client()
            game.move(x + w / 2, y + h * 0.4)  # away from the overlay, or the clicks would land on it
            area = {"left": x + round(LEFT * w / 1920), "top": y + round(TOP * h / 1080),
                    "width": round(WIDTH * w / 1920), "height": round(HEIGHT * h / 1080)}
            rows = np.arange(HEIGHT) * area["height"] // HEIGHT
            columns = np.arange(WIDTH) * area["width"] // WIDTH
            angler = Angler(time.perf_counter(), self.speeds)
            with mss.MSS() as screen:
                while not self.ended.is_set():
                    begun = time.perf_counter()
                    if not game.active():
                        why = "Macro aus, weil Roblox nicht mehr vorne ist."
                        break
                    img = np.asarray(screen.grab(area))[rows][:, columns, :3]
                    todo = angler.step(time.perf_counter(), read(img))
                    for what in todo:
                        if what in ("down", "up"):
                            game.hold(what == "down")
                        elif what != "stop":
                            game.press(what)
                    if "stop" in todo:
                        why = f"Macro aus: {Angler.TRIES} Mal nichts gebissen. Hast du die Rod in der Hand und stehst am Wasser?"
                        break
                    self.ended.wait(max(0.001, 1 / 90 - (time.perf_counter() - begun)))
                if angler.reels:
                    self.speeds = [round(angler.push, 2), round(angler.pull, 2)]
                if angler.navigation and game.active():
                    game.press("navigation")
        except Exception as e:
            why = f"Macro aus, Fehler: {e}"
        finally:
            game.hold(False)
            self.done(why)
