import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from perf.ios_perf import probe_summary  # noqa: E402

LOG = """Test Suite started
GEARUI|PERF startup page=200 content=350
GEARUI|PERF startup page=100 content=200
GEARUI|PERF theme n=20 median=40.5 p90=55 max=70
GEARUI|PERF frames n=300 period=16.6 p95=17 max=34 janky=0.3%
"""


class PerformanceTest(unittest.TestCase):
    def test_reads_app_marks_only(self):
        result = probe_summary(LOG, 2, 1024)
        self.assertEqual(result["startup_content"]["samples_ms"], [350, 200])
        self.assertEqual(result["startup_content"]["page_to_content_median_ms"], 125)
        self.assertEqual(result["theme"]["median_ms"], 40.5)
        self.assertEqual(result["frames"]["janky_pct"], 0.3)
        self.assertEqual(result["host_rss_kb"], 1024)

    def test_incomplete_or_inconsistent_probe_fails(self):
        for key in ["page=200", "content=200", "n=20", "p95=17", "janky=0.3%"]:
            with self.subTest(key=key), self.assertRaises(ValueError):
                probe_summary(LOG.replace(key, ""), 2, 1024)
        with self.assertRaises(ValueError):
            probe_summary(LOG.replace("content=350", "content=50"), 2, 1024)
        with self.assertRaises(ValueError):
            probe_summary(LOG.replace("n=20", "n=2"), 2, 1024)
        with self.assertRaises(ValueError):
            probe_summary(LOG, 3, 1024)
        with self.assertRaises(ValueError):
            probe_summary(LOG, 2, None)
