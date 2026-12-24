"""Looks for a newer version before every start and installs it by itself; progress and settings (in %APPDATA%) stay.

version.json on the dist branch says {"version", "file", "sha256"}. The zip is downloaded, checked against the sha256
and unpacked to a temp folder; a small PowerShell step waits for the app to close, copies the files and starts it again.
"""
import hashlib
import json
import os
import subprocess
import sys
import tempfile
import urllib.request
import zipfile
from pathlib import Path

DIST_URL = "https://raw.githubusercontent.com/Lunar0710/Blossom-client-Main/masterline-hunter-dist/"


def parse(version):
    core, _, pre = version.partition("-")
    return tuple(int(x) for x in core.split(".")), not pre, pre  # 1.0.0 beats 1.0.0-beta


def check(current, timeout=4):
    """The entry in version.json if it is newer than `current`, else None; also when offline or nothing is published."""
    try:
        with urllib.request.urlopen(DIST_URL + "version.json", timeout=timeout) as r:
            info = json.loads(r.read().decode("utf-8-sig"))
        return info if parse(info["version"]) > parse(current) else None
    except (OSError, ValueError, KeyError):
        return None


def install(info, progress, app_dir=None):
    """Prepares the update; afterwards the app has to close, the helper does the rest and starts the new version."""
    app_dir = app_dir or Path(sys.executable).parent
    temp = Path(tempfile.mkdtemp(prefix="masterline-hunter-"))
    digest = hashlib.sha256()
    with urllib.request.urlopen(DIST_URL + info["file"], timeout=30) as r, open(temp / "update.zip", "wb") as f:
        total, done = int(r.headers.get("Content-Length") or 0), 0
        while chunk := r.read(1 << 16):
            f.write(chunk)
            digest.update(chunk)
            done += len(chunk)
            if total:
                progress(100 * done // total)
    if digest.hexdigest() != info["sha256"].lower():
        raise ValueError("Die Prüfsumme stimmt nicht")
    with zipfile.ZipFile(temp / "update.zip") as z:
        z.extractall(temp / "new")
    exe = Path(app_dir) / "MasterlineHunter.exe"
    if not (temp / "new" / exe.name).exists():
        raise ValueError("Im Update fehlt die App")
    q = lambda path: "'" + str(path).replace("'", "''") + "'"
    (temp / "apply.ps1").write_text(
        f"Wait-Process -Id {os.getpid()} -Timeout 30 -ErrorAction SilentlyContinue\n"
        f"robocopy {q(temp / 'new')} {q(app_dir)} /E /R:5 /W:1 | Out-Null\n"
        f"Start-Process {q(exe)}\n"
        f"Remove-Item -LiteralPath {q(temp / 'new')} -Recurse -Force\n", encoding="utf-8-sig")
    subprocess.Popen(["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-WindowStyle", "Hidden", "-File", str(temp / "apply.ps1")],
                     creationflags=subprocess.CREATE_NO_WINDOW)
