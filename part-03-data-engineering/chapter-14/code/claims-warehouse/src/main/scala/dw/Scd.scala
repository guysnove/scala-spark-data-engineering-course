package dw

import org.apache.spark.sql.SparkSession

/** Slowly changing dimensions, as reusable SQL steps on Delta tables.
  * Type 1: overwrite the attribute (no history). Type 2: close the current row and insert a new version. */
object Scd {
  val Forever = "DATE'9999-12-31'"

  /** Type 1: overwrite `cols` on every row (all versions) of the matching business key. Returns rows updated. */
  def type1(spark: SparkSession, dim: String, key: String, source: String, cols: Seq[String]): Long = {
    val set = cols.map(c => s"t.$c = s.$c").mkString(", ")
    val cond = cols.map(c => s"t.$c IS DISTINCT FROM s.$c").mkString(" OR ")
    spark.sql(s"MERGE INTO $dim t USING $source s ON t.$key = s.$key WHEN MATCHED AND ($cond) THEN UPDATE SET $set")
      .first().getAs[Long]("num_updated_rows")
  }

  /** Type 2: `source` has the business key, `effective_date` and new values for `cols` (null = unchanged).
    * Rows whose values really differ from the current version close it (effective_to = day before) and add a new version.
    * Returns (versions closed, versions added). Re-running the same source changes nothing. */
  def type2(spark: SparkSession, dim: String, key: String, source: String, cols: Seq[String], keep: Seq[String]): (Long, Long) = {
    val newVals = cols.map(c => s"coalesce(s.$c, d.$c) AS $c").mkString(", ")
    val changed = cols.map(c => s"coalesce(s.$c, d.$c) IS DISTINCT FROM d.$c").mkString(" OR ")
    // 1. the real changes, with the full new version of each row
    spark.sql(s"""CREATE OR REPLACE TEMP VIEW scd_changes AS
                 |SELECT d.$key, ${keep.map("d." + _).mkString(", ")}, $newVals, s.effective_date
                 |FROM $source s JOIN $dim d ON d.$key = s.$key AND d.is_current
                 |WHERE s.effective_date > d.effective_from AND ($changed)""".stripMargin)
    // 2. stage each change twice: once with a merge key (to close the current row), once with a NULL key (to insert)
    spark.sql(s"""CREATE OR REPLACE TEMP VIEW scd_staged AS
                 |SELECT $key AS merge_key, * FROM scd_changes
                 |UNION ALL
                 |SELECT NULL AS merge_key, * FROM scd_changes""".stripMargin)
    val all = (Seq(key) ++ keep ++ cols)
    val r = spark.sql(s"""MERGE INTO $dim t
                 |USING scd_staged s
                 |ON t.$key = s.merge_key AND t.is_current
                 |WHEN MATCHED THEN
                 |  UPDATE SET t.is_current = false, t.effective_to = date_sub(s.effective_date, 1)
                 |WHEN NOT MATCHED AND s.merge_key IS NULL THEN
                 |  INSERT (${all.mkString(", ")}, effective_from, effective_to, is_current)
                 |  VALUES (${all.map("s." + _).mkString(", ")}, s.effective_date, $Forever, true)""".stripMargin).first()
    (r.getAs[Long]("num_updated_rows"), r.getAs[Long]("num_inserted_rows"))
  }
}

/** A small demonstration: three members, two changes, type 1 vs type 2, and a re-run. */
object ScdDemo {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("scd-demo")
    spark.sql("CREATE DATABASE IF NOT EXISTS demo"); spark.sql("DROP TABLE IF EXISTS demo.dim_member_demo")
    spark.sql("""CREATE TABLE demo.dim_member_demo (member_sk BIGINT GENERATED ALWAYS AS IDENTITY, member_id STRING NOT NULL,
                |  name STRING, region STRING, plan STRING, effective_from DATE, effective_to DATE, is_current BOOLEAN) USING DELTA""".stripMargin)
    spark.sql("""INSERT INTO demo.dim_member_demo (member_id, name, region, plan, effective_from, effective_to, is_current) VALUES
                |('M1', 'Member 1', 'North', 'BRONZE', DATE'2025-01-01', DATE'9999-12-31', true),
                |('M2', 'Membr 2',  'South', 'SILVER', DATE'2025-01-01', DATE'9999-12-31', true),
                |('M3', 'Member 3', 'East',  'GOLD',   DATE'2025-01-01', DATE'9999-12-31', true)""".stripMargin)
    def show(t: String) = { println(t); spark.sql("SELECT * FROM demo.dim_member_demo ORDER BY member_id, effective_from").show(false) }
    show("-- start: one current version per member")
    spark.sql("SELECT * FROM VALUES ('M2', 'Member 2') AS v(member_id, name)").createOrReplaceTempView("name_fixes")
    println(s"type 1 (fix a typo in the name): ${Scd.type1(spark, "demo.dim_member_demo", "member_id", "name_fixes", Seq("name"))} row(s) overwritten")
    spark.sql("""SELECT * FROM VALUES ('M1', DATE'2025-07-01', 'GOLD', NULL), ('M3', DATE'2025-09-15', 'GOLD', NULL)
                |AS v(member_id, effective_date, plan, region)""".stripMargin).createOrReplaceTempView("plan_changes")
    val (closed, added) = Scd.type2(spark, "demo.dim_member_demo", "member_id", "plan_changes", Seq("plan", "region"), Seq("name"))
    println(s"type 2 (plan changes): $closed version(s) closed, $added added   <- M3 'changed' to the plan it already had: ignored")
    show("-- after: M1 has two versions; M2's name fixed in place; M3 unchanged")
    val (c2, a2) = Scd.type2(spark, "demo.dim_member_demo", "member_id", "plan_changes", Seq("plan", "region"), Seq("name"))
    println(s"the same changes again: $c2 closed, $a2 added (idempotent)")
    println("-- as-of lookup: which version was current on 2025-03-10 and on 2025-08-20?")
    spark.sql("""SELECT d.member_id, x.day, d.member_sk, d.plan FROM demo.dim_member_demo d
                |JOIN (SELECT explode(array(DATE'2025-03-10', DATE'2025-08-20')) AS day) x
                |  ON x.day BETWEEN d.effective_from AND d.effective_to
                |WHERE d.member_id = 'M1' ORDER BY x.day""".stripMargin).show(false)
    spark.stop()
  }
}
