package gov

import cloud.{Args, Log}
import org.apache.spark.sql.{Column, SparkSession}
import org.apache.spark.sql.functions._

/** Synthetic member directory, one row per member id used by the claims (M00000-M19999). No real people: names are drawn
  * from short fixed lists, phones use the fictional 555-01xx range, emails the reserved example.com domain. */
object MakeMembers {
  val first = Seq("Alex", "Jordan", "Taylor", "Morgan", "Casey", "Riley", "Jamie", "Avery", "Quinn", "Rowan", "Sam", "Drew")
  val last  = Seq("Rivera", "Chen", "Okafor", "Novak", "Haddad", "Larsen", "Moreau", "Silva", "Kowalski", "Tanaka", "Byrne", "Mensah")
  def rows(n: Int, seed: Long = 27): Seq[(String, String, String, java.sql.Date, String, String, String, String, Boolean)] = {
    val r = new scala.util.Random(seed); val plans = Seq("COMMERCIAL", "COMMERCIAL", "MEDICARE_ADVANTAGE", "MEDICAID")
    (0 until n).map { i =>
      val (f, l) = (first(r.nextInt(first.size)), last(r.nextInt(last.size)))
      val born = java.time.LocalDate.of(1940, 1, 1).plusDays(r.nextInt(365 * 64))
      (f"M$i%05d", f, l, java.sql.Date.valueOf(born), f"${r.nextInt(100000)}%05d", f"${200 + r.nextInt(800)}-555-01${r.nextInt(100)}%02d",
       s"${f.toLowerCase}.${l.toLowerCase}.$i@example.com", plans(r.nextInt(plans.size)), r.nextInt(100) == 0)
    }
  }
  def main(argv: Array[String]): Unit = {
    val a = Args.parse(argv); val spark = SparkSession.builder().getOrCreate(); import spark.implicits._
    val t = s"${a("catalog")}.silver.members"
    val data = rows(20000)
    // the table's rules, checked here because a masked table can't carry CHECK constraints
    require(data.forall(r => r._7.endsWith("@example.com") && !r._4.toLocalDate.isBefore(java.time.LocalDate.of(1900, 1, 1))), "member rules broken")
    data.toDF("member_id", "first_name", "last_name", "birth_date", "zip", "phone", "email", "plan", "restricted")
      .write.format("delta").mode("overwrite").option("overwriteSchema", "true").saveAsTable(t)
    spark.sql(s"ALTER TABLE $t SET TBLPROPERTIES ('synthetic' = 'true')")
    Log("event" -> "members", "table" -> t, "rows" -> spark.table(t).count())
  }
}

/** Samples every column of the claims tables and compares what it finds with the tags in Unity Catalog. Writes the result
  * to ops.classification_scan and fails the task when a sensitive-looking column is not tagged. */
object Scanner {
  val tables = Seq("bronze.claims_raw", "silver.claims", "silver.claims_quarantine", "silver.members", "gold.member_month", "share.member_month_deid", "share.paid_by_month")
  def main(argv: Array[String]): Unit = {
    val a = Args.parse(argv); val cat = a("catalog"); val runId = a.get("run_id").getOrElse("local")
    val spark = SparkSession.builder().getOrCreate(); import spark.implicits._
    val tagged = spark.sql(s"SELECT schema_name, table_name, column_name FROM $cat.information_schema.column_tags WHERE tag_name IN ('pii', 'phi')")
      .as[(String, String, String)].collect().map { case (s, t, c) => s"$s.$t.$c" }.toSet
    val existing = spark.sql(s"SELECT table_schema || '.' || table_name FROM $cat.information_schema.tables").as[String].collect().toSet
    val found = for (t <- tables if existing(t); df = spark.table(s"$cat.$t").limit(500); c <- df.columns.toSeq) yield {
      val samples = df.select(col(c).cast("string")).as[String].collect().toSeq
      val kind = Detect.classify(c, samples)
      (t, c, kind.getOrElse(""), tagged(s"$t.$c"), Detect.verdict(kind, tagged(s"$t.$c")))
    }
    val out = found.toDF("table_name", "column_name", "detected", "tagged", "verdict").withColumn("run_id", lit(runId)).withColumn("scanned_at", current_timestamp())
    out.write.format("delta").mode("append").saveAsTable(s"$cat.ops.classification_scan")
    found.filter(_._3.nonEmpty).foreach { case (t, c, k, g, v) => Log("event" -> "scan", "column" -> s"$t.$c", "detected" -> k, "tagged" -> g, "verdict" -> v) }
    val gaps = found.filter(_._5 == "UNTAGGED")
    Log("event" -> "scan_done", "columns" -> found.size, "sensitive" -> found.count(_._3.nonEmpty), "untagged" -> gaps.size)
    if (gaps.nonEmpty) throw new IllegalStateException(s"${gaps.size} sensitive column(s) not tagged: " + gaps.map(g => s"${g._1}.${g._2}").mkString(", "))
  }
}

/** The share schema, built from gold only:
  *  - member_month_deid: member-level totals keyed by HMAC pseudonyms (key from Key Vault, never logged). Pseudonymised,
  *    not de-identified (the codes derive from member ids): confidential, not for analysts (Chapter 27 review);
  *  - paid_by_month (the analysts' table): how many members fall in each paid band per month, with cells of fewer than MinCell members suppressed. */
object Deidentify {
  def bands(paid: Column): Column =
    when(paid.isNull, "no paid claims").when(paid < 1000, "under 1k").when(paid < 5000, "1k-5k").when(paid < 20000, "5k-20k").otherwise("20k+")
  def main(argv: Array[String]): Unit = {
    val a = Args.parse(argv); val cat = a("catalog"); val spark = SparkSession.builder().getOrCreate()
    val key = spark.conf.get("spark.claims.pseudo.key").getBytes("UTF-8")
    val pseudo = udf((id: String) => Pseudonym(key, id))
    val gold = spark.table(s"$cat.gold.member_month")
    spark.sql(s"CREATE SCHEMA IF NOT EXISTS $cat.share COMMENT 'De-identified data products for reporting'")
    gold.select(pseudo(col("member_id")).as("member_key"), col("month"), col("claims"), col("paid"))
      .write.format("delta").mode("overwrite").option("overwriteSchema", "true").saveAsTable(s"$cat.share.member_month_deid")
    val cells = gold.groupBy(col("month"), bands(col("paid")).as("paid_band")).agg(count(lit(1)).as("members"), sum("paid").as("paid"))
    cells.withColumn("suppressed", col("members") < Pseudonym.MinCell)
      .withColumn("members", when(col("suppressed"), lit(null)).otherwise(col("members")))
      .withColumn("paid", when(col("suppressed"), lit(null)).otherwise(col("paid")))
      .write.format("delta").mode("overwrite").option("overwriteSchema", "true").saveAsTable(s"$cat.share.paid_by_month")
    val t = spark.table(s"$cat.share.paid_by_month")
    Log("event" -> "deidentify", "member_rows" -> spark.table(s"$cat.share.member_month_deid").count(), "cells" -> t.count(),
        "suppressed_cells" -> t.filter(col("suppressed")).count(), "min_cell" -> Pseudonym.MinCell)
  }
}
