"""Finds the Roblox window and sends it mouse and keyboard input for the automatic check.

Input goes through Windows SendInput like from a real mouse. Nothing is read from or written to the game itself.
"""
import ctypes
import time
from ctypes import wintypes

user32 = ctypes.WinDLL("user32")
kernel32 = ctypes.WinDLL("kernel32")
for f in (user32.GetForegroundWindow, user32.MonitorFromWindow, kernel32.OpenProcess):
    f.restype = ctypes.c_void_p
KEYS = {"enter": 0x1C, "navigation": 0x2B}  # Roblox goes by the place of a key: 0x2B is its backslash, on a German keyboard #
KEY_H, WHEEL, LEFT_DOWN, LEFT_UP, MOVE = 0x23, 0x0800, 0x0002, 0x0004, 0x0001


class _Mouse(ctypes.Structure):
    _fields_ = [("dx", wintypes.LONG), ("dy", wintypes.LONG), ("data", wintypes.DWORD), ("flags", wintypes.DWORD),
                ("time", wintypes.DWORD), ("extra", ctypes.c_void_p)]


class _Key(ctypes.Structure):
    _fields_ = [("vk", wintypes.WORD), ("scan", wintypes.WORD), ("flags", wintypes.DWORD), ("time", wintypes.DWORD),
                ("extra", ctypes.c_void_p)]


class _Either(ctypes.Union):
    _fields_ = [("mouse", _Mouse), ("key", _Key)]


class _Input(ctypes.Structure):
    _fields_ = [("type", wintypes.DWORD), ("u", _Either)]


def _program(hwnd):
    """File name of the program a window belongs to; Voidstrap and Bloxstrap rename the window itself."""
    pid = wintypes.DWORD()
    user32.GetWindowThreadProcessId(ctypes.c_void_p(hwnd), ctypes.byref(pid))
    handle = kernel32.OpenProcess(0x1000, False, pid.value)  # may only ask for the name
    if not handle:
        return ""
    size, buf = wintypes.DWORD(1024), ctypes.create_unicode_buffer(1024)
    ok = kernel32.QueryFullProcessImageNameW(ctypes.c_void_p(handle), 0, buf, ctypes.byref(size))
    kernel32.CloseHandle(ctypes.c_void_p(handle))
    return buf.value.rsplit("\\", 1)[-1].lower() if ok else ""


def active():
    return _program(user32.GetForegroundWindow()) == "robloxplayerbeta.exe"


def window():
    found = []

    @ctypes.WINFUNCTYPE(wintypes.BOOL, ctypes.c_void_p, wintypes.LPARAM)
    def visit(hwnd, _):
        if user32.IsWindowVisible(ctypes.c_void_p(hwnd)) and _program(hwnd) == "robloxplayerbeta.exe":
            found.append(hwnd)
        return True
    user32.EnumWindows(visit, 0)
    return found[0] if found else None


def monitor():
    """(left, top) of the monitor the game is on, in real pixels."""
    class Info(ctypes.Structure):
        _fields_ = [("size", wintypes.DWORD), ("area", wintypes.RECT), ("work", wintypes.RECT), ("flags", wintypes.DWORD)]
    hwnd = window()
    if not hwnd:
        return 0, 0
    info = Info(size=ctypes.sizeof(Info))
    user32.GetMonitorInfoW(ctypes.c_void_p(user32.MonitorFromWindow(ctypes.c_void_p(hwnd), 2)), ctypes.byref(info))
    return info.area.left, info.area.top


def client():
    """(left, top, width, height) of what the game draws, in real pixels."""
    hwnd, r, p = ctypes.c_void_p(window()), wintypes.RECT(), wintypes.POINT()
    if not user32.GetClientRect(hwnd, ctypes.byref(r)) or not r.right:
        raise OSError("Roblox-Fenster nicht gefunden")
    user32.ClientToScreen(hwnd, ctypes.byref(p))
    return p.x, p.y, r.right, r.bottom


def focus():
    hwnd = window()
    if hwnd:
        if user32.IsIconic(ctypes.c_void_p(hwnd)):
            user32.ShowWindow(ctypes.c_void_p(hwnd), 9)
        user32.SetForegroundWindow(ctypes.c_void_p(hwnd))
    return bool(hwnd)


def _mouse(flags, data=0, dx=0):
    i = _Input(type=0)
    i.u.mouse = _Mouse(dx, 0, data & 0xFFFFFFFF, flags, 0, None)
    user32.SendInput(1, ctypes.byref(i), ctypes.sizeof(i))


def _press(scan, hold=0.03, extended=0):
    for flags in (0x0008 | extended, 0x000A | extended):  # scan code down, up
        i = _Input(type=1)
        i.u.key = _Key(0, scan, flags, 0, None)
        user32.SendInput(1, ctypes.byref(i), ctypes.sizeof(i))
        time.sleep(hold)


def press_h():
    _press(KEY_H)


def press(name):
    _press(KEYS[name], hold=0.015)


def hold(down):
    _mouse(LEFT_DOWN if down else LEFT_UP)


def clear_field(x, y):
    """Clicks into a text field and deletes what is in it."""
    click(x, y)
    time.sleep(0.1)
    _press(0x4F, extended=1)  # End
    for _ in range(40):
        _press(0x0E, hold=0.004)  # Backspace


def move(x, y):
    user32.SetCursorPos(int(x), int(y))
    _mouse(MOVE, dx=1)  # Roblox only notices real movement
    _mouse(MOVE, dx=-1)
    time.sleep(0.02)


def click(x, y):
    move(x, y)
    _mouse(LEFT_DOWN)
    time.sleep(0.03)
    _mouse(LEFT_UP)


def wheel(notches):
    for _ in range(abs(notches)):
        _mouse(WHEEL, 120 if notches > 0 else -120)
        time.sleep(0.015)


def cursor():
    p = wintypes.POINT()
    user32.GetCursorPos(ctypes.byref(p))
    return p.x, p.y
