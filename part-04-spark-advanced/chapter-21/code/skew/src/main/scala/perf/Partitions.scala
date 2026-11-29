package perf

import org.apache.spark.sql.functions._

/** Partitions and parallel execution: how many partitions a read produces, how many records each holds,
  * how tasks are scheduled on the cores, and what repartition and coalesce cost. */
object Partitions {
  def main(args: Array[String]): Unit = {
    val spark = Common.session("partitions")
    val sc = spark.sparkContext
    spark.conf.set("spark.sql.adaptive.enabled", "false")      // plain behaviour first; AQE re-plans at run time (later in the chapter)
    val f = Common.files(Common.claims)
    println(f"input: ${f.size} files, ${Common.mb(f.map(_.length).sum)}; cores (defaultParallelism): ${sc.defaultParallelism}")

    println("-- 1. how many partitions does a read produce?")
    for (maxBytes <- Seq("128m", "4m")) {
      spark.conf.set("spark.sql.files.maxPartitionBytes", maxBytes)
      val df = spark.read.parquet(Common.claims)
      println(f"maxPartitionBytes = $maxBytes%-5s -> ${df.rdd.getNumPartitions}%2d partitions")
    }
    // Spark's rule: split size = min(maxPartitionBytes, max(openCostInBytes 4 MB, total bytes / cores)); files are packed into splits.

    println("-- 2. records per partition (12 partitions)")
    val claims = spark.read.parquet(Common.claims)
    claims.groupBy(spark_partition_id().as("partition")).count().orderBy("partition").show(12)

    println("-- 3. scheduling: 12 tasks on 2 cores")
    val (_, r, c) = Metrics.measure(spark, "scan + filter") {
      claims.filter(col("amount") > 1000).write.format("noop").mode("overwrite").save()   // noop: run everything, write nothing
    }
    Metrics.timeline(c, c.tasks.head.stage)

    println("-- 4. repartition vs coalesce")
    Metrics.header()
    for ((label, df) <- Seq("repartition(4)" -> claims.repartition(4), "coalesce(4)" -> claims.coalesce(4),
                            "repartition(24)" -> claims.repartition(24), "repartition(provider_id)" -> claims.repartition(col("provider_id")))) {
      val (_, r, _) = Metrics.measure(spark, label) { df.write.format("noop").mode("overwrite").save() }
      Metrics.line(r)
    }
    println("-- 5. hash partitioning by a key: where did each provider go?")
    claims.repartition(col("provider_id")).groupBy(spark_partition_id().as("partition")).count().orderBy("partition").show()
    spark.stop()
  }
}
