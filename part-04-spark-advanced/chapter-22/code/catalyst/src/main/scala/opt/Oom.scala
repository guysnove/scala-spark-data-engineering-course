package opt

import org.apache.spark.sql.functions._

/** Out-of-memory troubleshooting. Run with a small heap (bin/run-with-heap.sh 512m opt.Oom <mode>):
  *   collect   - pull 3 million rows into the driver: java.lang.OutOfMemoryError
  *   guard     - the same with spark.driver.maxResultSize = 32m: a clear error instead of a dead driver
  *   iterator  - toLocalIterator: one partition at a time in the driver
  *   write     - don't bring it to the driver at all: write it */
object Oom {
  def main(args: Array[String]): Unit = {
    val mode = args.head
    val spark = Common.session("oom-" + mode, if (mode == "guard") Map("spark.driver.maxResultSize" -> "32m") else Map())
    val claims = spark.read.parquet(Common.claims)
    println(f"mode $mode, heap ${Common.mb(Runtime.getRuntime.maxMemory)}")
    try mode match {
      case "collect" | "guard" =>
        val rows = claims.collect(); println(f"collected ${rows.length}%,d rows")
      case "iterator" =>
        val it = claims.toLocalIterator(); var n = 0L; var paid = BigDecimal(0)
        while (it.hasNext) { val r = it.next(); n += 1; paid += BigDecimal(r.getDecimal(4)) }
        println(f"streamed $n%,d rows through the driver, total $paid")
      case "write" =>
        claims.write.mode("overwrite").parquet("data/out/copy"); println("written by the executors; nothing collected")
    } catch {
      case e: Throwable =>
        val root = Iterator.iterate(e: Throwable)(_.getCause).takeWhile(_ != null).toSeq.last
        println(s"FAILED: ${e.getClass.getSimpleName}: ${e.getMessage.split("\n").head.take(170)}")
        if (root ne e) println(s"  root cause: ${root.getClass.getName}: ${String.valueOf(root.getMessage).take(120)}")
    }
    spark.stop()
  }
}
