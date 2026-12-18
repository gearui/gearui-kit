"""Summarize CSV from android_scroll.sql. Reject incomplete or ambiguous traces."""
import csv
import json
import math
import statistics
import sys
from collections import Counter

TIMINGS = ("app_duration", "start_delay", "do_frame", "ui_to_draw", "draw", "convex",
            "prepare", "flush", "cpu", "runnable", "dequeue", "dequeue_blocked", "finish_gap")


# RenderThread trace slices count Skia operations, not individual paths or GPU passes.
OPS = ("convex_ops", "atlas_path_ops", "stencil_ops", "round_rect_ops",
       "fill_round_ops", "fill_rect_ops", "text_ops")


def summarize(rows):
    if not rows or len(rows) != int(rows[0]["app_count"]):
        raise ValueError("Missing or unmatched FrameTimeline frames")
    for field in ("token", "display_token"):
        if len({r[field] for r in rows}) != len(rows):
            raise ValueError("Expected one app and display frame per draw")
    for row in rows:
        if int(row["losses"]) or int(row["draw"]) != int(row["covered"]):
            raise ValueError("Incomplete scheduler coverage or trace loss")

    def stats(group):
        if not group:
            return {"count": 0}
        means = {k: round(statistics.mean(int(r[k]) for r in group) / 1e6, 3) for k in TIMINGS}
        return {"count": len(group), "mean_ms": means}

    def p95(values):
        return round(sorted(values)[math.ceil(.95 * len(values)) - 1] / 1e6, 3)

    ends = sorted(int(r["sf_end"]) for r in rows)
    if len(ends) < 2:
        raise ValueError("Need multiple display frames")
    stuffed = [r for r in rows if "Buffer Stuffing" in r["app_jank"]]
    missed = [r for r in rows if "App Deadline Missed" in r["app_jank"]]
    return {
        "app_p95_ms": p95([int(r["app_duration"]) for r in rows]),
        "sf_end_interval_p95_ms": p95([b - a for a, b in zip(ends, ends[1:])]),
        "app_flags": Counter(r["app_jank"] for r in rows),
        "sf_flags": Counter(r["sf_jank"] for r in rows),
        "present": Counter(r["present"] for r in rows),
        "ops_per_frame": {k: round(statistics.mean(int(r[k]) for r in rows), 3) for k in OPS},
        "sf_gpu_composition": Counter(r["sf_gpu"] for r in rows),
        "dequeue_after_queue": sum(int(r["after_queue"]) for r in rows),
        "all": stats(rows),
        "stuffed": stats(stuffed),
        "missed": stats(missed),
        "missed_and_stuffed": sum("Buffer Stuffing" in r["app_jank"] for r in missed),
    }


if __name__ == "__main__":
    print(json.dumps(summarize(list(csv.DictReader(sys.stdin))), indent=2))
