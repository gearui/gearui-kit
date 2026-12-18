#!/usr/bin/env bash
# Measure the sample's performance budgets on a connected Android device.
#
#   scripts/perf/android_perf.sh [runs]        (default 10 cold starts)
#
# Needs adb, python3 and the sample installed (./gradlew :sample:installBenchmark). Prints JSON.
#
#   cold_start_ttid  `am start -W -S` TotalTime: process start to the activity's
#                first frame (Android's TTID). Median of N runs, first discarded.
#   startup_content  process start to the first frame of the home screen's
#                content, marked in-app; what the user actually waits for.
#   theme        the in-app benchmark on the Performance page, read from the screen
#                (MIUI swallows Log.*, so results are drawn, then read by uiautomator).
#   gfxinfo      `dumpsys gfxinfo` after flinging the 1000-row list for five seconds:
#                janky-frame share and frame-time percentiles from the RenderThread,
#                which is the authoritative Android number.
#   frames       the in-app frame-interval recorder over the same flings, for
#                comparison with iOS.
#
# A debuggable build is slower than a release one; record which was measured.
set -euo pipefail

PKG=com.gearui.kit.sample
ACT=com.gearui.sample.MainActivity
RUNS=${1:-10}
DUMP=/sdcard/gearui-perf-ui.xml

CONTENT_RUNS=${CONTENT_RUNS:-5}
for count in "$RUNS" "$CONTENT_RUNS"; do
  [[ "$count" =~ ^[1-9][0-9]*$ ]] || { echo "run counts must be positive integers" >&2; exit 2; }
done
adb get-state >/dev/null

# ---- cold start --------------------------------------------------------------
starts=()
for i in $(seq 0 "$RUNS"); do
  adb shell am force-stop "$PKG"
  sleep 1
  t=$(adb shell am start -W -S -n "$PKG/$ACT" | tr -d '\r' | awk -F': ' '/^TotalTime/ {print $2}')
  [[ "$t" =~ ^[1-9][0-9]*$ ]] || { echo "missing TotalTime for launch $i" >&2; exit 1; }
  [ "$i" -gt 0 ] && starts+=("$t")   # run 0 warms the page cache
  sleep 2
done
# Keep the raw timings. A missing mark must never become a zero-ms run.
summary() {
  python3 - "$@" <<'PYTHON'
import json, statistics, sys
values = list(map(int, sys.argv[1:]))
print(json.dumps(dict(runs=len(values), median_ms=statistics.median(values),
                      min_ms=min(values), max_ms=max(values), samples_ms=values)))
PYTHON
}
cold=$(summary "${starts[@]}")

