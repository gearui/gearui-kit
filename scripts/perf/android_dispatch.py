"""Join android_dispatch.sql and android_scroll.sql CSVs by vsync ID."""
import argparse
import csv
import json

if __package__:
    from .android_pacing import transitions
else:
    from android_pacing import transitions


def analyze(rows, callbacks, gestures=8):
    rows = sorted(rows, key=lambda r: int(r["expected_ts"]))
    pairs = list(transitions(rows, gestures))
    index = {r["token"]: i for i, r in enumerate(callbacks)}
    if len(index) != len(callbacks) or any(r["token"] not in index for r in rows):
        raise ValueError("Missing or duplicate callback")
    if int(callbacks[index[rows[0]["token"]]]["ts"]) != int(rows[0]["ui_ts"]):
        raise ValueError("Trace mismatch")
    stats = dict(long_intervals=[], submitted=len(rows), within=0, extra_callbacks=0, slow=0,
                 slow_with_extra=0, slow_input_no_traversal=0, slow_with_expected_gap=0, slow_after_wait=0,
                 slow_with_many_inputs=0, slow_with_row_commits=0)
    for a, b, pair in zip(rows, rows[1:], pairs):
        i, j = index[a["token"]], index[b["token"]]
        if i >= j or int(callbacks[j]["ts"]) != int(b["ui_ts"]):
            raise ValueError("Trace mismatch")
        if pair["boundary"]:
            continue
        stats["within"] += 1
        stats["extra_callbacks"] += j-i-1
        if pair["sf"] > 33333333:
            stats["slow"] += 1
            stats["slow_with_extra"] += j-i > 1
            stats["slow_with_expected_gap"] += pair["expected"] > 25000000
            stats["slow_after_wait"] += pair["blocked"] >= 4000000
            skipped = callbacks[i+1:j]
            stats["slow_input_no_traversal"] += any(
                int(r["touches"]) and not int(r["traversals"]) for r in skipped)
            stats["long_intervals"].append(dict(
                token=int(b["token"]), interval_ms=round(pair["sf"]/1e6, 3),
                intermediate=len(skipped),
                intermediate_inputs=sum(int(r["touches"]) for r in skipped),
                intermediate_traversals=sum(int(r["traversals"]) for r in skipped),
                intermediate_context_ms=round(sum(int(r["context_cpu"]) for r in skipped)/1e6, 3),
                previous_wait_ms=round(pair["blocked"]/1e6, 3),
                **{key+"_ms": round(int(b[key])/1e6, 3)
                   for key in ("start_delay", "ui_to_draw", "flush", "app_duration")}))
            window = callbacks[i+1:j+1]
            stats["slow_with_many_inputs"] += sum(int(r["touches"]) for r in window) > 1
            stats["slow_with_row_commits"] += any(int(r["rows_committed"]) for r in window)
    for key in ("lists", "positions", "changes", "rows_committed", "traversals", "touches", "context_cpu"):
        stats[key] = sum(int(r[key]) for r in callbacks)
    stats["repeat_traversals"] = sum(int(r["traversals"]) > 1 for r in callbacks)
    stats["callbacks"] = len(callbacks)
    return stats


def read(path):
    with open(path, newline="") as stream:
        return list(csv.DictReader(stream))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("prefix")
    parser.add_argument("--gestures", type=int, default=8)
    args = parser.parse_args()
    print(json.dumps(analyze(read(args.prefix+".csv"), read(args.prefix+".dispatch.csv"),
                             args.gestures), indent=2))
