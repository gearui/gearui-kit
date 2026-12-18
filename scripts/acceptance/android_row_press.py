"""Check a light-theme CellGroup press on the sample home screen (portrait RGBA display)."""
import argparse
import struct
import subprocess
import time

from sample_driver import Android, DriverError


def colors(device, x, positions):
    raw = device.adb("exec-out", "screencap", what="capture row press")
    width, height, fmt = struct.unpack_from("<III", raw)
    header = len(raw) - width * height * 4
    if fmt != 1 or header not in (12, 16):
        raise DriverError("Expected a packed RGBA_8888 screen capture")
    result = []
    for y in positions:
        if not (0 <= y < height and 0 <= x < width):
            raise DriverError("Row outside the captured viewport")
        offset = header + 4 * (width * y + x)
        result.append(raw[offset:offset + 3].hex())
    return result


def check(device):
    device.launch("home", "light")
    deadline = time.monotonic() + 20
    while time.monotonic() < deadline:
        rows = {name.split(",")[0]: bounds for name, bounds in device.nodes()}
        if all(name in rows for name in ("Button", "ButtonGroup", "FabMenu")):
            break
    else:
        raise DriverError("Expected the first three cells of the component index")
    left, top, right, bottom = rows["ButtonGroup"]
    x, y = (left + right) // 2, (top + bottom) // 2
    # Sample the centre of each cell and the gap between adjacent cell bounds.
    positions = [(rows["Button"][1] + rows["Button"][3]) // 2,
                 (rows["Button"][3] + top) // 2, y,
                 (bottom + rows["FabMenu"][1]) // 2,
                 (rows["FabMenu"][1] + rows["FabMenu"][3]) // 2]
    idle = colors(device, x, positions)
    with subprocess.Popen(["adb", "-s", device.serial, "shell", "input", "swipe",
                           str(x), str(y), str(x), str(y), "3200"]) as press:
        time.sleep(1.2)
        held = colors(device, x, positions)
        if press.poll() is not None:
            raise DriverError("Gesture ended before the sample was taken")
        if press.wait(timeout=10):
            raise DriverError("Long press failed")
    print(f"idle={idle} held={held}")
    if idle[1] == idle[2] or idle[3] == idle[2]:
        raise DriverError("Could not distinguish idle separators")
    if idle[2] == held[2] or not (held[1] == held[2] == held[3]):
        raise DriverError("Press should fill the row and both separators")
    if idle[0] != held[0] or idle[4] != held[4]:
        raise DriverError("Press leaked into an adjacent row")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("serial")
    check(Android(parser.parse_args().serial))
