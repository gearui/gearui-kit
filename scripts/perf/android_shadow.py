"""Compare Android Card and Performance pixels on the dedicated R4 emulator.

Capture each installed build into a separate directory. The Performance startup
timer is dynamic, so exclude its text row only on that page.
"""
import argparse
import hashlib
import json
from pathlib import Path
import struct
import time

PAGES = (("card", "Card", "light"), ("card", "Card", "dark"),
         ("runtime-performance", "Performance", "light"))
WIDTH, HEIGHT = 1080, 2400
STRIDE = WIDTH * 4


def capture(serial, destination):
    from android_frames import Android

    device = Android(serial)
    if device.density != 2.625 or device.describe()["build"] != "release":
        raise ValueError("Expected the 420 dpi benchmark sample")
    destination.mkdir()
    for page, title, theme in PAGES:
        device.launch(page, theme)
        device.wait_ready(title)
        time.sleep(1)
        raw = device.adb("exec-out", "screencap", what="capture shadow")
        if (struct.unpack_from("<III", raw) != (WIDTH, HEIGHT, 1) or
                len(raw) - STRIDE * HEIGHT not in (12, 16)):
            raise ValueError("Expected a 1080x2400 RGBA screenshot")
        (destination / f"{page}-{theme}.rgba").write_bytes(raw[-STRIDE * HEIGHT:])


def region(path, page):
    raw = path.read_bytes()
    if len(raw) != STRIDE * HEIGHT:
        raise ValueError("Unexpected screenshot length")
    if page == "runtime-performance":
        return raw[100 * STRIDE:630 * STRIDE] + raw[665 * STRIDE:-100 * STRIDE]
    return raw[100 * STRIDE:-100 * STRIDE]


def difference(a, b):
    if not a or len(a) != len(b) or len(a) % 4:
        raise ValueError("Expected two equally sized RGBA buffers")
    changed = total = peak = 0
    if a != b:
        for i in range(0, len(a), 4):
            if a[i:i + 4] != b[i:i + 4]:
                changed += 1
                for j in range(i, i + 4):
                    delta = abs(a[j] - b[j])
                    total += delta
                    peak = max(peak, delta)
    return dict(pixels=len(a) // 4, changed=changed, max_channel_delta=peak,
                mean_absolute_channel_delta=round(total / len(a), 6),
                before_sha256=hashlib.sha256(a).hexdigest(), after_sha256=hashlib.sha256(b).hexdigest())


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    take = commands.add_parser("capture")
    take.add_argument("serial")
    take.add_argument("directory", type=Path)
    compare = commands.add_parser("compare")
    compare.add_argument("before", type=Path)
    compare.add_argument("after", type=Path)
    args = parser.parse_args()
    if args.command == "capture":
        capture(args.serial, args.directory)
    else:
        result = {}
        for route, _, mode in PAGES:
            name = f"{route}-{mode}.rgba"
            result[name] = difference(region(args.before / name, route), region(args.after / name, route))
        print(json.dumps(result, indent=2))
