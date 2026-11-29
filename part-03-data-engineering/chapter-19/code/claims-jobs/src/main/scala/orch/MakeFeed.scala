package orch

import org.apache.spark.sql.functions._

/** Synthetic daily claims files (no real people). Days 1–5 are in data/landing now; days 6 and 7 wait in
  * data/later/ until we "deliver" them, to practise sensors. Day 3 has a quality problem: 6% of amounts are invalid. */
object MakeFeed {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("make-feed", delta = false)
    def r(seed: Int, n: Int) = pmod(hash(col("id"), lit(seed)), lit(n))
    for (d <- 1 to 7) {
      val bad = if (d == 3) 600 else 5                                        // per 10,000 rows
      val df = spark.range(d * 100000L, d * 100000L + 5000).select(
        format_string("CL%07d", col("id")).as("claim_id"), format_string("M%05d", r(1 + d, 3000) + 1).as("member_id"),
        format_string("P%04d", r(10 + d, 200) + 1).as("provider_id"), lit(f"2026-11-$d%02d").as("service_date"),
        when(r(20 + d, 10000) < bad, lit("n/a")).otherwise(format_string("%.2f", lit(40) + r(30 + d, 150000) / 100.0)).as("amount"),
        element_at(array(lit("PAID"), lit("PAID"), lit("DENIED"), lit("PENDING")), (r(40 + d, 4) + 1).cast("int")).as("status"))
      val dir = if (d <= 5) "data/landing" else "data/later"
      MakeFeed.writeOne(df, f"$dir/claims_2026-11-$d%02d.csv")
    }
    println("data/landing: claims_2026-11-01.csv to claims_2026-11-05.csv (5,000 rows each; 2026-11-03 has 6% invalid amounts); data/later: 06 and 07")
    spark.stop()
  }
  def writeOne(df: org.apache.spark.sql.DataFrame, path: String): Unit = {
    val tmp = path + ".tmp"; df.coalesce(1).write.mode("overwrite").option("header", "true").csv(tmp)
    val part = new java.io.File(tmp).listFiles().find(_.getName.startsWith("part-")).get
    val t = new java.io.File(path); t.getParentFile.mkdirs(); t.delete(); java.nio.file.Files.move(part.toPath, t.toPath)
    new java.io.File(tmp).listFiles().foreach(_.delete()); new java.io.File(tmp).delete()
  }
}
