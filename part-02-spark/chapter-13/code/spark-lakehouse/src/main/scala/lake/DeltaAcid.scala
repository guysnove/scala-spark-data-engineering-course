package lake

import org.apache.spark.sql.functions._
import scala.util.Try

/** Atomicity: a job that fails half way. Plain Parquet vs Delta. Then two writers at once: optimistic concurrency. */
object DeltaAcid {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("delta-acid")
    val orders = spark.read.parquet("data/history/orders")
    spark.sql("CREATE DATABASE IF NOT EXISTS demo")
    orders.write.mode("overwrite").parquet("out/acid/orders_parquet")
    orders.write.format("delta").mode("overwrite").saveAsTable("demo.orders_acid")
    println(f"before: Parquet ${spark.read.parquet("out/acid/orders_parquet").count()}%,d rows, Delta ${spark.table("demo.orders_acid").count()}%,d rows")

    // A daily rebuild that fails part way: one bad row raises an error after other tasks have already written files.
    val rebuild = orders.withColumn("amount", when(col("order_id") === "O0987654", raise_error(lit("bad row in source"))).otherwise(col("amount")))
    val p = Try(rebuild.write.mode("overwrite").parquet("out/acid/orders_parquet"))
    println(s"Parquet overwrite failed: ${p.isFailure}")
    println(s"  after: ${Try(f"${spark.read.parquet("out/acid/orders_parquet").count()}%,d rows").recover { case e => "cannot read: " + e.getMessage.takeWhile(_ != '.') }.get}")
    val d = Try(rebuild.write.format("delta").mode("overwrite").saveAsTable("demo.orders_acid"))
    println(s"Delta overwrite failed:   ${d.isFailure}")
    println(f"  after: ${spark.table("demo.orders_acid").count()}%,d rows, still version ${spark.sql("DESCRIBE HISTORY demo.orders_acid").agg(max("version")).first().getLong(0)}")

    println("\n-- two writers at the same time (optimistic concurrency)")
    import scala.concurrent._, scala.concurrent.duration._, ExecutionContext.Implicits.global
    val jobs = Seq(
      "UPDATE demo.orders_acid SET status = 'ON_HOLD' WHERE status = 'PLACED' AND channel = 'WEB'",
      "DELETE FROM demo.orders_acid WHERE status = 'PLACED' AND channel = 'WEB' AND amount < 50")
    val results = Await.result(Future.sequence(jobs.map(q => Future(Try(spark.sql(q).collect())))), 10.minutes)
    jobs.zip(results).foreach { case (q, r) => println(s"  ${q.take(40)}... -> ${r.fold(e => "FAILED: " + e.getClass.getSimpleName + ": " + e.getMessage.linesIterator.next().take(90), _ => "committed")}") }
    spark.sql("DESCRIBE HISTORY demo.orders_acid").select("version", "operation").show(false)
    spark.stop()
  }
}
