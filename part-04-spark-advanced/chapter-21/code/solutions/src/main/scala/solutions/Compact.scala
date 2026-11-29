package solutions

import perf.Common
import org.apache.spark.sql.functions._

/** Independent C: a compaction tool. Rewrites a partitioned Parquet folder into files of about `targetMB`, keeping the
  * same partition directories, then proves nothing was lost: same row count, same total amount.
  *   runMain solutions.Compact data/claims_small_files service_month 16 */
object Compact {
  def main(args: Array[String]): Unit = {
    val Array(path, partCol, targetMB) = args.take(3)
    val spark = Common.session("compact")
    val before = Common.files(path); val bytes = before.map(_.length).sum
    val df = spark.read.parquet(path); val rows = df.count()
    val perFile = math.max(1L, targetMB.toLong * 1048576 / math.max(1L, bytes / rows))      // rows that make about targetMB
    val out = path + "_compacted"
    df.repartition(col(partCol))                                     // all of a month's rows in one task...
      .write.option("maxRecordsPerFile", perFile)                    // ...cut into files of about targetMB
      .mode("overwrite").partitionBy(partCol).parquet(out)
    val after = Common.files(out); val c = spark.read.parquet(out)
    println(f"before: ${before.size}%,6d files, ${Common.mb(bytes)}, about ${bytes / before.size / 1024}%,d KB each")
    println(f"after:  ${after.size}%,6d files, ${Common.mb(after.map(_.length).sum)}, about ${after.map(_.length).sum / after.size / 1024}%,d KB each  ($perFile%,d rows per file at most)")
    val (r1, s1) = (rows, df.agg(sum("amount")).first().get(0)); val (r2, s2) = (c.count(), c.agg(sum("amount")).first().get(0))
    println(f"rows $r1%,d -> $r2%,d; total amount $s1 -> $s2; identical: ${r1 == r2 && s1 == s2}")
    spark.stop()
  }
}
