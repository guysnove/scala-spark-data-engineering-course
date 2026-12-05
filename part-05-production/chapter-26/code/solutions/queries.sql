-- Exercise B (solution): run each statement with ops/sql.sh "<statement>" on the SQL warehouse.
-- B1: the five members with the highest paid amount in prod, all months
SELECT member_id, sum(claims) AS claims, sum(paid) AS paid FROM claims_prod.gold.member_month GROUP BY member_id ORDER BY paid DESC LIMIT 5;
-- B2: dev and prod hold the same rows, table by table
SELECT 'bronze.claims_raw' AS t, (SELECT count(*) FROM claims_dev.bronze.claims_raw) AS dev, (SELECT count(*) FROM claims_prod.bronze.claims_raw) AS prod
UNION ALL SELECT 'silver.claims', (SELECT count(*) FROM claims_dev.silver.claims), (SELECT count(*) FROM claims_prod.silver.claims)
UNION ALL SELECT 'silver.claims_quarantine', (SELECT count(*) FROM claims_dev.silver.claims_quarantine), (SELECT count(*) FROM claims_prod.silver.claims_quarantine)
UNION ALL SELECT 'gold.member_month', (SELECT count(*) FROM claims_dev.gold.member_month), (SELECT count(*) FROM claims_prod.gold.member_month);
