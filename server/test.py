"""Runs the real worker on this PC: python server/test.py <path to wrangler.cmd>"""
import json
import subprocess
import sys
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
import keys  # noqa: E402

AT = "http://127.0.0.1:8798"


def call(key, pc):
    try:
        with urllib.request.urlopen(urllib.request.Request(AT, json.dumps({"key": key, "pc": pc}).encode()), timeout=10) as r:
            return json.load(r)
    except urllib.error.HTTPError as e:
        return json.load(e)


mine, other = keys.Ed25519PrivateKey.generate(), keys.Ed25519PrivateKey.generate()
dev = subprocess.Popen([sys.argv[1], "dev", "--port", "8798", "--var", "PUBLIC:" + keys._raw_public(mine)], cwd=HERE,
                       stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL, stderr=subprocess.STDOUT)
try:
    for _ in range(50):
        try:
            urllib.request.urlopen(AT, timeout=2)
            break
        except OSError:
            time.sleep(1)
    A, B = "AAAA-AAAA", "BBBB-BBBB"
    key = keys.make(mine, 0)
    assert call(key, A) == {"ok": True}
    assert call(key, B) == {"ok": False, "why": "other"}
    assert call(key, A) == {"ok": True}
    data = keys.struct.pack(">BI4s5s", 2, 0, b"abcd", b"12345")  # a key of 0.2.2
    old = "MH-" + keys.base64.urlsafe_b64encode(data + mine.sign(data)).decode().rstrip("=")
    assert call(old, B)["ok"] and not call(old, A)["ok"]
    assert call(keys.make(mine, 60, now=time.time() - 99), A)["why"] == "expired"
    for bad, pc in ((keys.make(other, 0), A), ("MH-", A), ("", A), (None, A), (keys.make(mine, 0), "x"), (keys.make(mine, 0), None)):
        assert call(bad, pc) == {"ok": False, "why": "key"}, (bad, pc)
    race = keys.make(mine, 0)  # many PCs at the same moment: one winner
    with ThreadPoolExecutor(8) as pool:
        won = list(pool.map(lambda n: call(race, f"AAAA-AAA{'ABCDEFGH'[n]}")["ok"], range(8)))
    assert sum(won) == 1, won
    print("OK")
finally:
    subprocess.run(["taskkill", "/T", "/F", "/PID", str(dev.pid)], capture_output=True)  # only the one started here
