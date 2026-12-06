-- name: runs | One row per day: the latest load of each day (the run log)
SELECT day, read AS rows_read, quarantined, round(100.0 * quarantined / read, 2) AS quarantine_pct,
       round(total_ms / 1000.0, 1) AS load_seconds, finished_at
FROM (SELECT *, row_number() OVER (PARTITION BY day ORDER BY finished_at DESC) AS n FROM ${catalog}.ops.run_log)
WHERE n = 1 ORDER BY day;

-- name: health | The latest status of every check, per day
SELECT day, check_name, status, observed, threshold, detail, checked_at
FROM (SELECT *, row_number() OVER (PARTITION BY day, check_name ORDER BY checked_at DESC) AS n FROM ${catalog}.ops.health)
WHERE n = 1 ORDER BY day DESC, check_name;

-- name: alerts | Every alert raised (newest first)
SELECT checked_at, day, check_name, status, observed, threshold, detail FROM ${catalog}.ops.alerts ORDER BY checked_at DESC;

-- name: phases | Where the time goes: Spark executor time and shuffle per pipeline step, latest load of each day
SELECT m.day, split(m.phase, ' - ')[0] AS phase, count(*) AS stages, round(sum(m.executor_run_ms) / 1000.0, 1) AS executor_seconds,
       round(sum(m.shuffle_write_bytes) / 1048576.0, 1) AS shuffle_mb, round(sum(m.spill_disk_bytes) / 1048576.0, 1) AS spill_mb
FROM ${catalog}.ops.stage_metrics m
JOIN (SELECT day, max(recorded_at) AS t FROM ${catalog}.ops.stage_metrics GROUP BY day) l ON m.day = l.day
WHERE m.recorded_at >= l.t - INTERVAL 10 MINUTES AND m.phase <> 'metrics'
GROUP BY m.day, split(m.phase, ' - ')[0] ORDER BY m.day, executor_seconds DESC;
