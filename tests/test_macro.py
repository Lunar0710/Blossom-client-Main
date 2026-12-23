"""The macro against real pictures of the reel and against a simulated bar (physics measured in a recording)."""
import math
import random
import sys
import unittest
from pathlib import Path

import numpy as np
from PySide6.QtGui import QImage

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT))
from macro import ARC, FPS, HEIGHT, WIDTH, Angler, Metronome, Reel, _ring, power, read  # noqa: E402


def picture(name):
    img = QImage(str(ROOT / "tests" / name)).convertToFormat(QImage.Format_RGB888)
    return np.frombuffer(img.constBits(), np.uint8).reshape(HEIGHT, img.bytesPerLine())[:, :3 * WIDTH].reshape(HEIGHT, WIDTH, 3)


def simulate(fish_at, accel=(2400, 1500), bar=157, seconds=12, fps=90):
    """Share of the time the fish is on the bar. The macro sees one frame late and its input lands one frame later."""
    rnd, a = random.Random(1), Angler(0, fps=fps)
    a.enter("wait", 0)
    for _ in range(3):
        a.step(0, Reel(WIDTH / 2, WIDTH / 2, bar))
    assert a.state == "reel"
    x, v, held, coming, on, total = WIDTH / 2, 0, False, [], 0, 0
    seen = x, fish_at(0)
    for n in range(1, seconds * fps):
        t, fish = n / fps, fish_at(n / fps)
        if t > 1.7:  # it starts frozen
            v = max(-1000, min(700, v + (accel[0] if held else -accel[1]) / fps))
            x += v / fps
            if not bar / 2 < x < WIDTH - bar / 2:
                x, v = min(max(x, bar / 2), WIDTH - bar / 2), 0
        todo = a.step(t, Reel(seen[0] + rnd.uniform(-1, 1), seen[1] + rnd.uniform(-1, 1), bar))
        seen = x, fish
        for what in coming:
            held = what == "down"
        coming = todo
        if t > 2.5:
            total += 1
            on += abs(fish - x) <= bar / 2
    return on / total


class See(unittest.TestCase):
    def test_real_pictures(self):
        green, white = read(picture("reel_green.png")), read(picture("reel_white.png"))
        self.assertAlmostEqual(green.width, 470, delta=8)
        self.assertLess(abs(white.fish - white.bar), 8)
        self.assertGreater(green.bar - green.fish, 25)  # left of the middle, and not the arrow on the right
        none = read(picture("reel_none.png"))
        self.assertTrue(none is None or abs(none.bar - WIDTH / 2) > 0.06 * WIDTH)


    def test_power_bar(self):
        for name, fill in (("power_38.png", 0.38), ("power_full.png", 0.99)):
            img = QImage(str(ROOT / "tests" / name)).convertToFormat(QImage.Format_RGB888)
            px = np.frombuffer(img.constBits(), np.uint8).reshape(img.height(), img.bytesPerLine())[:, :3 * img.width()]
            px = px.reshape(img.height(), img.width(), 3)
            found = power(px)
            self.assertAlmostEqual(found[0], fill, delta=0.04)
            self.assertEqual(power(px, found[1]), found)
        self.assertIsNone(power(np.zeros((400, 420, 3), np.uint8)))


class Reeling(unittest.TestCase):
    def test_stays_on_the_fish(self):
        middle = WIDTH / 2
        slow = lambda t: middle + 250 * math.sin(t * 0.7) + 60 * math.sin(t * 2.3)
        fast = lambda t: middle + 300 * math.sin(t * 1.6) * math.cos(t * 0.45) + 40 * math.sin(t * 5)
        for fps in FPS:
            with self.subTest(fps=fps):
                self.assertGreater(simulate(slow, fps=fps), 0.95)
                self.assertGreater(simulate(fast, fps=fps), 0.65 if fps == 30 else 0.9)
                self.assertGreater(simulate(slow, accel=(1500, 2200), fps=fps), 0.9)
        self.assertGreater(simulate(lambda t: 20), 0.95)
        self.assertGreater(simulate(lambda t: WIDTH - 20), 0.95)


