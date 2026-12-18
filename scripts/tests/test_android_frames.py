import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from perf.android_frames import STAMPS, frames, summary  # noqa: E402


def report(*rows):
    header = "Flags," + ",".join(STAMPS)
    lines = [f"Total frames rendered: {len(rows)}", "---PROFILEDATA---", header]
    return "\n".join([*lines, *rows, "---PROFILEDATA---"])


class FrameStatsTest(unittest.TestCase):
    normal = "0,1000000,2000000,4000000,5000000,6000000,9000000,11000000"

    def test_phase_intervals_and_nearest_rank(self):
        slow = self.normal.replace("11000000", "91000000")
        rows = frames(report(*([self.normal] * 19), slow))
        self.assertEqual(rows[0]["ui"], 2)
        self.assertEqual(rows[0]["draw_commands"], 3)
        self.assertEqual(rows[0]["total"], 10)
        result = summary(rows)
        self.assertEqual(result["p95_ms"], 10)
        self.assertEqual(result["max_ms"], 90)
        self.assertEqual(result["tail_largest_stage"], {"completion": 1, "draw_commands": 1})

    def test_flags_unfinished_and_disordered_frames_are_excluded(self):
        invalid = [self.normal.replace("0,", "1,", 1), self.normal.replace("11000000", str(2**63 - 1)),
                   self.normal.replace("4000000", "1000000")]
        self.assertEqual(len(frames(report(*invalid, self.normal))), 1)
        with self.assertRaises(ValueError):
            frames(report(*invalid))

    def test_missing_multiple_and_truncated_windows_fail(self):
        good = report(self.normal)
        for bad in ["", good + good, good.replace("rendered: 1", "rendered: 200")]:
            with self.assertRaises(ValueError):
                frames(bad)

    def test_buffer_durations_do_not_double_count_completion(self):
        raw = report(self.normal + ",9500000,250000,150000").replace(
            "FrameCompleted\n", "FrameCompleted,SwapBuffersCompleted,DequeueBufferDuration,QueueBufferDuration\n")
        result = summary(frames(raw))
        self.assertEqual(result["tail_mean_ms"]["completion"], 2)
        self.assertEqual(result["tail_buffers"]["swap"]["mean_ms"], 0.5)
        self.assertEqual(result["tail_buffers"]["after_swap"]["mean_ms"], 1.5)
        self.assertEqual(result["tail_buffers"]["dequeue"]["mean_ms"], 0.25)
        self.assertEqual(result["tail_buffers"]["queue"]["mean_ms"], 0.15)
        self.assertEqual(sum(result["tail_mean_ms"].values()), result["p95_ms"])
