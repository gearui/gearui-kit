import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from perf.android_shadow import difference  # noqa: E402


class AndroidShadowTest(unittest.TestCase):
    def test_counts_pixels_once_and_compares_all_channels(self):
        result = difference(bytes([0, 1, 4, 255, 0, 0, 0, 0]), bytes([0, 3, 1, 255, 0, 0, 0, 0]))
        self.assertEqual(result["pixels"], 2)
        self.assertEqual(result["changed"], 1)
        self.assertEqual(result["max_channel_delta"], 3)
        self.assertEqual(result["mean_absolute_channel_delta"], 5 / 8)

    def test_identical_is_zero_and_incomplete_captures_fail(self):
        self.assertEqual(difference(bytes(4), bytes(4))["changed"], 0)
        for left, right in [(0, 0), (3, 3), (4, 8)]:
            with self.assertRaises(ValueError):
                difference(bytes(left), bytes(right))
