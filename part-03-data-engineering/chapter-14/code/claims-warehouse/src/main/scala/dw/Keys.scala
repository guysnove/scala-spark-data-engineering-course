package dw

import Common.sql
import scala.util.Try

/** Primary and foreign keys: what the source promises, what we can check, what Spark/Delta can't enforce, and surrogate keys. */
object Keys {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("keys")
    Source.views(spark)
    println("-- 1. Primary keys: must be unique and not null. Check them.")
    sql(spark, """SELECT 'members' AS t, count(*) AS rows, count(DISTINCT member_id) AS distinct_keys, count_if(member_id IS NULL) AS null_keys FROM members
                 |UNION ALL SELECT 'claims', count(*), count(DISTINCT claim_id), count_if(claim_id IS NULL) FROM claims
                 |UNION ALL SELECT 'claim_lines', count(*), count(DISTINCT claim_id, line_no), count_if(claim_id IS NULL OR line_no IS NULL) FROM claim_lines""".stripMargin)
    println("-- 2. Foreign keys: every reference must point to an existing row (orphans = 0)")
    sql(spark, """SELECT 'claims -> members' AS fk, count(*) AS orphans FROM claims c LEFT ANTI JOIN members m ON c.member_id = m.member_id
                 |UNION ALL SELECT 'claims -> providers', count(*) FROM claims c LEFT ANTI JOIN providers p ON c.provider_id = p.provider_id
                 |UNION ALL SELECT 'claims -> diagnoses', count(*) FROM claims c LEFT ANTI JOIN diagnoses d ON c.diagnosis_code = d.diagnosis_code
                 |UNION ALL SELECT 'claim_lines -> claims', count(*) FROM claim_lines l LEFT ANTI JOIN claims c ON l.claim_id = c.claim_id""".stripMargin)
    println("-- 3. Can the table enforce them?")
    spark.sql("CREATE DATABASE IF NOT EXISTS demo"); spark.sql("DROP TABLE IF EXISTS demo.k_members")
    spark.sql("CREATE TABLE demo.k_members (member_sk BIGINT GENERATED ALWAYS AS IDENTITY, member_id STRING NOT NULL, region STRING) USING DELTA")
    println("ADD PRIMARY KEY -> " + Try(spark.sql("ALTER TABLE demo.k_members ADD CONSTRAINT pk PRIMARY KEY (member_id)")).fold(e => "NOT SUPPORTED: " + e.getMessage.linesIterator.next().take(100), _ => "ok"))
    println("-- 4. Surrogate keys: an IDENTITY column numbers new rows")
    spark.sql("INSERT INTO demo.k_members (member_id, region) SELECT member_id, region FROM members WHERE member_id <= 'M00003'")
    spark.sql("INSERT INTO demo.k_members (member_id, region) VALUES ('M00001', 'Coast')")          // a second version of M00001
    sql(spark, "SELECT * FROM demo.k_members ORDER BY member_sk")
    println("-- the IDENTITY column doesn't stop duplicate business keys: that's the pipeline's job")
    sql(spark, "SELECT member_id, count(*) AS versions FROM demo.k_members GROUP BY member_id HAVING count(*) > 1")
    println("-- 5. Another option: a hash key, the same on every run and computable anywhere")
    sql(spark, "SELECT member_id, xxhash64(member_id) AS member_hk FROM members WHERE member_id <= 'M00003'")
    spark.stop()
  }
}
