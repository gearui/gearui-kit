#!/usr/bin/env python3
"""Measure the sample's performance budgets on an iOS simulator.

    python3 scripts/perf/ios_perf.py <simulator-udid> [--runs 5] [--xctest | --simctl-startup]

With --simctl-startup, launch outside XCTest and attach only to read each
cold startup mark. With --xctest, measure the full page under XCTest.
Both modes use Xcode and xcodegen instead of idb. Install the Release
sample first. host_rss_kb is the last observed simulator process RSS on the
Mac during the test, not the physical footprint on an iPhone.

Default mode needs idb (`pip install fb-idb`, `brew install idb-companion`) and the sample
installed on the simulator. Prints one JSON object.

What each number is — and is not:

* startup_content: process start → first frame of the home screen's content, taken
  in-app from the kernel's process start time, one cold start per run. A simulator
  runs on the Mac's CPU, so compare runs; it is not device TTI. Split at the Kuikly
  page's creation: before it, the process, the host app and the Kuikly runtime;
  after it ("page → content"), Compose setup, GearUI's theme and runtime, the
  sample's Home composition and the renderer's first layout together — not GearUI
  alone. Raw per-run values are kept in the output.
* theme: the in-app benchmark on the Performance page (state change → second
  frame after it), 20 flips of ~200 components.
* frames: the in-app frame-interval recorder while the script flings the
  1000-row list for five seconds. It sees the Compose frame clock, not Core
  Animation's commit, so it is a regression signal, not a Core Animation trace.
"""
import argparse
import json
import os
from pathlib import Path
import re
import statistics
import subprocess
import sys
import time

APP = "com.gearui.kit.sample"


def run(*cmd, check=True):
    return subprocess.run(cmd, capture_output=True, text=True, check=check).stdout


class Sim:
    def __init__(self, udid):
        self.udid = udid

    def tree(self):
        raw = run("idb", "ui", "describe-all", "--udid", self.udid, check=False)
        try:
            data = json.loads(raw)
        except json.JSONDecodeError:
            data = [json.loads(l) for l in raw.splitlines() if l.strip()]
        rows = []

        def visit(node):
            if isinstance(node, list):
                for n in node:
                    visit(n)
            elif isinstance(node, dict):
                label = node.get("AXLabel") or node.get("AXValue") or ""
                frame = node.get("frame") or {}
                if label and frame:
                    rows.append((label, frame, node.get("type", "")))
                for n in node.get("children", []) or []:
                    visit(n)

        visit(data)
        return rows

    def find(self, pred):
        return next(((l, f, t) for l, f, t in self.tree() if pred(l, t)), None)

    def tap(self, frame):
        x = frame["x"] + frame["width"] / 2
        y = frame["y"] + frame["height"] / 2
        run("idb", "ui", "tap", "--udid", self.udid, str(int(x)), str(int(y)))

    def swipe(self, x0, y0, x1, y1, dur=0.12):
        run("idb", "ui", "swipe", "--udid", self.udid, str(x0), str(y0), str(x1), str(y1), "--duration", str(dur))

    def text(self, s):
        run("idb", "ui", "text", "--udid", self.udid, s)

    def launch(self):
        run("xcrun", "simctl", "launch", self.udid, APP, check=False)

    def terminate(self):
        run("xcrun", "simctl", "terminate", self.udid, APP, check=False)


def wait_for(sim, pred, timeout=30.0):
    end = time.monotonic() + timeout
    while time.monotonic() < end:
        hit = sim.find(pred)
        if hit:
            return hit
        time.sleep(0.2)
    return None


def startup(sim, runs):
    """Process start → first frame of the home screen's content, marked in-app.

    Each run is a cold start; the Performance page then shows the mark that process
    took. Unlike timing a launch from outside, this includes no tool latency.
    """
    lines = []
    for _ in range(runs):
        open_performance(sim)
        hit = wait_for(sim, lambda l, t: l.startswith("PERF startup page="), 10)
        if hit:
            lines.append(hit[0])
    return startup_summary(lines, runs)


