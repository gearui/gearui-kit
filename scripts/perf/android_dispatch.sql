-- Run separately from android_scroll.sql. One record per main-thread vsync,
-- including callbacks with no submitted frame. Times in ns.
CREATE PERFETTO TABLE marks AS
SELECT s.name,s.ts,s.dur,th.tid=p.pid AS main,th.upid
FROM slice s JOIN thread_track t ON t.id=s.track_id
JOIN thread th USING(utid) JOIN process p USING(upid)
WHERE p.name='com.gearui.kit.sample' AND s.dur>=0;

CREATE PERFETTO TABLE frames AS
SELECT CAST(substr(name,23) AS INT) AS token, upid, ts, dur,
       lag(ts) OVER(PARTITION BY upid ORDER BY ts) AS prev
FROM marks WHERE main AND name GLOB 'Choreographer#doFrame [0-9]*';

WITH work AS (
    SELECT f.token, sum(min(s.ts+s.dur,f.ts)-max(s.ts,f.prev)) AS context_cpu
    FROM frames f JOIN thread th ON th.upid=f.upid AND th.name='HRContextQueueH'
    JOIN sched s ON s.utid=th.utid AND s.ts<f.ts AND s.ts+s.dur>f.prev
    GROUP BY f.token
)
SELECT f.token,f.ts,f.dur,coalesce(w.context_cpu,0) AS context_cpu,
    (SELECT count(*) FROM marks m WHERE m.main AND m.name='traversal'
        AND m.ts>=f.ts AND m.ts<f.ts+f.dur) AS traversals,
    count(CASE WHEN m.main AND m.name GLOB 'deliverInputEvent src=0x1002*' THEN 1 END) AS touches,
    count(CASE WHEN m.name='commitList' THEN 1 END) AS lists,
    count(CASE WHEN m.name='positionList' THEN 1 END) AS positions,
    count(CASE WHEN m.name='geometryChange' THEN 1 END) AS changes,
    count(CASE WHEN m.name IN ('commitChannelItem','commitMessageRow') THEN 1 END) AS rows_committed
FROM frames f LEFT JOIN work w USING(token)
LEFT JOIN marks m ON m.upid=f.upid AND m.ts>=f.prev AND m.ts<f.ts
GROUP BY f.token ORDER BY f.ts;
