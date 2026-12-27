"""Pool Android 16 scripted swipes. Run on CSV files from android_scroll.sql."""
import argparse
import csv
import json
import math
import statistics
if __package__:
    from .android_scroll import summarize
else:
    from android_scroll import summarize


def transitions(rows, gestures):
    summarize(rows)
    if any(int(row["gesture_count"]) != gestures for row in rows):
        raise ValueError("Unexpected number of input bursts")
    rows = sorted(rows, key=lambda r: int(r["expected_ts"]))
    ids = [int(r["gesture"]) for r in rows]
    if len(rows) <= gestures or any(r["after_queue"] != "1" for r in rows):
        raise ValueError("Need within-gesture frames and post-queue dequeue")
    if ids != sorted(ids) or set(ids) != set(range(1, gestures + 1)):
        raise ValueError("Missing or reordered gesture frames")
    for a, b in zip(rows, rows[1:]):
        gap = int(b["sf_end"]) - int(a["sf_end"])
        if gap <= 0:
            raise ValueError("Non-monotonic display timestamps")
        start = max(int(a["dequeue_ts"]), int(b["ui_ts"]))
        end = min(int(a["dequeue_end"]), int(b["draw_ts"]))
        yield dict(boundary=a["gesture"] != b["gesture"], sf=gap,
                   expected=int(b["expected_ts"]) - int(a["expected_ts"]),
                   blocked=int(a["dequeue_blocked"]),
                   overlap=max(0, end - start),
                   ui=int(b["ui_to_draw"]), app=int(b["app_duration"]),
                   stuffed="Buffer Stuffing" in b["app_jank"])


def stats(items):
    if not items:
        return {"count": 0}
    result = dict(count=len(items), expected_gap_gt_25ms=sum(i["expected"] > 25000000 for i in items), stuffed=sum(i["stuffed"] for i in items),
                  over_33ms=sum(i["sf"] > 33333333 for i in items))
    for key in ("sf", "expected", "blocked", "overlap", "ui", "app"):
        values = sorted(i[key] for i in items)
        result[key + "_p95_ms"] = round(values[math.ceil(.95 * len(items))-1] / 1e6, 3)
        result[key + "_mean_ms"] = round(statistics.mean(values) / 1e6, 3)
    return result


def submission(rows):
    """Use actual queue boundaries. The next dequeue can overlap compositor work."""
    samples = []
    for row in rows:
        ui, start, end, dequeue, display = (int(row[k]) for k in
            ("ui_ts", "queue_start", "queued", "dequeue_ts", "sf_end"))
        if not ui <= start <= end <= dequeue:
            raise ValueError("Inconsistent submission order")
        samples.append(dict(ui_to_submit=start - ui, queue=end - start,
                            queued_to_display=display - end,
                            blocked=int(row["dequeue_blocked"])))
    if not samples:
        raise ValueError("Empty submission trace")
    result = {"count": len(samples)}
    for key in samples[0]:
        values = sorted(sample[key] for sample in samples)
        result[key + "_p95_ms"] = round(values[math.ceil(.95 * len(values)) - 1] / 1e6, 3)
    return result


def report(paths, gestures):
    pairs, runs, submissions = [], [], []
    for path in paths:
        with open(path, newline="") as stream:
            rows = list(csv.DictReader(stream))
            run = list(transitions(rows, gestures))
            if "queued" in rows[0]:
                submissions.append(submission(rows))
        pairs.extend(run)
        runs.append(stats([i for i in run if not i["boundary"]])["sf_p95_ms"])
    active = [i for i in pairs if not i["boundary"]]
    if submissions and len(submissions) != len(runs):
        raise ValueError("Do not combine different trace schemas")
    return dict(submission_by_run=submissions, run_p95_ms=runs, all_pairs=stats(pairs), within=stats(active),
                slow=stats([i for i in active if i["sf"] > 33333333]),
                between=stats([i for i in pairs if i["boundary"]]),
                previous_wait_ge_4ms=stats([i for i in active if i["blocked"] >= 4000000]),
                previous_wait_lt_4ms=stats([i for i in active if i["blocked"] < 4000000]))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--gestures", type=int, default=8)
    parser.add_argument("csv", nargs="+")
    args = parser.parse_args()
    print(json.dumps(report(args.csv, args.gestures), indent=2))
