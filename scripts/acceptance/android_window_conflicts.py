"""Drive an isolated emulator running sample-debug, preserving its original display settings."""
import struct
import sys
import time

from interactions import ACTIVITY, Page
from sample_driver import Android, DriverError


class Emulator(Android):
    def dump(self, compressed=False):
        # Retry only a killed tree reader. Never repeat an input or a failed assertion.
        for attempt in range(3):
            try:
                return super().dump(compressed)
            except DriverError as error:
                if "dump tree: exit 137" not in str(error) or attempt == 2:
                    raise
                time.sleep(1)


def verify(ok, description):
    if not ok:
        raise RuntimeError(description)
    print("PASS", description, flush=True)


def main(serial):
    if not serial.startswith("emulator-"):
        raise ValueError("Use a disposable Android emulator")
    p = Page(Emulator(serial))

    def shell(*args):
        return p.d.adb("shell", *map(str, args), what=str(args)).decode().strip()

    def nested():
        p.d.launch("bottomsheet", "light")
        p.d.wait_ready("BottomSheet", timeout=60)
        p.tap("嵌套面板")
        p.tap("打开内层确认框")
        verify(p.shown("关闭确认框？"), "child dialog opened")

    nested()
    shell("input", "keyevent", "HOME")
    time.sleep(1)
    shell("am", "start", "-W", "--activity-single-top", "-n", ACTIVITY)
    verify(p.wait(lambda: p.shown("关闭确认框？")), "background preserves dialog")
    p.back()
    labels = [label for label, _ in p.labels()]
    verify("打开内层确认框" in labels and "关闭确认框？" not in labels, "Back returns to sheet")
    p.back()
    verify(p.shown("确认框关闭 1 次，面板关闭 1 次"), "one dismissal per layer")

    p.d.launch("swipecell", "light")
    p.d.wait_ready("SwipeCell", timeout=60)
    row = p.find("单操作")
    verify(row is not None, "swipe row present")
    width, _ = p.size()
    y = (row[1] + row[3]) // 2

    def red_pixels():
        # The delete button stays mounted under the row. Test its actual exposure.
        data = p.d.adb("exec-out", "screencap", what="read swipe strip")
        w, h, fmt = struct.unpack_from("<III", data)
        start = len(data) - w * h * 4
        if w != width or fmt not in (1, 2) or start not in (12, 16):
            raise RuntimeError("Expected portrait RGBA/RGBX display")
        strip = data[start + 4 * (y * w + w // 2):start + 4 * (y + 1) * w]
        return sum(r > 150 and r - g > 70 for r, g in zip(strip[::4], strip[1::4]))

    initial = red_pixels()
    shell("input", "swipe", width * 85 // 100, y, width // 8, y, 1800)
    verify(p.wait(lambda: red_pixels() > initial + 30, timeout=15), "delete exposed")
    p.back()
    verify(p.wait(lambda: red_pixels() <= initial + 5, timeout=15) and p.shown("单操作"), "Back closes row without deleting or popping")

    nested()
    rotation = shell("wm", "user-rotation").split()
    if rotation and rotation[0] in ("free", "lock"):
        try:
            shell("wm", "user-rotation", "lock", "1")
            time.sleep(2)
            tree = p.d.dump()
            verify(tree.get("rotation") == "1" and p.shown("关闭确认框？"),
                   "child preserved through system rotation")
        finally:
            shell("wm", "user-rotation", *rotation)
        time.sleep(2)
    size = shell("wm", "size")
    original = size.split()[-1] if "Override size:" in size else "reset"
    try:
        for dimensions in ("1800x1080", "820x1400"):
            shell("wm", "size", dimensions)
            time.sleep(2)
            verify(p.shown("关闭确认框？"), "child preserved after resize to " + dimensions)
    finally:
        shell("wm", "size", original)
    time.sleep(2)
    p.back()
    verify(p.shown("打开内层确认框"), "parent restored after resize")


if __name__ == "__main__":
    main(sys.argv[1])
