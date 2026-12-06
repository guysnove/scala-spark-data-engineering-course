-- Chapter 29: the observability tables, declared before anything writes to them. Owned by the platform (the deploy
-- identity, claims-data-owner); the pipeline identity only appends (MODIFY on ops.*, from the governance policy).
-- ${catalog} is replaced by infra/60-observability.sh.
CREATE TABLE IF NOT EXISTS ${catalog}.ops.stage_metrics (
  run_id STRING COMMENT 'Job run and task, e.g. 123-load',
  day STRING COMMENT 'The claims day the run loaded',
  phase STRING COMMENT 'Pipeline step that caused the stage (job description): bronze, validate, merge, gold, ...',
  stage_id INT, attempt INT, name STRING COMMENT 'Spark operation that ended the stage',
  tasks INT, failed_tasks INT,
  duration_ms BIGINT COMMENT 'Wall-clock time of the stage',
  executor_run_ms BIGINT COMMENT 'Sum of task run times (all cores)',
  executor_cpu_ms BIGINT COMMENT 'Sum of task CPU times', gc_ms BIGINT COMMENT 'JVM garbage collection time',
  input_bytes BIGINT, input_records BIGINT, output_bytes BIGINT,
  shuffle_read_bytes BIGINT, shuffle_write_bytes BIGINT,
  spill_memory_bytes BIGINT, spill_disk_bytes BIGINT COMMENT 'Data that did not fit in memory and went to disk',
  peak_execution_memory BIGINT,
  recorded_at TIMESTAMP)
COMMENT 'Spark execution metrics per stage of every pipeline run';

CREATE TABLE IF NOT EXISTS ${catalog}.ops.health (
  run_id STRING, day STRING,
  check_name STRING COMMENT 'freshness, reconciliation, quarantine_rate, volume, mean_amount, duration',
  severity STRING COMMENT 'CRITICAL fails the job run. WARNING is recorded and alerted, the run continues',
  status STRING COMMENT 'OK, WARNING or CRITICAL', observed STRING, threshold STRING, detail STRING,
  checked_at TIMESTAMP)
COMMENT 'Every monitoring check of every run: observed value, threshold, status';

CREATE TABLE IF NOT EXISTS ${catalog}.ops.alerts (
  run_id STRING, day STRING, check_name STRING, severity STRING, status STRING, observed STRING, threshold STRING, detail STRING,
  checked_at TIMESTAMP)
COMMENT 'Failed monitoring checks: what an on-call engineer is told';
