-- Chapter 30: the capstone's tables and one schema change, run by the tables' owner (claims-data-owner). ${catalog} is
-- replaced by infra/70-capstone.sh. Every statement can run again (IF NOT EXISTS), so the script is safe to re-run.
ALTER TABLE ${catalog}.bronze.claims_raw ADD COLUMNS (source_system STRING COMMENT 'The system that sent the file', file_sha256 STRING COMMENT 'SHA-256 of the file (its fingerprint)');

CREATE TABLE IF NOT EXISTS ${catalog}.ops.file_log (
  file_name STRING, path STRING, source STRING, system STRING, day STRING, size_bytes BIGINT,
  file_sha256 STRING COMMENT 'SHA-256 of the bytes: the same bytes under another name is a duplicate',
  status STRING COMMENT 'LOADED, DUPLICATE or REJECTED', reason STRING, rows BIGINT, run_id STRING, logged_at TIMESTAMP)
COMMENT 'Every file that arrived: fingerprint, decision (LOADED, DUPLICATE, REJECTED), rows';

CREATE TABLE IF NOT EXISTS ${catalog}.silver.claims_history (
  claim_id STRING NOT NULL, version INT NOT NULL, member_id STRING NOT NULL, service_date DATE NOT NULL, amount DECIMAL(12,2) NOT NULL,
  status STRING NOT NULL, updated_at TIMESTAMP NOT NULL, source_file STRING NOT NULL, load_day DATE COMMENT 'The day this version was loaded')
COMMENT 'Every valid version of every claim (silver.claims holds the latest)';

CREATE TABLE IF NOT EXISTS ${catalog}.bronze.member_plans_raw (
  member_id STRING, plan STRING, effective_from DATE, updated_at TIMESTAMP, extract_day DATE, extracted_at TIMESTAMP)
COMMENT 'Daily extracts of the enrollment system member plans (Azure SQL), as received';

CREATE TABLE IF NOT EXISTS ${catalog}.silver.member_plans (
  member_id STRING NOT NULL, plan STRING NOT NULL, valid_from DATE NOT NULL, valid_to DATE NOT NULL COMMENT '9999-12-31 while current',
  is_current BOOLEAN NOT NULL)
COMMENT 'Member plan history (SCD type 2): the plan valid on each date';

CREATE TABLE IF NOT EXISTS ${catalog}.gold.paid_by_plan_month (month STRING, plan STRING, claims BIGINT, paid DECIMAL(22,2))
COMMENT 'Claims and paid amount per plan per month, by the plan valid on the service date';

CREATE TABLE IF NOT EXISTS ${catalog}.gold.ops_daily (
  load_day DATE, rows_read BIGINT, late_arriving BIGINT, median_lag_days INT, quarantined BIGINT, files_loaded BIGINT,
  duplicates BIGINT, rejected BIGINT, quarantine_pct DOUBLE)
COMMENT 'Per load day: files, rows, quarantine rate, late arrivals, arrival lag'