def startup_summary(lines, attempted):
    if len(lines) != attempted or not lines:
        raise ValueError(f"Expected {attempted} startup marks, got {len(lines)}")
    samples, pages = [], []
    for line in lines:
        page, content = parse(line, "page"), parse(line, "content")
        if page > content or content <= 0:
            raise ValueError(f"Invalid startup mark: {line}")
        pages.append(page)
        samples.append(content)
    ordered = sorted(samples)
    out = {"runs": len(samples), "attempted": attempted, "median_ms": statistics.median(samples),
           "p90_ms": ordered[min(len(ordered) - 1, int(round(0.9 * (len(ordered) - 1))))],
           "min_ms": min(samples), "max_ms": max(samples), "samples_ms": samples}
    out["page_created_median_ms"] = statistics.median(pages)
    out["page_to_content_median_ms"] = statistics.median([c - p for c, p in zip(samples, pages)])
    out["page_created_ms"] = pages
    return out


def open_performance(sim):
    sim.terminate(); time.sleep(1); sim.launch()
    search = wait_for(sim, lambda l, t: l.startswith("搜索组件名称") or l.startswith("Search"))
    sim.tap(search[1]); time.sleep(1.0)
    sim.text("Performance"); time.sleep(1.5)
    entry = wait_for(sim, lambda l, t: l.startswith("Performance,") or l.startswith("性能基准,"), 10)
    sim.tap(entry[1]); time.sleep(2.5)


def parse(line, key):
    m = re.search(rf"\b{key}=(\d+(?:\.\d+)?)(?=%|\s|$)", line)
    if not m:
        raise ValueError(f"Missing or invalid {key} in {line!r}")
    return float(m.group(1))


def theme(sim):
    button = wait_for(sim, lambda l, t: l.startswith("运行主题切换测试") and t == "Button", 10)
    sim.tap(button[1])
    hit = wait_for(sim, lambda l, t: l.startswith("PERF theme n=") and "…" not in l, 60)
    if not hit:
        return {"error": "no result"}
    return theme_summary(hit[0])


def theme_summary(line):
    return {"n": int(parse(line, "n")), "median_ms": parse(line, "median"),
            "p90_ms": parse(line, "p90"), "max_ms": parse(line, "max"), "raw": line}


def frames(sim):
    # bring the recorder into view: it sits below the theme workload
    for _ in range(12):
        hit = sim.find(lambda l, t: l.startswith("录制 5 秒帧间隔") and t == "Button")
        if hit and 120 < hit[1]["y"] < 700:
            break
        sim.swipe(220, 760, 220, 260, 0.2); time.sleep(0.6)
    # A fling keeps the page moving after the swipe ends; tapping the position read
    # mid-flight misses. Let it settle, read the position again, and confirm the
    # recorder actually started.
    for _ in range(3):
        time.sleep(1.2)
        hit = sim.find(lambda l, t: l.startswith("录制 5 秒帧间隔") and t == "Button")
        if not hit:
            continue
        sim.tap(hit[1]); time.sleep(0.4)
        if sim.find(lambda l, t: l.startswith("PERF frames recording")):
            break
    else:
        return {"error": "recorder did not start"}
    list_y = hit[1]["y"] + 300
    end = time.monotonic() + 4.6
    down = True
    while time.monotonic() < end:
        if down:
            sim.swipe(220, int(list_y + 180), 220, int(list_y - 180), 0.08)
        else:
            sim.swipe(220, int(list_y - 180), 220, int(list_y + 180), 0.08)
        down = not down
    hit = wait_for(sim, lambda l, t: l.startswith("PERF frames n=") and "too few" not in l, 20)
    if not hit:
        return {"error": "no result"}
    return frames_summary(hit[0])


def frames_summary(line):
    return {"n": int(parse(line, "n")), "period_ms": parse(line, "period"), "p95_ms": parse(line, "p95"),
            "max_ms": parse(line, "max"), "janky_pct": parse(line, "janky"), "raw": line}