class Lullaby(unittest.TestCase):
    """Swing times and sections measured in the wiki's recordings of the six modes."""

    def play(self, swing, sections, fps, bar=427):
        a, metronome = Angler(0, fps=fps), Metronome()
        a.enter("wait", 0)
        for _ in range(3):
            a.step(0, Reel(WIDTH / 2, WIDTH / 2, bar))
        pendulum = lambda t: 90 - 90 * math.cos(2 * math.pi * t / swing)
        fish = lambda t: WIDTH / 2 + 250 * math.sin(t * 0.7) + 60 * math.sin(t * 2.3)
        over = lambda angle: any(p <= angle <= q for p, q in sections)
        x, v, held, coming, on, total, clicks = WIDTH / 2, 0, False, [], 0, 0, []
        seen = x, x, 0
        for n in range(1, 15 * fps):
            t = n / fps
            if t > 1.7:
                v = max(-1000, min(700, v + (2400 if held else -1500) / fps))
                x += v / fps
                if not bar / 2 < x < WIDTH - bar / 2:
                    x, v = min(max(x, bar / 2), WIDTH - bar / 2), 0
            img = np.zeros((ARC + 48, WIDTH, 3), np.uint8)
            img[ARC - 90:ARC, WIDTH // 2 - 60:WIDTH // 2 + 60] = 200
            for ys, xs in _ring:
                for k in range(90):
                    if over(2 * k + 1) or abs(2 * k + 1 - seen[2]) < 5:
                        img[ys[k], xs[k]] = 200
            a.beat = metronome.look(img, t)
            todo = a.step(t, Reel(seen[0], seen[1], bar))
            seen = x, fish(t), pendulum(t)
            for what in coming:
                if what != "up" and t > 2:
                    clicks.append(over(pendulum(t)))
                held = what != "up"
            coming = todo
            if t > 2.5:
                total += 1
                on += abs(fish(t) - x) <= bar / 2
        return on / total, clicks

    def test_modes(self):
        for name, swing, sections, passes in (("Prismatic", 0.66, [(0, 20), (160, 180)], 2), ("Fortuitous", 0.66, [(90, 180)], 1),
                                              ("Strengthening", 1.32, [(76, 104)], 2), ("Resistant", 1.32, [(0, 20), (76, 104), (160, 180)], 4)):
            with self.subTest(mode=name):
                on, clicks = self.play(swing, sections, 60)
                self.assertGreater(on, 0.9)
                self.assertGreater(clicks.count(True), 0.85 * 13 / swing * passes)
                self.assertLess(clicks.count(False), 4)


class Cycle(unittest.TestCase):
    def run_until(self, a, t, end, reel=None):
        did = []
        while t < end:
            did += a.step(t, reel)
            t += 0.01
        return did

    def test_catch_and_cast_again(self):
        a, middle = Angler(0), Reel(WIDTH / 2, WIDTH / 2, 400)
        self.assertEqual(self.run_until(a, 0, 1), ["down", "up"])
        self.run_until(a, 1, 3, middle)
        self.assertEqual(a.state, "reel")
        self.run_until(a, 3, 3.3, Reel(60, 50, 110))  # scenery that looks like a bar
        self.assertEqual(a.state, "reel")
        self.run_until(a, 3.3, 3.6)
        self.assertEqual((a.state, a.held, a.reels), ("rest", False, 1))
        self.assertIn("down", self.run_until(a, 3.6, 4.5))

    def test_perfect_cast(self):
        for fps in FPS:  # the bar shows up 0.1 s after the press and is full 0.78 s later
            a, n = Angler(0, fps=fps), 0
            while a.state == "cast":
                n += 1
                t = n / fps
                a.step(t, (t - 0.1) * 1.28 if t > 0.1 else None)
            self.assertAlmostEqual((t + 0.04 - 0.1) * 1.28, 1, delta=0.06)

    def test_no_enter_before_an_instant_bite(self):
        self.assertNotIn("enter", self.run_until(Angler(0), 0, Angler.CAST + 1.4))

    def test_no_bite(self):
        a = Angler(0)
        did = self.run_until(a, 0, 120)
        self.assertEqual(did.count("down"), did.count("up"))
        self.assertEqual(did.count("down"), Angler.TRIES)
        self.assertGreater(did.count("enter"), 100)
        self.assertIn("stop", did)


if __name__ == "__main__":
    unittest.main()