# ---- helpers over the uiautomator tree ----------------------------------------
dump() {
  adb shell rm -f "$DUMP"
  adb shell uiautomator dump "$DUMP" >/dev/null 2>&1 && adb shell cat "$DUMP"
}
# centre of the first node whose text or content-desc starts with $1
center_of() {
  dump | python3 -c "
import re,sys
xml=sys.stdin.read(); key=sys.argv[1]
for m in re.finditer(r'<node [^>]*>', xml):
    n=m.group(0)
    t=(re.search(r' text=\"([^\"]*)\"', n) or [None,''])[1]
    d=(re.search(r' content-desc=\"([^\"]*)\"', n) or [None,''])[1]
    if t.startswith(key) or d.startswith(key):
        b=re.search(r'bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"', n)
        x0,y0,x1,y1=map(int,b.groups()); print((x0+x1)//2,(y0+y1)//2); break
" "$1"
}
text_of() {
  dump | python3 -c "
import re,sys
xml=sys.stdin.read(); key=sys.argv[1]
for m in re.finditer(r'(?: text| content-desc)=\"([^\"]*)\"', xml):
    if m.group(1).startswith(key): print(m.group(1)); break
" "$1"
}
wait_text() { # $1 prefix, $2 must-not-contain, $3 timeout s
  local end=$((SECONDS+${3:-60})) v
  while [ $SECONDS -lt $end ]; do
    v=$(text_of "$1" || true)
    if [ -n "$v" ] && [[ "$v" != *"$2"* ]]; then echo "$v"; return 0; fi
    sleep 1
  done
  return 1
}
tap_text() {
  local label c attempt
  for attempt in 1 2 3; do
    for label in "$@"; do
      c=$(center_of "$label" || true)
      if [ -n "$c" ]; then adb shell input tap $c; return; fi
    done
    sleep 1
  done
  echo "not found: $*" >&2
  return 1
}

# ---- open the Performance page -------------------------------------------------
open_perf() {
  adb shell am force-stop "$PKG"
  launch=$(adb shell am start -W -n "$PKG/$ACT" | tr -d '\r' | awk -F': ' '/^TotalTime/ {print $2}')
  [[ "$launch" =~ ^[1-9][0-9]*$ ]] || { echo "missing TotalTime for content launch" >&2; exit 1; }
  sleep 3
  tap_text "搜索组件名称" "Search"
  sleep 1; adb shell input text Performance; sleep 2
  tap_text "Performance," "性能基准"
  sleep 3
}

# ---- startup to content ---------------------------------------------------------
# am start -W stops at the activity's first frame, which can still be empty; the
# in-app mark runs to the first frame of the home screen's content. One cold start
# per run, read back from the Performance page.
contents=(); pages=(); timings=()
for _ in $(seq 1 "$CONTENT_RUNS"); do
  open_perf
  line=$(wait_text "PERF startup" "n/a" 10 || true)
  v=$(echo "$line" | sed -n 's/.*content=\([0-9]*\).*/\1/p'); p=$(echo "$line" | sed -n 's/.*page=\([0-9]*\).*/\1/p')
  if [[ -z "$v" || -z "$p" || "$v" -eq 0 || "$p" -gt "$v" ]]; then
    echo "invalid startup mark: $line" >&2
    exit 1
  fi
  contents+=("$v"); pages+=("$p")
  timings+=("$launch" "$p" "$v")
done
page=$(python3 -c 'import statistics,sys; print(statistics.median(map(int,sys.argv[1:])))' "${pages[@]}")
content=$(summary "${contents[@]}")
# TotalTime is measured by ActivityManager. Only subtract the two process-relative marks.
paired=$(python3 - "${timings[@]}" <<'PYTHON'
import json, statistics, sys
values = iter(map(int, sys.argv[1:]))
runs = [dict(ttid_ms=t, page_ms=p, content_ms=c, page_to_content_ms=c-p)
        for t, p, c in zip(values, values, values)]
print(json.dumps(dict(samples=runs, page_to_content_median_ms=statistics.median(
    row["page_to_content_ms"] for row in runs))))
PYTHON
)

# The last cold start already left the Performance page open.

# ---- theme --------------------------------------------------------------------
tap_text "运行主题切换测试"
theme=$(wait_text "PERF theme n=20 " "…" 90)

# ---- scroll ---------------------------------------------------------------------
size=$(adb shell wm size | tr -d '\r' | awk '{print $3}'); W=${size%x*}; H=${size#*x}
# The 60 workload rows can take more than twelve drags to cross. Swipe
# twice between dumps until the recorder first appears, then align it.
for _ in $(seq 1 20); do
  c=$(center_of "录制 5 秒帧间隔" || true)
  if [ -n "$c" ]; then y=${c#* }; [ "$y" -gt $((H/8)) ] && [ "$y" -lt $((H*3/5)) ] && break; fi
  # The centre contains interactive rows and the nested list. Drag the page gutter.
  drags=1
  [ -n "$c" ] || drags=2
  for _ in $(seq 1 "$drags"); do
    adb shell input swipe $((W/40)) $((H*4/5)) $((W/40)) $((H/5)) 350
    sleep 0.6
  done
done
# A fling keeps moving after the swipe ends, so a position read mid-flight misses.
# A UIAutomator dump waits for an idle UI and can consume the entire
# recording window. Locate the button first, then start flinging immediately.
sleep 1.5
c=$(center_of "录制 5 秒帧间隔" || true)
[ -n "$c" ] || { echo "frame recorder button missing" >&2; exit 1; }
y=${c#* }
if (( y <= H/8 || y >= H*3/5 )); then
  echo "recorder outside the usable scroll area: $c" >&2
  exit 1
fi
# Reverse flings at row zero can hand the gesture to the enclosing page.
# Drive forward only and verify that the nested list actually advanced.
first_contact() {
  local label
  label=$(wait_text "联系人 " "…" 15) || return 1
  [[ "$label" =~ ^联系人[[:space:]]+([0-9]+) ]] || return 1
  echo "${BASH_REMATCH[1]}"
}
first=$(first_contact) || { echo "contact list not visible" >&2; exit 1; }
adb shell dumpsys gfxinfo "$PKG" reset >/dev/null
adb shell input tap $c
list_y=$((y + H/4))
python3 - "$((W/2))" "$((list_y+H/8))" "$((list_y-H/8))" <<'PYTHON'
import subprocess, sys, time
x, low, high = sys.argv[1:]
end = time.monotonic() + 5
while time.monotonic() < end:
    subprocess.run(["adb", "shell", "input", "swipe", x, low, x, high, "60"], check=True)
PYTHON
gfx=$(adb shell dumpsys gfxinfo "$PKG" | tr -d '\r')
frames=$(wait_text "PERF frames n=" "too few" 30) || { echo "no usable frame recording" >&2; exit 1; }
pss=$(adb shell dumpsys meminfo "$PKG" | awk '/TOTAL PSS:/ {print $3; exit}')
[[ "$pss" =~ ^[1-9][0-9]*$ ]] || { echo "missing PSS" >&2; exit 1; }

last=$(first_contact) || { echo "contact list left the viewport" >&2; exit 1; }
(( last > first )) || { echo "contact list did not advance" >&2; exit 1; }

total=$(echo "$gfx" | awk -F': ' '/Total frames rendered/ {print $2; exit}')
janky=$(echo "$gfx" | awk -F': ' '/Janky frames:/ {print $2; exit}')
p50=$(echo "$gfx" | awk '/^50th percentile/ {print $3; exit}')
p90=$(echo "$gfx" | awk '/^90th percentile/ {print $3; exit}')
p95=$(echo "$gfx" | awk '/^95th percentile/ {print $3; exit}')
p99=$(echo "$gfx" | awk '/^99th percentile/ {print $3; exit}')

if [[ ! "$total" =~ ^[1-9][0-9]*$ || -z "$janky" || -z "$p95" ]]; then
  echo "missing gfxinfo frames or timings" >&2
  exit 1
fi

# These counters can overlap. Some Android versions omit individual counters.
counters=$(python3 -c '
import json, re, sys
report = sys.stdin.read()
def count(label):
    hit = re.search(r"^Number " + label + r": (\d+)", report, re.M)
    return int(hit[1]) if hit else None
print(json.dumps(dict(slow_ui=count("Slow UI thread"), slow_upload=count("Slow bitmap uploads"),
                      slow_draw=count("Slow issue draw commands"), missed_vsync=count("Missed Vsync"),
                      missed_deadline=count("Frame deadline missed"))))
' <<< "$gfx")
model=$(adb shell getprop ro.product.model | tr -d '\r')
release=$(adb shell getprop ro.build.version.release | tr -d '\r')
debuggable=$(adb shell dumpsys package "$PKG" | tr -d '\r' | grep 'DEBUGGABLE' >/dev/null && echo true || echo false)

cat <<JSON
{
  "platform": "android",
  "device": "$model",
  "android": "$release",
  "debuggable_build": $debuggable,
  "cold_start_ttid": $cold,
  "startup_content": $content,
  "paired_startup": $paired,
  "startup_page_created_median_ms": $page,
  "theme": "$theme",
  "post_scroll_pss_kb": $pss,
  "gfxinfo": {"counters": $counters, "total_frames": "$total", "janky": "$janky", "p50": "$p50", "p90": "$p90", "p95": "$p95", "p99": "$p99"},
  "scroll": {"first_visible_before": $first, "first_visible_after": $last},
  "frames": "$frames"
}
JSON
