#!/usr/bin/env bash
# Dedicated 1080x2400 Android 16 sample device. Run with ANDROID_SERIAL set.
set -euo pipefail
: "${ANDROID_SERIAL:?select the benchmark device}"
out=${1:?output .perfetto-trace path}
dir=$(cd "$(dirname "$0")" && pwd)
export PYTHONPATH="$dir${PYTHONPATH:+:$PYTHONPATH}"
remote="/data/misc/perfetto-traces/gearui-$$"
[[ ! -e "$out" ]] || { echo "Output already exists" >&2; exit 1; }
python3 - <<'PY'
import os
import time
from android_frames import Android, contact

device = Android(os.environ["ANDROID_SERIAL"])
size = device.adb("shell", "wm", "size", what="size").decode().split()[-1]
if size != "1080x2400" or device.describe()["build"] != "release":
    raise SystemExit("Expected a 1080x2400 non-debuggable sample")
device.launch("runtime-performance", "light")
device.wait_ready("Performance")
device.adb("shell", "for i in 1 2 3 4; do input swipe 27 1920 27 400 250; sleep 0.3; done", what="align")
time.sleep(.7)
first, bounds = contact(device.nodes())
if first != 0 or bounds[1] >= 2040:
    raise SystemExit("Could not align list")
print("start", first, bounds, "load", os.getloadavg())
PY
trap 'adb shell rm -f "$remote"' EXIT
adb shell perfetto -D --txt -c - -o "$remote" < "$dir/android_scroll.pbtxt"
start=$SECONDS
adb shell 'for i in 1 2 3 4 5 6 7 8 9 10; do input swipe 540 2040 540 983 320; done'
elapsed=$((SECONDS-start))
if ((elapsed >= 7)); then
    echo "Gestures too slow for 8 s trace" >&2
    exit 1
fi
sleep "$((10-elapsed))"
adb pull "$remote" "$out"
python3 - <<'PY'
import os
from android_frames import Android, contact

last, bounds = contact(Android(os.environ["ANDROID_SERIAL"]).nodes())
if last <= 0:
    raise SystemExit("List did not advance")
print("end", last, bounds, "load", os.getloadavg())
PY
