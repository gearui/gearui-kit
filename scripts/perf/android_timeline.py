"""Measure Timeline 10K on an isolated device with the benchmark APK installed."""
import argparse
import json
from pathlib import Path
import subprocess
import os
import re
import sys
import time

from android_frames import Android, PACKAGE, frames, rendered_count, summary


def capture(device, gesture, out):
    if out.exists():
        raise FileExistsError(out)
    remote = f"/data/misc/perfetto-traces/timeline-{os.getpid()}"
    config = Path(__file__).with_name("android_scroll.pbtxt").read_bytes()
    try:
        subprocess.run(["adb", "-s", device.serial, "shell", "perfetto", "-D", "--txt",
                        "-c", "-", "-o", remote], input=config, stdout=subprocess.PIPE, check=True)
        started = time.monotonic()
        device.adb("shell", f"for n in 1 2 3 4; do {gesture}; sleep 0.4; done", what="scroll")
        elapsed = time.monotonic() - started
        if elapsed >= 7:
            raise RuntimeError("Gestures too slow for 8 s trace")
        time.sleep(10 - elapsed)
        device.adb("pull", remote, str(out), what="pull trace")
    finally:
        device.adb("shell", "rm", "-f", remote, what="remove trace")


def main(serial, baseline=False, trace=None):
    device = Android(serial)

    def shell(command):
        return device.adb("shell", command, what=command).decode()

    info = device.describe()
    if info["build"] != "release":
        raise RuntimeError("Install :sample:assembleBenchmark first")
    route = "timeline-control" if baseline else "timeline-10k"
    device.launch(route, "light")
    pid = shell(f"pidof {PACKAGE}").strip()
    if not pid.isdecimal():
        raise RuntimeError("Expected one sample process")
    for _ in range(60):
        log = device.adb("logcat", "-d", "--pid=" + pid, what="read anchor").decode()
        match = re.search(r"TimelineProbe density=([.\d]+) before=(-?\d+) insert=(-?\d+) media=(-?\d+) baseline=(true|false)", log)
        if match:
            break
        time.sleep(1)
    else:
        raise RuntimeError("Missing anchor, incomplete layout or wrong APK")
    density = float(match[1])
    if (match[5] == "true") != baseline:
        raise RuntimeError("The wrong benchmark route opened")
    before, insert, media = map(int, match.groups()[1:4])
    if before != -17:
        raise RuntimeError(f"Expected a partially clipped row, got {before}")
    drift = max(abs(insert - before), abs(media - before)) / density
    print(json.dumps(dict(device=info, route=route, density=density, key=5000, y_px=[before, insert, media],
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
    if trace:
        capture(device, gesture, trace)
        last = first_label()
        if last <= first or drift > 2:
            raise RuntimeError("Invalid movement or anchor drift")
        print(json.dumps(dict(route=route, first_labels=[first, last], host_load=load)))
        return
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
    print(json.dumps(dict(route=route, rendered=total, janky=janky, janky_percent=100*janky/total,
                          first_labels=[first, last], host_load=load, **summary(rows))))
    if drift > 2 or janky * 100 >= 3 * total:
        sys.exit(1)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("serial")
    parser.add_argument("--baseline", action="store_true", help="render the same rows with GearLazyColumn")
    parser.add_argument("--trace", type=Path, help="capture Perfetto separately from the gfxinfo gate")
    main(**vars(parser.parse_args()))