def xctest(root, udid, runs, external=False):
    project = root / "sample/iosApp/AccessibilityAudit"
    app = run("xcrun", "simctl", "get_app_container", udid, APP, "app").strip()
    subprocess.run(["xcodegen", "generate", "--quiet"], cwd=project, check=True)
    options = ["-project", "GearUIAccessibilityAudit.xcodeproj",
               "-scheme", "AuditUITests", "-destination", f"id={udid}",
               "-derivedDataPath", str(root / ".build/DerivedData-perf"),
               "-parallel-testing-enabled", "NO"]
    action = "test-without-building" if external else "test"
    cmd = ["xcodebuild", action, *options,
           "-only-testing:AuditUITests/SamplePerformanceTests/testPerformancePage"]
    log = root / "build/ios-perf.log"
    log.parent.mkdir(exist_ok=True)
    if external:
        lines = []
        with log.open("w") as output:
            build = ["xcodebuild", "build-for-testing", *options]
            subprocess.run(build, cwd=project, stdout=output, stderr=subprocess.STDOUT, check=True)
        for i in range(runs):
            launch = run("xcrun", "simctl", "launch", "--terminate-running-process",
                         udid, APP, "-theme", "light", "-lang", "zh-Hans")
            pid = int(launch.rsplit(":", 1)[1].strip())
            time.sleep(3)
            trial = log.with_name(f"ios-startup-{i}.log")
            with trial.open("w") as output:
                subprocess.run(cmd, cwd=project, stdout=output, stderr=subprocess.STDOUT, check=True,
                               env=dict(os.environ, TEST_RUNNER_GEARUI_PERF_RUNS="1",
                                        TEST_RUNNER_GEARUI_ATTACH="1"))
            executable = run("ps", "-p", str(pid), "-o", "comm=", check=False).strip()
            if not executable.startswith(app + "/"):
                raise RuntimeError(f"Original process did not survive the probe, see {trial}")
            marks = re.findall(r"GEARUI[|](PERF startup .+)", trial.read_text())
            if len(marks) != 1:
                raise ValueError(f"Expected one startup mark, see {trial}")
            lines.extend(marks)
        return {"launch": "simctl", "startup_content": startup_summary(lines, runs)}

    rss = None
    with log.open("w") as output, subprocess.Popen(
            cmd, cwd=project, stdout=output, stderr=subprocess.STDOUT,
            env=dict(os.environ, TEST_RUNNER_GEARUI_PERF_RUNS=str(runs))) as proc:
        while proc.poll() is None:
            for row in run("ps", "-axo", "rss=,comm=").splitlines():
                if app + "/" in row:
                    rss = int(row.split()[0])
            time.sleep(0.5)
    if proc.returncode:
        raise RuntimeError(f"XCTest failed, see {log}")
    return probe_summary(log.read_text(), runs, rss)


def probe_summary(output, runs, rss):
    lines = re.findall(r"GEARUI[|](PERF .+)", output)
    starts = [line for line in lines if line.startswith("PERF startup")]
    themes = [line for line in lines if line.startswith("PERF theme")]
    frames_out = [line for line in lines if line.startswith("PERF frames")]
    if (len(themes) != 1 or len(frames_out) != 1 or not rss or
            parse(themes[0], "n") != 20 or parse(frames_out[0], "n") < 10):
        raise ValueError("Incomplete performance probe, see build/ios-perf.log")
    return {"startup_content": startup_summary(starts, runs),
            "theme": theme_summary(themes[0]), "frames": frames_summary(frames_out[0]),
            "host_rss_kb": rss}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("udid")
    parser.add_argument("--runs", type=int, default=5)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--xctest", action="store_true")
    mode.add_argument("--simctl-startup", action="store_true")
    parser.add_argument("--sample-sha", help="Source revision of the installed sample (default: checkout HEAD)")
    args = parser.parse_args()
    if args.runs < 1:
        parser.error("--runs must be positive")
    root = Path(__file__).resolve().parents[2]
    result = {"platform": "ios-simulator", "udid": args.udid,
              "sha": args.sample_sha or run("git", "-C", root, "rev-parse", "HEAD").strip(),
              "host_load_before": os.getloadavg()}
    if args.xctest or args.simctl_startup:
        result.update(xctest(root, args.udid, args.runs, args.simctl_startup))
    else:
        sim = Sim(args.udid)
        result["startup_content"] = startup(sim, args.runs)
        result["theme"] = theme(sim)
        result["frames"] = frames(sim)
    result["host_load_after"] = os.getloadavg()
    print(json.dumps(result, ensure_ascii=False, indent=2))
    return 0


if __name__ == "__main__":
    sys.exit(main())
