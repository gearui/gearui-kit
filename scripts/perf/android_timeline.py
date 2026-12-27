"""Measure Timeline 10K on an isolated device with the benchmark APK installed."""
import json
import os
import re
import sys
import time

from android_frames import Android, PACKAGE, frames, rendered_count, summary


def main(serial):
    device = Android(serial)

    def shell(command):
        return device.adb("shell", command, what=command).decode()

    info = device.describe()
    if info["build"] != "release":
        raise RuntimeError("Install :sample:assembleBenchmark first")
    device.launch("timeline-10k", "light")
    pid = shell(f"pidof {PACKAGE}").strip()
    if not pid.isdecimal():
        raise RuntimeError("Expected one sample process")
    for _ in range(60):
        log = device.adb("logcat", "-d", "--pid=" + pid, what="read anchor").decode()
        match = re.search(r"TimelineProbe density=([.\d]+) before=(-?\d+) insert=(-?\d+) media=(-?\d+)", log)
        if match:
            break
        time.sleep(1)
    else:
        raise RuntimeError("Missing anchor, incomplete layout or wrong APK")
    density = float(match[1])
    before, insert, media = map(int, match.groups()[1:])
    if before != -17:
        raise RuntimeError(f"Expected a partially clipped row, got {before}")
    drift = max(abs(insert - before), abs(media - before)) / density
    print(json.dumps(dict(device=info, density=density, key=5000, y_px=[before, insert, media],
                          max_drift_dp=drift)), flush=True)
    width, height = map(int, shell("wm size").split()[-1].split("x"))
    gesture = f"input swipe {width//2} {height*4//5} {width//2} {height//3} 400"
    def first_label():
        visible = [int(label.split()[1]) for label, _ in device.nodes() if re.fullmatch(r"Message [0-9]+", label)]
        if not visible:
            raise RuntimeError("No visible message label")
        return min(visible)

    first = first_label()
    load = os.getloadavg()
    shell(gesture + "; sleep 1")
    rows, total, janky = [], 0, 0
    for _ in range(6):
        shell(f"dumpsys gfxinfo {PACKAGE} reset")
        report = shell(f"{gesture}; sleep 0.75; dumpsys gfxinfo {PACKAGE} framestats")
        rows.extend(frames(report))
        total += rendered_count(report)
        janky += int(re.search(r"Janky frames: (\d+)", report)[1])
    last = first_label()
    if last <= first:
        raise RuntimeError("Gestures did not advance the list")
    print(json.dumps(dict(rendered=total, janky=janky, janky_percent=100*janky/total,
                          first_labels=[first, last], host_load=load, **summary(rows))))
    if drift > 2 or janky * 100 >= 3 * total:
        sys.exit(1)


if __name__ == "__main__":
    main(sys.argv[1])
