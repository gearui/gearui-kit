-- Android 16 sample, main window. All output durations are nanoseconds.
-- Link HWUI to the app by vsync ID, then to the actual SF display token.
CREATE PERFETTO TABLE rt AS
SELECT s.*, t.utid, th.upid
FROM slice s JOIN thread_track t ON t.id = s.track_id
JOIN thread th USING (utid) JOIN process p USING (upid)
WHERE th.name = 'RenderThread' AND p.name = 'com.gearui.kit.sample' AND s.dur > 0;

CREATE PERFETTO TABLE draws AS
SELECT d.id, d.upid, d.utid, d.ts, d.dur, CAST(substr(d.name, 12) AS INT) AS token,
       b.ts AS dequeue_ts, b.dur AS dequeue
FROM rt d JOIN rt b ON b.track_id = d.track_id AND b.ts >= d.ts
    AND b.ts + b.dur <= d.ts + d.dur AND b.name = 'dequeueBuffer'
WHERE d.name GLOB 'DrawFrames [0-9]*';

-- Intersect scheduler states with each draw and its nested dequeue.
CREATE PERFETTO TABLE spans AS
SELECT d.id, s.state,
    min(d.ts+d.dur,s.ts+s.dur)-max(d.ts,s.ts) AS dt,
    max(0,min(d.dequeue_ts+d.dequeue,s.ts+s.dur)-max(d.dequeue_ts,s.ts)) AS dq
FROM draws d JOIN thread_state s ON d.utid=s.utid AND s.dur > 0
    AND s.ts < d.ts+d.dur AND s.ts+s.dur > d.ts;

-- Use the outer queueBuffer end, not the sum of nested calls.
-- Split scripted swipes using input event time, independent of slow display frames.
CREATE PERFETTO TABLE touches AS
WITH events AS (
    SELECT DISTINCT CAST(substr(s.name, length('deliverInputEvent src=0x1002 eventTimeNano=')+1) AS INT) AS ns
    FROM slice s JOIN thread_track t ON t.id=s.track_id
    JOIN thread th USING (utid) JOIN process p USING (upid)
    WHERE p.name='com.gearui.kit.sample' AND th.tid=p.pid
      AND s.name GLOB 'deliverInputEvent src=0x1002 eventTimeNano=*'
), gaps AS (SELECT ns, ns-lag(ns) OVER (ORDER BY ns) AS gap FROM events)
SELECT ns, 1+sum(ifnull(gap>150000000,0)) OVER (ORDER BY ns) AS gesture FROM gaps;

WITH ui AS (
    SELECT th.upid, s.name, s.ts, s.dur FROM slice s
    JOIN thread_track tr ON s.track_id=tr.id JOIN thread th USING (utid)
    JOIN process p USING (upid)
    WHERE p.name='com.gearui.kit.sample' AND th.tid=p.pid
        AND s.name GLOB 'Choreographer#doFrame [0-9]*' AND s.dur > 0
), phases AS (
    SELECT d.id, max(iif(b.name='queueBuffer', b.ts+b.dur, NULL)) AS queued,
        min(iif(b.name='queueBuffer', b.ts, NULL)) AS queue_start,
        sum(iif(b.name='prepareTree',b.dur,0)) AS prepare,
        sum(iif(b.name='AAFlatteningConvexPathOp',b.dur,0)) AS convex,
        sum(iif(b.name='flush commands',b.dur,0)) AS flush,
        sum(b.name='AAFlatteningConvexPathOp') AS convex_ops,
        sum(b.name='DrawAtlasPathOp') AS atlas_path_ops,
        sum(b.name='PathStencilCoverOp') AS stencil_ops,
        sum(b.name='CircularRRectOp') AS round_rect_ops,
        sum(b.name='FillRRectOp') AS fill_round_ops,
        sum(b.name='FillRectOp') AS fill_rect_ops,
        sum(b.name='AtlasTextOp') AS text_ops
    FROM draws d JOIN rt b ON d.utid=b.utid AND b.ts >= d.ts AND b.ts+b.dur <= d.ts+d.dur
    WHERE b.name IN ('queueBuffer','prepareTree','flush commands','AAFlatteningConvexPathOp',
        'DrawAtlasPathOp','PathStencilCoverOp','CircularRRectOp','FillRRectOp','FillRectOp','AtlasTextOp')
    GROUP BY d.id
), times AS (
    SELECT id, sum(dt) AS covered,
        sum(iif(state='Running',dt,0)) AS cpu,
        sum(iif(state IN ('R','R+'),dt,0)) AS runnable,
        sum(iif(state IN ('S','D'),dq,0)) AS dequeue_blocked
    FROM spans GROUP BY id
), display AS (
    SELECT f.* FROM actual_frame_timeline_slice f JOIN process p USING (upid)
    WHERE p.name='/system/bin/surfaceflinger' AND f.surface_frame_token IS NULL AND f.dur > 0
)
SELECT e.ts AS expected_ts, ui.ts AS ui_ts, d.ts AS draw_ts,
    d.dequeue_ts, d.dequeue_ts+d.dequeue AS dequeue_end,
    ph.queue_start, ph.queued,
    (SELECT max(gesture) FROM touches WHERE ns<=e.ts) AS gesture,
    (SELECT max(gesture) FROM touches) AS gesture_count,
    a.surface_frame_token AS token, a.display_frame_token AS display_token,
    a.jank_type AS app_jank, a.present_type AS present, a.dur AS app_duration,
    f.jank_type AS sf_jank, f.ts+f.dur AS sf_end, f.ts+f.dur-a.ts-a.dur AS finish_gap,
    ui.ts-e.ts AS start_delay, ui.dur AS do_frame, d.ts-ui.ts AS ui_to_draw,
    f.gpu_composition AS sf_gpu,
    ph.convex_ops, ph.atlas_path_ops, ph.stencil_ops, ph.round_rect_ops,
    ph.fill_round_ops, ph.fill_rect_ops, ph.text_ops,
    ph.prepare, ph.flush, ph.convex, d.dequeue_ts >= ph.queued AS after_queue,
    d.dur AS draw, d.dequeue, t.cpu, t.runnable, t.dequeue_blocked, t.covered,
    (SELECT count(*) FROM actual_frame_timeline_slice x JOIN process p USING (upid)
     WHERE p.name='com.gearui.kit.sample' AND x.dur>0) AS app_count,
    (SELECT count(*) FROM stats WHERE severity='data_loss' AND value>0) AS losses
FROM actual_frame_timeline_slice a
JOIN draws d ON d.token=a.surface_frame_token AND a.upid=d.upid
JOIN expected_frame_timeline_slice e ON e.upid=a.upid AND e.surface_frame_token=a.surface_frame_token
JOIN ui ON ui.upid=d.upid AND ui.name='Choreographer#doFrame '||d.token
JOIN phases ph ON d.id=ph.id
JOIN times t ON t.id=d.id
JOIN display f ON f.display_frame_token=a.display_frame_token
WHERE a.dur>0 ORDER BY a.ts;
