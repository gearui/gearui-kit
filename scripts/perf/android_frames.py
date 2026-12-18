"""Run fixed drags against the installed Android sample and report HWUI frame phases.

    python3 scripts/perf/android_frames.py SERIAL > frames.json

Uses the light portrait Performance page, without the in-app recorder. Each
burst is shorter than the framestats ring. Device timestamps are nanoseconds.
"""
import argparse
import csv
import json
import math
import os
from pathlib import Path
import re
import statistics
import sys
import time
from collections import Counter

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "acceptance"))
from sample_driver import ACTIVITY, PACKAGE, Android, DriverError  # noqa: E402

# Consecutive wall-time intervals, not CPU or GPU execution times.
STAMPS = ("IntendedVsync", "HandleInputStart", "SyncQueued", "SyncStart",
          "IssueDrawCommandsStart", "SwapBuffers", "FrameCompleted")
PHASES = ("start_delay", "ui", "sync_wait", "sync", "draw_commands", "completion")


def rendered_count(report):
    match = re.search(r"Total frames rendered: (\d+)", report)
    if not match or int(match[1]) == 0:
        raise ValueError("Missing rendered frame count")
    return int(match[1])


def frames(report):
    segments = report.split("---PROFILEDATA---")
    if len(segments) != 3:
        raise ValueError("Expected a single sample window with complete framestats")
    rows = []
    count = 0
    for row in csv.DictReader(segments[1].strip().splitlines()):
        count += 1
        if row["Flags"] != "0":
            continue
        times = [int(row[name]) for name in STAMPS]
        if min(times) <= 0 or times != sorted(times) or times[-1] >= 2**63 - 1:
            continue
        frame = {key: (b - a) / 1e6 for key, a, b in zip(PHASES, times, times[1:])}
        frame["total"] = (times[-1] - times[0]) / 1e6
        # These diagnostics overlap the phase intervals. Dequeue/queue are
        # durations, while SwapBuffersCompleted is a timestamp.
        swap_end = int(row.get("SwapBuffersCompleted") or 0)
        if times[-2] <= swap_end <= times[-1]:
            frame["swap"] = (swap_end - times[-2]) / 1e6
            frame["after_swap"] = (times[-1] - swap_end) / 1e6
        for key, field in (("dequeue", "DequeueBufferDuration"), ("queue", "QueueBufferDuration")):
            if row.get(field) and 0 <= int(row[field]) <= times[-1] - times[0]:
                frame[key] = int(row[field]) / 1e6
        rows.append(frame)
    total = rendered_count(report)
    if count < total:
        raise ValueError(f"Truncated framestats ring ({count}/{total})")
    if not rows:
        raise ValueError("No complete unflagged frames")
    return rows


def summary(rows):
    ordered = sorted(rows, key=lambda frame: frame["total"])
    index = math.ceil(0.95 * len(rows)) - 1
    tail = ordered[index:]
    diagnostics = {}
    for key in ("swap", "after_swap", "dequeue", "queue"):
        values = [f[key] for f in tail if key in f]
        if values:
            diagnostics[key] = {"samples": len(values), "mean_ms": round(statistics.mean(values), 2)}
    return {
        "frames": len(rows),
        "p50_ms": round(statistics.median(f["total"] for f in rows), 2),
        "p95_ms": round(ordered[index]["total"], 2),
        "max_ms": round(ordered[-1]["total"], 2),
        "tail_frames": len(tail),
        "tail_largest_stage": dict(Counter(max(PHASES, key=f.get) for f in tail)),
        "tail_buffers": diagnostics,
        "tail_mean_ms": {k: round(statistics.mean(f[k] for f in tail), 2) for k in PHASES},
    }


def contact(nodes):
    for label, bounds in nodes:
        match = re.match(r"联系人 (\d+),", label)
        if match:
            return int(match[1]), bounds
    raise DriverError("List not visible")


def probe(device, bursts):
    def shell(*args):
        return device.adb("shell", *args, what=args[0]).decode().replace("\r", "")

    info = device.describe()
    if info["build"] != "release":
        raise DriverError("Install a non-debuggable benchmark APK")
    dex = shell("dumpsys", "package", "dexopt")
    package = dex.partition(f"[{PACKAGE}]")[2].split("\n  [", 1)[0]
    status = re.search(r"\[status=(.*?)\] \[reason=(.*?)\]", package)
    load = os.getloadavg()
    ttid = []
    for _ in range(6):
        launch = shell("am", "start", "-W", "-S", "-n", ACTIVITY)
        if "LaunchState: COLD" not in launch:
            raise DriverError(launch)
        timing = re.search(r"TotalTime: ([1-9]\d*)", launch)
        if not timing:
            raise DriverError("Missing cold launch TotalTime")
        ttid.append(int(timing[1]))
        time.sleep(1.5)
    device.launch("runtime-performance", "light")
    device.wait_ready("Performance")
    h = device.screen_h
    gutter = max(1, int(shell("wm", "size").strip().split()[-1].split("x")[0]) // 40)
    for _ in range(6):
        shell(f"for i in 1 2 3 4; do input swipe {gutter} {h*4//5} {gutter} {h//6} 250; sleep 0.3; done")
        time.sleep(0.7)
        nodes = device.nodes()
        if any(label.startswith("联系人 0,") and bounds[1] < h * 0.4 for label, bounds in nodes):
            break
    else:
        raise DriverError("Could not align list")
    first, bounds = contact(nodes)
    x = (bounds[0] + bounds[2]) // 2
    start, end = int(h * .85), int(h * .41)
    gesture = f"input swipe {x} {start} {x} {end} 320"
    all_rows, samples = [], []
    for _ in range(bursts):
        shell("dumpsys", "gfxinfo", PACKAGE, "reset")
        report = shell(f"{gesture}; {gesture}; sleep 0.65; dumpsys gfxinfo {PACKAGE} framestats")
        rows = frames(report)
        total = rendered_count(report)
        last, _ = contact(device.nodes())
        if last <= first:
            raise DriverError("List did not advance")
        samples.append(dict(first=first, last=last, rendered=total,
                            janky=int(re.search(r"Janky frames: (\d+)", report)[1]),
                            gfx_p95_ms=int(re.search(r"95th percentile: (\d+)ms", report)[1]),
                            **summary(rows)))
        first = last
        all_rows.extend(rows)
    return dict(art=status.groups() if status else None, model=info["device"].split(" (")[0],
                height=h, gesture=gesture, bursts=samples,
                ttid_ms=ttid[1:], load_before=load, load_after=os.getloadavg(), **summary(all_rows))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("serial")
    parser.add_argument("--bursts", type=int, default=6)
    args = parser.parse_args()
    if args.bursts < 1:
        parser.error("--bursts must be positive")
    print(json.dumps(probe(Android(args.serial), args.bursts), indent=2))
