package platform

import cloud.{Args, Log}
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** The relational source: an "enrollment system" in Azure SQL Database (the free database from Chapter 26), table
  * dbo.member_plans (member_id, plan, effective_from, updated_at): each member's CURRENT plan. Synthetic.
  * We extract it daily over JDBC and keep the HISTORY ourselves, as a slowly changing dimension (type 2):
  *   silver.member_plans (member_id, plan, valid_from, valid_to, is_current)
  * so a claim can be priced by the plan that was valid on its service date, even after the member changed plan. */
object Enrollment {
  val OpenEnd = "9999-12-31"

  def jdbc(spark: SparkSession, a: Args): (String, java.util.Properties) = {
    val url = s"jdbc:sqlserver://${a("server")}.database.windows.net:1433;database=${a("database")};encrypt=true;trustServerCertificate=false;loginTimeout=90"
    val p = new java.util.Properties(); p.put("user", a("user")); p.put("password", spark.conf.get("spark.claims.sql.password"))
    p.put("driver", "com.microsoft.sqlserver.jdbc.SQLServerDriver"); (url, p)
  }

  /** What the snapshot changes in the dimension. `current`: open rows of silver.member_plans; `snapshot`: the extract.
    * Returns one row per member whose plan is new or different: (member_id, plan, effective_from, change = NEW | CHANGED). */
  def changes(current: DataFrame, snapshot: DataFrame): DataFrame =
    snapshot.as("s").join(current.as("c"), col("s.member_id") === col("c.member_id"), "left")
      .filter(col("c.member_id").isNull || col("c.plan") =!= col("s.plan"))
      .select(col("s.member_id"), col("s.plan"), col("s.effective_from"), when(col("c.member_id").isNull, lit("NEW")).otherwise(lit("CHANGED")).as("change"))

  def main(argv: Array[String]): Unit = {
    val a = Args.parse(argv); val spark = SparkSession.builder().getOrCreate(); val cat = a("catalog"); val day = cloud.Day(a)
    val (url, props) = jdbc(spark, a)
    spark.sparkContext.setJobDescription("extract")
    val snap = spark.read.jdbc(url, "dbo.member_plans", props).cache()
    val n = snap.count()
    snap.withColumn("extract_day", lit(day).cast("date")).withColumn("extracted_at", current_timestamp())
      .write.format("delta").mode("overwrite").option("replaceWhere", s"extract_day = '$day'").saveAsTable(s"$cat.bronze.member_plans_raw")
    val dim = s"$cat.silver.member_plans"
    val ch = changes(spark.table(dim).filter(col("is_current")), snap).cache()
    val (newRows, changed) = (ch.filter(col("change") === "NEW").count(), ch.filter(col("change") === "CHANGED").count())
    ch.createOrReplaceTempView("plan_changes")
    spark.sparkContext.setJobDescription("scd2")
    // type 2: close the open row of every member whose plan changed, then open a row for every new or changed plan
    spark.sql(s"""MERGE INTO $dim d USING plan_changes c ON d.member_id = c.member_id AND d.is_current AND c.change = 'CHANGED'
                 |WHEN MATCHED THEN UPDATE SET d.valid_to = date_sub(c.effective_from, 1), d.is_current = false""".stripMargin)
    spark.sql(s"""INSERT INTO $dim SELECT member_id, plan, effective_from AS valid_from, DATE'$OpenEnd' AS valid_to, true AS is_current FROM plan_changes""")
    Log("run" -> a.get("run_id").getOrElse("local"), "event" -> "enrollment", "day" -> day, "extract_rows" -> n, "new" -> newRows,
      "changed" -> changed, "unchanged" -> (n - newRows - changed), "dimension_rows" -> spark.table(dim).count())
  }
}

/** Sets up the synthetic enrollment system's table in Azure SQL (what the enrollment system would hold). Two states:
  *   --state=initial : every member M00000-M19999 on the plan from Chapter 27's member directory, effective 2026-01-01
  *   --state=changed : the same, but 2% of members moved to another plan, effective 2026-11-07 */
object SeedEnrollment {
  def rows(state: String): Seq[(String, String, java.sql.Date, java.sql.Timestamp)] = {
    val r = new scala.util.Random(30); val plans = Seq("COMMERCIAL", "MEDICARE_ADVANTAGE", "MEDICAID")
    gov.MakeMembers.rows(20000).map { m =>
      val moves = r.nextInt(50) == 0                                   // ~2%
      if (state == "changed" && moves) (m._1, plans.filterNot(_ == m._8)(r.nextInt(2)), java.sql.Date.valueOf("2026-11-07"), java.sql.Timestamp.valueOf("2026-11-06 18:00:00"))
      else (m._1, m._8, java.sql.Date.valueOf("2026-01-01"), java.sql.Timestamp.valueOf("2025-12-15 09:00:00"))
    }
  }
  def main(argv: Array[String]): Unit = {
    val a = Args.parse(argv); val spark = SparkSession.builder().getOrCreate(); import spark.implicits._
    val (url, props) = Enrollment.jdbc(spark, a)
    rows(a("state")).toDF("member_id", "plan", "effective_from", "updated_at").repartition(2)
      .write.mode("overwrite").option("truncate", "true").option("batchsize", "20000").jdbc(url, "dbo.member_plans", props)
    val back = spark.read.jdbc(url, "dbo.member_plans", props)
    Log("event" -> "seed_enrollment", "state" -> a("state"), "rows" -> back.count(), "effective_2026_11_07" -> back.filter($"effective_from" === "2026-11-07").count())
  }
}
