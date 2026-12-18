import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from perf.android_scroll import OPS, TIMINGS, summarize  # noqa: E402


def frame(i):
    return dict({k: "1500000" for k in TIMINGS}, **dict.fromkeys(OPS, "0"),
                sf_gpu="0", covered="1500000", token=str(i),
                display_token=str(i + 10), sf_end=str(i * 17000000), after_queue="1",
                app_count="2", losses="0", app_jank="None", sf_jank="None", present="On-time")


class ScrollTraceTest(unittest.TestCase):
    def test_flags_overlap_and_timestamps_are_not_durations(self):
        late = dict(frame(2), app_jank="App Deadline Missed, Buffer Stuffing",
                    app_duration="24000000", after_queue="0")
        result = summarize([frame(1), late])
        self.assertEqual(result["sf_end_interval_p95_ms"], 17)
        self.assertEqual(result["app_p95_ms"], 24)
        self.assertEqual(result["dequeue_after_queue"], 1)
        self.assertEqual(result["missed_and_stuffed"], 1)
        self.assertEqual(result["missed"]["count"], 1)
        self.assertEqual(result["stuffed"]["mean_ms"]["cpu"], 1.5)

    def test_operations_are_normalized_per_frame_and_unknown_composition_is_preserved(self):
        result = summarize([frame(1), dict(frame(2), convex_ops="3", sf_gpu="[NULL]")])
        self.assertEqual(result["ops_per_frame"]["convex_ops"], 1.5)
        self.assertEqual(result["sf_gpu_composition"], {"0": 1, "[NULL]": 1})

    def test_reject_partial_or_ambiguous_data(self):
        for bad in ([], [frame(1)], [frame(1), frame(1)]):
            with self.assertRaises(ValueError):
                summarize(bad)
        for error in (dict(display_token="11"), dict(token="1"), dict(losses="1"), dict(covered="0")):
            with self.assertRaises(ValueError):
                summarize([frame(1), dict(frame(2), **error)])

    def test_clean_run_has_no_synthetic_deadline_times(self):
        self.assertEqual(summarize([frame(1), frame(2)])["missed"], {"count": 0})
