import unittest
from test_android_scroll import frame
from perf.android_dispatch import analyze


class DispatchTest(unittest.TestCase):
    def test_classifies_intermediate_callback(self):
        rows = [dict(frame(i), gesture_count="1", gesture="1", ui_ts=str(i*50000000),
                     draw_ts=str(i*50000000), dequeue_ts="0", dequeue_end="1",
                     expected_ts=str(i*50000000), sf_end=str(i*50000000)) for i in range(2)]
        callbacks = [dict(token=t, ts=str(i*25000000), touches=int(i == 1), traversals=int(i != 1),
                          rows_committed=0, positions=1, changes=0, lists=0, context_cpu=0)
                     for i, t in enumerate(("0", "99", "1"))]
        result = analyze(rows, callbacks, 1)
        self.assertEqual(result["slow_input_no_traversal"], 1)
        self.assertEqual(result["extra_callbacks"], 1)
        self.assertEqual(result["repeat_traversals"], 0)
        for invalid in (callbacks[1:], callbacks[::-1], callbacks + callbacks):
            with self.assertRaises(ValueError):
                analyze(rows, invalid, 1)
